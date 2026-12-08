package com.hsae.d531mc.launcher.ui.air.common

import android.content.Context
import android.content.Intent
import com.hsae.autosdk.settings.AutoSettings
import com.hsae.autosdk.viewmontior.ViewMontiorProxy
import com.hsae.d531mc.launcher.core.AppState
import com.hsae.d531mc.launcher.core.air.presenter.IAirConditionPresenter
import com.hsae.d531mc.launcher.core.utils.LogUtils
import com.hsae.d531mc.launcher.ui.R
import com.hsae.d531mc.launcher.ui.utils.LauncherUtils

/** 旧弹条点击与新悬浮条长按共用的空调页面打开流程。 */
class AirConditionPageNavigator(
    private val context: Context,
    private val presenter: IAirConditionPresenter,
    private val currentWindLevel: () -> Int
) {
    private var openAirConditionSource = ""
    private val openAirConditionRunnable = Runnable {
        LogUtils.i(TAG, "$openAirConditionSource -> delayed onViewChangeWindSpeedLevel(1)")
        presenter.onViewChangeWindSpeedLevel(1)
    }

    fun hideDropList() {
        context.sendBroadcast(Intent("android.intent.action.HIDE_DROP_LIST"))
    }

    /** 调用前由入口检查控件是否可用并收起下拉列表；提示音在此处统一播放一次。 */
    fun openPage(pageIndex: Int, enableAC: Boolean, source: String): Boolean {
        val windLevel = currentWindLevel()
        LogUtils.i(
            TAG, "$source -> viewType=VIEW_TYPE_AC_CONTROL_PANEL(${IAirConditionPresenter.VIEW_TYPE_AC_CONTROL_PANEL}), " +
                "pageIndex=${pageName(pageIndex)}($pageIndex), windLevel=$windLevel, enableAC=$enableAC"
        )
        val openingAC = enableAC && windLevel <= 0
        if (openingAC) {
            openAirConditionSource = source
            AppState.getHandler()!!.removeCallbacks(openAirConditionRunnable)
            AppState.getHandler()!!.postDelayed(openAirConditionRunnable, OPEN_AC_DELAY_MS)
            LogUtils.i(TAG, "$source -> schedule wind level 1 in ${OPEN_AC_DELAY_MS}ms")
        }
        AutoSettings.getInstance().SetBeepAction()
        if (isCameraBlocking(source)) {
            // 与旧入口一致：本次已安排开启空调时，不再显示影像占用提示。
            if (!openingAC) {
                LauncherUtils.showNoTitleOsd(context.resources.getString(R.string.hsae_camera_screen_toast))
                LogUtils.i(TAG, "$source -> show camera screen toast")
            }
            LogUtils.w(TAG, "$source -> page switch blocked by camera")
            return false
        }
        val switched = presenter.onSwitchViewPage(
            IAirConditionPresenter.VIEW_TYPE_AC_CONTROL_PANEL, pageIndex, false
        )
        LogUtils.i(TAG, "$source -> onSwitchViewPage(${pageName(pageIndex)}($pageIndex)), result=$switched")
        return switched
    }

    private fun isCameraBlocking(source: String): Boolean {
        val monitor = ViewMontiorProxy.getInstance()
        if (monitor.isReversing()) {
            LogUtils.i(TAG, "$source -> isReversing=true")
            return true
        }
        if (monitor.AhdOrSvmIsShow()) {
            if (!monitor.closeAndAndSvm()) {
                LogUtils.i(TAG, "$source -> camera has priority, cannot close AHD/SVM")
                return true
            }
            LogUtils.i(TAG, "$source -> closed AHD/SVM, continue page switch")
        }
        return false
    }

    fun onDestroy() {
        AppState.getHandler()?.removeCallbacks(openAirConditionRunnable)
    }

    private fun pageName(pageIndex: Int): String = when (pageIndex) {
        IAirConditionPresenter.VIEW_INDEX_AC_PAGE -> "VIEW_INDEX_AC_PAGE"
        IAirConditionPresenter.VIEW_INDEX_LEFT_SEAT_PAGE -> "VIEW_INDEX_LEFT_SEAT_PAGE"
        IAirConditionPresenter.VIEW_INDEX_RIGHT_SEAT_PAGE -> "VIEW_INDEX_RIGHT_SEAT_PAGE"
        IAirConditionPresenter.VIEW_INDEX_SEAT_RL_SEAT_PAGE -> "VIEW_INDEX_SEAT_RL_SEAT_PAGE"
        IAirConditionPresenter.VIEW_INDEX_SEAT_RR_SEAT_PAGE -> "VIEW_INDEX_SEAT_RR_SEAT_PAGE"
        IAirConditionPresenter.VIEW_INDEX_SEAT_DEFAULT_PAGE -> "VIEW_INDEX_SEAT_DEFAULT_PAGE"
        else -> "unknown"
    }

    companion object {
        private const val TAG = "AirConditionPageNavigator"
        private const val OPEN_AC_DELAY_MS = 400L
    }
}
