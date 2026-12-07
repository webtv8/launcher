package com.hsae.d531mc.launcher.ui.theme.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.hsae.d531mc.launcher.core.utils.LogUtils
import com.hsae.d531mc.launcher.ui.utils.SharedHelper
import java.io.File
import java.io.FileOutputStream

/**
 * 新首页自定义背景的持久化与图片文件存取。
 *
 * SP 用 String 存内部文件路径（null=未启用），避开 SharedHelper Boolean 默认 true 的语义；
 * 图片统一采样解码后压缩为 JPEG 存入 filesDir，控制内存与文件大小。
 */
object HomeBackgroundStore {
    private const val TAG = "HomeBackgroundStore"
    const val KEY = "new_home_custom_bg"
    const val KEY_ENABLED = "new_home_custom_bg_enabled"
    private const val BG_FILE_NAME = "custom_home_bg.jpg"
    // 背景图统一裁剪为整屏尺寸（70 状态栏 + 1080 内容 + 130 导航栏）
    private const val BG_WIDTH = 960
    private const val BG_HEIGHT = 1280
    private const val JPEG_QUALITY = 90

    /** 取已存储的背景文件路径（关闭开关不清除，重开时恢复使用）。 */
    fun getStoredPath(context: Context): String? =
        SharedHelper(context).getStringSharedPreferences(KEY)

    /** 存/清背景文件路径；null=清除。 */
    fun setStoredPath(context: Context, path: String?) {
        SharedHelper(context).setStringSharedPreferences(KEY, path, true)
    }

    /** 自定义背景是否启用（开关状态，独立于已上传图片；用 String 存 "1" 规避 Boolean 默认 true 陷阱）。 */
    fun isEnabled(context: Context): Boolean =
        SharedHelper(context).getStringSharedPreferences(KEY_ENABLED) == "1"

    fun setEnabled(context: Context, enabled: Boolean) {
        SharedHelper(context).setStringSharedPreferences(
            KEY_ENABLED, if (enabled) "1" else null, true
        )
    }

    /** 从上传的临时文件缩放并居中裁剪为 960×1280 后存入内部存储，返回存储路径；失败返回 null。 */
    fun saveFromFile(context: Context, src: File): String? {
        return try {
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(src.absolutePath, options)
            options.inJustDecodeBounds = false
            options.inSampleSize = calculateInSampleSize(options, BG_WIDTH, BG_HEIGHT)
            val decoded = BitmapFactory.decodeFile(src.absolutePath, options)
            if (decoded == null) {
                LogUtils.e(TAG, "saveFromFile decode failed")
                return null
            }
            // 缩放覆盖 960×1280（小图也放大），再居中裁剪出精确尺寸
            val scale = maxOf(BG_WIDTH.toFloat() / decoded.width, BG_HEIGHT.toFloat() / decoded.height)
            val scaledW = (decoded.width * scale + 0.5f).toInt().coerceAtLeast(BG_WIDTH)
            val scaledH = (decoded.height * scale + 0.5f).toInt().coerceAtLeast(BG_HEIGHT)
            val scaled = Bitmap.createScaledBitmap(decoded, scaledW, scaledH, true)
            if (scaled !== decoded) decoded.recycle()
            val left = ((scaled.width - BG_WIDTH) / 2).coerceIn(0, scaled.width - BG_WIDTH)
            val top = ((scaled.height - BG_HEIGHT) / 2).coerceIn(0, scaled.height - BG_HEIGHT)
            val cropped = Bitmap.createBitmap(scaled, left, top, BG_WIDTH, BG_HEIGHT)
            if (cropped !== scaled) scaled.recycle()
            val dst = File(context.filesDir, BG_FILE_NAME)
            FileOutputStream(dst).use { out ->
                cropped.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
            }
            cropped.recycle()
            dst.absolutePath
        } catch (e: Exception) {
            LogUtils.e(TAG, "saveFromFile failed: ${e.message}")
            null
        }
    }

    /** 从内部存储路径采样解码，宽度不超过 maxW；失败返回 null。 */
    fun loadBitmap(context: Context, path: String?, maxW: Int = BG_WIDTH): Bitmap? {
        if (path.isNullOrEmpty()) return null
        return try {
            val file = File(path)
            if (!file.exists()) return null
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, options)
            options.inJustDecodeBounds = false
            val reqHeight = if (options.outWidth > 0) options.outHeight * maxW / options.outWidth else BG_HEIGHT
            options.inSampleSize = calculateInSampleSize(options, maxW, reqHeight)
            BitmapFactory.decodeFile(path, options)
        } catch (e: Exception) {
            LogUtils.e(TAG, "loadBitmap failed: ${e.message}")
            null
        }
    }

    private fun calculateInSampleSize(options: BitmapFactory.Options, reqWidth: Int, reqHeight: Int): Int {
        val height = options.outHeight
        val width = options.outWidth
        var inSampleSize = 1
        if (height > reqHeight || width > reqWidth) {
            val halfHeight = height / 2
            val halfWidth = width / 2
            while (halfHeight / inSampleSize >= reqHeight && halfWidth / inSampleSize >= reqWidth) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }
}
