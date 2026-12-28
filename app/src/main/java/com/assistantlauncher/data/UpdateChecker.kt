package com.assistantlauncher.data

import com.assistantlauncher.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class UpdateInfo(
    val versionLabel: String,
    val releaseUrl: String
)

/**
 * Lightweight GitHub release checker invoked only when opening SearchMax Settings.
 * Fails silently when offline or rate-limited.
 */
object UpdateChecker {
    private const val LATEST_RELEASE_API =
        "https://api.github.com/repos/wdhairyaa/SearchMax/releases/latest"
    private const val FALLBACK_RELEASES_URL =
        "https://github.com/wdhairyaa/SearchMax/releases/latest"

    suspend fun checkForUpdate(): UpdateInfo? = withContext(Dispatchers.IO) {
        runCatching {
            val connection = (URL(LATEST_RELEASE_API).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 5000
                readTimeout = 5000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "SearchMax/${BuildConfig.VERSION_NAME}")
            }
            try {
                if (connection.responseCode != HttpURLConnection.HTTP_OK) return@runCatching null
                val body = connection.inputStream.bufferedReader().use { it.readText() }
                val json = JSONObject(body)
                val tag = json.optString("tag_name").trim()
                val htmlUrl = json.optString("html_url").trim().ifEmpty { FALLBACK_RELEASES_URL }
                if (tag.isEmpty()) return@runCatching null

                val assets = json.optJSONArray("assets")
                val hasApkAsset = assets != null && (0 until assets.length()).any { idx ->
                    val name = assets.optJSONObject(idx)?.optString("name").orEmpty()
                    name.endsWith(".apk", ignoreCase = true)
                }
                if (!hasApkAsset) return@runCatching null

                if (isNewerVersion(remote = tag, current = BuildConfig.VERSION_NAME)) {
                    UpdateInfo(versionLabel = tag, releaseUrl = htmlUrl)
                } else {
                    null
                }
            } finally {
                connection.disconnect()
            }
        }.getOrNull()
    }

    internal fun isNewerVersion(remote: String, current: String): Boolean {
        val r = parseVersion(remote) ?: return false
        val c = parseVersion(current) ?: return false

        val maxLen = maxOf(r.parts.size, c.parts.size)
        for (i in 0 until maxLen) {
            val rv = r.parts.getOrElse(i) { 0 }
            val cv = c.parts.getOrElse(i) { 0 }
            if (rv != cv) return rv > cv
        }

        // Same numeric version: stable (null beta) is newer than any beta
        return when {
            r.betaNumber == null && c.betaNumber != null -> true
            r.betaNumber != null && c.betaNumber == null -> false
            r.betaNumber != null && c.betaNumber != null -> r.betaNumber > c.betaNumber
            else -> false
        }
    }

    private data class ParsedVersion(val parts: List<Int>, val betaNumber: Int?)

    private fun parseVersion(raw: String): ParsedVersion? {
        val cleaned = raw.trim().removePrefix("v").removePrefix("V")
        if (cleaned.isEmpty()) return null

        val match = Regex("""^(\d+(?:\.\d+)*)(?:[-_]?beta[-_]?(\d+))?""", RegexOption.IGNORE_CASE)
            .find(cleaned) ?: return null

        val nums = match.groupValues[1].split(".").mapNotNull { it.toIntOrNull() }
        if (nums.isEmpty()) return null
        val beta = match.groupValues[2].takeIf { it.isNotEmpty() }?.toIntOrNull()
        return ParsedVersion(nums, beta)
    }
}
