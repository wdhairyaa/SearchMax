package com.assistantlauncher.ui.screens

import android.content.res.Configuration
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.assistantlauncher.ui.theme.ExpressiveType
import com.assistantlauncher.ui.theme.segmentedShape

@Composable
fun WelcomeScreen(onGetStarted: () -> Unit) {
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val pulse by rememberInfiniteTransition(label = "welcomePulse").animateFloat(
        initialValue = 1f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(2100),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    val intro = androidx.compose.runtime.remember { androidx.compose.animation.core.Animatable(0f) }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        intro.animateTo(1f, tween(420))
    }

    val highlights = listOf(
        "Near-0ms offline search for apps, settings & contacts",
        "Summon via power button, QS tile, widget, or edge handle",
        "100% private — zero internet permission, zero bloat"
    )

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        if (isLandscape) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .systemBarsPadding()
                    .padding(horizontal = 36.dp, vertical = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(32.dp)
            ) {
                WelcomeHero(
                    pulse = pulse,
                    centered = false,
                    modifier = Modifier
                        .weight(1f)
                        .graphicsLayer {
                            alpha = intro.value
                            translationY = (1f - intro.value) * 28f
                        }
                )
                WelcomeActions(
                    highlights = highlights,
                    onGetStarted = onGetStarted,
                    modifier = Modifier
                        .weight(1f)
                        .graphicsLayer {
                            val delayed = ((intro.value - 0.18f) / 0.82f).coerceIn(0f, 1f)
                            alpha = delayed
                            translationY = (1f - delayed) * 32f
                        }
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .systemBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 32.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(24.dp))
                WelcomeHero(
                    pulse = pulse,
                    centered = true,
                    modifier = Modifier.graphicsLayer {
                        alpha = intro.value
                        translationY = (1f - intro.value) * 28f
                    }
                )
                WelcomeActions(
                    highlights = highlights,
                    onGetStarted = onGetStarted,
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            val delayed = ((intro.value - 0.18f) / 0.82f).coerceIn(0f, 1f)
                            alpha = delayed
                            translationY = (1f - delayed) * 32f
                        }
                )
            }
        }
    }
}

@Composable
private fun WelcomeHero(
    pulse: Float,
    centered: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Box(
            modifier = Modifier
                .size(104.dp)
                .graphicsLayer {
                    scaleX = pulse
                    scaleY = pulse
                }
                .clip(RoundedCornerShape(percent = 30)),
            contentAlignment = Alignment.Center
        ) {
            androidx.compose.foundation.Image(
                painter = androidx.compose.ui.res.painterResource(com.assistantlauncher.R.drawable.ic_launcher_background),
                contentDescription = null,
                modifier = Modifier.fillMaxSize()
            )
            androidx.compose.foundation.Image(
                painter = androidx.compose.ui.res.painterResource(com.assistantlauncher.R.drawable.ic_launcher_foreground),
                contentDescription = "SearchMax icon",
                modifier = Modifier.fillMaxSize()
            )
        }

        Text(
            text = "SearchMax",
            style = ExpressiveType.WelcomeDisplay,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = if (centered) TextAlign.Center else TextAlign.Start
        )

        Text(
            text = "Blazingly fast, zero-bloat search anywhere on your phone — styled in Material 3 Expressive.",
            style = ExpressiveType.BodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = if (centered) TextAlign.Center else TextAlign.Start
        )
    }
}

@Composable
private fun WelcomeActions(
    highlights: List<String>,
    onGetStarted: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            highlights.forEachIndexed { index, line ->
                Surface(
                    shape = segmentedShape(index, highlights.size, outerDp = 20, innerDp = 8),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                        )
                        Text(
                            text = line,
                            style = ExpressiveType.Body,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        Button(
            onClick = onGetStarted,
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
        ) {
            Text(text = "Get started", style = ExpressiveType.Cta)
        }
    }
}
