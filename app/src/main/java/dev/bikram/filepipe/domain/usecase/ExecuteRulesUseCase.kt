package dev.bikram.filepipe.domain.usecase

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.bikram.filepipe.data.preferences.UserPreferencesRepository
import dev.bikram.filepipe.data.repository.DestinationFolderCache
import dev.bikram.filepipe.data.repository.FileEntry
import dev.bikram.filepipe.data.repository.FileOperationRepository
import dev.bikram.filepipe.data.repository.RuleRepository
import dev.bikram.filepipe.data.repository.RunHistoryRepository
import dev.bikram.filepipe.data.repository.canonicalIdentity
import dev.bikram.filepipe.data.repository.matchesExtensions
import dev.bikram.filepipe.data.repository.normalizeSourcePath
import dev.bikram.filepipe.data.storage.isFilesystemAccessEffective
import dev.bikram.filepipe.diagnostics.DiagnosticLog
import dev.bikram.filepipe.domain.model.FileMoved
import dev.bikram.filepipe.domain.model.OperationMode
import dev.bikram.filepipe.domain.model.Rule
import dev.bikram.filepipe.domain.model.RunFileEvent
import dev.bikram.filepipe.domain.model.RunProgress
import dev.bikram.filepipe.domain.model.RunResult
import dev.bikram.filepipe.domain.model.TriggerType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.coroutines.yield
import javax.inject.Inject

internal suspend fun <Input, Output> executeSequentially(
    inputs: List<Input>,
    executeInput: suspend (Input) -> Output,
): List<Output> {
    val outputs = ArrayList<Output>(inputs.size)
    for (input in inputs) {
        outputs += executeInput(input)
    }
    return outputs
}

class ExecuteRulesUseCase
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
        private val fileOperationRepository: FileOperationRepository,
        private val runHistoryRepository: RunHistoryRepository,
        private val ruleRepository: RuleRepository,
        private val userPreferencesRepository: UserPreferencesRepository,
        private val sidecarResolver: SidecarResolver,
    ) {
        suspend operator fun invoke(
            rules: List<Rule>,
            triggerType: TriggerType,
            useCache: Boolean = false,
            preparedFileEntriesByRuleId: Map<Long, List<FileEntry>> = emptyMap(),
            // Kept before onProgress so callers' trailing lambda still binds to onProgress.
            onFileEvent: (RunFileEvent) -> Unit = {},
            onProgress: (RunProgress) -> Unit = {},
        ): List<RunResult> =
            executeSequentially(rules) { rule ->
                executeRule(
                    rule = rule,
                    triggerType = triggerType,
                    useCache = useCache,
                    preparedFileEntries = preparedFileEntriesByRuleId[rule.id],
                    onFileEvent = onFileEvent,
                    onProgress = onProgress,
                )
            }

        private suspend fun scanMatchingFiles(
            rule: Rule,
            useCache: Boolean,
            filesystemAccessEnabled: Boolean,
        ): List<FileEntry> =
            rule.sourceFolderPaths
                .distinctBy { path -> normalizeSourcePath(path, filesystemAccessEnabled) }
                .flatMap { sourcePath ->
                    fileOperationRepository.listMatchingFiles(
                        folderUriString = sourcePath,
                        extensions = rule.fileExtensions,
                        scanSubdirectories = rule.scanSubdirectories,
                        filenamePattern = rule.filenamePattern,
                        minFileSizeBytes = rule.minFileSizeBytes,
                        maxFileSizeBytes = rule.maxFileSizeBytes,
                        minAgeDays = rule.minAgeDays,
                        maxAgeDays = rule.maxAgeDays,
                        excludePatterns = rule.excludePatterns,
                        filesystemAccessEnabled = filesystemAccessEnabled,
                        orientation = rule.orientation,
                        isRegexPattern = rule.isRegexPattern,
                        isExcludeRegexPattern = rule.isExcludeRegexPattern,
                        useCache = useCache,
                        // Never rescan the destination when it sits inside a recursively scanned source.
                        excludedFolderUriString =
                            rule.destinationFolderPath.takeIf { rule.operationMode != OperationMode.DELETE },
                    )
                }.distinctBy { entry -> entry.canonicalIdentity() }

        private suspend fun executeRule(
            rule: Rule,
            triggerType: TriggerType,
            useCache: Boolean,
            preparedFileEntries: List<FileEntry>?,
            onFileEvent: (RunFileEvent) -> Unit,
            onProgress: (RunProgress) -> Unit,
        ): RunResult {
            val startedAt = System.currentTimeMillis()
            ruleRepository.markRuleRan(rule.id, startedAt)
            val historyId = runHistoryRepository.startRun(rule.id, rule.name, triggerType, rule.operationMode)

            onProgress(RunProgress(rule.id, rule.name, 0f, totalFiles = 0))

            val allFiles = mutableListOf<FileMoved>()
            var totalPlanned = 0
            var completedSuccessfulMoves = 0
            // Destination folders this run created. Named for the persisted field, which predates
            // moves being swept too (renaming it would change a DB column and a backup JSON key).
            val copyCreatedDestFolders: MutableSet<String> = linkedSetOf()
            val destinationFolderCache = DestinationFolderCache()

            try {
                val filesystemAccessEnabled =
                    isFilesystemAccessEffective(userPreferencesRepository.preferencesFlow.first().folderAccessMode)
                // Collect all matching files across all source folders
                val fileEntries =
                    preparedFileEntries
                        // Prepared by the preview, which already added the sidecars.
                        ?.distinctBy { entry -> entry.canonicalIdentity() }
                        ?: sidecarResolver
                            .withSidecars(
                                rule = rule,
                                primaries = scanMatchingFiles(rule, useCache, filesystemAccessEnabled),
                                filesystemAccessEnabled = filesystemAccessEnabled,
                            ).also { resolution ->
                                if (resolution.skippedSharedSidecars.isNotEmpty()) {
                                    DiagnosticLog.record(
                                        context,
                                        "Sidecars left in place because another media file shares their name: " +
                                            "ruleId=${rule.id}, count=${resolution.skippedSharedSidecars.size}",
                                    )
                                }
                            }.entries

                val total = fileEntries.size
                var lastPrimaryTransferred = false
                totalPlanned = total
                fileEntries.forEachIndexed { index, entry ->
                    val destinationEntry =
                        if (rule.recreateDestinationSubfolders) {
                            entry
                        } else {
                            entry.copy(relativeParentSegments = emptyList())
                        }
                    yield()
                    onProgress(
                        RunProgress(
                            ruleId = rule.id,
                            ruleName = rule.name,
                            progress = index.toFloat() / total.coerceAtLeast(1),
                            currentFileName = entry.name,
                            filesMoved = completedSuccessfulMoves,
                            totalFiles = total,
                        ),
                    )
                    val sourceKey = entry.uri.toString()
                    // Sidecars are the entries the rule's own extensions don't match; each follows its media file.
                    val isSidecar = !matchesExtensions(entry.name, rule.fileExtensions)
                    onFileEvent(RunFileEvent.Started(rule.id, sourceKey))

                    val result =
                        if (isSidecar && !lastPrimaryTransferred) {
                            // The file this sidecar belongs to was skipped or failed. Moving the sidecar
                            // alone would separate the pair, so it stays beside its media file.
                            FileMoved(
                                fileName = entry.name,
                                sourceUri = sourceKey,
                                destinationUri = "",
                                fileSizeBytes = entry.size,
                                relativeParentSegments = entry.relativeParentSegments,
                                success = true,
                                skipped = true,
                            )
                        } else {
                            fileOperationRepository.moveFile(
                                sourceEntry = destinationEntry,
                                destFolderUriString = rule.destinationFolderPath,
                                conflictPolicy = rule.conflictPolicy,
                                operationMode = rule.operationMode,
                                // Recorded for moves as well as copies: undoing either empties the
                                // destination subfolders the run created, and undo can only sweep
                                // folders it knows the run is responsible for.
                                destFoldersCreatedCollector =
                                    if (rule.operationMode == OperationMode.DELETE) {
                                        null
                                    } else {
                                        copyCreatedDestFolders
                                    },
                                filesystemAccessEnabled = filesystemAccessEnabled,
                                // Prepared entries are a list the user confirmed (the delete dialog, or the
                                // preview sheet for any mode): a file that changed since is refused, not acted on.
                                requireUnchangedSource = preparedFileEntries != null,
                                destinationFolderCache = destinationFolderCache,
                            )
                        }
                    if (!isSidecar) lastPrimaryTransferred = result.success && !result.skipped
                    // Job may be cancelled as soon as moveFile returns; record the outcome so undo/history match disk.
                    withContext(NonCancellable) {
                        allFiles.add(result)
                        if (result.success && !result.skipped) {
                            completedSuccessfulMoves++
                        }
                        onFileEvent(RunFileEvent.Finished(rule.id, sourceKey, result))
                    }
                }
            } catch (e: CancellationException) {
                withContext(NonCancellable) {
                    if (allFiles.isEmpty()) {
                        runHistoryRepository.finishRunUserCancelled(historyId, totalPlanned)
                    } else {
                        val completedAt = System.currentTimeMillis()
                        runHistoryRepository.completeRunUserCancelledPartial(
                            RunResult(
                                ruleId = rule.id,
                                ruleName = rule.name,
                                historyId = historyId,
                                filesMoved = allFiles,
                                startedAt = startedAt,
                                completedAt = completedAt,
                                copyCreatedDestFolderUris = copyCreatedDestFolders.toList(),
                            ),
                            totalPlanned = totalPlanned,
                        )
                    }
                }
                onProgress(
                    RunProgress(
                        rule.id,
                        rule.name,
                        1f,
                        isComplete = true,
                        error = RunProgress.ERROR_CANCELLED,
                    ),
                )
                throw e
            } catch (e: Exception) {
                val result =
                    RunResult(
                        ruleId = rule.id,
                        ruleName = rule.name,
                        historyId = historyId,
                        filesMoved = allFiles,
                        startedAt = startedAt,
                        completedAt = System.currentTimeMillis(),
                        copyCreatedDestFolderUris = copyCreatedDestFolders.toList(),
                    )
                runHistoryRepository.completeRun(result)
                DiagnosticLog.record(
                    context,
                    "Rule execution failed: ruleId=${rule.id}, trigger=$triggerType, planned=$totalPlanned, completed=${allFiles.size}",
                    e,
                )
                onProgress(
                    RunProgress(rule.id, rule.name, 1f, isComplete = true, error = e.message),
                )
                return result
            }

            val completedAt = System.currentTimeMillis()
            val result =
                RunResult(
                    ruleId = rule.id,
                    ruleName = rule.name,
                    historyId = historyId,
                    filesMoved = allFiles,
                    startedAt = startedAt,
                    completedAt = completedAt,
                    copyCreatedDestFolderUris = copyCreatedDestFolders.toList(),
                )
            // One scan request per touched directory, after the run rather than per file, so other
            // apps see the moves. SAF transfers need none — the provider reindexes both sides itself.
            fileOperationRepository.flushMediaScans()
            runHistoryRepository.completeRun(result)
            if (result.totalFailed > 0) {
                DiagnosticLog.record(
                    context,
                    "Rule execution completed with file failures: ruleId=${rule.id}, trigger=$triggerType, moved=${result.totalMoved}, failed=${result.totalFailed}",
                )
            }

            onProgress(
                RunProgress(
                    ruleId = rule.id,
                    ruleName = rule.name,
                    progress = 1f,
                    filesMoved = result.totalMoved,
                    totalFiles = allFiles.size,
                    isComplete = true,
                ),
            )

            return result
        }
    }
