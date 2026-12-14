package com.hsae.d531mc.launcher.ui.dialog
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
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RelativeLayout
import android.widget.TextView
import com.hsae.d531mc.launcher.ui.R
class Su2CustomDialog : Dialog, View.OnClickListener {
    private var buttonLayout: LinearLayout? = null
    private var contentTv: TextView? = null
    private var mCenBtn: Button? = null
    private var mCloseBtn: Button? = null
    private var mContext: Context? = null
    private val closeHandler = Handler(Looper.getMainLooper())
    private var mDialogBtnListener: OnDialogBtnListener? = null
    private var mDialogSingleBtnListener: onDiaglogSingleBtnLisenter? = null
    private var mHeight: Int
    private var mLeftBtn: Button? = null
    private var mRightBtn: Button? = null
    private var mSingleBtn: Button? = null
    private var mWidth: Int
    private var titleIm: ImageView? = null
    private var titleLayout: RelativeLayout? = null
    private var titleTv: TextView? = null
    private var viewLine: View? = null

    constructor(context: Context) : super(context, R.style.dialog) {
        mWidth = 774
        mHeight = -2
        mContext = context
        initView()
    }

    constructor(context: Context, width: Int, height: Int) : super(context, R.style.dialog) {
        mWidth = 774
        mHeight = -2
        mContext = context
        mWidth = width
        mHeight = height
        initView()
    }

    fun setOnDialogBtnListener(mDialogBtnListener: OnDialogBtnListener) {
        if (buttonLayout != null) {
            buttonLayout!!.visibility = View.VISIBLE
        }
        this.mDialogBtnListener = mDialogBtnListener
    }

    fun setOnDialogSingleBtnListener(mDialogSingleBtnListener: onDiaglogSingleBtnLisenter) {
        if (mSingleBtn != null) {
            mSingleBtn!!.visibility = View.VISIBLE
        }
        this.mDialogSingleBtnListener = mDialogSingleBtnListener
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
        val inflater = mContext!!.getSystemService("layout_inflater") as LayoutInflater
        val contentView = inflater.inflate(R.layout.su2_custom_dialog, null as ViewGroup?)
        super.setContentView(contentView)
        super.setCanceledOnTouchOutside(false)
        val dialogWindow = window
        val params = dialogWindow!!.attributes
        params.flags = 131330
        params.format = -3
        params.width = mWidth
        params.height = mHeight
        params.dimAmount = 0.6f
        dialogWindow.setType(2008)
        dialogWindow.setGravity(17)
        titleLayout = contentView.findViewById(R.id.title_layout)
        titleTv = contentView.findViewById(R.id.dialog_title_tv)
        contentTv = contentView.findViewById(R.id.dialog_content)
        buttonLayout = contentView.findViewById(R.id.dialog_btn_layout)
        mLeftBtn = contentView.findViewById(R.id.dialog_left_btn)
        mCenBtn = contentView.findViewById(R.id.dialog_cen_btn)
        mRightBtn = contentView.findViewById(R.id.dialog_right_btn)
        mSingleBtn = contentView.findViewById(R.id.dialog_single_btn)
        mCloseBtn = contentView.findViewById(R.id.dialog_close_btn)
        titleIm = contentView.findViewById(R.id.dialog_title_im)
        viewLine = contentView.findViewById(R.id.title_line)
        mLeftBtn!!.setOnClickListener(this)
        mCenBtn!!.setOnClickListener(this)
        mRightBtn!!.setOnClickListener(this)
        mSingleBtn!!.setOnClickListener(this)
        mCloseBtn!!.setOnClickListener(this)
    }

    fun setTitleTxt(txt: String) {
        if (titleLayout != null) {
            titleLayout!!.visibility = View.VISIBLE
            titleTv!!.visibility = View.VISIBLE
            viewLine!!.visibility = View.VISIBLE
        }
        if (titleTv != null) {
            titleTv!!.text = txt
        }
    }

    fun setTitleImgBackground(id: Int) {
        if (titleLayout != null && titleIm != null) {
            titleLayout!!.visibility = View.VISIBLE
            titleIm!!.visibility = View.VISIBLE
        }
        if (titleIm != null) {
            titleIm!!.setBackgroundResource(id)
        }
    }

    fun setContentTxt(txt: String) {
        if (contentTv != null) {
            contentTv!!.text = txt
        }
    }

    fun setContentLeft() {
        if (contentTv != null) {
            contentTv!!.gravity = 3
        }
    }

    fun setContentCenter() {
        if (contentTv != null) {
            contentTv!!.gravity = 17
        }
    }

    fun setLeftBtnTitle(txt: String) {
        if (mLeftBtn != null) {
            mLeftBtn!!.visibility = View.VISIBLE
            mLeftBtn!!.text = txt
        }
    }

    fun setCenBtnTitle(txt: String) {
        if (mCenBtn != null) {
            mCenBtn!!.visibility = View.VISIBLE
            mCenBtn!!.text = txt
        }
    }

    fun setRightBtnTitle(txt: String) {
        if (mRightBtn != null) {
            mRightBtn!!.visibility = View.VISIBLE
            mRightBtn!!.text = txt
        }
    }

    fun setSingleBtnTitle(txt: String) {
        if (mSingleBtn != null) {
            mSingleBtn!!.text = txt
        }
    }

    fun setCloseButtonVisible(visible: Boolean) {
        if (mCloseBtn != null) {
            mCloseBtn!!.visibility = if (visible) View.VISIBLE else View.GONE
        }
    }

    fun setCloseDelay() {
        setCloseDelay(5000)
    }

    fun setCloseDelay(iTime: Int) {
        closeHandler.removeCallbacksAndMessages(null)
        closeHandler.postDelayed({
            LogUtils.d("qiansheng", "dismiss!!!!!!!!!!!!")
            if (isShowing) {
                dismiss()
            }
        }, iTime.toLong())
    }

    override fun dismiss() {
        closeHandler.removeCallbacksAndMessages(null)
        super.dismiss()
    }

    fun setBtLayoutVisible(visible: Boolean) {
        if (buttonLayout != null) {
            buttonLayout!!.visibility = if (visible) View.VISIBLE else View.GONE
        }
    }

    fun setSingleBtnVisible(visible: Boolean) {
        if (mSingleBtn != null) {
            mSingleBtn!!.visibility = if (visible) View.VISIBLE else View.GONE
        }
    }

    override fun onClick(v: View) {
        when (v.id) {
            R.id.dialog_left_btn -> mDialogBtnListener?.onLeftBtnClick()
            R.id.dialog_cen_btn -> mDialogBtnListener?.onCenBtnClick()
            R.id.dialog_right_btn -> mDialogBtnListener?.onRightBtnClick()
            R.id.dialog_single_btn -> mDialogSingleBtnListener?.onSingleBtnClick()
            R.id.dialog_close_btn -> dismiss()
        }
        dismiss()
    }

    interface OnDialogBtnListener {
        fun onCenBtnClick()

        fun onLeftBtnClick()

        fun onRightBtnClick()
    }

    interface onDiaglogSingleBtnLisenter {
        fun onSingleBtnClick()
    }
}
