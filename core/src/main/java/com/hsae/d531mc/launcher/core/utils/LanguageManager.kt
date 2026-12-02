package com.hsae.d531mc.launcher.core.utils
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.hsae.d531mc.launcher.core.utils.LogUtils
class LanguageManager {
    private val mLanguageList = ArrayList<LanguageLisenter>()

    interface LanguageLisenter {
        fun onLanguageChange()
    }

    fun registerMapVolumeLisenter(listener: LanguageLisenter) {
        LogUtils.d(TAG, "registerMapVolumeLisenter: ")
        if (!mLanguageList.contains(listener)) {
            mLanguageList.add(listener)
        }
    }

    fun unregisterMapVolumeLisenter(listener: LanguageLisenter) {
        LogUtils.d(TAG, "unregisterMapVolumeLisenter: ")
        if (mLanguageList.contains(listener)) {
            mLanguageList.remove(listener)
        }
    }

    inner class LanguageReceiver : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            LogUtils.d(TAG, "LanguageReceiver onReceive()")
            for (ll in mLanguageList) {
                ll.onLanguageChange()
            }
        }
    }

    companion object {
        private const val TAG = "LanguageManager"
        private var instance: LanguageManager? = null

        @JvmStatic
        fun getInstance(): LanguageManager {
            if (instance == null) {
                instance = LanguageManager()
            }
            return instance!!
        }
    }
}
