package com.assistantlauncher.ui.theme

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize

/**
 * Gentle, calm, springy Material 3 Expressive motion tokens tuned for 120Hz / 90Hz / 60Hz.
 * Slightly slower and softer than v0.3 so entries glide smoothly instead of jumping abruptly.
 */
object ExpressiveMotion {
    val SpatialSpringFloat = spring<Float>(
        dampingRatio = 0.78f,
        stiffness = 260f
    )

    val SpatialSpringSize = spring<IntSize>(
        dampingRatio = 0.84f,
        stiffness = 240f
    )

    val SpatialSpringOffset = spring<IntOffset>(
        dampingRatio = 0.82f,
        stiffness = 240f
    )

    val GentlePressSpring = spring<Float>(
        dampingRatio = 0.74f,
        stiffness = Spring.StiffnessMediumLow
    )

    fun sectionEnter(fromBottom: Boolean = false): EnterTransition =
        fadeIn(tween(durationMillis = 220)) +
            expandVertically(
                animationSpec = SpatialSpringSize,
                expandFrom = if (fromBottom) Alignment.Bottom else Alignment.Top
            )

    fun sectionExit(toBottom: Boolean = false): ExitTransition =
        fadeOut(tween(durationMillis = 160)) +
            shrinkVertically(
                animationSpec = tween(durationMillis = 190),
                shrinkTowards = if (toBottom) Alignment.Bottom else Alignment.Top
            )
}
