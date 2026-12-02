package com.hsae.d531mc.launcher.core.utils
import android.util.Log

object LogUtils {
    private const val LOG_LEVEL = 2
    private const val PROJECT = "HsaLauncher"

    @JvmStatic
    fun i(tag: String, info: String) {
        Log.i(PROJECT, "$tag->$info")
    }

    @JvmStatic
    fun d(tag: String, info: String) {
        // 原版 d 为空实现（固件 LOG_LEVEL=2 丢弃），按规则 6 补输出，供真机验证期排查
        Log.d(PROJECT, "$tag->$info")
    }

    @JvmStatic
    fun w(tag: String, info: String) {
        Log.w(PROJECT, "$tag->$info")
    }

    @JvmStatic
    fun e(tag: String, info: String) {
        Log.e(PROJECT, "$tag->$info")
    }
}
