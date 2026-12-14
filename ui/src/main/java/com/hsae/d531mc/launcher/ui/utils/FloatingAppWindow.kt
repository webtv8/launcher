package com.hsae.d531mc.launcher.ui.utils

import android.app.ActivityOptions
import android.content.Context
import android.content.Intent
import android.graphics.Rect
import android.os.Build
import android.os.Bundle
import android.os.UserHandle
import android.provider.Settings
import com.hsae.d531mc.launcher.core.utils.LogUtils

/**
 * [定制] 应用悬浮区启动器。
 *
 * 从桌面打开的外部应用统一以自由窗口（freeform）方式启动，窗口锁定在桌面顶部
 * “悬浮高德地图区域”内：左右各内缩 16px，上起内容区顶部 + 16px，下至快捷键行上方。
 * 因此底部快捷键行与空调栏始终可见、不被应用窗口遮挡。
 * Launcher 自身的 Activity（全部菜单、车机管家等）不走此逻辑，仍保持全屏。
 */
object FloatingAppWindow {
    private const val TAG = "FloatingAppWindow"

    // 与 NewHomeScreenView 保持同一口径（px）
    private const val CONTENT_TOP_MARGIN = 70
    private const val CONTENT_HEIGHT = 1080
    private const val SLOT_ROW_HEIGHT = 102
    private const val SLOT_ROW_BOTTOM_MARGIN = 16
    private const val FLOATING_PADDING = 16

    // WindowConfiguration.WINDOWING_MODE_FREEFORM
    private const val WINDOWING_MODE_FREEFORM = 5
    private const val SETTING_FREEFORM = "enable_freeform_support"
    private const val SETTING_DEV_FREEFORM = "development_enable_freeform_windows_support"

    @Volatile
    private var freeformChecked = false

    /** 悬浮高德地图区域矩形（屏幕 px 坐标）。 */
    @JvmStatic
    fun computeBounds(context: Context): Rect {
        val dm = context.resources.displayMetrics
        val screenW = if (dm.widthPixels > 0) dm.widthPixels else 960
        val screenH = if (dm.heightPixels > 0) dm.heightPixels else 1280
        val left = FLOATING_PADDING
        val top = CONTENT_TOP_MARGIN + FLOATING_PADDING
        val right = screenW - FLOATING_PADDING
        val bottom = minOf(
            CONTENT_TOP_MARGIN + CONTENT_HEIGHT - SLOT_ROW_HEIGHT -
                SLOT_ROW_BOTTOM_MARGIN - FLOATING_PADDING,
            screenH
        )
        return Rect(left, top, right, bottom)
    }

    /** 是否是 Launcher 自己的页面（全部菜单/车机管家等），这类不套悬浮区域。 */
    private fun isOwnApp(context: Context, intent: Intent): Boolean {
        val own = context.packageName
        val target = intent.component?.packageName ?: intent.`package`
        return target == own
    }

    private fun buildOptions(context: Context): Bundle? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) return null
        return try {
            val options = ActivityOptions.makeBasic()
            options.setLaunchBounds(computeBounds(context))
            // setLaunchWindowingMode 为隐藏 API，反射设置 freeform，失败也不影响 bounds 生效
            try {
                val method = options.javaClass.getMethod(
                    "setLaunchWindowingMode", Int::class.javaPrimitiveType
                )
                method.invoke(options, WINDOWING_MODE_FREEFORM)
            } catch (_: Throwable) {
            }
            options.toBundle()
        } catch (e: Throwable) {
            LogUtils.e(TAG, "buildOptions failed: ${e.message}")
            null
        }
    }

    /** 若车机未开启自由窗口支持，尝试写入系统设置（需系统签名/UID，失败仅记日志）。 */
    private fun ensureFreeformEnabled(context: Context) {
        if (freeformChecked) return
        freeformChecked = true
        try {
            val cr = context.contentResolver ?: return
            val dev = Settings.Global.getInt(cr, SETTING_DEV_FREEFORM, 0)
            val sup = Settings.Global.getInt(cr, SETTING_FREEFORM, 0)
            if (dev == 1 || sup == 1) return
            Settings.Global.putInt(cr, SETTING_DEV_FREEFORM, 1)
            Settings.Global.putInt(cr, SETTING_FREEFORM, 1)
            LogUtils.i(TAG, "freeform settings enabled for floating app mode")
        } catch (e: Throwable) {
            LogUtils.w(TAG, "ensureFreeformEnabled failed: ${e.message}")
        }
    }

    /**
     * 以当前用户 + 自由窗口 bounds 启动；成功返回 true。
     * 失败/低版本/Launcher 自身页面返回 false，由调用方走原有启动路径。
     */
    @JvmStatic
    fun startActivityAsUser(context: Context?, intent: Intent?): Boolean {
        if (context == null || intent == null) return false
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) return false
        if (isOwnApp(context, intent)) return false
        val options = buildOptions(context) ?: return false
        return try {
            ensureFreeformEnabled(context)
            if (intent.flags and Intent.FLAG_ACTIVITY_NEW_TASK == 0) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivityAsUser(intent, options, UserHandle.CURRENT)
            LogUtils.i(TAG, "start floating app: ${intent.component ?: intent.action} bounds=${computeBounds(context)}")
            true
        } catch (e: Throwable) {
            LogUtils.e(TAG, "startActivityAsUser freeform failed: ${e.javaClass.simpleName}:${e.message}")
            false
        }
    }

    /** 以自由窗口 bounds 启动（普通 Context.startActivity 路径）；成功返回 true。 */
    @JvmStatic
    fun startActivity(context: Context?, intent: Intent?): Boolean {
        if (context == null || intent == null) return false
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) return false
        if (isOwnApp(context, intent)) return false
        val options = buildOptions(context) ?: return false
        return try {
            ensureFreeformEnabled(context)
            if (intent.flags and Intent.FLAG_ACTIVITY_NEW_TASK == 0) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent, options)
            LogUtils.i(TAG, "start floating app(context): ${intent.component ?: intent.action} bounds=${computeBounds(context)}")
            true
        } catch (e: Throwable) {
            LogUtils.e(TAG, "startActivity freeform failed: ${e.javaClass.simpleName}:${e.message}")
            false
        }
    }
}
