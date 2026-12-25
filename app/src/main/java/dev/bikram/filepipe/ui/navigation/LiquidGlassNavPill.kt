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
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.layout.onSizeChanged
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
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hierarchy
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
private const val LIQUID_NAV_OVERSCROLL_FRACTION = 0.12f

/**
 * Liquid Glass floating navigation pill with a sliding active highlight indicator that responds
 * both to taps (gliding smoothly to the tapped tab with M3 Expressive spring motion) and to
 * horizontal drag gestures (scrubbing continuously across tabs like a slider, inflating into a
 * live refractive glass lens while dragged).
 *
 * Kept in parity with Remember's `RememberLiquidGlassNavPill`.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun FilePipeLiquidGlassNavPill(
    items: List<BottomNavItem>,
    currentDestination: NavDestination?,
    onItemClick: (BottomNavItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tabCount = items.size
    if (tabCount == 0) return
    val currentTabIndex =
        items
            .indexOfFirst { item ->
                currentDestination?.hierarchy?.any { destination -> destination.route == item.screen.route } == true
            }.coerceAtLeast(0)
    val maxIndex = (tabCount - 1).coerceAtLeast(0).toFloat()
    val coroutineScope = rememberCoroutineScope()
    val view = LocalView.current
    val hapticEnabled = LocalHapticEnabled.current
    val isDark = LocalIsDark.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl

    val slideSpec = reducedMotionAwareSpec(MaterialTheme.motionScheme.defaultSpatialSpec<Float>())
    val pressScaleSpec = reducedMotionAwareSpec(MaterialTheme.motionScheme.fastSpatialSpec<Float>())
    val colorSpec = reducedMotionAwareSpec(MaterialTheme.motionScheme.defaultEffectsSpec<Color>())

    val indicatorFraction = remember { Animatable(currentTabIndex.toFloat()) }
    var isDragging by remember { mutableStateOf(false) }
    var isPressed by remember { mutableStateOf(false) }
    var trackWidthPx by remember { mutableFloatStateOf(0f) }

    val latestCurrentIndex by rememberUpdatedState(currentTabIndex)
    val latestOnItemClick by rememberUpdatedState(onItemClick)
    val latestHapticEnabled by rememberUpdatedState(hapticEnabled)
    val latestSlideSpec by rememberUpdatedState(slideSpec)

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
    val trackWidth = LiquidNavTabSlotWidth * tabCount

    LiquidGlassBackdropHost(
        shape = FloatingToolbarDefaults.ContainerShape,
        modifier = modifier.height(LiquidNavBarHeight),
        tintColor = defaultLiquidGlassTint(),
        blurRadius = 6.dp,
        refractionHeight = 14.dp,
        refractionAmount = 28.dp,
    ) {
        Box(
            modifier =
                Modifier
                    .padding(LiquidNavTrackPadding)
                    .width(trackWidth)
                    .height(LiquidNavThumbHeight)
                    .onSizeChanged { measuredSize ->
                        trackWidthPx = measuredSize.width.toFloat()
                    }.pointerInput(tabCount, isRtl) {
                        val touchSlop = viewConfiguration.touchSlop
                        awaitEachGesture {
                            val downChange = awaitFirstDown(requireUnconsumed = false)
                            val measuredWidth = trackWidthPx
                            if (measuredWidth <= 0f) return@awaitEachGesture
                            val slotWidthPx = measuredWidth / tabCount

                            fun positionToFraction(pointerX: Float): Float {
                                val directionalX = if (isRtl) measuredWidth - pointerX else pointerX
                                return (directionalX - slotWidthPx * 0.5f) / slotWidthPx
                            }

                            fun positionToTabIndex(pointerX: Float): Int {
                                val directionalX = if (isRtl) measuredWidth - pointerX else pointerX
                                return (directionalX / slotWidthPx).toInt().coerceIn(0, tabCount - 1)
                            }

                            val downTabIndex = positionToTabIndex(downChange.position.x)
                            isPressed = true
                            var hasDragged = false
                            var accumulatedDragX = 0f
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
                                val deltaX = activeChange.positionChange().x
                                accumulatedDragX += abs(deltaX)
                                if (!hasDragged && accumulatedDragX > touchSlop) {
                                    hasDragged = true
                                    isDragging = true
                                }
                                if (hasDragged) {
                                    activeChange.consume()
                                    val rawFraction = positionToFraction(activeChange.position.x)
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
                            if (targetIndex != latestCurrentIndex) {
                                latestOnItemClick(targetItem)
                            }
                        }
                    },
        ) {
            val slotWidthPx = if (trackWidthPx > 0f) trackWidthPx / tabCount else 0f
            val visualFraction = if (isRtl) maxIndex - indicatorFraction.value else indicatorFraction.value
            val indicatorOffsetPx = (visualFraction * slotWidthPx).roundToInt()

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
                        .offset { IntOffset(x = indicatorOffsetPx, y = 0) }
                        .width(LiquidNavTabSlotWidth)
                        .height(LiquidNavThumbHeight)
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
                                    // glass re-samples live backdrop pixels at the pill's current x.
                                    indicatorFraction.value
                                },
                            ),
                )
            }

            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items.forEachIndexed { index, tabItem ->
                    val isHighlighted = highlightedIndex == index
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
                        label = "liquid_nav_tab_color_$index",
                    )
                    Column(
                        modifier =
                            Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .semantics {
                                    contentDescription = labelString
                                    role = Role.Tab
                                    selected = currentTabIndex == index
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
                        )
                    }
                }
            }
        }
    }
}
