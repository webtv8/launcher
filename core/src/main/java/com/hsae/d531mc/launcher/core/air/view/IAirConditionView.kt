package com.hsae.d531mc.launcher.core.air.view
interface IAirConditionView {
    fun isViewShowing(): Boolean

    fun onBlowerOptionChange(i: Int)

    fun onCameraView(z: Boolean)

    fun onDestoryView()

    fun onDriverSeatStatusChange(b: Byte, b2: Byte)

    fun onFrontPassengerHasAPSU(z: Boolean)

    fun onFrontPassengerPresetRunning()

    fun onFrontPassengerPresetStopping()

    fun onFrontPassengerSeated(z: Boolean)

    fun onFrontPassengerWalkInRunning()

    fun onHTPControlOption(b: Byte)

    fun onMultiVentStatusChange(z: Boolean)

    fun onRearBlowerLevelChange(b: Byte)

    fun onRearLeftPassengerHasRLPSU(z: Boolean)

    fun onRearLeftPassengerPreset1Running()

    fun onRearLeftPassengerPreset2Running()

    fun onRearLeftPassengerPresetRunning()

    fun onRearLeftPassengerPresetStopping()

    fun onRearLeftSeatStatusChange(b: Byte, b2: Byte)

    fun onRearRightPassengerHasRLPSU(z: Boolean)

    fun onRearRightPassengerPreset1Running()

    fun onRearRightPassengerPreset2Running()

    fun onRearRightPassengerPresetRunning()

    fun onRearRightPassengerPresetStopping()

    fun onRearRightPassengerSeated(z: Boolean)

    fun onRearRightSeatStatusChange(b: Byte, b2: Byte)

    fun onReversing(z: Boolean)

    fun onRightSeatStatusChange(b: Byte, b2: Byte)

    fun onSwitchViewPage(i: Int, i2: Int): Boolean

    fun setViewShowing(z: Boolean)

    fun updateAirCleanStatus(i: Int)

    fun updateAirConditionStatus(z: Boolean)

    fun updateAirConditionTemperatureC(d: Double)

    fun updateAirRecycleStatus(i: Int)

    fun updateDriverSeatHeatStatus(i: Int)

    fun updateFrontPassengerSeatHeatStatus(i: Int)

    fun updateViewOnAccStatusChange(z: Boolean)

    fun updateViewOnIgnStatusChange(z: Boolean)

    fun updateWindModeStatus(i: Int)

    fun updateWindSpeedLevelStatus(i: Int)

    companion object {
        const val DUAL_3ZONR_4ZONE = 3
        const val NOT_DISPLAY_IN_AVN = 0
        const val SINGLE_BLOWER_TEMP_MODE = 1
        const val SINGLE_TEMP_MODE_BLOWER = 2
    }
}
