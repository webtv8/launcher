package com.hsae.d531mc.launcher.ui.utils
import com.hsae.d531mc.launcher.core.AppState
import com.hsae.d531mc.launcher.core.utils.IconStatusBean
import com.hsae.d531mc.launcher.core.utils.LogUtils
import android.os.Handler
import android.os.Message
import com.hsae.autosdk.usb.music.UsbMusicProxy
import com.hsae.autosdk.usb.photo.UsbPhotoProxy
import com.hsae.autosdk.usb.video.UsbVideoProxy
class UsbStatusManager {
    private var iconStatusBean: IconStatusBean = IconStatusBean.getInstance()
    private val mUsbStatusLisenterList = ArrayList<UsbStatusLisenter>()
    private val myHandler: Handler = object : Handler() {
        override fun handleMessage(msg: Message) {
            super.handleMessage(msg)
            when (msg.what) {
                UPDATE_USB_MUSIC -> {
                    LogUtils.i(TAG, "handleMessage(UPDATE_USB_MUSIC)：" + (msg.arg1 == 1))
                    iconStatusBean.hasUsbMusic = msg.arg1 == 1
                    for (ul in mUsbStatusLisenterList) {
                        ul.onUsbMusicChange()
                    }
                }
                UPDATE_MY_MUSIC -> {
                    LogUtils.i(TAG, "handleMessage(UPDATE_MY_MUSIC)：" + (msg.arg1 == 1))
                    iconStatusBean.hasMyMusic = msg.arg1 == 1
                    for (ul in mUsbStatusLisenterList) {
                        ul.onMyMusicChange()
                    }
                }
                UPDATE_USB_VIDEO -> {
                    LogUtils.i(TAG, "handleMessage(UPDATE_USB_VIDEO)：" + (msg.arg1 == 1))
                    iconStatusBean.hasUsbVideo = msg.arg1 == 1
                    for (ul in mUsbStatusLisenterList) {
                        ul.onUsbVideoChange()
                    }
                }
                UPDATE_USB_PHOTO -> {
                    LogUtils.i(TAG, "handleMessage(UPDATE_USB_PHOTO)：" + (msg.arg1 == 1))
                    iconStatusBean.hasUsbPhoto = msg.arg1 == 1
                    for (ul in mUsbStatusLisenterList) {
                        ul.onUsbPhotoChange()
                    }
                }
                UPDATE_MY_PHOTO -> {
                    LogUtils.i(TAG, "handleMessage(UPDATE_MY_PHOTO)：" + (msg.arg1 == 1))
                    iconStatusBean.hasMyPhoto = msg.arg1 == 1
                    for (ul in mUsbStatusLisenterList) {
                        ul.onMyPhotoChange()
                    }
                }
                UPDATE_MY_VIDEO -> {
                    LogUtils.i(TAG, "handleMessage(UPDATE_MY_VIDEO)：" + (msg.arg1 == 1))
                    iconStatusBean.hasMyVideo = msg.arg1 == 1
                    for (ul in mUsbStatusLisenterList) {
                        ul.onMyVideoChange()
                    }
                }
                UPDATE_IGN_STATUS -> {
                    LogUtils.i(TAG, "handleMessage(UPDATE_IGN_STATUS)：" + msg.arg1)
                    iconStatusBean.ignStatus = msg.arg1
                    for (ul in mUsbStatusLisenterList) {
                        ul.onIgnStatusChange()
                    }
                }
            }
        }
    }

    init {
        iconStatusBean = IconStatusBean.getInstance()
        iconStatusBean.ignStatus = if (AppState.app.getIgnStatus()) 2 else 0
    }

    fun updateUsbMusicStatus(hasUsbMusic: Boolean) {
        LogUtils.d(TAG, "updateUsbMusicStatus() hasUsbMusic == $hasUsbMusic")
        myHandler.obtainMessage(UPDATE_USB_MUSIC, if (hasUsbMusic) 1 else 0, 0).sendToTarget()
    }

    fun updateMyMusicStatus(hasMyMusic: Boolean) {
        LogUtils.d(TAG, "updateMyMusicStatus() hasMyMusic == $hasMyMusic")
        myHandler.obtainMessage(UPDATE_MY_MUSIC, if (hasMyMusic) 1 else 0, 0).sendToTarget()
    }

    fun updateUsbVideoStatus(hasUsbVideo: Boolean) {
        LogUtils.d(TAG, "updateUsbVideoStatus() hasUsbVideo == $hasUsbVideo")
        myHandler.obtainMessage(UPDATE_USB_VIDEO, if (hasUsbVideo) 1 else 0, 0).sendToTarget()
    }

    fun updateMyVideoStatus(hasMyVideo: Boolean) {
        LogUtils.d(TAG, "updateMyVideoStatus() hasMyVideo == $hasMyVideo")
        myHandler.obtainMessage(UPDATE_MY_VIDEO, if (hasMyVideo) 1 else 0, 0).sendToTarget()
    }

    fun updateUsbPhotoStatus(hasUsbPhoto: Boolean) {
        LogUtils.d(TAG, "updateUsbPhotoStatus() hasUsbPhoto == $hasUsbPhoto")
        myHandler.obtainMessage(UPDATE_USB_PHOTO, if (hasUsbPhoto) 1 else 0, 0).sendToTarget()
    }

    fun updateMyPhotoStatus(hasMyPhoto: Boolean) {
        LogUtils.d(TAG, "updateMyPhotoStatus() hasMyPhoto == $hasMyPhoto")
        myHandler.obtainMessage(UPDATE_MY_PHOTO, if (hasMyPhoto) 1 else 0, 0).sendToTarget()
    }

    fun updateIGNStatus(ignStatus: Int) {
        LogUtils.d(TAG, "updateIGNStatus() ignStatus == $ignStatus")
        myHandler.obtainMessage(UPDATE_IGN_STATUS, ignStatus, 0).sendToTarget()
    }

    fun registerUsbStatusLisenter(listener: UsbStatusLisenter) {
        LogUtils.d(TAG, "registerUsbStatusLisenter: " + listener.javaClass.simpleName)
        if (!mUsbStatusLisenterList.contains(listener)) {
            LogUtils.d(TAG, "registerUsbStatusLisenter: add ok:" + listener.javaClass.simpleName)
            mUsbStatusLisenterList.add(listener)
        } else {
            LogUtils.e(TAG, "registerUsbStatusLisenter: add failed:" + listener.javaClass.simpleName)
        }
    }

    fun unregisterUsbStatusLisenter(listener: UsbStatusLisenter) {
        LogUtils.d(TAG, "unregisterUsbStatusLisenter: ")
        if (mUsbStatusLisenterList.contains(listener)) {
            mUsbStatusLisenterList.remove(listener)
        }
    }

    interface UsbStatusLisenter {
        fun onIgnStatusChange()

        fun onMyMusicChange()

        fun onMyPhotoChange()

        fun onMyVideoChange()

        fun onUsbMusicChange()

        fun onUsbPhotoChange()

        fun onUsbVideoChange()
    }

    companion object {
        private const val UPDATE_USB_MUSIC = 10
        private const val UPDATE_MY_MUSIC = 11
        private const val UPDATE_USB_VIDEO = 12
        private const val UPDATE_USB_PHOTO = 13
        private const val UPDATE_MY_PHOTO = 14
        private const val UPDATE_MY_VIDEO = 15
        private const val UPDATE_IGN_STATUS = 16

        private const val TAG = "UsbStatusManager"
        private var instance: UsbStatusManager? = null

        @JvmStatic
        fun getInstance(): UsbStatusManager {
            if (instance == null) {
                instance = UsbStatusManager()
            }
            return instance!!
        }
    }
}
