package com.hsae.d531mc.launcher.ui.air.view.impl
import com.hsae.d531mc.launcher.ui.air.presenter.impl.AirCleanPresenterImpl
import com.hsae.d531mc.launcher.ui.air.presenter.impl.AirConditionPresenterImpl
import com.hsae.d531mc.launcher.ui.air.view.AirConditionerActivity
import com.hsae.d531mc.launcher.ui.utils.LauncherUtils
import com.hsae.d531mc.launcher.core.utils.LogUtils
import android.app.Activity
import android.os.Bundle
import android.support.v4.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
open class AirConditionBaseFragment : Fragment() {
    private val TAG = "AirConditionBaseFragment"
    var mAirCleanPresenter: AirCleanPresenterImpl? = null
    var mAirConditionPresenter: AirConditionPresenterImpl? = null
    var mContext: Activity? = null
    private var mFragmentStateChangedListener: FragmentStateChangedListener? = null
    var mView: AirConditionViewImpl? = null

    interface FragmentStateChangedListener {
        fun onFragmentStateChanged(i: Int)
    }

    fun getAirConditionViewImpl(): AirConditionViewImpl? {
        return mView
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        val ctx = activity
        val presenter = AirConditionPresenterImpl.getInstance()
        mContext = ctx
        mAirConditionPresenter = presenter
        val view = AirConditionViewImpl(ctx, AirConditionViewImpl.ViewType.FullView, container, presenter!!, 0)
        mView = view
        presenter!!.addView(view)
        presenter.onViewCreate()
        (activity as AirConditionerActivity).setAirConditionView(view)
        if (mFragmentStateChangedListener != null) {
            mFragmentStateChangedListener!!.onFragmentStateChanged(1)
        }
        return view.getView()
    }

    override fun onResume() {
        LogUtils.d("AirConditionBaseFragment", "onResume() +++")
        mAirConditionPresenter?.onViewResume()
        mView?.setViewShowing(true)
        if (mFragmentStateChangedListener != null) {
            mFragmentStateChangedListener!!.onFragmentStateChanged(2)
        } else if (activity != null) {
            LogUtils.i("AirConditionBaseFragment", "onResume() -> onFragmentResumeState()!")
            (activity as AirConditionerActivity).onFragmentResumeState(this)
        }
        super.onResume()
    }

    override fun onPause() {
        super.onPause()
        mAirConditionPresenter?.onViewPause()
    }

    override fun onStop() {
        super.onStop()
        LogUtils.d("AirConditionBaseFragment", "onStop() +++")
        mView?.setViewShowing(false)
        if (mFragmentStateChangedListener != null) {
            mFragmentStateChangedListener!!.onFragmentStateChanged(3)
        }
    }

    override fun onDestroy() {
        LogUtils.d("AirConditionBaseFragment", "onDestroy() +++")
        mAirConditionPresenter?.let {
            it.onViewDestroy()
            it.removeView(mView!!)
        }
        if (LauncherUtils.isHighConfigurationCar()) {
            LogUtils.d("AirConditionBaseFragment", "onDestroy() -> isHighConfigurationCar() == true!")
            mAirCleanPresenter?.removeView(mView!!)
        }
        mContext = null
        mAirConditionPresenter = null
        mView = null
        mAirCleanPresenter = null
        super.onDestroy()
    }

    fun setFragmentStateChangedListener(listener: FragmentStateChangedListener?) {
        mFragmentStateChangedListener = listener
    }
}
