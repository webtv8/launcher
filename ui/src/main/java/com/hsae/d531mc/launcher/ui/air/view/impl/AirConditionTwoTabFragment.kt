package com.hsae.d531mc.launcher.ui.air.view.impl
import com.hsae.d531mc.launcher.ui.air.presenter.impl.AirConditionPresenterImpl
import com.hsae.d531mc.launcher.ui.air.view.AirConditionerActivity
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
class AirConditionTwoTabFragment : AirConditionBaseFragment() {
    private val TAG = "AirConditionTwoTabFragment"

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        val ctx = activity
        val presenter = AirConditionPresenterImpl.getInstance()
        mContext = ctx
        mAirConditionPresenter = presenter
        val view = AirConditionViewImpl(ctx, AirConditionViewImpl.ViewType.FullView, container, presenter!!, 2)
        mView = view
        presenter!!.addView(view)
        presenter.onViewCreate()
        (activity as AirConditionerActivity).setAirConditionView(view)
        return view.getView()
    }
}
