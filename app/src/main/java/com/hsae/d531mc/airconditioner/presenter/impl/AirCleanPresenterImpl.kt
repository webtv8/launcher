package com.hsae.d531mc.airconditioner.presenter.impl

import android.content.Context
import com.hsae.d531mc.airconditioner.model.IAirCleanModel
import com.hsae.d531mc.airconditioner.model.impl.AirCleanModelImpl
import com.hsae.d531mc.airconditioner.presenter.AirCleanStatusManager
import com.hsae.d531mc.airconditioner.presenter.IAirCleanPresenter
import com.hsae.d531mc.airconditioner.utils.AirUtils
import com.hsae.d531mc.airconditioner.view.IAirCleanView
import com.hsae.d531mc.launcher.LauncherApplication

class AirCleanPresenterImpl private constructor() : IAirCleanPresenter {
    private val mContext: Context = LauncherApplication.getInstance()!!
    private val mViews = ArrayList<IAirCleanView>(3)
    private val mModel: IAirCleanModel = AirCleanModelImpl(this)

    fun addView(view: IAirCleanView) {
        mViews.add(view)
        mModel.requestAllData()
    }

    fun removeView(view: IAirCleanView) {
        mViews.remove(view)
    }

    override fun onViewSelectProhibitAirQualityWarning(isProhibit: Boolean) {
        mModel.setShowAirQualityWarning(!isProhibit)
    }

    override fun onViewCreate() {}

    override fun onViewResume() {}

    override fun onViewPause() {}

    override fun onViewDestroy() {}

    override fun getContext(): Context {
        return mContext
    }

    override fun onModelChangeAirPollutionStatus(city: String, pmNum: Int) {
        for (mView in mViews) {
            mView.updateAirPollutionStatus(city, pmNum)
        }
        if (pmNum > 150 && mModel.isShowAirQualityWarning() && !AirCleanStatusManager.getInstance().getToggleStatus()) {
            for (mView2 in mViews) {
                mView2.showAirQualityWarning("", "当前区域${city}空气质量" + AirUtils.getPMText(pmNum))
            }
        }
    }

    override fun onModelChangeAirCleanStatus(status: Int) {
        for (mView in mViews) {
            mView.updateAirCleanStatus(status)
        }
    }

    override fun onModelChangeAirCleanProgress(progress: Int) {
        for (mView in mViews) {
            mView.updateAirQualityCondition(progress)
        }
    }

    companion object {
        private var mInstance: AirCleanPresenterImpl? = null

        @JvmStatic
        fun getInstance(): AirCleanPresenterImpl {
            if (mInstance == null) {
                mInstance = AirCleanPresenterImpl()
            }
            return mInstance!!
        }
    }
}
