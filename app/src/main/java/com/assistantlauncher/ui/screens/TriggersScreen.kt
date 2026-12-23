package com.assistantlauncher.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import com.assistantlauncher.ui.theme.ExpressiveMotion
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddHome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.assistantlauncher.BuildConfig
import com.assistantlauncher.assistant.AssistantStatus
import com.assistantlauncher.assistant.SystemStatusHelper
import com.assistantlauncher.data.AppPreferences
import com.assistantlauncher.data.LandscapeSide
import com.assistantlauncher.data.StaticPalette
import com.assistantlauncher.data.ThemeMode
import com.assistantlauncher.ui.theme.ExpressiveType
import com.assistantlauncher.ui.theme.OkContainerDark
import com.assistantlauncher.ui.theme.OkContainerLight
import com.assistantlauncher.ui.theme.OkContentDark
import com.assistantlauncher.ui.theme.OkContentLight
import com.assistantlauncher.ui.theme.WarnContainerDark
import com.assistantlauncher.ui.theme.WarnContainerLight
import com.assistantlauncher.ui.theme.WarnContentDark
import com.assistantlauncher.ui.theme.WarnContentLight
import com.assistantlauncher.ui.theme.segmentedShape
import kotlin.math.roundToInt

@Composable
fun TriggersScreen(
    prefs: AppPreferences,
    assistantStatus: AssistantStatus,
    isBatteryUnrestricted: Boolean,
    hasOverlayPermission: Boolean,
    contentPadding: PaddingValues,
    onPreviewPopup: () -> Unit,
    onMessage: (String) -> Unit,
    onDirectToSearchChange: (Boolean) -> Unit,
    onEdgeEnabledChange: (Boolean) -> Unit,
    onEdgeSideChange: (LandscapeSide) -> Unit,
    onEdgePosChange: (Int) -> Unit,
    onEdgeHeightChange: (Int) -> Unit,
    onEdgeThicknessChange: (Int) -> Unit,
    onEdgeOpacityChange: (Int) -> Unit,
    onEdgeMarginChange: (Int) -> Unit,
    onEdgeAmoledChange: (Boolean) -> Unit,
    onEdgeFadeMinutesChange: (Int) -> Unit,
    onAppFontChange: (com.assistantlauncher.data.AppFont) -> Unit,
    onImportCustomFont: () -> Unit,
    onClearCustomFont: () -> Unit,
    onLandscapeSideChange: (LandscapeSide) -> Unit,
    onBlurChange: (Int) -> Unit,
    onDimChange: (Int) -> Unit,
    onHapticsChange: (Boolean) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onUseStaticColorsChange: (Boolean) -> Unit,
    onStaticPaletteChange: (StaticPalette) -> Unit,
    onAmoledChange: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()
    val darkActive = when (prefs.themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val showFontDialog = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }

    val okBg = if (darkActive) OkContainerDark else OkContainerLight
    val okFg = if (darkActive) OkContentDark else OkContentLight
    val warnBg = if (darkActive) WarnContainerDark else WarnContainerLight
    val warnFg = if (darkActive) WarnContentDark else WarnContentLight

    val isAssistantOk = assistantStatus.isFullyActive

    if (showFontDialog.value) {
        FontPickerDialog(
            prefs = prefs,
            onSelectFont = { font ->
                onAppFontChange(font)
            },
            onImportCustom = {
                showFontDialog.value = false
                onImportCustomFont()
            },
            onClearCustom = {
                onClearCustomFont()
            },
            onDismiss = { showFontDialog.value = false }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Settings",
                        style = ExpressiveType.ScreenTitle,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "SearchMax v${BuildConfig.VERSION_NAME} · 100% offline",
                        style = ExpressiveType.Body,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = onPreviewPopup,
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Text(text = "Test", style = ExpressiveType.Cta)
                }
            }
        }

        // Status Check Cards
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Surface(
                    onClick = { SystemStatusHelper.openDefaultAssistantSettings(context) },
                    shape = segmentedShape(0, 2),
                    color = if (isAssistantOk) okBg else warnBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.24f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isAssistantOk) Icons.Rounded.Check else Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = if (isAssistantOk) okFg else warnFg,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Default assistant trigger",
                                style = ExpressiveType.RowTitle,
                                color = if (isAssistantOk) okFg else warnFg
                            )
                            Text(
                                text = if (isAssistantOk) {
                                    "Active · hold power button or swipe corner"
                                } else {
                                    "Tap to set SearchMax as default assistant"
                                },
                                style = ExpressiveType.Body,
                                color = (if (isAssistantOk) okFg else warnFg).copy(alpha = 0.88f)
                            )
                        }
                    }
                }

                Surface(
                    onClick = { SystemStatusHelper.openBatteryOptimizationSettings(context, onMessage) },
                    shape = segmentedShape(1, 2),
                    color = if (isBatteryUnrestricted) okBg else MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isBatteryUnrestricted) Color.White.copy(alpha = 0.24f)
                                    else MaterialTheme.colorScheme.primaryContainer
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BatteryChargingFull,
                                contentDescription = null,
                                tint = if (isBatteryUnrestricted) okFg else MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Battery optimization",
                                style = ExpressiveType.RowTitle,
                                color = if (isBatteryUnrestricted) okFg else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (isBatteryUnrestricted) {
                                    "Unrestricted · keeps SearchMax warm in RAM"
                                } else {
                                    "Tap to open Android battery optimization settings"
                                },
                                style = ExpressiveType.Body,
                                color = if (isBatteryUnrestricted) okFg.copy(alpha = 0.88f)
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Quick Add Triggers (QS Tile, Home Shortcut, Search Widget)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "ADD TRIGGERS",
                    style = ExpressiveType.SectionLabel,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickTriggerCard(
                        icon = Icons.Rounded.DashboardCustomize,
                        title = "QS tile",
                        subtitle = "Shade button",
                        modifier = Modifier.weight(1f),
                        onClick = { SystemStatusHelper.requestAddQuickSettingsTile(context, onMessage) }
                    )
                    QuickTriggerCard(
                        icon = Icons.Rounded.AddHome,
                        title = "Shortcut",
                        subtitle = "Home icon",
                        modifier = Modifier.weight(1f),
                        onClick = { SystemStatusHelper.requestPinHomeShortcut(context, onMessage) }
                    )
                    QuickTriggerCard(
                        icon = Icons.Rounded.Widgets,
                        title = "Bar widget",
                        subtitle = "2×1 to 5×1",
                        modifier = Modifier.weight(1f),
                        onClick = { SystemStatusHelper.requestPinSearchWidget(context, onMessage) }
                    )
                }

                // Direct-to-search app icon
                Surface(
                    onClick = { onDirectToSearchChange(!prefs.directToSearchIcon) },
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Direct-to-search app icon",
                                style = ExpressiveType.RowTitle,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Tapping SearchMax (or Quick Tap / side button) opens search immediately",
                                style = ExpressiveType.Body,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = prefs.directToSearchIcon,
                            onCheckedChange = onDirectToSearchChange
                        )
                    }
                }
            }
        }

        // Floating Edge Handle with AMOLED protection
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "FLOATING EDGE HANDLE",
                    style = ExpressiveType.SectionLabel,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Show floating edge handle",
                                    style = ExpressiveType.RowTitle,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (hasOverlayPermission) {
                                        "Tap or swipe from the edge in any app"
                                    } else {
                                        "Requires “Display over other apps” permission"
                                    },
                                    style = ExpressiveType.Body,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = prefs.edgeHandleEnabled && hasOverlayPermission,
                                onCheckedChange = { wantEnabled ->
                                    if (wantEnabled && !hasOverlayPermission) {
                                        SystemStatusHelper.openOverlayPermissionSettings(context, onMessage)
                                    } else {
                                        onEdgeEnabledChange(wantEnabled)
                                    }
                                }
                            )
                        }

                        AnimatedVisibility(
                            visible = prefs.edgeHandleEnabled && hasOverlayPermission,
                            enter = ExpressiveMotion.sectionEnter(),
                            exit = ExpressiveMotion.sectionExit()
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                // Edge side chips
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    LandscapeSide.entries.forEach { side ->
                                        val selected = prefs.edgeSide == side
                                        Surface(
                                            onClick = { onEdgeSideChange(side) },
                                            shape = CircleShape,
                                            color = if (selected) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.surfaceContainerHighest,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Box(
                                                modifier = Modifier.padding(vertical = 10.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = "${side.label} edge",
                                                    style = ExpressiveType.Cta,
                                                    color = if (selected) MaterialTheme.colorScheme.onPrimary
                                                    else MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                    }
                                }

                                // Vertical position slider
                                Column {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Vertical position",
                                            style = ExpressiveType.CardTitle,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "${prefs.edgePositionPercent}%",
                                            style = ExpressiveType.ModeChip,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Slider(
                                        value = prefs.edgePositionPercent.toFloat(),
                                        onValueChange = { onEdgePosChange(it.roundToInt()) },
                                        valueRange = 15f..85f
                                    )
                                }

                                // Handle size slider (height & gentle thickness scaling)
                                Column {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Handle size",
                                            style = ExpressiveType.CardTitle,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "${prefs.edgeHeightDp} dp",
                                            style = ExpressiveType.ModeChip,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Slider(
                                        value = prefs.edgeHeightDp.toFloat(),
                                        onValueChange = { onEdgeHeightChange(it.roundToInt()) },
                                        valueRange = 40f..120f
                                    )
                                }

                                // Handle thickness slider (independent of height)
                                Column {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Handle thickness",
                                            style = ExpressiveType.CardTitle,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "${prefs.edgeThicknessDp} dp",
                                            style = ExpressiveType.ModeChip,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Slider(
                                        value = prefs.edgeThicknessDp.toFloat(),
                                        onValueChange = { onEdgeThicknessChange(it.roundToInt()) },
                                        valueRange = 2f..14f
                                    )
                                }

                                // Handle opacity slider
                                Column {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Handle opacity",
                                            style = ExpressiveType.CardTitle,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "${prefs.edgeOpacityPercent}%",
                                            style = ExpressiveType.ModeChip,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Slider(
                                        value = prefs.edgeOpacityPercent.toFloat(),
                                        onValueChange = { onEdgeOpacityChange(it.roundToInt()) },
                                        valueRange = 20f..100f
                                    )
                                }

                                // Edge margin slider (0dp = exact 0px flush against screen edge)
                                Column {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Edge margin",
                                            style = ExpressiveType.CardTitle,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = if (prefs.edgeMarginDp == 0) "0 px (edge)" else "${prefs.edgeMarginDp} dp",
                                            style = ExpressiveType.ModeChip,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Slider(
                                        value = prefs.edgeMarginDp.toFloat(),
                                        onValueChange = { onEdgeMarginChange(it.roundToInt()) },
                                        valueRange = 0f..24f
                                    )
                                }

                                // AMOLED burn-in protection toggle
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "AMOLED burn-in protection",
                                            style = ExpressiveType.CardTitle,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "Fades handle completely invisible after idle time; tapping the spot still wakes & opens search",
                                            style = ExpressiveType.Body,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = prefs.edgeAmoledProtection,
                                        onCheckedChange = onEdgeAmoledChange
                                    )
                                }

                                AnimatedVisibility(
                                    visible = prefs.edgeAmoledProtection,
                                    enter = ExpressiveMotion.sectionEnter(),
                                    exit = ExpressiveMotion.sectionExit()
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        listOf(2, 3, 5).forEach { mins ->
                                            val selected = prefs.edgeFadeMinutes == mins
                                            Surface(
                                                onClick = { onEdgeFadeMinutesChange(mins) },
                                                shape = CircleShape,
                                                color = if (selected) MaterialTheme.colorScheme.primaryContainer
                                                else MaterialTheme.colorScheme.surfaceContainerHighest,
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Box(
                                                    modifier = Modifier.padding(vertical = 8.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = "$mins min",
                                                        style = ExpressiveType.Cta,
                                                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                                        else MaterialTheme.colorScheme.onSurface
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Popup Blur & Dim Sliders + Landscape side + Haptics
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "POPUP APPEARANCE",
                    style = ExpressiveType.SectionLabel,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Background blur", style = ExpressiveType.CardTitle, color = MaterialTheme.colorScheme.onSurface)
                                Text("${prefs.blurRadiusDp} dp", style = ExpressiveType.ModeChip, color = MaterialTheme.colorScheme.primary)
                            }
                            Slider(
                                value = prefs.blurRadiusDp.toFloat(),
                                onValueChange = { onBlurChange(it.roundToInt()) },
                                valueRange = 0f..48f
                            )
                        }
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Background dim", style = ExpressiveType.CardTitle, color = MaterialTheme.colorScheme.onSurface)
                                Text("${prefs.dimPercent}%", style = ExpressiveType.ModeChip, color = MaterialTheme.colorScheme.primary)
                            }
                            Slider(
                                value = prefs.dimPercent.toFloat(),
                                onValueChange = { onDimChange(it.roundToInt()) },
                                valueRange = 0f..75f
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LandscapeSide.entries.forEach { side ->
                                val selected = prefs.landscapeSide == side
                                Surface(
                                    onClick = { onLandscapeSideChange(side) },
                                    shape = CircleShape,
                                    color = if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceContainerHighest,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier.padding(vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "Landscape: ${side.label}",
                                            style = ExpressiveType.ModeChip,
                                            color = if (selected) MaterialTheme.colorScheme.onPrimary
                                            else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Haptic feedback", style = ExpressiveType.CardTitle, color = MaterialTheme.colorScheme.onSurface)
                            Switch(checked = prefs.hapticsEnabled, onCheckedChange = onHapticsChange)
                        }
                    }
                }
            }
        }

        // Theme, Static Colors & AMOLED
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "COLORS & THEME",
                    style = ExpressiveType.SectionLabel,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ThemeMode.entries.forEach { mode ->
                                val selected = prefs.themeMode == mode
                                Surface(
                                    onClick = { onThemeModeChange(mode) },
                                    shape = CircleShape,
                                    color = if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceContainerHighest,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier.padding(vertical = 9.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = mode.label,
                                            style = ExpressiveType.Cta,
                                            color = if (selected) MaterialTheme.colorScheme.onPrimary
                                            else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Use static colors", style = ExpressiveType.CardTitle, color = MaterialTheme.colorScheme.onSurface)
                                Text(
                                    text = if (prefs.useStaticColors) "Using picked Material You palette" else "Following your wallpaper colors",
                                    style = ExpressiveType.Body,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(checked = prefs.useStaticColors, onCheckedChange = onUseStaticColorsChange)
                        }

                        AnimatedVisibility(
                            visible = prefs.useStaticColors,
                            enter = ExpressiveMotion.sectionEnter(),
                            exit = ExpressiveMotion.sectionExit()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                StaticPalette.entries.forEach { palette ->
                                    val selected = prefs.staticPalette == palette
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .clip(CircleShape)
                                            .background(Color(palette.swatchArgb))
                                            .border(
                                                width = if (selected) 3.dp else 0.dp,
                                                color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                                shape = CircleShape
                                            )
                                            .clickable { onStaticPaletteChange(palette) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = palette.label,
                                                tint = Color.White,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("AMOLED black theme", style = ExpressiveType.CardTitle, color = MaterialTheme.colorScheme.onSurface)
                                Text(
                                    text = "Pure black background & popup sheet with crisp raised pills",
                                    style = ExpressiveType.Body,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(checked = prefs.amoledTheme, onCheckedChange = onAmoledChange)
                        }
                    }
                }
            }
        }

        // Typography / Font Picker (11 bundled variable fonts + import custom TTF/OTF)
        item {
            val activeFontLabel = if (prefs.appFont == com.assistantlauncher.data.AppFont.CUSTOM && prefs.customFontName.isNotBlank()) {
                prefs.customFontName
            } else {
                prefs.appFont.label
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "FONT & TYPOGRAPHY",
                    style = ExpressiveType.SectionLabel,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
                Surface(
                    onClick = { showFontDialog.value = true },
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "App font",
                                style = ExpressiveType.RowTitle,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "$activeFontLabel · 11 built-in + custom TTF",
                                style = ExpressiveType.Body,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer)
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "Aa",
                                style = ExpressiveType.CardTitle,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FontPickerDialog(
    prefs: AppPreferences,
    onSelectFont: (com.assistantlauncher.data.AppFont) -> Unit,
    onImportCustom: () -> Unit,
    onClearCustom: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val hasCustom = androidx.compose.runtime.remember(prefs.customFontName) {
        com.assistantlauncher.ui.theme.FontManager.hasCustomFont(context)
    }

    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = "Choose app font", style = ExpressiveType.PopupHeader)
        },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(360.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val builtIns = com.assistantlauncher.data.AppFont.entries.filter {
                    it != com.assistantlauncher.data.AppFont.CUSTOM
                }
                items(builtIns.size) { idx ->
                    val font = builtIns[idx]
                    val selected = prefs.appFont == font
                    val previewPack = androidx.compose.runtime.remember(font) {
                        com.assistantlauncher.ui.theme.FontManager.getPack(context, font, prefs.customFontName)
                    }
                    Surface(
                        onClick = { onSelectFont(font) },
                        shape = segmentedShape(idx, builtIns.size, outerDp = 18, innerDp = 6),
                        color = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = font.label,
                                    style = ExpressiveType.CardTitle.copy(fontFamily = previewPack.title),
                                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = font.category,
                                    style = ExpressiveType.ModeChip.copy(fontFamily = previewPack.body),
                                    color = (if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant).copy(alpha = 0.85f)
                                )
                            }
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Selected",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    Surface(
                        onClick = {
                            if (hasCustom) onSelectFont(com.assistantlauncher.data.AppFont.CUSTOM)
                            else onImportCustom()
                        },
                        shape = RoundedCornerShape(18.dp),
                        color = if (prefs.appFont == com.assistantlauncher.data.AppFont.CUSTOM) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.secondaryContainer
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (hasCustom) prefs.customFontName.ifBlank { "Custom font" } else "Import custom .TTF / .OTF",
                                    style = ExpressiveType.CardTitle,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Text(
                                    text = if (hasCustom) "Tap to apply · or replace below" else "Pick any font file from your phone",
                                    style = ExpressiveType.ModeChip,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                                )
                            }
                            androidx.compose.material3.TextButton(onClick = onImportCustom) {
                                Text(if (hasCustom) "Replace" else "Browse", style = ExpressiveType.Cta)
                            }
                        }
                    }
                    if (hasCustom) {
                        androidx.compose.material3.TextButton(
                            onClick = onClearCustom,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Remove imported custom font", style = ExpressiveType.ModeChip)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss, shape = CircleShape) {
                Text("Done", style = ExpressiveType.Cta)
            }
        }
    )
}

@Composable
private fun QuickTriggerCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = title,
                style = ExpressiveType.CardTitle,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            Text(
                text = subtitle,
                style = ExpressiveType.ModeChip,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}
