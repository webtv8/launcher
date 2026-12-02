package com.hsae.d531mc.launcher.ui.air.view
import android.app.Dialog
import android.content.Context
import android.content.DialogInterface
import android.view.View
import android.widget.TextView
import com.hsae.d531mc.launcher.ui.R
class TipsDialog : Dialog {
    private var mContext: Context? = null
    private var mtvContent: TextView? = null

    constructor(context: Context) : super(context) {
        mContext = context
        initView()
    }

    constructor(context: Context, theme: Int) : super(context, theme) {
        mContext = context
        initView()
    }

    constructor(context: Context, cancelable: Boolean, cancelListener: DialogInterface.OnCancelListener?) : super(context, cancelable, cancelListener) {
        mContext = context
        initView()
    }

    private fun initView() {
        val rootView = View.inflate(mContext, R.layout.air_condition_tips_dialog, null)
        window!!.setType(2003)
        setContentView(rootView)
        mtvContent = rootView.findViewById(R.id.tv_content) as TextView
        setCanceledOnTouchOutside(true)
    }

    override fun show() {
        super.show()
        window
    }

    override fun dismiss() {
        super.dismiss()
    }

    override fun onBackPressed() {
        super.onBackPressed()
    }

    fun setContentTxt(txt: String) {
        if (mtvContent != null) {
            mtvContent!!.text = txt
        }
    }
}
