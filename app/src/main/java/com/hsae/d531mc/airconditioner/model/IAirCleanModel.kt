package com.hsae.d531mc.airconditioner.model

interface IAirCleanModel {
    fun isShowAirQualityWarning(): Boolean

    fun requestAllData()

    fun setShowAirQualityWarning(z: Boolean)
}
