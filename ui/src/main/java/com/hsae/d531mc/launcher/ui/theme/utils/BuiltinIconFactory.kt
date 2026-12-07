package com.hsae.d531mc.launcher.ui.theme.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.util.LruCache
import com.hsae.d531mc.launcher.core.utils.LogUtils

/**
 * 新主题自带应用图标工厂。
 *
 * 生成规则：使用 theme 0 的资源图（200×214），从 (40,40) 截取 120×120 透明底区域，
 * 即图标图形本体。自带应用不会变化，生成一次后缓存复用，不重复合成。
 * 缓存按资源 id 区分，避免不同资源串图。
 */
object BuiltinIconFactory {
    private const val TAG = "BuiltinIconFactory"
    private const val CROP_LEFT = 40
    private const val CROP_TOP = 40
    private const val CROP_SIZE = 120
    private const val CACHE_MAX_ENTRIES = 64

    private val iconCache = LruCache<String, BitmapDrawable>(CACHE_MAX_ENTRIES)

    /**
     * 取自带应用图标；缓存未命中时从 theme 0 资源裁切生成并缓存。
     * 异常时回退原 Drawable，保证不崩溃、不留白图。
     */
    @JvmStatic
    fun getIcon(context: Context, resId: Int): Drawable? {
        val key = resId.toString()
        iconCache.get(key)?.let { return it }
        return synchronized(this) {
            iconCache.get(key)?.let { return it }
            val created = createIcon(context.applicationContext, resId)
            if (created is BitmapDrawable) {
                iconCache.put(key, created)
            }
            created
        }
    }

    private fun createIcon(context: Context, resId: Int): Drawable? {
        return try {
            val drawable = context.resources.getDrawable(resId)
            val source = drawableToBitmap(drawable)
            val x = if (CROP_LEFT + CROP_SIZE <= source.width) CROP_LEFT else 0
            val y = if (CROP_TOP + CROP_SIZE <= source.height) CROP_TOP else 0
            val cropped = Bitmap.createBitmap(source, x, y, CROP_SIZE, CROP_SIZE)
            BitmapDrawable(context.resources, cropped)
        } catch (e: Exception) {
            LogUtils.e(TAG, "createIcon(resId=$resId) failed: ${e.message}")
            try {
                context.resources.getDrawable(resId)
            } catch (e2: Exception) {
                LogUtils.e(TAG, "createIcon fallback failed: ${e2.message}")
                null
            }
        }
    }

    private fun drawableToBitmap(drawable: Drawable): Bitmap {
        val w = if (drawable.intrinsicWidth > 0) drawable.intrinsicWidth else 1
        val h = if (drawable.intrinsicHeight > 0) drawable.intrinsicHeight else 1
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, w, h)
        drawable.draw(canvas)
        return bitmap
    }
}
