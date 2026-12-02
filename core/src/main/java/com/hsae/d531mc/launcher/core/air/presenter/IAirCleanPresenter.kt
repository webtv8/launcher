package com.hsae.d531mc.launcher.core.air.presenter
import android.content.Context

interface IAirCleanPresenter {
    fun getContext(): Context

    fun onModelChangeAirCleanProgress(i: Int)

    fun onModelChangeAirCleanStatus(i: Int)

    fun onModelChangeAirPollutionStatus(str: String, i: Int)

    fun onViewCreate()

    fun onViewDestroy()

    fun onViewPause()

    fun onViewResume()

    fun onViewSelectProhibitAirQualityWarning(z: Boolean)
}
