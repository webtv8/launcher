package com.hsae.d531mc.launcher.core.air.presenter
import android.os.CountDownTimer
import android.util.Log

class AirCleanStatusManager private constructor() {
    private var mAirCleanStatus = 0
    private var mAirCleanProgress = -1
    private val AIR_CLEAN_MAX_PROGRESS = 5
    private val mListenerList = ArrayList<AirCleanStatusChangeListener>()
    private val mAirCleanCountDown = AirCleanCountDown()

    internal inner class AirCleanCountDown : CountDownTimer(S_AIR_CLEAN_TOTAL_TIME, S_AIR_CLEAN_UPDATE_INTERVAL) {
        override fun onTick(millisUntilFinished: Long) {
            setAirCleanProgress((((S_AIR_CLEAN_TOTAL_TIME - millisUntilFinished) / S_AIR_CLEAN_UPDATE_INTERVAL) + 0.5).toInt())
            if (mAirCleanProgress >= 3 && mAirCleanProgress <= 5) {
                setAirCleanStatus(2)
            }
        }

        override fun onFinish() {
            setAirCleanProgress(5)
            setAirCleanProgress(0)
        }
    }

    interface AirCleanStatusChangeListener {
        fun onProgressChange(i: Int)

        fun onStatusChange(i: Int)
    }

    inner class AirCleanCountDownRemoved

    fun notiOpen(): Int {
        if (mAirCleanStatus == 0) {
            setAirCleanStatus(2)
            mAirCleanCountDown.start()
        }
        return mAirCleanStatus
    }

    fun notiClose() {
        if (mAirCleanStatus != 0) {
            mAirCleanCountDown.cancel()
            setAirCleanStatus(0)
            setAirCleanProgress(0)
        }
    }

    fun getToggleStatus(): Boolean {
        return mAirCleanStatus != 0
    }

    fun getStatus(): Int {
        return mAirCleanStatus
    }

    fun getCleanProgress(): Int {
        return mAirCleanProgress
    }

    fun addStatusChangeListener(listener: AirCleanStatusChangeListener) {
        if (!mListenerList.contains(listener)) {
            mListenerList.add(listener)
        }
    }

    fun removeStatusChangeListener(listener: AirCleanStatusChangeListener) {
        mListenerList.remove(listener)
    }

    private fun setAirCleanStatus(status: Int) {
        if (mAirCleanStatus != status) {
            mAirCleanStatus = status
            for (listener in mListenerList) {
                listener.onStatusChange(mAirCleanStatus)
            }
        }
    }

    private fun setAirCleanProgress(progress: Int) {
        if (mAirCleanProgress != progress) {
            mAirCleanProgress = progress
            Log.d("AIR_CLEAN", "Air Clean Progress=$mAirCleanProgress")
            for (listener in mListenerList) {
                listener.onProgressChange(mAirCleanProgress)
            }
        }
    }

    companion object {
        private const val S_AIR_CLEAN_TOTAL_TIME = 296000L
        private const val S_AIR_CLEAN_UPDATE_INTERVAL = 59000L
        private var mInstance: AirCleanStatusManager? = null

        @JvmStatic
        fun getInstance(): AirCleanStatusManager {
            if (mInstance == null) {
                mInstance = AirCleanStatusManager()
            }
            return mInstance!!
        }
    }
}
