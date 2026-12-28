package dev.bikram.filepipe.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntOffset
import dev.bikram.filepipe.ui.feedback.SwipeThresholdHaptic
import dev.bikram.filepipe.ui.theme.reducedMotionAwareSpec
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

private const val REVEAL_VISIBILITY_THRESHOLD_PX = 4f
private const val FALLBACK_DRAG_CLAMP_PX = 10_000f

private class MutableFloatHolder(
    var value: Float = 0f,
)

private class MutableJobHolder(
    var value: Job? = null,
)

/**
 * Horizontal swipe with an explicit commit threshold (fraction of card width).
 * Used instead of [androidx.compose.material3.SwipeToDismissBox] because custom
 * [positionalThreshold] is unreliable in Material3 1.4+ (often stuck at ~50%).
 *
 * Uses a plain [Box] + [BoxScope.matchParentSize] instead of `BoxWithConstraints` /
 * `SubcomposeLayout` so LazyColumn prefetching and LookaheadScope passes stay fast while
 * scrolling, and mounts the background and haptic observer only while horizontally displaced.
 */
@Composable
fun DeliberateSwipeRevealCard(
    commitThresholdFraction: Float,
    cardShape: Shape,
    onSwipeStartToEnd: () -> Unit,
    onSwipeEndToStart: () -> Unit,
    backgroundContent: @Composable BoxScope.(draggingFromStart: Boolean, revealProgress: Float) -> Unit,
    modifier: Modifier = Modifier,
    allowSwipeStartToEnd: Boolean = true,
    allowSwipeEndToStart: Boolean = true,
    content: @Composable () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var offsetX by remember { mutableFloatStateOf(0f) }
    val laidOutWidthHolder = remember { MutableFloatHolder() }
    val settleJobHolder = remember { MutableJobHolder() }
    val settleAnimationSpec = reducedMotionAwareSpec(MaterialTheme.motionScheme.defaultSpatialSpec<Float>())

    // The gesture detector below lives inside a `pointerInput` whose keys are the allow-flags and
    // threshold fraction - deliberately NOT these callbacks, since re-keying on a new lambda
    // every recomposition would cancel an in-flight drag. Reading through snapshots keeps the
    // handler installed AND current. (Found in Remember, where it made toggle swipe actions
    // no-op on the second swipe; fixed in both apps.)
    val currentOnSwipeStartToEnd by rememberUpdatedState(onSwipeStartToEnd)
    val currentOnSwipeEndToStart by rememberUpdatedState(onSwipeEndToStart)
    val currentSettleAnimationSpec by rememberUpdatedState(settleAnimationSpec)

    val hasHorizontalOffset by remember { derivedStateOf { offsetX != 0f } }
    val revealDirection by remember {
        derivedStateOf {
            when {
                offsetX > REVEAL_VISIBILITY_THRESHOLD_PX -> 1
                offsetX < -REVEAL_VISIBILITY_THRESHOLD_PX -> -1
                else -> 0
            }
        }
    }

    if (hasHorizontalOffset) {
        SwipeThresholdHaptic {
            val widthPx = laidOutWidthHolder.value
            val thresholdPx = if (widthPx > 0f) widthPx * commitThresholdFraction else Float.POSITIVE_INFINITY
            thresholdPx.isFinite() &&
                thresholdPx > 0f &&
                (
                    (allowSwipeStartToEnd && offsetX >= thresholdPx) ||
                        (allowSwipeEndToStart && offsetX <= -thresholdPx)
                )
        }
    }

    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(cardShape)
                .onSizeChanged { measuredSize ->
                    laidOutWidthHolder.value = measuredSize.width.toFloat()
                },
    ) {
        if (revealDirection != 0) {
            DeliberateSwipeBackground(
                draggingFromStart = revealDirection > 0,
                offsetXProvider = { offsetX },
                thresholdPxProvider = {
                    val widthPx = laidOutWidthHolder.value
                    if (widthPx > 0f) widthPx * commitThresholdFraction else Float.POSITIVE_INFINITY
                },
                backgroundContent = backgroundContent,
                modifier = Modifier.matchParentSize(),
            )
        }

        val dragModifier =
            if (allowSwipeStartToEnd || allowSwipeEndToStart) {
                Modifier.pointerInput(
                    commitThresholdFraction,
                    allowSwipeStartToEnd,
                    allowSwipeEndToStart,
                ) {
                    detectHorizontalDragGestures(
                        onDragStart = {
                            settleJobHolder.value?.cancel()
                            settleJobHolder.value = null
                        },
                        onHorizontalDrag = { _, dragAmount ->
                            val widthPx =
                                size.width.toFloat().takeIf { it > 0f } ?: laidOutWidthHolder.value
                            val dragClampPx = if (widthPx > 0f) widthPx else FALLBACK_DRAG_CLAMP_PX
                            val minOffset = if (allowSwipeEndToStart) -dragClampPx else 0f
                            val maxOffset = if (allowSwipeStartToEnd) dragClampPx else 0f
                            offsetX = (offsetX + dragAmount).coerceIn(minOffset, maxOffset)
                        },
                        onDragEnd = {
                            val widthPx =
                                size.width.toFloat().takeIf { it > 0f } ?: laidOutWidthHolder.value
                            val thresholdPx =
                                if (widthPx > 0f) widthPx * commitThresholdFraction else Float.POSITIVE_INFINITY
                            settleJobHolder.value?.cancel()
                            settleJobHolder.value =
                                scope.launch {
                                    when {
                                        allowSwipeStartToEnd && offsetX >= thresholdPx -> {
                                            currentOnSwipeStartToEnd()
                                            offsetX = 0f
                                        }

                                        allowSwipeEndToStart && offsetX <= -thresholdPx -> {
                                            currentOnSwipeEndToStart()
                                            offsetX = 0f
                                        }

                                        else -> {
                                            val start = offsetX
                                            val anim = Animatable(start)
                                            anim.animateTo(
                                                targetValue = 0f,
                                                animationSpec = currentSettleAnimationSpec,
                                            ) {
                                                offsetX = value
                                            }
                                        }
                                    }
                                }
                        },
                        onDragCancel = {
                            settleJobHolder.value?.cancel()
                            settleJobHolder.value =
                                scope.launch {
                                    val start = offsetX
                                    val anim = Animatable(start)
                                    anim.animateTo(
                                        targetValue = 0f,
                                        animationSpec = currentSettleAnimationSpec,
                                    ) {
                                        offsetX = value
                                    }
                                }
                        },
                    )
                }
            } else {
                Modifier
            }

        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .offset { IntOffset(offsetX.roundToInt(), 0) }
                    .then(dragModifier),
        ) {
            content()
        }
    }
}

@Composable
private fun DeliberateSwipeBackground(
    draggingFromStart: Boolean,
    offsetXProvider: () -> Float,
    thresholdPxProvider: () -> Float,
    backgroundContent: @Composable BoxScope.(draggingFromStart: Boolean, revealProgress: Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val thresholdPx = thresholdPxProvider()
    val revealProgress =
        if (thresholdPx.isFinite() && thresholdPx > 0f) {
            (abs(offsetXProvider()) / thresholdPx).coerceIn(0f, 1f)
        } else {
            0f
        }
    Box(modifier = modifier) {
        backgroundContent(draggingFromStart, revealProgress)
    }
}
