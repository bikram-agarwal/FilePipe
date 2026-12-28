package dev.bikram.filepipe.ui.components

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Immutable
data class SelectionActionItem(
    val key: String,
    val symbolName: String,
    @param:StringRes val labelRes: Int,
    @param:StringRes val contentDescriptionRes: Int = labelRes,
    val iconSize: Dp = 22.dp,
    val enabled: Boolean = true,
    val destructive: Boolean = false,
    val onClick: () -> Unit,
)

@Immutable
data class SelectionChromeState(
    val selectedCount: Int,
    val barActions: List<SelectionActionItem>,
    val fabActions: List<SelectionActionItem> = emptyList(),
)
