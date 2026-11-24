package com.hsae.d531mc.launcher.model.impl

import android.content.IntentFilter
import android.os.HandlerThread
import com.hsae.autosdk.radio.RadioInfo
import com.hsae.d531mc.launcher.bean.LauncherWidgetBtPhoneBean
import com.hsae.d531mc.launcher.bean.LauncherWidgetWeatherBean
import com.hsae.d531mc.launcher.bean.MusicInfo
import com.hsae.d531mc.launcher.model.impl.LauncherModel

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

    fun registAutoCoreReceiver(autoCoreReceiver: LauncherModel.AutoCoreReceiver, intentFilter: IntentFilter)

    fun registWeatherReceiver(weatherReceiver: LauncherModel.WeatherReceiver, intentFilter: IntentFilter)

    fun registWifiStatusReceiver(wiFiStatusReceiver: LauncherModel.WiFiStatusReceiver, intentFilter: IntentFilter)

    fun unRegistAutoCoreReceiver(autoCoreReceiver: LauncherModel.AutoCoreReceiver)

    fun unRegistWeatherReceiver(weatherReceiver: LauncherModel.WeatherReceiver)

    fun unRegistWifiStatusReceiver(wiFiStatusReceiver: LauncherModel.WiFiStatusReceiver)

    fun upPlayStateChanged(i: Int)

    fun upWeatherInfo(launcherWidgetWeatherBean: LauncherWidgetWeatherBean)

    fun upWeatherOutSeide(d: Double)

    fun updateBtPhone(launcherWidgetBtPhoneBean: LauncherWidgetBtPhoneBean)

    fun updateRadioConnected(radioInfo: RadioInfo)
}
