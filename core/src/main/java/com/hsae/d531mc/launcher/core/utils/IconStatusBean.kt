package com.hsae.d531mc.launcher.core.utils
class IconStatusBean private constructor() {
    var hasUsbMusic: Boolean = false
    var hasMyMusic: Boolean = false
    var hasUsbVideo: Boolean = false
    var hasMyVideo: Boolean = false
    var hasUsbPhoto: Boolean = false
    var hasMyPhoto: Boolean = false
    var ignStatus: Int = 0
    var cameraType: Int = -1
    var svmStatus: Int = -1
    private var videoEnable: Boolean = false
    private var photoEnable: Boolean = false
    private var ignEnable: Boolean = false
    private var svmEnable: Boolean = false

    val isVideoEnable: Boolean
        get() {
            videoEnable = hasUsbVideo || hasMyVideo
            return videoEnable
        }

    val isPhotoEnable: Boolean
        get() {
            photoEnable = hasUsbPhoto || hasMyPhoto
            return photoEnable
        }

    val isIgnEnable: Boolean
        get() {
            ignEnable = ignStatus == 2
            return ignEnable
        }

    val isSvmEnable: Boolean
        get() {
            svmEnable = cameraType == 2 && ignEnable &&
                (svmStatus == 4 || svmStatus == 5 || svmStatus == 6 || svmStatus == 7)
            return svmEnable
        }

    companion object {
        @Volatile
        private var instance: IconStatusBean? = null

        @JvmStatic
        fun getInstance(): IconStatusBean {
            if (instance == null) {
                synchronized(IconStatusBean::class.java) {
                    if (instance == null) {
                        instance = IconStatusBean()
                    }
                }
            }
            return instance!!
        }
    }
}
