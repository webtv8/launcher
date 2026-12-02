package com.hsae.d531mc.launcher.core.model
import com.hsae.autosdk.radio.RadioInfo

interface ILauncherModel {
    fun getCurrentData()

    fun getRadioInfo(): RadioInfo?

    fun getTmsCallState(): Boolean

    fun isBluelinkActivation(): Boolean

    fun isCarLifeConnected(): Boolean

    fun onLanguageChanged()

    fun unReference()

    fun updateBlStatus()

    fun updateBlStatusAndDialog(i: Int): Boolean
}
