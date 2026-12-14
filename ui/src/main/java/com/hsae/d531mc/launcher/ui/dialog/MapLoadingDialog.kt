package com.hsae.d531mc.launcher.ui.dialog
import com.hsae.d531mc.launcher.core.AppState
import com.hsae.d531mc.launcher.core.utils.LogUtils
import android.app.Dialog
import android.content.Context
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.view.WindowManager
import android.widget.FrameLayout

import com.hsae.d531mc.launcher.ui.R
class MapLoadingDialog : Dialog, View.OnClickListener {
    private val TAG: String
    private var mContext: Context
    private var mHeight: Int
    private var mWidth: Int
    private var mflMapMask: FrameLayout? = null
    private val closeHandler = Handler(Looper.getMainLooper())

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
        setDayNightMode(AppState.mDayNightMode == 0)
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
        closeHandler.removeCallbacksAndMessages(null)
        closeHandler.postDelayed({
            LogUtils.d(TAG, "setCloseDelay -> dismiss!")
            if (isShowing) {
                dismiss()
            }
        }, iTime.toLong())
    }

    override fun dismiss() {
        closeHandler.removeCallbacksAndMessages(null)
        super.dismiss()
    }

    override fun onClick(v: View) {
        v.id
        dismiss()
    }
}
