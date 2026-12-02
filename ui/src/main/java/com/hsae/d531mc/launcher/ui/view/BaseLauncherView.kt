package com.hsae.d531mc.launcher.ui.view
import com.hsae.d531mc.launcher.ui.LauncherActivity
import com.hsae.d531mc.launcher.core.utils.LogUtils
import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.support.v4.view.ViewPager
import android.util.AttributeSet
import android.widget.RelativeLayout
import com.hsae.autosdk.source.Source
import com.hsae.autosdk.source.SourceConst
open class BaseLauncherView : RelativeLayout {
    var launcherViewpager: ViewPager? = null
    var mContext: Context? = null

    constructor(context: Context) : super(context)

    constructor(context: Context, attrs: AttributeSet?) : super(context, attrs)

    constructor(context: Context, attrs: AttributeSet?, defStyleAttr: Int) : super(context, attrs, defStyleAttr)

    fun createNewTaskIntent(packageName: String, className: String): Intent {
        val i = Intent()
        i.flags = 270532608
        i.setClassName(packageName, className)
        return i
    }

    open fun changeLanguage() {}

    fun isTopActivity(activityName: String): Boolean {
        val am = mContext!!.getSystemService("activity") as ActivityManager
        val cn = am.getRunningTasks(1)[0].topActivity
        LogUtils.d("LauncherActivity", "isTopActivity :" + cn!!.className)
        return cn.className == activityName
    }

    fun getCurrentSourceApp(): SourceConst.App? {
        val mSource = Source()
        return mSource.getCurrentSource()
    }

    open fun refreshIcons(theme: Int) {}

    open fun onStart() {}

    open fun onResume() {}

    open fun onPause() {}

    override fun onWindowFocusChanged(hasFocus: Boolean) {}

    open fun onStop() {}

    open fun onDestory() {}

    companion object {
        const val TAG = "LauncherActivity"
    }
}
