package com.hsae.d531mc.launcher.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.hsae.d531mc.launcher.LauncherActivity
import com.hsae.d531mc.launcher.LauncherApplication
import com.hsae.d531mc.launcher.eventtools.MapAutoStatusEvent
import com.hsae.d531mc.launcher.utils.LogUtils
import de.greenrobot.event.EventBus

class MapAutoStartedReveiver(private var mContext: Context?) : BroadcastReceiver() {
    private var START_ACTION = "com.baidu.mapauto.launch_end"
    private var MAPAUTO_EXTRA = "actionState"

    fun onDestory() {
        mContext = null
    }

    override fun onReceive(context: Context, intent: Intent) {
        LogUtils.d(TAG, "MapAutoStartedReveiver onReceive")
        if (START_ACTION == intent.action) {
            if (intent.getBooleanExtra(MAPAUTO_EXTRA, false)) {
                EventBus.getDefault().post(MapAutoStatusEvent(true))
                LauncherApplication.getInstance()!!.setMapAutoStarted(true)
                LogUtils.i(TAG, "MapAuto start ok！")
                return
            } else {
                LauncherApplication.getInstance()!!.setMapAutoStarted(false)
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
