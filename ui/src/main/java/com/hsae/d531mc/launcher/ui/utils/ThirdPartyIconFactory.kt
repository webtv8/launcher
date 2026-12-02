package com.hsae.d531mc.launcher.ui.utils
import com.hsae.d531mc.launcher.core.utils.LogUtils
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.util.LruCache
import com.hsae.d531mc.launcher.ui.R
/**
 * 第三方应用动态图标工厂。
 *
 * 合成规则（源自《关于第三方应用图标》）：
 * - theme 0：代码生成 200x214 透明背景，应用图标缩放到 100x100，偏移 (50,50)
 * - theme 1：背景图 icon_bg_theme_1（214x220），应用图标缩放到 80x80，偏移 (67,47)
 * - theme 2：背景图 icon_bg_theme_2（200x214），应用图标缩放到 64x64，偏移 (69,64)
 * - 合成出错时降级：theme 1/2 直接用背景图；theme 0 用应用图标本身
 * - 4/6/8 列数切换不重合成：适配器通过 setBounds 等比缩放本工厂输出的固定尺寸图
 */
object ThirdPartyIconFactory {
    private const val TAG = "ThirdPartyIconFactory"

    /** theme 0 画布尺寸（与网格主题 0/2 图标显式尺寸一致） */
    private const val THEME0_CANVAS_W = 200
    private const val THEME0_CANVAS_H = 214

    /** 各主题下应用图标的目标尺寸与在画布上的偏移 */
    private const val THEME0_ICON_SIZE = 100
    private const val THEME0_ICON_OFFSET_X = 50
    private const val THEME0_ICON_OFFSET_Y = 50

    private const val THEME1_ICON_SIZE = 80
    private const val THEME1_ICON_OFFSET_X = 67
    private const val THEME1_ICON_OFFSET_Y = 47

    private const val THEME2_ICON_SIZE = 64
    private const val THEME2_ICON_OFFSET_X = 69
    private const val THEME2_ICON_OFFSET_Y = 64

    private const val CACHE_MAX_ENTRIES = 32

    private val iconCache = LruCache<String, BitmapDrawable>(CACHE_MAX_ENTRIES)

    /**
     * 获取指定包名在指定主题下的合成图标。
     * 先查缓存；未命中时同步合成（调用方应尽量在子线程，槽位渲染时单次合成开销可接受）。
     */
    @JvmStatic
    fun getIcon(context: Context, packageName: String?, themeTag: Int): Drawable? {
        if (packageName.isNullOrEmpty()) {
            return null
        }
        val key = "$packageName-$themeTag"
        iconCache.get(key)?.let { return it }
        return synchronized(this) {
            iconCache.get(key)?.let { return it }
            val created = createIcon(context.applicationContext, packageName, themeTag, key)
            if (created != null) {
                iconCache.put(key, created)
            }
            created
        }
    }

    /** 安装/卸载/替换广播或主题变化导致图标可能失效时清空缓存 */
    @JvmStatic
    fun clearCache() {
        synchronized(this) { iconCache.evictAll() }
    }

    private fun createIcon(
        context: Context,
        packageName: String,
        themeTag: Int,
        cacheKey: String
    ): BitmapDrawable? {
        return try {
            val appIcon = context.packageManager.getApplicationIcon(packageName)
            val bg: Bitmap = when (themeTag) {
                LauncherUtils.THEME_TAG_SECOND_STYLE ->
                    drawableToBitmap(context.resources.getDrawable(R.drawable.icon_bg_theme_1), 0)
                LauncherUtils.THEME_TAG_THIRD_STYLE ->
                    drawableToBitmap(context.resources.getDrawable(R.drawable.icon_bg_theme_2), 0)
                else ->
                    Bitmap.createBitmap(THEME0_CANVAS_W, THEME0_CANVAS_H, Bitmap.Config.ARGB_8888)
            }
            val (size, offsetX, offsetY) = when (themeTag) {
                LauncherUtils.THEME_TAG_SECOND_STYLE ->
                    Triple(THEME1_ICON_SIZE, THEME1_ICON_OFFSET_X, THEME1_ICON_OFFSET_Y)
                LauncherUtils.THEME_TAG_THIRD_STYLE ->
                    Triple(THEME2_ICON_SIZE, THEME2_ICON_OFFSET_X, THEME2_ICON_OFFSET_Y)
                else ->
                    Triple(THEME0_ICON_SIZE, THEME0_ICON_OFFSET_X, THEME0_ICON_OFFSET_Y)
            }
            val canvas = Canvas(bg)
            val iconBitmap = drawableToBitmap(appIcon, size)
            canvas.drawBitmap(iconBitmap, offsetX.toFloat(), offsetY.toFloat(), null)
            iconBitmap.recycle()
            BitmapDrawable(context.resources, bg)
        } catch (e: Exception) {
            LogUtils.e(TAG, "createIcon($packageName, theme=$themeTag) failed, fallback: ${e.message}")
            // 降级：theme 1/2 直接用背景图；theme 0 用应用图标本身（透明画布无可见内容）
            try {
                when (themeTag) {
                    LauncherUtils.THEME_TAG_SECOND_STYLE ->
                        BitmapDrawable(context.resources, drawableToBitmap(context.resources.getDrawable(R.drawable.icon_bg_theme_1), 0))
                    LauncherUtils.THEME_TAG_THIRD_STYLE ->
                        BitmapDrawable(context.resources, drawableToBitmap(context.resources.getDrawable(R.drawable.icon_bg_theme_2), 0))
                    else -> {
                        val appIcon = context.packageManager.getApplicationIcon(packageName)
                        BitmapDrawable(context.resources, drawableToBitmap(appIcon, THEME0_ICON_SIZE))
                    }
                }
            } catch (e2: Exception) {
                LogUtils.e(TAG, "createIcon fallback($packageName, theme=$themeTag) failed: ${e2.message}")
                null
            }
        }
    }

    /**
     * 将 Drawable 绘制为指定边长的 Bitmap；size 传 0 时按 Drawable 自身尺寸绘制。
     */
    private fun drawableToBitmap(drawable: Drawable, size: Int): Bitmap {
        val w = if (size > 0) size else maxOf(drawable.intrinsicWidth, 1)
        val h = if (size > 0) size else maxOf(drawable.intrinsicHeight, 1)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, w, h)
        drawable.draw(canvas)
        return bitmap
    }
}
