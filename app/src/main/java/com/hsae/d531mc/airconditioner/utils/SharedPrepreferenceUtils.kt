package com.hsae.d531mc.airconditioner.utils

import android.content.Context
import android.content.SharedPreferences
import android.util.Log

class SharedPrepreferenceUtils(mContext: Context) {
    private val editor: SharedPreferences.Editor
    private val mContext: Context
    private val sp: SharedPreferences

    init {
        this.mContext = mContext.applicationContext
        this.sp = mContext.getSharedPreferences(SP_NAME, 0)
        this.editor = this.sp.edit()
    }

    fun setIntSharedPreferences(key: String, values: Int) {
        editor.putInt(key, values)
        editor.commit()
    }

    fun setStringSharedPreferences(key: String, values: String?) {
        editor.putString(key, values)
        editor.commit()
    }

    fun setBooleanSharedPreferences(key: String, values: Boolean) {
        Log.i("logcat", "$key-----$values")
        editor.putBoolean(key, values)
        editor.commit()
    }

    fun getIntSharedPreferences(key: String): Int {
        return sp.getInt(key, -1)
    }

    fun getStringSharedPreferences(key: String): String? {
        return sp.getString(key, null)
    }

    fun getBooleanSharedPreferences(key: String): Boolean {
        Log.i("logcat", "$key--get---")
        return sp.getBoolean(key, false)
    }

    companion object {
        private const val SP_NAME = "USM_SP"
    }
}
