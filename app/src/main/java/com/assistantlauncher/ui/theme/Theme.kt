package com.assistantlauncher.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.assistantlauncher.data.AppPreferences
import com.assistantlauncher.data.ThemeMode

private val ExpressiveShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(34.dp)
)

@Composable
fun AssistantLauncherTheme(
    prefs: AppPreferences,
    applySystemBars: Boolean = true,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()
    val darkTheme = when (prefs.themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val baseScheme = if (prefs.useStaticColors) {
        customColorScheme(prefs.customColorHue, darkTheme)
    } else {
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    }

    val monoAdjusted = if (prefs.monochromaticTheme) {
        baseScheme.toMonochrome(darkTheme)
    } else {
        baseScheme
    }

    val colorScheme = if (darkTheme && prefs.amoledTheme) {
        monoAdjusted.toAmoled()
    } else {
        monoAdjusted
    }

    val fontPack = remember(prefs.appFont, prefs.customFontName) {
        FontManager.getPack(context, prefs.appFont, prefs.customFontName)
    }
    val typeScale = remember(fontPack) {
        buildExpressiveTypeScale(fontPack)
    }
    val materialTypography = remember(typeScale) {
        typeScale.materialTypography()
    }

    val view = LocalView.current
    if (applySystemBars && !view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalExpressiveType provides typeScale) {
        MaterialTheme(
            colorScheme = colorScheme,
            shapes = ExpressiveShapes,
            typography = materialTypography,
            content = content
        )
    }
}

fun segmentedShape(index: Int, count: Int, outerDp: Int = 24, innerDp: Int = 9): RoundedCornerShape {
    if (count <= 1) return RoundedCornerShape(outerDp.dp)
    return when (index) {
        0 -> RoundedCornerShape(
            topStart = outerDp.dp,
            topEnd = outerDp.dp,
            bottomStart = innerDp.dp,
            bottomEnd = innerDp.dp
        )
        count - 1 -> RoundedCornerShape(
            topStart = innerDp.dp,
            topEnd = innerDp.dp,
            bottomStart = outerDp.dp,
            bottomEnd = outerDp.dp
        )
        else -> RoundedCornerShape(innerDp.dp)
    }
}

val OkContainerLight = Color(0xFFD4F0DC)
val OkContentLight = Color(0xFF0F4C24)
val OkContainerDark = Color(0xFF1D472C)
val OkContentDark = Color(0xFFA6F0BE)

val WarnContainerLight = Color(0xFFFDE7CC)
val WarnContentLight = Color(0xFF663C00)
val WarnContainerDark = Color(0xFF52340B)
val WarnContentDark = Color(0xFFFFDCAB)
