package com.hsae.d531mc.launcher.ui.theme.bar

/**
 * 新悬浮条状态快照：由适配器按 Presenter 回调逐项填充，
 * 供主题切换 refreshTheme() 按记录状态重设资源，不新增状态机。
 */
class BarState {
    var temperature: Double = 0.0
    var windLevel: Int = 0
    var windMode: Int = 0
    var airRecycle: Int = 0
    var airClean: Int = 0
    var airConditionOn: Boolean = false
    var rearBlower: Boolean = false
    var ignOn: Boolean = false
    var accOff: Boolean = false

    /** 控件可用：只有 IGN OFF 才禁用（ACC 不参与视觉判定）；组件渲染禁用态统一按此口径 */
    val enabled: Boolean get() = ignOn

    fun reset() {
        temperature = 0.0
        windLevel = 0
        windMode = 0
        airRecycle = 0
        airClean = 0
        airConditionOn = false
        rearBlower = false
        ignOn = false
        accOff = false
    }
}
