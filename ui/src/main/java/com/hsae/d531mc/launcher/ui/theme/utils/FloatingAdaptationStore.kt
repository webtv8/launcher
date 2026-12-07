package com.hsae.d531mc.launcher.ui.theme.utils

import android.content.Context
import com.hsae.d531mc.launcher.ui.utils.LauncherUtils

/** 首页悬浮适配开关的持久化，默认关闭。 */
object FloatingAdaptationStore {
    private const val KEY_ENABLED = "home_floating_adaptation_enabled"

    fun isEnabled(context: Context): Boolean =
        context.getSharedPreferences(LauncherUtils.SP_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_ENABLED, false)

    fun setEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(LauncherUtils.SP_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_ENABLED, enabled)
            .apply()
    }
}
