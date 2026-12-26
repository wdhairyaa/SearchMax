package com.assistantlauncher.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.assistantlauncher.data.StaticPalette

fun staticColorScheme(palette: StaticPalette, darkTheme: Boolean): ColorScheme = when (palette) {
    StaticPalette.SKY -> if (darkTheme) {
        darkColorScheme(
            primary = Color(0xFFADC6FF),
            onPrimary = Color(0xFF002E69),
            primaryContainer = Color(0xFF1D448F),
            onPrimaryContainer = Color(0xFFD8E2FF),
            secondary = Color(0xFFBEC6DC),
            onSecondary = Color(0xFF283041),
            secondaryContainer = Color(0xFF374258),
            onSecondaryContainer = Color(0xFFD6E2F8),
            tertiary = Color(0xFFDDBCE0),
            onTertiary = Color(0xFF3F2844),
            tertiaryContainer = Color(0xFF573C5C),
            onTertiaryContainer = Color(0xFFF8D8FC),
            background = Color(0xFF101319),
            onBackground = Color(0xFFE3E7F0),
            surface = Color(0xFF101319),
            onSurface = Color(0xFFE3E7F0),
            surfaceVariant = Color(0xFF444A58),
            onSurfaceVariant = Color(0xFFADB5C6),
            surfaceContainerLowest = Color(0xFF0B0E14),
            surfaceContainerLow = Color(0xFF1A1F29),
            surfaceContainer = Color(0xFF1E2430),
            surfaceContainerHigh = Color(0xFF252C3B),
            surfaceContainerHighest = Color(0xFF2F374A)
        )
    } else {
        lightColorScheme(
            primary = Color(0xFF365CA8),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFD6E3FF),
            onPrimaryContainer = Color(0xFF001B3F),
            secondary = Color(0xFF565E71),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFD8E2F3),
            onSecondaryContainer = Color(0xFF131D2D),
            tertiary = Color(0xFF705575),
            onTertiary = Color(0xFFFFFFFF),
            tertiaryContainer = Color(0xFFF3D9F5),
            onTertiaryContainer = Color(0xFF28132D),
            background = Color(0xFFF5F7FC),
            onBackground = Color(0xFF191C22),
            surface = Color(0xFFF5F7FC),
            onSurface = Color(0xFF191C22),
            surfaceVariant = Color(0xFFE0E4EE),
            onSurfaceVariant = Color(0xFF444A58),
            surfaceContainerLowest = Color(0xFFFFFFFF),
            surfaceContainerLow = Color(0xFFE9EFFA),
            surfaceContainer = Color(0xFFE3EAF6),
            surfaceContainerHigh = Color(0xFFDCE5F8),
            surfaceContainerHighest = Color(0xFFD2DEF3)
        )
    }

    StaticPalette.SAGE -> if (darkTheme) {
        darkColorScheme(
            primary = Color(0xFF9AD5B1),
            onPrimary = Color(0xFF00391E),
            primaryContainer = Color(0xFF115232),
            onPrimaryContainer = Color(0xFFB7EFD0),
            secondary = Color(0xFFB4CCB9),
            onSecondary = Color(0xFF203528),
            secondaryContainer = Color(0xFF34473A),
            onSecondaryContainer = Color(0xFFD2E6D7),
            tertiary = Color(0xFFA2CDDA),
            onTertiary = Color(0xFF023540),
            tertiaryContainer = Color(0xFF224C58),
            onTertiaryContainer = Color(0xFFC1E8F5),
            background = Color(0xFF0F1511),
            onBackground = Color(0xFFE0E7E1),
            surface = Color(0xFF0F1511),
            onSurface = Color(0xFFE0E7E1),
            surfaceVariant = Color(0xFF404942),
            onSurfaceVariant = Color(0xFFA9B8AD),
            surfaceContainerLowest = Color(0xFF0A100C),
            surfaceContainerLow = Color(0xFF18211B),
            surfaceContainer = Color(0xFF1D2821),
            surfaceContainerHigh = Color(0xFF243228),
            surfaceContainerHighest = Color(0xFF2E3F33)
        )
    } else {
        lightColorScheme(
            primary = Color(0xFF2C6B48),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFB7EFD0),
            onPrimaryContainer = Color(0xFF002111),
            secondary = Color(0xFF4E6355),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFD1E5D6),
            onSecondaryContainer = Color(0xFF0E2015),
            tertiary = Color(0xFF3B6470),
            onTertiary = Color(0xFFFFFFFF),
            tertiaryContainer = Color(0xFFCCE7F2),
            onTertiaryContainer = Color(0xFF001F29),
            background = Color(0xFFF4F8F4),
            onBackground = Color(0xFF161D18),
            surface = Color(0xFFF4F8F4),
            onSurface = Color(0xFF161D18),
            surfaceVariant = Color(0xFFDCE5DD),
            onSurfaceVariant = Color(0xFF414D44),
            surfaceContainerLowest = Color(0xFFFFFFFF),
            surfaceContainerLow = Color(0xFFE8F2EA),
            surfaceContainer = Color(0xFFE0ECE2),
            surfaceContainerHigh = Color(0xFFD6E8DA),
            surfaceContainerHighest = Color(0xFFCCE0D0)
        )
    }

    StaticPalette.CLAY -> if (darkTheme) {
        darkColorScheme(
            primary = Color(0xFFFFB598),
            onPrimary = Color(0xFF5C1A01),
            primaryContainer = Color(0xFF7B2E11),
            onPrimaryContainer = Color(0xFFFFDBCD),
            secondary = Color(0xFFE7BDB0),
            onSecondary = Color(0xFF442A21),
            secondaryContainer = Color(0xFF4B3830),
            onSecondaryContainer = Color(0xFFF7DED4),
            tertiary = Color(0xFFD8C68D),
            onTertiary = Color(0xFF3A2F05),
            tertiaryContainer = Color(0xFF4D411C),
            onTertiaryContainer = Color(0xFFF5E4B2),
            background = Color(0xFF17110E),
            onBackground = Color(0xFFF0E3DD),
            surface = Color(0xFF17110E),
            onSurface = Color(0xFFF0E3DD),
            surfaceVariant = Color(0xFF53433D),
            onSurfaceVariant = Color(0xFFC6B1A8),
            surfaceContainerLowest = Color(0xFF110B09),
            surfaceContainerLow = Color(0xFF251B17),
            surfaceContainer = Color(0xFF2B201B),
            surfaceContainerHigh = Color(0xFF342620),
            surfaceContainerHighest = Color(0xFF402F28)
        )
    } else {
        lightColorScheme(
            primary = Color(0xFF9A4526),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFFFDBCD),
            onPrimaryContainer = Color(0xFF360F00),
            secondary = Color(0xFF77574B),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFF2DDD3),
            onSecondaryContainer = Color(0xFF2B160E),
            tertiary = Color(0xFF6B5D2E),
            onTertiary = Color(0xFFFFFFFF),
            tertiaryContainer = Color(0xFFF1E3B8),
            onTertiaryContainer = Color(0xFF231B00),
            background = Color(0xFFFCF6F3),
            onBackground = Color(0xFF221A16),
            surface = Color(0xFFFCF6F3),
            onSurface = Color(0xFF221A16),
            surfaceVariant = Color(0xFFF1DFD6),
            onSurfaceVariant = Color(0xFF57463E),
            surfaceContainerLowest = Color(0xFFFFFFFF),
            surfaceContainerLow = Color(0xFFF7EAE4),
            surfaceContainer = Color(0xFFF3E2DA),
            surfaceContainerHigh = Color(0xFFF1DBD1),
            surfaceContainerHighest = Color(0xFFEBD0C4)
        )
    }

    StaticPalette.IRIS -> if (darkTheme) {
        darkColorScheme(
            primary = Color(0xFFCFBCFF),
            onPrimary = Color(0xFF381573),
            primaryContainer = Color(0xFF4F2E8B),
            onPrimaryContainer = Color(0xFFE9DDFF),
            secondary = Color(0xFFCBC2DB),
            onSecondary = Color(0xFF332D41),
            secondaryContainer = Color(0xFF413552),
            onSecondaryContainer = Color(0xFFE6DBF5),
            tertiary = Color(0xFFEFB8C8),
            onTertiary = Color(0xFF492532),
            tertiaryContainer = Color(0xFF5E2C44),
            onTertiaryContainer = Color(0xFFFFD8E8),
            background = Color(0xFF131019),
            onBackground = Color(0xFFEAE3F3),
            surface = Color(0xFF131019),
            onSurface = Color(0xFFEAE3F3),
            surfaceVariant = Color(0xFF49454E),
            onSurfaceVariant = Color(0xFFB8ADC7),
            surfaceContainerLowest = Color(0xFF0E0B13),
            surfaceContainerLow = Color(0xFF1E1829),
            surfaceContainer = Color(0xFF241D32),
            surfaceContainerHigh = Color(0xFF2C243B),
            surfaceContainerHighest = Color(0xFF372D4A)
        )
    } else {
        lightColorScheme(
            primary = Color(0xFF6746A4),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFE9DDFF),
            onPrimaryContainer = Color(0xFF22005D),
            secondary = Color(0xFF625B71),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFE3D9F0),
            onSecondaryContainer = Color(0xFF1F152E),
            tertiary = Color(0xFF7E5260),
            onTertiary = Color(0xFFFFFFFF),
            tertiaryContainer = Color(0xFFFFD8E8),
            onTertiaryContainer = Color(0xFF370B21),
            background = Color(0xFFF7F4FC),
            onBackground = Color(0xFF1D1922),
            surface = Color(0xFFF7F4FC),
            onSurface = Color(0xFF1D1922),
            surfaceVariant = Color(0xFFE7E0EE),
            onSurfaceVariant = Color(0xFF4D4558),
            surfaceContainerLowest = Color(0xFFFFFFFF),
            surfaceContainerLow = Color(0xFFEFE8F9),
            surfaceContainer = Color(0xFFE9E0F6),
            surfaceContainerHigh = Color(0xFFE3D8F4),
            surfaceContainerHighest = Color(0xFFD9CDEF)
        )
    }

    StaticPalette.AMBER -> if (darkTheme) {
        darkColorScheme(
            primary = Color(0xFFF6BF48),
            onPrimary = Color(0xFF452C00),
            primaryContainer = Color(0xFF634200),
            onPrimaryContainer = Color(0xFFFFDF9E),
            secondary = Color(0xFFD8C5A0),
            onSecondary = Color(0xFF3B2F15),
            secondaryContainer = Color(0xFF463C28),
            onSecondaryContainer = Color(0xFFEFE0C0),
            tertiary = Color(0xFFB1CFAF),
            onTertiary = Color(0xFF1E361F),
            tertiaryContainer = Color(0xFF2E4730),
            onTertiaryContainer = Color(0xFFD2EBD0),
            background = Color(0xFF16130C),
            onBackground = Color(0xFFECE5D6),
            surface = Color(0xFF16130C),
            onSurface = Color(0xFFECE5D6),
            surfaceVariant = Color(0xFF4D4639),
            onSurfaceVariant = Color(0xFFBFB5A0),
            surfaceContainerLowest = Color(0xFF100E08),
            surfaceContainerLow = Color(0xFF231E14),
            surfaceContainer = Color(0xFF292317),
            surfaceContainerHigh = Color(0xFF312A1C),
            surfaceContainerHighest = Color(0xFF3C3323)
        )
    } else {
        lightColorScheme(
            primary = Color(0xFF875C00),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFFFDF9E),
            onPrimaryContainer = Color(0xFF2B1B00),
            secondary = Color(0xFF6C5D3F),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFEFE1C4),
            onSecondaryContainer = Color(0xFF251A04),
            tertiary = Color(0xFF4C654B),
            onTertiary = Color(0xFFFFFFFF),
            tertiaryContainer = Color(0xFFD6EAD2),
            onTertiaryContainer = Color(0xFF112212),
            background = Color(0xFFFBF7EE),
            onBackground = Color(0xFF1F1B13),
            surface = Color(0xFFFBF7EE),
            onSurface = Color(0xFF1F1B13),
            surfaceVariant = Color(0xFFECE2CD),
            onSurfaceVariant = Color(0xFF524938),
            surfaceContainerLowest = Color(0xFFFFFFFF),
            surfaceContainerLow = Color(0xFFF4ECD9),
            surfaceContainer = Color(0xFFF0E6CF),
            surfaceContainerHigh = Color(0xFFECE0C5),
            surfaceContainerHighest = Color(0xFFE4D6B8)
        )
    }

    StaticPalette.ROSE -> if (darkTheme) {
        darkColorScheme(
            primary = Color(0xFFFFB0C9),
            onPrimary = Color(0xFF630B32),
            primaryContainer = Color(0xFF812046),
            onPrimaryContainer = Color(0xFFFFD9E4),
            secondary = Color(0xFFE2BDC6),
            onSecondary = Color(0xFF422931),
            secondaryContainer = Color(0xFF4C343D),
            onSecondaryContainer = Color(0xFFF6DAE2),
            tertiary = Color(0xFFF0BD94),
            onTertiary = Color(0xFF482910),
            tertiaryContainer = Color(0xFF543C22),
            onTertiaryContainer = Color(0xFFF9DFC2),
            background = Color(0xFF171013),
            onBackground = Color(0xFFF0E2E6),
            surface = Color(0xFF171013),
            onSurface = Color(0xFFF0E2E6),
            surfaceVariant = Color(0xFF514347),
            onSurfaceVariant = Color(0xFFC5B0B6),
            surfaceContainerLowest = Color(0xFF110B0D),
            surfaceContainerLow = Color(0xFF25191E),
            surfaceContainer = Color(0xFF2B1E23),
            surfaceContainerHigh = Color(0xFF34242A),
            surfaceContainerHighest = Color(0xFF402D35)
        )
    } else {
        lightColorScheme(
            primary = Color(0xFF9E335C),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFFFD9E4),
            onPrimaryContainer = Color(0xFF3D001D),
            secondary = Color(0xFF74565F),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFF0D8DF),
            onSecondaryContainer = Color(0xFF2C151C),
            tertiary = Color(0xFF7B5733),
            onTertiary = Color(0xFFFFFFFF),
            tertiaryContainer = Color(0xFFF8DFC2),
            onTertiaryContainer = Color(0xFF2B1904),
            background = Color(0xFFFCF4F6),
            onBackground = Color(0xFF22191C),
            surface = Color(0xFFFCF4F6),
            onSurface = Color(0xFF22191C),
            surfaceVariant = Color(0xFFF2DCE2),
            onSurfaceVariant = Color(0xFF57444A),
            surfaceContainerLowest = Color(0xFFFFFFFF),
            surfaceContainerLow = Color(0xFFF6E7EC),
            surfaceContainer = Color(0xFFF2DFE5),
            surfaceContainerHigh = Color(0xFFEFD7DF),
            surfaceContainerHighest = Color(0xFFE9CDD6)
        )
    }
}

/**
 * Turns the main background and popup sheet surface pure black (#000000)
 * while keeping raised row pills and cards clearly visible with crisp OLED contrast.
 */
fun ColorScheme.toAmoled(): ColorScheme = copy(
    background = Color.Black,
    surface = Color.Black,
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color.Black,
    surfaceContainer = lerp(Color.Black, surfaceContainer, 0.88f),
    surfaceContainerHigh = lerp(Color.Black, surfaceContainerHigh, 0.94f),
    surfaceContainerHighest = surfaceContainerHighest,
    surfaceVariant = lerp(Color.Black, surfaceVariant, 0.88f)
)

/**
 * Generates a harmonious Material 3 Expressive tonal ColorScheme from any hue (0..360).
 */
fun customColorScheme(rawHue: Float, darkTheme: Boolean): ColorScheme {
    val h = ((rawHue % 360f) + 360f) % 360f
    val hTertiary = (h + 52f) % 360f
    return if (darkTheme) {
        darkColorScheme(
            primary = hslColor(h, 0.78f, 0.78f),
            onPrimary = hslColor(h, 0.70f, 0.16f),
            primaryContainer = hslColor(h, 0.56f, 0.28f),
            onPrimaryContainer = hslColor(h, 0.85f, 0.90f),
            secondary = hslColor(h, 0.28f, 0.78f),
            onSecondary = hslColor(h, 0.26f, 0.19f),
            secondaryContainer = hslColor(h, 0.24f, 0.27f),
            onSecondaryContainer = hslColor(h, 0.38f, 0.90f),
            tertiary = hslColor(hTertiary, 0.50f, 0.78f),
            onTertiary = hslColor(hTertiary, 0.45f, 0.19f),
            tertiaryContainer = hslColor(hTertiary, 0.36f, 0.29f),
            onTertiaryContainer = hslColor(hTertiary, 0.65f, 0.91f),
            background = hslColor(h, 0.14f, 0.08f),
            onBackground = hslColor(h, 0.12f, 0.91f),
            surface = hslColor(h, 0.14f, 0.08f),
            onSurface = hslColor(h, 0.12f, 0.91f),
            surfaceVariant = hslColor(h, 0.12f, 0.28f),
            onSurfaceVariant = hslColor(h, 0.12f, 0.75f),
            surfaceContainerLowest = hslColor(h, 0.14f, 0.05f),
            surfaceContainerLow = hslColor(h, 0.14f, 0.12f),
            surfaceContainer = hslColor(h, 0.14f, 0.15f),
            surfaceContainerHigh = hslColor(h, 0.14f, 0.19f),
            surfaceContainerHighest = hslColor(h, 0.14f, 0.23f),
            outline = hslColor(h, 0.10f, 0.55f),
            outlineVariant = hslColor(h, 0.12f, 0.28f)
        )
    } else {
        lightColorScheme(
            primary = hslColor(h, 0.62f, 0.36f),
            onPrimary = Color.White,
            primaryContainer = hslColor(h, 0.80f, 0.89f),
            onPrimaryContainer = hslColor(h, 0.72f, 0.14f),
            secondary = hslColor(h, 0.20f, 0.38f),
            onSecondary = Color.White,
            secondaryContainer = hslColor(h, 0.34f, 0.90f),
            onSecondaryContainer = hslColor(h, 0.30f, 0.16f),
            tertiary = hslColor(hTertiary, 0.38f, 0.36f),
            onTertiary = Color.White,
            tertiaryContainer = hslColor(hTertiary, 0.62f, 0.90f),
            onTertiaryContainer = hslColor(hTertiary, 0.50f, 0.15f),
            background = hslColor(h, 0.25f, 0.97f),
            onBackground = hslColor(h, 0.14f, 0.12f),
            surface = hslColor(h, 0.25f, 0.97f),
            onSurface = hslColor(h, 0.14f, 0.12f),
            surfaceVariant = hslColor(h, 0.18f, 0.90f),
            onSurfaceVariant = hslColor(h, 0.12f, 0.32f),
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = hslColor(h, 0.26f, 0.94f),
            surfaceContainer = hslColor(h, 0.26f, 0.92f),
            surfaceContainerHigh = hslColor(h, 0.26f, 0.89f),
            surfaceContainerHighest = hslColor(h, 0.26f, 0.86f),
            outline = hslColor(h, 0.10f, 0.48f),
            outlineVariant = hslColor(h, 0.16f, 0.80f)
        )
    }
}

/**
 * Crisp neutral grayscale monochromatic Material 3 palette.
 */
fun ColorScheme.toMonochrome(darkTheme: Boolean): ColorScheme = if (darkTheme) {
    copy(
        primary = Color(0xFFE6E6E6),
        onPrimary = Color(0xFF141414),
        primaryContainer = Color(0xFF3A3A3A),
        onPrimaryContainer = Color(0xFFF2F2F2),
        secondary = Color(0xFFCCCCCC),
        onSecondary = Color(0xFF1C1C1C),
        secondaryContainer = Color(0xFF2F2F2F),
        onSecondaryContainer = Color(0xFFE8E8E8),
        tertiary = Color(0xFFD8D8D8),
        onTertiary = Color(0xFF1A1A1A),
        tertiaryContainer = Color(0xFF363636),
        onTertiaryContainer = Color(0xFFEEEEEE),
        background = Color(0xFF121212),
        onBackground = Color(0xFFEAEAEA),
        surface = Color(0xFF121212),
        onSurface = Color(0xFFEAEAEA),
        surfaceVariant = Color(0xFF3A3A3A),
        onSurfaceVariant = Color(0xFFB8B8B8),
        surfaceContainerLowest = Color(0xFF0C0C0C),
        surfaceContainerLow = Color(0xFF1A1A1A),
        surfaceContainer = Color(0xFF202020),
        surfaceContainerHigh = Color(0xFF282828),
        surfaceContainerHighest = Color(0xFF333333),
        outline = Color(0xFF888888),
        outlineVariant = Color(0xFF3A3A3A)
    )
} else {
    copy(
        primary = Color(0xFF1C1C1C),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFE2E2E2),
        onPrimaryContainer = Color(0xFF121212),
        secondary = Color(0xFF474747),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFE8E8E8),
        onSecondaryContainer = Color(0xFF1A1A1A),
        tertiary = Color(0xFF333333),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFDFDFDF),
        onTertiaryContainer = Color(0xFF161616),
        background = Color(0xFFF6F6F6),
        onBackground = Color(0xFF191919),
        surface = Color(0xFFF6F6F6),
        onSurface = Color(0xFF191919),
        surfaceVariant = Color(0xFFE2E2E2),
        onSurfaceVariant = Color(0xFF4E4E4E),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFF0F0F0),
        surfaceContainer = Color(0xFFEBEBEB),
        surfaceContainerHigh = Color(0xFFE5E5E5),
        surfaceContainerHighest = Color(0xFFDDDDDD),
        outline = Color(0xFF777777),
        outlineVariant = Color(0xFFCFCFCF)
    )
}

fun hslColor(hue: Float, saturation: Float, lightness: Float): Color {
    val h = ((hue % 360f) + 360f) % 360f
    val c = (1f - kotlin.math.abs(2f * lightness - 1f)) * saturation
    val x = c * (1f - kotlin.math.abs(((h / 60f) % 2f) - 1f))
    val m = lightness - c / 2f
    val (r1, g1, b1) = when {
        h < 60f -> Triple(c, x, 0f)
        h < 120f -> Triple(x, c, 0f)
        h < 180f -> Triple(0f, c, x)
        h < 240f -> Triple(0f, x, c)
        h < 300f -> Triple(x, 0f, c)
        else -> Triple(c, 0f, x)
    }
    return Color(
        red = (r1 + m).coerceIn(0f, 1f),
        green = (g1 + m).coerceIn(0f, 1f),
        blue = (b1 + m).coerceIn(0f, 1f)
    )
}

