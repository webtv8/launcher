package com.hsae.d531mc.launcher.core.utils
import android.app.Activity

class ActivityManagerUtils private constructor() {
    private val activityList = ArrayList<Activity>()

    fun registerActivity(activity: Activity) {
        if (!activityList.contains(activity)) {
            activityList.add(activity)
        }
    }

    fun unRegisterActivity(activity: Activity) {
        if (activityList.contains(activity)) {
            activityList.remove(activity)
        }
    }

    fun finishAllActivity() {
        if (activityList.size > 0) {
            for (i in activityList.indices) {
                activityList[i].finish()
            }
        }
    }

    companion object {
        private var managerInstance: ActivityManagerUtils? = null

        @JvmStatic
        fun getInstance(): ActivityManagerUtils {
            if (managerInstance == null) {
                synchronized(ActivityManagerUtils::class.java) {
                    if (managerInstance == null) {
                        managerInstance = ActivityManagerUtils()
                    }
                }
            }
            return managerInstance!!
        }
    }
}
