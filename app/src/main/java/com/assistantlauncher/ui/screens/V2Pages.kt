package com.assistantlauncher.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Shortcut
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddHome
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Assistant
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Construction
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shop
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewSidebar
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.assistantlauncher.BuildConfig
import com.assistantlauncher.assistant.AssistantStatus
import com.assistantlauncher.assistant.SearchEngine
import com.assistantlauncher.assistant.SystemStatusHelper
import com.assistantlauncher.data.AppFont
import com.assistantlauncher.data.AppPreferences
import com.assistantlauncher.data.BuiltInTool
import com.assistantlauncher.data.EmptyStateMode
import com.assistantlauncher.data.LandscapeSide
import com.assistantlauncher.data.SearchAction
import com.assistantlauncher.data.SearchActionKind
import com.assistantlauncher.data.ThemeMode
import com.assistantlauncher.data.ToolPref
import com.assistantlauncher.ui.components.AssistantHowToMockup
import com.assistantlauncher.ui.components.FloatingSidebarPreviewMockup
import com.assistantlauncher.ui.theme.ExpressiveIconBadge
import com.assistantlauncher.ui.theme.ExpressiveIconShapes
import com.assistantlauncher.ui.theme.ExpressiveMotion
import com.assistantlauncher.ui.theme.ExpressiveType
import com.assistantlauncher.ui.theme.FontManager
import com.assistantlauncher.ui.theme.OkContainerDark
import com.assistantlauncher.ui.theme.OkContainerLight
import com.assistantlauncher.ui.theme.OkContentDark
import com.assistantlauncher.ui.theme.OkContentLight
import com.assistantlauncher.ui.theme.WarnContainerDark
import com.assistantlauncher.ui.theme.WarnContainerLight
import com.assistantlauncher.ui.theme.WarnContentDark
import com.assistantlauncher.ui.theme.WarnContentLight
import com.assistantlauncher.ui.theme.hslColor
import com.assistantlauncher.ui.theme.segmentedShape
import java.util.UUID
import kotlin.math.roundToInt

enum class V2Route {
    HOME,
    SEARCH_SCOPE,
    SEARCH_POPUP_BEHAVIOUR,
    QUICK_SEARCH,
    TOOLS,
    CUSTOMISATION,
    SET_AS_ASSISTANT,
    FLOATING_SIDEBAR,
    OTHER_TRIGGERS
}

private fun formatVersionLabel(): String =
    BuildConfig.VERSION_NAME
        .replace("-beta", " Beta ")
        .replace("-debug", " Debug")
        .replace("  ", " ")
        .let { "Version $it" }

@Composable
private fun AppRootHeader() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = "SearchMax",
            style = ExpressiveType.ScreenTitle,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = formatVersionLabel(),
            style = ExpressiveType.Body,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SubPageHeader(
    title: String,
    subtitle: String,
    onBack: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            onClick = onBack,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.size(42.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = ExpressiveType.PopupHeader,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = ExpressiveType.Body,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PageMenuRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconShape: Shape,
    iconContainer: Color = MaterialTheme.colorScheme.secondaryContainer,
    iconTint: Color = MaterialTheme.colorScheme.onSecondaryContainer,
    statusText: String? = null,
    statusContainer: Color = MaterialTheme.colorScheme.primaryContainer,
    statusContent: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    shape: RoundedCornerShape,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            ExpressiveIconBadge(
                icon = icon,
                shape = iconShape,
                containerColor = iconContainer,
                contentColor = iconTint,
                size = 44.dp
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = ExpressiveType.RowTitle,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = ExpressiveType.Body,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (statusText != null) {
                Surface(shape = CircleShape, color = statusContainer) {
                    Text(
                        text = statusText,
                        style = ExpressiveType.ModeChip,
                        color = statusContent,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/* ============================================================================
 *  TAB 0: SEARCH HOME (Topmost Test Entry + 5 Sub-Pages)
 * ==========================================================================*/
@Composable
fun SearchTabHome(
    contentPadding: PaddingValues,
    onPreviewPopup: () -> Unit,
    onNavigate: (V2Route) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item { AppRootHeader() }

        // Topmost Test entry moved out of header per v2 plan
        item {
            val infiniteTransition = rememberInfiniteTransition(label = "test_badge_spin")
            val badgeRotation by infiniteTransition.animateFloat(
                initialValue = 0f,
                targetValue = 360f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 12000, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "test_badge_angle"
            )
            Surface(
                onClick = onPreviewPopup,
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    ExpressiveIconBadge(
                        icon = Icons.Rounded.PlayArrow,
                        shape = ExpressiveIconShapes.SoftBurst,
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        size = 46.dp,
                        shapeRotationDegrees = badgeRotation
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Test SearchMax",
                            style = ExpressiveType.RowTitle,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "Open the floating search popup now",
                            style = ExpressiveType.Body,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        // 5 Search sub-pages with official M3 Expressive icon shapes
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                PageMenuRow(
                    title = "Search Scope",
                    subtitle = "Apps, shortcuts, settings, contacts & limits",
                    icon = Icons.Rounded.Search,
                    iconShape = ExpressiveIconShapes.Cookie4Sided,
                    shape = segmentedShape(0, 5),
                    onClick = { onNavigate(V2Route.SEARCH_SCOPE) }
                )
                PageMenuRow(
                    title = "Search Popup Behaviour",
                    subtitle = "Empty state, Enter launch & appearance",
                    icon = Icons.Rounded.Tune,
                    iconShape = ExpressiveIconShapes.Squircle,
                    shape = segmentedShape(1, 5),
                    onClick = { onNavigate(V2Route.SEARCH_POPUP_BEHAVIOUR) }
                )
                PageMenuRow(
                    title = "Quick Search",
                    subtitle = "Google, Play Store, YouTube & custom",
                    icon = Icons.Rounded.Language,
                    iconShape = ExpressiveIconShapes.SoftBurst,
                    shape = segmentedShape(2, 5),
                    onClick = { onNavigate(V2Route.QUICK_SEARCH) }
                )
                PageMenuRow(
                    title = "Tools",
                    subtitle = "Calculator, Calendar & popup order",
                    icon = Icons.Rounded.Construction,
                    iconShape = ExpressiveIconShapes.Cookie6Sided,
                    shape = segmentedShape(3, 5),
                    onClick = { onNavigate(V2Route.TOOLS) }
                )
                PageMenuRow(
                    title = "Customisation",
                    subtitle = "Colors, monochrome, AMOLED & fonts",
                    icon = Icons.Rounded.Palette,
                    iconShape = ExpressiveIconShapes.Sunny,
                    shape = segmentedShape(4, 5),
                    onClick = { onNavigate(V2Route.CUSTOMISATION) }
                )
            }
        }
    }
}

/* ============================================================================
 *  TAB 1: TRIGGERS HOME (3 Sub-Pages)
 * ==========================================================================*/
@Composable
fun TriggersTabHome(
    prefs: AppPreferences,
    assistantStatus: AssistantStatus,
    hasOverlayPermission: Boolean,
    contentPadding: PaddingValues,
    onNavigate: (V2Route) -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val darkActive = when (prefs.themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val okBg = if (darkActive) OkContainerDark else OkContainerLight
    val okFg = if (darkActive) OkContentDark else OkContentLight
    val warnBg = if (darkActive) WarnContainerDark else WarnContainerLight
    val warnFg = if (darkActive) WarnContentDark else WarnContentLight

    val isAssistantOk = assistantStatus.isFullyActive
    val isSidebarOn = prefs.edgeHandleEnabled && hasOverlayPermission

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item { AppRootHeader() }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                PageMenuRow(
                    title = "Set as Assistant",
                    subtitle = "Power button & corner swipe setup",
                    icon = Icons.Rounded.Assistant,
                    iconShape = ExpressiveIconShapes.Arch,
                    statusText = if (isAssistantOk) "Active" else "Not set",
                    statusContainer = if (isAssistantOk) okBg else warnBg,
                    statusContent = if (isAssistantOk) okFg else warnFg,
                    shape = segmentedShape(0, 3),
                    onClick = { onNavigate(V2Route.SET_AS_ASSISTANT) }
                )
                PageMenuRow(
                    title = "Floating Sidebar",
                    subtitle = "Edge handle trigger & AMOLED fade",
                    icon = Icons.Rounded.ViewSidebar,
                    iconShape = ExpressiveIconShapes.Pill,
                    statusText = if (isSidebarOn) "On" else "Off",
                    statusContainer = if (isSidebarOn) okBg else MaterialTheme.colorScheme.surfaceContainerHighest,
                    statusContent = if (isSidebarOn) okFg else MaterialTheme.colorScheme.onSurfaceVariant,
                    shape = segmentedShape(1, 3),
                    onClick = { onNavigate(V2Route.FLOATING_SIDEBAR) }
                )
                PageMenuRow(
                    title = "Other Triggers",
                    subtitle = "Tile, shortcut, widget & app icon",
                    icon = Icons.Rounded.TouchApp,
                    iconShape = ExpressiveIconShapes.Clover4Leaf,
                    shape = segmentedShape(2, 3),
                    onClick = { onNavigate(V2Route.OTHER_TRIGGERS) }
                )
            }
        }
    }
}

/* ============================================================================
 *  SUB-PAGE 1: SEARCH SCOPE (Scope & Results)
 * ==========================================================================*/
@Composable
fun SearchScopePage(
    prefs: AppPreferences,
    hasContactsPermission: Boolean,
    contentPadding: PaddingValues,
    onBack: () -> Unit,
    onSearchShortcutsChange: (Boolean) -> Unit,
    onSearchSettingsChange: (Boolean) -> Unit,
    onSearchContactsToggle: (Boolean) -> Unit,
    onSearchPackageNamesChange: (Boolean) -> Unit,
    onMaxAppResultsChange: (Int) -> Unit,
    onMaxContactResultsChange: (Int) -> Unit
) {
    val shortcutsStatus by SearchEngine.shortcutsStatus.collectAsState()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SubPageHeader(
                title = "Search Scope",
                subtitle = "Offline sources & result limits",
                onBack = onBack
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "SOURCES",
                    style = ExpressiveType.SectionLabel,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    ExpressiveScopeRow(
                        icon = Icons.Rounded.Apps,
                        iconShape = ExpressiveIconShapes.Cookie4Sided,
                        title = "Apps",
                        subtitle = "Always on, cached in RAM",
                        checked = true,
                        locked = true,
                        shape = segmentedShape(0, 5),
                        onCheckedChange = {},
                        extraContent = {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 14.dp, end = 14.dp, bottom = 10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "App + shortcuts results",
                                        style = ExpressiveType.CardTitle,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${prefs.maxAppResults}",
                                        style = ExpressiveType.ModeChip,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Text(
                                    text = "Apps fill first; shortcuts use remaining slots",
                                    style = ExpressiveType.Body,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Slider(
                                    value = prefs.maxAppResults.toFloat(),
                                    onValueChange = { onMaxAppResultsChange(it.roundToInt()) },
                                    valueRange = 2f..10f,
                                    steps = 7
                                )
                            }
                        }
                    )
                    ExpressiveScopeRow(
                        icon = Icons.AutoMirrored.Rounded.Shortcut,
                        iconShape = ExpressiveIconShapes.SoftBurst,
                        title = "App shortcuts",
                        subtitle = shortcutsStatus,
                        checked = prefs.searchShortcuts,
                        locked = false,
                        shape = segmentedShape(1, 5),
                        onCheckedChange = onSearchShortcutsChange
                    )
                    ExpressiveScopeRow(
                        icon = Icons.Rounded.Tune,
                        iconShape = ExpressiveIconShapes.Pentagon,
                        title = "Phone settings",
                        subtitle = "Wi-Fi, Bluetooth, Display, Battery & more",
                        checked = prefs.searchSettings,
                        locked = false,
                        shape = segmentedShape(2, 5),
                        onCheckedChange = onSearchSettingsChange
                    )
                    val contactsActive = prefs.searchContacts && hasContactsPermission
                    ExpressiveScopeRow(
                        icon = Icons.Rounded.Person,
                        iconShape = ExpressiveIconShapes.Clover4Leaf,
                        title = "Contacts",
                        subtitle = if (hasContactsPermission) "RAM index with WhatsApp & Call" else "Tap to allow Contacts access",
                        checked = contactsActive,
                        locked = false,
                        shape = segmentedShape(3, 5),
                        onCheckedChange = onSearchContactsToggle,
                        extraContent = {
                            AnimatedVisibility(
                                visible = contactsActive,
                                enter = expandVertically(tween(240)) + fadeIn(tween(180)),
                                exit = shrinkVertically(tween(200)) + fadeOut(tween(120))
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 14.dp, end = 14.dp, bottom = 10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Contacts results",
                                            style = ExpressiveType.CardTitle,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "${prefs.maxContactResults}",
                                            style = ExpressiveType.ModeChip,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Slider(
                                        value = prefs.maxContactResults.toFloat(),
                                        onValueChange = { onMaxContactResultsChange(it.roundToInt()) },
                                        valueRange = 2f..10f,
                                        steps = 7
                                    )
                                }
                            }
                        }
                    )
                    ExpressiveScopeRow(
                        icon = Icons.Rounded.Code,
                        iconShape = ExpressiveIconShapes.Hexagon,
                        title = "Search package names",
                        subtitle = "Match hidden IDs like com.google",
                        checked = prefs.searchPackageNames,
                        locked = false,
                        shape = segmentedShape(4, 5),
                        onCheckedChange = onSearchPackageNamesChange
                    )
                }
            }
        }
    }
}

/* ============================================================================
 *  SUB-PAGE 2: SEARCH POPUP BEHAVIOUR (Empty state, Enter, Appearance)
 * ==========================================================================*/
@Composable
fun SearchPopupBehaviourPage(
    prefs: AppPreferences,
    hasUsageStatsPermission: Boolean,
    contentPadding: PaddingValues,
    onBack: () -> Unit,
    onEmptyStateModeChange: (EmptyStateMode) -> Unit,
    onEmptyStateRecentCountChange: (Int) -> Unit,
    onEmptyStateMostUsedCountChange: (Int) -> Unit,
    onEnterToOpenChange: (Boolean) -> Unit,
    onLandscapeSideChange: (LandscapeSide) -> Unit,
    onBlurChange: (Int) -> Unit,
    onDimChange: (Int) -> Unit,
    onHapticsChange: (Boolean) -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SubPageHeader(
                title = "Search Popup Behaviour",
                subtitle = "Empty state, Enter key & look",
                onBack = onBack
            )
        }

        // Empty State
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "EMPTY STATE",
                    style = ExpressiveType.SectionLabel,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    EmptyStateMode.entries.forEachIndexed { idx, mode ->
                        val selected = prefs.emptyStateMode == mode
                        val cardColor by animateColorAsState(
                            targetValue = if (selected) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            animationSpec = tween(160),
                            label = "v2EmptyMode"
                        )
                        val countValue = when (mode) {
                            EmptyStateMode.RECENT -> prefs.emptyStateRecentCount
                            EmptyStateMode.MOST_USED -> prefs.emptyStateMostUsedCount
                            EmptyStateMode.BLANK -> 4
                        }
                        val hasCountSlider = mode != EmptyStateMode.BLANK
                        Surface(
                            onClick = { onEmptyStateModeChange(mode) },
                            shape = segmentedShape(idx, EmptyStateMode.entries.size),
                            color = cardColor,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    RadioButton(selected = selected, onClick = { onEmptyStateModeChange(mode) })
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(mode.label, style = ExpressiveType.RowTitle, color = MaterialTheme.colorScheme.onSurface)
                                        Text(mode.description, style = ExpressiveType.Body, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                if (hasCountSlider) {
                                    AnimatedVisibility(
                                        visible = selected,
                                        enter = expandVertically(tween(240)) + fadeIn(tween(180)),
                                        exit = shrinkVertically(tween(200)) + fadeOut(tween(120))
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 16.dp, end = 16.dp, bottom = 10.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = if (mode == EmptyStateMode.RECENT) "Recent apps shown" else "Top apps shown",
                                                    style = ExpressiveType.CardTitle,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = "$countValue apps",
                                                    style = ExpressiveType.ModeChip,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            Slider(
                                                value = countValue.toFloat(),
                                                onValueChange = { raw ->
                                                    val snapped = when {
                                                        raw >= 10f -> 12
                                                        raw >= 6f -> 8
                                                        else -> 4
                                                    }
                                                    if (mode == EmptyStateMode.RECENT) {
                                                        onEmptyStateRecentCountChange(snapped)
                                                    } else {
                                                        onEmptyStateMostUsedCountChange(snapped)
                                                    }
                                                },
                                                valueRange = 4f..12f,
                                                steps = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = prefs.emptyStateMode == EmptyStateMode.MOST_USED && !hasUsageStatsPermission,
                        enter = ExpressiveMotion.sectionEnter(),
                        exit = ExpressiveMotion.sectionExit()
                    ) {
                        Surface(
                            onClick = { SystemStatusHelper.openUsageAccessSettings(context, onMessage) },
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Grant Usage Access (optional)", style = ExpressiveType.CardTitle, color = MaterialTheme.colorScheme.onTertiaryContainer)
                                    Text("Shows system-wide top ${prefs.emptyStateMostUsedCount} apps", style = ExpressiveType.Body, color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f))
                                }
                                Text("Open", style = ExpressiveType.Cta, color = MaterialTheme.colorScheme.onTertiaryContainer, modifier = Modifier.padding(start = 10.dp))
                            }
                        }
                    }
                }
            }
        }

        // Enter key launch
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "ENTER KEY LAUNCH",
                    style = ExpressiveType.SectionLabel,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
                ExpressiveScopeRow(
                    icon = Icons.Rounded.RadioButtonChecked,
                    iconShape = ExpressiveIconShapes.Cookie6Sided,
                    title = "Enter to open top result",
                    subtitle = "Highlights #1 match opened by Enter",
                    checked = prefs.enterToOpen,
                    locked = false,
                    shape = RoundedCornerShape(24.dp),
                    onCheckedChange = onEnterToOpenChange
                )
            }
        }

        // Popup Appearance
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
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Background blur", style = ExpressiveType.CardTitle, color = MaterialTheme.colorScheme.onSurface)
                                Text("${prefs.blurRadiusDp} dp", style = ExpressiveType.ModeChip, color = MaterialTheme.colorScheme.primary)
                            }
                            Slider(value = prefs.blurRadiusDp.toFloat(), onValueChange = { onBlurChange(it.roundToInt()) }, valueRange = 0f..48f)
                        }
                        Column {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Background dim", style = ExpressiveType.CardTitle, color = MaterialTheme.colorScheme.onSurface)
                                Text("${prefs.dimPercent}%", style = ExpressiveType.ModeChip, color = MaterialTheme.colorScheme.primary)
                            }
                            Slider(value = prefs.dimPercent.toFloat(), onValueChange = { onDimChange(it.roundToInt()) }, valueRange = 0f..75f)
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            LandscapeSide.entries.forEach { side ->
                                val selected = prefs.landscapeSide == side
                                Surface(
                                    onClick = { onLandscapeSideChange(side) },
                                    shape = CircleShape,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "Landscape: ${side.label}",
                                            style = ExpressiveType.ModeChip,
                                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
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
    }
}

/* ============================================================================
 *  SUB-PAGE 3: QUICK SEARCH (Toggle, Drag-Reorder, Add Custom)
 * ==========================================================================*/
@Composable
fun QuickSearchPage(
    prefs: AppPreferences,
    contentPadding: PaddingValues,
    onBack: () -> Unit,
    onUpdateSearchActions: (List<SearchAction>) -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    var showAddActionDialog by remember { mutableStateOf(false) }
    var draggingIndex by remember { mutableIntStateOf(-1) }
    var dragAccumulatedY by remember { mutableFloatStateOf(0f) }
    val rowSwapStepPx = with(density) { 64.dp.toPx() }

    if (showAddActionDialog) {
        V2AddCustomSearchDialog(
            onDismiss = { showAddActionDialog = false },
            onAdd = { label, url ->
                val cleanUrl = if (url.contains("{query}")) url else "${url.trim()}{query}"
                val newAction = SearchAction(
                    id = "custom_${UUID.randomUUID().toString().take(8)}",
                    label = label.trim(),
                    urlTemplate = cleanUrl,
                    enabled = true,
                    kind = SearchActionKind.CUSTOM
                )
                onUpdateSearchActions(prefs.searchActions + newAction)
                showAddActionDialog = false
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SubPageHeader(
                title = "Quick Search",
                subtitle = "Drag to reorder or add custom",
                onBack = onBack
            )
        }

        item {
            Surface(
                onClick = { showAddActionDialog = true },
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Add custom search", style = ExpressiveType.Cta, color = MaterialTheme.colorScheme.onPrimaryContainer)
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                val actions = prefs.searchActions
                actions.forEachIndexed { index, action ->
                    val isDragging = draggingIndex == index
                    val icon = when (action.kind) {
                        SearchActionKind.GOOGLE -> Icons.Rounded.Search
                        SearchActionKind.PLAY_STORE -> Icons.Rounded.Shop
                        SearchActionKind.YOUTUBE -> Icons.Rounded.PlayArrow
                        SearchActionKind.BROWSER -> Icons.Rounded.Language
                        SearchActionKind.CUSTOM -> Icons.Rounded.Language
                    }
                    val shapeChoice = when (action.kind) {
                        SearchActionKind.GOOGLE -> ExpressiveIconShapes.SoftBurst
                        SearchActionKind.PLAY_STORE -> ExpressiveIconShapes.Pentagon
                        SearchActionKind.YOUTUBE -> ExpressiveIconShapes.Squircle
                        SearchActionKind.BROWSER -> ExpressiveIconShapes.Cookie6Sided
                        SearchActionKind.CUSTOM -> ExpressiveIconShapes.Clover4Leaf
                    }

                    Surface(
                        shape = if (isDragging) RoundedCornerShape(24.dp) else segmentedShape(index, actions.size),
                        color = if (isDragging) MaterialTheme.colorScheme.surfaceContainerHighest else MaterialTheme.colorScheme.surfaceContainerHigh,
                        shadowElevation = if (isDragging) 10.dp else 0.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .zIndex(if (isDragging) 10f else 0f)
                            .graphicsLayer {
                                translationY = if (isDragging) dragAccumulatedY else 0f
                                scaleX = if (isDragging) 1.02f else 1f
                                scaleY = if (isDragging) 1.02f else 1f
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 8.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .pointerInput(actions.size, index) {
                                        detectDragGestures(
                                            onDragStart = {
                                                draggingIndex = index
                                                dragAccumulatedY = 0f
                                                if (prefs.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                            },
                                            onDragEnd = { draggingIndex = -1; dragAccumulatedY = 0f },
                                            onDragCancel = { draggingIndex = -1; dragAccumulatedY = 0f },
                                            onDrag = { change, dragAmount ->
                                                change.consume()
                                                dragAccumulatedY += dragAmount.y
                                                val cur = draggingIndex
                                                if (cur != -1) {
                                                    if (dragAccumulatedY > rowSwapStepPx && cur < actions.lastIndex) {
                                                        val mutable = actions.toMutableList()
                                                        mutable.add(cur + 1, mutable.removeAt(cur))
                                                        onUpdateSearchActions(mutable)
                                                        draggingIndex = cur + 1
                                                        dragAccumulatedY -= rowSwapStepPx
                                                    } else if (dragAccumulatedY < -rowSwapStepPx && cur > 0) {
                                                        val mutable = actions.toMutableList()
                                                        mutable.add(cur - 1, mutable.removeAt(cur))
                                                        onUpdateSearchActions(mutable)
                                                        draggingIndex = cur - 1
                                                        dragAccumulatedY += rowSwapStepPx
                                                    }
                                                }
                                            }
                                        )
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.DragHandle, contentDescription = "Drag", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                            }

                            ExpressiveIconBadge(
                                icon = icon,
                                shape = shapeChoice,
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                size = 38.dp
                            )

                            Column(modifier = Modifier.weight(1f)) {
                                Text(action.label, style = ExpressiveType.CardTitle, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (!action.isBuiltIn) {
                                    Text(action.urlTemplate, style = ExpressiveType.Body, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }

                            if (!action.isBuiltIn) {
                                IconButton(onClick = { onUpdateSearchActions(actions.filterNot { it.id == action.id }) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(19.dp))
                                }
                            }

                            Switch(
                                checked = action.enabled,
                                onCheckedChange = { enabled ->
                                    onUpdateSearchActions(actions.map { if (it.id == action.id) it.copy(enabled = enabled) else it })
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

/* ============================================================================
 *  SUB-PAGE 4: TOOLS (Toggle & Drag-Reorder)
 * ==========================================================================*/
@Composable
fun ToolsPage(
    prefs: AppPreferences,
    contentPadding: PaddingValues,
    onBack: () -> Unit,
    onUpdateTools: (List<ToolPref>) -> Unit,
    onToolsOnlyOnEmptyStateChange: (Boolean) -> Unit,
    onCalendarStartOnSundayChange: (Boolean) -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    var draggingToolIndex by remember { mutableIntStateOf(-1) }
    var dragToolAccumulatedY by remember { mutableFloatStateOf(0f) }
    val rowSwapStepPx = with(density) { 64.dp.toPx() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SubPageHeader(
                title = "Tools",
                subtitle = if (prefs.toolsOnlyOnEmptyState) "Shown on empty state only" else "Shown when empty and while searching",
                onBack = onBack
            )
        }

        item {
            Surface(
                onClick = { onToolsOnlyOnEmptyStateChange(!prefs.toolsOnlyOnEmptyState) },
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Only show on empty state",
                            style = ExpressiveType.RowTitle,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Hide tools as soon as you start typing",
                            style = ExpressiveType.Body,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = prefs.toolsOnlyOnEmptyState,
                        onCheckedChange = onToolsOnlyOnEmptyStateChange
                    )
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                val toolList = prefs.tools
                toolList.forEachIndexed { index, toolPref ->
                    val isDragging = draggingToolIndex == index
                    val icon = when (toolPref.tool) {
                        BuiltInTool.CALCULATOR -> Icons.Rounded.Calculate
                        BuiltInTool.CALENDAR -> Icons.Rounded.CalendarMonth
                    }
                    val badgeShape = when (toolPref.tool) {
                        BuiltInTool.CALCULATOR -> ExpressiveIconShapes.Cookie6Sided
                        BuiltInTool.CALENDAR -> ExpressiveIconShapes.Cookie4Sided
                    }

                    Surface(
                        shape = if (isDragging) RoundedCornerShape(24.dp) else segmentedShape(index, toolList.size),
                        color = if (isDragging) MaterialTheme.colorScheme.surfaceContainerHighest else MaterialTheme.colorScheme.surfaceContainerHigh,
                        shadowElevation = if (isDragging) 10.dp else 0.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .zIndex(if (isDragging) 10f else 0f)
                            .graphicsLayer {
                                translationY = if (isDragging) dragToolAccumulatedY else 0f
                                scaleX = if (isDragging) 1.02f else 1f
                                scaleY = if (isDragging) 1.02f else 1f
                            }
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 8.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .pointerInput(toolList.size, index) {
                                        detectDragGestures(
                                            onDragStart = {
                                                draggingToolIndex = index
                                                dragToolAccumulatedY = 0f
                                                if (prefs.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                            },
                                            onDragEnd = { draggingToolIndex = -1; dragToolAccumulatedY = 0f },
                                            onDragCancel = { draggingToolIndex = -1; dragToolAccumulatedY = 0f },
                                            onDrag = { change, dragAmount ->
                                                change.consume()
                                                dragToolAccumulatedY += dragAmount.y
                                                val cur = draggingToolIndex
                                                if (cur != -1) {
                                                    if (dragToolAccumulatedY > rowSwapStepPx && cur < toolList.lastIndex) {
                                                        val mutable = toolList.toMutableList()
                                                        mutable.add(cur + 1, mutable.removeAt(cur))
                                                        onUpdateTools(mutable)
                                                        draggingToolIndex = cur + 1
                                                        dragToolAccumulatedY -= rowSwapStepPx
                                                    } else if (dragToolAccumulatedY < -rowSwapStepPx && cur > 0) {
                                                        val mutable = toolList.toMutableList()
                                                        mutable.add(cur - 1, mutable.removeAt(cur))
                                                        onUpdateTools(mutable)
                                                        draggingToolIndex = cur - 1
                                                        dragToolAccumulatedY += rowSwapStepPx
                                                    }
                                                }
                                            }
                                        )
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.DragHandle, contentDescription = "Drag", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                            }

                            ExpressiveIconBadge(
                                icon = icon,
                                shape = badgeShape,
                                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                size = 38.dp
                            )

                            Column(modifier = Modifier.weight(1f)) {
                                Text(toolPref.tool.displayName, style = ExpressiveType.CardTitle, color = MaterialTheme.colorScheme.onSurface)
                                Text(toolPref.tool.description, style = ExpressiveType.Body, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }

                            Switch(
                                checked = toolPref.enabled,
                                onCheckedChange = { enabled ->
                                    onUpdateTools(toolList.map { if (it.tool == toolPref.tool) it.copy(enabled = enabled) else it })
                                }
                            )
                        }
                        if (toolPref.tool == BuiltInTool.CALENDAR && toolPref.enabled) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onCalendarStartOnSundayChange(!prefs.calendarStartOnSunday) }
                                    .padding(start = 58.dp, end = 12.dp, top = 2.dp, bottom = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Start week on Sunday",
                                        style = ExpressiveType.CardTitle,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = if (prefs.calendarStartOnSunday) "Sunday first" else "Monday first",
                                        style = ExpressiveType.Body,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = prefs.calendarStartOnSunday,
                                    onCheckedChange = onCalendarStartOnSundayChange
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

/* ============================================================================
 *  SUB-PAGE 5: CUSTOMISATION (Colors & Themes + Custom Hue Slider + Monochrome + Fonts)
 * ==========================================================================*/
@Composable
fun CustomisationPage(
    prefs: AppPreferences,
    contentPadding: PaddingValues,
    onBack: () -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onUseCustomColorChange: (Boolean) -> Unit,
    onCustomColorHueChange: (Float) -> Unit,
    onMonochromeChange: (Boolean) -> Unit,
    onAmoledChange: (Boolean) -> Unit,
    onAppFontChange: (AppFont) -> Unit,
    onImportCustomFont: () -> Unit,
    onClearCustomFont: () -> Unit
) {
    val showFontDialog = remember { mutableStateOf(false) }

    if (showFontDialog.value) {
        V2FontPickerDialog(
            prefs = prefs,
            onSelectFont = onAppFontChange,
            onImportCustom = {
                showFontDialog.value = false
                onImportCustomFont()
            },
            onClearCustom = onClearCustomFont,
            onDismiss = { showFontDialog.value = false }
        )
    }

    val activeFontLabel = if (prefs.appFont == AppFont.CUSTOM && prefs.customFontName.isNotBlank()) {
        prefs.customFontName
    } else {
        prefs.appFont.label
    }

    val spectrumColors = remember {
        listOf(
            hslColor(0f, 0.78f, 0.56f),
            hslColor(60f, 0.78f, 0.52f),
            hslColor(120f, 0.72f, 0.46f),
            hslColor(180f, 0.72f, 0.46f),
            hslColor(240f, 0.78f, 0.58f),
            hslColor(300f, 0.74f, 0.54f),
            hslColor(360f, 0.78f, 0.56f)
        )
    }
    val selectedSwatch = hslColor(prefs.customColorHue, 0.72f, 0.50f)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SubPageHeader(
                title = "Customisation",
                subtitle = "Colors, monochrome, AMOLED & fonts",
                onBack = onBack
            )
        }

        // Colours & Themes
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "COLOURS & THEMES",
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
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // System / Light / Dark chips
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ThemeMode.entries.forEach { mode ->
                                val selected = prefs.themeMode == mode
                                Surface(
                                    onClick = { onThemeModeChange(mode) },
                                    shape = CircleShape,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(Modifier.padding(vertical = 9.dp), contentAlignment = Alignment.Center) {
                                        Text(
                                            text = mode.label,
                                            style = ExpressiveType.Cta,
                                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }

                        // Use custom color toggle + continuous Hue slider
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ExpressiveIconBadge(
                                icon = Icons.Rounded.Palette,
                                shape = ExpressiveIconShapes.Sunny,
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                size = 38.dp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Use custom color", style = ExpressiveType.CardTitle, color = MaterialTheme.colorScheme.onSurface)
                                Text(
                                    text = if (prefs.useStaticColors) "Custom hue slider active" else "Following your wallpaper colors",
                                    style = ExpressiveType.Body,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(checked = prefs.useStaticColors, onCheckedChange = onUseCustomColorChange)
                        }

                        AnimatedVisibility(
                            visible = prefs.useStaticColors && !prefs.monochromaticTheme,
                            enter = ExpressiveMotion.sectionEnter(),
                            exit = ExpressiveMotion.sectionExit()
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Color hue", style = ExpressiveType.Body, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(20.dp)
                                                .clip(CircleShape)
                                                .background(selectedSwatch)
                                                .border(1.5.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f), CircleShape)
                                        )
                                        Text("${prefs.customColorHue.roundToInt()}°", style = ExpressiveType.ModeChip, color = MaterialTheme.colorScheme.primary)
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(34.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Canvas(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(14.dp)
                                    ) {
                                        drawRoundRect(
                                            brush = Brush.horizontalGradient(spectrumColors),
                                            cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                                        )
                                    }
                                    Slider(
                                        value = prefs.customColorHue,
                                        onValueChange = onCustomColorHueChange,
                                        valueRange = 0f..360f,
                                        colors = SliderDefaults.colors(
                                            thumbColor = selectedSwatch,
                                            activeTrackColor = Color.Transparent,
                                            inactiveTrackColor = Color.Transparent
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }

                        // Monochromatic theme toggle
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ExpressiveIconBadge(
                                icon = Icons.Rounded.Contrast,
                                shape = ExpressiveIconShapes.Cookie4Sided,
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                size = 38.dp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Monochromatic theme", style = ExpressiveType.CardTitle, color = MaterialTheme.colorScheme.onSurface)
                                Text("Clean neutral grayscale palette", style = ExpressiveType.Body, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(checked = prefs.monochromaticTheme, onCheckedChange = onMonochromeChange)
                        }

                        // AMOLED black theme toggle
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ExpressiveIconBadge(
                                icon = Icons.Rounded.DarkMode,
                                shape = ExpressiveIconShapes.Pentagon,
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                size = 38.dp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text("AMOLED black theme", style = ExpressiveType.CardTitle, color = MaterialTheme.colorScheme.onSurface)
                                Text("Pure black background with raised pills", style = ExpressiveType.Body, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(checked = prefs.amoledTheme, onCheckedChange = onAmoledChange)
                        }
                    }
                }
            }
        }

        // Fonts
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "FONTS",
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
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        ExpressiveIconBadge(
                            icon = Icons.Rounded.FontDownload,
                            shape = ExpressiveIconShapes.Hexagon,
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            size = 42.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text("App font", style = ExpressiveType.RowTitle, color = MaterialTheme.colorScheme.onSurface)
                            Text("$activeFontLabel · 11 fonts + custom", style = ExpressiveType.Body, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer)
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text("Aa", style = ExpressiveType.CardTitle, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                    }
                }
            }
        }
    }
}

/* ============================================================================
 *  SUB-PAGE 6: SET AS ASSISTANT (How-to Mockup + Assistant & Battery Checks)
 * ==========================================================================*/
@Composable
fun SetAsAssistantPage(
    prefs: AppPreferences,
    assistantStatus: AssistantStatus,
    isBatteryUnrestricted: Boolean,
    contentPadding: PaddingValues,
    onBack: () -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()
    val darkActive = when (prefs.themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val okBg = if (darkActive) OkContainerDark else OkContainerLight
    val okFg = if (darkActive) OkContentDark else OkContentLight
    val warnBg = if (darkActive) WarnContainerDark else WarnContainerLight
    val warnFg = if (darkActive) WarnContentDark else WarnContentLight
    val isAssistantOk = assistantStatus.isFullyActive

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SubPageHeader(
                title = "Set as Assistant",
                subtitle = "Power button & corner swipe trigger",
                onBack = onBack
            )
        }

        item { AssistantHowToMockup() }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Surface(
                    onClick = { SystemStatusHelper.openDefaultAssistantSettings(context) },
                    shape = segmentedShape(0, 2),
                    color = if (isAssistantOk) okBg else warnBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        ExpressiveIconBadge(
                            icon = if (isAssistantOk) Icons.Rounded.Check else Icons.Rounded.WarningAmber,
                            shape = ExpressiveIconShapes.Arch,
                            containerColor = Color.White.copy(alpha = 0.24f),
                            contentColor = if (isAssistantOk) okFg else warnFg,
                            size = 42.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Assistant check",
                                style = ExpressiveType.RowTitle,
                                color = if (isAssistantOk) okFg else warnFg
                            )
                            Text(
                                text = if (isAssistantOk) "Active, hold power or swipe corner" else "Tap to set as default assistant",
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
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        ExpressiveIconBadge(
                            icon = Icons.Rounded.BatteryChargingFull,
                            shape = ExpressiveIconShapes.Cookie4Sided,
                            containerColor = if (isBatteryUnrestricted) Color.White.copy(alpha = 0.24f) else MaterialTheme.colorScheme.primaryContainer,
                            contentColor = if (isBatteryUnrestricted) okFg else MaterialTheme.colorScheme.onPrimaryContainer,
                            size = 42.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Battery optimisation check",
                                style = ExpressiveType.RowTitle,
                                color = if (isBatteryUnrestricted) okFg else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (isBatteryUnrestricted) "Unrestricted, keeps SearchMax warm" else "Tap to allow unrestricted battery",
                                style = ExpressiveType.Body,
                                color = if (isBatteryUnrestricted) okFg.copy(alpha = 0.88f) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

/* ============================================================================
 *  SUB-PAGE 7: FLOATING SIDEBAR (Live Mockup + All Sliders + AMOLED Fade)
 * ==========================================================================*/
@Composable
fun FloatingSidebarPage(
    prefs: AppPreferences,
    hasOverlayPermission: Boolean,
    contentPadding: PaddingValues,
    onBack: () -> Unit,
    onEdgeEnabledChange: (Boolean) -> Unit,
    onEdgeSideChange: (LandscapeSide) -> Unit,
    onEdgePosChange: (Int) -> Unit,
    onEdgeHeightChange: (Int) -> Unit,
    onEdgeThicknessChange: (Int) -> Unit,
    onEdgeOpacityChange: (Int) -> Unit,
    onEdgeMarginChange: (Int) -> Unit,
    onEdgeAmoledChange: (Boolean) -> Unit,
    onEdgeFadeMinutesChange: (Int) -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SubPageHeader(
                title = "Floating Sidebar",
                subtitle = "Edge handle trigger in any app",
                onBack = onBack
            )
        }

        item {
            FloatingSidebarPreviewMockup(
                side = prefs.edgeSide,
                positionPercent = prefs.edgePositionPercent,
                heightDp = prefs.edgeHeightDp,
                thicknessDp = prefs.edgeThicknessDp,
                opacityPercent = prefs.edgeOpacityPercent,
                marginDp = prefs.edgeMarginDp,
                amoledProtection = prefs.edgeAmoledProtection
            )
        }

        item {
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
                            Text("Enable floating sidebar", style = ExpressiveType.RowTitle, color = MaterialTheme.colorScheme.onSurface)
                            Text(
                                text = if (hasOverlayPermission) "Tap or swipe edge in any app" else "Needs Display over other apps",
                                style = ExpressiveType.Body,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = prefs.edgeHandleEnabled && hasOverlayPermission,
                            onCheckedChange = { want ->
                                if (want && !hasOverlayPermission) {
                                    SystemStatusHelper.openOverlayPermissionSettings(context, onMessage)
                                } else {
                                    onEdgeEnabledChange(want)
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
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                LandscapeSide.entries.forEach { side ->
                                    val selected = prefs.edgeSide == side
                                    Surface(
                                        onClick = { onEdgeSideChange(side) },
                                        shape = CircleShape,
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                                            Text(
                                                text = "${side.label} edge",
                                                style = ExpressiveType.Cta,
                                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }

                            V2LabeledSlider("Vertical position", "${prefs.edgePositionPercent}%", prefs.edgePositionPercent.toFloat(), 15f..85f) {
                                onEdgePosChange(it.roundToInt())
                            }
                            V2LabeledSlider("Handle size", "${prefs.edgeHeightDp} dp", prefs.edgeHeightDp.toFloat(), 40f..120f) {
                                onEdgeHeightChange(it.roundToInt())
                            }
                            V2LabeledSlider("Handle thickness", "${prefs.edgeThicknessDp} dp", prefs.edgeThicknessDp.toFloat(), 2f..14f) {
                                onEdgeThicknessChange(it.roundToInt())
                            }
                            V2LabeledSlider("Handle opacity", "${prefs.edgeOpacityPercent}%", prefs.edgeOpacityPercent.toFloat(), 20f..100f) {
                                onEdgeOpacityChange(it.roundToInt())
                            }
                            V2LabeledSlider(
                                "Edge margin",
                                if (prefs.edgeMarginDp == 0) "0 px (flush)" else "${prefs.edgeMarginDp} dp",
                                prefs.edgeMarginDp.toFloat(),
                                0f..24f
                            ) {
                                onEdgeMarginChange(it.roundToInt())
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("AMOLED burn-in protection", style = ExpressiveType.CardTitle, color = MaterialTheme.colorScheme.onSurface)
                                    Text("Fades after idle; tap wakes search", style = ExpressiveType.Body, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Switch(checked = prefs.edgeAmoledProtection, onCheckedChange = onEdgeAmoledChange)
                            }

                            AnimatedVisibility(
                                visible = prefs.edgeAmoledProtection,
                                enter = ExpressiveMotion.sectionEnter(),
                                exit = ExpressiveMotion.sectionExit()
                            ) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(2, 3, 5).forEach { mins ->
                                        val selected = prefs.edgeFadeMinutes == mins
                                        Surface(
                                            onClick = { onEdgeFadeMinutesChange(mins) },
                                            shape = CircleShape,
                                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHighest,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Box(Modifier.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = "$mins min",
                                                    style = ExpressiveType.Cta,
                                                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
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
}

/* ============================================================================
 *  SUB-PAGE 8: OTHER TRIGGERS (QS Tile, Shortcut, Widget, Open search via app icon)
 * ==========================================================================*/
@Composable
fun OtherTriggersPage(
    prefs: AppPreferences,
    contentPadding: PaddingValues,
    onBack: () -> Unit,
    onDirectToSearchChange: (Boolean) -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SubPageHeader(
                title = "Other Triggers",
                subtitle = "Tile, shortcut, widget & app icon",
                onBack = onBack
            )
        }

        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                V2QuickTriggerCard(
                    icon = Icons.Rounded.DashboardCustomize,
                    iconShape = ExpressiveIconShapes.Cookie4Sided,
                    title = "QS tile",
                    subtitle = "Shade button",
                    modifier = Modifier.weight(1f),
                    onClick = { SystemStatusHelper.requestAddQuickSettingsTile(context, onMessage) }
                )
                V2QuickTriggerCard(
                    icon = Icons.Rounded.AddHome,
                    iconShape = ExpressiveIconShapes.SoftBurst,
                    title = "Shortcut",
                    subtitle = "Home icon",
                    modifier = Modifier.weight(1f),
                    onClick = { SystemStatusHelper.requestPinHomeShortcut(context, onMessage) }
                )
                V2QuickTriggerCard(
                    icon = Icons.Rounded.Widgets,
                    iconShape = ExpressiveIconShapes.Clover4Leaf,
                    title = "Bar widget",
                    subtitle = "2×1 to 5×1",
                    modifier = Modifier.weight(1f),
                    onClick = { SystemStatusHelper.requestPinSearchWidget(context, onMessage) }
                )
            }
        }

        item {
            ExpressiveScopeRow(
                icon = Icons.Rounded.Search,
                iconShape = ExpressiveIconShapes.Sunny,
                title = "Open search via app icon",
                subtitle = "App icon opens search popup directly",
                checked = prefs.directToSearchIcon,
                locked = false,
                shape = RoundedCornerShape(24.dp),
                onCheckedChange = onDirectToSearchChange
            )
        }
    }
}

/* ============================================================================
 *  SHARED HELPERS
 * ==========================================================================*/
@Composable
private fun V2LabeledSlider(
    title: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(title, style = ExpressiveType.CardTitle, color = MaterialTheme.colorScheme.onSurface)
            Text(valueText, style = ExpressiveType.ModeChip, color = MaterialTheme.colorScheme.primary)
        }
        Slider(value = value, onValueChange = onChange, valueRange = range)
    }
}

@Composable
private fun ExpressiveScopeRow(
    icon: ImageVector,
    iconShape: Shape,
    title: String,
    subtitle: String,
    checked: Boolean,
    locked: Boolean,
    shape: RoundedCornerShape,
    onCheckedChange: (Boolean) -> Unit,
    extraContent: (@Composable () -> Unit)? = null
) {
    Surface(
        onClick = { if (!locked) onCheckedChange(!checked) },
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ExpressiveIconBadge(
                    icon = icon,
                    shape = iconShape,
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    size = 40.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, style = ExpressiveType.RowTitle, color = MaterialTheme.colorScheme.onSurface)
                    Text(subtitle, style = ExpressiveType.Body, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                if (locked) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = "Always on", tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(16.dp))
                    }
                } else {
                    Switch(checked = checked, onCheckedChange = onCheckedChange)
                }
            }
            extraContent?.invoke()
        }
    }
}

@Composable
private fun V2QuickTriggerCard(
    icon: ImageVector,
    iconShape: Shape,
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
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            ExpressiveIconBadge(
                icon = icon,
                shape = iconShape,
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                size = 42.dp
            )
            Text(title, style = ExpressiveType.CardTitle, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
            Text(subtitle, style = ExpressiveType.Body, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}

@Composable
private fun V2AddCustomSearchDialog(
    onDismiss: () -> Unit,
    onAdd: (String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("https://en.wikipedia.org/wiki/Special:Search?search={query}") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add custom search", style = ExpressiveType.PopupHeader) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Use {query} where your search text should go.", style = ExpressiveType.Body, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name (e.g. Wikipedia)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("URL template") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(onClick = { onAdd(name, url) }, enabled = name.isNotBlank() && url.isNotBlank(), shape = CircleShape) {
                Text("Add", style = ExpressiveType.Cta)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", style = ExpressiveType.Cta) }
        }
    )
}

@Composable
private fun V2FontPickerDialog(
    prefs: AppPreferences,
    onSelectFont: (AppFont) -> Unit,
    onImportCustom: () -> Unit,
    onClearCustom: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val hasCustom = remember(prefs.customFontName) { FontManager.hasCustomFont(context) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Choose app font", style = ExpressiveType.PopupHeader)
                Text(
                    text = "Scroll for more fonts & custom import",
                    style = ExpressiveType.Body,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            val fadeColor = MaterialTheme.colorScheme.surfaceContainerHigh
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp)
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    val builtIns = AppFont.entries.filter { it != AppFont.CUSTOM }
                    items(builtIns.size) { idx ->
                        val font = builtIns[idx]
                        val selected = prefs.appFont == font
                        val previewPack = remember(font) { FontManager.getPack(context, font, prefs.customFontName) }
                        Surface(
                            onClick = { onSelectFont(font) },
                            shape = segmentedShape(idx, builtIns.size, outerDp = 18, innerDp = 8),
                            color = if (selected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHighest
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 11.dp),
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
                                        style = ExpressiveType.Body.copy(fontFamily = previewPack.body),
                                        color = (if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant).copy(alpha = 0.85f)
                                    )
                                }
                                if (selected) {
                                    Icon(
                                        Icons.Rounded.Check,
                                        contentDescription = "Selected",
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Spacer(Modifier.height(6.dp))
                        Surface(
                            onClick = {
                                if (hasCustom) onSelectFont(AppFont.CUSTOM) else onImportCustom()
                            },
                            shape = RoundedCornerShape(18.dp),
                            color = if (prefs.appFont == AppFont.CUSTOM) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer,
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
                                        text = if (hasCustom) "Tap to apply or replace" else "Pick a .TTF or .OTF file",
                                        style = ExpressiveType.Body,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                                    )
                                }
                                TextButton(onClick = onImportCustom) {
                                    Text(if (hasCustom) "Replace" else "Browse", style = ExpressiveType.Cta)
                                }
                            }
                        }
                        if (hasCustom) {
                            TextButton(onClick = onClearCustom, modifier = Modifier.fillMaxWidth()) {
                                Text("Remove imported custom font", style = ExpressiveType.ModeChip)
                            }
                        }
                    }
                }

                // Subtle bottom fade hints that more font options are below
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(30.dp)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, fadeColor)
                            )
                        )
                )
            }
        },
        confirmButton = {
            Button(onClick = onDismiss, shape = CircleShape) {
                Text("Done", style = ExpressiveType.Cta)
            }
        }
    )
}
