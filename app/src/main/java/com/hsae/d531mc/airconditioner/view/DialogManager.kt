package com.hsae.d531mc.airconditioner.view

import android.content.Context
import android.os.Handler
import android.os.RemoteException
import com.hsae.autosdk.air.Air
import com.hsae.d531mc.launcher.LauncherApplication
import com.hsae.d531mc.launcher.R
import com.hsae.d531mc.launcher.utils.LogUtils

class DialogManager private constructor() {
    private var mDiagnosisDialog: Su2CustomDialog? = null
    private var mHandler: Handler? = null
    private var mTipsDialog: TipsDialog? = null
    private var mbAlreadyShowTips: Boolean = false
    private var mAirConditionDiagnosing = false
    private var mSeatDiagnosing = false
    private val TAG = javaClass.getSimpleName()
    private val mRunnableDismissDialog = Runnable {
        if (mDiagnosisDialog!!.isShowing()) {
            mDiagnosisDialog!!.dismiss()
        }
    }
    private val mRunnableDismissTipsDialog = Runnable {
        if (mTipsDialog!!.isShowing()) {
            mTipsDialog!!.dismiss()
            LogUtils.d(TAG, "mRunnableDismissTipsDialog() -> mTipsDialog.dismiss()!")
        } else {
            LogUtils.d(TAG, "mRunnableDismissTipsDialog() -> mTipsDialog is not showing!")
        }
    }
    private val mContext: Context = LauncherApplication.getInstance()!!

    fun getTipsDialog(handler: Handler, strContent: String): TipsDialog {
        mHandler = handler
        if (mTipsDialog == null) {
            mTipsDialog = TipsDialog(mContext, R.style.TipsDialog)
            LogUtils.d(TAG, "getTipsDialog() -> new TipsDialog(...)!")
        }
        mTipsDialog!!.setContentTxt(strContent)
        if (mHandler != null) {
            mHandler!!.removeCallbacks(mRunnableDismissTipsDialog)
            mHandler!!.postDelayed(mRunnableDismissTipsDialog, 3000L)
        } else {
            LogUtils.d(TAG, "getTipsDialog() -> mHandler == null!")
        }
        if (!mTipsDialog!!.isShowing()) {
            mTipsDialog!!.show()
            LogUtils.d(TAG, "getTipsDialog() -> mTipsDialog.show()!")
        }
        return mTipsDialog!!
    }

    fun getDialog(handler: Handler, strContent: String): Su2CustomDialog {
        if (mDiagnosisDialog == null) {
            mDiagnosisDialog = Su2CustomDialog(mContext)
        }
        mDiagnosisDialog!!.setmDismissAfterClick(true)
        mDiagnosisDialog!!.setContentCenter()
        mDiagnosisDialog!!.setBtLayoutVisible(false)
        mDiagnosisDialog!!.setTitleTxt(null)
        mDiagnosisDialog!!.setTitleTxt("温馨提示")
        mDiagnosisDialog!!.setContentTxt(strContent)
        mHandler = handler
        if (mHandler != null) {
            mHandler!!.removeCallbacks(mRunnableDismissDialog)
            mHandler!!.postDelayed(mRunnableDismissDialog, 3000L)
        }
        if (mDiagnosisDialog != null && !mDiagnosisDialog!!.isShowing()) {
            mDiagnosisDialog!!.show()
        }
        return mDiagnosisDialog!!
    }

    fun getDiagnosisDialog(): Su2CustomDialog {
        if (mDiagnosisDialog == null) {
            mDiagnosisDialog = Su2CustomDialog(mContext)
        }
        if (mHandler != null) {
            mHandler!!.removeCallbacks(mRunnableDismissDialog)
        }
        mDiagnosisDialog!!.setmDismissAfterClick(false)
        mDiagnosisDialog!!.setContentCenter()
        mDiagnosisDialog!!.setRightBtnTitle(mContext.getString(R.string.close))
        mDiagnosisDialog!!.setOnDialogBtnListener(object : Su2CustomDialog.OnDialogBtnListener {
            override fun onLeftBtnClick() {
                mDiagnosisDialog!!.setCenBtnTitle(null)
                if (mAirConditionDiagnosing) {
                    mAirConditionDiagnosing = false
                    mSeatDiagnosing = true
                    mDiagnosisDialog!!.setTitleTxt(mContext.getString(R.string.seat_diagnosis))
                    mDiagnosisDialog!!.setLeftBtnTitle(mContext.getString(R.string.air_conditioning_diagnosis))
                } else {
                    mSeatDiagnosing = false
                    mAirConditionDiagnosing = true
                    mDiagnosisDialog!!.setTitleTxt(mContext.getString(R.string.air_conditioning_diagnosis))
                    mDiagnosisDialog!!.setLeftBtnTitle(mContext.getString(R.string.seat_diagnosis))
                }
                try {
                    Air.getInstance().toggleACDiagRequest(mAirConditionDiagnosing)
                    Air.getInstance().seatDiagRequest((if (mSeatDiagnosing) 1 else 0).toByte())
                } catch (e: RemoteException) {
                    e.printStackTrace()
                }
                mDiagnosisDialog!!.setContentTxt(mContext.getString(R.string.diagnosing))
            }

            override fun onCenBtnClick() {
                mSeatDiagnosing = true
                mAirConditionDiagnosing = false
                try {
                    Air.getInstance().toggleACDiagRequest(mAirConditionDiagnosing)
                    Air.getInstance().seatDiagRequest((if (mSeatDiagnosing) 1 else 0).toByte())
                } catch (e: RemoteException) {
                    e.printStackTrace()
                }
                mDiagnosisDialog!!.setCenBtnTitle(null)
                mDiagnosisDialog!!.setTitleTxt(mContext.getString(R.string.seat_diagnosis))
                mDiagnosisDialog!!.setContentTxt(mContext.getString(R.string.diagnosing))
            }

            override fun onRightBtnClick() {
                mSeatDiagnosing = false
                mAirConditionDiagnosing = false
                try {
                    Air.getInstance().toggleACDiagRequest(mAirConditionDiagnosing)
                    Air.getInstance().seatDiagRequest((if (mSeatDiagnosing) 1 else 0).toByte())
                } catch (e: RemoteException) {
                    e.printStackTrace()
                }
                mDiagnosisDialog!!.dismiss()
            }
        })
        mDiagnosisDialog!!.setBtLayoutVisible(true)
        mDiagnosisDialog!!.setTitleTxt(mContext.getString(R.string.diagnosis))
        mDiagnosisDialog!!.setContentTxt(mContext.getString(R.string.select_diagnosis_items))
        mDiagnosisDialog!!.setLeftBtnTitle(mContext.getString(R.string.air_conditioning_diagnosis))
        mDiagnosisDialog!!.setCenBtnTitle(mContext.getString(R.string.seat_diagnosis))
        return mDiagnosisDialog!!
    }

    fun setDiagnosisResult(type: Int, result: String): Boolean {
        if (mDiagnosisDialog == null || !mDiagnosisDialog!!.isShowing()) {
            return false
        }
        if ((type != 1 || !mAirConditionDiagnosing) && (type != 2 || !mSeatDiagnosing)) {
            return false
        }
        mDiagnosisDialog!!.setContentTxt(mContext.getString(R.string.diagnostic_result) + result)
        return true
    }

    companion object {
        private var mDialogManager: DialogManager? = null

        @JvmStatic
        fun getInstance(): DialogManager {
            if (mDialogManager == null) {
                mDialogManager = DialogManager()
            }
            return mDialogManager!!
        }
    }
}
