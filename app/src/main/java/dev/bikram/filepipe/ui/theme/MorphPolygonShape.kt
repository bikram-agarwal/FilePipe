package dev.bikram.filepipe.ui.theme

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.toPath

/**
 * Adapts animated [Morph] polygons between two MaterialShapes to Compose's [Shape] contract.
 * Static polygons use Material 3's built-in `RoundedPolygon.toShape()`.
 */
internal class MorphPolygonShape(
    private val morph: Morph,
    private val progress: Float,
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val path = morph.toPath(progress = progress).asComposePath()
        path.transform(pathBoundsMatrix(path, size))
        return Outline.Generic(path)
    }
}

private fun pathBoundsMatrix(
    path: Path,
    size: Size,
): Matrix {
    val bounds = path.getBounds()
    val matrix = Matrix()
    matrix.scale(size.width / bounds.width, size.height / bounds.height)
    matrix.translate(-bounds.left, -bounds.top)
    return matrix
}
