package com.hsae.d531mc.launcher.ui.theme.utils

import android.content.Context
import android.content.Intent
import com.hsae.d531mc.launcher.core.utils.LogUtils

/** 高德悬浮窗广播控制；是否启用由调用方决定，隐藏始终执行。 */
object FloatingWindowController {
    private const val TAG = "FloatingWindowController"
    private const val ACTION_SHOW = "com.autonavi.plus.showmap"
    private const val ACTION_HIDE = "com.autonavi.plus.closemap"

    /** 坐标单位为 px；广播的 w、h 分别表示右、下终点坐标。 */
    fun show(context: Context, left: Int, top: Int, right: Int, bottom: Int) {
        context.sendBroadcast(Intent(ACTION_SHOW).apply {
            putExtra("x", left)
            putExtra("y", top)
            putExtra("w", right)
            putExtra("h", bottom)
        })
        LogUtils.i(TAG, "show floating map: x=$left, y=$top, w=$right, h=$bottom")
    }

    fun hide(context: Context) {
        context.sendBroadcast(Intent(ACTION_HIDE))
        LogUtils.i(TAG, "close floating map")
    }
}
