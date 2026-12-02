package com.hsae.d531mc.launcher.service.receiver
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class ThemeChangeReceiver : BroadcastReceiver() {
    private var THEME_CHANGE_ACTION = "com.hase.intent.action.THEME_CHANGE_ACTION"
    private var extra = "THEME_TAG"
    private var mContext: Context? = null

    override fun onReceive(context: Context, intent: Intent) {
        mContext = context
    }

    companion object {
        private const val TAG = "ThemeChangeReceiver"
        private const val THEME_TABLE = "theme_table"
    }
}
