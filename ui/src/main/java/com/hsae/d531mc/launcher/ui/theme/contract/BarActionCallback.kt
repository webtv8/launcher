package com.hsae.d531mc.launcher.ui.theme.contract

/**
 * 新悬浮条组件点击、长按 → app 侧 Presenter 的回调。
 */
interface BarActionCallback {
    fun onTemperatureChange(delta: Double)
    fun onWindLevelChange(delta: Int)
    fun onAirRecycleClick()
    fun onAirCleanClick()
    fun onWindModeClick()
    fun onAirConditionClick()
    fun onAirConditionLongClick()
    fun onRearBlowerClick()
    fun onMultiVentClick()
    fun onSeatVentClick()
    fun onSeatVentLongClick()
    fun onSeatHeatClick()
}
