package com.assistantlauncher.ui.theme

import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.assistantlauncher.R
import com.assistantlauncher.data.AppFont
import java.io.File

data class FontFamilyPack(
    val display: FontFamily,
    val title: FontFamily,
    val label: FontFamily,
    val body: FontFamily,
    val searchEntry: FontFamily
)

/**
 * Manages bundled variable TTF fonts (varying weights via FontVariation.weight)
 * and user-imported custom TTF/OTF fonts copied privately into filesDir.
 */
object FontManager {
    private const val CUSTOM_FONT_FILENAME = "custom_font.ttf"
    private val packCache = HashMap<String, FontFamilyPack>()

    fun customFontFile(context: Context): File = File(context.filesDir, CUSTOM_FONT_FILENAME)

    fun hasCustomFont(context: Context): Boolean {
        val f = customFontFile(context)
        return f.exists() && f.length() > 1024L
    }

    /**
     * Copies a user-picked .ttf / .otf Uri into app storage and verifies Android can parse it.
     * Returns the display name on success, or null if the file is not a valid font.
     */
    fun importCustomFont(context: Context, uri: Uri): String? {
        val tmp = File(context.filesDir, "custom_font_tmp.ttf")
        return runCatching {
            val bytesCopied = context.contentResolver.openInputStream(uri)?.use { input ->
                tmp.outputStream().use { output -> input.copyTo(output) }
            } ?: return null

            if (bytesCopied < 1024L) {
                tmp.delete()
                return null
            }

            // Validate that Android's font parser accepts it before replacing the active file
            val parsed = Typeface.createFromFile(tmp)
            if (parsed == null || parsed == Typeface.DEFAULT) {
                // createFromFile throws on invalid TTF on most devices; double-guard anyway
                if (tmp.length() < 4096L) {
                    tmp.delete()
                    return null
                }
            }

            val target = customFontFile(context)
            if (target.exists()) target.delete()
            tmp.renameTo(target)
            packCache.keys.removeAll { it.startsWith("CUSTOM") }

            resolveDisplayName(context, uri)
                ?.removeSuffix(".ttf")
                ?.removeSuffix(".otf")
                ?.removeSuffix(".TTF")
                ?.removeSuffix(".OTF")
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
                ?: "Custom font"
        }.getOrElse {
            tmp.delete()
            null
        }
    }

    fun clearCustomFont(context: Context) {
        customFontFile(context).delete()
        packCache.keys.removeAll { it.startsWith("CUSTOM") }
    }

    private fun resolveDisplayName(context: Context, uri: Uri): String? = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    }.getOrNull()

    fun getPack(context: Context, font: AppFont, customFontVersion: String): FontFamilyPack {
        val cacheKey = if (font == AppFont.CUSTOM) "CUSTOM:$customFontVersion" else font.name
        packCache[cacheKey]?.let { return it }

        val pack = when (font) {
            AppFont.GOOGLE_SANS_FLEX -> buildGoogleSansFlexPack()
            AppFont.ROBOTO -> buildVariablePack(R.font.roboto, hasWidthAxis = true)
            AppFont.GEIST -> buildVariablePack(R.font.geist)
            AppFont.INTER -> buildVariablePack(R.font.inter)
            AppFont.MONTSERRAT -> buildVariablePack(R.font.montserrat)
            AppFont.PLUS_JAKARTA_SANS -> buildVariablePack(R.font.plus_jakarta_sans)
            AppFont.DM_SANS -> buildVariablePack(R.font.dm_sans)
            AppFont.NUNITO -> buildVariablePack(R.font.nunito)
            AppFont.SPACE_GROTESK -> buildVariablePack(R.font.space_grotesk)
            AppFont.JETBRAINS_MONO -> buildVariablePack(R.font.jetbrains_mono)
            AppFont.SOURCE_SERIF_4 -> buildVariablePack(R.font.source_serif_4)
            AppFont.CUSTOM -> buildCustomPack(context)
        }
        packCache[cacheKey] = pack
        return pack
    }

    @OptIn(ExperimentalTextApi::class)
    private fun flex(weight: Int, width: Float, roundness: Float, opticalSize: Float): FontFamily =
        FontFamily(
            Font(
                resId = R.font.google_sans_flex,
                weight = FontWeight(weight),
                variationSettings = FontVariation.Settings(
                    FontVariation.weight(weight),
                    FontVariation.width(width),
                    FontVariation.Setting("ROND", roundness),
                    FontVariation.opticalSizing(opticalSize.sp)
                )
            )
        )

    private fun buildGoogleSansFlexPack(): FontFamilyPack = FontFamilyPack(
        display = flex(weight = 700, width = 112f, roundness = 92f, opticalSize = 32f),
        title = flex(weight = 640, width = 104f, roundness = 85f, opticalSize = 16f),
        label = flex(weight = 650, width = 100f, roundness = 70f, opticalSize = 12f),
        body = flex(weight = 440, width = 100f, roundness = 28f, opticalSize = 14f),
        searchEntry = flex(weight = 610, width = 88f, roundness = 75f, opticalSize = 16f)
    )

    @OptIn(ExperimentalTextApi::class)
    private fun variableWeight(resId: Int, weight: Int, width: Float? = null): FontFamily =
        FontFamily(
            Font(
                resId = resId,
                weight = FontWeight(weight),
                variationSettings = if (width != null) {
                    FontVariation.Settings(
                        FontVariation.weight(weight),
                        FontVariation.width(width)
                    )
                } else {
                    FontVariation.Settings(
                        FontVariation.weight(weight)
                    )
                }
            )
        )

    private fun buildVariablePack(resId: Int, hasWidthAxis: Boolean = false): FontFamilyPack {
        val title = variableWeight(resId, 640, width = if (hasWidthAxis) 100f else null)
        return FontFamilyPack(
            display = variableWeight(resId, 700, width = if (hasWidthAxis) 100f else null),
            title = title,
            label = variableWeight(resId, 650, width = if (hasWidthAxis) 100f else null),
            body = variableWeight(resId, 440, width = if (hasWidthAxis) 100f else null),
            searchEntry = if (hasWidthAxis) variableWeight(resId, 610, width = 87.5f) else title
        )
    }

    private fun buildCustomPack(context: Context): FontFamilyPack {
        val file = customFontFile(context)
        if (!file.exists() || file.length() < 1024L) {
            return buildGoogleSansFlexPack()
        }
        return runCatching {
            val single = FontFamily(
                Font(file = file, weight = FontWeight.Normal)
            )
            // Also supply higher-weight descriptor so Bold/SemiBold requests still map cleanly
            val bold = FontFamily(
                Font(file = file, weight = FontWeight.Bold)
            )
            FontFamilyPack(
                display = bold,
                title = bold,
                label = bold,
                body = single,
                searchEntry = bold
            )
        }.getOrElse {
            buildGoogleSansFlexPack()
        }
    }
}
