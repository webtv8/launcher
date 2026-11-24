package com.hsae.d531mc.airconditioner.utils

import java.math.RoundingMode
import java.text.DecimalFormat

object NumberUtils {
    fun cutDoubleNumber(number: Double): String {
        val df = DecimalFormat("0.0")
        df.roundingMode = RoundingMode.FLOOR
        return df.format(number)
    }

    fun windLevelModeToLevel(windLevelMode: Int): Int {
        if (windLevelMode < 39168 || windLevelMode > 39177) {
            return -1
        }
        return windLevelMode - 39169
    }

    fun windLevelModeToLevel(windLevelMode: Int, iLevelLast: Int): Int {
        if (windLevelMode < 39168 || windLevelMode > 39177) {
            return iLevelLast
        }
        return windLevelMode - 39169
    }
}
