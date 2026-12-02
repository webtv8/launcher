package com.hsae.d531mc.launcher.ui.air.view
import android.app.Dialog
import android.content.Context
import android.os.Bundle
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
    private var checkBox: View? = null
    private var checkBoxLayout: LinearLayout? = null
    private var contentTv: TextView? = null
    private var mCenBtn: Button? = null
    private var mCheckBoxChangeListener: OnCheckBoxChangeListener? = null
    private var mCloseBtn: Button? = null
    private var mContext: Context? = null
    private var mDialogBtnListener: OnDialogBtnListener? = null
    private var mDialogSingleBtnListener: onDiaglogSingleBtnLisenter? = null
    private var mDismissAfterClick: Boolean = false
    private var mHeight: Int = 0
    private var mLeftBtn: Button? = null
    private var mRightBtn: Button? = null
    private var mSingleBtn: Button? = null
    private var mWidth: Int = 0
    private var tipsTv: TextView? = null
    private var titleIm: ImageView? = null
    private var titleLayout: RelativeLayout? = null
    private var titleTv: TextView? = null
    private var viewLine: View? = null

    interface OnCheckBoxChangeListener {
        fun onCheckBoxChange(z: Boolean)
    }

    interface OnDialogBtnListener {
        fun onCenBtnClick()

        fun onLeftBtnClick()

        fun onRightBtnClick()
    }

    interface onDiaglogSingleBtnLisenter {
        fun onSingleBtnClick()
    }

    fun setOnDialogBtnListener(mDialogBtnListener: OnDialogBtnListener?) {
        if (buttonLayout != null) {
            buttonLayout!!.visibility = View.VISIBLE
        }
        this.mDialogBtnListener = mDialogBtnListener
    }

    fun setOnDialogSingleBtnListener(mDialogSingleBtnListener: onDiaglogSingleBtnLisenter?) {
        if (mSingleBtn != null) {
            mSingleBtn!!.visibility = View.VISIBLE
        }
        this.mDialogSingleBtnListener = mDialogSingleBtnListener
    }

    fun setOnCheckBoxChangeListener(listener: OnCheckBoxChangeListener?) {
        if (checkBoxLayout != null) {
            checkBoxLayout!!.visibility = View.VISIBLE
        }
        mCheckBoxChangeListener = listener
    }

    constructor(context: Context) : super(context, R.style.dialog) {
        mWidth = 774
        mHeight = -2
        mDismissAfterClick = true
        mContext = context
        initView()
    }

    constructor(context: Context, theme: Int) : super(context, theme) {
        mWidth = 774
        mHeight = -2
        mDismissAfterClick = true
        mContext = context
        initView()
    }

    constructor(context: Context, width: Int, height: Int) : super(context, R.style.dialog) {
        mWidth = 774
        mHeight = -2
        mDismissAfterClick = true
        mContext = context
        mWidth = width
        mHeight = height
        initView()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
    }

    private fun initView() {
        val inflater = mContext!!.getSystemService("layout_inflater") as LayoutInflater
        val contentView = inflater.inflate(R.layout.air_condition_dialog, null as ViewGroup?)
        super.setContentView(contentView)
        super.setCanceledOnTouchOutside(false)
        val dialogWindow = window
        val params = dialogWindow!!.attributes
        params.flags = 131330
        params.format = -3
        params.width = mWidth
        params.height = mHeight
        params.dimAmount = 0.6f
        dialogWindow.setType(2003)
        dialogWindow.setGravity(17)
        titleLayout = contentView.findViewById(R.id.title_layout) as RelativeLayout
        titleTv = contentView.findViewById(R.id.dialog_title_tv) as TextView
        checkBoxLayout = contentView.findViewById(R.id.dialog_tips_check_box) as LinearLayout
        checkBox = contentView.findViewById(R.id.dialog_check_box)
        checkBox!!.isEnabled = false
        tipsTv = contentView.findViewById(R.id.dialog_tips) as TextView
        contentTv = contentView.findViewById(R.id.dialog_content) as TextView
        buttonLayout = contentView.findViewById(R.id.dialog_btn_layout) as LinearLayout
        mLeftBtn = contentView.findViewById(R.id.dialog_left_btn) as Button
        mCenBtn = contentView.findViewById(R.id.dialog_cen_btn) as Button
        mRightBtn = contentView.findViewById(R.id.dialog_right_btn) as Button
        mSingleBtn = contentView.findViewById(R.id.dialog_single_btn) as Button
        mCloseBtn = contentView.findViewById(R.id.dialog_close_btn) as Button
        titleIm = contentView.findViewById(R.id.dialog_title_im) as ImageView
        viewLine = contentView.findViewById(R.id.title_line)
        mLeftBtn!!.setOnClickListener(this)
        mCenBtn!!.setOnClickListener(this)
        mRightBtn!!.setOnClickListener(this)
        mSingleBtn!!.setOnClickListener(this)
        mCloseBtn!!.setOnClickListener(this)
        checkBoxLayout!!.setOnClickListener(this)
    }

    fun setTitleTxt(txt: String?) {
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

    fun setContentTxt(txt: String?) {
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

    fun setLeftBtnTitle(txt: String?) {
        if (mLeftBtn != null) {
            mLeftBtn!!.visibility = if (txt == null) View.GONE else View.VISIBLE
            mLeftBtn!!.text = txt
        }
    }

    fun setCenBtnTitle(txt: String?) {
        if (mCenBtn != null) {
            mCenBtn!!.visibility = if (txt == null) View.GONE else View.VISIBLE
            mCenBtn!!.text = txt
        }
    }

    fun setRightBtnTitle(txt: String?) {
        if (mRightBtn != null) {
            mRightBtn!!.visibility = if (txt == null) View.GONE else View.VISIBLE
            mRightBtn!!.text = txt
        }
    }

    fun setSingleBtnTitle(txt: String?) {
        if (mSingleBtn != null) {
            mSingleBtn!!.text = txt
        }
    }

    fun setCloseButtonVisible(visible: Boolean) {
        if (mCloseBtn != null) {
            mCloseBtn!!.visibility = if (visible) View.VISIBLE else View.GONE
        }
    }

    fun setBtLayoutVisible(visible: Boolean) {
        if (buttonLayout != null) {
            buttonLayout!!.visibility = if (visible) View.VISIBLE else View.INVISIBLE
        }
    }

    fun setSingleBtnVisible(visible: Boolean) {
        if (mSingleBtn != null) {
            mSingleBtn!!.visibility = if (visible) View.VISIBLE else View.GONE
        }
    }

    fun setTipsText(str: String) {
        tipsTv!!.text = str
    }

    fun ismDismissAfterClick(): Boolean {
        return mDismissAfterClick
    }

    fun setmDismissAfterClick(mDismissAfterClick: Boolean) {
        this.mDismissAfterClick = mDismissAfterClick
    }

    override fun onClick(v: View) {
        when (v.id) {
            R.id.dialog_tips_check_box -> {
                val isCheck = checkBox!!.isEnabled
                checkBox!!.isEnabled = !isCheck
                if (mCheckBoxChangeListener != null) {
                    mCheckBoxChangeListener!!.onCheckBoxChange(!isCheck)
                    return
                }
                return
            }
            R.id.dialog_left_btn -> {
                mDialogBtnListener!!.onLeftBtnClick()
            }
            R.id.dialog_cen_btn -> {
                mDialogBtnListener!!.onCenBtnClick()
            }
            R.id.dialog_right_btn -> {
                mDialogBtnListener!!.onRightBtnClick()
            }
            R.id.dialog_single_btn -> {
                mDialogSingleBtnListener!!.onSingleBtnClick()
            }
        }
        if (mDismissAfterClick) {
            dismiss()
        }
    }
}
