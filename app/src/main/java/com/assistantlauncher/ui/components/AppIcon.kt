package com.assistantlauncher.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.assistantlauncher.assistant.IconCache
import com.assistantlauncher.data.BuiltInTool

@Composable
fun AppIconBadge(
    packageName: String,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    val builtIn = BuiltInTool.entries.firstOrNull { it.packageId == packageName }
    val squircle = RoundedCornerShape(percent = 34)

    if (builtIn != null) {
        val icon = when (builtIn) {
            BuiltInTool.CALCULATOR -> Icons.Rounded.Calculate
            BuiltInTool.CALENDAR -> Icons.Rounded.CalendarMonth
        }
        Box(
            modifier = modifier
                .size(size)
                .clip(squircle)
                .background(MaterialTheme.colorScheme.tertiaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = builtIn.displayName,
                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.size(size * 0.56f)
            )
        }
        return
    }

    val context = LocalContext.current
    val imageBitmap = remember(packageName) {
        IconCache.get(packageName) ?: IconCache.getOrLoad(context, packageName)
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(squircle)
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center
    ) {
        if (imageBitmap != null) {
            Image(
                bitmap = imageBitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(size)
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(size * 0.52f)
            )
        }
    }
}
