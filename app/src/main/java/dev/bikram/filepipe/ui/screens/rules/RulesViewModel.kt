package dev.bikram.filepipe.ui.screens.rules

import android.content.Context
import android.os.Environment
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.bikram.filepipe.R
import dev.bikram.filepipe.data.preferences.AppPreferences
import dev.bikram.filepipe.data.preferences.FolderAccessMode
import dev.bikram.filepipe.data.preferences.PrimaryRuleAction
import dev.bikram.filepipe.data.preferences.SwipeAction
import dev.bikram.filepipe.data.preferences.UserPreferencesRepository
import dev.bikram.filepipe.data.repository.FileEntry
import dev.bikram.filepipe.data.repository.FileOperationRepository
import dev.bikram.filepipe.data.repository.RuleRepository
import dev.bikram.filepipe.data.repository.RunHistoryRepository
import dev.bikram.filepipe.data.storage.isFilesystemAccessEffective
import dev.bikram.filepipe.data.storage.isFolderPathAllFilesAccessLocationForRules
import dev.bikram.filepipe.devtools.DevMockFileMove
import dev.bikram.filepipe.di.IoDispatcher
import dev.bikram.filepipe.diagnostics.DiagnosticLog
import dev.bikram.filepipe.domain.RuleFolderSeverity
import dev.bikram.filepipe.domain.assessRuleFolderAccess
import dev.bikram.filepipe.domain.model.FileMoved
import dev.bikram.filepipe.domain.model.FolderAccessResult
import dev.bikram.filepipe.domain.model.HistorySortDirection
import dev.bikram.filepipe.domain.model.HistorySortKey
import dev.bikram.filepipe.domain.model.OperationMode
import dev.bikram.filepipe.domain.model.PreviewFileResult
import dev.bikram.filepipe.domain.model.Rule
import dev.bikram.filepipe.domain.model.RunFileEvent
import dev.bikram.filepipe.domain.model.RunProgress
import dev.bikram.filepipe.domain.model.RunResult
import dev.bikram.filepipe.domain.model.TriggerType
import dev.bikram.filepipe.domain.usecase.ExecuteRulesUseCase
import dev.bikram.filepipe.domain.usecase.RulesAutoExportTrigger
import dev.bikram.filepipe.domain.usecase.ScheduleRulesUseCase
import dev.bikram.filepipe.domain.usecase.SimulateRuleUseCase
import dev.bikram.filepipe.domain.usecase.executeSequentially
import dev.bikram.filepipe.manualrun.ManualRunForegroundCoordinator
import dev.bikram.filepipe.shortcuts.AppShortcutsManager
import dev.bikram.filepipe.shortcuts.PendingShortcutRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject

data class DeleteUndoEvent(
    val rules: List<Rule>,
)

/** A duplicate just created from the rules list; Undo removes it again (see undoDuplicate). */
data class DuplicateUndoEvent(
    val copyRuleId: Long,
    val copyName: String,
)

data class PreviewState(
    val isLoading: Boolean = true,
    val results: List<PreviewFileResult> = emptyList(),
    val ruleGroups: List<PreviewRuleGroup> = emptyList(),
    /** Set once Run is tapped: the sheet stays open and shows the run in place of its Cancel/Run row. */
    val run: PreviewSheetRun? = null,
)

/** Where one previewed file stands once the sheet's run reaches it. */
enum class PreviewFileRunStatus {
    IN_PROGRESS,
    DONE,
    SKIPPED,
    FAILED,
}

/** One previewed file of a sheet run, keyed the way the sheet lists it. */
data class PreviewRunFile(
    val ruleId: Long,
    val sourcePath: String,
)

/** How many of a rule's files the sheet's run has finished with, by outcome. */
data class PreviewRuleRunTally(
    val done: Int = 0,
    val skipped: Int = 0,
    val failed: Int = 0,
) {
    /** Files the run is through with, whatever the outcome. */
    val settled: Int get() = done + skipped + failed

    internal fun adjusted(
        status: PreviewFileRunStatus?,
        delta: Int,
    ): PreviewRuleRunTally =
        when (status) {
            PreviewFileRunStatus.DONE -> copy(done = done + delta)
            PreviewFileRunStatus.SKIPPED -> copy(skipped = skipped + delta)
            PreviewFileRunStatus.FAILED -> copy(failed = failed + delta)
            PreviewFileRunStatus.IN_PROGRESS, null -> this
        }
}

/**
 * Per-file statuses of one sheet run, written in place as the run's file events arrive and read by
 * the sheet's rows. Not copied per event: copying a run-sized map twice per file made a large run
 * quadratic. Every write comes with a new [PreviewSheetRun.revision], so the state still changes and
 * the sheet recomposes and re-reads it. Concurrent maps because run events and composition need not
 * share a thread.
 */
class PreviewRunFileStatuses {
    private val byRule = ConcurrentHashMap<Long, ConcurrentHashMap<String, PreviewFileRunStatus>>()

    operator fun get(
        ruleId: Long,
        sourcePath: String,
    ): PreviewFileRunStatus? = byRule[ruleId]?.get(sourcePath)

    /** Records [status] for [file] and returns the status it replaced. */
    internal fun put(
        file: PreviewRunFile,
        status: PreviewFileRunStatus,
    ): PreviewFileRunStatus? = byRule.computeIfAbsent(file.ruleId) { ConcurrentHashMap() }.put(file.sourcePath, status)

    internal fun remove(file: PreviewRunFile) {
        byRule[file.ruleId]?.remove(file.sourcePath)
    }
}

/**
 * A manual run started from the preview sheet, shown in the sheet itself: per-file status against the
 * listed rows while it runs, then [outcome] once it ends. If the sheet is dismissed mid-run the run
 * carries on and finishes the pre-sheet way (rule-card progress, then History).
 */
data class PreviewSheetRun(
    /** The previewed rules this run executes (enabled rules with something to do). */
    val ruleIds: Set<Long>,
    /** Status per listed file; files the run hasn't reached yet have none. */
    val fileStatuses: PreviewRunFileStatuses = PreviewRunFileStatuses(),
    /** Per-rule counts of finished files, kept alongside [fileStatuses] so nothing has to recount them. */
    val tallies: Map<Long, PreviewRuleRunTally> = emptyMap(),
    /** The file being processed right now, if any; the sheet keeps it in view. */
    val currentFile: PreviewRunFile? = null,
    /** Bumped by every [fileStatuses] write, which mutates in place (see [PreviewRunFileStatuses]). */
    val revision: Long = 0L,
    val outcome: PreviewSheetRunOutcome? = null,
)

data class PreviewSheetRunOutcome(
    val cancelled: Boolean,
    /** Rules that failed outright (e.g. lost folder access), keyed by rule id. */
    val ruleErrors: Map<Long, String> = emptyMap(),
    /** History rows the run produced: one opens that row's detail, otherwise the History list. */
    val historyIds: List<Long> = emptyList(),
)

data class PreviewRuleGroup(
    val ruleId: Long,
    val ruleName: String,
    val operationMode: OperationMode,
    val results: List<PreviewFileResult>,
)

/**
 * The previewed rule groups the sheet's Run button executes: each has something to do, and its rule
 * still exists and is enabled. Used by both the button's enabled state and [RulesViewModel.runPreviewedRules]
 * so they can't disagree. [enabledRuleIds] must cover every rule, not the group-filtered list on
 * screen: a launcher shortcut can preview a rule the active group filter hides.
 */
internal fun PreviewState.runnableRuleGroups(enabledRuleIds: Set<Long>): List<PreviewRuleGroup> =
    ruleGroups.filter { ruleGroup ->
        ruleGroup.ruleId in enabledRuleIds && ruleGroup.results.any { result -> !result.wouldSkip }
    }

internal fun enabledRuleIds(rules: List<Rule>): Set<Long> =
    rules
        .asSequence()
        .filter { rule -> rule.isEnabled }
        .map { rule -> rule.id }
        .toSet()

/**
 * The full "My order" after a drag in a possibly group-filtered list: the visible rules, in their new
 * [visibleReordered] order, take the slots they held in [allInMyOrder]; rules the filter hides keep
 * their places. With no filter (every rule visible) the dragged order is the whole order.
 */
internal fun mergeVisibleRuleOrder(
    allInMyOrder: List<Rule>,
    visibleReordered: List<Rule>,
): List<Rule> {
    if (visibleReordered.size >= allInMyOrder.size) return visibleReordered
    val visibleIds = visibleReordered.map { rule -> rule.id }.toSet()
    val queue = ArrayDeque(visibleReordered)
    return allInMyOrder.map { existing ->
        if (existing.id in visibleIds && queue.isNotEmpty()) queue.removeFirst() else existing
    }
}

/**
 * A rule's group while its preview is still scanning: no results yet, but the operation is known,
 * so the sheet's action button reads Move / Copy / Delete from the first frame.
 */
private fun Rule.toPendingPreviewGroup() = PreviewRuleGroup(ruleId = id, ruleName = name, operationMode = operationMode, results = emptyList())

enum class RuleFolderIssueSeverity {
    WARNING,
    ERROR,
}

sealed interface RulesRunNavigation {
    data class HistoryDetail(
        val historyId: Long,
    ) : RulesRunNavigation

    data object HistoryList : RulesRunNavigation
}

/**
 * Pending confirmation for a manual run that would permanently delete files. Surfaced to the UI so
 * the user must explicitly confirm before an irreversible delete rule executes. Scheduled runs do
 * not go through this path and are unaffected.
 */
data class PendingDeleteConfirmation(
    val fileCount: Int,
    val sampleFileNames: List<String>,
)

/** How many affected file names to preview in the delete-confirmation dialog. */
private const val DELETE_CONFIRM_SAMPLE_SIZE = 5
private const val DELETE_CONFIRMATION_MAX_AGE_MS = 300_000L

/**
 * Builds the delete confirmation for a manual run: flattens each delete rule's simulated results,
 * keeps only files that would actually be removed (not skipped), and returns null when nothing
 * would be deleted — so no confirmation is shown and the run proceeds normally. Pure and
 * module-internal for unit testing without a full ViewModel harness.
 */
internal fun deleteConfirmationFor(
    deleteRuleResults: List<List<PreviewFileResult>>,
    sampleSize: Int = DELETE_CONFIRM_SAMPLE_SIZE,
): PendingDeleteConfirmation? {
    val affected = deleteRuleResults.flatten().filter { result -> !result.wouldSkip }
    if (affected.isEmpty()) return null
    return PendingDeleteConfirmation(
        fileCount = affected.size,
        sampleFileNames = affected.take(sampleSize).map { it.fileName },
    )
}

/** Where the sole in-run Cancel control is shown for manual runs. */
sealed interface ManualRunCancelAnchor {
    data object None : ManualRunCancelAnchor

    data class SingleRule(
        val ruleId: Long,
    ) : ManualRunCancelAnchor

    data object RunSelectedBar : ManualRunCancelAnchor
}

/** Active group filter for the Rules screen list. */
sealed interface RuleGroupFilter {
    data object All : RuleGroupFilter

    data class Group(
        val name: String,
    ) : RuleGroupFilter

    data object Ungrouped : RuleGroupFilter
}

/** A sorted rules list together with the sort selection that produced it. */
private data class SortedRules(
    val rules: List<Rule>,
    val sortKey: HistorySortKey,
    val sortDirection: HistorySortDirection,
)

data class RulesUiState(
    val rules: List<Rule> = emptyList(),
    val allRulesCount: Int = 0,
    /** Every enabled rule, whatever the group filter: the preview sheet's Run check (see runnableRuleGroups). */
    val enabledRuleIds: Set<Long> = emptySet(),
    val availableGroups: List<String> = emptyList(),
    val groupRuleCounts: Map<String, Int> = emptyMap(),
    val ungroupedRuleCount: Int = 0,
    val activeGroupFilter: RuleGroupFilter = RuleGroupFilter.All,
    val staleRuleIds: Set<Long> = emptySet(),
    val staleRuleWarningIds: Set<Long> = emptySet(),
    val staleRuleErrorIds: Set<Long> = emptySet(),
    val swipeStartToEnd: SwipeAction = SwipeAction.EDIT,
    val swipeEndToStart: SwipeAction = SwipeAction.DELETE,
    val primaryRuleAction: PrimaryRuleAction = PrimaryRuleAction.PREVIEW,
    val selectedRuleIds: Set<Long> = emptySet(),
    val selectedRulesCommonGroup: String? = null,
    /** Whether any selected rule is in a group (the group sheet offers Remove from group only then). */
    val selectedRulesHaveGroup: Boolean = false,
    val selectedRulesHasDelete: Boolean = false,
    val selectedRulesHasEnabled: Boolean = false,
    val progressMap: Map<Long, RunProgress> = emptyMap(),
    val isRunning: Boolean = false,
    val manualRunCancelAnchor: ManualRunCancelAnchor = ManualRunCancelAnchor.None,
    val previewState: PreviewState? = null,
    val isCompactMode: Boolean = false,
    val cardModeOverrides: Set<Long> = emptySet(),
    val sortKey: HistorySortKey = HistorySortKey.LAST_RAN,
    val sortDirection: HistorySortDirection = HistorySortDirection.DESCENDING,
)

@HiltViewModel
class RulesViewModel
    @Inject
    constructor(
        private val ruleRepository: RuleRepository,
        private val runHistoryRepository: RunHistoryRepository,
        private val scheduleRulesUseCase: ScheduleRulesUseCase,
        private val executeRulesUseCase: ExecuteRulesUseCase,
        private val simulateRuleUseCase: SimulateRuleUseCase,
        private val rulesAutoExportTrigger: RulesAutoExportTrigger,
        private val userPreferencesRepository: UserPreferencesRepository,
        private val appShortcutsManager: AppShortcutsManager,
        private val pendingShortcutRepository: PendingShortcutRepository,
        private val fileOperationRepository: FileOperationRepository,
        private val manualRunForegroundCoordinator: ManualRunForegroundCoordinator,
        private val ruleGroupFilterStore: RuleGroupFilterStore,
        @param:ApplicationContext private val appContext: Context,
        @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
    ) : ViewModel() {
        // Eagerly so Room query starts before the UI renders, preventing an empty-state flash on cold start.
        private val _rules: StateFlow<List<Rule>> =
            ruleRepository
                .getAllRules()
                .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

        private val _staleRuleIssues = MutableStateFlow<Map<Long, RuleFolderIssueSeverity>>(emptyMap())
        private val _selectedRuleIds = MutableStateFlow<Set<Long>>(emptySet())
        private val _progressMap = MutableStateFlow<Map<Long, RunProgress>>(emptyMap())
        private val _previewState = MutableStateFlow<PreviewState?>(null)
        private var previewJob: Job? = null
        private var previewRequestId = 0L

        // Every previewed rule's scanned file list from the open preview, so the sheet's Move / Copy /
        // Delete button acts on exactly the files it listed (see runPreviewedRules). Reset with every
        // preview request.
        private var previewPreparedEntries: Map<Long, List<FileEntry>> = emptyMap()
        private var previewPreparedAtMillis = 0L
        private val _manualRunCancelAnchor = MutableStateFlow<ManualRunCancelAnchor>(ManualRunCancelAnchor.None)

        // A manual run deferred pending the user's delete confirmation, plus the confirmation shown
        // to the UI. Kept out of the main uiState combine (mirrors _manualRunCancelAnchor's pattern).
        private var pendingManualRun: PendingManualRun? = null
        private var deleteConfirmationJob: Job? = null
        private var deleteConfirmationRequestId = 0L
        private val _pendingDeleteConfirmation = MutableStateFlow<PendingDeleteConfirmation?>(null)
        val pendingDeleteConfirmation: StateFlow<PendingDeleteConfirmation?> = _pendingDeleteConfirmation.asStateFlow()

        private val rulesCompactModeFlow =
            userPreferencesRepository.preferencesFlow
                .map { prefs -> prefs.rulesCompactMode }
                .stateIn(
                    viewModelScope,
                    SharingStarted.WhileSubscribed(5_000),
                    AppPreferences.DEFAULT.rulesCompactMode,
                )

        private val rulesSortPreferencesFlow =
            userPreferencesRepository.preferencesFlow
                .map { prefs -> prefs.rulesSortKey to prefs.rulesSortDirection }
                .stateIn(
                    viewModelScope,
                    SharingStarted.WhileSubscribed(5_000),
                    AppPreferences.DEFAULT.rulesSortKey to AppPreferences.DEFAULT.rulesSortDirection,
                )

        // The sort selection travels with the list it produced. Reading the selection from a second
        // subscription to the preferences flow let combine() pair a freshly changed sort key with the
        // previously sorted list, so the UI was told "My order" while holding name-sorted rules.
        private val sortedRulesFlow =
            combine(
                _rules,
                rulesSortPreferencesFlow,
            ) { rules, sortParams ->
                val (sortKey, sortDirection) = sortParams
                SortedRules(
                    rules = sortRulesList(rules, sortKey, sortDirection),
                    sortKey = sortKey,
                    sortDirection = sortDirection,
                )
            }

        val uiState: StateFlow<RulesUiState> =
            combine(
                sortedRulesFlow,
                _staleRuleIssues,
                userPreferencesRepository.preferencesFlow,
                _selectedRuleIds,
            ) { sortedRules, staleIssues, prefs, selected ->
                val staleWarningIds =
                    staleIssues
                        .filterValues { it == RuleFolderIssueSeverity.WARNING }
                        .keys
                val staleErrorIds =
                    staleIssues
                        .filterValues { it == RuleFolderIssueSeverity.ERROR }
                        .keys
                RulesUiState(
                    rules = sortedRules.rules,
                    staleRuleIds = staleIssues.keys,
                    staleRuleWarningIds = staleWarningIds,
                    staleRuleErrorIds = staleErrorIds,
                    swipeStartToEnd = prefs.swipeStartToEnd,
                    swipeEndToStart = prefs.swipeEndToStart,
                    primaryRuleAction = prefs.primaryRuleAction,
                    selectedRuleIds = selected,
                    sortKey = sortedRules.sortKey,
                    sortDirection = sortedRules.sortDirection,
                )
            }.combine(_progressMap) { state, progress ->
                state.copy(progressMap = progress, isRunning = progress.values.any { !it.isComplete })
            }.combine(_previewState) { state, preview -> state.copy(previewState = preview) }
                .combine(rulesCompactModeFlow) { state, compact ->
                    state.copy(isCompactMode = compact)
                }.combine(_rules) { state, rules ->
                    state.copy(
                        cardModeOverrides =
                            rules
                                .filter { rule -> rule.cardModeOverride }
                                .map { rule -> rule.id }
                                .toSet(),
                    )
                }.combine(_manualRunCancelAnchor) { state, anchor ->
                    state.copy(manualRunCancelAnchor = anchor)
                }.combine(ruleGroupFilterStore.filter) { state, requestedFilter ->
                    val allRules = state.rules
                    val availableGroups =
                        allRules
                            .mapNotNull { it.groupName }
                            .distinct()
                            .sortedWith(String.CASE_INSENSITIVE_ORDER)
                    val groupRuleCounts =
                        allRules
                            .mapNotNull { it.groupName }
                            .groupingBy { it }
                            .eachCount()
                    val ungroupedCount = allRules.count { it.groupName == null }
                    val effectiveFilter = requestedFilter.resolvedFor(allRules)
                    val filteredRules =
                        when (effectiveFilter) {
                            RuleGroupFilter.All -> allRules
                            is RuleGroupFilter.Group -> allRules.filter { it.groupName == effectiveFilter.name }
                            RuleGroupFilter.Ungrouped -> allRules.filter { it.groupName == null }
                        }
                    val selectedRules = allRules.filter { rule -> rule.id in state.selectedRuleIds }
                    state.copy(
                        rules = filteredRules,
                        selectedRulesCommonGroup =
                            selectedRules
                                .map { rule -> rule.groupName }
                                .distinct()
                                .singleOrNull(),
                        selectedRulesHaveGroup = selectedRules.any { rule -> rule.groupName != null },
                        selectedRulesHasDelete = selectedRules.any { rule -> rule.operationMode == OperationMode.DELETE },
                        selectedRulesHasEnabled = selectedRules.any { rule -> rule.isEnabled },
                        allRulesCount = allRules.size,
                        enabledRuleIds = enabledRuleIds(allRules),
                        availableGroups = availableGroups,
                        groupRuleCounts = groupRuleCounts,
                        ungroupedRuleCount = ungroupedCount,
                        activeGroupFilter = effectiveFilter,
                    )
                }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RulesUiState())

        private val _navigateAfterRun = MutableSharedFlow<RulesRunNavigation>(extraBufferCapacity = 1)
        val navigateAfterRun = _navigateAfterRun.asSharedFlow()

        private val _deleteUndoEvent = MutableSharedFlow<DeleteUndoEvent>(extraBufferCapacity = 1)
        val deleteUndoEvent = _deleteUndoEvent.asSharedFlow()

        private val _duplicateUndoEvent = MutableSharedFlow<DuplicateUndoEvent>(extraBufferCapacity = 1)
        val duplicateUndoEvent = _duplicateUndoEvent.asSharedFlow()

        // One-shot snackbar messages: a Channel (not a StateFlow) so each message is delivered
        // exactly once — no replay on rotation, and identical/rapid messages aren't conflated.
        private val _userMessages = Channel<String>(Channel.BUFFERED)
        val userMessages: Flow<String> = _userMessages.receiveAsFlow()

        private var manualRunJob: Job? = null
        private val manualRunJobLock = Any()

        private fun postUserMessage(message: String) {
            _userMessages.trySend(message)
        }

        /**
         * Clears the folder readability cache and recomputes which rules lack access.
         * Call when returning to the rules list (e.g. after re-granting SAF permission) because
         * [folderPathsSignature] does not change when only permissions change.
         */
        fun refreshStaleFolderAccess() {
            viewModelScope.launch(ioDispatcher) {
                fileOperationRepository.invalidateAccessCache()
                val prefs = userPreferencesRepository.preferencesFlow.first()
                val filesystemAccessEnabled = isFilesystemAccessEffective(prefs.folderAccessMode)
                _staleRuleIssues.value = computeStaleRuleIssues(_rules.value, filesystemAccessEnabled)
            }
        }

        fun cancelManualRun() {
            viewModelScope.launch {
                val toCancel =
                    synchronized(manualRunJobLock) {
                        val current = manualRunJob
                        manualRunJob = null
                        current
                    }
                toCancel?.cancel(CancellationException("User cancelled"))
                toCancel?.join()
                _manualRunCancelAnchor.value = ManualRunCancelAnchor.None
                manualRunForegroundCoordinator.setManualRunActive(false)
                if (toCancel == null) {
                    clearRunProgressOnly()
                }
            }
        }

        init {
            viewModelScope.launch {
                var lastFolderSignature: FolderSignature? = null
                combine(_rules, userPreferencesRepository.preferencesFlow) { ruleList, prefs ->
                    Triple(
                        ruleList,
                        folderPathsSignature(ruleList, prefs.folderAccessMode),
                        isFilesystemAccessEffective(prefs.folderAccessMode),
                    )
                }.collect { (ruleList, signature, filesystemAccessEnabled) ->
                    if (signature != lastFolderSignature) {
                        lastFolderSignature = signature
                        _staleRuleIssues.value =
                            withContext(ioDispatcher) {
                                computeStaleRuleIssues(ruleList, filesystemAccessEnabled)
                            }
                    }
                }
            }
            _rules.onEach { appShortcutsManager.updateShortcuts(it) }.launchIn(viewModelScope)
        }

        override fun onCleared() {
            // The group filter lives in a singleton only so the rule editor can read it; it still
            // lasts as long as this list does (leaving the app and coming back starts on All).
            ruleGroupFilterStore.setFilter(RuleGroupFilter.All)
        }

        /**
         * Opens the preview sheet for a rule launched from a launcher shortcut. Collected by
         * RulesScreen (not from init) so a request is only consumed while the sheet can actually
         * show; AppNavigation brings the Rules tab forward first.
         */
        suspend fun previewPendingShortcutRules() {
            pendingShortcutRepository.pendingPreviewRuleId
                .combine(_rules) { pendingRuleId, rules -> pendingRuleId to rules }
                .collect { (pendingRuleId, rules) ->
                    val ruleId = pendingRuleId ?: return@collect
                    val rule = rules.find { it.id == ruleId }
                    if (rule == null) {
                        if (rules.isNotEmpty()) {
                            pendingShortcutRepository.clearPendingPreviewRule()
                        }
                        return@collect
                    }
                    pendingShortcutRepository.clearPendingPreviewRule()
                    startPreview(rule)
                }
        }

        /** Scans [rule] for the preview sheet, keeping its file list for [runPreviewedRules]. */
        private suspend fun simulateForPreview(
            rule: Rule,
            preparedEntries: MutableMap<Long, List<FileEntry>>,
        ): List<PreviewFileResult> {
            val prepared = simulateRuleUseCase.prepare(rule)
            preparedEntries[rule.id] = prepared.fileEntries
            return prepared.previewResults
        }

        private fun beginPreviewRequest(): Long {
            previewJob?.cancel()
            previewRequestId += 1
            previewPreparedEntries = emptyMap()
            previewPreparedAtMillis = 0L
            return previewRequestId
        }

        fun startPreview(rule: Rule) {
            val requestId = beginPreviewRequest()
            previewJob =
                viewModelScope.launch {
                    if (DevMockFileMove.isMockRule(rule)) {
                        if (previewRequestId != requestId) return@launch
                        _previewState.value =
                            PreviewState(
                                isLoading = false,
                                results = mockFileMovePreviewResults(),
                                ruleGroups =
                                    listOf(
                                        PreviewRuleGroup(
                                            ruleId = rule.id,
                                            ruleName = rule.name,
                                            operationMode = OperationMode.MOVE,
                                            results = mockFileMovePreviewResults(),
                                        ),
                                    ),
                            )
                        return@launch
                    }
                    if (previewRequestId != requestId) return@launch
                    _previewState.value =
                        PreviewState(
                            isLoading = true,
                            ruleGroups = listOf(rule.toPendingPreviewGroup()),
                        )
                    val scanStartedAtMillis = System.currentTimeMillis()
                    val preparedEntries = mutableMapOf<Long, List<FileEntry>>()
                    val results = simulateForPreview(rule, preparedEntries)
                    if (previewRequestId != requestId) return@launch
                    previewPreparedEntries = preparedEntries
                    previewPreparedAtMillis = scanStartedAtMillis
                    _previewState.value =
                        PreviewState(
                            isLoading = false,
                            results = results,
                            ruleGroups =
                                listOf(
                                    PreviewRuleGroup(
                                        ruleId = rule.id,
                                        ruleName = rule.name,
                                        operationMode = rule.operationMode,
                                        results = results,
                                    ),
                                ),
                        )
                }
        }

        fun startPreviewSelected() {
            val selectedRules = _rules.value.filter { rule -> rule.id in _selectedRuleIds.value }
            if (selectedRules.isEmpty()) return
            val requestId = beginPreviewRequest()
            previewJob =
                viewModelScope.launch {
                    if (previewRequestId != requestId) return@launch
                    _previewState.value =
                        PreviewState(
                            isLoading = true,
                            ruleGroups = selectedRules.map { rule -> rule.toPendingPreviewGroup() },
                        )
                    val scanStartedAtMillis = System.currentTimeMillis()
                    val preparedEntries = mutableMapOf<Long, List<FileEntry>>()
                    val ruleGroups =
                        selectedRules.map { rule ->
                            val results =
                                if (DevMockFileMove.isMockRule(rule)) {
                                    mockFileMovePreviewResults()
                                } else {
                                    simulateForPreview(rule, preparedEntries)
                                }
                            PreviewRuleGroup(
                                ruleId = rule.id,
                                ruleName = rule.name,
                                operationMode = rule.operationMode,
                                results = results,
                            )
                        }
                    if (previewRequestId != requestId) return@launch
                    previewPreparedEntries = preparedEntries
                    previewPreparedAtMillis = scanStartedAtMillis
                    _previewState.value =
                        PreviewState(
                            isLoading = false,
                            results = ruleGroups.flatMap { it.results },
                            ruleGroups = ruleGroups,
                        )
                }
        }

        fun dismissPreview() {
            beginPreviewRequest()
            previewJob = null
            _previewState.value = null
        }

        /**
         * The only manual-run entry point from the Rules screen: every manual run goes through the
         * preview sheet first, and the sheet is the confirmation. So the run acts on exactly the files
         * the preview listed, never a rescan: one that changed since is refused rather than processed
         * unseen, and one that appeared since is left for the next run. For delete rules that also
         * stands in for the separate delete dialog (the sheet says "permanently deleted" and its button
         * reads Delete in the error color); a preview older than [DELETE_CONFIRMATION_MAX_AGE_MS]
         * falls back to that dialog's fresh scan.
         */
        fun runSelectedNow() {
            if (uiState.value.isRunning) return
            val selectedRules = _rules.value.filter { rule -> rule.id in _selectedRuleIds.value }
            if (selectedRules.isEmpty()) return
            if (selectedRules.any { rule -> rule.operationMode == OperationMode.DELETE }) {
                startPreviewSelected()
                return
            }
            val enabledSelected = selectedRules.filter { rule -> rule.isEnabled }
            if (enabledSelected.isEmpty()) return
            clearSelection()
            enqueueManualRun(
                rules = enabledSelected,
                anchor = ManualRunCancelAnchor.RunSelectedBar,
                useCache = false,
            )
        }

        fun runRuleNow(rule: Rule) {
            if (!rule.isEnabled || uiState.value.isRunning) return
            if (rule.operationMode == OperationMode.DELETE) {
                startPreview(rule)
                return
            }
            enqueueManualRun(
                rules = listOf(rule),
                anchor = ManualRunCancelAnchor.SingleRule(rule.id),
                useCache = false,
            )
        }

        fun runPreviewedRules() {
            val preview = _previewState.value ?: return
            if (preview.run != null) return
            val rulesById = _rules.value.associateBy { rule -> rule.id }
            val rulesToRun =
                preview
                    .runnableRuleGroups(enabledRuleIds(_rules.value))
                    .mapNotNull { ruleGroup -> rulesById[ruleGroup.ruleId] }
            if (rulesToRun.isEmpty()) return

            val preparedEntries = previewPreparedEntries
            val previewAgeMillis = System.currentTimeMillis() - previewPreparedAtMillis
            // The sheet that started the run; any later preview request or dismissal changes it, so the
            // run's events stop reaching a sheet that is gone (see updateSheetRun).
            val sheetRunToken = previewRequestId
            val anchor =
                if (rulesToRun.size == 1) {
                    ManualRunCancelAnchor.SingleRule(rulesToRun.first().id)
                } else {
                    ManualRunCancelAnchor.RunSelectedBar
                }
            val deleteRuleIds =
                rulesToRun
                    .filter { rule -> rule.operationMode == OperationMode.DELETE }
                    .map { rule -> rule.id }
            val previewConfirmsDeletes =
                deleteRuleIds.isNotEmpty() &&
                    previewAgeMillis <= DELETE_CONFIRMATION_MAX_AGE_MS &&
                    deleteRuleIds.all { ruleId -> ruleId in preparedEntries }
            if (deleteRuleIds.isNotEmpty() && !previewConfirmsDeletes) {
                // Preview too old to stand as the delete confirmation: close the sheet and fall back to
                // the delete dialog's fresh scan; that run shows on the rule card as before.
                dismissPreview()
                enqueueManualRun(rulesToRun, anchor, useCache = true)
                return
            }
            beginSheetRun(rulesToRun)
            invalidateDeleteConfirmation()
            startManualRun(
                rules = rulesToRun,
                anchor = anchor,
                useCache = true,
                // Every rule but the dev-options mock (which simulates its own files) has its list here.
                preparedFileEntriesByRuleId = preparedEntries,
                sheetRunToken = sheetRunToken,
            )
        }

        private fun beginSheetRun(rules: List<Rule>) {
            _previewState.update { state ->
                state?.copy(run = PreviewSheetRun(ruleIds = rules.map { rule -> rule.id }.toSet()))
            }
        }

        /**
         * Applies [transform] to the sheet's run if the sheet that started it ([sheetRunToken]) is still
         * open. Returns false when it isn't - the caller then falls back to the pre-sheet behavior.
         */
        private fun updateSheetRun(
            sheetRunToken: Long?,
            transform: (PreviewSheetRun) -> PreviewSheetRun,
        ): Boolean {
            if (sheetRunToken == null || sheetRunToken != previewRequestId) return false
            var applied = false
            _previewState.update { state ->
                val run = state?.run ?: return@update state
                applied = true
                state.copy(run = transform(run))
            }
            return applied
        }

        /** The open sheet's run if [sheetRunToken] started it, else null (see [updateSheetRun]). */
        private fun activeSheetRun(sheetRunToken: Long?): PreviewSheetRun? {
            if (sheetRunToken == null || sheetRunToken != previewRequestId) return null
            return _previewState.value?.run
        }

        /**
         * Drops [file]'s spinner if it is still showing one: a file whose Finished event never came
         * (interrupted by Cancel, or its rule failed mid-file) would otherwise spin forever.
         */
        private fun PreviewRunFileStatuses.clearInProgress(file: PreviewRunFile?) {
            if (file != null && this[file.ruleId, file.sourcePath] == PreviewFileRunStatus.IN_PROGRESS) {
                remove(file)
            }
        }

        /**
         * O(1) per event: the status store is written in place and only the per-rule tally and the
         * current file are copied. The write happens outside [updateSheetRun]'s transform, which a
         * contended StateFlow update may run more than once.
         */
        private fun recordSheetFileEvent(
            sheetRunToken: Long?,
            event: RunFileEvent,
        ) {
            val run = activeSheetRun(sheetRunToken) ?: return
            val file = PreviewRunFile(event.ruleId, event.sourceUri)
            when (event) {
                is RunFileEvent.Started -> {
                    // Files run one at a time, so a previous file still marked in progress never finished.
                    run.fileStatuses.clearInProgress(run.currentFile)
                    run.fileStatuses.put(file, PreviewFileRunStatus.IN_PROGRESS)
                    updateSheetRun(sheetRunToken) { current ->
                        current.copy(currentFile = file, revision = current.revision + 1)
                    }
                }

                is RunFileEvent.Finished -> {
                    val status =
                        when {
                            event.file.skipped -> PreviewFileRunStatus.SKIPPED
                            event.file.success -> PreviewFileRunStatus.DONE
                            else -> PreviewFileRunStatus.FAILED
                        }
                    val replaced = run.fileStatuses.put(file, status)
                    updateSheetRun(sheetRunToken) { current ->
                        val tally =
                            (current.tallies[event.ruleId] ?: PreviewRuleRunTally())
                                .adjusted(replaced, -1)
                                .adjusted(status, +1)
                        current.copy(
                            tallies = current.tallies + (event.ruleId to tally),
                            currentFile = current.currentFile.takeUnless { it == file },
                            revision = current.revision + 1,
                        )
                    }
                }
            }
        }

        /** Ends the sheet's run with [outcome]; false if the sheet is gone (caller navigates instead). */
        private fun finishSheetRun(
            sheetRunToken: Long?,
            outcome: PreviewSheetRunOutcome,
        ): Boolean {
            activeSheetRun(sheetRunToken)?.let { run -> run.fileStatuses.clearInProgress(run.currentFile) }
            return updateSheetRun(sheetRunToken) { run ->
                run.copy(currentFile = null, revision = run.revision + 1, outcome = outcome)
            }
        }

        fun isCardExpanded(
            ruleId: Long,
            compact: Boolean,
            overrides: Set<Long>,
        ): Boolean = if (compact) ruleId in overrides else ruleId !in overrides

        fun toggleCardExpansion(ruleId: Long) {
            viewModelScope.launch {
                val rule = _rules.value.firstOrNull { it.id == ruleId } ?: return@launch
                ruleRepository.updateCardModeOverride(ruleId, !rule.cardModeOverride)
            }
        }

        fun toggleGlobalViewMode() {
            viewModelScope.launch {
                userPreferencesRepository.setRulesCompactMode(!rulesCompactModeFlow.value)
                ruleRepository.clearCardModeOverrides()
            }
        }

        fun toggleSelection(ruleId: Long) {
            _selectedRuleIds.update { current ->
                if (ruleId in current) current - ruleId else current + ruleId
            }
        }

        fun clearSelection() {
            _selectedRuleIds.value = emptySet()
        }

        fun selectAll() {
            _selectedRuleIds.value =
                uiState.value.rules
                    .map { it.id }
                    .toSet()
        }

        fun setGroupFilter(filter: RuleGroupFilter) {
            if (ruleGroupFilterStore.filter.value != filter) {
                ruleGroupFilterStore.setFilter(filter)
                _selectedRuleIds.value = emptySet()
            }
        }

        fun setRuleGroup(
            ruleId: Long,
            groupName: String?,
        ) = viewModelScope.launch(ioDispatcher) {
            ruleRepository.updateRuleGroup(ruleId, existingGroupSpelling(groupName))
            rulesAutoExportTrigger.maybeExportAfterRuleChange()
        }

        fun setRulesGroup(
            ruleIds: Set<Long>,
            groupName: String?,
        ) = viewModelScope.launch(ioDispatcher) {
            ruleRepository.updateRulesGroup(ruleIds, existingGroupSpelling(groupName))
            rulesAutoExportTrigger.maybeExportAfterRuleChange()
            _selectedRuleIds.value = emptySet()
        }

        /**
         * [groupName] as an existing group spells it, if one matches ignoring case: typing "work" when
         * "Work" exists joins "Work" rather than starting a second group that looks the same.
         */
        private fun existingGroupSpelling(groupName: String?): String? {
            val trimmed = groupName?.trim()?.takeIf { it.isNotEmpty() } ?: return null
            return existingRuleGroupSpelling(trimmed, _rules.value)
        }

        fun setSort(
            sortKey: HistorySortKey,
            sortDirection: HistorySortDirection,
        ) = viewModelScope.launch {
            userPreferencesRepository.setRulesSort(sortKey, sortDirection)
        }

        fun deleteSelected() =
            viewModelScope.launch {
                val toDelete = _rules.value.filter { it.id in _selectedRuleIds.value }
                toDelete.forEach { rule ->
                    scheduleRulesUseCase.cancelRule(rule)
                    ruleRepository.moveRuleToTrash(rule.id)
                }
                rulesAutoExportTrigger.maybeExportAfterRuleChange()
                clearSelection()
                if (toDelete.isNotEmpty()) _deleteUndoEvent.emit(DeleteUndoEvent(toDelete))
            }

        fun clearRunProgressOnly() {
            _progressMap.value = emptyMap()
        }

        fun toggleEnabled(
            rule: Rule,
            enabled: Boolean,
        ) = viewModelScope.launch {
            val updated = rule.copy(isEnabled = enabled)
            ruleRepository.updateRule(updated)
            if (enabled) {
                scheduleRulesUseCase.scheduleRule(updated)
            } else {
                scheduleRulesUseCase.cancelRule(updated)
            }
            rulesAutoExportTrigger.maybeExportAfterRuleChange()
        }

        fun deleteRule(rule: Rule) =
            viewModelScope.launch {
                scheduleRulesUseCase.cancelRule(rule)
                ruleRepository.moveRuleToTrash(rule.id)
                rulesAutoExportTrigger.maybeExportAfterRuleChange()
                _deleteUndoEvent.emit(DeleteUndoEvent(listOf(rule)))
            }

        fun undoDelete(rules: List<Rule>) =
            viewModelScope.launch {
                rules.forEach { rule ->
                    ruleRepository.restoreRuleFromTrash(rule.id)
                    if (rule.isEnabled && rule.schedule != null) {
                        scheduleRulesUseCase.scheduleRule(rule)
                    }
                }
                rulesAutoExportTrigger.maybeExportAfterRuleChange()
            }

        private data class PendingManualRun(
            val rules: List<Rule>,
            val anchor: ManualRunCancelAnchor,
            val useCache: Boolean,
            val preparedFileEntriesByRuleId: Map<Long, List<FileEntry>>,
            val preparedAtMillis: Long,
        )

        /**
         * Entry point for every manual run. If any rule in the batch permanently deletes files, this
         * defers to a user confirmation (see [requestDeleteConfirmation]) before anything runs;
         * otherwise it starts immediately. Scheduled runs never reach here, so they stay automatic.
         */
        private fun enqueueManualRun(
            rules: List<Rule>,
            anchor: ManualRunCancelAnchor,
            useCache: Boolean = false,
        ) {
            if (rules.isEmpty()) return
            if (rules.any { it.operationMode == OperationMode.DELETE }) {
                requestDeleteConfirmation(rules, anchor, useCache)
                return
            }
            invalidateDeleteConfirmation()
            startManualRun(rules, anchor, useCache)
        }

        /**
         * Simulates the delete rules in [rules] to count/sample the files that would be permanently
         * removed, then raises a [PendingDeleteConfirmation] for the UI. If nothing would be deleted,
         * the run proceeds normally (its history row records "No changes").
         */
        private fun requestDeleteConfirmation(
            rules: List<Rule>,
            anchor: ManualRunCancelAnchor,
            useCache: Boolean,
        ) {
            invalidateDeleteConfirmation()
            val requestId = deleteConfirmationRequestId
            val scanStartedAtMillis = System.currentTimeMillis()
            deleteConfirmationJob =
                viewModelScope.launch {
                    val preparedFileEntriesByRuleId = mutableMapOf<Long, List<FileEntry>>()
                    val deleteRuleResults =
                        try {
                            rules
                                .filter { it.operationMode == OperationMode.DELETE }
                                .map { rule ->
                                    val preparedSimulation = simulateRuleUseCase.prepare(rule)
                                    preparedFileEntriesByRuleId[rule.id] = preparedSimulation.fileEntries
                                    preparedSimulation.previewResults
                                }
                        } catch (error: CancellationException) {
                            throw error
                        } catch (error: Exception) {
                            if (deleteConfirmationRequestId == requestId) {
                                DiagnosticLog.record(appContext, "Delete confirmation scan failed", error)
                                postUserMessage(appContext.getString(R.string.rule_delete_confirmation_scan_failed))
                            }
                            return@launch
                        }
                    if (deleteConfirmationRequestId != requestId) return@launch

                    val confirmation = deleteConfirmationFor(deleteRuleResults)
                    if (confirmation == null) {
                        // Nothing to delete; run normally.
                        startManualRun(rules, anchor, useCache)
                        return@launch
                    }
                    pendingManualRun =
                        PendingManualRun(
                            rules = rules,
                            anchor = anchor,
                            useCache = useCache,
                            preparedFileEntriesByRuleId = preparedFileEntriesByRuleId,
                            preparedAtMillis = scanStartedAtMillis,
                        )
                    _pendingDeleteConfirmation.value = confirmation
                }
        }

        /** Proceeds with a delete run the user confirmed via the [PendingDeleteConfirmation] dialog. */
        fun confirmPendingDelete() {
            val pending = pendingManualRun ?: return
            if (System.currentTimeMillis() - pending.preparedAtMillis > DELETE_CONFIRMATION_MAX_AGE_MS) {
                invalidateDeleteConfirmation()
                requestDeleteConfirmation(
                    rules = pending.rules,
                    anchor = pending.anchor,
                    useCache = pending.useCache,
                )
                return
            }
            invalidateDeleteConfirmation()
            startManualRun(
                rules = pending.rules,
                anchor = pending.anchor,
                useCache = pending.useCache,
                preparedFileEntriesByRuleId = pending.preparedFileEntriesByRuleId,
            )
        }

        /** Cancels a pending delete run without deleting anything. */
        fun dismissPendingDelete() {
            invalidateDeleteConfirmation()
        }

        private fun invalidateDeleteConfirmation() {
            deleteConfirmationRequestId += 1
            deleteConfirmationJob?.cancel()
            deleteConfirmationJob = null
            pendingManualRun = null
            _pendingDeleteConfirmation.value = null
        }

        /**
         * Runs [rules] in-process for immediate start. [ManualRunForegroundService] starts while
         * the app is still foregrounded so the same run can continue if the app backgrounds.
         *
         * Uses a [CoroutineStart.LAZY] job so the slot can be updated before the previous runner is
         * cancelled and joined, avoiding overlapping executions and stale [manualRunJob] identity.
         */
        private fun startManualRun(
            rules: List<Rule>,
            anchor: ManualRunCancelAnchor,
            useCache: Boolean = false,
            preparedFileEntriesByRuleId: Map<Long, List<FileEntry>> = emptyMap(),
            sheetRunToken: Long? = null,
        ) {
            if (rules.isEmpty()) return
            viewModelScope.launch {
                val newJob =
                    viewModelScope.launch(start = CoroutineStart.LAZY) {
                        val selfJob = coroutineContext[Job]!!
                        manualRunForegroundCoordinator.setManualRunActive(true)
                        _manualRunCancelAnchor.value = anchor
                        _progressMap.value =
                            rules.associate { rule ->
                                rule.id to
                                    RunProgress(
                                        ruleId = rule.id,
                                        ruleName = rule.name,
                                        progress = 0f,
                                    )
                            }
                        var runCompleted = false
                        val ruleErrors = mutableMapOf<Long, String>()
                        try {
                            // Every rule passed in runs; nothing here re-checks whether it has work. The
                            // preview sheet only offers rules it found work for, but by run time there
                            // can still be none (the listed files are gone, or the delete dialog's fresh
                            // scan came back empty). That run is still real, so like a scheduled run that
                            // matched nothing it earns a "No changes" history row and a last-run time.
                            val onFileEvent = { event: RunFileEvent -> recordSheetFileEvent(sheetRunToken, event) }
                            val onProgress = { progress: RunProgress ->
                                _progressMap.update { current -> current + (progress.ruleId to progress) }
                                val error = progress.error
                                if (progress.isComplete && error != null && error != RunProgress.ERROR_CANCELLED) {
                                    ruleErrors[progress.ruleId] = error
                                }
                            }
                            // In the given (sheet) order; the dev-options mock rule takes its simulated
                            // path but is otherwise one more rule in the batch.
                            val results =
                                executeSequentially(rules) { rule ->
                                    if (DevMockFileMove.isMockRule(rule)) {
                                        executeMockFileMoveRule(rule, onFileEvent, onProgress)
                                    } else {
                                        executeRulesUseCase(
                                            listOf(rule),
                                            TriggerType.MANUAL,
                                            useCache = useCache,
                                            preparedFileEntriesByRuleId = preparedFileEntriesByRuleId,
                                            onFileEvent = onFileEvent,
                                            onProgress = onProgress,
                                        ).single()
                                    }
                                }
                            val shownInSheet =
                                finishSheetRun(
                                    sheetRunToken,
                                    PreviewSheetRunOutcome(
                                        cancelled = false,
                                        ruleErrors = ruleErrors.toMap(),
                                        historyIds = results.map { result -> result.historyId },
                                    ),
                                )
                            // The sheet shows the outcome itself; only a run whose sheet was dismissed
                            // still navigates to History the pre-sheet way.
                            when {
                                shownInSheet -> {}

                                results.size == 1 -> {
                                    _navigateAfterRun.emit(
                                        RulesRunNavigation.HistoryDetail(results.first().historyId),
                                    )
                                }

                                results.isNotEmpty() -> {
                                    _navigateAfterRun.emit(RulesRunNavigation.HistoryList)
                                }
                            }
                            runCompleted = true
                        } catch (_: CancellationException) {
                            // History finalized inside ExecuteRulesUseCase
                            finishSheetRun(
                                sheetRunToken,
                                PreviewSheetRunOutcome(cancelled = true, ruleErrors = ruleErrors.toMap()),
                            )
                        } finally {
                            manualRunForegroundCoordinator.setManualRunActive(false)
                            synchronized(manualRunJobLock) {
                                if (manualRunJob === selfJob) {
                                    manualRunJob = null
                                }
                            }
                            _manualRunCancelAnchor.value = ManualRunCancelAnchor.None
                            clearRunProgressOnly()
                            if (runCompleted) {
                                clearSelection()
                            }
                        }
                    }
                val previousJob =
                    synchronized(manualRunJobLock) {
                        val old = manualRunJob
                        manualRunJob = newJob
                        old
                    }
                previousJob?.cancel()
                previousJob?.cancelAndJoin()
                newJob.start()
            }
        }

        /**
         * The dev-options mock rule's stand-in for a real rule run: walks [mockLargeFileNames] with a
         * delay per file instead of touching storage, reporting progress, file events and history the
         * way [ExecuteRulesUseCase] does for a real rule, so it can run alone or inside a batch.
         */
        private suspend fun executeMockFileMoveRule(
            rule: Rule,
            onFileEvent: (RunFileEvent) -> Unit,
            onProgress: (RunProgress) -> Unit,
        ): RunResult {
            val fileNames = mockLargeFileNames()
            val startedAt = System.currentTimeMillis()
            val historyId =
                runHistoryRepository.startRun(
                    ruleId = rule.id,
                    ruleName = rule.name,
                    triggerType = TriggerType.MANUAL,
                    operationMode = OperationMode.MOVE,
                )
            try {
                fileNames.forEachIndexed { index, fileName ->
                    val sourceUri = DevMockFileMove.sourceUri(fileName)
                    onProgress(
                        RunProgress(
                            ruleId = rule.id,
                            ruleName = rule.name,
                            progress = index.toFloat() / fileNames.size.toFloat(),
                            currentFileName = fileName,
                            filesMoved = index,
                            totalFiles = fileNames.size,
                        ),
                    )
                    onFileEvent(RunFileEvent.Started(rule.id, sourceUri))
                    delay(DevMockFileMove.FILE_OPERATION_DELAY_MILLIS)
                    onFileEvent(
                        RunFileEvent.Finished(
                            ruleId = rule.id,
                            sourceUri = sourceUri,
                            file =
                                FileMoved(
                                    fileName = fileName,
                                    sourceUri = sourceUri,
                                    destinationUri = DevMockFileMove.destinationUri(fileName),
                                    fileSizeBytes = DevMockFileMove.FILE_SIZE_BYTES,
                                    success = true,
                                ),
                        ),
                    )
                }
            } catch (e: CancellationException) {
                // Same as a real rule: the history row is closed out even though the job is cancelled.
                withContext(NonCancellable) {
                    runHistoryRepository.finishRunUserCancelled(historyId, fileNames.size)
                }
                onProgress(
                    RunProgress(rule.id, rule.name, 1f, isComplete = true, error = RunProgress.ERROR_CANCELLED),
                )
                throw e
            }
            val completedAt = System.currentTimeMillis()
            val result =
                RunResult(
                    ruleId = rule.id,
                    ruleName = rule.name,
                    historyId = historyId,
                    filesMoved =
                        fileNames.mapIndexed { index, fileName ->
                            FileMoved(
                                fileName = fileName,
                                sourceUri = DevMockFileMove.sourceUri(fileName),
                                destinationUri = DevMockFileMove.destinationUri(fileName),
                                fileSizeBytes = DevMockFileMove.FILE_SIZE_BYTES,
                                movedAt = startedAt + ((completedAt - startedAt) * (index + 1) / fileNames.size),
                                success = true,
                            )
                        },
                    startedAt = startedAt,
                    completedAt = completedAt,
                )
            runHistoryRepository.completeRun(result)
            onProgress(
                RunProgress(
                    ruleId = rule.id,
                    ruleName = rule.name,
                    progress = 1f,
                    currentFileName = fileNames.lastOrNull().orEmpty(),
                    filesMoved = fileNames.size,
                    totalFiles = fileNames.size,
                    isComplete = true,
                ),
            )
            return result
        }

        fun duplicateRule(rule: Rule) =
            viewModelScope.launch {
                if (DevMockFileMove.isMockRule(rule)) return@launch
                val copy =
                    rule.copy(
                        id = 0,
                        name = "${rule.name} (copy)",
                        isEnabled = false,
                        // The copy has never run, so it must not inherit the original's run time
                        // and sort under "last run" as though it had.
                        lastRunStartedAt = null,
                    )
                val copyRuleId = ruleRepository.saveRule(copy)
                rulesAutoExportTrigger.maybeExportAfterRuleChange()
                _duplicateUndoEvent.emit(DuplicateUndoEvent(copyRuleId, copy.name))
            }

        /**
         * Removes a duplicate outright rather than trashing it: the copy is seconds old and was
         * never run or scheduled (duplicates start disabled), so Trash would only hold clutter.
         */
        fun undoDuplicate(event: DuplicateUndoEvent) =
            viewModelScope.launch {
                ruleRepository.deleteRuleForever(event.copyRuleId)
                rulesAutoExportTrigger.maybeExportAfterRuleChange()
            }

        private fun mockLargeFileNames(): List<String> =
            appContext.resources
                .getStringArray(R.array.dev_options_mock_large_file_names)
                .toList()

        private fun mockFileMovePreviewResults(): List<PreviewFileResult> =
            mockLargeFileNames().map { fileName ->
                PreviewFileResult(
                    fileName = fileName,
                    sourcePath = DevMockFileMove.sourceUri(fileName),
                    simulatedDestPath = DevMockFileMove.destinationUri(fileName),
                    wouldSkip = false,
                    wouldOverwrite = false,
                    renamedTo = null,
                    sizeBytes = DevMockFileMove.FILE_SIZE_BYTES,
                )
            }

        private data class FolderSignature(
            val ruleIds: List<Long>,
            val sourcePaths: List<List<String>>,
            val destPaths: List<String>,
            val suppressFlags: List<Boolean>,
            val accessMode: FolderAccessMode,
            val isExternalStorageManager: Boolean,
        )

        private fun folderPathsSignature(
            ruleList: List<Rule>,
            folderAccessMode: FolderAccessMode,
        ): FolderSignature {
            val sorted = ruleList.sortedBy { it.id }
            return FolderSignature(
                ruleIds = sorted.map { it.id },
                sourcePaths = sorted.map { it.sourceFolderPaths.sorted() },
                destPaths = sorted.map { it.destinationFolderPath },
                suppressFlags = sorted.map { it.suppressMissingSourceFolderCardWarning },
                accessMode = folderAccessMode,
                isExternalStorageManager = Environment.isExternalStorageManager(),
            )
        }

        private fun computeStaleRuleIssues(
            ruleList: List<Rule>,
            filesystemAccessEnabled: Boolean,
        ): Map<Long, RuleFolderIssueSeverity> =
            ruleList
                .mapNotNull { rule ->
                    ruleFolderIssueSeverity(rule, filesystemAccessEnabled)?.let { severity -> rule.id to severity }
                }.toMap()

        /**
         * Stale banner on the rule list card. Honors [Rule.suppressMissingSourceFolderCardWarning] only
         * when every problem is an [FolderAccessResult.Unavailable] on a **source** path; destination
         * issues and permission denials always show.
         */
        private fun ruleFolderIssueSeverity(
            rule: Rule,
            filesystemAccessEnabled: Boolean,
        ): RuleFolderIssueSeverity? {
            if (DevMockFileMove.isMockRule(rule)) return null
            val sourceIssues =
                rule.sourceFolderPaths
                    .mapNotNull { path ->
                        val result = fileOperationRepository.resolveFolderAccess(path, filesystemAccessEnabled)
                        if (result == FolderAccessResult.Accessible) null else path to result
                    }.toMap()
            val destinationIssue =
                rule.destinationFolderPath
                    .takeIf { it.isNotBlank() }
                    ?.let { path ->
                        fileOperationRepository
                            .resolveFolderAccess(path, filesystemAccessEnabled)
                            .takeIf { it != FolderAccessResult.Accessible }
                    }
            val assessment =
                assessRuleFolderAccess(
                    sourceIssues = sourceIssues,
                    destinationIssue = destinationIssue,
                    isBlockedLocation = ::isFolderPathAllFilesAccessLocationForRules,
                )
            return when (assessment.severity) {
                RuleFolderSeverity.ERROR -> {
                    RuleFolderIssueSeverity.ERROR
                }

                // Amber source warnings are the only severity the per-rule preference can hide.
                RuleFolderSeverity.WARNING -> {
                    if (rule.suppressMissingSourceFolderCardWarning) null else RuleFolderIssueSeverity.WARNING
                }

                RuleFolderSeverity.NONE -> {
                    null
                }
            }
        }

        private fun sortRulesList(
            rules: List<Rule>,
            sortKey: HistorySortKey,
            sortDirection: HistorySortDirection,
        ): List<Rule> {
            when (sortKey) {
                HistorySortKey.MY_ORDER -> {
                    return rules.sortedWith(compareBy({ it.sortOrder }, { it.id }))
                }

                HistorySortKey.LAST_RAN -> {
                    // A rule that has never run counts as the oldest thing in the list: newest-first
                    // sinks it to the bottom, oldest-first floats it to the top. Rules that tie fall
                    // back to the user's own order rather than to the rule name, which made this sort
                    // indistinguishable from "Rule name (A to Z)".
                    //
                    // One direction is the reverse of the other, so the second is built by reversing
                    // the first instead of re-sorting with a flipped comparator. Flipping only the
                    // timestamp comparison leaves tied rules in the same relative order in both
                    // directions, and the list then doesn't read as reversed at all.
                    val newestFirst =
                        rules.sortedWith(
                            compareByDescending<Rule> { it.lastRunStartedAt ?: Long.MIN_VALUE }
                                .then(compareBy<Rule>({ it.sortOrder }, { it.id })),
                        )
                    return if (sortDirection == HistorySortDirection.ASCENDING) {
                        newestFirst.reversed()
                    } else {
                        newestFirst
                    }
                }

                HistorySortKey.RULE_NAME -> {
                    val sorted =
                        rules.sortedWith(
                            compareBy(String.CASE_INSENSITIVE_ORDER) { it.name },
                        )
                    return if (sortDirection == HistorySortDirection.DESCENDING) sorted.reversed() else sorted
                }
            }
        }

        fun persistMyOrder(ordered: List<Rule>) =
            viewModelScope.launch(ioDispatcher) {
                persistSortOrderIndices(ordered)
                rulesAutoExportTrigger.maybeExportAfterRuleChange()
            }

        /**
         * Persists [ordered] as [Rule.sortOrder] indices. Optionally switches the rules list sort to
         * [HistorySortKey.MY_ORDER] after IO so Room emits updated rows before the UI treats order as canonical.
         */
        fun applyDraggedOrder(
            ordered: List<Rule>,
            alsoSwitchSortToMyOrder: Boolean,
        ) = viewModelScope.launch(ioDispatcher) {
            val allInMyOrder = sortRulesList(_rules.value, HistorySortKey.MY_ORDER, HistorySortDirection.ASCENDING)
            persistSortOrderIndices(mergeVisibleRuleOrder(allInMyOrder, ordered))
            rulesAutoExportTrigger.maybeExportAfterRuleChange()
            if (alsoSwitchSortToMyOrder) {
                userPreferencesRepository.setRulesSort(
                    HistorySortKey.MY_ORDER,
                    HistorySortDirection.ASCENDING,
                )
            }
        }

        private suspend fun persistSortOrderIndices(ordered: List<Rule>) {
            ruleRepository.persistOrderedSortIndices(ordered)
        }
    }
