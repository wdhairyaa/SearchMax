package com.assistantlauncher.assistant

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap

/**
 * Bounded, pre-rasterized ImageBitmap cache so search result icons paint
 * synchronously on Frame 1 with zero UI-thread PackageManager or Canvas work.
 */
object IconCache {
    private const val TARGET_PX = 96
    // ~240 icons max (tiny RAM footprint: 96*96*4 ~= 36 KB/icon => ~8.5 MB worst case)
    private val cache = LruCache<String, ImageBitmap>(240)

    fun get(packageName: String): ImageBitmap? = cache.get(packageName)

    fun getOrLoad(context: Context, packageName: String): ImageBitmap? {
        cache.get(packageName)?.let { return it }
        return loadAndPut(context, packageName)
    }

    fun preloadPackages(context: Context, packages: List<String>) {
        val appCtx = context.applicationContext
        for (pkg in packages) {
            if (cache.get(pkg) == null) {
                loadAndPut(appCtx, pkg)
            }
        }
    }

    fun evict(packageName: String) {
        cache.remove(packageName)
    }

    private fun loadAndPut(context: Context, packageName: String): ImageBitmap? = runCatching {
        val drawable = context.packageManager.getApplicationIcon(packageName)
        val bmp = drawable.toBoundedBitmap(TARGET_PX).asImageBitmap()
        cache.put(packageName, bmp)
        bmp
    }.getOrNull()

    private fun Drawable.toBoundedBitmap(maxPx: Int): Bitmap {
        if (this is BitmapDrawable && bitmap != null && bitmap.width <= maxPx && bitmap.height <= maxPx) {
            return bitmap
        }
        val bmp = Bitmap.createBitmap(maxPx, maxPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        setBounds(0, 0, maxPx, maxPx)
        draw(canvas)
        return bmp
    }
}
