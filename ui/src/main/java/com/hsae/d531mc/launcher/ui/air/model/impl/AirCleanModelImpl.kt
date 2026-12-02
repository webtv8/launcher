package com.hsae.d531mc.launcher.ui.air.model.impl
import com.hsae.d531mc.launcher.core.air.presenter.AirCleanStatusManager
import com.hsae.d531mc.launcher.core.constant.Constant
import com.hsae.d531mc.launcher.core.air.model.IAirCleanModel
import com.hsae.d531mc.launcher.core.air.presenter.IAirCleanPresenter
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.os.Bundle
import android.util.Log
import com.hsae.autosdk.settings.AutoSettings
class AirCleanModelImpl(presenter: IAirCleanPresenter) : IAirCleanModel, AirCleanStatusManager.AirCleanStatusChangeListener {
    private val TAG = AirCleanModelImpl::class.java.simpleName
    private var mPresenter: IAirCleanPresenter
    private val mSharedPreferences: SharedPreferences

    init {
        this.mPresenter = presenter
        this.mSharedPreferences = this.mPresenter.getContext().getSharedPreferences(Constant.SP.NAME, 0)
        initAirPollutionReceiver()
        AirCleanStatusManager.getInstance().addStatusChangeListener(this)
    }

    private fun initAirPollutionReceiver() {
        val weatherReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                if (Constant.Intent.Action.WEATHER_BROADCAST == intent.action) {
                    val bundle = intent.extras ?: return
                    val city = bundle.getString(Constant.Intent.Key.WEATHER_OF_CITY, "--")
                    val pmValue = bundle.getInt(Constant.Intent.Key.WEATHER_OF_PM_NUM, 0)
                    mPresenter.onModelChangeAirPollutionStatus(city, pmValue)
                    val succeed = mSharedPreferences.edit().putString(Constant.SP.Key.STRING_CITY, city).putInt(Constant.SP.Key.INT_PM_VALUE_OF_CITY, pmValue).commit()
                    Log.d(TAG, "weatherReceiver,save city=$city pmValue=$pmValue to SP =$succeed")
                }
            }
        }
        val weatherFilter = IntentFilter()
        weatherFilter.addAction(Constant.Intent.Action.WEATHER_BROADCAST)
        mPresenter.getContext().registerReceiver(weatherReceiver, weatherFilter)
    }

    override fun requestAllData() {
        mPresenter.onModelChangeAirPollutionStatus(
            mSharedPreferences.getString(Constant.SP.Key.STRING_CITY, "--") ?: "--",
            mSharedPreferences.getInt(Constant.SP.Key.INT_PM_VALUE_OF_CITY, 0)
        )
        mPresenter.onModelChangeAirCleanStatus(AirCleanStatusManager.getInstance().getStatus())
        mPresenter.onModelChangeAirCleanProgress(AirCleanStatusManager.getInstance().getCleanProgress())
    }

    override fun setShowAirQualityWarning(isShow: Boolean) {
        AutoSettings.getInstance().setAirClearModeStatus(isShow)
    }

    override fun isShowAirQualityWarning(): Boolean {
        return AutoSettings.getInstance().getAirClearModeStatus()
    }

    override fun onStatusChange(status: Int) {
        mPresenter.onModelChangeAirCleanStatus(status)
    }

    override fun onProgressChange(progress: Int) {
        mPresenter.onModelChangeAirCleanProgress(progress)
    }
}
