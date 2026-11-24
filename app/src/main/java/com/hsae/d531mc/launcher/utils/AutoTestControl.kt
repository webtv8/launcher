package com.hsae.d531mc.launcher.utils

import android.content.Context
import android.content.Intent
import android.database.ContentObserver
import android.location.GpsSatellite
import android.location.GpsStatus
import android.location.LocationManager
import android.os.Handler
import android.os.RemoteException
import android.os.ServiceManager
import android.provider.Settings
import com.hsae.autosdk.autotest.AutomationSoundTestListener
import com.hsae.autosdk.autotest.AutomationTest
import com.hsae.autosdk.autotest.AutomationTestListener
import com.hsae.autosdk.autotest.IAutomationTest
import com.hsae.d531mc.launcher.LauncherApplication
import com.hsae.d531mc.launcher.R

class AutoTestControl private constructor(context: Context?) {
    private val TAG: String = javaClass.simpleName
    private val LAUNCHER_PACKAGE = "com.hsae.d531mc.launcher"
    private val LAUNCHER_CLASS = "com.hsae.d531mc.launcher.LauncherActivity"
    private val AUTO_TEST_ENABLE = true
    private val MSG_GPS_ON_EVENT = 10
    private val MSG_GPS_OFF_EVENT = 11

    private var mContext: Context? = context
    private var mLocationManager: LocationManager? = null
    private var mbAutoTestRunning: Boolean = false
    private var mbGpsListnerOk: Boolean = false

    private val mHandler: Handler = Handler { msg ->
        when (msg.what) {
            MSG_GPS_ON_EVENT -> {
                if (mLocationManager == null) {
                    mLocationManager = mContext!!.getSystemService("location") as LocationManager
                }
                if (!mbGpsListnerOk && mLocationManager != null) {
                    mLocationManager!!.addGpsStatusListener(mGpsStatusListener)
                    mbGpsListnerOk = true
                }
                false
            }
            MSG_GPS_OFF_EVENT -> {
                if (mbGpsListnerOk && mLocationManager != null) {
                    mLocationManager!!.removeGpsStatusListener(mGpsStatusListener)
                    mbGpsListnerOk = false
                }
                false
            }
            else -> false
        }
    }

    private val mRunnableSendSatellitesNum = Runnable {
        if (LauncherApplication.getInstance()!!.getSatellitesCountInChild() != -1) {
            AutomationTest.getInstance()
                .sendGpsInfo(LauncherApplication.getInstance()!!.getSatellitesCountInChild().toByte())
            LogUtils.d(
                TAG,
                "onGpsSatelliteNumRequest() -> sendGpsInfo(" + LauncherApplication.getInstance()!!.getSatellitesCountInChild() + ")!"
            )
        } else {
            AutomationTest.getInstance().sendGpsInfo(0.toByte())
            LogUtils.d(TAG, "onGpsSatelliteNumRequest() -> miSatellitesCountInChild == -1")
        }
    }

    private val mGpsStatusListener = GpsStatus.Listener { event ->
        when (event) {
            GpsStatus.GPS_EVENT_SATELLITE_STATUS -> {
                LogUtils.d(TAG, "GpsStatus.Listener() -> GPS_EVENT_SATELLITE_STATUS!")
                if (LauncherApplication.getInstance()!!.getChildHandler() != null) {
                    val childHandler = LauncherApplication.getInstance()!!.getChildHandler()
                    childHandler!!.removeMessages(17)
                    childHandler.obtainMessage(17, getSatelliteNum(), 0).sendToTarget()
                }
            }
            else -> LogUtils.w("TAG", "onGpsStatusChanged(...) -> default!")
        }
    }

    private val mGpsContentObserver: ContentObserver = object : ContentObserver(null) {
        override fun onChange(selfChange: Boolean) {
            super.onChange(selfChange)
            LogUtils.d(TAG, "mGpsContentObserver() -> onChange($selfChange)!")
            if (mHandler != null) {
                mHandler.removeCallbacks(mRunnableCycleUploadSatellitesNum)
                if (mLocationManager!!.isProviderEnabled("gps")) {
                    LogUtils.i(TAG, "mGpsContentObserver() -> GPS open!")
                    mHandler.removeMessages(MSG_GPS_ON_EVENT)
                    mHandler.sendEmptyMessage(MSG_GPS_ON_EVENT)
                    mRunnableCycleUploadSatellitesNum.run()
                    return
                }
                LogUtils.w(TAG, "mGpsContentObserver() -> GPS not on!")
                mHandler.removeMessages(MSG_GPS_OFF_EVENT)
                mHandler.sendEmptyMessage(MSG_GPS_OFF_EVENT)
            }
        }
    }

    private val mAutoTestOtherListener = object : AutomationTest.AutoTestOtherListener {
        override fun onGpsVersionInfoRequest() {}

        override fun onGpsSatelliteNumRequest() {
            LogUtils.d(TAG, "onGpsSatelliteNumRequest()")
            uploadSatellitesNum()
        }
    }

    private val mAutomationSoundTestListener = object : AutomationSoundTestListener() {
        @Throws(RemoteException::class)
        override fun switchSourceInterface(type: Int, action: Int) {
            super.switchSourceInterface(type, action)
            LogUtils.d(TAG, "switchSourceInterface($type,$action)，Thread.getId()：" + Thread.currentThread().id)
            mHandler.post {
                if (type == 2) {
                    if (action == 0) {
                        LogUtils.d(TAG, "openGps() -> Open!")
                        startGPSApp(true)
                    } else {
                        LogUtils.d(TAG, "openGps() -> Close!")
                        startGPSApp(false)
                    }
                }
            }
        }
    }

    private val mAutomationTestListener = object : AutomationTestListener() {
        override fun onAutoTestStatusChange(status: Boolean) {
            super.onAutoTestStatusChange(status)
            LogUtils.i(TAG, "onAutoTestStatusChange(...) -> status:$status")
            mHandler.post {
                LauncherApplication.getInstance()!!.setAutoTestStart(status)
                startAutoTest(status)
            }
        }

        @Throws(RemoteException::class)
        override fun ongetSvmToMap(data: Int) {
            super.ongetSvmToMap(data)
        }
    }

    private val mRunnableCycleUploadSatellitesNum: Runnable = object : Runnable {
        override fun run() {
            uploadSatellitesNum()
            mHandler.postDelayed(this, 1000L)
        }
    }

    private val mRunnableRegistListener = object : Runnable {
        override fun run() {
            if (isAutomationTestReady()) {
                LogUtils.i(TAG, "mRunnableRegistListener() -> registerListener(AutomationTestListener) ok!")
                AutomationTest.getInstance().registerListener(mAutomationTestListener)
            } else {
                LogUtils.w(TAG, "mRunnableRegistListener() -> postDelayed(500)!")
                mHandler.postDelayed(this, 500L)
            }
        }
    }

    fun init(): Boolean {
        if (mContext == null) {
            return false
        }
        mRunnableRegistListener.run()
        LauncherApplication.getInstance()!!.setAutoTestBroadcastMessageListener(object : LauncherApplication.AutoTestBroadcastMessageListener {
            override fun onAutoTestBroadcastReceiver(iType: Int, iCmd: Int) {
                LogUtils.i(TAG, "onAutoTestBroadcastReceiver() -> iType:$iType,iCmd:$iCmd")
                when (iType) {
                    1 -> startGPSApp(iCmd == 1)
                    2 -> startAutoTest(iCmd == 1)
                }
            }
        })
        return true
    }

    private fun getSatelliteNum(): Int {
        var iCount = 0
        var gpsStatus: GpsStatus? = null
        if (mLocationManager != null) {
            gpsStatus = mLocationManager!!.getGpsStatus(null)
        }
        if (gpsStatus == null) {
            LogUtils.e(TAG, "getSatelliteNum(...) -> gpsStatus == null!")
        } else {
            val iMaxSatellites = gpsStatus.maxSatellites
            val iters = gpsStatus.satellites.iterator()
            if (iters == null) {
                LogUtils.e(TAG, "getSatelliteNum(...) -> iters == null!")
            } else {
                iCount = 0
                while (iters.hasNext() && iCount <= iMaxSatellites) {
                    val s: GpsSatellite = iters.next()
                    val snr = s.snr
                    if (snr != 0.0f) {
                        iCount++
                        LogUtils.d(TAG, "getSatelliteNum(...) -> ,Snr:$snr,iCount+1:$iCount")
                    } else {
                        LogUtils.d(TAG, "getSatelliteNum(...) -> Snr:0.0,iCount-1:$iCount")
                    }
                }
                LogUtils.d(TAG, "getSatelliteNum(...) -> Current total number of satellites:$iCount")
            }
        }
        return iCount
    }

    private fun startActivity(strPackage: String, strClass: String): Boolean {
        return if (mContext != null) {
            val intent = Intent()
            intent.flags = 270532608
            intent.setClassName(strPackage, strClass)
            LauncherUtils.startActivityAsCurrentUser(mContext, intent)
            LogUtils.d(TAG, "startActivity() -> Finished!")
            true
        } else {
            LogUtils.e(TAG, "startBaiMapApp() -> Failed!")
            false
        }
    }

    private fun startGPSApp(open: Boolean) {
        if (open) {
            startActivity(
                mContext!!.resources.getString(R.string.baidumap_package_name),
                mContext!!.resources.getString(R.string.baidumap_class_name)
            )
            LauncherApplication.getInstance()!!.sendOpenGpsRespond(true)
        } else {
            startActivity(LAUNCHER_PACKAGE, LAUNCHER_CLASS)
            LauncherApplication.getInstance()!!.sendOpenGpsRespond(false)
        }
    }

    private fun startAutoTest(status: Boolean) {
        if (status) {
            AutomationTest.getInstance().registerAutoTestOtherListener(mAutoTestOtherListener)
            AutomationTest.getInstance().registerSoundListener(mAutomationSoundTestListener)
            mLocationManager = mContext!!.getSystemService("location") as LocationManager
            if (mLocationManager == null || !mLocationManager!!.isProviderEnabled("gps")) {
                LogUtils.e(TAG, "startAutoTest() -> GPS not on!")
            } else {
                mLocationManager!!.addGpsStatusListener(mGpsStatusListener)
                mRunnableCycleUploadSatellitesNum.run()
                LogUtils.i(TAG, "startAutoTest() -> mRunnableCycleUploadSatellitesNum.run()!")
                mbGpsListnerOk = true
            }
            mContext!!.contentResolver.registerContentObserver(
                Settings.Secure.getUriFor("location_providers_allowed"), false, mGpsContentObserver
            )
            LogUtils.i(TAG, "startAutoTest() -> registerContentObserver(...)!")
            mbAutoTestRunning = true
            return
        }
        if (mbAutoTestRunning) {
            AutomationTest.getInstance().unregisterAutoTestOtherListener(mAutoTestOtherListener)
            AutomationTest.getInstance().unRegisterSoundListener(mAutomationSoundTestListener)
            mbAutoTestRunning = false
            LogUtils.i(TAG, "startAutoTest() -> unregisterListener(listener)!")
            mContext!!.contentResolver.unregisterContentObserver(mGpsContentObserver)
            mHandler.removeCallbacks(mRunnableCycleUploadSatellitesNum)
        }
        if (mbGpsListnerOk) {
            if (mLocationManager != null) {
                mLocationManager!!.removeGpsStatusListener(mGpsStatusListener)
            }
            mbGpsListnerOk = false
        }
    }

    private fun uploadSatellitesNum() {
        LauncherApplication.getInstance()!!.removeChildThreadRunnable(mRunnableSendSatellitesNum)
        LauncherApplication.getInstance()!!.runInChildThread(mRunnableSendSatellitesNum)
    }

    private fun isAutomationTestReady(): Boolean {
        // ServiceManager 已由 framework-patch.jar 提供编译桩，直接引用
        val binder = ServiceManager.getService("com.hsae.auto.IAUTOMATION_TEST_BINDER")
        return IAutomationTest.Stub.asInterface(binder as android.os.IBinder?) != null
    }

    fun destory(): Boolean {
        startAutoTest(false)
        if (mContext != null) {
            mContext = null
        }
        LauncherApplication.getInstance()!!.setAutoTestBroadcastMessageListener(null)
        AutomationTest.getInstance().unRegisterListener(mAutomationTestListener)
        mHandler.removeCallbacks(mRunnableCycleUploadSatellitesNum)
        return false
    }

    companion object {
        private var mInstance: AutoTestControl? = null

        @JvmStatic
        fun getInstance(context: Context?): AutoTestControl {
            if (mInstance == null) {
                mInstance = AutoTestControl(context)
            }
            return mInstance!!
        }
    }
}
