package com.hsae.d531mc.launcher.ui.dialog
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
import android.widget.TextView
import com.hsae.autosdk.bt.phone.info.BTRemoteDeviceInfo
import com.hsae.d531mc.launcher.ui.R
class PopupChooseToDisconnect(context: Context, list: List<BTRemoteDeviceInfo>?) :
    Dialog(context, R.style.DateTimeDialog), View.OnClickListener {

    private var mContext: Context? = context
    private var mDialogBtnListener: OnDialogBtnListener? = null
    private var mList: List<BTRemoteDeviceInfo>? = list
    private var mView: View? = null
    private var tvFirstName: TextView? = null
    private var tvSecondName: TextView? = null
    private var ivFirstAudio: ImageView? = null
    private var ivFirstPhone: ImageView? = null
    private var ivSecondAudio: ImageView? = null
    private var ivSecondPhone: ImageView? = null
    private var mLeftBtn: Button? = null
    private var mRightBtn: Button? = null
    private var llFirst: LinearLayout? = null
    private var llSecond: LinearLayout? = null

    fun setOnDialogBtnListener(mDialogBtnListener: OnDialogBtnListener) {
        this.mDialogBtnListener = mDialogBtnListener
    }

    init {
        initView()
        val dialogWindow = window
        val lp = dialogWindow!!.attributes
        lp.width = 697
        lp.height = 464
        dialogWindow.attributes = lp
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
    }

    private fun initView() {
        val inflater = LayoutInflater.from(mContext)
        mView = inflater.inflate(R.layout.popup_choose_to_disconnect, null as ViewGroup?)
        setContentView(mView!!)
        tvFirstName = mView!!.findViewById(R.id.tv_first_name)
        tvSecondName = mView!!.findViewById(R.id.tv_second_name)
        ivFirstPhone = mView!!.findViewById(R.id.iv_first_phone_icon)
        ivFirstAudio = mView!!.findViewById(R.id.iv_first_audio_icon)
        ivSecondPhone = mView!!.findViewById(R.id.iv_second_phone_icon)
        ivSecondAudio = mView!!.findViewById(R.id.iv_second_audio_icon)
        mLeftBtn = mView!!.findViewById(R.id.dialog_left_btn)
        mRightBtn = mView!!.findViewById(R.id.dialog_right_btn)
        llFirst = mView!!.findViewById(R.id.ll_first)
        llSecond = mView!!.findViewById(R.id.ll_second)
        mLeftBtn!!.setOnClickListener(this)
        mRightBtn!!.setOnClickListener(this)
        llFirst!!.setOnClickListener(this)
        llSecond!!.setOnClickListener(this)
        if (mList != null) {
            val firstDevice = mList!![0]
            tvFirstName!!.text = firstDevice.devicesName
            ivFirstPhone!!.visibility = if (firstDevice.isHfpEnableStatus == 1) View.VISIBLE else View.INVISIBLE
            ivFirstAudio!!.visibility = if (firstDevice.isA2dpEnable == 1) View.VISIBLE else View.INVISIBLE
            if (firstDevice.hfpStatus == 2) {
                ivFirstPhone!!.setImageResource(R.drawable.phone_icon_enable)
            } else {
                ivFirstPhone!!.setImageResource(R.drawable.phone_icon_disable)
            }
            if (firstDevice.a2dpStatus == 2) {
                ivFirstAudio!!.setImageResource(R.drawable.audio_icon_enable)
            } else {
                ivFirstAudio!!.setImageResource(R.drawable.audio_icon_disable)
            }
            val secondDevice = mList!![1]
            tvSecondName!!.text = secondDevice.devicesName
            ivSecondPhone!!.visibility = if (secondDevice.isHfpEnableStatus == 1) View.VISIBLE else View.INVISIBLE
            ivSecondAudio!!.visibility = if (secondDevice.isA2dpEnable == 1) View.VISIBLE else View.INVISIBLE
            if (secondDevice.hfpStatus == 2) {
                ivSecondPhone!!.setImageResource(R.drawable.phone_icon_enable)
            } else {
                ivSecondPhone!!.setImageResource(R.drawable.phone_icon_disable)
            }
            if (secondDevice.a2dpStatus == 2) {
                ivSecondAudio!!.setImageResource(R.drawable.audio_icon_enable)
            } else {
                ivSecondAudio!!.setImageResource(R.drawable.audio_icon_disable)
            }
        }
    }

    override fun onClick(v: View) {
        when (v.id) {
            R.id.dialog_left_btn -> mDialogBtnListener!!.onLeftBtnClick()
            R.id.dialog_right_btn -> mDialogBtnListener!!.onRightBtnClick()
            R.id.ll_first -> mDialogBtnListener!!.onFirstLayoutClick()
            R.id.ll_second -> mDialogBtnListener!!.onSecondLayoutClick()
        }
    }

    fun onDestory() {
        mContext = null
    }

    interface OnDialogBtnListener {
        fun onFirstLayoutClick()

        fun onLeftBtnClick()

        fun onRightBtnClick()

        fun onSecondLayoutClick()
    }

    companion object {
        const val DEVICE_CONNECTED = 2
        const val DEVICE_CONNECTING = 6
        const val DEVICE_DISCONNECTING = 7
        const val DEVICE_PAIRED = 1
        const val DEVICE_PAIRING = 4
        const val DEVICE_UNPAIR = 0
        const val DEVICE_UNPAIRING = 5
        const val PROFILE_DISABLE = 0
        const val PROFILE_ENABLE = 1

        private const val FIRST_DEVICE_INDEX = 0
        private const val SECOND_DEVICE_INDEX = 1
    }
}
