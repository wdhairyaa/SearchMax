package com.assistantlauncher.ui.theme

import android.graphics.Matrix
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.CornerRounding
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.circle
import androidx.graphics.shapes.pill
import androidx.graphics.shapes.rectangle
import androidx.graphics.shapes.star
import androidx.graphics.shapes.toPath

/**
 * Official Google Material 3 Expressive icon shapes powered by androidx.graphics:graphics-shapes.
 * Each polygon is normalized to [0..1] once and scaled smoothly into any container bounds.
 */
object ExpressiveIconShapes {

    private fun RoundedPolygon.normalizedShape(): Shape = RoundedPolygonShape(this)

    val Cookie4Sided: Shape by lazy {
        RoundedPolygon.star(
            numVerticesPerRadius = 4,
            innerRadius = 0.72f,
            rounding = CornerRounding(radius = 0.32f, smoothing = 0.2f),
            innerRounding = CornerRounding(radius = 0.32f, smoothing = 0.2f)
        ).normalizedShape()
    }

    val Cookie6Sided: Shape by lazy {
        RoundedPolygon.star(
            numVerticesPerRadius = 6,
            innerRadius = 0.78f,
            rounding = CornerRounding(radius = 0.28f, smoothing = 0.15f),
            innerRounding = CornerRounding(radius = 0.28f, smoothing = 0.15f)
        ).normalizedShape()
    }

    val Cookie8Sided: Shape by lazy {
        RoundedPolygon.star(
            numVerticesPerRadius = 8,
            innerRadius = 0.80f,
            rounding = CornerRounding(radius = 0.25f, smoothing = 0.15f),
            innerRounding = CornerRounding(radius = 0.25f, smoothing = 0.15f)
        ).normalizedShape()
    }

    val SoftBurst: Shape by lazy {
        RoundedPolygon.star(
            numVerticesPerRadius = 10,
            innerRadius = 0.78f,
            rounding = CornerRounding(radius = 0.20f, smoothing = 0.12f),
            innerRounding = CornerRounding(radius = 0.20f, smoothing = 0.12f)
        ).normalizedShape()
    }

    val Sunny: Shape by lazy {
        RoundedPolygon.star(
            numVerticesPerRadius = 8,
            innerRadius = 0.74f,
            rounding = CornerRounding(radius = 0.22f, smoothing = 0.35f),
            innerRounding = CornerRounding(radius = 0.22f, smoothing = 0.35f)
        ).normalizedShape()
    }

    val Clover4Leaf: Shape by lazy {
        RoundedPolygon.star(
            numVerticesPerRadius = 4,
            innerRadius = 0.44f,
            rounding = CornerRounding(radius = 0.48f, smoothing = 0.3f),
            innerRounding = CornerRounding(radius = 0.12f)
        ).normalizedShape()
    }

    val Pentagon: Shape by lazy {
        RoundedPolygon(
            numVertices = 5,
            rounding = CornerRounding(radius = 0.32f, smoothing = 0.25f)
        ).normalizedShape()
    }

    val Hexagon: Shape by lazy {
        RoundedPolygon(
            numVertices = 6,
            rounding = CornerRounding(radius = 0.28f, smoothing = 0.2f)
        ).normalizedShape()
    }

    val Squircle: Shape by lazy {
        RoundedPolygon.rectangle(
            width = 2f,
            height = 2f,
            rounding = CornerRounding(radius = 0.68f, smoothing = 0.6f)
        ).normalizedShape()
    }

    val Pill: Shape by lazy {
        RoundedPolygon.pill(width = 1.65f, height = 2.0f).normalizedShape()
    }

    val Arch: Shape by lazy {
        RoundedPolygon(
            vertices = floatArrayOf(
                0f, -1f,
                0.96f, -0.35f,
                0.96f, 0.92f,
                -0.96f, 0.92f,
                -0.96f, -0.35f
            ),
            perVertexRounding = listOf(
                CornerRounding(0.75f, smoothing = 0.5f),
                CornerRounding(0.65f, smoothing = 0.4f),
                CornerRounding(0.28f, smoothing = 0.2f),
                CornerRounding(0.28f, smoothing = 0.2f),
                CornerRounding(0.65f, smoothing = 0.4f)
            )
        ).normalizedShape()
    }

    val Circle: Shape by lazy {
        RoundedPolygon.circle(numVertices = 12).normalizedShape()
    }
}

private class RoundedPolygonShape(
    private val polygon: RoundedPolygon
) : Shape {
    private val rawAndroidPath = polygon.toPath()
    private val boundsRect = android.graphics.RectF().apply {
        rawAndroidPath.computeBounds(this, true)
    }

    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val scaledPath = android.graphics.Path(rawAndroidPath)
        val matrix = Matrix()
        val bw = boundsRect.width().coerceAtLeast(0.001f)
        val bh = boundsRect.height().coerceAtLeast(0.001f)
        val scale = minOf(size.width / bw, size.height / bh)
        val tx = (size.width - bw * scale) / 2f - boundsRect.left * scale
        val ty = (size.height - bh * scale) / 2f - boundsRect.top * scale
        matrix.setScale(scale, scale)
        matrix.postTranslate(tx, ty)
        scaledPath.transform(matrix)
        return Outline.Generic(scaledPath.asComposePath())
    }
}

@Composable
fun ExpressiveIconBadge(
    icon: ImageVector,
    shape: Shape,
    containerColor: Color,
    contentColor: Color,
    size: Dp = 44.dp,
    iconSize: Dp = size * 0.48f,
    contentDescription: String? = null,
    shapeRotationDegrees: Float = 0f,
    modifier: Modifier = Modifier
) {
    val stableShape = remember(shape) { shape }
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .graphicsLayer { rotationZ = shapeRotationDegrees }
                .clip(stableShape)
                .background(containerColor)
        )
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = contentColor,
            modifier = Modifier.size(iconSize)
        )
    }
}
