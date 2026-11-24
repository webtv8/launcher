package com.hsae.d531mc.launcher.view

import android.content.IntentFilter
import com.hsae.d531mc.launcher.bean.LauncherWidgetWeatherBean
import com.hsae.d531mc.launcher.model.impl.LauncherModel

interface IView {
    fun registAutoReceiver(autoCoreReceiver: LauncherModel.AutoCoreReceiver, intentFilter: IntentFilter)

    fun updateAirCon(launcherWidgetWeatherBean: LauncherWidgetWeatherBean)

    fun updateBtMusic(launcherWidgetWeatherBean: LauncherWidgetWeatherBean)

    fun updateBtPhone(launcherWidgetWeatherBean: LauncherWidgetWeatherBean)

    fun updateIpodConnect(launcherWidgetWeatherBean: LauncherWidgetWeatherBean)

    fun updateNavi(launcherWidgetWeatherBean: LauncherWidgetWeatherBean)

    fun updateRadioConnect(launcherWidgetWeatherBean: LauncherWidgetWeatherBean)

    fun updateUsbConnect(launcherWidgetWeatherBean: LauncherWidgetWeatherBean)
}
