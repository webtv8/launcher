package com.hsae.d531mc.launcher.ui.dialog
import com.hsae.d531mc.launcher.core.AppState
import com.hsae.d531mc.launcher.core.utils.LogUtils
import android.app.Dialog
import android.content.Context
import android.os.Bundle
import android.view.View
import android.view.Window
import android.widget.TextView
import com.hsae.d531mc.launcher.ui.R
import com.hsae.d531mc.launcher.ui.theme.ThemeSwitch

/**
 * 全部菜单页专用设置菜单：显示图标（4/6/8 列）+ 切换新界面。
 * 与 [MenuDialog] 分开，避免改变 MyMenuActivity 现有两项菜单。
 */
class AllMenuDialog(context: Context) : Dialog(context, R.style.menuDialog), View.OnClickListener {
    private var mContext: Context? = context
    private var mtvItemColumns: TextView? = null
    private var mtvThemeSwitch: TextView? = null
    private var mColumnsDialog: GridColumnsSelectDialog? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestWindowFeature(Window.FEATURE_NO_TITLE)
        val mWindow = window
        val mParams = mWindow!!.attributes
        // 显示位置与 MenuDialog 完全一致
        mParams.y = -370
        mParams.x = 402
        mWindow.attributes = mParams
        initView()
    }

    private fun initView() {
        val contentView = View.inflate(mContext!!, R.layout.all_menu_dialog, null)
        super.setContentView(contentView)
        mtvItemColumns = contentView.findViewById(R.id.item_columns) as TextView
        mtvItemColumns!!.setOnClickListener(this)
        mtvThemeSwitch = contentView.findViewById(R.id.item_theme_switch) as TextView
        mtvThemeSwitch!!.setOnClickListener(this)
    }

    override fun onClick(v: View) {
        when (v.id) {
            R.id.item_columns -> {
                LogUtils.d(TAG, "onClick: item_columns")
                if (isShowing) {
                    dismiss()
                    showGridColumnsDialog()
                }
            }
            R.id.item_theme_switch -> {
                val ctx = mContext ?: return
                val next = ThemeSwitch.toggle(ctx)
                LogUtils.i(TAG, "onClick: item_theme_switch -> $next")
                dismiss()
            }
        }
    }

    /** 弹窗期间禁用地图悬浮窗触摸，关闭后恢复（对齐原首页长按入口的修复口径） */
    private fun showGridColumnsDialog() {
        if (mContext == null) {
            return
        }
        if (mColumnsDialog == null) {
            mColumnsDialog = GridColumnsSelectDialog(mContext!!)
            mColumnsDialog!!.setOnDismissListener {
                AppState.app.setMapWindowTouchable(true)
            }
        }
        AppState.app.setMapWindowTouchable(false)
        mColumnsDialog!!.show()
    }

    override fun show() {
        super.show()
        mtvItemColumns?.setText(R.string.grid_columns_dialog_title)
        val enabled = mContext?.let { ThemeSwitch.isEnabled(it) } == true
        mtvThemeSwitch?.setText(if (enabled) R.string.theme_switch_to_old else R.string.theme_switch_to_new)
    }

    fun onDestroy() {
        if (isShowing) {
            dismiss()
        }
        if (mColumnsDialog != null) {
            if (mColumnsDialog!!.isShowing) {
                mColumnsDialog!!.dismiss()
            }
            mColumnsDialog!!.onDestroy()
            mColumnsDialog = null
        }
        AppState.app.setMapWindowTouchable(true)
        mContext = null
    }

    companion object {
        private const val TAG = "AllMenuDialog"
    }
}
