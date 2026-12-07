package com.hsae.d531mc.launcher.ui.receiver
import com.hsae.d531mc.launcher.core.AppState
import com.hsae.d531mc.launcher.ui.LauncherActivity
import com.hsae.d531mc.launcher.core.utils.LogUtils
import com.hsae.d531mc.launcher.core.event.MapAutoStatusEvent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

import de.greenrobot.event.EventBus

class MapAutoStartedReveiver(private var mContext: Context?) : BroadcastReceiver() {
    private var START_ACTION = "com.baidu.mapauto.launch_end"
    private var MAPAUTO_EXTRA = "actionState"

    fun onDestroy() {
        mContext = null
    }

    override fun onReceive(context: Context, intent: Intent) {
        LogUtils.d(TAG, "MapAutoStartedReveiver onReceive")
        if (START_ACTION == intent.action) {
            if (intent.getBooleanExtra(MAPAUTO_EXTRA, false)) {
                EventBus.getDefault().post(MapAutoStatusEvent(true))
                AppState.app.setMapAutoStarted(true)
                LogUtils.i(TAG, "MapAuto start ok！")
                return
            } else {
                AppState.app.setMapAutoStarted(false)
                LogUtils.e(TAG, "MapAuto start failed！")
                return
            }
        }
        if ("start.baidu.map" == intent.action) {
            LogUtils.i(TAG, "MapAutoStartedReveiver() -> start_baidu_map！")
            if (mContext != null) {
                (mContext as LauncherActivity).startBaiduMap()
            }
        }
    }

    companion object {
        private const val TAG = "MapAutoStartedReveiver"
    }
}
