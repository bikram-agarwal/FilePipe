package dev.bikram.filepipe.ui.screens.rules

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Badge
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SelectableDropdownMenuItem
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.takeOrElse
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import dev.bikram.filepipe.R
import dev.bikram.filepipe.data.preferences.PrimaryRuleAction
import dev.bikram.filepipe.data.preferences.SwipeAction
import dev.bikram.filepipe.data.preferences.materialSymbolName
import dev.bikram.filepipe.devtools.DevMockFileMove
import dev.bikram.filepipe.domain.model.HistorySortDirection
import dev.bikram.filepipe.domain.model.HistorySortKey
import dev.bikram.filepipe.domain.model.OperationMode
import dev.bikram.filepipe.domain.model.Rule
import dev.bikram.filepipe.ui.common.AppBottomSheet
import dev.bikram.filepipe.ui.common.FilePipeMaterialRoundedSymbol
import dev.bikram.filepipe.ui.common.isLandscape
import dev.bikram.filepipe.ui.components.DeliberateSwipeRevealCard
import dev.bikram.filepipe.ui.components.FilePipeButton
import dev.bikram.filepipe.ui.components.FilePipeConfirmDialog
import dev.bikram.filepipe.ui.components.FilePipeDropdownMenuGroup
import dev.bikram.filepipe.ui.components.FilePipeFilledTonalButton
import dev.bikram.filepipe.ui.components.FilePipeFilledTonalIconButton
import dev.bikram.filepipe.ui.components.FilePipeFilterChip
import dev.bikram.filepipe.ui.components.FilePipeOutlinedButton
import dev.bikram.filepipe.ui.components.FilePipeSlidingSelectableDropdownMenuGroup
import dev.bikram.filepipe.ui.components.FilePipeTextButton
import dev.bikram.filepipe.ui.components.RuleCard
import dev.bikram.filepipe.ui.components.RuleCardAction
import dev.bikram.filepipe.ui.components.RuleCardFolderIssueSeverity
import dev.bikram.filepipe.ui.components.SwipeDismissCardDefaults
import dev.bikram.filepipe.ui.components.ThemeColoredEmptyRulesIllustration
import dev.bikram.filepipe.ui.components.displayPath
import dev.bikram.filepipe.ui.components.formatPreviewFileSize
import dev.bikram.filepipe.ui.components.previewSkipLabel
import dev.bikram.filepipe.ui.components.previewSourceFolderDisplayPath
import dev.bikram.filepipe.ui.components.previewSummaryLine
import dev.bikram.filepipe.ui.feedback.LocalHapticEnabled
import dev.bikram.filepipe.ui.feedback.performRejectHaptic
import dev.bikram.filepipe.ui.modifiers.progressiveBlurScrollableList
import dev.bikram.filepipe.ui.modifiers.rememberContentOverflowScrollEnabled
import dev.bikram.filepipe.ui.navigation.Screen
import dev.bikram.filepipe.ui.theme.LiquidGlassBackdropHost
import dev.bikram.filepipe.ui.theme.LocalGradientBackgroundColors
import dev.bikram.filepipe.ui.theme.LocalLiquidGlass
import dev.bikram.filepipe.ui.theme.LocalProgressiveBlurStyle
import dev.bikram.filepipe.ui.theme.LocalReducedMotion
import dev.bikram.filepipe.ui.theme.LocalSnackbarHostState
import dev.bikram.filepipe.ui.theme.LocalUseGradientBackground
import dev.bikram.filepipe.ui.theme.defaultLiquidGlassTint
import dev.bikram.filepipe.ui.theme.gradientOverlayTopAppBarColors
import dev.bikram.filepipe.ui.theme.reducedMotionAwareSpec
import dev.bikram.filepipe.ui.theme.reducedMotionEnterTransition
import dev.bikram.filepipe.ui.theme.reducedMotionExitTransition
import dev.bikram.filepipe.ui.theme.semanticSwipeBackground
import dev.bikram.filepipe.ui.theme.semanticSwipeIconTint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun RulesScreen(
    contentPadding: PaddingValues,
    onEditRule: (Long) -> Unit,
    onNavigateToHistoryDetail: (Long) -> Unit,
    onNavigateToHistoryList: () -> Unit,
    onNavigateToRuleHistory: (Long) -> Unit,
    activeRuleId: Long? = null,
    onActivateRuleInDetailPane: ((Long) -> Unit)? = null,
    onActivateRuleForPreviewInDetailPane: ((Long) -> Unit)? = null,
    showPendingNewRuleInDetailPane: Boolean = false,
    showSelectionActionBar: Boolean = true,
    suppressBottomBlur: Boolean = false,
    listStartPadding: Dp = 16.dp,
    listEndPadding: Dp = 16.dp,
    viewModel: RulesViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val rules = uiState.rules
    val allRulesCount = uiState.allRulesCount
    val availableGroups = uiState.availableGroups
    val groupRuleCounts = uiState.groupRuleCounts
    val ungroupedRuleCount = uiState.ungroupedRuleCount
    val activeGroupFilter = uiState.activeGroupFilter
    val showGroupFilterBar = availableGroups.isNotEmpty()
    val headerItemCount = (if (showGroupFilterBar) 1 else 0) + (if (showPendingNewRuleInDetailPane) 1 else 0)
    val sortKey = uiState.sortKey
    val sortDirection = uiState.sortDirection
    val selectedRuleIds = uiState.selectedRuleIds
    // While the preview sheet shows a run, that run's progress lives in the sheet only. Its cards pick
    // it up just if the sheet is dismissed mid-run (dismissing clears previewState, and with it this).
    val sheetRun = uiState.previewState?.run
    val sheetRunRuleIds = sheetRun?.ruleIds.orEmpty()
    val progressMap = uiState.progressMap - sheetRunRuleIds
    val isRunning = uiState.isRunning
    val manualRunCancelAnchor = uiState.manualRunCancelAnchor
    val isCompactMode = uiState.isCompactMode
    val cardModeOverrides = uiState.cardModeOverrides
    val swipeStartToEnd = uiState.swipeStartToEnd
    val swipeEndToStart = uiState.swipeEndToStart
    val primaryRuleAction = uiState.primaryRuleAction
    val staleRuleIds = uiState.staleRuleIds
    val staleRuleWarningIds = uiState.staleRuleWarningIds
    val staleRuleErrorIds = uiState.staleRuleErrorIds
    val previewState = uiState.previewState
    val context = LocalContext.current
    val resources = LocalResources.current

    var pendingDeleteSelected by remember { mutableStateOf(false) }
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var groupPickerTarget by remember { mutableStateOf<RuleGroupPickerTarget?>(null) }
    val snackbarHostState = LocalSnackbarHostState.current
    val internalStorageDisplayName = stringResource(R.string.filesystem_folder_picker_internal_storage)
    val sdCardDisplayName = stringResource(R.string.filesystem_folder_picker_sd_card)
    val hasSelection = selectedRuleIds.isNotEmpty()
    val lazyListState = rememberLazyListState()
    val density = LocalDensity.current
    val topAlphaMultiplier by remember(lazyListState) {
        derivedStateOf {
            if (lazyListState.firstVisibleItemIndex > 0) {
                1f
            } else {
                val offsetPx = lazyListState.firstVisibleItemScrollOffset.toFloat()
                val thresholdPx = with(density) { 24.dp.toPx() }
                (offsetPx / thresholdPx).coerceIn(0f, 1f)
            }
        }
    }
    val scrollBlurModifier =
        LocalProgressiveBlurStyle.current?.let { blurStyle ->
            Modifier.progressiveBlurScrollableList(
                blurStyle,
                topAlphaMultiplier = topAlphaMultiplier,
                bottomAlphaMultiplier = if (suppressBottomBlur) 0f else 1f,
            )
        } ?: Modifier
    val listScrollEnabled =
        rememberContentOverflowScrollEnabled(
            listState = lazyListState,
            additionalScrollEnabled = false,
            ignoredBottomPadding = 56.dp,
        )
    var reorderableRules by remember { mutableStateOf(rules) }
    var dragActuallyMoved by remember { mutableStateOf(false) }
    // A drag reorders the list locally before that order round-trips through the database, so the
    // local order has to win until the repository echoes it back. Every other emission adopts the
    // ViewModel's sorted list: re-sorts that keep the same sort mode (a run finishing under "Last
    // run", a rename under "Rule name", the stored sort preference replacing the startup default)
    // must not be discarded, or the list stays frozen in an order the sort menu no longer claims.
    var awaitingDraggedOrder by remember { mutableStateOf(false) }
    var lastSortSelection by remember { mutableStateOf<Pair<HistorySortKey, HistorySortDirection>?>(null) }
    LaunchedEffect(sortKey, sortDirection, rules) {
        val sortSelection = sortKey to sortDirection
        val sortSelectionChanged = lastSortSelection != null && lastSortSelection != sortSelection
        lastSortSelection = sortSelection
        if (rules.isEmpty()) {
            reorderableRules = emptyList()
            awaitingDraggedOrder = false
            return@LaunchedEffect
        }
        val draggedRuleIds = reorderableRules.map { it.id }
        val incomingRuleIds = rules.map { it.id }
        if (awaitingDraggedOrder && incomingRuleIds.toSet() == draggedRuleIds.toSet()) {
            if (incomingRuleIds == draggedRuleIds) {
                awaitingDraggedOrder = false
            }
            val freshByRuleId = rules.associateBy { it.id }
            reorderableRules = reorderableRules.mapNotNull { rule -> freshByRuleId[rule.id] }
            return@LaunchedEffect
        }
        awaitingDraggedOrder = false
        reorderableRules = rules
        if (sortSelectionChanged) {
            lazyListState.scrollToItem(0)
        }
    }
    val currentHeaderItemCount = rememberUpdatedState(headerItemCount)
    val reorderableLazyListState =
        rememberReorderableLazyListState(lazyListState) { from, to ->
            val offset = currentHeaderItemCount.value
            val fromRuleIndex = from.index - offset
            val toRuleIndex = to.index - offset
            if (fromRuleIndex in reorderableRules.indices && toRuleIndex in reorderableRules.indices) {
                dragActuallyMoved = true
                awaitingDraggedOrder = true
                reorderableRules =
                    reorderableRules.toMutableList().apply {
                        add(toRuleIndex, removeAt(fromRuleIndex))
                    }
            }
        }
    val sortKeyState = rememberUpdatedState(sortKey)

    LaunchedEffect(showPendingNewRuleInDetailPane) {
        if (showPendingNewRuleInDetailPane) {
            lazyListState.animateScrollToItem(0)
        }
    }

    BackHandler(enabled = hasSelection) {
        viewModel.clearSelection()
    }

    LaunchedEffect(viewModel) {
        viewModel.previewPendingShortcutRules()
    }

    LaunchedEffect(viewModel) {
        viewModel.navigateAfterRun.collect { target ->
            when (target) {
                is RulesRunNavigation.HistoryDetail -> onNavigateToHistoryDetail(target.historyId)
                is RulesRunNavigation.HistoryList -> onNavigateToHistoryList()
            }
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.deleteUndoEvent.collect { event ->
            val count = event.rules.size
            val label =
                if (count == 1) {
                    resources.getString(R.string.rule_moved_to_trash, event.rules.first().name)
                } else {
                    resources.getQuantityString(R.plurals.rules_moved_to_trash, count, count)
                }
            val result =
                snackbarHostState.showSnackbar(
                    message = label,
                    actionLabel = resources.getString(R.string.undo),
                    duration = SnackbarDuration.Long,
                )
            if (result == SnackbarResult.ActionPerformed) {
                viewModel.undoDelete(event.rules)
            }
        }
    }

    // Same Undo snackbar as deleting a rule.
    LaunchedEffect(viewModel) {
        viewModel.duplicateUndoEvent.collect { event ->
            val result =
                snackbarHostState.showSnackbar(
                    message = resources.getString(R.string.rule_duplicated, event.copyName),
                    actionLabel = resources.getString(R.string.undo),
                    duration = SnackbarDuration.Long,
                )
            if (result == SnackbarResult.ActionPerformed) {
                viewModel.undoDuplicate(event)
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.userMessages.collect { msg ->
            snackbarHostState.showSnackbar(
                message = msg,
                duration = SnackbarDuration.Short,
            )
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, viewModel, snackbarHostState) {
        val observer =
            LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_RESUME -> viewModel.refreshStaleFolderAccess()
                    Lifecycle.Event.ON_STOP -> snackbarHostState.currentSnackbarData?.dismiss()
                    else -> Unit
                }
            }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val liquidGlass = LocalLiquidGlass.current
    val useGradientBg = LocalUseGradientBackground.current
    val gradientBgColors = LocalGradientBackgroundColors.current
    val selectionBarBackdropBaseColor =
        if (useGradientBg) gradientBgColors.gradientBase else MaterialTheme.colorScheme.background
    val selectionBarBackdrop =
        rememberLayerBackdrop {
            drawRect(selectionBarBackdropBaseColor)
            drawContent()
        }
    val captureSelectionBarBackdrop =
        liquidGlass &&
            showSelectionActionBar &&
            (hasSelection || (isRunning && manualRunCancelAnchor == ManualRunCancelAnchor.RunSelectedBar))

    Scaffold(
        containerColor = if (useGradientBg) Color.Transparent else MaterialTheme.colorScheme.background,
        topBar = {
            Column(Modifier.fillMaxWidth()) {
                TopAppBar(
                    title = {},
                    colors = gradientOverlayTopAppBarColors(),
                    actions = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            if (showSelectionActionBar && hasSelection && !isRunning) {
                                Box(modifier = Modifier.size(48.dp)) {
                                    val selectAllLabel = stringResource(R.string.run_select_all)
                                    FilePipeFilledTonalIconButton(
                                        onClick = { viewModel.selectAll() },
                                        modifier = Modifier.align(Alignment.Center),
                                        tooltipLabel = selectAllLabel,
                                    ) {
                                        FilePipeMaterialRoundedSymbol(
                                            name = "select_all",
                                            contentDescription = selectAllLabel,
                                        )
                                    }
                                    Badge(
                                        modifier =
                                            Modifier
                                                .align(Alignment.BottomStart)
                                                .offset(x = 2.dp, y = (-2).dp),
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary,
                                    ) {
                                        Text(
                                            text = selectedRuleIds.size.toString(),
                                            style = MaterialTheme.typography.labelSmall,
                                        )
                                    }
                                }
                                val deselectAllLabel = stringResource(R.string.run_deselect_all)
                                FilePipeFilledTonalIconButton(
                                    onClick = { viewModel.clearSelection() },
                                    tooltipLabel = deselectAllLabel,
                                    colors =
                                        IconButtonDefaults.filledTonalIconButtonColors(
                                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        ),
                                ) {
                                    FilePipeMaterialRoundedSymbol(name = "deselect", contentDescription = deselectAllLabel)
                                }
                            } else {
                                Box(modifier = Modifier.size(48.dp)) {
                                    val sortLabel = stringResource(R.string.history_sort_menu)
                                    FilePipeFilledTonalIconButton(
                                        onClick = { sortMenuExpanded = true },
                                        modifier = Modifier.align(Alignment.Center),
                                        tooltipLabel = sortLabel,
                                    ) {
                                        FilePipeMaterialRoundedSymbol(
                                            name = "sort",
                                            contentDescription = sortLabel,
                                            autoMirror = true,
                                        )
                                    }
                                    RulesSortDropdown(
                                        expanded = sortMenuExpanded,
                                        onDismiss = { sortMenuExpanded = false },
                                        sortKey = sortKey,
                                        sortDirection = sortDirection,
                                        onSelect = { key, direction ->
                                            viewModel.setSort(key, direction)
                                            sortMenuExpanded = false
                                        },
                                    )
                                }
                                val expandCollapseLabel =
                                    if (isCompactMode) {
                                        stringResource(R.string.rules_expand_all)
                                    } else {
                                        stringResource(R.string.rules_collapse_all)
                                    }
                                FilePipeFilledTonalIconButton(
                                    onClick = { viewModel.toggleGlobalViewMode() },
                                    tooltipLabel = expandCollapseLabel,
                                ) {
                                    FilePipeMaterialRoundedSymbol(
                                        name = if (isCompactMode) "unfold_more" else "unfold_less",
                                        contentDescription = expandCollapseLabel,
                                    )
                                }
                            }
                        }
                    },
                )
            }
        },
        bottomBar = {
            when {
                showSelectionActionBar && isRunning && manualRunCancelAnchor == ManualRunCancelAnchor.RunSelectedBar -> {
                    Box(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(
                                    start = 16.dp,
                                    end = 16.dp,
                                    top = 8.dp,
                                    bottom = contentPadding.calculateBottomPadding() + 8.dp,
                                ),
                        contentAlignment = Alignment.Center,
                    ) {
                        val surfaceColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        LiquidGlassBackdropHost(
                            shape = MaterialTheme.shapes.full,
                            tintColor = defaultLiquidGlassTint(surfaceColor),
                            blurRadius = 8.dp,
                            refractionHeight = 12.dp,
                            refractionAmount = 24.dp,
                            backdrop = selectionBarBackdrop,
                        ) {
                            Surface(
                                shape = MaterialTheme.shapes.full,
                                color = if (liquidGlass) Color.Transparent else surfaceColor,
                                tonalElevation = if (liquidGlass) 0.dp else 3.dp,
                                shadowElevation = if (liquidGlass) 0.dp else 3.dp,
                            ) {
                                FilePipeOutlinedButton(
                                    onClick = { viewModel.cancelManualRun() },
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    shape = MaterialTheme.shapes.full,
                                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                                ) {
                                    Text(stringResource(R.string.cancel))
                                }
                            }
                        }
                    }
                }

                isRunning -> { }

                else -> {
                    val selectionBarSpatialSpec =
                        reducedMotionAwareSpec(
                            MaterialTheme.motionScheme.defaultSpatialSpec<androidx.compose.ui.unit.IntSize>(),
                        )
                    val selectionBarFadeInSpec =
                        reducedMotionAwareSpec(MaterialTheme.motionScheme.defaultEffectsSpec<Float>())
                    val selectionBarFadeOutSpec =
                        reducedMotionAwareSpec(MaterialTheme.motionScheme.fastEffectsSpec<Float>())
                    AnimatedVisibility(
                        visible = showSelectionActionBar && hasSelection,
                        enter =
                            reducedMotionEnterTransition(
                                expandVertically(animationSpec = selectionBarSpatialSpec) +
                                    fadeIn(animationSpec = selectionBarFadeInSpec),
                            ),
                        exit =
                            reducedMotionExitTransition(
                                shrinkVertically(animationSpec = selectionBarSpatialSpec) +
                                    fadeOut(animationSpec = selectionBarFadeOutSpec),
                            ),
                    ) {
                        Box(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = contentPadding.calculateBottomPadding() + 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            val selectionBarSurfaceColor = MaterialTheme.colorScheme.surfaceContainerHigh
                            LiquidGlassBackdropHost(
                                shape = MaterialTheme.shapes.full,
                                tintColor = defaultLiquidGlassTint(selectionBarSurfaceColor),
                                blurRadius = 8.dp,
                                refractionHeight = 12.dp,
                                refractionAmount = 24.dp,
                                backdrop = selectionBarBackdrop,
                            ) {
                                Surface(
                                    shape = MaterialTheme.shapes.full,
                                    color = if (liquidGlass) Color.Transparent else selectionBarSurfaceColor,
                                    tonalElevation = if (liquidGlass) 0.dp else 3.dp,
                                    shadowElevation = if (liquidGlass) 0.dp else 3.dp,
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        val cancelSelectionLabel = stringResource(R.string.run_cancel_selection)
                                        FilePipeFilledTonalIconButton(
                                            onClick = { viewModel.clearSelection() },
                                            tooltipLabel = cancelSelectionLabel,
                                            colors =
                                                IconButtonDefaults.filledTonalIconButtonColors(
                                                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                ),
                                        ) {
                                            FilePipeMaterialRoundedSymbol(name = "close", contentDescription = cancelSelectionLabel)
                                        }
                                        val deleteLabel = stringResource(R.string.delete)
                                        FilePipeFilledTonalIconButton(
                                            onClick = { pendingDeleteSelected = true },
                                            tooltipLabel = deleteLabel,
                                            colors =
                                                IconButtonDefaults.filledTonalIconButtonColors(
                                                    containerColor = MaterialTheme.colorScheme.errorContainer,
                                                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                                                ),
                                        ) {
                                            FilePipeMaterialRoundedSymbol(name = "delete", contentDescription = deleteLabel)
                                        }
                                        val groupActionLabel = stringResource(R.string.rule_card_group)
                                        FilePipeFilledTonalIconButton(
                                            onClick = { groupPickerTarget = uiState.selectionGroupPickerTarget() },
                                            tooltipLabel = groupActionLabel,
                                            colors =
                                                IconButtonDefaults.filledTonalIconButtonColors(
                                                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                ),
                                        ) {
                                            FilePipeMaterialRoundedSymbol(name = "stacks", contentDescription = groupActionLabel)
                                        }
                                        val selectedSupportsDirectRun = !uiState.selectedRulesHasDelete
                                        val selectedRunNowIsPrimary =
                                            selectedSupportsDirectRun && primaryRuleAction == PrimaryRuleAction.RUN_NOW
                                        val canRunSelectedNow = uiState.selectedRulesHasEnabled && !isRunning
                                        if (selectedSupportsDirectRun) {
                                            if (selectedRunNowIsPrimary) {
                                                val previewLabel = stringResource(R.string.preview_rule)
                                                FilePipeFilledTonalIconButton(
                                                    onClick = { viewModel.startPreviewSelected() },
                                                    tooltipLabel = previewLabel,
                                                    colors =
                                                        IconButtonDefaults.filledTonalIconButtonColors(
                                                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        ),
                                                ) {
                                                    FilePipeMaterialRoundedSymbol(name = "visibility", contentDescription = previewLabel)
                                                }
                                            } else {
                                                val runNowLabel = stringResource(R.string.run_now_rule)
                                                FilePipeFilledTonalIconButton(
                                                    onClick = { viewModel.runSelectedNow() },
                                                    enabled = canRunSelectedNow,
                                                    tooltipLabel = runNowLabel,
                                                    colors =
                                                        IconButtonDefaults.filledTonalIconButtonColors(
                                                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        ),
                                                ) {
                                                    FilePipeMaterialRoundedSymbol(name = "play_arrow", contentDescription = runNowLabel)
                                                }
                                            }
                                        }
                                        if (selectedRunNowIsPrimary) {
                                            FilePipeFilledTonalButton(
                                                onClick = { viewModel.runSelectedNow() },
                                                enabled = canRunSelectedNow,
                                                shape = MaterialTheme.shapes.full,
                                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                            ) {
                                                Text(
                                                    text = stringResource(R.string.run_now),
                                                    style = MaterialTheme.typography.labelLarge.copy(platformStyle = PlatformTextStyle(includeFontPadding = false)),
                                                    modifier = Modifier.align(Alignment.CenterVertically),
                                                )
                                                Spacer(Modifier.width(6.dp))
                                                FilePipeMaterialRoundedSymbol(
                                                    name = "play_arrow",
                                                    contentDescription = null,
                                                    size = 18.dp,
                                                    modifier = Modifier.offset(x = 1.dp).align(Alignment.CenterVertically),
                                                )
                                            }
                                        } else {
                                            FilePipeFilledTonalButton(
                                                onClick = { viewModel.startPreviewSelected() },
                                                shape = MaterialTheme.shapes.full,
                                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                            ) {
                                                Text(
                                                    text = stringResource(R.string.preview_title),
                                                    style = MaterialTheme.typography.labelLarge.copy(platformStyle = PlatformTextStyle(includeFontPadding = false)),
                                                    modifier = Modifier.align(Alignment.CenterVertically),
                                                )
                                                Spacer(Modifier.width(6.dp))
                                                FilePipeMaterialRoundedSymbol(
                                                    name = "visibility",
                                                    contentDescription = null,
                                                    size = 18.dp,
                                                    modifier = Modifier.offset(x = 1.dp).align(Alignment.CenterVertically),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        if (allRulesCount == 0 && !showPendingNewRuleInDetailPane) {
            RulesEmptyState(
                onAddRule = {
                    onEditRule(Screen.RuleDetail.NEW_RULE_ID)
                },
                modifier =
                    Modifier
                        .fillMaxSize(),
                // Clearances ride inside the scroll container (see RulesEmptyState) so
                // they never become a hard wall that clips the empty state.
                contentPadding =
                    PaddingValues(
                        top = innerPadding.calculateTopPadding(),
                        bottom =
                            innerPadding.calculateBottomPadding() +
                                contentPadding.calculateBottomPadding(),
                    ),
                showAddRuleAction = showSelectionActionBar,
            )
        } else {
            val reorderLongPressActive = !isRunning
            val bottomChromePadding =
                maxOf(
                    innerPadding.calculateBottomPadding(),
                    contentPadding.calculateBottomPadding(),
                )
            val listColumnPadding =
                PaddingValues(
                    start = listStartPadding,
                    end = listEndPadding,
                    top = innerPadding.calculateTopPadding() + 8.dp,
                    bottom = bottomChromePadding + 56.dp,
                )
            val listModifier =
                Modifier
                    .fillMaxSize()
                    .wrapContentWidth(Alignment.CenterHorizontally)
                    .widthIn(max = 720.dp)
                    .then(
                        if (captureSelectionBarBackdrop) {
                            Modifier.layerBackdrop(selectionBarBackdrop)
                        } else {
                            Modifier
                        },
                    ).then(scrollBlurModifier)

            LazyColumn(
                state = lazyListState,
                modifier = listModifier,
                contentPadding = listColumnPadding,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                userScrollEnabled = listScrollEnabled,
            ) {
                if (showGroupFilterBar) {
                    item(key = "group_filter_bar") {
                        RuleGroupFilterBar(
                            availableGroups = availableGroups,
                            groupRuleCounts = groupRuleCounts,
                            ungroupedRuleCount = ungroupedRuleCount,
                            activeFilter = activeGroupFilter,
                            onSelectFilter = { filter -> viewModel.setGroupFilter(filter) },
                            modifier = Modifier.animateItem(),
                        )
                    }
                }
                if (showPendingNewRuleInDetailPane) {
                    item(key = "pending_new_rule") {
                        PendingNewRuleCard(
                            onClick = {
                                onActivateRuleInDetailPane?.invoke(Screen.RuleDetail.NEW_RULE_ID)
                            },
                            modifier = Modifier.animateItem(),
                        )
                    }
                }
                items(reorderableRules, key = { it.id }) { rule ->
                    ReorderableItem(
                        reorderableLazyListState,
                        rule.id,
                        modifier = Modifier.animateItem(),
                    ) { isDragging ->
                        var suppressExpandAfterReorderLongPress by remember(rule.id) { mutableStateOf(false) }
                        val dragElevation by animateDpAsState(
                            targetValue = if (isDragging) 8.dp else 0.dp,
                            animationSpec =
                                reducedMotionAwareSpec(
                                    MaterialTheme.motionScheme.defaultSpatialSpec(),
                                ),
                            label = "ruleCardReorderShadow",
                        )
                        val reorderLongPressModifier =
                            if (reorderLongPressActive) {
                                Modifier.longPressDraggableHandle(
                                    onDragStarted = { _ ->
                                        dragActuallyMoved = false
                                        suppressExpandAfterReorderLongPress = true
                                    },
                                    onDragStopped = {
                                        if (!dragActuallyMoved) {
                                            viewModel.toggleSelection(rule.id)
                                        } else {
                                            viewModel.applyDraggedOrder(
                                                reorderableRules,
                                                alsoSwitchSortToMyOrder = sortKeyState.value != HistorySortKey.MY_ORDER,
                                            )
                                        }
                                        dragActuallyMoved = false
                                    },
                                )
                            } else {
                                Modifier
                            }
                        val isExpanded =
                            viewModel.isCardExpanded(rule.id, isCompactMode, cardModeOverrides)
                        val showInlineProgressCancel =
                            manualRunCancelAnchor is ManualRunCancelAnchor.SingleRule &&
                                manualRunCancelAnchor.ruleId == rule.id
                        // Rule-conflict warnings are applied inside RuleCard (memoized per rule);
                        // here we only surface stale/missing-folder state.
                        val folderIssueSeverity =
                            when {
                                rule.id in staleRuleErrorIds -> RuleCardFolderIssueSeverity.ERROR
                                rule.id in staleRuleWarningIds -> RuleCardFolderIssueSeverity.WARNING
                                else -> null
                            }
                        SwipeToDismissRuleCard(
                            rule = rule,
                            isSelected = rule.id in selectedRuleIds,
                            isActiveInDetailPane = !hasSelection && rule.id == activeRuleId,
                            isSelectionMode = hasSelection,
                            isExpanded = isExpanded,
                            progress = progressMap[rule.id],
                            hasStaleFolder = rule.id in staleRuleIds,
                            folderIssueSeverity = folderIssueSeverity,
                            onStaleWarningClick = { onEditRule(rule.id) },
                            swipeStartToEnd = swipeStartToEnd,
                            swipeEndToStart = swipeEndToStart,
                            primaryRuleAction = primaryRuleAction,
                            canRunNow = rule.isEnabled && !isRunning,
                            onRunNow = { viewModel.runRuleNow(rule) },
                            onToggleEnabled = { enabled -> viewModel.toggleEnabled(rule, enabled) },
                            onToggleSelectOrExpand = {
                                if (suppressExpandAfterReorderLongPress) {
                                    suppressExpandAfterReorderLongPress = false
                                } else if (hasSelection) {
                                    viewModel.toggleSelection(rule.id)
                                } else {
                                    onEditRule(rule.id)
                                }
                            },
                            onLongClick = {
                                viewModel.toggleSelection(rule.id)
                            },
                            onToggleExpansion = { viewModel.toggleCardExpansion(rule.id) },
                            onDelete = { viewModel.deleteRule(rule) },
                            onDuplicate = { viewModel.duplicateRule(rule) },
                            onCancelManualRun = { viewModel.cancelManualRun() },
                            showInlineProgressCancel = showInlineProgressCancel,
                            onPreviewRule = {
                                onActivateRuleForPreviewInDetailPane?.invoke(rule.id)
                                viewModel.startPreview(rule)
                            },
                            onViewHistory = { onNavigateToRuleHistory(rule.id) },
                            onAssignGroup = { groupPickerTarget = RuleGroupPickerTarget.SingleRule(rule) },
                            onLeadingLongClick =
                                if (reorderLongPressActive) {
                                    { viewModel.toggleSelection(rule.id) }
                                } else {
                                    null
                                },
                            reorderLongPressDrag = { reorderLongPressModifier },
                            suppressLongClickForReorder = reorderLongPressActive,
                            modifier = Modifier.shadow(dragElevation, MaterialTheme.shapes.medium),
                        )
                    }
                }
            }
        }
    }

    if (pendingDeleteSelected) {
        val count = selectedRuleIds.size
        FilePipeConfirmDialog(
            title = pluralStringResource(R.plurals.rules_move_to_trash_confirm_title, count, count),
            text = stringResource(R.string.rules_move_to_trash_confirm_message),
            confirmLabel = stringResource(R.string.move_to_trash),
            onConfirm = {
                viewModel.deleteSelected()
                pendingDeleteSelected = false
            },
            onDismiss = { pendingDeleteSelected = false },
            destructive = true,
        )
    }

    groupPickerTarget?.let { target ->
        RuleGroupPicker(
            target = target,
            availableGroups = availableGroups,
            viewModel = viewModel,
            onDismiss = { groupPickerTarget = null },
        )
    }

    val pendingDeleteConfirmation by viewModel.pendingDeleteConfirmation.collectAsStateWithLifecycle()
    pendingDeleteConfirmation?.let { confirmation ->
        val remaining = confirmation.fileCount - confirmation.sampleFileNames.size
        val sampleBlock =
            if (confirmation.sampleFileNames.isNotEmpty()) {
                val names = confirmation.sampleFileNames.joinToString("\n") { name -> "• $name" }
                val more = if (remaining > 0) "\n" + stringResource(R.string.delete_run_confirm_more, remaining) else ""
                "\n\n$names$more"
            } else {
                ""
            }
        FilePipeConfirmDialog(
            title = stringResource(R.string.delete_run_confirm_title),
            text =
                pluralStringResource(
                    R.plurals.delete_run_confirm_message,
                    confirmation.fileCount,
                    confirmation.fileCount,
                ) + sampleBlock,
            confirmLabel = stringResource(R.string.delete_run_confirm_button),
            onConfirm = { viewModel.confirmPendingDelete() },
            onDismiss = { viewModel.dismissPendingDelete() },
            destructive = true,
        )
    }

    previewState?.let { preview ->
        // The groups the button would actually run - the same check RulesViewModel.runPreviewedRules
        // makes, against every enabled rule rather than the group-filtered `rules` on screen.
        val runnablePreviewGroups = preview.runnableRuleGroups(uiState.enabledRuleIds)
        val previewRunEnabled = !isRunning && !preview.isLoading && runnablePreviewGroups.isNotEmpty()
        // The button names the action it will take (Move / Copy / Delete); only a batch mixing actions
        // says "Run". While nothing is runnable (button disabled) the label follows every previewed
        // rule, so it doesn't fall back to "Run" for a single rule. The sheet is also the delete
        // confirmation: any delete in the batch turns the button red.
        val previewRunModes =
            runnablePreviewGroups
                .ifEmpty { preview.ruleGroups }
                .map { ruleGroup -> ruleGroup.operationMode }
                .toSet()
        val previewRunDeletes = OperationMode.DELETE in previewRunModes
        val previewRunLabelRes =
            when (previewRunModes.singleOrNull()) {
                OperationMode.MOVE -> R.string.operation_move
                OperationMode.COPY -> R.string.operation_copy
                OperationMode.DELETE -> R.string.operation_delete
                null -> R.string.preview_run
            }
        AppBottomSheet(
            // No visible title: the sheet only opens from buttons labelled "Preview", and every rule
            // group below carries its own name. (The rule editor's preview sheet keeps its title -
            // its trigger is an icon-only button.)
            title = stringResource(R.string.preview_title),
            showTitleBar = false,
            onDismiss = { viewModel.dismissPreview() },
            sheetState =
                rememberBottomSheetState(
                    initialValue = SheetValue.Hidden,
                    enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
                ),
            scrollable = false,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (preview.isLoading) {
                    LoadingIndicator(
                        modifier =
                            Modifier
                                .align(Alignment.CenterHorizontally)
                                .padding(32.dp)
                                .size(48.dp),
                    )
                } else if (preview.ruleGroups.all { it.results.isEmpty() }) {
                    Text(
                        text = stringResource(R.string.preview_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 16.dp),
                    )
                } else {
                    val sheetRun = preview.run
                    val groupedPreview =
                        remember(preview.ruleGroups, internalStorageDisplayName, sdCardDisplayName) {
                            preview.ruleGroups.map { ruleGroup ->
                                ruleGroup to
                                    ruleGroup.results.groupBy { result ->
                                        previewSourceFolderDisplayPath(
                                            sourcePath = result.sourcePath,
                                            fileName = result.fileName,
                                            internalStorageRootDisplayName = internalStorageDisplayName,
                                            sdCardRootDisplayName = sdCardDisplayName,
                                        )
                                    }
                            }
                        }
                    // Each file row's position in the LazyColumn below, built once per preview (it must list
                    // the items in the same order the LazyColumn emits them), so following the run is a
                    // lookup rather than a rebuild of every key per processed file.
                    val fileItemIndexByKey =
                        remember(groupedPreview) {
                            buildMap {
                                var index = 0
                                groupedPreview.forEach { (ruleGroup, sections) ->
                                    index++ // header_<ruleId>
                                    sections.forEach { (_, sourceFiles) ->
                                        index++ // source_<ruleId>_<folder>
                                        sourceFiles.forEach { file -> put("${ruleGroup.ruleId}_${file.sourcePath}", index++) }
                                    }
                                }
                            }
                        }
                    val previewListState = rememberLazyListState()
                    // Follow the run: keep the file being processed in view. Dragging the list stops that,
                    // so the next file doesn't pull the list back from wherever the user scrolled to; it
                    // resumes once the file being processed is on screen again (they scrolled back to it).
                    var followRun by remember { mutableStateOf(true) }
                    LaunchedEffect(previewListState) {
                        previewListState.interactionSource.interactions.collect { interaction ->
                            if (interaction is DragInteraction.Start) followRun = false
                        }
                    }
                    val currentFileKey = sheetRun?.currentFile?.let { file -> "${file.ruleId}_${file.sourcePath}" }
                    LaunchedEffect(currentFileKey) {
                        val key = currentFileKey ?: return@LaunchedEffect
                        if (previewListState.isScrollInProgress) return@LaunchedEffect
                        val layoutInfo = previewListState.layoutInfo
                        val index = layoutInfo.visibleItemsInfo.firstOrNull { it.key == key }
                        val fullyVisible =
                            index != null &&
                                index.offset >= layoutInfo.viewportStartOffset &&
                                index.offset + index.size <= layoutInfo.viewportEndOffset
                        if (fullyVisible) {
                            followRun = true
                            return@LaunchedEffect
                        }
                        if (!followRun) return@LaunchedEffect
                        val targetIndex = fileItemIndexByKey[key] ?: return@LaunchedEffect
                        // Land it a couple of rows down so the files just finished stay visible above it.
                        previewListState.animateScrollToItem((targetIndex - 2).coerceAtLeast(0))
                    }
                    LazyColumn(
                        // Grow with the list up to the sheet's own max height (no fixed cap) and only
                        // scroll beyond that; fill = false keeps a short list short, and weighting
                        // measures the Cancel/Run row first so it is never pushed off the sheet.
                        state = previewListState,
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false),
                    ) {
                        groupedPreview.forEach { (ruleGroup, groupedResults) ->
                            val groupInRun = sheetRun != null && ruleGroup.ruleId in sheetRun.ruleIds
                            item(key = "header_${ruleGroup.ruleId}") {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    // Rule name is the sheet's top heading (the sheet hides its title bar);
                                    // one step smaller in landscape, matching AppBottomSheet's title.
                                    Text(
                                        text = ruleGroup.ruleName,
                                        style =
                                            if (isLandscape()) {
                                                MaterialTheme.typography.titleSmall
                                            } else {
                                                MaterialTheme.typography.titleMedium
                                            },
                                    )
                                    if (sheetRun != null && groupInRun) {
                                        val (runLine, runLineColor) = previewGroupRunLine(ruleGroup, sheetRun)
                                        Text(
                                            text = runLine,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = runLineColor,
                                        )
                                    } else {
                                        val (summaryText, summaryColor) =
                                            previewSummaryLine(ruleGroup.results, ruleGroup.operationMode)
                                        Text(
                                            text = summaryText,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = summaryColor,
                                        )
                                    }
                                }
                            }
                            groupedResults.forEach { (sourceFolder, sourceFiles) ->
                                item(key = "source_${ruleGroup.ruleId}_$sourceFolder") {
                                    Text(
                                        text = sourceFolder.trimEnd('/') + "/",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(top = 8.dp, bottom = 2.dp),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                items(
                                    items = sourceFiles,
                                    key = { previewItem -> "${ruleGroup.ruleId}_${previewItem.sourcePath}" },
                                ) { result ->
                                    Row(
                                        modifier =
                                            Modifier
                                                .fillMaxWidth()
                                                .padding(top = 4.dp, bottom = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                // The row's indent doubles as the run-status slot (see
                                                // PreviewRowStatusSlot: fixed size, never grows the row).
                                                PreviewRowStatusSlot(
                                                    status =
                                                        if (sheetRun != null && groupInRun) {
                                                            sheetRun.fileStatuses[ruleGroup.ruleId, result.sourcePath]
                                                        } else {
                                                            null
                                                        },
                                                )
                                                Text(
                                                    text = result.fileName,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                            val detailModifier = Modifier.padding(start = PreviewRowIndent)
                                            when {
                                                result.wouldSkip -> {
                                                    Text(
                                                        text = previewSkipLabel(result.skipReason),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = detailModifier,
                                                    )
                                                }

                                                result.wouldOverwrite -> {
                                                    Text(
                                                        text = stringResource(R.string.preview_would_overwrite),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = detailModifier,
                                                    )
                                                }

                                                result.renamedTo != null -> {
                                                    Text(
                                                        text =
                                                            stringResource(
                                                                R.string.preview_destination_path,
                                                                displayPath(
                                                                    result.simulatedDestPath,
                                                                    internalStorageDisplayName,
                                                                    sdCardDisplayName,
                                                                ),
                                                            ),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = detailModifier,
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = formatPreviewFileSize(result.sizeBytes),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.outline,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                // This row lives in the sheet content (not AppBottomSheet's `actions` slot, which a
                // non-scrollable body would let the list push off-screen), so it mirrors that slot's
                // landscape compaction itself: 36dp touch targets and a 4dp bottom gap.
                val landscape = isLandscape()
                CompositionLocalProvider(
                    LocalMinimumInteractiveComponentSize provides if (landscape) 36.dp else 48.dp,
                ) {
                    val sheetRun = preview.run
                    if (sheetRun != null) {
                        PreviewSheetRunFooter(
                            run = sheetRun,
                            ruleGroups = preview.ruleGroups,
                            onCancelRun = { viewModel.cancelManualRun() },
                            onDone = { viewModel.dismissPreview() },
                            onViewHistory = { historyIds ->
                                viewModel.dismissPreview()
                                val singleHistoryId = historyIds.singleOrNull()
                                if (singleHistoryId != null) {
                                    onNavigateToHistoryDetail(singleHistoryId)
                                } else {
                                    onNavigateToHistoryList()
                                }
                            },
                        )
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            FilePipeTextButton(onClick = { viewModel.dismissPreview() }) {
                                Text(stringResource(R.string.cancel))
                            }
                            Spacer(Modifier.width(8.dp))
                            FilePipeButton(
                                onClick = { viewModel.runPreviewedRules() },
                                enabled = previewRunEnabled,
                                colors =
                                    if (previewRunDeletes) {
                                        ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.error,
                                            contentColor = MaterialTheme.colorScheme.onError,
                                        )
                                    } else {
                                        ButtonDefaults.buttonColors()
                                    },
                            ) {
                                Text(stringResource(previewRunLabelRes))
                            }
                        }
                    }
                }
                Spacer(Modifier.height(if (landscape) 4.dp else 16.dp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun RulesSortDropdown(
    expanded: Boolean,
    onDismiss: () -> Unit,
    sortKey: HistorySortKey,
    sortDirection: HistorySortDirection,
    onSelect: (HistorySortKey, HistorySortDirection) -> Unit,
) {
    data class SortOption(
        val labelRes: Int,
        val key: HistorySortKey,
        val direction: HistorySortDirection,
    )
    val sortOptions =
        listOf(
            SortOption(R.string.history_sort_last_ran_newest, HistorySortKey.LAST_RAN, HistorySortDirection.DESCENDING),
            SortOption(R.string.history_sort_last_ran_oldest, HistorySortKey.LAST_RAN, HistorySortDirection.ASCENDING),
            SortOption(R.string.history_sort_rule_name_az, HistorySortKey.RULE_NAME, HistorySortDirection.ASCENDING),
            SortOption(R.string.history_sort_rule_name_za, HistorySortKey.RULE_NAME, HistorySortDirection.DESCENDING),
            SortOption(R.string.rules_sort_my_order, HistorySortKey.MY_ORDER, HistorySortDirection.ASCENDING),
        )
    DropdownMenuPopup(
        expanded = expanded,
        onDismissRequest = onDismiss,
    ) {
        val labeledOptions = sortOptions.map { option -> option to stringResource(option.labelRes) }
        val selectedOption =
            sortOptions.firstOrNull { option ->
                if (option.key == HistorySortKey.MY_ORDER) {
                    sortKey == HistorySortKey.MY_ORDER
                } else {
                    sortKey == option.key && sortDirection == option.direction
                }
            } ?: sortOptions.first()
        FilePipeSlidingSelectableDropdownMenuGroup(
            shapes = MenuDefaults.groupShape(index = 0, count = 1),
            options = labeledOptions,
            selectedValue = selectedOption,
            onSelect = { option -> onSelect(option.key, option.direction) },
        )
    }
}

@Composable
private fun SwipeToDismissRuleCard(
    rule: Rule,
    isSelected: Boolean,
    isActiveInDetailPane: Boolean,
    isSelectionMode: Boolean,
    isExpanded: Boolean,
    progress: dev.bikram.filepipe.domain.model.RunProgress?,
    hasStaleFolder: Boolean,
    folderIssueSeverity: RuleCardFolderIssueSeverity?,
    onStaleWarningClick: () -> Unit,
    swipeStartToEnd: SwipeAction,
    swipeEndToStart: SwipeAction,
    primaryRuleAction: PrimaryRuleAction,
    canRunNow: Boolean,
    onRunNow: () -> Unit,
    onToggleEnabled: (Boolean) -> Unit,
    onToggleSelectOrExpand: () -> Unit,
    onLongClick: () -> Unit,
    onToggleExpansion: () -> Unit,
    onDelete: () -> Unit,
    onDuplicate: () -> Unit,
    onCancelManualRun: () -> Unit,
    showInlineProgressCancel: Boolean,
    onPreviewRule: () -> Unit,
    onViewHistory: () -> Unit,
    onAssignGroup: () -> Unit,
    modifier: Modifier = Modifier,
    onLeadingLongClick: (() -> Unit)? = null,
    reorderLongPressDrag: () -> Modifier = { Modifier },
    suppressLongClickForReorder: Boolean = false,
) {
    val cardShape = MaterialTheme.shapes.medium
    val isMockRule = DevMockFileMove.isMockRule(rule)
    val swipeAssigned = setOf(swipeStartToEnd, swipeEndToStart)
    // Preview is the card's main button, so it never repeats in this row. The Group action always
    // leads the row (whatever the swipe setup) and turns into a chip showing the group's name once
    // the rule has one.
    val groupLabel = stringResource(R.string.rule_card_group)
    val previewLabel = stringResource(R.string.preview_rule)
    val runNowLabel = stringResource(R.string.run_now_rule)
    val secondaryExecutionAction: RuleCardAction? =
        if (rule.operationMode == OperationMode.DELETE) {
            null
        } else if (primaryRuleAction == PrimaryRuleAction.RUN_NOW) {
            RuleCardAction(
                iconName = "visibility",
                label = previewLabel,
                onClick = onPreviewRule,
            )
        } else {
            RuleCardAction(
                iconName = "play_arrow",
                label = runNowLabel,
                onClick = onRunNow,
                enabled = canRunNow,
            )
        }
    val cardIconPairs: List<RuleCardAction> =
        listOf(
            RuleCardAction(
                iconName = "stacks",
                label = groupLabel,
                onClick = onAssignGroup,
            ),
        ) +
            SwipeAction.entries.mapNotNull { action ->
                when {
                    action == SwipeAction.PREVIEW -> {
                        null
                    }

                    action in swipeAssigned || (isMockRule && action.isBlockedForMockRule()) -> {
                        null
                    }

                    else -> {
                        RuleCardAction(
                            iconName = action.materialSymbolName(isExpanded),
                            label = action.label(isExpanded),
                            onClick = {
                                action.dispatch(
                                    onDelete = onDelete,
                                    onToggleExpansion = onToggleExpansion,
                                    onDuplicate = onDuplicate,
                                    onViewHistory = onViewHistory,
                                    onPreview = onPreviewRule,
                                )
                            },
                        )
                    }
                }
            } + listOfNotNull(secondaryExecutionAction)

    DeliberateSwipeRevealCard(
        commitThresholdFraction = SwipeDismissCardDefaults.COMMIT_THRESHOLD_FRACTION,
        cardShape = cardShape,
        onSwipeStartToEnd = {
            if (!isMockRule || !swipeStartToEnd.isBlockedForMockRule()) {
                swipeStartToEnd.dispatch(
                    onDelete = onDelete,
                    onToggleExpansion = onToggleExpansion,
                    onDuplicate = onDuplicate,
                    onViewHistory = onViewHistory,
                    onPreview = onPreviewRule,
                )
            }
        },
        onSwipeEndToStart = {
            if (!isMockRule || !swipeEndToStart.isBlockedForMockRule()) {
                swipeEndToStart.dispatch(
                    onDelete = onDelete,
                    onToggleExpansion = onToggleExpansion,
                    onDuplicate = onDuplicate,
                    onViewHistory = onViewHistory,
                    onPreview = onPreviewRule,
                )
            }
        },
        allowSwipeStartToEnd = !isMockRule || !swipeStartToEnd.isBlockedForMockRule(),
        allowSwipeEndToStart = !isMockRule || !swipeEndToStart.isBlockedForMockRule(),
        backgroundContent = { fromStart, revealProgress ->
            val action = if (fromStart) swipeStartToEnd else swipeEndToStart
            val backgroundColor by animateColorAsState(
                targetValue = action.semanticSwipeBackground(),
                animationSpec = reducedMotionAwareSpec(MaterialTheme.motionScheme.fastEffectsSpec()),
                label = "ruleSwipeBg",
            )
            val iconTint = action.semanticSwipeIconTint()
            val contentScale = 0.88f + 0.12f * revealProgress
            Box(
                Modifier
                    .fillMaxSize()
                    .background(backgroundColor, cardShape)
                    .padding(
                        start = if (fromStart) 16.dp else 0.dp,
                        end = if (fromStart) 0.dp else 16.dp,
                    ),
                contentAlignment = if (fromStart) Alignment.CenterStart else Alignment.CenterEnd,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier =
                        Modifier.graphicsLayer {
                            alpha = revealProgress
                            scaleX = contentScale
                            scaleY = contentScale
                        },
                ) {
                    if (fromStart) {
                        FilePipeMaterialRoundedSymbol(
                            name = action.materialSymbolName(isExpanded),
                            contentDescription = null,
                            size = 20.dp,
                            tint = iconTint,
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = action.shortLabel(isExpanded),
                            style = MaterialTheme.typography.labelMedium,
                            color = iconTint,
                        )
                    } else {
                        Text(
                            text = action.shortLabel(isExpanded),
                            style = MaterialTheme.typography.labelMedium,
                            color = iconTint,
                        )
                        Spacer(Modifier.width(6.dp))
                        FilePipeMaterialRoundedSymbol(
                            name = action.materialSymbolName(isExpanded),
                            contentDescription = null,
                            size = 20.dp,
                            tint = iconTint,
                        )
                    }
                }
            }
        },
        modifier = modifier,
    ) {
        RuleCard(
            rule = rule,
            isSelected = isSelected,
            isActiveInDetailPane = isActiveInDetailPane,
            isSelectionMode = isSelectionMode,
            isExpanded = isExpanded,
            progress = progress,
            onClick = onToggleSelectOrExpand,
            onLongClick = onLongClick,
            cardActions = cardIconPairs,
            onToggleEnabled = onToggleEnabled,
            onPreviewClick = onPreviewRule,
            onRunNowClick = onRunNow,
            primaryRuleAction = primaryRuleAction,
            canRunNow = canRunNow,
            onCancelRunClick = onCancelManualRun,
            showInlineProgressCancel = showInlineProgressCancel,
            hasStaleFolder = hasStaleFolder,
            folderIssueSeverity = folderIssueSeverity,
            onStaleWarningClick = onStaleWarningClick,
            onLeadingLongClick = onLeadingLongClick,
            reorderLongPressDrag = reorderLongPressDrag,
            suppressLongClickForReorder = suppressLongClickForReorder,
        )
    }
}

@Composable
private fun PendingNewRuleCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pendingRule =
        remember {
            Rule(
                id = Screen.RuleDetail.NEW_RULE_ID,
                name = "",
                sourceFolderPaths = emptyList(),
                destinationFolderPath = "",
                fileExtensions = emptyList(),
                isEnabled = true,
            )
        }
    RuleCard(
        rule = pendingRule.copy(name = stringResource(R.string.new_rule)),
        isSelected = false,
        isActiveInDetailPane = true,
        isSelectionMode = false,
        isExpanded = false,
        progress = null,
        onClick = onClick,
        onLongClick = {},
        cardActions = emptyList(),
        onToggleEnabled = {},
        onPreviewClick = {},
        onCancelRunClick = {},
        showOperationalControls = false,
        modifier = modifier,
    )
}

private fun SwipeAction.isBlockedForMockRule(): Boolean = this == SwipeAction.DUPLICATE

private fun SwipeAction.materialSymbolName(isExpanded: Boolean): String =
    when (this) {
        SwipeAction.EDIT -> if (isExpanded) "unfold_less" else "unfold_more"
        else -> materialSymbolName()
    }

private fun SwipeAction.dispatch(
    onDelete: () -> Unit,
    onToggleExpansion: () -> Unit,
    onDuplicate: () -> Unit,
    onViewHistory: () -> Unit,
    onPreview: () -> Unit,
) = when (this) {
    SwipeAction.EDIT -> onToggleExpansion()
    SwipeAction.DELETE -> onDelete()
    SwipeAction.DUPLICATE -> onDuplicate()
    SwipeAction.PREVIEW -> onPreview()
    SwipeAction.VIEW_HISTORY -> onViewHistory()
}

@Composable
private fun SwipeAction.label(isExpanded: Boolean): String =
    when (this) {
        SwipeAction.EDIT -> {
            stringResource(
                if (isExpanded) {
                    R.string.action_collapse
                } else {
                    R.string.action_expand
                },
            )
        }

        SwipeAction.DELETE -> {
            stringResource(R.string.delete_rule)
        }

        SwipeAction.DUPLICATE -> {
            stringResource(R.string.duplicate_rule)
        }

        SwipeAction.PREVIEW -> {
            stringResource(R.string.preview_rule)
        }

        SwipeAction.VIEW_HISTORY -> {
            stringResource(R.string.view_history)
        }
    }

@Composable
private fun SwipeAction.shortLabel(isExpanded: Boolean): String =
    when (this) {
        SwipeAction.EDIT -> {
            stringResource(
                if (isExpanded) {
                    R.string.action_collapse
                } else {
                    R.string.action_expand
                },
            )
        }

        SwipeAction.DELETE -> {
            stringResource(R.string.settings_swipe_action_trash)
        }

        SwipeAction.DUPLICATE -> {
            stringResource(R.string.action_duplicate)
        }

        SwipeAction.PREVIEW -> {
            stringResource(R.string.preview_title)
        }

        SwipeAction.VIEW_HISTORY -> {
            stringResource(R.string.settings_swipe_action_history)
        }
    }

@Composable
fun RulesEmptyState(
    onAddRule: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    // Pane mode hosts its own add-rule FAB in the list pane, so the inline button
    // is redundant there.
    showAddRuleAction: Boolean = true,
) {
    val emptyStateSpatialSpec =
        reducedMotionAwareSpec(MaterialTheme.motionScheme.defaultSpatialSpec<IntOffset>())
    val emptyStateFadeSpec =
        reducedMotionAwareSpec(MaterialTheme.motionScheme.defaultEffectsSpec<Float>())
    AnimatedVisibility(
        visible = true,
        enter =
            reducedMotionEnterTransition(
                fadeIn(animationSpec = emptyStateFadeSpec) +
                    slideInVertically(animationSpec = emptyStateSpatialSpec) { it / 4 },
            ),
    ) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                // Scroll spans the whole pane; the host clearances and margins live
                // inside it so low-height panes scroll edge-to-edge instead of
                // clipping the illustration/text at a padded boundary.
                modifier =
                    Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(contentPadding)
                        .padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                ThemeColoredEmptyRulesIllustration(Modifier.size(120.dp))
                Spacer(Modifier.height(24.dp))
                Column(
                    modifier = Modifier.semantics(mergeDescendants = true) { },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        stringResource(R.string.rules_empty_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        stringResource(R.string.rules_empty_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.88f),
                        textAlign = TextAlign.Center,
                    )
                }
                if (showAddRuleAction) {
                    Spacer(Modifier.height(24.dp))
                    FilePipeButton(
                        onClick = onAddRule,
                        shape = MaterialTheme.shapes.full,
                        modifier = Modifier.fillMaxWidth(0.72f),
                    ) {
                        FilePipeMaterialRoundedSymbol(
                            name = "add",
                            contentDescription = null,
                            size = 20.dp,
                            opticalCenterYOffset = (-2).dp,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.rules_add_rule))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun RuleGroupFilterBar(
    availableGroups: List<String>,
    groupRuleCounts: Map<String, Int>,
    ungroupedRuleCount: Int,
    activeFilter: RuleGroupFilter,
    onSelectFilter: (RuleGroupFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        item(key = "group_filter_all") {
            FilePipeFilterChip(
                selected = activeFilter == RuleGroupFilter.All,
                onClick = { onSelectFilter(RuleGroupFilter.All) },
                label = { Text(stringResource(R.string.rule_group_filter_all)) },
            )
        }
        items(availableGroups, key = { groupName -> "group_filter_$groupName" }) { groupName ->
            val count = groupRuleCounts[groupName] ?: 0
            FilePipeFilterChip(
                selected = activeFilter == RuleGroupFilter.Group(groupName),
                onClick = { onSelectFilter(RuleGroupFilter.Group(groupName)) },
                label = {
                    Text(stringResource(R.string.rule_group_filter_chip_count, groupName, count))
                },
            )
        }
        if (ungroupedRuleCount > 0) {
            item(key = "group_filter_ungrouped") {
                val ungroupedLabel = stringResource(R.string.rule_group_filter_ungrouped)
                FilePipeFilterChip(
                    selected = activeFilter == RuleGroupFilter.Ungrouped,
                    onClick = { onSelectFilter(RuleGroupFilter.Ungrouped) },
                    label = {
                        Text(
                            stringResource(
                                R.string.rule_group_filter_chip_count,
                                ungroupedLabel,
                                ungroupedRuleCount,
                            ),
                        )
                    },
                )
            }
        }
    }
}

/**
 * What the rule-group sheet is open for, captured when it opens. Each place that offers the Group
 * action keeps one of these and shows [RuleGroupPicker] for it: RulesScreen for a card and for the
 * phone selection bar, the two-pane route for its selection pane (like their delete confirmations).
 */
internal sealed interface RuleGroupPickerTarget {
    data class SingleRule(
        val rule: Rule,
    ) : RuleGroupPickerTarget

    data class Selection(
        val ruleIds: Set<Long>,
        /** The group every selected rule is in, if they share one (shown checked). */
        val commonGroup: String?,
        /** Whether any selected rule is in a group (Remove from group is offered only then). */
        val anyGrouped: Boolean,
    ) : RuleGroupPickerTarget
}

/** The Group action's target for the current rule selection. */
internal fun RulesUiState.selectionGroupPickerTarget(): RuleGroupPickerTarget.Selection =
    RuleGroupPickerTarget.Selection(
        ruleIds = selectedRuleIds,
        commonGroup = selectedRulesCommonGroup,
        anyGrouped = selectedRulesHaveGroup,
    )

/** The rule-group sheet for [target]; assigning a group (or removing it) goes through [viewModel]. */
@Composable
internal fun RuleGroupPicker(
    target: RuleGroupPickerTarget,
    availableGroups: List<String>,
    viewModel: RulesViewModel,
    onDismiss: () -> Unit,
) {
    when (target) {
        is RuleGroupPickerTarget.SingleRule -> {
            RuleGroupPickerSheet(
                subtitleTemplate = stringResource(R.string.rule_group_sheet_subtitle_single, RULE_GROUP_SUBTITLE_MARKER),
                subtitleHighlight = target.rule.name,
                currentGroup = target.rule.groupName,
                hasAnyGroupAssigned = target.rule.groupName != null,
                availableGroups = availableGroups,
                onSelectGroup = { chosenGroup -> viewModel.setRuleGroup(target.rule.id, chosenGroup) },
                onDismiss = onDismiss,
            )
        }

        is RuleGroupPickerTarget.Selection -> {
            RuleGroupPickerSheet(
                subtitleTemplate = stringResource(R.string.rule_group_sheet_subtitle_multiple, RULE_GROUP_SUBTITLE_MARKER),
                subtitleHighlight = target.ruleIds.size.toString(),
                currentGroup = target.commonGroup,
                // Remove from group only when there is a group to remove.
                hasAnyGroupAssigned = target.anyGrouped,
                availableGroups = availableGroups,
                onSelectGroup = { chosenGroup -> viewModel.setRulesGroup(target.ruleIds, chosenGroup) },
                onDismiss = onDismiss,
            )
        }
    }
}

private const val RULE_GROUP_NAME_MAX_LENGTH = 12

// Private-use character passed into the subtitle format string so the highlighted part (rule name
// or count) can be located and bolded wherever the translation places it.
private const val RULE_GROUP_SUBTITLE_MARKER = "\uE000"

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun RuleGroupPickerSheet(
    subtitleTemplate: String,
    subtitleHighlight: String,
    currentGroup: String?,
    hasAnyGroupAssigned: Boolean,
    availableGroups: List<String>,
    onSelectGroup: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    val newGroupFieldState = rememberTextFieldState()
    val trimmedNewGroup = newGroupFieldState.text.toString().trim()
    val newGroupLength = newGroupFieldState.text.length
    val newGroupFocusRequester = remember { FocusRequester() }

    val view = LocalView.current
    val hapticEnabled by rememberUpdatedState(LocalHapticEnabled.current)
    val reducedMotion by rememberUpdatedState(LocalReducedMotion.current)
    val sheetScope = rememberCoroutineScope()
    val limitBuzzOffset = remember { Animatable(0f) }
    val sheetState =
        rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        )
    // Picking a group must slide the sheet down like a swipe-dismiss; removing it from the
    // composition straight away would make it vanish in a single frame.
    val chooseGroup: (String?) -> Unit = { chosenGroup ->
        onSelectGroup(chosenGroup)
        sheetScope.launch {
            sheetState.hide()
            onDismiss()
        }
    }
    // Cuts anything past the limit (typed or pasted), and buzzes whenever an edit grows the text
    // to the limit or tries to grow it beyond the limit: a haptic reject plus the same tiny, fast
    // horizontal jitter Remember's editor title field plays at its width limit (keep in parity).
    val groupNameInputTransformation =
        remember(view) {
            InputTransformation {
                val proposedLength = length
                val growsText = proposedLength > originalText.length
                if (proposedLength > RULE_GROUP_NAME_MAX_LENGTH) {
                    replace(RULE_GROUP_NAME_MAX_LENGTH, proposedLength, "")
                }
                if (growsText && length >= RULE_GROUP_NAME_MAX_LENGTH) {
                    if (hapticEnabled) {
                        view.performRejectHaptic()
                    }
                    if (!reducedMotion) {
                        sheetScope.launch {
                            limitBuzzOffset.snapTo(0f)
                            limitBuzzOffset.animateTo(targetValue = -3f, animationSpec = tween(durationMillis = 25))
                            limitBuzzOffset.animateTo(targetValue = 3f, animationSpec = tween(durationMillis = 50))
                            limitBuzzOffset.animateTo(targetValue = 0f, animationSpec = tween(durationMillis = 25))
                        }
                    }
                }
            }
        }
    val subtitleParts = subtitleTemplate.split(RULE_GROUP_SUBTITLE_MARKER)
    val subtitleText =
        buildAnnotatedString {
            append(subtitleParts.first())
            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(subtitleHighlight) }
            append(subtitleParts.getOrElse(1) { "" })
        }

    AppBottomSheet(
        title = stringResource(R.string.rule_group_sheet_title),
        onDismiss = onDismiss,
        sheetState = sheetState,
        subtitleContent = {
            Text(
                text = subtitleText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        titleActions =
            if (hasAnyGroupAssigned) {
                {
                    FilePipeTextButton(onClick = { chooseGroup(null) }) {
                        Text(stringResource(R.string.rule_group_remove))
                    }
                }
            } else {
                null
            },
    ) {
        // With no groups yet, creating one is the only thing to do here, so open on the name field.
        // This lives inside the sheet's content, not around the sheet: the sheet composes into its own
        // window, usually a frame or more after the code around it, so an effect out there could run
        // before the field's focusRequester was attached (no focus, no keyboard). In here the field is
        // attached by the time the effect runs; waiting for the sheet's window to gain focus also lets
        // the keyboard request land, since an IME request from an unfocused window is dropped.
        val windowInfo = LocalWindowInfo.current
        val keyboardController = LocalSoftwareKeyboardController.current
        LaunchedEffect(Unit) {
            if (availableGroups.isNotEmpty()) return@LaunchedEffect
            snapshotFlow { windowInfo.isWindowFocused }.first { focused -> focused }
            newGroupFocusRequester.requestFocus()
            keyboardController?.show()
        }
        // OutlinedTextField reserves extra space above its border for the floating label, so a
        // centered Row would line the button up with that taller box instead of the visible
        // border. Bottom-align instead (the border box ends at the field's bottom edge) and lift
        // the button by half the height difference. The button is laid out at its touch-target
        // height (its 40dp visual shape centered inside), so that height is what must be centered.
        val createButtonLayoutHeight =
            maxOf(
                ButtonDefaults.MinHeight,
                LocalMinimumInteractiveComponentSize.current.takeOrElse { ButtonDefaults.MinHeight },
            )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                state = newGroupFieldState,
                label = { Text(stringResource(R.string.rule_group_new_label)) },
                placeholder = { Text(stringResource(R.string.rule_group_new_placeholder)) },
                lineLimits = TextFieldLineLimits.SingleLine,
                inputTransformation = groupNameInputTransformation,
                trailingIcon = {
                    Text(
                        text =
                            stringResource(
                                R.string.rule_group_name_counter,
                                newGroupLength,
                                RULE_GROUP_NAME_MAX_LENGTH,
                            ),
                        style = MaterialTheme.typography.labelSmall,
                        color =
                            if (newGroupLength >= RULE_GROUP_NAME_MAX_LENGTH) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                    )
                },
                modifier =
                    Modifier
                        .weight(1f)
                        .focusRequester(newGroupFocusRequester)
                        .graphicsLayer { translationX = limitBuzzOffset.value },
            )
            FilePipeFilledTonalButton(
                onClick = {
                    if (trimmedNewGroup.isNotEmpty()) {
                        chooseGroup(trimmedNewGroup)
                    }
                },
                enabled = trimmedNewGroup.isNotEmpty(),
                shape = MaterialTheme.shapes.full,
                modifier = Modifier.padding(bottom = (OutlinedTextFieldDefaults.MinHeight - createButtonLayoutHeight) / 2),
            ) {
                Text(stringResource(R.string.rule_group_create_and_assign))
            }
        }

        if (availableGroups.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                availableGroups.forEach { groupName ->
                    val isSelected = currentGroup == groupName
                    Surface(
                        onClick = { chooseGroup(groupName) },
                        shape = MaterialTheme.shapes.medium,
                        color =
                            if (isSelected) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHighest
                            },
                        contentColor =
                            if (isSelected) {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = groupName,
                                style = MaterialTheme.typography.bodyLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            if (isSelected) {
                                FilePipeMaterialRoundedSymbol(
                                    name = "check",
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
