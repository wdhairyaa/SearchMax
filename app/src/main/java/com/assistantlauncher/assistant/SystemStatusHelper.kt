package com.assistantlauncher.assistant

import android.Manifest
import android.app.AppOpsManager
import android.app.StatusBarManager
import android.app.role.RoleManager
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.PowerManager
import android.os.Process
import android.provider.Settings
import android.service.voice.VoiceInteractionService
import androidx.core.content.ContextCompat
import com.assistantlauncher.AssistantPopupActivity
import com.assistantlauncher.MainActivity
import com.assistantlauncher.R
import com.assistantlauncher.service.LauncherVoiceInteractionService
import com.assistantlauncher.service.PopupQuickSettingsTileService
import com.assistantlauncher.widget.SearchWidgetProvider
import java.util.concurrent.Executors

data class AssistantStatus(
    val isRoleHeld: Boolean,
    val isServiceActive: Boolean
) {
    val isFullyActive: Boolean get() = isServiceActive || isRoleHeld
}

object SystemStatusHelper {

    fun getAssistantStatus(context: Context): AssistantStatus {
        val pkg = context.packageName
        val roleManager = context.getSystemService(RoleManager::class.java)
        val roleHeld = runCatching {
            roleManager?.isRoleHeld(RoleManager.ROLE_ASSISTANT) == true
        }.getOrDefault(false)

        val component = ComponentName(context, LauncherVoiceInteractionService::class.java)
        val serviceActive = runCatching {
            VoiceInteractionService.isActiveService(context, component)
        }.getOrDefault(false)

        val cr = context.contentResolver
        val assistSetting = runCatching { Settings.Secure.getString(cr, "assistant") }.getOrNull().orEmpty()
        val visSetting = runCatching { Settings.Secure.getString(cr, "voice_interaction_service") }.getOrNull().orEmpty()
        val settingPointsHere = assistSetting.startsWith("$pkg/") ||
            assistSetting == pkg ||
            visSetting.startsWith("$pkg/") ||
            visSetting == pkg

        return AssistantStatus(
            isRoleHeld = roleHeld || settingPointsHere,
            isServiceActive = serviceActive
        )
    }

    fun isBatteryUnrestricted(context: Context): Boolean {
        val pm = context.getSystemService(PowerManager::class.java) ?: return true
        return pm.isIgnoringBatteryOptimizations(context.packageName)
    }

    fun hasOverlayPermission(context: Context): Boolean = Settings.canDrawOverlays(context)

    fun hasContactsPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED

    fun hasUsageStatsPermission(context: Context): Boolean {
        val appOps = context.getSystemService(AppOpsManager::class.java) ?: return false
        val mode = runCatching {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        }.getOrDefault(AppOpsManager.MODE_IGNORED)
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun openDefaultAssistantSettings(context: Context): Boolean = startFirstWorking(
        context,
        listOf(
            Intent(Settings.ACTION_VOICE_INPUT_SETTINGS),
            Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS),
            Intent(Settings.ACTION_SETTINGS)
        )
    )

    fun openBatteryOptimizationSettings(context: Context, onMessage: (String) -> Unit) {
        val alreadyUnrestricted = isBatteryUnrestricted(context)
        val intents = buildList {
            if (!alreadyUnrestricted) {
                add(
                    Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                        data = Uri.parse("package:${context.packageName}")
                    }
                )
            }
            add(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
            add(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.parse("package:${context.packageName}")
                }
            )
        }
        if (!startFirstWorking(context, intents)) {
            onMessage("Could not open Battery optimization settings")
        }
    }

    fun openOverlayPermissionSettings(context: Context, onMessage: (String) -> Unit) {
        val ok = startFirstWorking(
            context,
            listOf(
                Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION).apply {
                    data = Uri.parse("package:${context.packageName}")
                },
                Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION),
                Intent(Settings.ACTION_SETTINGS)
            )
        )
        if (!ok) onMessage("Could not open Overlay settings")
    }

    fun openUsageAccessSettings(context: Context, onMessage: (String) -> Unit) {
        val ok = startFirstWorking(
            context,
            listOf(
                Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
                    data = Uri.parse("package:${context.packageName}")
                },
                Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS),
                Intent(Settings.ACTION_SETTINGS)
            )
        )
        if (!ok) onMessage("Could not open Usage Access settings")
    }

    fun requestAddQuickSettingsTile(context: Context, onMessage: (String) -> Unit) {
        val sbm = context.getSystemService(StatusBarManager::class.java)
        if (sbm == null) {
            onMessage("Quick Settings manager unavailable on this device")
            return
        }
        val component = ComponentName(context, PopupQuickSettingsTileService::class.java)
        val icon = Icon.createWithResource(context, R.drawable.ic_search_max)
        sbm.requestAddTileService(
            component,
            context.getString(R.string.tile_label),
            icon,
            Executors.newSingleThreadExecutor()
        ) { result ->
            val msg = when (result) {
                StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED ->
                    "Quick Settings tile added"
                StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED ->
                    "Quick Settings tile is already in your shade"
                StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_NOT_ADDED ->
                    "Tile request dismissed"
                else -> "Could not add Quick Settings tile"
            }
            onMessage(msg)
        }
    }

    fun requestPinHomeShortcut(context: Context, onMessage: (String) -> Unit) {
        val sm = context.getSystemService(ShortcutManager::class.java)
        if (sm == null || !sm.isRequestPinShortcutSupported) {
            onMessage("Your home launcher doesn't support pinning shortcuts")
            return
        }
        val launchIntent = Intent(context, AssistantPopupActivity::class.java).apply {
            action = AssistantPopupActivity.ACTION_SHOW_POPUP
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val shortcut = ShortcutInfo.Builder(context, "searchmax_popup_shortcut")
            .setShortLabel(context.getString(R.string.shortcut_short_label))
            .setLongLabel(context.getString(R.string.shortcut_long_label))
            .setIcon(Icon.createWithResource(context, R.mipmap.ic_launcher))
            .setIntent(launchIntent)
            .build()

        val requested = sm.requestPinShortcut(shortcut, null)
        onMessage(
            if (requested) "Shortcut request sent to your launcher"
            else "Could not request home screen shortcut"
        )
    }

    fun requestPinSearchWidget(context: Context, onMessage: (String) -> Unit) {
        val awm = AppWidgetManager.getInstance(context)
        if (awm == null || !awm.isRequestPinAppWidgetSupported) {
            onMessage("Long-press your home screen → Widgets → SearchMax")
            return
        }
        val provider = ComponentName(context, SearchWidgetProvider::class.java)
        val requested = runCatching { awm.requestPinAppWidget(provider, null, null) }.getOrDefault(false)
        onMessage(
            if (requested) "Widget request sent — resize from 2×1 to 5×1!"
            else "Long-press your home screen → Widgets → SearchMax"
        )
    }

    /**
     * Registers a dynamic long-press launcher shortcut so Settings is always accessible
     * even when the app icon launches straight into search.
     */
    fun publishAppShortcuts(context: Context) {
        val sm = context.getSystemService(ShortcutManager::class.java) ?: return
        runCatching {
            val settingsIntent = Intent(context, MainActivity::class.java).apply {
                action = "com.searchmax.action.OPEN_SETTINGS"
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
            val settingsShortcut = ShortcutInfo.Builder(context, "searchmax_settings")
                .setShortLabel(context.getString(R.string.settings_shortcut_short))
                .setLongLabel(context.getString(R.string.settings_shortcut_long))
                .setIcon(Icon.createWithResource(context, R.drawable.ic_search_max))
                .setIntent(settingsIntent)
                .build()
            sm.dynamicShortcuts = listOf(settingsShortcut)
        }
    }

    private fun startFirstWorking(context: Context, intents: List<Intent>): Boolean {
        for (intent in intents) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val ok = runCatching {
                context.startActivity(intent)
                true
            }.getOrDefault(false)
            if (ok) return true
        }
        return false
    }
}
