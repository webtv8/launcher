package com.hsae.d531mc.launcher.core.air.presenter
import android.content.Context

interface IAirConditionPresenter {
    fun driverSeatCoolerControlBeep(z: Boolean)

    fun driverSeatHeatControl(b: Byte)

    fun frontPassengerSeatCoolerControlBeep(z: Boolean)

    fun getBlowerOption(): Int

    fun getContext(): Context

    fun getDrivierSeatOption(z: Boolean): Int

    fun getFrontPassengerHasAPSU(z: Boolean): Int

    fun getFrontPassengerSeatOption(z: Boolean): Int

    fun getRearLeftPassengerHasRLPSU(z: Boolean): Int

    fun getRearRightPassengerHasRRPSU(z: Boolean): Int

    fun onModeChangeAutoStatus(z: Boolean)

    fun onModelChangeAccStatus(bool: Boolean?)

    fun onModelChangeAirCleanStatus(i: Int)

    fun onModelChangeAirConditionStatus(z: Boolean)

    fun onModelChangeAirConditionTemperatureC(d: Double)

    fun onModelChangeAirRecycleStatus(z: Boolean)

    fun onModelChangeDriverSeatHeatLevel(i: Int)

    fun onModelChangeDriverSeatHeatSwitch(z: Boolean)

    fun onModelChangeFrontDefrostStatus(z: Boolean)

    fun onModelChangeFrontPassengerSeatHeatLevel(i: Int)

    fun onModelChangeFrontPassengerSeatHeatSwitch(z: Boolean)

    fun onModelChangeIgnStatus(bool: Boolean?)

    fun onModelChangeWindMode(i: Int)

    fun onModelChangeWindSpeedLevelMode(i: Int)

    fun onSBRStatusChanged(z: Boolean)

    fun onSwitchViewPage(i: Int, i2: Int, z: Boolean): Boolean

    fun onViewChangeAirConditionTemperatureC(d: Double)

    fun onViewChangeWindMode(i: Int)

    fun onViewChangeWindSpeedLevel(i: Int)

    fun onViewClickAirClean()

    fun onViewClickAirCondition()

    fun onViewClickAirRecycle()

    fun onViewClickDriverSeatHeatBeep(z: Boolean)

    fun onViewClickFrontPassengerSeatHeatBeep(z: Boolean)

    fun onViewCreate()

    fun onViewDestroy()

    fun onViewPause()

    fun onViewResume()

    fun passengerSeatHeatControl(b: Byte)

    fun requestUpdateAirListenerCallback()

    fun resetDelayRunnableFlags()

    fun toggleFrontPassengerPreset(z: Boolean)

    fun toggleRearBlower(z: Boolean)

    fun toggleMultiVent(z: Boolean)

    fun toggleRearLeftPassengerPreset(z: Boolean)

    fun toggleRearLeftPassengerPreset1(z: Boolean)

    fun toggleRearLeftPassengerPreset2(z: Boolean)

    fun toggleRearRightPassengerPreset(z: Boolean)

    fun toggleRearRightPassengerPreset1(z: Boolean)

    fun toggleRearRightPassengerPreset2(z: Boolean)

    fun toggleRearSeatWalkIn(z: Boolean)

    companion object {
        const val OPTION_HEAT_VENT_2STEP = 5
        const val OPTION_HEAT_VENT_3STEP = 6
        const val OPTION_HEAT_VENT_INVALID = 7
        const val OPTION_INIT = 0
        const val OPTION_ONLY_HEAT_2STEP = 1
        const val OPTION_ONLY_HEAT_3STEP = 2
        const val OPTION_ONLY_VENT_2STEP = 3
        const val OPTION_ONLY_VENT_3STEP = 4
        const val OPTION_READ_PROPERTIES_INVALID = -2
        const val PRESET_MODE_LEISURE_1 = 3
        const val PRESET_MODE_LEISURE_2 = 4
        const val PRESET_MODE_OFF = 0
        const val PRESET_MODE_S_LONG_KEY = 2
        const val PRESET_MODE_S_ONLY_RRH = 5
        const val PRESET_MODE_S_SHORT_KEY = 1
        const val PRESET_OPTION_APSU = 1
        const val PRESET_OPTION_RLPSU = 1
        const val PRESET_OPTION_RRPSU = 1
        const val PRESET_POPTION_NON = 0
        const val PRESET_TYPE_MODE = 1
        const val PRESET_TYPE_OPTION = 0
        const val PRESET_TYPE_SEATED = 2
        const val PRESET_VALUE_SEATED = 1
        const val PRESET_VALUE_UNSEATED = 0
        const val SEAT_CONTROL_BOTH_OFF: Byte = 2
        const val SEAT_CONTROL_HEAT_HIGH: Byte = 8
        const val SEAT_CONTROL_HEAT_LOW: Byte = 6
        const val SEAT_CONTROL_HEAT_MID: Byte = 7
        const val SEAT_CONTROL_INIT: Byte = 0
        const val SEAT_CONTROL_INVALID: Byte = 15
        const val SEAT_CONTROL_UNUSED: Byte = 1
        const val SEAT_CONTROL_VENT_HIGH: Byte = 5
        const val SEAT_CONTROL_VENT_LOW: Byte = 3
        const val SEAT_CONTROL_VENT_MID: Byte = 4
        const val STATUS_DEFAULT = 0
        const val STATUS_HEAT_LEVEL_1 = 6
        const val STATUS_HEAT_LEVEL_2 = 7
        const val STATUS_HEAT_LEVEL_3 = 8
        const val STATUS_HEAT_VENT_OFF = 2
        const val STATUS_VENT_LEVEL_1 = 3
        const val STATUS_VENT_LEVEL_2 = 4
        const val STATUS_VENT_LEVEL_3 = 5
        const val TYPE_OPTION = 0
        const val TYPE_STATE = 1
        const val VIEW_INDEX_AC_PAGE = 20
        const val VIEW_INDEX_LEFT_SEAT_PAGE = 21
        const val VIEW_INDEX_RIGHT_SEAT_PAGE = 22
        const val VIEW_INDEX_SEAT_DEFAULT_PAGE = 25
        const val VIEW_INDEX_SEAT_RL_SEAT_PAGE = 23
        const val VIEW_INDEX_SEAT_RR_SEAT_PAGE = 24
        const val VIEW_TYPE_AC_CONTROL_PANEL = 10
    }
}
