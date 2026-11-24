package com.hsae.d531mc.launcher.utils

import android.content.Context
import android.content.SharedPreferences
import com.hsae.d531mc.launcher.LauncherApplication

class SharedHelper(mContext: Context) {
    private val sharedPreferences: SharedPreferences =
        mContext.getSharedPreferences(LauncherUtils.SP_NAME, 0)
    private val editor: SharedPreferences.Editor = sharedPreferences.edit()

    fun setIntSharedPreferences(key: String, values: Int) {
        editor.putInt(key + LauncherApplication.mUserId, values)
        editor.apply()
    }

    fun setIntSharedPreferences(key: String, values: Int, commit: Boolean) {
        editor.putInt(key + LauncherApplication.mUserId, values)
        if (commit) {
            editor.apply()
        }
    }

    fun setStringSharedPreferences(key: String, values: String?) {
        editor.putString(key + LauncherApplication.mUserId, values)
        editor.apply()
    }

    fun setStringSharedPreferences(key: String, values: String?, commit: Boolean) {
        editor.putString(key + LauncherApplication.mUserId, values)
        if (commit) {
            editor.apply()
        }
    }

    fun getIntSharedPreferences(key: String): Int =
        sharedPreferences.getInt(key + LauncherApplication.mUserId, -1)

    fun getStringSharedPreferences(key: String): String? =
        sharedPreferences.getString(key + LauncherApplication.mUserId, null)

    fun setBooleanSharedPreferences(key: String, values: Boolean) {
        editor.putBoolean(key, values)
        editor.apply()
    }

    fun getBooleanSharedPreferences(key: String): Boolean =
        sharedPreferences.getBoolean(key, true)

    fun clearSharedPreferences() {
        editor.clear()
        editor.apply()
    }
}
