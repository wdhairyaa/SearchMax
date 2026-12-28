package com.assistantlauncher.ui.popup

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.ContextThemeWrapper
import android.view.KeyEvent
import android.view.View
import android.view.Window
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.Toast
import androidx.activity.OnBackPressedDispatcher
import androidx.activity.OnBackPressedDispatcherOwner
import androidx.activity.setViewTreeOnBackPressedDispatcherOwner
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.assistantlauncher.AssistantPopupActivity
import com.assistantlauncher.MainActivity
import com.assistantlauncher.R
import com.assistantlauncher.assistant.SearchEngine
import com.assistantlauncher.assistant.SearchResultItem
import com.assistantlauncher.data.AppPreferences
import com.assistantlauncher.data.PreferencesRepository
import com.assistantlauncher.ui.theme.AssistantLauncherTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val backgroundPrefsScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

/**
 * Records an app launch in the background after a short delay so the Recent apps
 * row never jumps or reorders right before the popup closes.
 */
fun recordAppLaunchInBackground(context: Context, packageName: String) {
    val appContext = context.applicationContext
    backgroundPrefsScope.launch {
        delay(350L)
        runCatching {
            PreferencesRepository(appContext).recordAppLaunch(packageName)
        }
    }
}

/**
 * Full owner implementation so Jetpack Compose (including BackHandler) runs
 * safely inside non-Activity overlay windows (VoiceInteractionSession and
 * TYPE_APPLICATION_OVERLAY).
 */
class OverlayLifecycleOwner(
    private val onFallbackBack: () -> Unit
) : LifecycleOwner, ViewModelStoreOwner, SavedStateRegistryOwner, OnBackPressedDispatcherOwner {

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val store = ViewModelStore()
    private val savedStateController = SavedStateRegistryController.create(this)
    private var attached = false
    private var destroyed = false

    override val lifecycle: Lifecycle
        get() = lifecycleRegistry

    override val viewModelStore: ViewModelStore
        get() = store

    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateController.savedStateRegistry

    override val onBackPressedDispatcher: OnBackPressedDispatcher = OnBackPressedDispatcher {
        onFallbackBack()
    }

    fun prepareCreated() {
        if (destroyed) return
        if (!attached) {
            attached = true
            savedStateController.performAttach()
            savedStateController.performRestore(Bundle())
        }
        if (lifecycleRegistry.currentState == Lifecycle.State.INITIALIZED) {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        }
    }

    fun moveToResumed() {
        if (destroyed) return
        prepareCreated()
        if (lifecycleRegistry.currentState == Lifecycle.State.CREATED) {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        }
        if (lifecycleRegistry.currentState == Lifecycle.State.STARTED) {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        }
    }

    fun attachToViewTree(view: View) {
        view.setViewTreeLifecycleOwner(this)
        view.setViewTreeViewModelStoreOwner(this)
        view.setViewTreeSavedStateRegistryOwner(this)
        view.setViewTreeOnBackPressedDispatcherOwner(this)
    }

    fun destroy() {
        if (destroyed) return
        destroyed = true
        runCatching {
            val state = lifecycleRegistry.currentState
            if (state.isAtLeast(Lifecycle.State.RESUMED)) {
                lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
            }
            if (state.isAtLeast(Lifecycle.State.STARTED)) {
                lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
            }
            if (state.isAtLeast(Lifecycle.State.CREATED)) {
                lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
            }
        }
        runCatching { store.clear() }
    }
}

/**
 * FrameLayout container that forwards Back key presses to Compose's
 * OnBackPressedDispatcher so BackHandler closes Calculator/Calendar first
 * and dismisses SearchMax cleanly on the next Back press.
 */
class OverlayRootContainer(
    context: Context,
    private val onBackPressed: () -> Unit
) : FrameLayout(context) {
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.keyCode == KeyEvent.KEYCODE_BACK && event.action == KeyEvent.ACTION_UP) {
            onBackPressed()
            return true
        }
        return super.dispatchKeyEvent(event)
    }
}

/**
 * Builds a Compose-powered SearchMax popup view suitable for either
 * VoiceInteractionSession or WindowManager TYPE_APPLICATION_OVERLAY.
 * Neither host pauses the underlying app, so camera calls (Instagram)
 * and fullscreen landscape videos (YouTube) keep running uninterrupted.
 */
fun buildSearchMaxOverlayView(
    context: Context,
    lifecycleOwner: OverlayLifecycleOwner,
    onApplyBlurDim: (blurRadiusDp: Int, dimPercent: Int) -> Unit,
    onDismiss: () -> Unit
): OverlayRootContainer {
    val appContext = context.applicationContext
    val themedContext = ContextThemeWrapper(context, R.style.Theme_AssistantLauncher_Popup)
    val repo = PreferencesRepository(appContext)
    val initialPrefs = PreferencesRepository.cachedSnapshot ?: AppPreferences()

    SearchEngine.warmCacheAsync(
        context = appContext,
        includeShortcuts = initialPrefs.searchShortcuts,
        includeContacts = initialPrefs.searchContacts
    )

    val container = OverlayRootContainer(
        context = themedContext,
        onBackPressed = { lifecycleOwner.onBackPressedDispatcher.onBackPressed() }
    )
    lifecycleOwner.prepareCreated()
    lifecycleOwner.attachToViewTree(container)

    val composeView = ComposeView(themedContext).apply {
        setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
        lifecycleOwner.attachToViewTree(this)
        setContent {
            var livePrefs by remember { mutableStateOf(initialPrefs) }

            LaunchedEffect(Unit) {
                repo.preferencesFlow.collect { updated ->
                    livePrefs = updated
                    onApplyBlurDim(updated.blurRadiusDp, updated.dimPercent)
                }
            }

            AssistantLauncherTheme(
                prefs = livePrefs,
                applySystemBars = false
            ) {
                SearchMaxPopupOverlay(
                    prefs = livePrefs,
                    onLaunchResult = { item ->
                        if (item is SearchResultItem.AppItem) {
                            recordAppLaunchInBackground(appContext, item.packageName)
                        }
                        val ok = SearchEngine.launchResult(appContext, item)
                        if (!ok) {
                            Toast.makeText(appContext, "Unable to open this item", Toast.LENGTH_SHORT).show()
                        }
                        onDismiss()
                    },
                    onDialContact = { number ->
                        SearchEngine.dialContact(appContext, number)
                        onDismiss()
                    },
                    onWhatsAppContact = { number ->
                        SearchEngine.whatsappContact(appContext, number)
                        onDismiss()
                    },
                    onLaunchQuickSearch = { action, query ->
                        val ok = SearchEngine.launchQuickSearch(appContext, action, query)
                        if (!ok) {
                            Toast.makeText(
                                appContext,
                                "No app available to open ${action.label}",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                        onDismiss()
                    },
                    onCopied = {
                        Toast.makeText(appContext, "Result copied", Toast.LENGTH_SHORT).show()
                    },
                    onOpenSettings = {
                        val settingsIntent = Intent(appContext, MainActivity::class.java).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                        }
                        appContext.startActivity(settingsIntent)
                        onDismiss()
                    },
                    onDismiss = onDismiss
                )
            }
        }
    }

    container.addView(
        composeView,
        FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT
        )
    )
    return container
}

/**
 * Enables sticky immersive mode in landscape so the status bar and navigation
 * gesture bar do not waste precious vertical space above the keyboard.
 */
fun applyLandscapeImmersive(window: Window) {
    runCatching {
        val isLandscape = window.context.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        if (isLandscape) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }
}

/**
 * Applies blur and dim to a Window (used by VoiceInteractionSession).
 */
fun applyOverlayWindowBlurDim(window: Window, blurRadiusDp: Int, dimPercent: Int) {
    runCatching {
        val density = window.context.resources.displayMetrics.density
        val blurPx = (blurRadiusDp * density).toInt().coerceAtLeast(0)
        val dim = (dimPercent / 100f).coerceIn(0f, 0.78f)

        window.setFormat(PixelFormat.TRANSLUCENT)
        window.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.setLayout(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT
        )
        @Suppress("DEPRECATION")
        window.setSoftInputMode(
            WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING or
                WindowManager.LayoutParams.SOFT_INPUT_STATE_UNCHANGED
        )
        window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
        val attrs = window.attributes
        attrs.dimAmount = dim
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (blurPx > 0) {
                window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                attrs.blurBehindRadius = blurPx
            } else {
                window.clearFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                attrs.blurBehindRadius = 0
            }
        }
        window.attributes = attrs
        applyLandscapeImmersive(window)
    }
}

/**
 * Singleton host for showing SearchMax inside a TYPE_APPLICATION_OVERLAY window
 * when triggered from the Floating Sidebar (or anywhere overlay permission is available).
 * Falls back cleanly to AssistantPopupActivity if overlay permission is missing
 * or if the system rejects adding the overlay view.
 */
object SearchMaxOverlayHost {
    private var activeView: View? = null
    private var activeLifecycle: OverlayLifecycleOwner? = null
    private var activeWm: WindowManager? = null
    private var activeParams: WindowManager.LayoutParams? = null
    private var lastBlurPx = -1
    private var lastDim = -1f

    fun show(context: Context) {
        val appContext = context.applicationContext
        if (!Settings.canDrawOverlays(appContext)) {
            fallbackToActivity(appContext)
            return
        }

        // Toggle cleanly if already showing
        if (activeView != null) {
            dismiss()
            return
        }

        val wm = appContext.getSystemService(WindowManager::class.java) ?: run {
            fallbackToActivity(appContext)
            return
        }

        val density = appContext.resources.displayMetrics.density
        val initial = PreferencesRepository.cachedSnapshot ?: AppPreferences()
        val initialBlurPx = (initial.blurRadiusDp * density).toInt().coerceAtLeast(0)
        val initialDim = (initial.dimPercent / 100f).coerceIn(0f, 0.78f)
        val isLandscape = context.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

        @Suppress("DEPRECATION")
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_DIM_BEHIND or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                (if (isLandscape) WindowManager.LayoutParams.FLAG_FULLSCREEN else 0),
            PixelFormat.TRANSLUCENT
        ).apply {
            // Match VoiceInteractionSession: Compose imePadding() is the single source of truth
            softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING or
                WindowManager.LayoutParams.SOFT_INPUT_STATE_UNCHANGED
            dimAmount = initialDim
            if (isLandscape) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                fitInsetsTypes = 0
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && initialBlurPx > 0) {
                flags = flags or WindowManager.LayoutParams.FLAG_BLUR_BEHIND
                blurBehindRadius = initialBlurPx
            }
        }

        lastBlurPx = initialBlurPx
        lastDim = initialDim
        activeWm = wm
        activeParams = params

        val lifecycle = OverlayLifecycleOwner(onFallbackBack = { dismiss() })
        activeLifecycle = lifecycle

        val root = runCatching {
            buildSearchMaxOverlayView(
                context = context,
                lifecycleOwner = lifecycle,
                onApplyBlurDim = { blurDp, dimPct ->
                    val p = activeParams ?: return@buildSearchMaxOverlayView
                    val v = activeView ?: return@buildSearchMaxOverlayView
                    val blurPx = (blurDp * density).toInt().coerceAtLeast(0)
                    val dim = (dimPct / 100f).coerceIn(0f, 0.78f)
                    if (blurPx == lastBlurPx && dim == lastDim) return@buildSearchMaxOverlayView
                    lastBlurPx = blurPx
                    lastDim = dim
                    p.dimAmount = dim
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        if (blurPx > 0) {
                            p.flags = p.flags or WindowManager.LayoutParams.FLAG_BLUR_BEHIND
                            p.blurBehindRadius = blurPx
                        } else {
                            p.flags = p.flags and WindowManager.LayoutParams.FLAG_BLUR_BEHIND.inv()
                            p.blurBehindRadius = 0
                        }
                    }
                    runCatching { activeWm?.updateViewLayout(v, p) }
                },
                onDismiss = { dismiss() }
            )
        }.getOrNull()

        if (root == null) {
            dismiss()
            fallbackToActivity(appContext)
            return
        }

        activeView = root
        val added = runCatching {
            wm.addView(root, params)
            if (isLandscape) {
                root.post {
                    runCatching {
                        root.windowInsetsController?.apply {
                            systemBarsBehavior =
                                WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                            hide(WindowInsets.Type.systemBars())
                        }
                    }
                }
            }
            lifecycle.moveToResumed()
            true
        }.getOrDefault(false)

        if (!added) {
            dismiss()
            fallbackToActivity(appContext)
        }
    }

    private fun fallbackToActivity(appContext: Context) {
        runCatching {
            val intent = Intent(appContext, AssistantPopupActivity::class.java).apply {
                action = AssistantPopupActivity.ACTION_SHOW_POPUP
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)
            }
            appContext.startActivity(intent)
        }
    }

    fun dismiss() {
        val view = activeView
        val wm = activeWm
        val lifecycle = activeLifecycle
        activeView = null
        activeWm = null
        activeParams = null
        activeLifecycle = null
        lastBlurPx = -1
        lastDim = -1f

        if (view != null && wm != null) {
            runCatching { wm.removeViewImmediate(view) }
        }
        lifecycle?.destroy()
    }
}
