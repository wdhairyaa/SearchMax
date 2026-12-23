package com.assistantlauncher.ui.popup

import android.content.ContentUris
import android.content.Intent
import android.content.res.Configuration
import android.provider.CalendarContract
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardReturn
import androidx.compose.material.icons.automirrored.rounded.Shortcut
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.assistantlauncher.R
import com.assistantlauncher.assistant.SearchEngine
import com.assistantlauncher.assistant.SearchResultItem
import com.assistantlauncher.data.AppPreferences
import com.assistantlauncher.data.BuiltInTool
import com.assistantlauncher.data.EmptyStateMode
import com.assistantlauncher.data.LandscapeSide
import com.assistantlauncher.data.SearchAction
import com.assistantlauncher.data.SearchActionKind
import com.assistantlauncher.data.ThemeMode
import com.assistantlauncher.ui.components.AppIconBadge
import com.assistantlauncher.ui.theme.ExpressiveMotion
import com.assistantlauncher.ui.theme.ExpressiveType
import com.assistantlauncher.ui.theme.segmentedShape
import kotlinx.coroutines.launch

private enum class PopupMode {
    SEARCH,
    CALCULATOR,
    CALENDAR
}

/**
 * SearchMax v0.4 Material 3 Expressive floating popup sheet.
 * - Bottom Search Bar is ROCK-SOLID anchored — ONLY the top edge resizes smoothly upward!
 * - Single calm, gentle, springy resize animation (zero competing expandVertically jumping).
 * - derivedStateOf for imeVisible avoids ~40 wasted recompositions while keyboard animates.
 * - Strictly bundled categories (TOP -> BOTTOM):
 *     Quick Search -> Calculator Tool -> Contacts bundle -> Settings bundle -> Apps+Shortcuts bundle -> Search Bar
 * - Apps ALWAYS take priority over Shortcuts inside the shared maxAppResults limit.
 */
@Composable
fun SearchMaxPopupOverlay(
    prefs: AppPreferences,
    onLaunchResult: (SearchResultItem) -> Unit,
    onDialContact: (String) -> Unit,
    onWhatsAppContact: (String) -> Unit,
    onLaunchQuickSearch: (SearchAction, String) -> Unit,
    onCopied: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusRequester = remember { FocusRequester() }
    val scope = rememberCoroutineScope()

    val systemDark = isSystemInDarkTheme()
    val darkActive = when (prefs.themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    var mode by remember { mutableStateOf(PopupMode.SEARCH) }
    var query by remember { mutableStateOf("") }
    var isDismissing by remember { mutableStateOf(false) }

    val sheetProgress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        sheetProgress.animateTo(
            targetValue = 1f,
            animationSpec = ExpressiveMotion.SpatialSpringFloat
        )
    }

    fun dismissSmoothly() {
        if (isDismissing) return
        isDismissing = true
        keyboardController?.hide()
        scope.launch {
            sheetProgress.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 190)
            )
            onDismiss()
        }
    }

    BackHandler {
        if (mode != PopupMode.SEARCH) {
            mode = PopupMode.SEARCH
        } else {
            dismissSmoothly()
        }
    }

    LaunchedEffect(mode) {
        if (mode == PopupMode.SEARCH) {
            runCatching {
                focusRequester.requestFocus()
                keyboardController?.show()
            }
        } else {
            keyboardController?.hide()
        }
    }

    val shortcutsVersion by SearchEngine.shortcutsVersion.collectAsState()
    var expandedApps by remember { mutableStateOf(emptySet<String>()) }

    LaunchedEffect(query) {
        if (expandedApps.isNotEmpty()) {
            expandedApps = emptySet()
        }
    }

    val grouped = remember(
        query,
        prefs.searchShortcuts,
        prefs.searchSettings,
        prefs.searchContacts,
        prefs.searchPackageNames,
        prefs.recentPackages,
        prefs.launchCounts,
        prefs.maxAppResults,
        prefs.maxContactResults,
        shortcutsVersion
    ) {
        if (query.isBlank()) com.assistantlauncher.assistant.GroupedSearchResults()
        else SearchEngine.searchGroupedInstant(
            rawQuery = query,
            includeShortcuts = prefs.searchShortcuts,
            includeSettings = prefs.searchSettings,
            includeContacts = prefs.searchContacts,
            searchPackageNames = prefs.searchPackageNames,
            recentPackages = prefs.recentPackages,
            launchCounts = prefs.launchCounts,
            maxAppResults = prefs.maxAppResults,
            maxContactResults = prefs.maxContactResults
        )
    }

    val emptyStateApps = remember(
        prefs.emptyStateMode,
        prefs.recentPackages,
        prefs.launchCounts,
        query.isBlank()
    ) {
        if (query.isNotBlank() || prefs.emptyStateMode == EmptyStateMode.BLANK) emptyList()
        else SearchEngine.getEmptyStateApps(
            context = context,
            recentPackages = prefs.recentPackages,
            launchCounts = prefs.launchCounts,
            mostUsed = prefs.emptyStateMode == EmptyStateMode.MOST_USED,
            limit = 4
        )
    }

    val enabledTools = remember(prefs.tools) {
        prefs.tools.filter { it.enabled }.map { it.tool }
    }

    val enabledActions = remember(prefs.searchActions) {
        prefs.searchActions.filter { it.enabled }
    }

    val safePadding = WindowInsets.safeDrawing.asPaddingValues()
    val navPadding = WindowInsets.navigationBars.asPaddingValues()
    val imeInsets = WindowInsets.ime

    // Only recomposes when keyboard flips open/closed — NOT on every animation frame!
    val imeVisible by remember(imeInsets, density) {
        derivedStateOf { imeInsets.getBottom(density) > 0 }
    }

    val slideSignX = when {
        !isLandscape -> 0f
        prefs.landscapeSide == LandscapeSide.LEFT -> -1f
        else -> 1f
    }
    val initialShiftPx = with(density) { 40.dp.toPx() }

    val sheetModifier = Modifier.graphicsLayer {
        val p = sheetProgress.value
        alpha = p.coerceIn(0f, 1f)
        val scale = 0.96f + 0.04f * p
        scaleX = scale
        scaleY = scale
        translationX = if (isLandscape) (1f - p) * initialShiftPx * slideSignX else 0f
        translationY = if (!isLandscape) (1f - p) * initialShiftPx else 0f
    }

    val topMatchId = if (prefs.enterToOpen) grouped.topMatch?.id else null

    Box(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { dismissSmoothly() }
            )
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = safePadding.calculateLeftPadding(LayoutDirection.Ltr),
                    end = safePadding.calculateRightPadding(LayoutDirection.Ltr),
                    top = safePadding.calculateTopPadding(),
                    bottom = if (imeVisible) 0.dp else navPadding.calculateBottomPadding()
                )
                .padding(horizontal = 12.dp, vertical = if (imeVisible) 8.dp else 12.dp)
        ) {
            val alignment = when {
                !isLandscape -> Alignment.BottomCenter
                prefs.landscapeSide == LandscapeSide.LEFT -> Alignment.BottomStart
                else -> Alignment.BottomEnd
            }

            val maxSheetHeight = when {
                mode == PopupMode.CALCULATOR || mode == PopupMode.CALENDAR -> maxHeight * 0.85f
                imeVisible -> maxHeight
                else -> maxHeight * 0.80f
            }

            val cardSizeModifier = if (isLandscape) {
                Modifier
                    .width((maxWidth * 0.48f).coerceIn(300.dp, 400.dp))
                    .heightIn(max = maxHeight)
            } else {
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = maxSheetHeight)
            }

            // Borderless floating card anchored to the BOTTOM, only the TOP edge expands upward!
            Surface(
                modifier = sheetModifier
                    .align(alignment)
                    .then(cardSizeModifier)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { /* consume taps inside card */ }
                    ),
                shape = RoundedCornerShape(34.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shadowElevation = 8.dp,
                tonalElevation = 0.dp
            ) {
                AnimatedContent(
                    targetState = mode,
                    transitionSpec = {
                        (fadeIn(tween(210)) + scaleIn(initialScale = 0.98f, animationSpec = tween(210))) togetherWith
                            (fadeOut(tween(150)) + scaleOut(targetScale = 0.98f, animationSpec = tween(150)))
                    },
                    label = "searchMaxMode"
                ) { currentMode ->
                    when (currentMode) {
                        PopupMode.CALCULATOR -> {
                            CalculatorToolView(
                                hapticsEnabled = prefs.hapticsEnabled,
                                onBack = { mode = PopupMode.SEARCH },
                                onCopied = onCopied
                            )
                        }

                        PopupMode.CALENDAR -> {
                            CalendarToolView(
                                hapticsEnabled = prefs.hapticsEnabled,
                                onBack = { mode = PopupMode.SEARCH },
                                onOpenSystemCalendar = { millis ->
                                    val uri = ContentUris.withAppendedId(
                                        CalendarContract.CONTENT_URI.buildUpon().appendPath("time").build(),
                                        millis
                                    )
                                    val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                    runCatching { context.startActivity(intent) }
                                    dismissSmoothly()
                                }
                            )
                        }

                        PopupMode.SEARCH -> {
                            // Bottom-aligned column: Search Bar NEVER shifts vertically; ONLY top area grows upward!
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.Bottom
                            ) {
                                // Single unified gentle spring container above the fixed bottom search bar
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f, fill = false)
                                        .animateContentSize(animationSpec = ExpressiveMotion.SpatialSpringSize),
                                    verticalArrangement = Arrangement.Bottom
                                ) {
                                    if (query.isBlank()) {
                                        if (emptyStateApps.isNotEmpty()) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 6.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = if (prefs.emptyStateMode == EmptyStateMode.MOST_USED) "MOST USED" else "RECENT",
                                                    style = ExpressiveType.SectionLabel,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.padding(start = 6.dp)
                                                )
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    emptyStateApps.forEach { app ->
                                                        EmptyStateAppTile(
                                                            packageName = app.packageName,
                                                            label = app.label,
                                                            modifier = Modifier.weight(1f),
                                                            onClick = {
                                                                if (prefs.hapticsEnabled) {
                                                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                                }
                                                                onLaunchResult(app)
                                                            }
                                                        )
                                                    }
                                                    repeat((4 - emptyStateApps.size).coerceAtLeast(0)) {
                                                        Spacer(modifier = Modifier.weight(1f))
                                                    }
                                                }
                                            }
                                        }
                                        if (enabledTools.isNotEmpty()) {
                                            PopupToolsRow(
                                                tools = enabledTools,
                                                showHeader = true,
                                                modifier = Modifier.padding(
                                                    start = 14.dp,
                                                    end = 14.dp,
                                                    top = if (emptyStateApps.isNotEmpty()) 2.dp else 12.dp,
                                                    bottom = 4.dp
                                                ),
                                                onToolClick = { tool ->
                                                    if (prefs.hapticsEnabled) {
                                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    }
                                                    mode = when (tool) {
                                                        BuiltInTool.CALCULATOR -> PopupMode.CALCULATOR
                                                        BuiltInTool.CALENDAR -> PopupMode.CALENDAR
                                                    }
                                                }
                                            )
                                        }
                                    } else {
                                        // 1. TOP: Quick Search Actions
                                        if (enabledActions.isNotEmpty()) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(top = 12.dp),
                                                verticalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Text(
                                                    text = "SEARCH FOR “${query.trim()}”",
                                                    style = ExpressiveType.SectionLabel,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.padding(horizontal = 20.dp)
                                                )
                                                LazyRow(
                                                    contentPadding = PaddingValues(horizontal = 14.dp),
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    items(
                                                        items = enabledActions,
                                                        key = { it.id }
                                                    ) { action ->
                                                        QuickSearchPill(
                                                            action = action,
                                                            onClick = {
                                                                if (prefs.hapticsEnabled) {
                                                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                                }
                                                                onLaunchQuickSearch(action, query)
                                                            }
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        // 2. MIDDLE: Enabled & ordered tools row
                                        if (enabledTools.isNotEmpty()) {
                                            PopupToolsRow(
                                                tools = enabledTools,
                                                showHeader = false,
                                                modifier = Modifier.padding(
                                                    start = 14.dp,
                                                    end = 14.dp,
                                                    top = 7.dp,
                                                    bottom = 6.dp
                                                ),
                                                onToolClick = { tool ->
                                                    if (prefs.hapticsEnabled) {
                                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    }
                                                    mode = when (tool) {
                                                        BuiltInTool.CALCULATOR -> PopupMode.CALCULATOR
                                                        BuiltInTool.CALENDAR -> PopupMode.CALENDAR
                                                    }
                                                }
                                            )
                                        }

                                        // 3. SEPARATELY BUNDLED RESULTS (reverseLayout = true: index 0 at bottom!):
                                        //    Bottom bundle: Apps + Shortcuts (Apps strictly prioritized first!)
                                        //    Middle bundle: Phone Settings
                                        //    Top bundle: Contacts
                                        if (!grouped.isEmpty) {
                                            LazyColumn(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .weight(1f, fill = false),
                                                reverseLayout = true,
                                                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = 6.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                // Bottom bundle: Apps + Shortcuts (closest to search bar & thumb)
                                                if (grouped.appsAndShortcuts.isNotEmpty()) {
                                                    itemsIndexed(
                                                        items = grouped.appsAndShortcuts,
                                                        key = { _, item -> item.id }
                                                    ) { index, item ->
                                                        val visualIndex = (grouped.appsAndShortcuts.size - 1) - index
                                                        val shape = segmentedShape(
                                                            index = visualIndex,
                                                            count = grouped.appsAndShortcuts.size,
                                                            outerDp = 22,
                                                            innerDp = 8
                                                        )
                                                        val appShortcuts = if (prefs.searchShortcuts && item is SearchResultItem.AppItem) {
                                                            remember(item.packageName, shortcutsVersion) {
                                                                SearchEngine.getShortcutsForPackage(item.packageName)
                                                            }
                                                        } else {
                                                            emptyList()
                                                        }
                                                        val isAppExpanded = item is SearchResultItem.AppItem && expandedApps.contains(item.packageName)
                                                        Box(
                                                            modifier = Modifier.animateItem(
                                                                fadeInSpec = tween(durationMillis = 210),
                                                                placementSpec = ExpressiveMotion.SpatialSpringOffset,
                                                                fadeOutSpec = tween(durationMillis = 150)
                                                            )
                                                        ) {
                                                            SearchResultRow(
                                                                item = item,
                                                                shape = shape,
                                                                isTopMatch = item.id == topMatchId,
                                                                darkActive = darkActive,
                                                                onTap = {
                                                                    if (prefs.hapticsEnabled) {
                                                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                                    }
                                                                    onLaunchResult(item)
                                                                },
                                                                onDial = {},
                                                                onWhatsApp = {},
                                                                appShortcuts = appShortcuts,
                                                                isExpanded = isAppExpanded,
                                                                onToggleExpand = {
                                                                    if (item is SearchResultItem.AppItem) {
                                                                        if (prefs.hapticsEnabled) {
                                                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                                        }
                                                                        expandedApps = if (isAppExpanded) {
                                                                            expandedApps - item.packageName
                                                                        } else {
                                                                            expandedApps + item.packageName
                                                                        }
                                                                    }
                                                                },
                                                                onLaunchShortcut = { sc ->
                                                                    if (prefs.hapticsEnabled) {
                                                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                                    }
                                                                    onLaunchResult(sc)
                                                                }
                                                            )
                                                        }
                                                    }
                                                }

                                                // Small visual separator between bundles
                                                if (grouped.appsAndShortcuts.isNotEmpty() && grouped.settings.isNotEmpty()) {
                                                    item(key = "gap_apps_settings") {
                                                        Spacer(modifier = Modifier.height(5.dp))
                                                    }
                                                }

                                                // Middle bundle: Phone Settings
                                                if (grouped.settings.isNotEmpty()) {
                                                    itemsIndexed(
                                                        items = grouped.settings,
                                                        key = { _, item -> item.id }
                                                    ) { index, item ->
                                                        val visualIndex = (grouped.settings.size - 1) - index
                                                        val shape = segmentedShape(
                                                            index = visualIndex,
                                                            count = grouped.settings.size,
                                                            outerDp = 22,
                                                            innerDp = 8
                                                        )
                                                        Box(
                                                            modifier = Modifier.animateItem(
                                                                fadeInSpec = tween(durationMillis = 210),
                                                                placementSpec = ExpressiveMotion.SpatialSpringOffset,
                                                                fadeOutSpec = tween(durationMillis = 150)
                                                            )
                                                        ) {
                                                            SearchResultRow(
                                                                item = item,
                                                                shape = shape,
                                                                isTopMatch = item.id == topMatchId,
                                                                darkActive = darkActive,
                                                                onTap = {
                                                                    if (prefs.hapticsEnabled) {
                                                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                                    }
                                                                    onLaunchResult(item)
                                                                },
                                                                onDial = {},
                                                                onWhatsApp = {}
                                                            )
                                                        }
                                                    }
                                                }

                                                // Small visual separator before Contacts bundle
                                                if ((grouped.appsAndShortcuts.isNotEmpty() || grouped.settings.isNotEmpty()) && grouped.contacts.isNotEmpty()) {
                                                    item(key = "gap_contacts") {
                                                        Spacer(modifier = Modifier.height(5.dp))
                                                    }
                                                }

                                                // Top bundle: Contacts (never mixed between apps!)
                                                if (grouped.contacts.isNotEmpty()) {
                                                    itemsIndexed(
                                                        items = grouped.contacts,
                                                        key = { _, item -> item.id }
                                                    ) { index, item ->
                                                        val visualIndex = (grouped.contacts.size - 1) - index
                                                        val shape = segmentedShape(
                                                            index = visualIndex,
                                                            count = grouped.contacts.size,
                                                            outerDp = 22,
                                                            innerDp = 8
                                                        )
                                                        Box(
                                                            modifier = Modifier.animateItem(
                                                                fadeInSpec = tween(durationMillis = 210),
                                                                placementSpec = ExpressiveMotion.SpatialSpringOffset,
                                                                fadeOutSpec = tween(durationMillis = 150)
                                                            )
                                                        ) {
                                                            SearchResultRow(
                                                                item = item,
                                                                shape = shape,
                                                                isTopMatch = item.id == topMatchId,
                                                                darkActive = darkActive,
                                                                onTap = {
                                                                    if (prefs.hapticsEnabled) {
                                                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                                    }
                                                                    onLaunchResult(item)
                                                                },
                                                                onDial = { num ->
                                                                    if (prefs.hapticsEnabled) {
                                                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                                    }
                                                                    onDialContact(num)
                                                                },
                                                                onWhatsApp = { num ->
                                                                    if (prefs.hapticsEnabled) {
                                                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                                    }
                                                                    onWhatsAppContact(num)
                                                                }
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                // 4. FIXED BOTTOM SEARCH BAR, perfectly concentric when empty (24dp + 10dp = 34dp!)
                                val hasUpperContent = query.isNotBlank() || emptyStateApps.isNotEmpty() || enabledTools.isNotEmpty()
                                val barTopPadding by androidx.compose.animation.core.animateDpAsState(
                                    targetValue = if (hasUpperContent) 6.dp else 10.dp,
                                    animationSpec = androidx.compose.animation.core.tween(180),
                                    label = "barTopPadding"
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 10.dp, end = 10.dp, top = barTopPadding, bottom = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Search,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Box(modifier = Modifier.weight(1f)) {
                                                androidx.compose.animation.AnimatedVisibility(
                                                    visible = query.isEmpty(),
                                                    enter = fadeIn(tween(170)),
                                                    exit = fadeOut(tween(110))
                                                ) {
                                                    Text(
                                                        text = "SearchMax",
                                                        style = ExpressiveType.BodyLarge,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                BasicTextField(
                                                    value = query,
                                                    onValueChange = { query = it },
                                                    singleLine = true,
                                                    textStyle = ExpressiveType.BodyLarge.copy(
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    ),
                                                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                                    keyboardOptions = KeyboardOptions(
                                                        imeAction = if (prefs.enterToOpen) ImeAction.Go else ImeAction.Done
                                                    ),
                                                    keyboardActions = KeyboardActions(
                                                        onGo = {
                                                            if (!prefs.enterToOpen) {
                                                                keyboardController?.hide()
                                                                return@KeyboardActions
                                                            }
                                                            val top = grouped.topMatch
                                                            if (top != null) {
                                                                if (prefs.hapticsEnabled) {
                                                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                                }
                                                                onLaunchResult(top)
                                                            } else if (query.isNotBlank() && enabledActions.isNotEmpty()) {
                                                                if (prefs.hapticsEnabled) {
                                                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                                }
                                                                onLaunchQuickSearch(enabledActions.first(), query)
                                                            }
                                                        },
                                                        onDone = {
                                                            keyboardController?.hide()
                                                        }
                                                    ),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .focusRequester(focusRequester)
                                                )
                                            }
                                            AnimatedVisibility(
                                                visible = query.isNotEmpty(),
                                                enter = fadeIn(tween(160)) + scaleIn(initialScale = 0.72f, animationSpec = tween(160)),
                                                exit = fadeOut(tween(120)) + scaleOut(targetScale = 0.72f, animationSpec = tween(120))
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Close,
                                                    contentDescription = "Clear",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier
                                                        .size(20.dp)
                                                        .clip(CircleShape)
                                                        .clickable { query = "" }
                                                )
                                            }
                                        }
                                    }

                                    Surface(
                                        onClick = {
                                            if (prefs.hapticsEnabled) {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                            onOpenSettings()
                                        },
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.Settings,
                                                contentDescription = "SearchMax Settings",
                                                tint = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.size(20.dp)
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

@Composable
private fun EmptyStateAppTile(
    packageName: String,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = ExpressiveMotion.GentlePressSpring,
        label = "emptyTileScale"
    )

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            AppIconBadge(packageName = packageName, size = 36.dp)
            Text(
                text = label,
                style = ExpressiveType.ModeChip,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun QuickSearchPill(
    action: SearchAction,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.95f else 1f,
        animationSpec = ExpressiveMotion.GentlePressSpring,
        label = "pillScale"
    )

    val icon = when (action.kind) {
        SearchActionKind.GOOGLE -> Icons.Rounded.Search
        SearchActionKind.PLAY_STORE -> Icons.Rounded.Shop
        SearchActionKind.YOUTUBE -> Icons.Rounded.PlayArrow
        SearchActionKind.BROWSER -> Icons.Rounded.Language
        SearchActionKind.CUSTOM -> Icons.Rounded.Language
    }
    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = action.label,
                style = ExpressiveType.Cta,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SearchResultRow(
    item: SearchResultItem,
    shape: RoundedCornerShape,
    isTopMatch: Boolean,
    darkActive: Boolean,
    onTap: () -> Unit,
    onDial: (String) -> Unit,
    onWhatsApp: (String) -> Unit,
    appShortcuts: List<SearchResultItem.ShortcutItem> = emptyList(),
    isExpanded: Boolean = false,
    onToggleExpand: () -> Unit = {},
    onLaunchShortcut: (SearchResultItem.ShortcutItem) -> Unit = {}
) {
    val targetRowBg = if (isTopMatch) {
        lerp(
            MaterialTheme.colorScheme.surfaceContainerHighest,
            MaterialTheme.colorScheme.primaryContainer,
            if (darkActive) 0.36f else 0.48f
        )
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val rowBg by animateColorAsState(
        targetValue = targetRowBg,
        animationSpec = tween(durationMillis = 200),
        label = "rowBgColor"
    )

    val targetBorderColor = if (isTopMatch) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.42f)
    } else {
        Color.Transparent
    }
    val borderColor by animateColorAsState(
        targetValue = targetBorderColor,
        animationSpec = tween(durationMillis = 200),
        label = "rowBorderColor"
    )

    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.978f else 1f,
        animationSpec = ExpressiveMotion.GentlePressSpring,
        label = "rowPressScale"
    )
    val chevronRotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = tween(durationMillis = 190),
        label = "shortcutChevronRot"
    )

    val waBg = if (darkActive) Color(0xFF174E31) else Color(0xFFD5F5E3)
    val waFg = if (darkActive) Color(0xFF7BE8A6) else Color(0xFF145A32)

    Surface(
        onClick = onTap,
        interactionSource = interactionSource,
        shape = shape,
        color = rowBg,
        border = if (borderColor.alpha > 0.01f) BorderStroke(1.dp, borderColor) else null,
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (item) {
                    is SearchResultItem.AppItem -> {
                        AppIconBadge(packageName = item.packageName, size = 38.dp)
                        Text(
                            text = item.label,
                            style = ExpressiveType.SearchEntryTitle,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (appShortcuts.isNotEmpty()) {
                            Surface(
                                onClick = onToggleExpand,
                                shape = CircleShape,
                                color = if (isExpanded) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHighest
                                },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = if (isExpanded) "Collapse shortcuts" else "Expand shortcuts",
                                        tint = if (isExpanded) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier
                                            .size(18.dp)
                                            .rotate(chevronRotation)
                                    )
                                }
                            }
                        }
                        TrailingIndicator(isTopMatch = isTopMatch)
                    }

                is SearchResultItem.ShortcutItem -> {
                    Box(modifier = Modifier.size(38.dp)) {
                        AppIconBadge(packageName = item.packageName, size = 38.dp)
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .align(Alignment.BottomEnd)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Shortcut,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(10.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.label,
                            style = ExpressiveType.SearchEntryTitleCompact,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = item.appLabel,
                            style = ExpressiveType.ModeChip,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                    TrailingIndicator(isTopMatch = isTopMatch)
                }

                is SearchResultItem.SettingItem -> {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(percent = 34))
                            .background(MaterialTheme.colorScheme.secondaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.title,
                            style = ExpressiveType.SearchEntryTitleCompact,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = item.subtitle,
                            style = ExpressiveType.ModeChip,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    TrailingIndicator(isTopMatch = isTopMatch)
                }

                is SearchResultItem.ContactItem -> {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.displayName,
                            style = ExpressiveType.SearchEntryTitleCompact,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = item.phoneNumber,
                            style = ExpressiveType.ModeChip,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                    Surface(
                        onClick = { onWhatsApp(item.phoneNumber) },
                        shape = CircleShape,
                        color = waBg,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                painter = painterResource(R.drawable.ic_whatsapp),
                                contentDescription = "WhatsApp",
                                tint = waFg,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                    Surface(
                        onClick = { onDial(item.phoneNumber) },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Call,
                                contentDescription = "Call",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
            }

            if (item is SearchResultItem.AppItem && appShortcuts.isNotEmpty()) {
                AnimatedVisibility(
                    visible = isExpanded,
                    enter = expandVertically(tween(190)) + fadeIn(tween(160)),
                    exit = shrinkVertically(tween(150)) + fadeOut(tween(110))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 12.dp, bottom = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                        appShortcuts.forEach { sc ->
                            Surface(
                                onClick = { onLaunchShortcut(sc) },
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.72f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primaryContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.Shortcut,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                    Text(
                                        text = sc.label,
                                        style = ExpressiveType.SearchEntryTitleCompact,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.ChevronRight,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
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

@Composable
private fun TrailingIndicator(isTopMatch: Boolean) {
    AnimatedContent(
        targetState = isTopMatch,
        transitionSpec = {
            (fadeIn(tween(180)) + scaleIn(initialScale = 0.78f, animationSpec = tween(180))) togetherWith
                (fadeOut(tween(130)) + scaleOut(targetScale = 0.78f, animationSpec = tween(130)))
        },
        label = "trailingIndicator"
    ) { top ->
        if (top) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardReturn,
                    contentDescription = "Enter to open",
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(15.dp)
                )
            }
        } else {
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun PopupToolsRow(
    tools: List<BuiltInTool>,
    showHeader: Boolean,
    modifier: Modifier = Modifier,
    onToolClick: (BuiltInTool) -> Unit
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (showHeader) {
            Text(
                text = "TOOLS",
                style = ExpressiveType.SectionLabel,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 6.dp)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            tools.forEach { tool ->
                val interactionSource = remember { MutableInteractionSource() }
                val pressed by interactionSource.collectIsPressedAsState()
                val scale by animateFloatAsState(
                    targetValue = if (pressed) 0.96f else 1f,
                    animationSpec = ExpressiveMotion.GentlePressSpring,
                    label = "toolCardScale"
                )
                val icon = when (tool) {
                    BuiltInTool.CALCULATOR -> Icons.Rounded.Calculate
                    BuiltInTool.CALENDAR -> Icons.Rounded.CalendarMonth
                }
                Surface(
                    onClick = { onToolClick(tool) },
                    interactionSource = interactionSource,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .weight(1f)
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                        }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 8.dp, end = 14.dp, top = 7.dp, bottom = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.tertiaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tool.displayName,
                                style = ExpressiveType.CardTitle,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (tools.size == 1) {
                                Text(
                                    text = tool.description,
                                    style = ExpressiveType.ModeChip,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (tools.size == 1) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer)
                                    .padding(horizontal = 9.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = tool.badge,
                                    style = ExpressiveType.ModeChip,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

