package com.hsae.d531mc.launcher.ui.air.presenter.impl
import com.hsae.d531mc.launcher.ui.air.model.impl.AirCleanModelImpl
import com.hsae.d531mc.launcher.core.air.presenter.AirCleanStatusManager
import com.hsae.d531mc.launcher.core.utils.AirUtils
import com.hsae.d531mc.launcher.core.AppState
import com.hsae.d531mc.launcher.core.air.model.IAirCleanModel
import com.hsae.d531mc.launcher.core.air.presenter.IAirCleanPresenter
import com.hsae.d531mc.launcher.core.air.view.IAirCleanView
import android.content.Context

class AirCleanPresenterImpl private constructor() : IAirCleanPresenter {
    private val mContext: Context = AppState.app.appContext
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
