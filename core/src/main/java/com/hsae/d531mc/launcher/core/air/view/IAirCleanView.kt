package com.hsae.d531mc.launcher.core.air.view
interface IAirCleanView {
    fun showAirQualityWarning(str: String, str2: String)

    fun updateAirCleanStatus(i: Int)

    fun updateAirPollutionStatus(str: String, i: Int)

    fun updateAirQualityCondition(i: Int)
}
