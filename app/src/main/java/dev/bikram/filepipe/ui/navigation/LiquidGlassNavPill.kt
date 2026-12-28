package dev.bikram.filepipe.ui.navigation

import android.view.HapticFeedbackConstants
import android.view.SoundEffectConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import dev.bikram.filepipe.ui.common.FilePipeMaterialRoundedSymbol
import dev.bikram.filepipe.ui.feedback.LocalHapticEnabled
import dev.bikram.filepipe.ui.theme.LiquidGlassBackdropHost
import dev.bikram.filepipe.ui.theme.LocalIsDark
import dev.bikram.filepipe.ui.theme.defaultLiquidGlassTint
import dev.bikram.filepipe.ui.theme.filePipeLiquidGlass
import dev.bikram.filepipe.ui.theme.liquidGlassRimBorder
import dev.bikram.filepipe.ui.theme.reducedMotionAwareSpec
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

private val LiquidNavBarHeight = 64.dp
private val LiquidNavTrackPadding = 6.dp
private val LiquidNavTabSlotWidth = 78.dp
private val LiquidNavThumbHeight = LiquidNavBarHeight - LiquidNavTrackPadding * 2
private val LiquidNavRailWidth = 72.dp
private val LiquidNavRailTrackPadding = 5.dp
private val LiquidNavRailThumbWidth = LiquidNavRailWidth - LiquidNavRailTrackPadding * 2
private val LiquidNavRailThumbHeight = 62.dp
private val LiquidNavRailMinThumbHeight = 48.dp
private val LiquidNavRailMaxSlotGap = 12.dp
private const val LIQUID_NAV_OVERSCROLL_FRACTION = 0.12f

internal enum class LiquidGlassNavOrientation {
    Horizontal,
    Vertical,
}

/**
 * Liquid Glass floating navigation pill with a sliding active highlight indicator that responds
 * both to taps (gliding smoothly to the tapped tab with M3 Expressive spring motion) and to
 * drag gestures along its main axis (scrubbing continuously across tabs like a slider, inflating
 * into a live refractive glass lens while dragged).
 *
 * Supports both [LiquidGlassNavOrientation.Horizontal] (single-pane floating bottom pill) and
 * [LiquidGlassNavOrientation.Vertical] (two-pane/landscape floating side rail pill).
 * Kept in parity with Remember's `RememberLiquidGlassNavPill`.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun FilePipeLiquidGlassNavPill(
    items: List<BottomNavItem>,
    currentScreen: Screen?,
    onItemClick: (BottomNavItem) -> Unit,
    modifier: Modifier = Modifier,
    orientation: LiquidGlassNavOrientation = LiquidGlassNavOrientation.Horizontal,
) {
    val tabCount = items.size
    if (tabCount == 0) return

    if (orientation == LiquidGlassNavOrientation.Horizontal) {
        FilePipeLiquidGlassNavPillBody(
            items = items,
            currentScreen = currentScreen,
            onItemClick = onItemClick,
            isVertical = false,
            trackPadding = LiquidNavTrackPadding,
            thumbWidth = LiquidNavTabSlotWidth,
            thumbHeight = LiquidNavThumbHeight,
            slotGap = 0.dp,
            modifier = modifier.height(LiquidNavBarHeight),
        )
        return
    }

    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        var resolvedThumbHeight = LiquidNavRailThumbHeight
        var resolvedSlotGap = if (tabCount > 1) LiquidNavRailMaxSlotGap else 0.dp
        if (maxHeight != Dp.Infinity) {
            val availableTrackHeight = (maxHeight - LiquidNavRailTrackPadding * 2).coerceAtLeast(0.dp)
            if (tabCount > 1) {
                val maxFittingGap =
                    (availableTrackHeight - LiquidNavRailThumbHeight * tabCount) / (tabCount - 1)
                if (maxFittingGap >= 0.dp) {
                    resolvedSlotGap = maxFittingGap.coerceIn(0.dp, LiquidNavRailMaxSlotGap)
                } else {
                    resolvedSlotGap = 0.dp
                    resolvedThumbHeight =
                        (availableTrackHeight / tabCount).coerceIn(
                            LiquidNavRailMinThumbHeight,
                            LiquidNavRailThumbHeight,
                        )
                }
            } else if (availableTrackHeight < LiquidNavRailThumbHeight) {
                resolvedThumbHeight =
                    availableTrackHeight.coerceIn(
                        LiquidNavRailMinThumbHeight,
                        LiquidNavRailThumbHeight,
                    )
            }
        }
        FilePipeLiquidGlassNavPillBody(
            items = items,
            currentScreen = currentScreen,
            onItemClick = onItemClick,
            isVertical = true,
            trackPadding = LiquidNavRailTrackPadding,
            thumbWidth = LiquidNavRailThumbWidth,
            thumbHeight = resolvedThumbHeight,
            slotGap = resolvedSlotGap,
            modifier = Modifier.width(LiquidNavRailWidth),
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun FilePipeLiquidGlassNavPillBody(
    items: List<BottomNavItem>,
    currentScreen: Screen?,
    onItemClick: (BottomNavItem) -> Unit,
    isVertical: Boolean,
    trackPadding: Dp,
    thumbWidth: Dp,
    thumbHeight: Dp,
    slotGap: Dp,
    modifier: Modifier = Modifier,
) {
    val tabCount = items.size
    val currentTabIndex =
        items
            .indexOfFirst { item -> currentScreen == item.screen }
            .coerceAtLeast(0)
    val maxIndex = (tabCount - 1).coerceAtLeast(0).toFloat()
    val coroutineScope = rememberCoroutineScope()
    val view = LocalView.current
    val density = LocalDensity.current
    val hapticEnabled = LocalHapticEnabled.current
    val isDark = LocalIsDark.current
    val reverseLayout = !isVertical && LocalLayoutDirection.current == LayoutDirection.Rtl

    val slideSpec = reducedMotionAwareSpec(MaterialTheme.motionScheme.defaultSpatialSpec<Float>())
    val pressScaleSpec = reducedMotionAwareSpec(MaterialTheme.motionScheme.fastSpatialSpec<Float>())
    val colorSpec = reducedMotionAwareSpec(MaterialTheme.motionScheme.defaultEffectsSpec<Color>())

    val indicatorFraction = remember { Animatable(currentTabIndex.toFloat()) }
    var isDragging by remember { mutableStateOf(false) }
    var isPressed by remember { mutableStateOf(false) }

    val thumbMainPx = with(density) { (if (isVertical) thumbHeight else thumbWidth).toPx() }
    val slotGapPx = with(density) { slotGap.toPx() }
    val slotStridePx = (thumbMainPx + slotGapPx).coerceAtLeast(1f)
    val trackMainPx = thumbMainPx * tabCount + slotGapPx * (tabCount - 1).coerceAtLeast(0)

    val latestCurrentIndex by rememberUpdatedState(currentTabIndex)
    val latestCurrentScreen by rememberUpdatedState(currentScreen)
    val latestOnItemClick by rememberUpdatedState(onItemClick)
    val latestHapticEnabled by rememberUpdatedState(hapticEnabled)
    val latestSlideSpec by rememberUpdatedState(slideSpec)
    val latestThumbMainPx by rememberUpdatedState(thumbMainPx)
    val latestSlotStridePx by rememberUpdatedState(slotStridePx)
    val latestTrackMainPx by rememberUpdatedState(trackMainPx)

    LaunchedEffect(currentTabIndex, isDragging) {
        if (!isDragging) {
            indicatorFraction.animateTo(
                targetValue = currentTabIndex.toFloat(),
                animationSpec = latestSlideSpec,
            )
        }
    }

    val thumbScale by animateFloatAsState(
        targetValue = if (isDragging || isPressed) 1.08f else 1f,
        animationSpec = pressScaleSpec,
        label = "liquid_nav_thumb_scale",
    )

    val highlightedIndex = indicatorFraction.value.roundToInt().coerceIn(0, tabCount - 1)
    val trackWidth =
        if (isVertical) {
            thumbWidth
        } else {
            thumbWidth * tabCount + slotGap * (tabCount - 1).coerceAtLeast(0)
        }
    val trackHeight =
        if (isVertical) {
            thumbHeight * tabCount + slotGap * (tabCount - 1).coerceAtLeast(0)
        } else {
            thumbHeight
        }

    LiquidGlassBackdropHost(
        shape = FloatingToolbarDefaults.ContainerShape,
        modifier = modifier,
        tintColor = defaultLiquidGlassTint(),
        blurRadius = 6.dp,
        refractionHeight = 14.dp,
        refractionAmount = 28.dp,
    ) {
        Box(
            modifier =
                Modifier
                    .padding(trackPadding)
                    .width(trackWidth)
                    .height(trackHeight)
                    .pointerInput(tabCount, reverseLayout, isVertical) {
                        val touchSlop = viewConfiguration.touchSlop
                        awaitEachGesture {
                            val downChange = awaitFirstDown(requireUnconsumed = false)
                            val measuredTrackMain = latestTrackMainPx
                            val measuredThumbMain = latestThumbMainPx
                            val measuredSlotStride = latestSlotStridePx
                            if (measuredTrackMain <= 0f || measuredSlotStride <= 0f) return@awaitEachGesture

                            fun positionToFraction(pointerMain: Float): Float {
                                val directionalMain =
                                    if (reverseLayout) measuredTrackMain - pointerMain else pointerMain
                                return (directionalMain - measuredThumbMain * 0.5f) / measuredSlotStride
                            }

                            fun positionToTabIndex(pointerMain: Float): Int =
                                positionToFraction(pointerMain).roundToInt().coerceIn(0, tabCount - 1)

                            val downMain = if (isVertical) downChange.position.y else downChange.position.x
                            val downTabIndex = positionToTabIndex(downMain)
                            isPressed = true
                            var hasDragged = false
                            var accumulatedDragMain = 0f
                            var lastTickedTabIndex = latestCurrentIndex
                            val pointerId = downChange.id

                            while (true) {
                                val pointerEvent = awaitPointerEvent()
                                val activeChange =
                                    pointerEvent.changes.firstOrNull { change -> change.id == pointerId }
                                        ?: break
                                if (!activeChange.pressed) {
                                    break
                                }
                                val changeDelta = activeChange.positionChange()
                                val deltaMain = if (isVertical) changeDelta.y else changeDelta.x
                                accumulatedDragMain += abs(deltaMain)
                                if (!hasDragged && accumulatedDragMain > touchSlop) {
                                    hasDragged = true
                                    isDragging = true
                                }
                                if (hasDragged) {
                                    activeChange.consume()
                                    val pointerMain =
                                        if (isVertical) activeChange.position.y else activeChange.position.x
                                    val rawFraction = positionToFraction(pointerMain)
                                    val clampedFraction =
                                        rawFraction.coerceIn(
                                            -LIQUID_NAV_OVERSCROLL_FRACTION,
                                            maxIndex + LIQUID_NAV_OVERSCROLL_FRACTION,
                                        )
                                    coroutineScope.launch {
                                        indicatorFraction.snapTo(clampedFraction)
                                    }
                                    val hoveredTabIndex = rawFraction.roundToInt().coerceIn(0, tabCount - 1)
                                    if (hoveredTabIndex != lastTickedTabIndex) {
                                        lastTickedTabIndex = hoveredTabIndex
                                        if (latestHapticEnabled) {
                                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        }
                                    }
                                }
                            }

                            val targetIndex =
                                if (hasDragged) {
                                    indicatorFraction.value.roundToInt().coerceIn(0, tabCount - 1)
                                } else {
                                    downTabIndex
                                }
                            val targetItem = items[targetIndex]
                            isPressed = false
                            isDragging = false

                            if (!hasDragged) {
                                view.playSoundEffect(SoundEffectConstants.CLICK)
                            }
                            coroutineScope.launch {
                                indicatorFraction.animateTo(
                                    targetValue = targetIndex.toFloat(),
                                    animationSpec = latestSlideSpec,
                                )
                            }
                            if (targetItem.screen != latestCurrentScreen) {
                                latestOnItemClick(targetItem)
                            }
                        }
                    },
        ) {
            val visualFraction = if (reverseLayout) maxIndex - indicatorFraction.value else indicatorFraction.value
            val indicatorOffsetPx = (visualFraction * slotStridePx).roundToInt()

            val activeTintBase = MaterialTheme.colorScheme.primaryContainer
            val isSliding = abs(indicatorFraction.value - currentTabIndex) > 0.02f
            val isGlassLensActive = isDragging || isPressed || isSliding
            val thumbRestingAlpha by animateFloatAsState(
                targetValue = if (isGlassLensActive) 0.28f else 1f,
                animationSpec = reducedMotionAwareSpec(MaterialTheme.motionScheme.fastEffectsSpec()),
                label = "liquid_nav_thumb_alpha",
            )
            val restingFillBrush =
                remember(activeTintBase, isDark) {
                    val topAlpha = if (isDark) 0.62f else 0.78f
                    val bottomAlpha = if (isDark) 0.44f else 0.62f
                    Brush.verticalGradient(
                        listOf(
                            activeTintBase.copy(alpha = topAlpha),
                            activeTintBase.copy(alpha = bottomAlpha),
                        ),
                    )
                }
            val thumbBorder = liquidGlassRimBorder(width = 1.dp)

            // Sliding active highlight pill (inflates into a live refractive glass lens while dragging or sliding).
            Box(
                modifier =
                    Modifier
                        .offset {
                            if (isVertical) {
                                IntOffset(x = 0, y = indicatorOffsetPx)
                            } else {
                                IntOffset(x = indicatorOffsetPx, y = 0)
                            }
                        }.width(thumbWidth)
                        .height(thumbHeight)
                        .graphicsLayer {
                            scaleX = thumbScale
                            scaleY = thumbScale
                        },
            ) {
                Box(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .graphicsLayer { alpha = thumbRestingAlpha }
                            .clip(CircleShape)
                            .background(restingFillBrush)
                            .border(thumbBorder, CircleShape),
                )
                Box(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .filePipeLiquidGlass(
                                shape = CircleShape,
                                tintColor = activeTintBase.copy(alpha = if (isDark) 0.22f else 0.28f),
                                blurRadius = 2.dp,
                                refractionHeight = 16.dp,
                                refractionAmount = 32.dp,
                                chromaticAberration = true,
                                enabled = isGlassLensActive,
                                repositionTrigger = {
                                    // Subscribe draw phase to every frame of drag/slide movement so the
                                    // glass re-samples live backdrop pixels at the pill's current offset.
                                    indicatorFraction.value
                                },
                            ),
                )
            }

            if (isVertical) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(slotGap),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    items.forEachIndexed { index, tabItem ->
                        FilePipeLiquidGlassNavTabCell(
                            tabItem = tabItem,
                            isSelected = currentScreen == tabItem.screen,
                            isHighlighted = highlightedIndex == index,
                            colorSpec = colorSpec,
                            isDark = isDark,
                            labelHorizontalPadding = 2.dp,
                            onItemClick = onItemClick,
                            modifier = Modifier.width(thumbWidth).height(thumbHeight),
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    items.forEachIndexed { index, tabItem ->
                        FilePipeLiquidGlassNavTabCell(
                            tabItem = tabItem,
                            isSelected = currentScreen == tabItem.screen,
                            isHighlighted = highlightedIndex == index,
                            colorSpec = colorSpec,
                            isDark = isDark,
                            labelHorizontalPadding = 4.dp,
                            onItemClick = onItemClick,
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FilePipeLiquidGlassNavTabCell(
    tabItem: BottomNavItem,
    isSelected: Boolean,
    isHighlighted: Boolean,
    colorSpec: androidx.compose.animation.core.FiniteAnimationSpec<Color>,
    isDark: Boolean,
    labelHorizontalPadding: Dp,
    onItemClick: (BottomNavItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val labelString = stringResource(tabItem.label)
    val targetContentColor =
        if (isHighlighted) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurface.copy(alpha = if (isDark) 0.80f else 0.74f)
        }
    val contentColor by animateColorAsState(
        targetValue = targetContentColor,
        animationSpec = colorSpec,
        label = "liquid_nav_tab_color_${tabItem.symbolName}",
    )
    Column(
        modifier =
            modifier.semantics {
                contentDescription = labelString
                role = Role.Tab
                selected = isSelected
                onClick(label = labelString) {
                    onItemClick(tabItem)
                    true
                }
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        FilePipeMaterialRoundedSymbol(
            name = tabItem.symbolName,
            contentDescription = null,
            size = 22.dp,
            tint = contentColor,
            weight = FontWeight.Medium,
            filled = isHighlighted,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = labelString,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (isHighlighted) FontWeight.Bold else FontWeight.Medium,
            color = contentColor,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = labelHorizontalPadding),
        )
    }
}
