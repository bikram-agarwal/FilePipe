package dev.bikram.filepipe.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import dev.bikram.filepipe.ui.theme.LiquidGlassBackdropHost
import dev.bikram.filepipe.ui.theme.LocalLiquidGlass
import dev.bikram.filepipe.ui.theme.defaultLiquidGlassTint

@Composable
internal fun AlertBarSurface(
    contentAlpha: Float,
    shadowAlpha: Float,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val barShape = MaterialTheme.shapes.full
    val liquidGlass = LocalLiquidGlass.current
    val surfaceColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val contentColor = MaterialTheme.colorScheme.onSurface
    Surface(
        modifier = modifier.graphicsLayer { alpha = shadowAlpha },
        shape = barShape,
        color = Color.Transparent,
        contentColor = contentColor,
        tonalElevation = 0.dp,
        shadowElevation = if (liquidGlass) 0.dp else 3.dp,
    ) {
        LiquidGlassBackdropHost(
            shape = barShape,
            modifier = Modifier.graphicsLayer { alpha = contentAlpha },
            tintColor = defaultLiquidGlassTint(surfaceColor),
            blurRadius = 4.5.dp,
            refractionHeight = 10.dp,
            refractionAmount = 10.dp,
        ) {
            Surface(
                shape = barShape,
                color = if (liquidGlass) Color.Transparent else surfaceColor,
                contentColor = contentColor,
                tonalElevation = if (liquidGlass) 0.dp else 3.dp,
                shadowElevation = 0.dp,
                content = content,
            )
        }
    }
}
