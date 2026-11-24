package com.hsae.d531mc.airconditioner.utils

import android.os.SystemProperties
import com.hsae.d531mc.airconditioner.constant.Constant

object DeviceUtil {
    private var sIsSupportDriverSeatHeat: Boolean = false
    private var sIsSupportFontPassengerSeatHeat: Boolean = false

    init {
        sIsSupportDriverSeatHeat = 2 == java.lang.Integer.valueOf(SystemProperties.get("user.seat.heat.option.drv", java.lang.String.valueOf(0))).toInt()
        sIsSupportFontPassengerSeatHeat = 2 == java.lang.Integer.valueOf(SystemProperties.get("user.seat.heat.option.ast", java.lang.String.valueOf(0))).toInt()
    }

    fun isTouchPadEnable(): Boolean {
        return "true" == SystemProperties.get(Constant.TP_DRIVER_STATUS)
    }

    fun isSupportDriverSeatHeat(): Boolean {
        return sIsSupportDriverSeatHeat
    }

    fun isSupportFontPassengerSeatHeat(): Boolean {
        return sIsSupportFontPassengerSeatHeat
    }

    fun setSupportDriverSeatHeat(support: Boolean) {
        sIsSupportDriverSeatHeat = support
        SystemProperties.set("user.seat.heat.option.drv", if (support) 2.toString() else 0.toString())
    }

    fun setSupportFontPassengerSeatHeat(support: Boolean) {
        sIsSupportFontPassengerSeatHeat = support
        SystemProperties.set("user.seat.heat.option.ast", if (support) 2.toString() else 0.toString())
    }
}
