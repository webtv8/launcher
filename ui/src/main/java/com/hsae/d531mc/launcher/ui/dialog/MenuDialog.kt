package com.hsae.d531mc.launcher.ui.dialog
import com.hsae.d531mc.launcher.ui.utils.LauncherUtils
import com.hsae.d531mc.launcher.core.utils.LogUtils
import com.hsae.d531mc.launcher.ui.slideing.MyMenuSlidingChoose
import android.app.Dialog
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.Window
import android.view.WindowManager
import android.widget.TextView
import com.hsae.d531mc.launcher.ui.R
class MenuDialog(context: Context) : Dialog(context, R.style.menuDialog), View.OnClickListener {
    // 修复：mContext 需可空，onDestroy() 释放引用时置 null（原版 Java 为 mContext = null，
    // 此前误写为 null!! 导致 MyMenuActivity 退出时必现 NPE 崩溃）
    private var mContext: Context? = context
    private var mImageView: View? = null
    private var mtvIntemIcon: TextView? = null
    private var mtvItemFm: TextView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestWindowFeature(Window.FEATURE_NO_TITLE)
        val mWindow = window
        val mParams = mWindow!!.attributes
        mParams.y = -370
        mParams.x = 402
        mWindow.attributes = mParams
        initView()
    }

    private fun initView() {
        val contentView = View.inflate(mContext!!, R.layout.menu_dialog, null)
        super.setContentView(contentView)
        mtvItemFm = contentView.findViewById(R.id.item_fm)
        mtvIntemIcon = contentView.findViewById(R.id.item_icon)
        mtvItemFm!!.setOnClickListener(this)
        mtvIntemIcon!!.setOnClickListener(this)
    }

    override fun onClick(v: View) {
        when (v.id) {
            R.id.item_fm -> {
                LogUtils.d(TAG, "onClick: item_fm ")
                if (isShowing) {
                    dismiss()
                    val intent = Intent(mContext, MyMenuSlidingChoose::class.java)
                    intent.putExtra(LauncherUtils.SLIDING_STYLE, 0)
                    mContext!!.startActivity(intent)
                }
            }
            R.id.item_icon -> {
                LogUtils.d(TAG, "onClick: item_icon ")
                if (isShowing) {
                    dismiss()
                    val intent2 = Intent(mContext, MyMenuSlidingChoose::class.java)
                    intent2.putExtra(LauncherUtils.SLIDING_STYLE, 1)
                    mContext!!.startActivity(intent2)
                }
            }
        }
    }

    override fun show() {
        super.show()
        if (mtvItemFm != null) {
            mtvItemFm!!.setText(R.string.setting_menu_item_fm)
        }
        if (mtvIntemIcon != null) {
            mtvIntemIcon!!.setText(R.string.setting_menu_item_icon)
        }
    }

    fun onDestroy() {
        mContext = null
    }

    companion object {
        private const val TAG = "UsbMenuDialog"
    }
}
