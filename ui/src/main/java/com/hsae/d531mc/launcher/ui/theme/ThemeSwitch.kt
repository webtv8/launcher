package com.hsae.d531mc.launcher.ui.theme

import android.content.Context
import android.provider.Settings
import com.hsae.d531mc.launcher.core.utils.LogUtils

/**
 * 新主题开关：一个开关整套切换新主屏与新空调悬浮条。
 *
 * - key 存在 Settings.System "ToukaThemeEnabled"，0=旧界面（默认），1=新界面。
 * - 旧主题 ThemeTag 0/1/2 与本开关完全独立，互不干扰。
 */
object ThemeSwitch {
    const val KEY = "ToukaThemeEnabled"
    private const val TAG = "ThemeSwitch"

    @JvmStatic
    fun isEnabled(context: Context): Boolean = getValue(context) == 1

    @JvmStatic
    fun setEnabled(context: Context, enabled: Boolean) {
        try {
            Settings.System.putInt(context.contentResolver, KEY, if (enabled) 1 else 0)
        } catch (e: Exception) {
            LogUtils.e(TAG, "setEnabled failed: ${e.message}")
        }
    }

    @JvmStatic
    fun toggle(context: Context): Boolean {
        val next = !isEnabled(context)
        setEnabled(context, next)
        return next
    }

    @JvmStatic
    fun getValue(context: Context): Int = try {
        Settings.System.getInt(context.contentResolver, KEY, 0)
    } catch (e: Exception) {
        LogUtils.e(TAG, "getValue failed: ${e.message}")
        0
    }
}
