package com.hsae.d531mc.launcher.ui.view.widgetview
import com.hsae.d531mc.launcher.ui.presenter.LauncherPresenter
import com.hsae.d531mc.launcher.ui.utils.LauncherUtils
import com.hsae.d531mc.launcher.core.utils.LogUtils
import com.hsae.d531mc.launcher.ui.utils.StartActivityHelper
import com.hsae.d531mc.launcher.slideing.WidgetSlidingChoose
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.support.v4.view.MotionEventCompat
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.RelativeLayout
import android.widget.TextView
import com.hsae.autosdk.carlife.CarLifeProxy
import com.hsae.autosdk.settings.AutoSettings
import com.hsae.d531mc.launcher.ui.R
class CarLifeWidgetView : MyBaseWidgetView, LauncherPresenter.PhoneStateLisenter {
    private var carLifeStatus: Boolean = false
    private var llCarLife: LinearLayout? = null
    private var llMap: LinearLayout? = null
    private lateinit var mContext: Context
    private var mtvBaiduCarLife: TextView? = null
    private var mtvBaiduMap: TextView? = null
    private var myOnclickLisenter: View.OnClickListener
    private var rlCarLifeBg: RelativeLayout? = null
    private var rootView: View? = null
    private var tvNotConnectText: TextView? = null
    private var tvTitle: TextView? = null

    constructor(context: Context) : this(context, null)

    constructor(context: Context, attrs: AttributeSet?) : this(context, attrs, 0)

    constructor(context: Context, attrs: AttributeSet?, defStyleAttr: Int) : super(context, attrs, defStyleAttr) {
        myOnclickLisenter = View.OnClickListener { view ->
            val isSatrCarLife = StartActivityHelper.getInstance(mContext)!!.getCanOpenCarLife()
            LogUtils.i(TAG, "onClick -> isStartCarLife == $isSatrCarLife")
            if (!isSatrCarLife) {
                StartActivityHelper.getInstance(mContext)!!.showCustomCarLifeDialog()
                // CarLife 总开关关闭时，仅提示开启，不再继续拉起频道/设置页（与新主题行为一致）
                return@OnClickListener
            }
            when (view.id) {
                R.id.rl_carlife_bg -> {
                    if (carLifeStatus || Settings.System.getInt(mContext.contentResolver, "CarLifeSwitch", 1) == 1) {
                        LogUtils.i(TAG, "onClick -> rl_carlife_bg 链接状态点击 ")
                        val intent = Intent()
                        intent.flags = 270532608
                        intent.setClassName(mContext.getString(R.string.CarLife_package_name), mContext.getString(R.string.CarLife_class_name))
                        try {
                            mContext.startActivity(intent)
                        } catch (e: Exception) {
                            e.printStackTrace()
                            return@OnClickListener
                        }
                    } else {
                        LogUtils.i(TAG, "onClick -> rl_carlife_bg 没有链接状态下的点击 ")
                        AutoSettings.getInstance().startSettingForPage(mContext, 0, null, 10000)
                    }
                }
                R.id.ll_carlife -> {
                    LogUtils.i(TAG, "onClick -> start carlife icon")
                    CarLifeProxy.getInstance().showWithChanel(MotionEventCompat.ACTION_MASK)
                }
                R.id.ll_map -> {
                    LogUtils.i(TAG, "onClick -> start carlife map")
                    CarLifeProxy.getInstance().showWithChanel(1)
                }
            }
        }
        mContext = context
        LogUtils.i(TAG, "onCreate -> getPhoneLinkState -> " + LauncherPresenter.getInstance(context.applicationContext)!!.getPhoneLinkState())
        initView(context)
        if (LauncherPresenter.getInstance(context.applicationContext)!!.getPhoneLinkState()) {
            onPhoneStateChanged(true)
        }
    }

    override fun onWidgetLanguageChanged() {
        LogUtils.i(TAG, "onPhoneLanguageChanged -> isHighConfigurationCar:" + LauncherUtils.isHighConfigurationCar())
        tvTitle!!.text = mContext.resources.getString(R.string.widget_carlife_title)
        mtvBaiduCarLife!!.text = resources.getString(R.string.widget_carlife_icon_title)
        mtvBaiduMap!!.text = resources.getString(R.string.widget_map_icon_title)
        if (LauncherUtils.isHighConfigurationCar()) {
            tvNotConnectText!!.text = mContext.resources.getString(R.string.widget_carlife_not_connect_avnt_text)
        } else {
            tvNotConnectText!!.text = mContext.resources.getString(R.string.widget_carlife_not_connect_default_text)
        }
    }

    override fun onCreate() {}

    override fun onStart() {
        LogUtils.d(TAG, "onStart()")
        refreshBackGround()
    }

    override fun onResume() {}

    override fun onStop() {}

    override fun onDestroy() {}

    override fun isCreated(): Boolean = false

    override fun registLisenter(presenter: LauncherPresenter) {
        LogUtils.d(TAG, "registLisenter()")
        onPhoneStateChanged(CarLifeProxy.getInstance().isConnected())
        presenter.registPhoneStateLisenter(this)
    }

    override fun unRegistLisenter(presenter: LauncherPresenter) {}

    private fun initView(context: Context) {
        removeAllViews()
        rootView = LayoutInflater.from(context).inflate(R.layout.widget_carlife_layout, this as ViewGroup, false)
        rlCarLifeBg = rootView!!.findViewById(R.id.rl_carlife_bg)
        llCarLife = rootView!!.findViewById(R.id.ll_carlife)
        tvNotConnectText = rootView!!.findViewById(R.id.tv_carlife_not_connect_default_text)
        llMap = rootView!!.findViewById(R.id.ll_map)
        tvTitle = rootView!!.findViewById(R.id.widget_carlife_title)
        mtvBaiduCarLife = rootView!!.findViewById(R.id.tv_baidu_carlife)
        mtvBaiduMap = rootView!!.findViewById(R.id.tv_baidu_map)
        refreshBackGround()
        if (LauncherUtils.isHighConfigurationCar()) {
            LogUtils.d(TAG, "initView(...) -> isHighConfigurationCar() == true!")
            tvNotConnectText!!.text = mContext.resources.getString(R.string.widget_carlife_not_connect_avnt_text)
        } else {
            LogUtils.d(TAG, "initView(...) -> isHighConfigurationCar() == false!")
        }
        rlCarLifeBg!!.setOnClickListener(myOnclickLisenter)
        llCarLife!!.setOnClickListener(myOnclickLisenter)
        llMap!!.setOnClickListener(myOnclickLisenter)
        rlCarLifeBg!!.setOnLongClickListener { view ->
            val intent = Intent(mContext, WidgetSlidingChoose::class.java)
            LauncherUtils.startActivityAsCurrentUser(mContext, intent, true)
            true
        }
    }

    override fun getView(): View? = rootView

    private fun refreshBackGround() {
        LogUtils.i(TAG, "refreshBackGround -> carLifeStatus:$carLifeStatus")
        if (!carLifeStatus) {
            rlCarLifeBg!!.setBackgroundResource(R.drawable.widget_carlife)
            llCarLife!!.visibility = View.GONE
            llMap!!.visibility = View.GONE
            tvTitle!!.visibility = View.VISIBLE
            tvNotConnectText!!.visibility = View.VISIBLE
            return
        }
        rlCarLifeBg!!.setBackgroundResource(R.drawable.widget_public_bg1)
        tvNotConnectText!!.visibility = View.GONE
        tvTitle!!.visibility = View.VISIBLE
        llCarLife!!.visibility = View.VISIBLE
        llMap!!.visibility = View.VISIBLE
    }

    private fun getCanOpenCarLife(): Boolean {
        val value = Settings.System.getInt(mContext.contentResolver, "CarLifeSwitch", 1)
        return value == 1
    }

    override fun onPhoneStateChanged(isConnected: Boolean) {
        LogUtils.i(TAG, "onPhoneStateChanged -> isConnected:$isConnected")
        carLifeStatus = isConnected
        refreshBackGround()
    }

    companion object {
        private const val SETTING_LINK_CLASS = "com.hsae.d531mc.systemsetting.ConnectSettingActivity"
        private const val SETTING_PACKAGE = "com.hsae.d531mc.systemsetting"
        private const val TAG = "CarLifeWidgetView"
    }
}
