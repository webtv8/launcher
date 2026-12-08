package com.hsae.d531mc.launcher.core.air.model
interface IAirConditionModel {
    fun driverSeatHeatControl(b: Byte)

    fun passengerSeatHeatControl(b: Byte)

    fun requestAllData()

    fun requestIgnStatus()

    fun setAirCleanStatus(z: Boolean)

    fun setAirConditionStatus(z: Boolean)

    fun setAirConditionTemperatureC(d: Double)

    fun setAirRecycleStatus(z: Boolean)

    fun setDriverSeatHeatStatus(i: Int)

    fun setFrontDefrostStatus(z: Boolean)

    fun setFrontPassengerSeatHeatStatus(i: Int)

    fun setWindModeStatus(i: Int)

    fun setWindSpeedLevelStatus(i: Int)

    fun toggleFrontPassengerPreset(z: Boolean): Boolean

    fun toggleRearBlower(z: Boolean)

    fun toggleMultiVent(z: Boolean)

    fun toggleRearLeftPassengerPreset(z: Boolean): Boolean

    fun toggleRearLeftPassengerPreset1(z: Boolean): Boolean

    fun toggleRearLeftPassengerPreset2(z: Boolean): Boolean

    fun toggleRearRightPassengerPreset(z: Boolean): Boolean

    fun toggleRearRightPassengerPreset1(z: Boolean): Boolean

    fun toggleRearRightPassengerPreset2(z: Boolean): Boolean

    fun toggleRearSeatWalkIn(z: Boolean): Boolean

    companion object {
        const val CMD_DEFAULT: Byte = 0
        const val CMD_MODE_1: Byte = 2
        const val CMD_MODE_2: Byte = 3
        const val CMD_STD: Byte = 1
        const val CMD_WALK_IN: Byte = 2
    }
}
