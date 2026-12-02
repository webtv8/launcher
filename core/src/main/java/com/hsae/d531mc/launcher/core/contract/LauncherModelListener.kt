package com.hsae.d531mc.launcher.core.contract
import com.hsae.d531mc.launcher.core.bean.LauncherWidgetBtPhoneBean
import com.hsae.d531mc.launcher.core.bean.LauncherWidgetWeatherBean
import com.hsae.d531mc.launcher.core.bean.MusicInfo
import android.content.IntentFilter
import android.os.HandlerThread
import com.hsae.autosdk.radio.RadioInfo
import android.content.BroadcastReceiver
interface LauncherModelListener {
    fun getModelThread(): HandlerThread?

    fun onAVStatusChange(z: Boolean)

    fun onAutoCoreRestart()

    fun onPhoneRecordUpdated()

    fun onPhoneStateChanged(str: String, z: Boolean)

    fun onSourceChange(str: String?)

    fun onTrackProgress(j: Long, j2: Long)

    fun onUpMusicInfo(musicInfo: MusicInfo)

    fun onUpdateBtConnectStatus(i: Int)

    fun onUpdateCallInfo(launcherWidgetBtPhoneBean: LauncherWidgetBtPhoneBean)

    fun onUpdateCallStatus(i: Int)

    fun onUpdateCallTime(str: String?, str2: String?)

    fun onUpdatePhoneRecordDownloadStatus(i: Int)

    fun registAutoCoreReceiver(autoCoreReceiver: BroadcastReceiver, intentFilter: IntentFilter)

    fun registWeatherReceiver(weatherReceiver: BroadcastReceiver, intentFilter: IntentFilter)

    fun registWifiStatusReceiver(wiFiStatusReceiver: BroadcastReceiver, intentFilter: IntentFilter)

    fun unRegistAutoCoreReceiver(autoCoreReceiver: BroadcastReceiver)

    fun unRegistWeatherReceiver(weatherReceiver: BroadcastReceiver)

    fun unRegistWifiStatusReceiver(wiFiStatusReceiver: BroadcastReceiver)

    fun upPlayStateChanged(i: Int)

    fun upWeatherInfo(launcherWidgetWeatherBean: LauncherWidgetWeatherBean)

    fun upWeatherOutSeide(d: Double)

    fun updateBtPhone(launcherWidgetBtPhoneBean: LauncherWidgetBtPhoneBean)

    fun updateRadioConnected(radioInfo: RadioInfo)
}
