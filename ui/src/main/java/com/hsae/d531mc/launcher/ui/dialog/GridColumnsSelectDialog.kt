package com.hsae.d531mc.launcher.ui.dialog
import com.hsae.d531mc.launcher.ui.AllMenuActivity
import com.hsae.d531mc.launcher.core.event.GridColumnsChangedEvent
import com.hsae.d531mc.launcher.ui.utils.GridColumnsManager
import com.hsae.d531mc.launcher.ui.HomeScreenView
import com.hsae.d531mc.launcher.core.utils.LogUtils
import android.app.Dialog
import android.content.Context
import android.os.Bundle
import android.view.MotionEvent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.TextView
import com.hsae.d531mc.launcher.ui.R
import de.greenrobot.event.EventBus

/**
 * 图标列数选择对话框（4 x 4 / 6 x 5 / 8 x 6）。
 *
 * 入口：主页快捷栏第 1 个图标长按（HomeScreenView）。
 * 样式仿 Su2CustomDialog：屏幕居中、遮罩、右上角关闭按钮；无左/中/右确认按钮。
 * 选中即持久化（GridColumnsManager.setColumns）并广播 GridColumnsChangedEvent，
 * 订阅页面（HomeScreenView / AllMenuActivity / MyMenuActivity / SecondaryMenuActivity）即时重建。
 */
class GridColumnsSelectDialog(context: Context) : Dialog(context, R.style.dialog), View.OnClickListener {
    // 可空 Context，onDestroy() 释放引用，避免泄漏（仿 MenuDialog）
    private var mContext: Context? = context

    init {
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

    // 诊断日志：判定触摸是否到达弹窗窗口（若弹窗仍不可点而此日志缺失，则触摸被其他窗口拦截）
    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        LogUtils.d(TAG, "dispatchTouchEvent -> action:" + event.action)
        return super.dispatchTouchEvent(event)
    }

    private fun initView() {
        val inflater = mContext!!.getSystemService(Context.LAYOUT_INFLATER_SERVICE) as LayoutInflater
        val contentView = inflater.inflate(R.layout.grid_columns_select_dialog, null as ViewGroup?)
        super.setContentView(contentView)
        super.setCanceledOnTouchOutside(false)
        val dialogWindow = window
        val params = dialogWindow!!.attributes
        params.flags = 131330
        params.format = -3
        params.width = 500
        params.height = WindowManager.LayoutParams.WRAP_CONTENT
        params.dimAmount = 0.6f
        dialogWindow.setType(2008)
        dialogWindow.setGravity(17)
        val titleTv = contentView.findViewById(R.id.dialog_title_tv) as TextView
        titleTv.text = mContext!!.getString(R.string.grid_columns_dialog_title)
        (contentView.findViewById(R.id.dialog_close_btn) as View).setOnClickListener(this)
        (contentView.findViewById(R.id.option_columns_4) as View).setOnClickListener(this)
        (contentView.findViewById(R.id.option_columns_6) as View).setOnClickListener(this)
        (contentView.findViewById(R.id.option_columns_8) as View).setOnClickListener(this)
    }

    override fun onClick(v: View) {
        when (v.id) {
            R.id.option_columns_4 -> applyColumns(4)
            R.id.option_columns_6 -> applyColumns(6)
            R.id.option_columns_8 -> applyColumns(8)
            R.id.dialog_close_btn -> dismiss()
        }
    }

    private fun applyColumns(columns: Int) {
        LogUtils.d(TAG, "applyColumns: $columns")
        if (mContext != null && GridColumnsManager.setColumns(mContext!!, columns)) {
            EventBus.getDefault().post(GridColumnsChangedEvent(columns))
        }
        dismiss()
    }

    fun onDestroy() {
        mContext = null
    }

    companion object {
        private const val TAG = "GridColumnsSelectDialog"
    }
}
