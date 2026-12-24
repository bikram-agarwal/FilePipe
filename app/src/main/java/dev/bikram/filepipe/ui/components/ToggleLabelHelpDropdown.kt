package dev.bikram.filepipe.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.bikram.filepipe.ui.common.FilePipeMaterialRoundedSymbol

/**
 * Outlined info control that opens a short help popover, matching the rule editor toggles.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ToggleLabelHelpDropdown(
    tipText: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        FilePipeIconButton(
            onClick = {
                menuExpanded = true
            },
            modifier = Modifier.size(40.dp),
        ) {
            FilePipeMaterialRoundedSymbol(
                name = "info",
                contentDescription = contentDescription,
                filled = false,
                size = 20.dp,
                modifier = Modifier.size(20.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        DropdownMenuPopup(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
            modifier = Modifier.widthIn(max = 300.dp),
        ) {
            FilePipeDropdownMenuGroup(shapes = MenuDefaults.groupShape(index = 0, count = 1)) {
                Text(
                    text = tipText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                )
            }
        }
    }
}
