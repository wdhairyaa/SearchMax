package com.assistantlauncher.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

@Immutable
data class ExpressiveTypeScale(
    val pack: FontFamilyPack,
    val welcomeDisplay: TextStyle,
    val screenTitle: TextStyle,
    val popupHeader: TextStyle,
    val rowTitle: TextStyle,
    val rowTitlePressed: TextStyle,
    val searchEntryTitle: TextStyle,
    val searchEntryTitleCompact: TextStyle,
    val cardTitle: TextStyle,
    val modeChip: TextStyle,
    val sectionLabel: TextStyle,
    val body: TextStyle,
    val bodyLarge: TextStyle,
    val cta: TextStyle,
    val navLabel: TextStyle,
    val navLabelActive: TextStyle
) {
    fun materialTypography(): Typography = Typography(
        displaySmall = welcomeDisplay,
        headlineMedium = screenTitle,
        titleLarge = popupHeader,
        titleMedium = rowTitle,
        titleSmall = cardTitle,
        bodyLarge = bodyLarge,
        bodyMedium = body,
        labelLarge = cta,
        labelMedium = sectionLabel,
        labelSmall = modeChip
    )
}

fun buildExpressiveTypeScale(pack: FontFamilyPack): ExpressiveTypeScale = ExpressiveTypeScale(
    pack = pack,
    welcomeDisplay = TextStyle(
        fontFamily = pack.display,
        fontWeight = FontWeight(720),
        fontSize = 32.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.7).sp
    ),
    screenTitle = TextStyle(
        fontFamily = pack.display,
        fontWeight = FontWeight(680),
        fontSize = 30.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.5).sp
    ),
    popupHeader = TextStyle(
        fontFamily = pack.title,
        fontWeight = FontWeight(640),
        fontSize = 18.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.25).sp
    ),
    rowTitle = TextStyle(
        fontFamily = pack.title,
        fontWeight = FontWeight(620),
        fontSize = 16.sp,
        lineHeight = 21.sp,
        letterSpacing = (-0.1).sp
    ),
    rowTitlePressed = TextStyle(
        fontFamily = pack.title,
        fontWeight = FontWeight(740),
        fontSize = 16.sp,
        lineHeight = 21.sp,
        letterSpacing = (-0.15).sp
    ),
    searchEntryTitle = TextStyle(
        fontFamily = pack.searchEntry,
        fontWeight = FontWeight(610),
        fontSize = 16.sp,
        lineHeight = 21.sp,
        letterSpacing = (-0.05).sp
    ),
    searchEntryTitleCompact = TextStyle(
        fontFamily = pack.searchEntry,
        fontWeight = FontWeight(600),
        fontSize = 15.sp,
        lineHeight = 20.sp,
        letterSpacing = (-0.03).sp
    ),
    cardTitle = TextStyle(
        fontFamily = pack.title,
        fontWeight = FontWeight(620),
        fontSize = 15.sp,
        lineHeight = 20.sp,
        letterSpacing = (-0.08).sp
    ),
    modeChip = TextStyle(
        fontFamily = pack.label,
        fontWeight = FontWeight(640),
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.15.sp
    ),
    sectionLabel = TextStyle(
        fontFamily = pack.label,
        fontWeight = FontWeight(660),
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.35.sp
    ),
    body = TextStyle(
        fontFamily = pack.body,
        fontWeight = FontWeight(430),
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = pack.body,
        fontWeight = FontWeight(430),
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    cta = TextStyle(
        fontFamily = pack.label,
        fontWeight = FontWeight(660),
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp
    ),
    navLabel = TextStyle(
        fontFamily = pack.label,
        fontWeight = FontWeight(560),
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    navLabelActive = TextStyle(
        fontFamily = pack.label,
        fontWeight = FontWeight(680),
        fontSize = 12.sp,
        lineHeight = 16.sp
    )
)

val LocalExpressiveType = compositionLocalOf<ExpressiveTypeScale> {
    error("LocalExpressiveType not provided")
}

/**
 * Dynamic font helper used by CalculatorToolView and CalendarToolView so custom sizes follow the active font.
 */
@Composable
fun googleSansFlex(
    size: TextUnit,
    lineHeight: TextUnit,
    weight: Int,
    width: Float = 100f,
    roundness: Float = 50f,
    opticalSize: Float = size.value.coerceIn(6f, 144f),
    letterSpacing: TextUnit = 0.sp
): TextStyle {
    val pack = LocalExpressiveType.current.pack
    val family = when {
        size.value >= 24f -> pack.display
        width < 96f -> pack.searchEntry
        weight >= 600 && size.value >= 15f -> pack.title
        weight >= 600 -> pack.label
        else -> pack.body
    }
    return TextStyle(
        fontFamily = family,
        fontWeight = FontWeight(weight.coerceIn(100, 900)),
        fontSize = size,
        lineHeight = lineHeight,
        letterSpacing = letterSpacing
    )
}

/**
 * Seamless live typography proxy backed by LocalExpressiveType.current.
 * Changing font in Settings updates every screen, popup, and tool immediately with zero restart!
 */
object ExpressiveType {
    val WelcomeDisplay: TextStyle @Composable get() = LocalExpressiveType.current.welcomeDisplay
    val ScreenTitle: TextStyle @Composable get() = LocalExpressiveType.current.screenTitle
    val PopupHeader: TextStyle @Composable get() = LocalExpressiveType.current.popupHeader
    val RowTitle: TextStyle @Composable get() = LocalExpressiveType.current.rowTitle
    val RowTitlePressed: TextStyle @Composable get() = LocalExpressiveType.current.rowTitlePressed
    val SearchEntryTitle: TextStyle @Composable get() = LocalExpressiveType.current.searchEntryTitle
    val SearchEntryTitleCompact: TextStyle @Composable get() = LocalExpressiveType.current.searchEntryTitleCompact
    val CardTitle: TextStyle @Composable get() = LocalExpressiveType.current.cardTitle
    val ModeChip: TextStyle @Composable get() = LocalExpressiveType.current.modeChip
    val SectionLabel: TextStyle @Composable get() = LocalExpressiveType.current.sectionLabel
    val Body: TextStyle @Composable get() = LocalExpressiveType.current.body
    val BodyLarge: TextStyle @Composable get() = LocalExpressiveType.current.bodyLarge
    val Cta: TextStyle @Composable get() = LocalExpressiveType.current.cta
    val NavLabel: TextStyle @Composable get() = LocalExpressiveType.current.navLabel
    val NavLabelActive: TextStyle @Composable get() = LocalExpressiveType.current.navLabelActive
}
