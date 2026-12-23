package com.assistantlauncher.ui.theme

import android.app.Activity
import android.os.Build
import android.view.Display

/**
 * Selects the highest refresh-rate display mode matching the current resolution
 * (e.g., 120Hz, 90Hz, 144Hz, or 60Hz) so SearchMax renders silky-smooth on every screen.
 * Safe on LTPO panels: sets preferred max mode without forcing fixed non-adaptive drain.
 */
object RefreshRateHelper {
    fun applyHighestRefreshRate(activity: Activity) {
        val currentDisplay: Display = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) activity.display
            else @Suppress("DEPRECATION") activity.windowManager.defaultDisplay
        }.getOrNull() ?: return

        val currentMode = currentDisplay.mode ?: return
        val matchingModes = currentDisplay.supportedModes.filter { mode ->
            mode.physicalWidth == currentMode.physicalWidth &&
                mode.physicalHeight == currentMode.physicalHeight
        }
        val bestMode = matchingModes.maxByOrNull { it.refreshRate } ?: return

        val attrs = activity.window.attributes
        if (attrs.preferredDisplayModeId != bestMode.modeId || attrs.preferredRefreshRate != bestMode.refreshRate) {
            attrs.preferredDisplayModeId = bestMode.modeId
            attrs.preferredRefreshRate = bestMode.refreshRate
            activity.window.attributes = attrs
        }
    }
}
