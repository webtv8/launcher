package com.hsae.d531mc.launcher.core.air.model
interface IAirCleanModel {
    fun isShowAirQualityWarning(): Boolean

    fun requestAllData()

    fun setShowAirQualityWarning(z: Boolean)
}
