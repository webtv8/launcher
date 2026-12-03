package com.hsae.d531mc.launcher.core.contract

import android.graphics.Bitmap
import android.graphics.drawable.Drawable

/** LauncherService 暴露给 ui 的最小接口，避免 ui 依赖 service 模块。 */
interface LauncherServiceBridge {
    fun dayNightModeChanged(mode: Int, drawable: Drawable)
    fun updateMapHeight(columns: Int)
    fun mapControl(show: Boolean, immediately: Boolean): Boolean
    fun setMapWindowTouchable(enable: Boolean)
    fun setRenderingViewChangedListener(listener: RenderingViewChangedListener?)
    fun startBaiduMapShowLogo(show: Boolean): Boolean
}

interface RenderingViewChangedListener {
    fun onRenderingViewChanged(showLogo: Boolean, shotCut: Boolean, bitmap: Bitmap, force: Boolean)
}

/** AirConditionerService 暴露给业务层的最小接口。 */
interface AirConditionerServiceBridge {
    fun samePorcessControlAirBar(show: Boolean): Boolean
}
