package com.assistantlauncher

import android.Manifest
import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.assistantlauncher.assistant.AssistantStatus
import com.assistantlauncher.assistant.SearchEngine
import com.assistantlauncher.assistant.SystemStatusHelper
import com.assistantlauncher.data.AppPreferences
import com.assistantlauncher.data.PreferencesRepository
import com.assistantlauncher.service.EdgeHandleService
import com.assistantlauncher.ui.screens.SearchSettingsScreen
import com.assistantlauncher.ui.screens.TriggersScreen
import com.assistantlauncher.ui.screens.WelcomeScreen
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import com.assistantlauncher.ui.theme.AssistantLauncherTheme
import com.assistantlauncher.ui.theme.ExpressiveType
import com.assistantlauncher.ui.theme.RefreshRateHelper
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private lateinit var repo: PreferencesRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        repo = PreferencesRepository(applicationContext)
        SystemStatusHelper.publishAppShortcuts(this)
        enableEdgeToEdge()
        RefreshRateHelper.applyHighestRefreshRate(this)

        setContent {
            val prefs by repo.preferencesFlow.collectAsState(initial = null)
            val currentPrefs = prefs ?: return@setContent

            AssistantLauncherTheme(prefs = currentPrefs) {
                AnimatedContent(
                    targetState = currentPrefs.hasCompletedWelcome,
                    transitionSpec = {
                        (fadeIn(tween(240)) + scaleIn(initialScale = 0.97f, animationSpec = tween(240))) togetherWith
                            fadeOut(tween(150))
                    },
                    label = "welcomeTransition"
                ) { completed ->
                    if (!completed) {
                        val scope = rememberCoroutineScope()
                        WelcomeScreen(
                            onGetStarted = {
                                scope.launch { repo.setWelcomeCompleted() }
                            }
                        )
                    } else {
                        SearchMaxShell(
                            prefs = currentPrefs,
                            repo = repo,
                            onLaunchPopup = {
                                val intent = Intent(this@MainActivity, AssistantPopupActivity::class.java).apply {
                                    action = AssistantPopupActivity.ACTION_SHOW_POPUP
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)
                                }
                                startActivity(intent)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchMaxShell(
    prefs: AppPreferences,
    repo: PreferencesRepository,
    onLaunchPopup: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

    // Default to Triggers & Look (index 1) first after Welcome so users wire up triggers right away
    var selectedTab by rememberSaveable { mutableIntStateOf(1) }

    var assistantStatus by remember { mutableStateOf(SystemStatusHelper.getAssistantStatus(context)) }
    var isBatteryUnrestricted by remember { mutableStateOf(SystemStatusHelper.isBatteryUnrestricted(context)) }
    var hasOverlayPermission by remember { mutableStateOf(SystemStatusHelper.hasOverlayPermission(context)) }
    var hasContactsPermission by remember { mutableStateOf(SystemStatusHelper.hasContactsPermission(context)) }
    var hasUsageStatsPermission by remember { mutableStateOf(SystemStatusHelper.hasUsageStatsPermission(context)) }

    val contactsPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasContactsPermission = granted
        if (granted) {
            scope.launch { repo.setSearchContacts(true) }
            SearchEngine.refreshContactsAsync(context)
        } else {
            scope.launch { snackbarHostState.showSnackbar("Contacts permission denied") }
        }
    }

    val fontPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val importedName = com.assistantlauncher.ui.theme.FontManager.importCustomFont(context, uri)
            if (importedName != null) {
                scope.launch {
                    repo.setCustomFont(importedName, selectNow = true)
                    snackbarHostState.showSnackbar("Imported font: $importedName")
                }
            } else {
                scope.launch { snackbarHostState.showSnackbar("Invalid font file. Pick a .TTF or .OTF") }
            }
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                assistantStatus = SystemStatusHelper.getAssistantStatus(context)
                isBatteryUnrestricted = SystemStatusHelper.isBatteryUnrestricted(context)
                hasOverlayPermission = SystemStatusHelper.hasOverlayPermission(context)
                hasContactsPermission = SystemStatusHelper.hasContactsPermission(context)
                hasUsageStatsPermission = SystemStatusHelper.hasUsageStatsPermission(context)
                if (prefs.searchShortcuts) {
                    SearchEngine.refreshShortcutsAsync(context)
                }
                if (prefs.edgeHandleEnabled && hasOverlayPermission) {
                    EdgeHandleService.sync(context, true)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val showMsg: (String) -> Unit = { message ->
        scope.launch { snackbarHostState.showSnackbar(message) }
    }

    val tabs = listOf(
        Triple(0, "Search", Icons.Rounded.Search),
        Triple(1, "Settings", Icons.Rounded.Tune)
    )

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            if (!isLandscape) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    tonalElevation = 0.dp
                ) {
                    tabs.forEach { (idx, label, icon) ->
                        val active = selectedTab == idx
                        NavigationBarItem(
                            selected = active,
                            onClick = { selectedTab = idx },
                            icon = { Icon(icon, contentDescription = label) },
                            label = {
                                Text(
                                    text = label,
                                    style = if (active) ExpressiveType.NavLabelActive else ExpressiveType.NavLabel
                                )
                            }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        val contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = innerPadding.calculateTopPadding() + 12.dp,
            bottom = innerPadding.calculateBottomPadding() + 16.dp
        )

        if (isLandscape) {
            Row(modifier = Modifier.fillMaxSize()) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.padding(top = innerPadding.calculateTopPadding())
                ) {
                    Spacer(modifier = Modifier.weight(1f))
                    tabs.forEach { (idx, label, icon) ->
                        val active = selectedTab == idx
                        NavigationRailItem(
                            selected = active,
                            onClick = { selectedTab = idx },
                            icon = { Icon(icon, contentDescription = label) },
                            label = {
                                Text(
                                    text = label,
                                    style = if (active) ExpressiveType.NavLabelActive else ExpressiveType.NavLabel
                                )
                            }
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    Spacer(modifier = Modifier.weight(1f))
                }
                TabContent(
                    selectedTab = selectedTab,
                    prefs = prefs,
                    repo = repo,
                    assistantStatus = assistantStatus,
                    isBatteryUnrestricted = isBatteryUnrestricted,
                    hasOverlayPermission = hasOverlayPermission,
                    hasContactsPermission = hasContactsPermission,
                    hasUsageStatsPermission = hasUsageStatsPermission,
                    contentPadding = contentPadding,
                    onLaunchPopup = onLaunchPopup,
                    onRequestContacts = { contactsPermLauncher.launch(Manifest.permission.READ_CONTACTS) },
                    onImportCustomFont = { fontPickerLauncher.launch(arrayOf("*/*")) },
                    onMessage = showMsg
                )
            }
        } else {
            TabContent(
                selectedTab = selectedTab,
                prefs = prefs,
                repo = repo,
                assistantStatus = assistantStatus,
                isBatteryUnrestricted = isBatteryUnrestricted,
                hasOverlayPermission = hasOverlayPermission,
                hasContactsPermission = hasContactsPermission,
                hasUsageStatsPermission = hasUsageStatsPermission,
                contentPadding = contentPadding,
                onLaunchPopup = onLaunchPopup,
                onRequestContacts = { contactsPermLauncher.launch(Manifest.permission.READ_CONTACTS) },
                onImportCustomFont = { fontPickerLauncher.launch(arrayOf("*/*")) },
                onMessage = showMsg
            )
        }
    }
}

@Composable
private fun TabContent(
    selectedTab: Int,
    prefs: AppPreferences,
    repo: PreferencesRepository,
    assistantStatus: AssistantStatus,
    isBatteryUnrestricted: Boolean,
    hasOverlayPermission: Boolean,
    hasContactsPermission: Boolean,
    hasUsageStatsPermission: Boolean,
    contentPadding: PaddingValues,
    onLaunchPopup: () -> Unit,
    onRequestContacts: () -> Unit,
    onImportCustomFont: () -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    AnimatedContent(
        targetState = selectedTab,
        transitionSpec = {
            fadeIn(tween(170)) togetherWith fadeOut(tween(110))
        },
        label = "mainTabTransition"
    ) { tab ->
        if (tab == 0) {
            SearchSettingsScreen(
                prefs = prefs,
                hasContactsPermission = hasContactsPermission,
                hasUsageStatsPermission = hasUsageStatsPermission,
                contentPadding = contentPadding,
                onPreviewPopup = onLaunchPopup,
                onEmptyStateModeChange = { mode -> scope.launch { repo.setEmptyStateMode(mode) } },
                onSearchShortcutsChange = { enabled ->
                    scope.launch { repo.setSearchShortcuts(enabled) }
                    if (enabled) SearchEngine.warmCacheAsync(context, includeShortcuts = true, includeContacts = prefs.searchContacts)
                },
                onSearchSettingsChange = { enabled -> scope.launch { repo.setSearchSettings(enabled) } },
                onSearchContactsToggle = { enabled ->
                    if (enabled && !hasContactsPermission) {
                        onRequestContacts()
                    } else {
                        scope.launch { repo.setSearchContacts(enabled) }
                        if (enabled) SearchEngine.refreshContactsAsync(context)
                    }
                },
                onSearchPackageNamesChange = { enabled -> scope.launch { repo.setSearchPackageNames(enabled) } },
                onMaxAppResultsChange = { count -> scope.launch { repo.setMaxAppResults(count) } },
                onMaxContactResultsChange = { count -> scope.launch { repo.setMaxContactResults(count) } },
                onEnterToOpenChange = { enabled -> scope.launch { repo.setEnterToOpen(enabled) } },
                onUpdateTools = { tools -> scope.launch { repo.setTools(tools) } },
                onUpdateSearchActions = { actions -> scope.launch { repo.setSearchActions(actions) } },
                onMessage = onMessage
            )
        } else {
            TriggersScreen(
                prefs = prefs,
                assistantStatus = assistantStatus,
                isBatteryUnrestricted = isBatteryUnrestricted,
                hasOverlayPermission = hasOverlayPermission,
                contentPadding = contentPadding,
                onPreviewPopup = onLaunchPopup,
                onMessage = onMessage,
                onDirectToSearchChange = { enabled -> scope.launch { repo.setDirectToSearchIcon(enabled) } },
                onEdgeEnabledChange = { enabled ->
                    scope.launch {
                        repo.updateEdgeHandleConfig(enabled = enabled)
                        EdgeHandleService.sync(context, enabled)
                    }
                },
                onEdgeSideChange = { side ->
                    scope.launch {
                        repo.updateEdgeHandleConfig(side = side)
                        EdgeHandleService.sync(context, prefs.edgeHandleEnabled)
                    }
                },
                onEdgePosChange = { pos ->
                    scope.launch {
                        repo.updateEdgeHandleConfig(positionPercent = pos)
                        EdgeHandleService.sync(context, prefs.edgeHandleEnabled)
                    }
                },
                onEdgeHeightChange = { heightDp ->
                    scope.launch {
                        repo.updateEdgeHandleConfig(heightDp = heightDp)
                        EdgeHandleService.sync(context, prefs.edgeHandleEnabled)
                    }
                },
                onEdgeThicknessChange = { thicknessDp ->
                    scope.launch {
                        repo.updateEdgeHandleConfig(thicknessDp = thicknessDp)
                        EdgeHandleService.sync(context, prefs.edgeHandleEnabled)
                    }
                },
                onEdgeOpacityChange = { opacityPct ->
                    scope.launch {
                        repo.updateEdgeHandleConfig(opacityPercent = opacityPct)
                        EdgeHandleService.sync(context, prefs.edgeHandleEnabled)
                    }
                },
                onEdgeMarginChange = { marginDp ->
                    scope.launch {
                        repo.updateEdgeHandleConfig(marginDp = marginDp)
                        EdgeHandleService.sync(context, prefs.edgeHandleEnabled)
                    }
                },
                onEdgeAmoledChange = { enabled ->
                    scope.launch {
                        repo.updateEdgeHandleConfig(amoledProtection = enabled)
                        EdgeHandleService.sync(context, prefs.edgeHandleEnabled)
                    }
                },
                onEdgeFadeMinutesChange = { mins ->
                    scope.launch {
                        repo.updateEdgeHandleConfig(fadeMinutes = mins)
                        EdgeHandleService.sync(context, prefs.edgeHandleEnabled)
                    }
                },
                onAppFontChange = { font ->
                    scope.launch { repo.setAppFont(font) }
                },
                onImportCustomFont = onImportCustomFont,
                onClearCustomFont = {
                    com.assistantlauncher.ui.theme.FontManager.clearCustomFont(context)
                    scope.launch {
                        repo.setCustomFont("", selectNow = false)
                        if (prefs.appFont == com.assistantlauncher.data.AppFont.CUSTOM) {
                            repo.setAppFont(com.assistantlauncher.data.AppFont.GOOGLE_SANS_FLEX)
                        }
                        onMessage("Removed custom font")
                    }
                },
                onLandscapeSideChange = { side -> scope.launch { repo.setLandscapeSide(side) } },
                onBlurChange = { dp -> scope.launch { repo.setBlurRadius(dp) } },
                onDimChange = { pct -> scope.launch { repo.setDimPercent(pct) } },
                onHapticsChange = { enabled -> scope.launch { repo.setHapticsEnabled(enabled) } },
                onThemeModeChange = { mode -> scope.launch { repo.setThemeMode(mode) } },
                onUseStaticColorsChange = { enabled -> scope.launch { repo.setUseStaticColors(enabled) } },
                onStaticPaletteChange = { palette -> scope.launch { repo.setStaticPalette(palette) } },
                onAmoledChange = { enabled -> scope.launch { repo.setAmoledTheme(enabled) } }
            )
        }
    }
}
