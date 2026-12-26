package com.assistantlauncher.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.assistantlauncher.data.LandscapeSide
import com.assistantlauncher.ui.theme.ExpressiveType

/**
 * Minimal phone mockup showing both ways to trigger SearchMax as Default Digital Assistant:
 * 1) Long-press power button on the right bezel
 * 2) Diagonal swipe up from a bottom corner
 */
@Composable
fun AssistantHowToMockup(modifier: Modifier = Modifier) {
    val pulse = rememberInfiniteTransition(label = "assistantMockupPulse")
    val ringAlpha by pulse.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(tween(1150), RepeatMode.Reverse),
        label = "powerPulseAlpha"
    )
    val arrowShift by pulse.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1300), RepeatMode.Restart),
        label = "swipeShift"
    )

    val frameColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
    val screenBg = MaterialTheme.colorScheme.surfaceContainerLowest
    val primary = MaterialTheme.colorScheme.primary
    val primaryContainer = MaterialTheme.colorScheme.primaryContainer
    val barBg = MaterialTheme.colorScheme.surfaceContainerHigh

    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Minimal Phone Frame
            Box(
                modifier = Modifier
                    .width(96.dp)
                    .height(176.dp)
            ) {
                // Inner screen
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(end = 3.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(screenBg)
                        .border(1.8.dp, frameColor, RoundedCornerShape(18.dp))
                ) {
                    // Camera dot
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 7.dp)
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(frameColor)
                    )

                    // Mini SearchMax floating popup preview
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(horizontal = 7.dp, vertical = 16.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(barBg)
                            .padding(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            repeat(3) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(6.dp)
                                        .clip(CircleShape)
                                        .background(primaryContainer)
                                )
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(16.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                                .padding(horizontal = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = primary,
                                modifier = Modifier.size(9.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .width(24.dp)
                                    .height(3.dp)
                                    .clip(CircleShape)
                                    .background(frameColor.copy(alpha = 0.55f))
                            )
                        }
                    }

                    // Diagonal swipe gesture indicator from bottom-left corner
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val start = Offset(size.width * 0.14f, size.height * 0.94f)
                        val end = Offset(size.width * 0.44f, size.height * 0.72f)
                        val tip = Offset(
                            start.x + (end.x - start.x) * (0.45f + 0.55f * arrowShift),
                            start.y + (end.y - start.y) * (0.45f + 0.55f * arrowShift)
                        )
                        drawLine(
                            color = primary.copy(alpha = 0.85f * (1f - arrowShift * 0.4f)),
                            start = start,
                            end = tip,
                            strokeWidth = 5f,
                            cap = StrokeCap.Round
                        )
                        drawCircle(
                            color = primary.copy(alpha = 0.95f * (1f - arrowShift * 0.35f)),
                            radius = 6f,
                            center = tip
                        )
                    }

                    // Gesture pill at bottom
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 5.dp)
                            .width(28.dp)
                            .height(2.5.dp)
                            .clip(CircleShape)
                            .background(frameColor)
                    )
                }

                // Pulsing Power Button on right bezel
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(y = 50.dp)
                        .width(4.dp)
                        .height(24.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(primary.copy(alpha = ringAlpha))
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 5.dp, y = 45.dp)
                        .size(34.dp)
                        .clip(CircleShape)
                        .border(2.dp, primary.copy(alpha = ringAlpha * 0.65f), CircleShape)
                )
            }

            // Clear 2-step legend
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .padding(top = 3.dp)
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(primary)
                    )
                    Column {
                        Text(
                            text = "Hold power button",
                            style = ExpressiveType.CardTitle,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Long press side key to pop up",
                            style = ExpressiveType.Body,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .padding(top = 3.dp)
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(primary)
                    )
                    Column {
                        Text(
                            text = "Swipe bottom corner",
                            style = ExpressiveType.CardTitle,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Slide diagonally inward from either corner",
                            style = ExpressiveType.Body,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

/**
 * Live minimal phone mockup showing the Floating Sidebar handle reacting in real time
 * to side, vertical position, height, thickness, opacity, and edge margin sliders.
 */
@Composable
fun FloatingSidebarPreviewMockup(
    side: LandscapeSide,
    positionPercent: Int,
    heightDp: Int,
    thicknessDp: Int,
    opacityPercent: Int,
    marginDp: Int,
    amoledProtection: Boolean,
    modifier: Modifier = Modifier
) {
    val frameColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
    val screenBg = MaterialTheme.colorScheme.surfaceContainerLowest
    val primary = MaterialTheme.colorScheme.primary
    val subtleCard = MaterialTheme.colorScheme.surfaceContainerHigh

    val previewHeightDp = (heightDp * 0.62f).coerceIn(24f, 74f).dp
    val previewThicknessDp = (thicknessDp * 0.9f).coerceIn(2.5f, 12f).dp
    val previewMarginDp = (marginDp * 0.55f).coerceIn(0f, 13f).dp
    val previewAlpha = (opacityPercent / 100f).coerceIn(0.2f, 1f)
    val isLeft = side == LandscapeSide.LEFT

    val handleShape = when {
        marginDp > 0 -> CircleShape
        isLeft -> RoundedCornerShape(topEnd = 10.dp, bottomEnd = 10.dp)
        else -> RoundedCornerShape(topStart = 10.dp, bottomStart = 10.dp)
    }

    val yBiasFraction = ((positionPercent - 15) / 70f).coerceIn(0f, 1f)

    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Minimal Phone Frame with LIVE edge handle preview
            Box(
                modifier = Modifier
                    .width(96.dp)
                    .height(176.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(screenBg)
                    .border(1.8.dp, frameColor, RoundedCornerShape(18.dp))
            ) {
                // Camera dot
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 7.dp)
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(frameColor)
                )

                // Subtle mock home screen placeholders
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(22.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(subtleCard.copy(alpha = 0.7f))
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        repeat(3) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(16.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(subtleCard.copy(alpha = 0.55f))
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        repeat(3) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(16.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(subtleCard.copy(alpha = 0.40f))
                            )
                        }
                    }
                }

                // Live sidebar handle positioned accurately on Left or Right edge
                val usableTop = 24f
                val usableRange = (176f - 48f - previewHeightDp.value).coerceAtLeast(10f)
                val topOffsetDp = (usableTop + usableRange * yBiasFraction).dp

                Box(
                    modifier = Modifier
                        .align(if (isLeft) Alignment.TopStart else Alignment.TopEnd)
                        .offset(
                            x = if (isLeft) previewMarginDp else -previewMarginDp,
                            y = topOffsetDp
                        )
                        .width(previewThicknessDp)
                        .height(previewHeightDp)
                        .alpha(previewAlpha)
                        .clip(handleShape)
                        .background(primary)
                )

                // Curved tiny tap hint arrow pointing to handle
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cy = (topOffsetDp.toPx() + previewHeightDp.toPx() / 2f)
                    val path = Path().apply {
                        if (isLeft) {
                            moveTo(size.width * 0.34f, cy)
                            lineTo(size.width * 0.16f, cy)
                        } else {
                            moveTo(size.width * 0.66f, cy)
                            lineTo(size.width * 0.84f, cy)
                        }
                    }
                    drawPath(
                        path = path,
                        color = primary.copy(alpha = 0.55f),
                        style = Stroke(width = 3.5f, cap = StrokeCap.Round)
                    )
                }

                // Gesture pill at bottom
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 5.dp)
                        .width(28.dp)
                        .height(2.5.dp)
                        .clip(CircleShape)
                        .background(frameColor)
                )
            }

            // Live legend
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Live preview",
                    style = ExpressiveType.CardTitle,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Tap the ${side.label.lowercase()} edge bar anywhere to open search",
                    style = ExpressiveType.Body,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = if (marginDp == 0) "Flush edge (0 px)" else "${marginDp} dp from edge",
                        style = ExpressiveType.ModeChip,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                if (amoledProtection) {
                    Text(
                        text = "Fades invisible when idle",
                        style = ExpressiveType.ModeChip,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}
