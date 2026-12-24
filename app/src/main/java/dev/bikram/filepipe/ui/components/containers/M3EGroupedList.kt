package dev.bikram.filepipe.ui.components.containers

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.SegmentedListItem
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import dev.bikram.filepipe.ui.feedback.LocalHapticEnabled
import dev.bikram.filepipe.ui.feedback.performLongPressHaptic
import dev.bikram.filepipe.ui.theme.elevatedCardColors

enum class GroupPosition { FIRST, MIDDLE, LAST, ONLY }

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun segmentedItemShapes(position: GroupPosition): ListItemShapes =
    when (position) {
        GroupPosition.ONLY -> ListItemDefaults.segmentedShapes(index = 0, count = 1)
        GroupPosition.FIRST -> ListItemDefaults.segmentedShapes(index = 0, count = 3)
        GroupPosition.MIDDLE -> ListItemDefaults.segmentedShapes(index = 1, count = 3)
        GroupPosition.LAST -> ListItemDefaults.segmentedShapes(index = 2, count = 3)
    }

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun GroupedListItem(
    position: GroupPosition,
    modifier: Modifier = Modifier,
    color: Color? = null,
    content: @Composable () -> Unit,
) {
    val cardColors = elevatedCardColors()
    val containerColor = color ?: cardColors.containerColor
    SegmentedListItem(
        shapes = segmentedItemShapes(position),
        modifier = modifier.fillMaxWidth(),
        colors =
            ListItemDefaults.segmentedColors(
                containerColor = containerColor,
                contentColor = cardColors.contentColor,
                disabledContainerColor = containerColor,
                disabledContentColor = cardColors.contentColor,
            ),
        elevation = ListItemDefaults.elevation(elevation = 0.dp),
        contentPadding = PaddingValues(0.dp),
        content = content,
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun GroupedListItem(
    position: GroupPosition,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onLongClick: (() -> Unit)? = null,
    onLongClickLabel: String? = null,
    color: Color? = null,
    content: @Composable () -> Unit,
) {
    val cardColors = elevatedCardColors()
    val containerColor = color ?: cardColors.containerColor
    val hapticEnabled = LocalHapticEnabled.current
    val view = LocalView.current
    val hapticLongClick =
        if (onLongClick != null) {
            {
                if (hapticEnabled) view.performLongPressHaptic()
                onLongClick()
            }
        } else {
            null
        }
    SegmentedListItem(
        onClick = onClick,
        shapes = segmentedItemShapes(position),
        modifier = modifier.fillMaxWidth(),
        enabled = enabled,
        onLongClick = hapticLongClick,
        onLongClickLabel = onLongClickLabel,
        colors =
            ListItemDefaults.segmentedColors(
                containerColor = containerColor,
                contentColor = cardColors.contentColor,
                disabledContainerColor = containerColor,
                disabledContentColor = cardColors.contentColor,
            ),
        elevation = ListItemDefaults.elevation(elevation = 0.dp),
        contentPadding = PaddingValues(0.dp),
        content = content,
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun GroupedListColumn(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
    ) {
        content()
    }
}
