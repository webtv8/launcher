package com.hsae.d531mc.launcher.ui.utils
import android.content.BroadcastReceiver
import com.hsae.d531mc.launcher.core.bean.LauncherWidgetWeatherBean
import android.content.IntentFilter
interface IView {
    fun registAutoReceiver(autoCoreReceiver: BroadcastReceiver, intentFilter: IntentFilter)

    fun updateAirCon(launcherWidgetWeatherBean: LauncherWidgetWeatherBean)

    fun updateBtMusic(launcherWidgetWeatherBean: LauncherWidgetWeatherBean)

    fun updateBtPhone(launcherWidgetWeatherBean: LauncherWidgetWeatherBean)

    fun updateIpodConnect(launcherWidgetWeatherBean: LauncherWidgetWeatherBean)

    fun updateNavi(launcherWidgetWeatherBean: LauncherWidgetWeatherBean)

    fun updateRadioConnect(launcherWidgetWeatherBean: LauncherWidgetWeatherBean)

    fun updateUsbConnect(launcherWidgetWeatherBean: LauncherWidgetWeatherBean)
}
