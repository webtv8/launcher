package com.hsae.d531mc.launcher.ui.theme.bar

import com.hsae.d531mc.launcher.core.air.presenter.IAirConditionPresenter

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
    var multiVentOn: Boolean = false
    var driverSeatOption: Int = IAirConditionPresenter.OPTION_INIT
    var driverSeatStatus: Int = IAirConditionPresenter.STATUS_DEFAULT
    var frontPassengerSeatOption: Int = IAirConditionPresenter.OPTION_INIT
    var frontPassengerSeatStatus: Int = IAirConditionPresenter.STATUS_DEFAULT
    var rearLeftSeatOption: Int = IAirConditionPresenter.OPTION_INIT
    var rearLeftSeatStatus: Int = IAirConditionPresenter.STATUS_DEFAULT
    var rearRightSeatOption: Int = IAirConditionPresenter.OPTION_INIT
    var rearRightSeatStatus: Int = IAirConditionPresenter.STATUS_DEFAULT
    var ignOn: Boolean = false
    var accOff: Boolean = false

    /** 控件可用：只有 IGN OFF 才禁用（ACC 不参与视觉判定）；组件渲染禁用态统一按此口径 */
    val enabled: Boolean get() = ignOn

    val seatControlSupported: Boolean get() = isSeatControlSupported(driverSeatOption)
    val seatVentAvailable: Boolean get() =
        driverSeatOption == IAirConditionPresenter.OPTION_ONLY_VENT_3STEP ||
            driverSeatOption == IAirConditionPresenter.OPTION_HEAT_VENT_3STEP
    val seatHeatAvailable: Boolean get() =
        driverSeatOption == IAirConditionPresenter.OPTION_ONLY_HEAT_3STEP ||
            driverSeatOption == IAirConditionPresenter.OPTION_HEAT_VENT_3STEP
    val seatVentOn: Boolean get() = seatVentAvailable && driverSeatStatus in
        IAirConditionPresenter.STATUS_VENT_LEVEL_1..IAirConditionPresenter.STATUS_VENT_LEVEL_3
    val seatHeatOn: Boolean get() = seatHeatAvailable && driverSeatStatus in
        IAirConditionPresenter.STATUS_HEAT_LEVEL_1..IAirConditionPresenter.STATUS_HEAT_LEVEL_3

    fun reset() {
        temperature = 0.0
        windLevel = 0
        windMode = 0
        airRecycle = 0
        airClean = 0
        airConditionOn = false
        rearBlower = false
        multiVentOn = false
        driverSeatOption = IAirConditionPresenter.OPTION_INIT
        driverSeatStatus = IAirConditionPresenter.STATUS_DEFAULT
        frontPassengerSeatOption = IAirConditionPresenter.OPTION_INIT
        frontPassengerSeatStatus = IAirConditionPresenter.STATUS_DEFAULT
        rearLeftSeatOption = IAirConditionPresenter.OPTION_INIT
        rearLeftSeatStatus = IAirConditionPresenter.STATUS_DEFAULT
        rearRightSeatOption = IAirConditionPresenter.OPTION_INIT
        rearRightSeatStatus = IAirConditionPresenter.STATUS_DEFAULT
        ignOn = false
        accOff = false
    }

    companion object {
        /** 新座椅组件仅面向 option=2/4/6 的三档控制车型。 */
        fun isSeatControlSupported(option: Int): Boolean = when (option) {
            IAirConditionPresenter.OPTION_ONLY_HEAT_3STEP,
            IAirConditionPresenter.OPTION_ONLY_VENT_3STEP,
            IAirConditionPresenter.OPTION_HEAT_VENT_3STEP -> true
            else -> false
        }
    }
}
