package com.hsae.d531mc.launcher.ui.view.widgetview
import com.hsae.d531mc.launcher.ui.presenter.LauncherPresenter
import com.hsae.d531mc.launcher.ui.utils.LauncherUtils
import com.hsae.d531mc.launcher.core.utils.LogUtils
import com.hsae.d531mc.launcher.ui.utils.StartActivityHelper
import com.hsae.d531mc.launcher.ui.slideing.WidgetSlidingChoose
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Handler
import android.os.Message
import android.util.AttributeSet
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import com.hsae.autosdk.bt.phone.BtPhoneProxy
import com.hsae.autosdk.drivertalk.DriverTalkProxy
import com.hsae.autosdk.source.Source
import com.hsae.d531mc.launcher.ui.R
class DriverTalkWidgetView : MyBaseWidgetView, View.OnClickListener, LauncherPresenter.SourceChangedListener {
    private val TAG: String
    private var mBroad: Broad? = null
    private var mContext: Context
    private var mDtBtnTalknow: Button? = null
    private var mDtIvContent: TextView? = null
    private var mDtIvTitle: TextView? = null
    private var mDtLlBg: LinearLayout? = null
    private var mHandler: Handler? = null
    private lateinit var mRootView: View
    private lateinit var mRunableDelayDriverTalk: Runnable
    private var mbBtPhone: Boolean = false
    private var mbDelayDriverTalk: Boolean = false
    private var mbDriverTalk: Boolean = false

    constructor(context: Context) : this(context, null)

    constructor(context: Context, attrs: AttributeSet?) : this(context, attrs, 0)

    constructor(context: Context, attrs: AttributeSet?, defStyleAttr: Int) : super(context, attrs, defStyleAttr) {
        TAG = "DriverTalkWidgetView"
        mHandler = Handler { msg -> false }
        mRunableDelayDriverTalk = Runnable {
            LogUtils.d("DriverTalkWidgetView", "Runnable() -> mRunableDelayDriverTalk +++")
            mbDelayDriverTalk = false
            setViewEnabled(mDtBtnTalknow, true)
            setViewEnabled(mDtLlBg, true)
            restoreDriverTalkStatus()
        }
        mContext = context
        removeAllViews()
        mRootView = LayoutInflater.from(context).inflate(R.layout.widget_drivertalk_layout, this as ViewGroup, false)
        initView(mRootView)
    }

    private fun initView(rootView: View) {
        mDtBtnTalknow = rootView.findViewById(R.id.dt_btn_talknow)
        mDtIvContent = rootView.findViewById(R.id.dt_iv_content)
        mDtIvTitle = rootView.findViewById(R.id.dt_iv_driver_talk_title)
        mDtLlBg = rootView.findViewById(R.id.dt_ll_bg)
        mDtBtnTalknow!!.setOnClickListener(this)
        mDtLlBg!!.setOnClickListener(this)
        mDtLlBg!!.setOnLongClickListener { v ->
            val intent = Intent(mContext, WidgetSlidingChoose::class.java)
            LauncherUtils.startActivityAsCurrentUser(mContext, intent, true)
            true
        }
        mBroad = Broad()
        val intentFilter = IntentFilter()
        intentFilter.addAction("action.drivertalk.lossfoucus")
        mContext.applicationContext.registerReceiver(mBroad, intentFilter)
    }

    override fun onWidgetLanguageChanged() {
        if (mDtIvTitle != null) {
            mDtIvTitle!!.text = resources.getString(R.string.tv_drivertalk_title)
        }
        if (mDtIvContent != null) {
            mDtIvContent!!.text = resources.getString(R.string.talking_with_rear_seat_passengers)
        }
        if (mDtBtnTalknow != null) {
            if (mbDriverTalk) {
                mDtBtnTalknow!!.text = resources.getString(R.string.btn_end)
            } else {
                mDtBtnTalknow!!.text = resources.getString(R.string.btn_talknow)
            }
        }
    }

    override fun onCreate() {}

    override fun onStart() {}

    override fun onResume() {
        Log.i("DriverTalkWidgetView", "onResume() +++")
        onSourceChanged(Source.getInstance().getCurrentSource().toString())
    }

    override fun onSourceChanged(currentSource: String?) {
        LogUtils.d("DriverTalkWidgetView", "onSourceChanged(...) -> currentSource:$currentSource")
        if (currentSource != null) {
            var bDriverTalk = false
            var bBtPhone = false
            if (LauncherUtils.SOURCE_DRIVE_TALK == currentSource) {
                bDriverTalk = true
            } else if (LauncherUtils.SOURCE_BT_PHONE == currentSource) {
                bBtPhone = true
            }
            if (bBtPhone != mbBtPhone) {
                onBtPhoneStatusChanged(bBtPhone)
            } else {
                LogUtils.d("DriverTalkWidgetView", "onSourceChanged(...) -> bBtPhone == mbBtPhone : $mbBtPhone")
            }
            if (bDriverTalk != mbDriverTalk) {
                onDriverTalkStatusChanged(bDriverTalk)
            } else {
                LogUtils.d("DriverTalkWidgetView", "onSourceChanged(...) -> bDriverTalk == mbDriverTalk : $mbDriverTalk")
            }
        } else {
            LogUtils.e("DriverTalkWidgetView", "onSourceChanged(...) -> currentSource == null！")
        }
    }

    override fun onStop() {}

    override fun onDestroy() {
        mContext.unregisterReceiver(mBroad)
        if (mHandler != null) {
            mHandler!!.removeCallbacksAndMessages(null)
        }
    }

    override fun registLisenter(presenter: LauncherPresenter) {
        presenter.registerSourceChangedListener(this)
    }

    override fun unRegistLisenter(presenter: LauncherPresenter) {
        presenter.unregisterSourceChangedListener(this)
    }

    override fun isCreated(): Boolean = false

    override fun getView(): View? = mRootView

    override fun onClick(v: View) {
        when (v.id) {
            R.id.dt_ll_bg -> if (isShowBtDialog()) {
                LogUtils.d("DriverTalkWidgetView", "onClick(dt_btn_talknow) -> Bluetooth phone! -> return!")
            } else {
                if (!mbDriverTalk) {
                    LogUtils.d("DriverTalkWidgetView", "onClick(dt_ll_bg) -> startDriverTalk(true)!")
                    startDriverTalk(true)
                } else {
                    LogUtils.d("DriverTalkWidgetView", "onClick(...) -> Already driver talk mode!")
                }
                startDriverTalkApp()
            }
            R.id.dt_btn_talknow -> if (isShowBtDialog()) {
                LogUtils.d("DriverTalkWidgetView", "onClick(dt_btn_talknow) -> Bluetooth phone! -> return!")
            } else if (mbDriverTalk) {
                LogUtils.d("DriverTalkWidgetView", "onClick(dt_btn_talknow) -> startDriverTalk(false)!")
                startDriverTalk(false)
            } else {
                LogUtils.d("DriverTalkWidgetView", "onClick(dt_btn_talknow) -> startDriverTalk(true)!")
                startDriverTalk(true)
            }
        }
    }

    private fun restoreDriverTalkStatus() {
        if (mDtIvContent != null) {
            mbDriverTalk = DriverTalkProxy.getInstance().isDriverTalkMode()
            if (mDtIvContent!!.visibility == View.VISIBLE) {
                if (!mbDriverTalk) {
                    LogUtils.i("DriverTalkWidgetView", "restoreDriverTalkStatus -> Set false!")
                    onDriverTalkStatusChanged(false)
                }
            } else {
                if (mbDriverTalk) {
                    LogUtils.i("DriverTalkWidgetView", "restoreDriverTalkStatus -> Set true!")
                    onDriverTalkStatusChanged(true)
                }
            }
        } else {
            LogUtils.e("DriverTalkWidgetView", "Runnable() -> restoreDriverTalkStatus() -> mDtIvContent == null!")
        }
    }

    private fun startDelayDriverTalk() {
        mbDelayDriverTalk = true
        if (mHandler != null) {
            mHandler!!.postDelayed(mRunableDelayDriverTalk, 1000L)
        }
        setViewEnabled(mDtBtnTalknow, false)
        setViewEnabled(mDtLlBg, false)
    }

    private fun setViewEnabled(view: View?, bEnable: Boolean) {
        if (view == null) {
            LogUtils.e("DriverTalkWidgetView", "setViewEnabled(...) -> view == null！")
        } else if (view.isEnabled != bEnable) {
            view.isEnabled = bEnable
        } else {
            LogUtils.d("DriverTalkWidgetView", "setViewEnabled(...) -> view.isEnabled() == bEnable!")
        }
    }

    private fun startDriverTalk(bStart: Boolean) {
        LogUtils.i("DriverTalkWidgetView", "startDriverTalk($bStart) +++")
        if (bStart) {
            DriverTalkProxy.getInstance().startDriverTalk()
        } else {
            DriverTalkProxy.getInstance().endDriverTalk()
        }
        startDelayDriverTalk()
    }

    private fun sendBroadForDT(num: Int) {
        Log.i("DriverTalkWidgetView", "DriverTalkWidgetView---sendBroadForDT----$num")
        val intent = Intent()
        intent.action = "action.drivertalk"
        intent.putExtra("foucs", num)
        mContext.sendBroadcast(intent)
    }

    private fun onBtPhoneStatusChanged(bBtPhone: Boolean) {
        LogUtils.i("DriverTalkWidgetView", "onBtPhoneStatusChanged -> bBtPhone:$bBtPhone")
        mbBtPhone = bBtPhone
    }

    private fun onDriverTalkStatusChanged(bDriverTalk: Boolean) {
        LogUtils.i("DriverTalkWidgetView", "onDriverTalkStatusChanged -> bDriverTalk:$bDriverTalk")
        if (mDtBtnTalknow == null || mDtIvContent == null) {
            LogUtils.e("DriverTalkWidgetView", "mDtBtnTalknow == null || mDtIvContent == null!")
            return
        }
        if (bDriverTalk) {
            mDtIvContent!!.visibility = View.VISIBLE
            mDtBtnTalknow!!.setText(R.string.btn_end)
            mbDriverTalk = true
        } else {
            mDtIvContent!!.visibility = View.INVISIBLE
            mDtBtnTalknow!!.setText(R.string.btn_talknow)
            mbDriverTalk = false
        }
        setViewEnabled(mDtBtnTalknow, true)
        setViewEnabled(mDtLlBg, true)
        if (mHandler != null) {
            mHandler!!.removeCallbacks(mRunableDelayDriverTalk)
        }
    }

    fun startDriverTalkApp() {
        val i = Intent("android.intent.action.MAIN")
        i.setClassName("com.sz.hsae.ku_usm", "com.sz.hsae.ku_usm.activity.DriverTalkActivity")
        i.addFlags(270532608)
        mContext.startActivity(i)
    }

    private inner class Broad : BroadcastReceiver() {
        override fun onReceive(arg0: Context, arg1: Intent) {
            if ("action.drivertalk.lossfoucus" == arg1.action) {
                mDtIvContent!!.visibility = View.INVISIBLE
                mDtBtnTalknow!!.setText(R.string.btn_talknow)
            }
        }
    }

    private fun isShowBtDialog(): Boolean {
        if (!BtPhoneProxy.getInstance().getCallState() && !LauncherPresenter.getInstance(mContext)!!.getTmsCallState()) {
            return false
        }
        StartActivityHelper.getInstance(mContext)!!.showCustomBtPhoneDialog()
        LogUtils.d("DriverTalkWidgetView", "isShowBtDialog() == true! showCustomBtPhoneDialog()!")
        return true
    }
}
