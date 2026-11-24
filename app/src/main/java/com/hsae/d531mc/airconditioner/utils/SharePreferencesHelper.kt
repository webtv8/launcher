package com.hsae.d531mc.airconditioner.utils

import android.content.Context
import android.content.SharedPreferences

class SharePreferencesHelper(context: Context, FILE_NAME: String) {
    private val editor: SharedPreferences.Editor
    private val sharedPreferences: SharedPreferences

    init {
        this.sharedPreferences = context.getSharedPreferences(FILE_NAME, 0)
        this.editor = this.sharedPreferences.edit()
    }

    fun put(key: String, `object`: Any?): Boolean {
        if (`object` is String) {
            editor.putString(key, `object`)
        } else if (`object` is Int) {
            editor.putInt(key, `object`)
        } else if (`object` is Boolean) {
            editor.putBoolean(key, `object`)
        } else if (`object` is Float) {
            editor.putFloat(key, `object`)
        } else if (`object` is Long) {
            editor.putLong(key, `object`)
        } else {
            editor.putString(key, `object`.toString())
        }
        return editor.commit()
    }

    fun putApply(key: String, `object`: Any?) {
        if (`object` is String) {
            editor.putString(key, `object`)
        } else if (`object` is Int) {
            editor.putInt(key, `object`)
        } else if (`object` is Boolean) {
            editor.putBoolean(key, `object`)
        } else if (`object` is Float) {
            editor.putFloat(key, `object`)
        } else if (`object` is Long) {
            editor.putLong(key, `object`)
        } else {
            editor.putString(key, `object`.toString())
        }
        editor.apply()
    }

    fun getSharedPreference(key: String, defaultObject: Any?): Any? {
        if (defaultObject is String) {
            return sharedPreferences.getString(key, defaultObject)
        }
        if (defaultObject is Int) {
            return Integer.valueOf(sharedPreferences.getInt(key, defaultObject))
        }
        if (defaultObject is Boolean) {
            return java.lang.Boolean.valueOf(sharedPreferences.getBoolean(key, defaultObject))
        }
        if (defaultObject is Float) {
            return java.lang.Float.valueOf(sharedPreferences.getFloat(key, defaultObject))
        }
        if (defaultObject is Long) {
            return java.lang.Long.valueOf(sharedPreferences.getLong(key, defaultObject))
        }
        return sharedPreferences.getString(key, null)
    }

    fun remove(key: String) {
        editor.remove(key)
        editor.commit()
    }

    fun clear() {
        editor.clear()
        editor.commit()
    }

    fun contain(key: String): Boolean? {
        return java.lang.Boolean.valueOf(sharedPreferences.contains(key))
    }

    val all: java.util.Map<String, *>
        @Suppress("UNCHECKED_CAST")
        get() = sharedPreferences.all as java.util.Map<String, *>

    fun putDoubleApply(key: String, value: Double): SharedPreferences.Editor {
        editor.putLong(key, java.lang.Double.doubleToRawLongBits(value))
        editor.apply()
        return editor
    }

    fun getDouble(key: String, defaultValue: Double): Double {
        return if (!sharedPreferences.contains(key)) {
            defaultValue
        } else java.lang.Double.longBitsToDouble(sharedPreferences.getLong(key, java.lang.Double.doubleToRawLongBits(defaultValue)))
    }
}
