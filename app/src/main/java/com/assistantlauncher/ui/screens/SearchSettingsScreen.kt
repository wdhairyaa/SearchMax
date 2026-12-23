package com.assistantlauncher.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Shortcut
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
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
import com.assistantlauncher.assistant.SearchEngine
import com.assistantlauncher.assistant.SystemStatusHelper
import com.assistantlauncher.data.AppPreferences
import com.assistantlauncher.data.BuiltInTool
import com.assistantlauncher.data.EmptyStateMode
import com.assistantlauncher.data.SearchAction
import com.assistantlauncher.data.SearchActionKind
import com.assistantlauncher.data.ToolPref
import com.assistantlauncher.ui.theme.ExpressiveType
import com.assistantlauncher.ui.theme.segmentedShape
import java.util.UUID
import kotlin.math.roundToInt

@Composable
fun SearchSettingsScreen(
    prefs: AppPreferences,
    hasContactsPermission: Boolean,
    hasUsageStatsPermission: Boolean,
    contentPadding: PaddingValues,
    onPreviewPopup: () -> Unit,
    onEmptyStateModeChange: (EmptyStateMode) -> Unit,
    onSearchShortcutsChange: (Boolean) -> Unit,
    onSearchSettingsChange: (Boolean) -> Unit,
    onSearchContactsToggle: (Boolean) -> Unit,
    onSearchPackageNamesChange: (Boolean) -> Unit,
    onMaxAppResultsChange: (Int) -> Unit,
    onMaxContactResultsChange: (Int) -> Unit,
    onEnterToOpenChange: (Boolean) -> Unit,
    onUpdateTools: (List<ToolPref>) -> Unit,
    onUpdateSearchActions: (List<SearchAction>) -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val shortcutsStatus by SearchEngine.shortcutsStatus.collectAsState()

    var showAddActionDialog by remember { mutableStateOf(false) }

    var draggingIndex by remember { mutableIntStateOf(-1) }
    var dragAccumulatedY by remember { mutableFloatStateOf(0f) }
    var draggingToolIndex by remember { mutableIntStateOf(-1) }
    var dragToolAccumulatedY by remember { mutableFloatStateOf(0f) }
    val rowSwapStepPx = with(density) { 64.dp.toPx() }

    if (showAddActionDialog) {
        AddCustomSearchDialog(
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
                        text = "Search",
                        style = ExpressiveType.ScreenTitle,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Scope, limits, empty state & tools",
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
                    Text(text = "Open search", style = ExpressiveType.Cta)
                }
            }
        }

        // 1. Offline Search Scope
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "SEARCH SCOPE (OFFLINE)",
                    style = ExpressiveType.SectionLabel,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    ScopeRow(
                        icon = Icons.Rounded.Apps,
                        title = "Apps",
                        subtitle = "Always on, cached in RAM",
                        checked = true,
                        locked = true,
                        shape = segmentedShape(0, 5),
                        onCheckedChange = {}
                    )
                    ScopeRow(
                        icon = Icons.AutoMirrored.Rounded.Shortcut,
                        title = "App shortcuts",
                        subtitle = shortcutsStatus,
                        checked = prefs.searchShortcuts,
                        locked = false,
                        shape = segmentedShape(1, 5),
                        onCheckedChange = onSearchShortcutsChange
                    )
                    ScopeRow(
                        icon = Icons.Rounded.Tune,
                        title = "Phone settings",
                        subtitle = "Wi-Fi, Bluetooth, Display, Battery & more",
                        checked = prefs.searchSettings,
                        locked = false,
                        shape = segmentedShape(2, 5),
                        onCheckedChange = onSearchSettingsChange
                    )
                    ScopeRow(
                        icon = Icons.Rounded.Person,
                        title = "Contacts",
                        subtitle = if (hasContactsPermission) {
                            "RAM index with WhatsApp & Call"
                        } else {
                            "Tap to allow Contacts access"
                        },
                        checked = prefs.searchContacts && hasContactsPermission,
                        locked = false,
                        shape = segmentedShape(3, 5),
                        onCheckedChange = onSearchContactsToggle
                    )
                    ScopeRow(
                        icon = Icons.Rounded.Code,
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

        // 2. Result Limits & Enter-to-open Behavior
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "RESULTS & BEHAVIOR",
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
                                Text(
                                    text = "Apps (+ shortcuts) per search",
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
                                style = ExpressiveType.ModeChip,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Slider(
                                value = prefs.maxAppResults.toFloat(),
                                onValueChange = { onMaxAppResultsChange(it.roundToInt()) },
                                valueRange = 2f..10f,
                                steps = 7
                            )
                        }

                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Contacts per search",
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

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Enter to open top result",
                                    style = ExpressiveType.CardTitle,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Highlights #1 match opened by Enter",
                                    style = ExpressiveType.Body,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = prefs.enterToOpen,
                                onCheckedChange = onEnterToOpenChange
                            )
                        }
                    }
                }
            }
        }

        // 3. Empty State (3 choices)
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
                        val cardColor by androidx.compose.animation.animateColorAsState(
                            targetValue = if (selected) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            animationSpec = androidx.compose.animation.core.tween(160),
                            label = "emptyModeColor"
                        )
                        Surface(
                            onClick = { onEmptyStateModeChange(mode) },
                            shape = segmentedShape(idx, EmptyStateMode.entries.size),
                            color = cardColor,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                RadioButton(
                                    selected = selected,
                                    onClick = { onEmptyStateModeChange(mode) }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = mode.label,
                                        style = ExpressiveType.RowTitle,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = mode.description,
                                        style = ExpressiveType.Body,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    androidx.compose.animation.AnimatedVisibility(
                        visible = prefs.emptyStateMode == EmptyStateMode.MOST_USED && !hasUsageStatsPermission,
                        enter = com.assistantlauncher.ui.theme.ExpressiveMotion.sectionEnter(),
                        exit = com.assistantlauncher.ui.theme.ExpressiveMotion.sectionExit()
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
                                    Text(
                                        text = "Grant Usage Access (optional)",
                                        style = ExpressiveType.CardTitle,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                    Text(
                                        text = "Shows system-wide top 4 apps",
                                        style = ExpressiveType.ModeChip,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f)
                                    )
                                }
                                Text(
                                    text = "Open",
                                    style = ExpressiveType.Cta,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.padding(start = 10.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4. Quick Search Actions (drag-reorder + toggle + add custom)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "QUICK SEARCH ACTIONS",
                        style = ExpressiveType.SectionLabel,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Surface(
                        onClick = { showAddActionDialog = true },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Add custom",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Add custom",
                                style = ExpressiveType.ModeChip,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }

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

                        Surface(
                            shape = if (isDragging) RoundedCornerShape(24.dp) else segmentedShape(index, actions.size),
                            color = if (isDragging) {
                                MaterialTheme.colorScheme.surfaceContainerHighest
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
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
                                                    if (prefs.hapticsEnabled) {
                                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    }
                                                },
                                                onDragEnd = {
                                                    draggingIndex = -1
                                                    dragAccumulatedY = 0f
                                                },
                                                onDragCancel = {
                                                    draggingIndex = -1
                                                    dragAccumulatedY = 0f
                                                },
                                                onDrag = { change, dragAmount ->
                                                    change.consume()
                                                    dragAccumulatedY += dragAmount.y
                                                    val cur = draggingIndex
                                                    if (cur != -1) {
                                                        if (dragAccumulatedY > rowSwapStepPx && cur < actions.lastIndex) {
                                                            val mutable = actions.toMutableList()
                                                            val moved = mutable.removeAt(cur)
                                                            mutable.add(cur + 1, moved)
                                                            onUpdateSearchActions(mutable)
                                                            draggingIndex = cur + 1
                                                            dragAccumulatedY -= rowSwapStepPx
                                                        } else if (dragAccumulatedY < -rowSwapStepPx && cur > 0) {
                                                            val mutable = actions.toMutableList()
                                                            val moved = mutable.removeAt(cur)
                                                            mutable.add(cur - 1, moved)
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
                                    Icon(
                                        imageVector = Icons.Rounded.DragHandle,
                                        contentDescription = "Drag to reorder",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(percent = 34))
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = action.label,
                                        style = ExpressiveType.CardTitle,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (!action.isBuiltIn) {
                                        Text(
                                            text = action.urlTemplate,
                                            style = ExpressiveType.ModeChip,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                if (!action.isBuiltIn) {
                                    IconButton(
                                        onClick = {
                                            onUpdateSearchActions(actions.filterNot { it.id == action.id })
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Remove",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }

                                Switch(
                                    checked = action.enabled,
                                    onCheckedChange = { enabled ->
                                        onUpdateSearchActions(
                                            actions.map {
                                                if (it.id == action.id) it.copy(enabled = enabled) else it
                                            }
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // 5. Tools (drag-reorder + toggle, shown in blank state & while searching)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(modifier = Modifier.padding(horizontal = 8.dp)) {
                    Text(
                        text = "TOOLS",
                        style = ExpressiveType.SectionLabel,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Shown when empty and while searching",
                        style = ExpressiveType.ModeChip,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    val toolList = prefs.tools
                    toolList.forEachIndexed { index, toolPref ->
                        val isDragging = draggingToolIndex == index
                        val toolIcon = when (toolPref.tool) {
                            BuiltInTool.CALCULATOR -> Icons.Rounded.Calculate
                            BuiltInTool.CALENDAR -> Icons.Rounded.CalendarMonth
                        }

                        Surface(
                            shape = if (isDragging) RoundedCornerShape(24.dp) else segmentedShape(index, toolList.size),
                            color = if (isDragging) {
                                MaterialTheme.colorScheme.surfaceContainerHighest
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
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
                                                    if (prefs.hapticsEnabled) {
                                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    }
                                                },
                                                onDragEnd = {
                                                    draggingToolIndex = -1
                                                    dragToolAccumulatedY = 0f
                                                },
                                                onDragCancel = {
                                                    draggingToolIndex = -1
                                                    dragToolAccumulatedY = 0f
                                                },
                                                onDrag = { change, dragAmount ->
                                                    change.consume()
                                                    dragToolAccumulatedY += dragAmount.y
                                                    val cur = draggingToolIndex
                                                    if (cur != -1) {
                                                        if (dragToolAccumulatedY > rowSwapStepPx && cur < toolList.lastIndex) {
                                                            val mutable = toolList.toMutableList()
                                                            val moved = mutable.removeAt(cur)
                                                            mutable.add(cur + 1, moved)
                                                            onUpdateTools(mutable)
                                                            draggingToolIndex = cur + 1
                                                            dragToolAccumulatedY -= rowSwapStepPx
                                                        } else if (dragToolAccumulatedY < -rowSwapStepPx && cur > 0) {
                                                            val mutable = toolList.toMutableList()
                                                            val moved = mutable.removeAt(cur)
                                                            mutable.add(cur - 1, moved)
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
                                    Icon(
                                        imageVector = Icons.Rounded.DragHandle,
                                        contentDescription = "Drag to reorder",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(percent = 34))
                                        .background(MaterialTheme.colorScheme.tertiaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = toolIcon,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = toolPref.tool.displayName,
                                        style = ExpressiveType.CardTitle,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = toolPref.tool.description,
                                        style = ExpressiveType.ModeChip,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Switch(
                                    checked = toolPref.enabled,
                                    onCheckedChange = { enabled ->
                                        onUpdateTools(
                                            toolList.map {
                                                if (it.tool == toolPref.tool) it.copy(enabled = enabled) else it
                                            }
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScopeRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    locked: Boolean,
    shape: RoundedCornerShape,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        onClick = { if (!locked) onCheckedChange(!checked) },
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(percent = 34))
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = ExpressiveType.RowTitle,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = ExpressiveType.Body,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (locked) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Always on",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(16.dp)
                    )
                }
            } else {
                Switch(checked = checked, onCheckedChange = onCheckedChange)
            }
        }
    }
}

@Composable
private fun AddCustomSearchDialog(
    onDismiss: () -> Unit,
    onAdd: (String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("https://en.wikipedia.org/wiki/Special:Search?search={query}") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = "Add custom search", style = ExpressiveType.PopupHeader)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Use {query} where your search text should go.",
                    style = ExpressiveType.Body,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name (e.g. Wikipedia)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("URL template") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onAdd(name, url) },
                enabled = name.isNotBlank() && url.isNotBlank(),
                shape = CircleShape
            ) {
                Text("Add", style = ExpressiveType.Cta)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", style = ExpressiveType.Cta)
            }
        }
    )
}
