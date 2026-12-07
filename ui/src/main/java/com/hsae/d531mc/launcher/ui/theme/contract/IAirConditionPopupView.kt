package com.hsae.d531mc.launcher.ui.theme.contract

import android.view.View
import android.view.WindowManager
import com.hsae.d531mc.launcher.core.air.view.IAirConditionView

/**
 * 空调悬浮窗统一契约：旧条与新条都实现它，Service 侧面向接口挂载/移除。
 * 继承 IAirConditionView 以便同一个字段既能挂 Presenter 又能挂载窗口。
 */
interface IAirConditionPopupView : IAirConditionView {
    fun getView(): View?
    fun getParams(): WindowManager.LayoutParams?
    fun refreshTheme()
}
