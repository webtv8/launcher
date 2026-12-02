package com.hsae.d531mc.launcher.ui.air.view.impl
import com.hsae.d531mc.launcher.ui.air.presenter.impl.AirCleanPresenterImpl
import com.hsae.d531mc.launcher.core.air.presenter.AirCleanStatusManager
import com.hsae.d531mc.launcher.core.utils.AirUtils
import com.hsae.d531mc.launcher.core.AppState
import com.hsae.d531mc.launcher.core.air.view.IAirCleanView
import com.hsae.d531mc.launcher.ui.air.view.PMView
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.support.v4.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView

import com.hsae.d531mc.launcher.ui.R
class AirCleanViewImpl : Fragment(), IAirCleanView {
    private var mIvAirQualityLine: ImageView? = null
    private var mKeepAirQualityLine = false
    private var mPmView: PMView? = null
    private var mRootView: View? = null
    private var mTvAirQualityTips: TextView? = null
    private var mTvCity: TextView? = null
    private var mTvCleanSystemSwitch: TextView? = null
    private var mTvPmValue: TextView? = null

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        mRootView = inflater.inflate(R.layout.fragment_fresh, container, false)
        initView()
        return mRootView
    }

    override fun onStop() {
        mKeepAirQualityLine = false
        updateAirQualityCondition(AirCleanStatusManager.getInstance().getCleanProgress())
        super.onStop()
    }

    override fun onDestroy() {
        AirCleanPresenterImpl.getInstance().removeView(this)
        super.onDestroy()
    }

    private fun initView() {
        mTvCleanSystemSwitch = mRootView!!.findViewById(R.id.tv_freshSwitch) as TextView
        mIvAirQualityLine = mRootView!!.findViewById(R.id.iv_freshLine) as ImageView
        mTvCity = mRootView!!.findViewById(R.id.tv_city) as TextView
        mTvPmValue = mRootView!!.findViewById(R.id.tv_pmNum) as TextView
        mTvAirQualityTips = mRootView!!.findViewById(R.id.tv_freshStatus) as TextView
        mPmView = mRootView!!.findViewById(R.id.pmView) as PMView
        AirCleanPresenterImpl.getInstance().addView(this)
    }

    override fun updateAirCleanStatus(status: Int) {
        val freshDrawableId: Int
        if (2 == status) {
            mTvCleanSystemSwitch!!.setText(R.string.air_cleaner_on)
            freshDrawableId = R.drawable.fresh_status_green
        } else if (1 == status) {
            mTvCleanSystemSwitch!!.setText(R.string.air_cleaner_on)
            freshDrawableId = R.drawable.fresh_status_yellow
        } else {
            mTvCleanSystemSwitch!!.setText(R.string.air_cleaner_off)
            freshDrawableId = R.drawable.fresh_status_gray
        }
        val freshDrawable: Drawable = resources.getDrawable(freshDrawableId)
        freshDrawable.setBounds(0, 0, freshDrawable.minimumWidth, freshDrawable.minimumHeight)
        mTvCleanSystemSwitch!!.setCompoundDrawables(freshDrawable, null, null, null)
    }

    override fun updateAirPollutionStatus(city: String, pmNum: Int) {
        mTvCity!!.text = city
        mPmView!!.setPMBitmap(pmNum)
        mTvPmValue!!.text = if (pmNum > 0) pmNum.toString() else AppState.app.appContext.resources.getText(R.string.num121)
        mTvAirQualityTips!!.text = AirUtils.getPMText(pmNum)
    }

    override fun updateAirQualityCondition(status: Int) {
        if (!mKeepAirQualityLine) {
            if (status <= 0) {
                mIvAirQualityLine!!.visibility = View.GONE
            } else {
                mIvAirQualityLine!!.visibility = View.VISIBLE
            }
            when (status) {
                1 -> mIvAirQualityLine!!.setImageResource(R.drawable.fresh_line_1)
                2 -> mIvAirQualityLine!!.setImageResource(R.drawable.fresh_line_2)
                3 -> mIvAirQualityLine!!.setImageResource(R.drawable.fresh_line_3)
                4 -> mIvAirQualityLine!!.setImageResource(R.drawable.fresh_line_4)
                5 -> {
                    mIvAirQualityLine!!.setImageResource(R.drawable.fresh_line_5)
                    mKeepAirQualityLine = true
                }
            }
        }
    }

    override fun showAirQualityWarning(tipsTitle: String, tips: String) {}
}
