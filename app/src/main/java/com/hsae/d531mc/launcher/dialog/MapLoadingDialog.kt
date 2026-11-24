package com.hsae.d531mc.launcher.dialog

import android.app.Dialog
import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.view.WindowManager
import android.widget.FrameLayout
import com.hsae.d531mc.launcher.LauncherApplication
import com.hsae.d531mc.launcher.R
import com.hsae.d531mc.launcher.utils.LogUtils

class MapLoadingDialog : Dialog, View.OnClickListener {
    private val TAG: String
    private var mContext: Context
    private var mHeight: Int
    private var mWidth: Int
    private var mflMapMask: FrameLayout? = null

    constructor(context: Context) : super(context, R.style.dialog) {
        TAG = MapLoadingDialog::class.java.simpleName
        mWidth = -1
        mHeight = -2
        mContext = context
        initView()
    }

    constructor(context: Context, width: Int, height: Int) : super(context, R.style.dialog) {
        TAG = MapLoadingDialog::class.java.simpleName
        mWidth = -1
        mHeight = -2
        mContext = context
        mWidth = width
        mHeight = height
        initView()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (!hasFocus && isShowing) {
            dismiss()
        }
    }

    private fun initView() {
        val inflate = mContext.getSystemService("layout_inflater") as LayoutInflater
        val mRootView = inflate.inflate(R.layout.view_map_loading, null as ViewGroup?)
        mflMapMask = mRootView.findViewById(R.id.fl_map_mask)
        setDayNightMode(LauncherApplication.mDayNightMode == 0)
        super.setContentView(mRootView)
        super.setCanceledOnTouchOutside(false)
        val dialogWindow = window
        val params = dialogWindow!!.attributes
        params.flags = 152
        params.format = -2
        params.width = mWidth
        params.height = mHeight
        dialogWindow.setType(2002)
        dialogWindow.setGravity(49)
    }

    fun setDayNightMode(bDay: Boolean) {
        if (mflMapMask == null) {
            LogUtils.e(TAG, "setDayNightMode -> bDay:$bDay")
        } else {
            LogUtils.i(TAG, "setDayNightMode -> bDay:$bDay")
            // ExploreByTouchHelper.INVALID_ID = -1（透明），1073741824 = 0x40000000（黑）
            mflMapMask!!.setBackgroundColor(if (bDay) -1 else 1073741824)
        }
    }

    fun setCloseDelay() {
        setCloseDelay(5000)
    }

    fun setCloseDelay(iTime: Int) {
        Thread {
            try {
                Thread.sleep(iTime.toLong())
            } catch (e: InterruptedException) {
                e.printStackTrace()
            }
            LogUtils.d(TAG, "setCloseDelay -> dismiss!")
            dismiss()
        }.start()
    }

    override fun onClick(v: View) {
        v.id
        dismiss()
    }
}
