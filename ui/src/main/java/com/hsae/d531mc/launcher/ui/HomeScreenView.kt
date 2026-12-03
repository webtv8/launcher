package com.hsae.d531mc.launcher.ui
import com.hsae.d531mc.launcher.ui.air.presenter.impl.AirConditionPresenterImpl
import com.hsae.d531mc.launcher.ui.air.view.impl.AirConditionViewImpl
import com.hsae.d531mc.launcher.ui.AllMenuActivity
import com.hsae.d531mc.launcher.core.AppState
import com.hsae.d531mc.launcher.ui.view.BaseLauncherView
import com.hsae.d531mc.launcher.core.event.GridColumnsChangedEvent
import com.hsae.d531mc.launcher.ui.utils.GridColumnsManager
import com.hsae.d531mc.launcher.ui.dialog.GridColumnsSelectDialog
import com.hsae.d531mc.launcher.core.event.HomeIconSelectedEvent
import com.hsae.d531mc.launcher.ui.slideing.HomeSlidingChoose
import com.hsae.d531mc.launcher.ui.utils.IconBean
import com.hsae.d531mc.launcher.core.utils.IconStatusBean
import com.hsae.d531mc.launcher.core.utils.LanguageManager
import com.hsae.d531mc.launcher.ui.LauncherActivity
import com.hsae.d531mc.launcher.ui.presenter.LauncherPresenter
import com.hsae.d531mc.launcher.ui.utils.LauncherUtils
import com.hsae.d531mc.launcher.core.utils.LogUtils
import com.hsae.d531mc.launcher.core.event.MapAutoStatusEvent
import com.hsae.d531mc.launcher.ui.view.widgetview.MyBaseWidgetView
import com.hsae.d531mc.launcher.core.event.ScreenStatusEvent
import com.hsae.d531mc.launcher.ui.utils.SharedHelper
import com.hsae.d531mc.launcher.ui.utils.ShortcutBarHelper
import com.hsae.d531mc.launcher.ui.utils.StartActivityHelper
import com.hsae.d531mc.launcher.core.event.SvmStatusEvent
import com.hsae.d531mc.launcher.ui.utils.ThirdPartyAppManager
import com.hsae.d531mc.launcher.core.event.ThirdPartyAppsChangedEvent
import com.hsae.d531mc.launcher.ui.utils.ThirdPartyIconFactory
import com.hsae.d531mc.launcher.ui.utils.UsbStatusManager
import com.hsae.d531mc.launcher.ui.view.widgetview.WidgetControl
import com.hsae.d531mc.launcher.core.contract.AllMenuIconsChangedListener
import com.hsae.d531mc.launcher.core.contract.SeatControlOptionListener
import com.hsae.d531mc.launcher.core.contract.RenderingViewChangedListener
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Handler
import android.os.Message
import android.os.RemoteException
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RelativeLayout
import android.widget.TextView
import com.hsae.autosdk.autotest.AutomationTest
import com.hsae.autosdk.map.MapDayAndNightManager
import com.hsae.autosdk.os.Soc
import com.hsae.autosdk.reverse.Reverse
import com.hsae.autosdk.settings.AutoSettings
import com.hsae.autosdk.vehicle.Vehicle
import de.greenrobot.event.EventBus
import de.greenrobot.event.Subscribe
import de.greenrobot.event.ThreadMode
import tianshuang.globalkey.JGlobalKeyIF

class HomeScreenView(context: Context) : BaseLauncherView(context), UsbStatusManager.UsbStatusLisenter, LauncherPresenter.PhoneStateLisenter, SeatControlOptionListener, AllMenuIconsChangedListener {
    private var acIntent: Intent? = null
    private var allMenuIntent: Intent? = null
    private var btPhoneIntent: Intent? = null
    private var firstWidgetView: MyBaseWidgetView? = null
    private var firstWidgetViewtype: Int = 0
    private var fourTitle: String? = null
    private var hasMyMusic: Boolean = false
    private var hasMyPhoto: Boolean = false
    private var hasMyVideo: Boolean = false
    private var hasUsbMusic: Boolean = false
    private var hasUsbPhoto: Boolean = false
    private var hasUsbVideo: Boolean = false
    private var iconMap: MutableMap<String, IconBean>? = null
    private var ignEnable = false
    private var ignStatus: Int = 0
    private var isCarlifeConnected = false
    private var isFourCanUse = true
    private var isRemove = false
    private var isSecondCanUse = true
    private var isThirdCanUse = true
    private var ivMapStarting: ImageView? = null
    private var launcherPresenter: LauncherPresenter? = null
    var mAirCompactView: AirConditionViewImpl? = null
    private var mBitmapMask: Bitmap? = null
    private var mFourTitleDefault: String? = null
    private var mGridColumnsDialog: GridColumnsSelectDialog? = null
    private var mListShotCutButton: MutableList<IconBean>? = null
    private var mOnToucherListener: View.OnTouchListener? = null
    private var mRenderingListener: RenderingViewChangedListener? = null
    private var mRunnableDayNightChanged: Runnable? = null
    private var mRunnableJudgeItemLongPress: Runnable? = null
    private var mRunnableResetDefault: Runnable? = null
    private var mRunnableSetRenderingListener: Runnable? = null
    private var mRunnableStartFinished: Runnable? = null
    private var mSecondTitleDefault: String? = null
    private var mThirdTitleDefault: String? = null
    private var mbAlreadSetListener: Boolean = false
    private var mbClick: Boolean = false
    private var mbDelayStart: Boolean = false
    private var mbFirstSaveHomePage: Boolean = false
    private var mbFirstSaveWidget: Boolean = false
    private var mbFirstShowingLogoFinished: Boolean = false
    private var mbFirstStart: Boolean = false
    private var mbHightConfgCar: Boolean = false
    private var mbIconEnable: Boolean = false
    private var mbInitOk: Boolean = false
    private var mbLongPress: Boolean = false
    private var mbResetDefault: Boolean = false

    // 快捷栏槽位跟随列数设置（4/6/8）：第 1 槽固定全部菜单入口，第 2~4 槽沿用原有键，第 5~8 槽动态生成
    private var mColumns: Int = 4
    private var shortcutBar: ShortcutBarHelper? = null
    private var slotViews: List<ShortcutBarHelper.Slot> = emptyList()
    private var llShortcutBar: LinearLayout? = null
    private var mPressView: View? = null
    private var extraTitleKeys: List<String> = emptyList()
    private var extraTitles: MutableList<String?> = ArrayList()
    private var extraCanUse: MutableList<Boolean> = ArrayList()

    private fun findSlotIndex(v: View?): Int {
        if (v == null) {
            return -1
        }
        for (i in slotViews.indices) {
            if (slotViews[i].container === v) {
                return i
            }
        }
        return -1
    }

    private fun buildExtraSlotKeys() {
        extraTitleKeys = LauncherUtils.EXTRA_SLOT_TITLE_KEYS.take(mColumns - 4)
        extraTitles = ArrayList()
        extraCanUse = ArrayList()
        for (i in extraTitleKeys.indices) {
            extraTitles.add(null)
            extraCanUse.add(true)
        }
    }
    private var mediaIntent: Intent? = null
    private val miArrayId = intArrayOf(R.drawable.public_first_pre_bg, R.drawable.public_second_pre_bg, R.drawable.public_third_pre_bg)
    private var miLastDayNightMode: Int = 0
    private var miPressId: Int = 0
    private var miResIdCurrentLogo: Int = 0
    private var miSeatSupport: Int = 0
    private var mivViewLast: ImageView? = null
    private var mojiIntent: Intent? = null
    private var mstrIconPackage: String? = null
    private var mtvViewLast: TextView? = null
    private var myHandler: Handler? = null
    private var myLanguageLisenter: MyLanguageLisenter? = null
    private var photoEnable = false
    private var pictureIntent: Intent? = null
    private var radioIntent: Intent? = null
    private var rlMap: RelativeLayout? = null
    private var rlWidgetFirstLayout: LinearLayout? = null
    private var rlWidgetSecondLayout: LinearLayout? = null
    private var rlmain: LinearLayout? = null
    private var rootView: View? = null
    private var sHelper: SharedHelper? = null
    private var secondTitle: String? = null
    private var secondWidgetView: MyBaseWidgetView? = null
    private var secondWidgetViewtype: Int = 1
    private var sendNum: Int = 0
    private var sharedHelper: SharedHelper? = null
    private var startActivityHelper: StartActivityHelper? = null
    private var svmEnable = false
    private var svmToMapListener: AutomationTest.SvmToMapListener? = null
    private var thirdTitle: String? = null
    private var videoEnable = false
    private var videoIntent: Intent? = null
    private var widgetControl: WidgetControl? = null

    private fun dayNightModeChanged(iMode: Int, drawable: Drawable) {
        if (AppState.app.getLauncherService() != null) {
            AppState.app.getLauncherService()!!.dayNightModeChanged(iMode, drawable)
        }
    }

    init {
        firstWidgetViewtype = 0
        secondWidgetViewtype = 1
        isSecondCanUse = true
        isThirdCanUse = true
        isFourCanUse = true
        ignEnable = false
        videoEnable = false
        photoEnable = false
        svmEnable = false
        isCarlifeConnected = false
        mbFirstStart = true
        isRemove = false
        sendNum = 0
        myHandler = object : Handler() {
            override fun handleMessage(msg: Message) {
                super.handleMessage(msg)
                when (msg.what) {
                    GET_DATA -> {
                        if (startActivityHelper == null) {
                            LogUtils.d(TAG, "handleMessage(...) -> helper released, skip GET_DATA!")
                            return@handleMessage
                        }
                        IconStatusBean.getInstance().cameraType = msg.arg1
                        IconStatusBean.getInstance().svmStatus = msg.arg2
                        svmEnable = IconStatusBean.getInstance().isSvmEnable
                        ignEnable = IconStatusBean.getInstance().isIgnEnable
                        LogUtils.d(TAG, "handleMessage(...) -> ignEnable:$ignEnable,svmEnable:$svmEnable")
                        refreshIcons(LauncherActivity.themeTag)
                        mbInitOk = true
                        if (miSeatSupport != 0) {
                            onSeatControlOptionChanged(miSeatSupport)
                        }
                        if (mstrIconPackage != null && resources.getString(R.string.ble_package_name) == mstrIconPackage) {
                            onAllMenuIconsChanged(mstrIconPackage!!, mbIconEnable)
                            mstrIconPackage = null
                        }
                        saveHomePageEditStatus(false)
                    }
                    MSG_DAY_AND_NIGHT_UPDATE -> {
                        AppState.mDayNightMode = msg.arg1
                        mRunnableDayNightChanged!!.run()
                    }
                    MSG_START_RENDERING -> LogUtils.d(TAG, "handleMessage(...) -> BaiduMap MSG_START_RENDERING!")
                    MSG_HIDE_SURFACEVIEW -> LogUtils.d(TAG, "handleMessage(...) -> BaiduMap MSG_HIDE_SURFACEVIEW!")
                }
            }
        }
        miLastDayNightMode = -1
        mRunnableDayNightChanged = Runnable {
            if (miLastDayNightMode != AppState.mDayNightMode) {
                if (AppState.mDayNightMode == 0) {
                    mBitmapMask = (resources.getDrawable(R.drawable.map_starting) as BitmapDrawable).bitmap
                    dayNightModeChanged(AppState.mDayNightMode, resources.getDrawable(R.drawable.map_starting))
                } else {
                    mBitmapMask = (resources.getDrawable(R.drawable.map_night_starting) as BitmapDrawable).bitmap
                    dayNightModeChanged(AppState.mDayNightMode, resources.getDrawable(R.drawable.map_night_starting))
                }
                miLastDayNightMode = AppState.mDayNightMode
                LogUtils.d(TAG, "mRunnableDayNightChanged() -> BaiduMap mDayNightMode:" + AppState.mDayNightMode)
            } else {
                LogUtils.d(TAG, "mRunnableDayNightChanged() -> BaiduMap miLastDayNightMode not changed:$miLastDayNightMode")
            }
            miResIdCurrentLogo = if (AppState.mDayNightMode == 0) R.drawable.map_starting else R.drawable.map_night_starting
            if (mbFirstShowingLogoFinished) {
            }
            ivMapStarting!!.setImageResource(miResIdCurrentLogo)
        }
        mRunnableSetRenderingListener = object : Runnable {
            override fun run() {
            if (!AppState.app.setRenderingViewChangedListener(mRenderingListener!!)) {
                if (myHandler != null) {
                    myHandler!!.postDelayed(this, 200L)
                    return
                }
                return
            }
            LogUtils.i(TAG, "setRenderingViewChangedListener -> OK!")
            }
        }
        mbFirstSaveWidget = true
        mbFirstSaveHomePage = true
        mRunnableJudgeItemLongPress = Runnable {
            mbLongPress = true
            val pressed = mPressView
            // 槽位容器动态生成无 id（miPressId 恒为 View.NO_ID），判定改用按压视图引用
            if (pressed == null) {
                LogUtils.w(TAG, "mRunnableJudgeItemLongPress() -> OnItemLongClickListener(...) -> pressed == null")
                return@Runnable
            }
            var bLongPress = false
            val slotIndex = findSlotIndex(pressed)
            if (slotIndex == 0) {
                // 第 1 槽长按：弹出屏幕居中的"显示图标"选择菜单（4 x 4 / 6 x 5 / 8 x 6）
                showGridColumnsDialog()
                bLongPress = true
            } else if (slotIndex > 0) {
                val iconIntent = Intent(mContext, HomeSlidingChoose::class.java)
                mContext!!.startActivity(iconIntent)
                bLongPress = true
            }
            if (bLongPress) {
                AutoSettings.getInstance().SetBeepAction()
            }
        }
        mOnToucherListener = View.OnTouchListener { v, event ->
            var viewGroup: ViewGroup?
            LogUtils.d(TAG, "OnTouchListener() -> getAction():" + event.action)
            if (v.id == R.id.rl_map) {
                if (!AppState.app.getEnterMapEnable()) {
                    LogUtils.w(TAG, "OnTouchListener -> rl_map 1 getEnterMapEnable false -> return!")
                    return@OnTouchListener false
                }
                LogUtils.i(TAG, "OnTouchListener -> rl_map 1")
                startActivityHelper!!.startIconIntent(iconMap!!.get(mContext!!.resources.getString(R.string.baidumap_package_name))!!)
                AppState.app.pressMapWidget(event)
                return@OnTouchListener false
            }
            var ivView: ImageView? = null
            var tvView: TextView? = null
            viewGroup = if (LauncherActivity.themeTag == 1) (v as ViewGroup).getChildAt(1) as ViewGroup else (v as ViewGroup).getChildAt(0) as ViewGroup
            if (viewGroup != null) {
                ivView = viewGroup.getChildAt(0) as ImageView
                tvView = viewGroup.getChildAt(1) as TextView
            }
            if (ivView == null || tvView == null) {
                LogUtils.e(TAG, "OnTouchListener() -> ivView == null || tvView == null!")
                return@OnTouchListener false
            }
            val bChanged = ivView.alpha == 1.0f
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    ivView.setImageDrawable(resources.getDrawable(miArrayId[LauncherActivity.themeTag]))
                    ivView.scaleType = ImageView.ScaleType.FIT_XY
                    tvView.alpha = 0.55f
                    mbClick = true
                    mbLongPress = false
                    if (myHandler != null) {
                        myHandler!!.removeCallbacks(mRunnableJudgeItemLongPress!!)
                        myHandler!!.postDelayed(mRunnableJudgeItemLongPress!!, 500L)
                    }
                    mivViewLast = ivView
                    mtvViewLast = tvView
                    miPressId = v.id
                    mPressView = v
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (myHandler != null) {
                        myHandler!!.removeCallbacks(mRunnableJudgeItemLongPress!!)
                        mivViewLast = null
                    }
                    miPressId = -1
                    ivView.setImageDrawable(null)
                    if (tvView.alpha == 0.55f) {
                        tvView.alpha = 1.0f
                    }
                    if (!mbClick || mbLongPress || !bChanged) {
                        if (mbLongPress) {
                            LogUtils.i(TAG, "OnTouchListener() -> mbLongPress == true!")
                            mbLongPress = false
                        } else if (bChanged) {
                            LogUtils.d(TAG, "OnTouchListener() -> View disabled!")
                        } else {
                            LogUtils.d(TAG, "OnTouchListener() -> mbClick == false!")
                        }
                    } else {
                        mbClick = false
                        val slotIndex = findSlotIndex(v)
                        when {
                            v.id == R.id.rl_map -> {
                                if (!AppState.app.getEnterMapEnable()) {
                                    LogUtils.w(TAG, "OnTouchListener -> rl_map 1 getEnterMapEanble false -> return!")
                                } else {
                                    LogUtils.i(TAG, "OnTouchListener -> rl_map 1")
                                    startActivityHelper!!.startIconIntent(iconMap!!.get(mContext!!.resources.getString(R.string.baidumap_package_name))!!)
                                    AppState.app.pressMapWidget(event)
                                }
                            }
                            slotIndex == 0 -> {
                                LogUtils.i(TAG, "OnTouchListener -> ll_menu_all")
                                val intent = Intent(mContext, AllMenuActivity::class.java)
                                AppState.app.setAllMenuCurrentPage(0)
                                mContext!!.startActivity(intent)
                                mbClick = true
                            }
                            slotIndex == 1 -> {
                                LogUtils.i(TAG, "OnTouchListener -> ll_second_all")
                                if (isSecondCanUse) {
                                    startIntent(LauncherUtils.SECOND_TITLE)
                                }
                                mbClick = true
                            }
                            slotIndex == 2 -> {
                                LogUtils.i(TAG, "OnTouchListener -> ll_third_all")
                                if (isThirdCanUse) {
                                    startIntent(LauncherUtils.THIRD_TITLE)
                                }
                                mbClick = true
                            }
                            slotIndex == 3 -> {
                                LogUtils.i(TAG, "OnTouchListener -> ll_four_all")
                                if (isFourCanUse) {
                                    startIntent(LauncherUtils.FOUR_TITLE)
                                }
                                mbClick = true
                            }
                            slotIndex > 3 -> {
                                LogUtils.i(TAG, "OnTouchListener -> extra slot $slotIndex")
                                val i = slotIndex - 4
                                if (i < extraCanUse.size && extraCanUse[i]) {
                                    startIntent(extraTitleKeys[i])
                                }
                                mbClick = true
                            }
                        }
                        if (mbClick && ivView.alpha == 1.0f) {
                            AutoSettings.getInstance().SetBeepAction()
                        }
                    }
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val iPosX = event.x.toInt()
                    val iPosY = event.y.toInt()
                    LogUtils.d(TAG, "OnTouchListener() -> iPosX：$iPosX,iPosY：$iPosY")
                    // 槽位尺寸随列数缩放，边界改用视图实际宽高
                    if (iPosX <= 0 || iPosX >= v.width || iPosY <= 0 || iPosY >= v.height) {
                        if (mbClick) {
                            ivView.setImageDrawable(null)
                            if (tvView.alpha == 0.55f) {
                                tvView.alpha = 1.0f
                            }
                            mbClick = false
                        }
                        mbLongPress = false
                        if (myHandler != null) {
                            myHandler!!.removeCallbacks(mRunnableJudgeItemLongPress!!)
                            mivViewLast = null
                        }
                    } else {
                        LogUtils.d(TAG, "OnTouchListener() -> mbClick == true!")
                        if (!mbClick) {
                            ivView.setImageDrawable(resources.getDrawable(miArrayId[LauncherActivity.themeTag]))
                            ivView.scaleType = ImageView.ScaleType.FIT_XY
                            tvView.alpha = 0.55f
                            if (myHandler != null) {
                                myHandler!!.removeCallbacks(mRunnableJudgeItemLongPress!!)
                                mivViewLast = ivView
                                myHandler!!.postDelayed(mRunnableJudgeItemLongPress!!, 500L)
                            }
                            mbClick = true
                        }
                    }
                    true
                }
                MotionEvent.ACTION_CANCEL -> {
                    ivView.setImageDrawable(null)
                    if (tvView.alpha == 0.55f) {
                        tvView.alpha = 1.0f
                    }
                    if (myHandler != null) {
                        myHandler!!.removeCallbacks(mRunnableJudgeItemLongPress!!)
                    }
                    mbClick = false
                    mbLongPress = false
                    miPressId = -1
                    true
                }
                else -> true
            }
        }
        mRunnableResetDefault = Runnable {
            val bIsAvcDevice = LauncherUtils.isAvcDevice()
            val packageKey = if (bIsAvcDevice) mContext!!.getString(R.string.radio_package_name) else mContext!!.getString(R.string.secondary_music_package_name)
            sHelper!!.setStringSharedPreferences(LauncherUtils.SECOND_TITLE, packageKey, false)
            val packageKey2 = if (bIsAvcDevice) mContext!!.getString(R.string.secondary_music_package_name) else mContext!!.getString(R.string.secondary_baidu_package_name)
            sHelper!!.setStringSharedPreferences(LauncherUtils.THIRD_TITLE, packageKey2, false)
            val packageKey3 = if (bIsAvcDevice) mContext!!.getString(R.string.CarLife_package_name) else mContext!!.getString(R.string.secondary_mymenu_package_name)
            sHelper!!.setStringSharedPreferences(LauncherUtils.FOUR_TITLE, packageKey3, true)
            mbResetDefault = false
            LogUtils.i(TAG, "judgeResetDefault -> Saving default data finished!")
        }
        mRenderingListener = object : RenderingViewChangedListener {
            override fun onRenderingViewChanged(bShowLogo: Boolean, bShotCut: Boolean, bmLast: Bitmap, bForce: Boolean) {
                LogUtils.d(TAG, "onRenderingViewChanged -> bShowLogo:$bShowLogo,bShotCut:$bShotCut,mbFirstShowingLogoFinished:$mbFirstShowingLogoFinished,bForce:$bForce")
                if (ivMapStarting != null && ivMapStarting!!.visibility != View.VISIBLE) {
                    ivMapStarting!!.visibility = View.VISIBLE
                }
            }
        }
        mRunnableStartFinished = Runnable {
            mbFirstShowingLogoFinished = true
            if (ivMapStarting != null && ivMapStarting!!.visibility != View.GONE) {
                LogUtils.d(TAG, "mRunnableStartFinished -> Delay hiding logo finished!")
                ivMapStarting!!.setImageResource(miResIdCurrentLogo)
                ivMapStarting!!.visibility = View.GONE
            }
        }
        mContext = context
        launcherPresenter = LauncherPresenter.getInstance(mContext)
        widgetControl = WidgetControl(mContext!!, launcherPresenter!!)
        sharedHelper = SharedHelper(mContext!!)
        startActivityHelper = StartActivityHelper(mContext!!)
        sHelper = SharedHelper(context)
        mbHightConfgCar = LauncherUtils.isHighConfigurationCar()
        AppState.app.setHightConfgCar(mbHightConfgCar)
        initView(context)
        EventBus.getDefault().register(this)
        iconMap = HashMap()
        startActivityHelper!!.initAllMenuData(null, iconMap!!)
        myLanguageLisenter = MyLanguageLisenter()
        launcherPresenter!!.registPhoneStateLisenter(this)
        isCarlifeConnected = launcherPresenter!!.isCarLifeConnected()
        LanguageManager.getInstance().registerMapVolumeLisenter(myLanguageLisenter!!)
        UsbStatusManager.getInstance().registerUsbStatusLisenter(this)
        registMapDayNightModeCallback()
        initDate()
        if (myHandler != null) {
            myHandler!!.post {
                val it = Intent("com.hsae.auto.AIR_SERVICE")
                getContext()!!.startService(it)
                LogUtils.d(TAG, "HomeScreenView onCreate() -> startService(it)!!!")
            }
        }
        mRunnableDayNightChanged!!.run()
        AppState.app.setSeatControlListener(this)
        AppState.app.registerAllMenuIconsChangedListener(this)
        getDefaultTitle()
        if (!AppState.app.isAvcDevice()) {
            mRunnableSetRenderingListener!!.run()
        } else {
            LogUtils.d(TAG, "HomeScreenView onCreate() -> It's AVC device!")
        }
    }

    @SuppressLint("NewApi")
    private fun initView(context: Context) {
        rootView = LayoutInflater.from(context).inflate(R.layout.home_screen, this as ViewGroup, false)
        // 快捷栏槽位跟随列数设置（4/6/8），全部槽位（含第 1 槽）动态生成，须在设置监听前完成
        llShortcutBar = rootView!!.findViewById(R.id.ll_select_home_style_cute_bg) as LinearLayout
        mColumns = GridColumnsManager.getColumns(mContext!!)
        shortcutBar = ShortcutBarHelper(mContext!!)
        slotViews = shortcutBar!!.apply(llShortcutBar!!, mColumns)
        attachSlotListeners()
        buildExtraSlotKeys()
        rlmain = rootView!!.findViewById(R.id.su2_test) as LinearLayout
        ivMapStarting = rootView!!.findViewById(R.id.iv_starting) as ImageView
        rlMap = rootView!!.findViewById(R.id.rl_map) as RelativeLayout
        rlMap!!.setOnTouchListener(mOnToucherListener)
        applyMapHeight(mColumns)
        syncServiceMapHeight(mColumns)
        rlWidgetFirstLayout = rootView!!.findViewById(R.id.rl_widget_first_layout) as LinearLayout
        rlWidgetSecondLayout = rootView!!.findViewById(R.id.rl_widget_second_layout) as LinearLayout
        firstWidgetViewtype = getSelectorData(LauncherUtils.SELECTOR_FIRST_DATA, false)
        secondWidgetViewtype = getSelectorData(LauncherUtils.SELECTOR_SECOND_DATA, false)
        judgetWidgetToShow(false, true, firstWidgetViewtype, secondWidgetViewtype)
        widgetControl!!.initWidgetView(rlWidgetFirstLayout!!, rlWidgetSecondLayout!!, firstWidgetViewtype, secondWidgetViewtype)
        widgetControl!!.onWidgetControlCreate(firstWidgetViewtype, secondWidgetViewtype)
        if (LauncherUtils.isAvcDevice()) {
            LogUtils.i(TAG, "initView -> 低配车型，隐藏导航")
            rlMap!!.visibility = View.GONE
            mAirCompactView = AirConditionViewImpl(AppState.app.appContext, AirConditionViewImpl.ViewType.CompactView, rlmain!!, AirConditionPresenterImpl.getInstance()!!, 3)
            AirConditionPresenterImpl.getInstance()!!.addView(mAirCompactView!!)
        }
    }

    /** 槽位容器随列数重新生成，须重新挂载触摸监听 */
    private fun attachSlotListeners() {
        for (slot in slotViews) {
            slot.container.setOnTouchListener(mOnToucherListener)
        }
    }

    /** 列数切换后按图标缩小量同步地图容器与启动遮罩高度（4/6/8→540/610/650px） */
    private fun applyMapHeight(columns: Int) {
        if (rlMap == null || ivMapStarting == null) {
            return
        }
        val height = GridColumnsManager.mapHeight(columns)
        val mapLp = rlMap!!.layoutParams
        mapLp.height = height
        rlMap!!.layoutParams = mapLp
        val startingLp = ivMapStarting!!.layoutParams
        startingLp.height = height
        ivMapStarting!!.layoutParams = startingLp
    }

    /** 首页地图高度变化时同步 LauncherService 的地图悬浮窗（服务未启动则跳过） */
    private fun syncServiceMapHeight(columns: Int) {
        AppState.app.getLauncherService()?.updateMapHeight(columns)
    }

    /** 惰性创建并显示列数选择对话框（第 1 槽长按入口） */
    private fun showGridColumnsDialog() {
        if (mContext == null) {
            LogUtils.w(TAG, "showGridColumnsDialog() -> mContext == null!")
            return
        }
        if (mGridColumnsDialog == null) {
            mGridColumnsDialog = GridColumnsSelectDialog(mContext!!)
            // 关闭（选项/关闭按钮/失焦）后恢复地图悬浮窗触摸
            mGridColumnsDialog!!.setOnDismissListener {
                AppState.app.setMapWindowTouchable(true)
            }
        }
        // 厂商 WMS 输入层级中地图悬浮窗(2002)压过弹窗(2008)：弹窗期间临时禁用其触摸
        AppState.app.setMapWindowTouchable(false)
        mGridColumnsDialog!!.show()
    }

    private fun saveWidgetEditStatus(bChanged: Boolean, bForce: Boolean, iFirst: Int, iSecond: Int) {
        if (mbFirstSaveWidget) {
            mbFirstSaveWidget = false
        }
    }

    private fun saveHomePageEditStatus(bChanged: Boolean) {
        if (mbFirstSaveHomePage || bChanged) {
            if (mListShotCutButton == null) {
                mListShotCutButton = ArrayList()
            } else {
                mListShotCutButton!!.clear()
            }
            mListShotCutButton!!.add(iconMap!!.get(secondTitle)!!)
            mListShotCutButton!!.add(iconMap!!.get(thirdTitle)!!)
            mListShotCutButton!!.add(iconMap!!.get(fourTitle)!!)
            for (title in extraTitles) {
                val bean = if (title != null) iconMap!!.get(title) else null
                if (bean != null) {
                    mListShotCutButton!!.add(bean)
                }
            }
        }
        if (mbFirstSaveHomePage) {
            mbFirstSaveHomePage = false
        }
    }

    private fun judgetWidgetToShow(bChanged: Boolean, bForce: Boolean, iFirst: Int, iSecond: Int) {
        var changed = bChanged
        val bDriverTalkEnabled = LauncherUtils.isDriverTalkEnabled()
        LogUtils.i(TAG, "judgetWidgetToShow() -> bDriverTalkEnabled:$bDriverTalkEnabled,iFirst:$iFirst,iSecond:$iSecond")
        if (!bDriverTalkEnabled) {
            if (firstWidgetViewtype == 6) {
                firstWidgetViewtype = getSelectorData(LauncherUtils.SELECTOR_FIRST_DATA, true)
                LogUtils.d(TAG, "judgetWidgetToShow() -> firstWidgetViewtype set default!")
                changed = true
            }
            if (secondWidgetViewtype == 6) {
                secondWidgetViewtype = getSelectorData(LauncherUtils.SELECTOR_SECOND_DATA, true)
                LogUtils.d(TAG, "judgetWidgetToShow() -> secondWidgetViewtype set default!")
                changed = true
            }
        }
        if (firstWidgetViewtype == secondWidgetViewtype) {
            LogUtils.i(TAG, "initView() -> firstWidgetViewtype == secondWidgetViewtype!")
            firstWidgetViewtype = getSelectorData(LauncherUtils.SELECTOR_FIRST_DATA, true)
            secondWidgetViewtype = getSelectorData(LauncherUtils.SELECTOR_SECOND_DATA, true)
            changed = true
        }
        saveWidgetEditStatus(changed, bForce, iFirst, iSecond)
    }

    override fun getRootView(): View = rootView!!

    private fun initDate() {
        Thread(Runnable {
            var status = 0
            var cameratype = 0
            try {
                status = Vehicle.getInstance().getGearStatus()
                cameratype = Reverse.getInstance().getCameraType()
            } catch (e: RemoteException) {
                e.printStackTrace()
            }
            val msg = Message.obtain()
            msg.what = GET_DATA
            msg.arg1 = cameratype
            msg.arg2 = status
            myHandler!!.sendMessage(msg)
        }).start()
    }

    fun registMapDayNightModeCallback() {
        try {
            MapDayAndNightManager.getInstance().registerMapDayAndNightStatusLisenter(object : MapDayAndNightManager.MapDayAndNightStatusLisenter {
                override fun onDayAndNightStatus(i: Int) {
                    LogUtils.i(TAG, " BaiduMap getMapDayNightMode  onDayAndNightStatus  : $i")
                    myHandler!!.obtainMessage(MSG_DAY_AND_NIGHT_UPDATE, i, 0).sendToTarget()
                }
            })
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun startIntent(intentKey: String) {
        LogUtils.d(TAG, "startIntent: intentKey == $intentKey")
        val title = getTitleDefault(intentKey, false)
        LogUtils.i(TAG, "getTitleDefault: title == $title")
        if (title != null) {
            if (resources.getString(R.string.QuickGuide_package_name) == title) {
                val i = Intent()
                i.flags = 270532608
                i.setClassName(resources.getString(R.string.QuickGuide_package_name), resources.getString(R.string.QuickGuide_class_name))
                i.putExtra("IS_FROME_HOME", true)
                mContext!!.startActivity(i)
                return
            }
            startActivityHelper!!.startIconIntent(iconMap!!.get(title)!!)
            return
        }
        if (LauncherUtils.SECOND_TITLE == intentKey) {
            startActivityHelper!!.createNewTaskIntent(mContext!!.getString(R.string.btphone_package_name), mContext!!.getString(R.string.btphone_class_name))
        } else if (LauncherUtils.THIRD_TITLE == intentKey) {
            mContext!!.startActivity(startActivityHelper!!.createSecondaryMenuIntent(0))
        } else {
            mContext!!.startActivity(startActivityHelper!!.createMyMenuIntent())
        }
    }

    private fun startSvm() {
        LogUtils.d(TAG, "startSvm: ")
        val jGlobalKeyIF = JGlobalKeyIF()
        jGlobalKeyIF.SetIntData(1, 1)
    }

    private fun startActivityWithCallStatus(intent: Intent) {
        mContext!!.startActivity(intent)
    }

    override fun refreshIcons(theme: Int) {
        judgeResetDefault()
        LogUtils.d(TAG, "refreshIcons() secondTitle == $secondTitle")
        LogUtils.d(TAG, "refreshIcons() thirdTitle == $thirdTitle")
        LogUtils.d(TAG, "refreshIcons() fourTitle == $fourTitle")
        when (theme) {
            1 -> rlmain!!.setBackgroundResource(if (AppState.app.isAvcDevice()) R.drawable.su2_second_bg_avc else R.drawable.su2_second_bg)
            2 -> rlmain!!.setBackgroundResource(if (AppState.app.isAvcDevice()) R.drawable.su2_third_bg_avc else R.drawable.su2_third_bg)
            else -> rlmain!!.setBackgroundResource(if (AppState.app.isAvcDevice()) R.drawable.su2_first_bg_avc else R.drawable.su2_first_bg)
        }
        if (rlmain != null && rlmain!!.visibility != View.VISIBLE) {
            LogUtils.i(TAG, "refreshIcons(...) -> setVisibility(View.VISIBLE)!")
            rlmain!!.visibility = View.VISIBLE
        }
        // 统一刷新全部动态槽位：第 1 槽固定全部菜单；第 2~4 槽 second/third/four；第 5~N 槽 extra
        for (i in slotViews.indices) {
            val slot = slotViews[i]
            if (i == 0) {
                // 固定槽：全部菜单入口，不可编辑
                if (theme == 1) {
                    slot.normalItem.visibility = View.GONE
                    slot.otherItem.visibility = View.VISIBLE
                    slot.otherIcon.setBackgroundResource(R.drawable.su2_all_menu_icon_2)
                    slot.otherTitle.text = mContext!!.resources.getString(R.string.launcher_all_menu)
                } else {
                    slot.otherItem.visibility = View.GONE
                    slot.normalItem.visibility = View.VISIBLE
                    slot.normalIcon.setBackgroundResource(if (theme == 2) R.drawable.su2_all_menu_icon_3 else R.drawable.su2_all_menu)
                    slot.normalIcon.setImageDrawable(
                        mContext!!.resources.getDrawable(
                            if (theme == 2) R.drawable.public_third_icon_selector else R.drawable.public_first_icon_selector
                        )
                    )
                    slot.normalTitle.text = mContext!!.resources.getString(R.string.launcher_all_menu)
                }
                continue
            }
            val title = if (i <= 3) arrayOf(secondTitle, thirdTitle, fourTitle)[i - 1] else extraTitles.getOrNull(i - 4)
            val bean = if (title != null) iconMap!!.get(title) else null
            if (bean == null) {
                LogUtils.w(TAG, "refreshIcons() -> slot $i title:$title bean == null!")
                continue
            }
            val iconView: ImageView
            val titleView: TextView
            if (theme == 1) {
                slot.normalItem.visibility = View.GONE
                slot.otherItem.visibility = View.VISIBLE
                iconView = slot.otherIcon
                titleView = slot.otherTitle
                if (bean.iconType == IconBean.ICON_TYPE_THIRD_PARTY) {
                    // 第三方图标为合成好的整体 Drawable，无三态资源；按当前主题从工厂取（主题切换时缓存按 pkg-theme 命中）
                    iconView.background = ThirdPartyIconFactory.getIcon(mContext!!, bean.packageName, theme) ?: bean.iconDrawable
                } else {
                    iconView.setBackgroundResource(bean.resource1)
                }
            } else {
                slot.otherItem.visibility = View.GONE
                slot.normalItem.visibility = View.VISIBLE
                iconView = slot.normalIcon
                titleView = slot.normalTitle
                if (bean.iconType == IconBean.ICON_TYPE_THIRD_PARTY) {
                    iconView.background = ThirdPartyIconFactory.getIcon(mContext!!, bean.packageName, theme) ?: bean.iconDrawable
                    iconView.setImageDrawable(null)
                } else {
                    iconView.setBackgroundResource(if (theme == 2) bean.resource2 else bean.resource)
                    iconView.setImageDrawable(
                        mContext!!.resources.getDrawable(
                            if (theme == 2) R.drawable.public_third_icon_selector else R.drawable.public_first_icon_selector
                        )
                    )
                }
            }
            titleView.text = bean.name
            val canUse = refreshUsbIconEnableStatus(title!!, iconView, videoEnable, photoEnable, ignEnable, svmEnable, isCarlifeConnected)
            when (i) {
                1 -> isSecondCanUse = canUse
                2 -> isThirdCanUse = canUse
                3 -> isFourCanUse = canUse
                else -> {
                    val extraIndex = i - 4
                    if (extraIndex < extraCanUse.size) {
                        extraCanUse[extraIndex] = canUse
                    }
                }
            }
        }
    }

    fun refreshUsbIconEnableStatus(iconName: String, iconView: View, videoEnable: Boolean, photoEnable: Boolean, airCleanEnable: Boolean, svmEnable: Boolean, isCarlifeConnected: Boolean): Boolean {
        ignEnable = Soc.getInstance().getIgnStatus()
        if (mContext!!.resources.getString(R.string.usb_package_name) == iconName) {
            if (hasUsbMusic) {
                iconView.alpha = 1.0f
                iconView.isEnabled = hasUsbMusic
                return true
            }
            iconView.alpha = 0.2f
            iconView.isEnabled = hasUsbMusic
            return false
        }
        if (mContext!!.resources.getString(R.string.my_music_package_name) == iconName) {
            if (hasMyMusic) {
                iconView.alpha = 1.0f
                iconView.isEnabled = hasMyMusic
                return true
            }
            iconView.alpha = 0.2f
            iconView.isEnabled = hasMyMusic
            return false
        }
        if (mContext!!.resources.getString(R.string.video_package_name) == iconName) {
            if (videoEnable) {
                iconView.alpha = 1.0f
                iconView.isEnabled = videoEnable
                return true
            }
            iconView.alpha = 0.2f
            iconView.isEnabled = videoEnable
            return false
        }
        if (mContext!!.resources.getString(R.string.image_package_name) == iconName) {
            if (photoEnable) {
                iconView.alpha = 1.0f
                iconView.isEnabled = photoEnable
                return true
            }
            iconView.alpha = 0.2f
            iconView.isEnabled = photoEnable
            return false
        }
        if (mContext!!.resources.getString(R.string.AirClean_package_name) == iconName) {
            if (airCleanEnable) {
                iconView.alpha = 1.0f
                iconView.isEnabled = airCleanEnable
                return true
            }
            iconView.alpha = 0.2f
            iconView.isEnabled = airCleanEnable
            return false
        }
        if (mContext!!.resources.getString(R.string.svm_package_name) == iconName) {
            if (svmEnable) {
                iconView.alpha = 1.0f
                iconView.isEnabled = svmEnable
                return true
            }
            iconView.alpha = 0.2f
            iconView.isEnabled = svmEnable
            return false
        }
        if (mContext!!.resources.getString(R.string.bt_package_name) == iconName) {
            if (isCarlifeConnected) {
                iconView.alpha = 0.2f
                iconView.isEnabled = !isCarlifeConnected
                return false
            }
            iconView.alpha = 1.0f
            iconView.isEnabled = !isCarlifeConnected
            return true
        }
        if (mContext!!.resources.getString(R.string.secondary_usm_package_name) == iconName) {
            if (ignEnable) {
                iconView.alpha = 1.0f
                iconView.isEnabled = true
                return true
            }
            iconView.alpha = 0.2f
            iconView.isEnabled = false
            return false
        }
        if (mContext!!.resources.getString(R.string.air_seat_control_package_name) == iconName) {
            if (ignEnable) {
                iconView.alpha = 1.0f
                iconView.isEnabled = true
                return true
            }
            iconView.alpha = 0.2f
            iconView.isEnabled = false
            return false
        }
        iconView.alpha = 1.0f
        iconView.isEnabled = true
        return true
    }

    private fun judgeResetDefault(): Boolean {
        LogUtils.d(TAG, "judgeResetDefault +++")
        mbResetDefault = false
        if (myHandler != null) {
            myHandler!!.removeCallbacks(mRunnableResetDefault!!)
        }
        secondTitle = getTitleDefault(LauncherUtils.SECOND_TITLE, false)
        if (!mbResetDefault) {
            thirdTitle = getTitleDefault(LauncherUtils.THIRD_TITLE, false)
        }
        if (!mbResetDefault) {
            fourTitle = getTitleDefault(LauncherUtils.FOUR_TITLE, false)
        }
        if (mbResetDefault) {
            LogUtils.i(TAG, "judgeResetDefault -> Reset default! miSeatSupport：$miSeatSupport")
            secondTitle = mSecondTitleDefault
            thirdTitle = mThirdTitleDefault
            fourTitle = mFourTitleDefault
            if (myHandler != null && miSeatSupport != 0) {
                myHandler!!.postDelayed(mRunnableResetDefault!!, 3000L)
            }
        }
        // 第 5~8 槽标题解析：持久化值有效则沿用，否则取默认包名；
        // 第三方应用兼容：iconMap 尚未包含第三方应用（扫描未完成）时以安装状态兜底
        for (i in extraTitleKeys.indices) {
            val stored = sHelper!!.getStringSharedPreferences(extraTitleKeys[i])
            extraTitles[i] = if (stored != null && (iconMap!!.containsKey(stored) || ThirdPartyAppManager.isInstalled(mContext!!, stored))) {
                stored
            } else {
                GridColumnsManager.defaultExtraSlotPkg(mContext!!, i)
            }
        }
        return mbResetDefault
    }

    private fun getTitle(key: String): String {
        val packageKey: String
        val packageKey2 = sHelper!!.getStringSharedPreferences(key)
        if (packageKey2 != null) {
            if (iconMap != null && iconMap!!.containsKey(packageKey2)) {
                LogUtils.d(TAG, "getTitle -> key:$key,packageKey:$packageKey2")
                return packageKey2
            }
            // 第三方应用兼容：同 getTitleDefault
            if (ThirdPartyAppManager.isInstalled(mContext!!, packageKey2)) {
                LogUtils.d(TAG, "getTitle -> key:$key,third-party package installed:$packageKey2")
                return packageKey2
            }
            if (iconMap == null) {
                LogUtils.w(TAG, "getTitle -> iconMap == null! key:$key")
            } else {
                LogUtils.w(TAG, "getTitle -> Does not contain key:$key")
            }
        }
        LogUtils.d(TAG, "getTitle -> key:$key get default package!")
        if (LauncherUtils.SECOND_TITLE == key) {
            packageKey = if (LauncherUtils.isAvcDevice()) mContext!!.getString(R.string.radio_package_name) else mContext!!.getString(R.string.secondary_music_package_name)
            sHelper!!.setStringSharedPreferences(LauncherUtils.SECOND_TITLE, packageKey, true)
        } else if (LauncherUtils.THIRD_TITLE == key) {
            packageKey = if (LauncherUtils.isAvcDevice()) mContext!!.getString(R.string.secondary_music_package_name) else mContext!!.getString(R.string.secondary_baidu_package_name)
            sHelper!!.setStringSharedPreferences(LauncherUtils.THIRD_TITLE, packageKey, true)
        } else {
            packageKey = if (LauncherUtils.isAvcDevice()) mContext!!.getString(R.string.CarLife_package_name) else mContext!!.getString(R.string.secondary_mymenu_package_name)
            sHelper!!.setStringSharedPreferences(LauncherUtils.FOUR_TITLE, packageKey, true)
        }
        return packageKey
    }

    private fun getTitleDefault(key: String, bDefault: Boolean): String {
        val packageKey: String
        val packageKey2: String? = sHelper!!.getStringSharedPreferences(key)
        if (!bDefault && packageKey2 != null) {
            if (iconMap != null && iconMap!!.containsKey(packageKey2)) {
                LogUtils.d(TAG, "getTitleDefault -> key:$key,packageKey:$packageKey2")
                return packageKey2
            }
            // 第三方应用兼容：iconMap 尚未包含第三方应用（扫描未完成）时以安装状态兜底，
            // 避免已持久化的第三方包名被误判无效而还原为默认图标
            if (ThirdPartyAppManager.isInstalled(mContext!!, packageKey2)) {
                LogUtils.d(TAG, "getTitleDefault -> key:$key,third-party package installed:$packageKey2")
                return packageKey2
            }
            if (iconMap == null) {
                LogUtils.w(TAG, "getTitleDefault -> iconMap == null! key:$key")
            } else {
                LogUtils.w(TAG, "getTitleDefault -> Does not contain key:$key")
            }
        }
        mbResetDefault = true
        LogUtils.d(TAG, "getTitleDefault(...) -> key:$key get default package!")
        if (LauncherUtils.SECOND_TITLE == key) {
            packageKey = if (LauncherUtils.isAvcDevice()) mContext!!.getString(R.string.radio_package_name) else mContext!!.getString(R.string.secondary_music_package_name)
        } else if (LauncherUtils.THIRD_TITLE == key) {
            packageKey = if (LauncherUtils.isAvcDevice()) mContext!!.getString(R.string.secondary_music_package_name) else mContext!!.getString(R.string.secondary_baidu_package_name)
        } else if (LauncherUtils.isAvcDevice()) {
            packageKey = mContext!!.getString(R.string.CarLife_package_name)
        } else {
            packageKey = mContext!!.getString(R.string.secondary_mymenu_package_name)
        }
        return packageKey
    }

    private fun getDefaultTitle() {
        mSecondTitleDefault = getTitleDefault(LauncherUtils.SECOND_TITLE, true)
        mThirdTitleDefault = getTitleDefault(LauncherUtils.THIRD_TITLE, true)
        mFourTitleDefault = getTitleDefault(LauncherUtils.FOUR_TITLE, true)
    }

    @Subscribe(threadMode = ThreadMode.MainThread)
    fun onScreenStatusEvent(msg: ScreenStatusEvent) {
        LogUtils.i(TAG, "onScreenStatusEvent msg.isScreenStatus == " + msg.isScreenStatus)
    }

    @Subscribe(threadMode = ThreadMode.MainThread)
    fun onMapAutoStatusEvent(msg: MapAutoStatusEvent) {
        LogUtils.i(TAG, "onMapAutoStatusEvent msg.isMapAutoStatus == " + msg.isMapAutoStatus)
    }

    @Subscribe(threadMode = ThreadMode.MainThread)
    fun onHomeIconSelected(msg: HomeIconSelectedEvent) {
        LogUtils.i(TAG, "onHomeIconSelected msg.HomeIconSelectedEvent == " + msg.isHomeSelected)
        if (msg.isHomeSelected) {
            refreshIcons(LauncherUtils.getThemeTag(mContext!!))
            saveHomePageEditStatus(true)
        }
    }

    private fun judgeShotcutDefault() {
        var bDefault = false
        if (secondTitle != null && secondTitle == mSecondTitleDefault && thirdTitle != null && thirdTitle == mThirdTitleDefault && fourTitle != null && fourTitle == mFourTitleDefault) {
            bDefault = true
            LogUtils.d(TAG, "judgeShotcutDefault() == true!")
        }
        saveHomePageEditStatus(!bDefault)
    }

    @Subscribe(threadMode = ThreadMode.MainThread)
    fun onHomeWidgetSelected(msg: HomeIconSelectedEvent) {
        LogUtils.i(TAG, "onHomeWidgetSelected msg.HomeIconSelectedEvent isWidgetSelected == " + msg.isWidgetSelected)
        if (msg.isWidgetSelected) {
            rlWidgetFirstLayout!!.removeAllViews()
            rlWidgetSecondLayout!!.removeAllViews()
            firstWidgetViewtype = getSelectorData(LauncherUtils.SELECTOR_FIRST_DATA, false)
            secondWidgetViewtype = getSelectorData(LauncherUtils.SELECTOR_SECOND_DATA, false)
            judgetWidgetToShow(true, false, firstWidgetViewtype, secondWidgetViewtype)
            widgetControl!!.initWidgetView(rlWidgetFirstLayout!!, rlWidgetSecondLayout!!, firstWidgetViewtype, secondWidgetViewtype)
            widgetControl!!.onWidgetControlCreate(firstWidgetViewtype, secondWidgetViewtype)
        }
    }

    override fun onStart() {
        LogUtils.i(TAG, "onStart: ")
    }

    override fun onResume() {
        LogUtils.i(TAG, "onResume: ")
        widgetControl!!.onWidgetControlResume(firstWidgetViewtype)
        widgetControl!!.onWidgetControlResume(secondWidgetViewtype)
        if (AppState.app != null) {
            AppState.app.saveHomePageLocation(AppState.CURRENT_HOME_PAGE_LOCATION, AppState.HOME_PAGE_FRONT)
            AppState.app.setSecondMenuReturnFlag(1)
            AppState.app.setMyMenuReturnHomeFlag(true)
        }
        if (mAirCompactView != null) {
            mAirCompactView!!.setViewShowing(true)
        }
        remoteRenderingControl(true, false)
    }

    override fun onPause() {
        super.onPause()
        LogUtils.i(TAG, "LauncherRefresh onPause +++")
        widgetControl!!.onWidgetControlPause(firstWidgetViewtype)
        widgetControl!!.onWidgetControlPause(secondWidgetViewtype)
        remoteRenderingControl(false, true)
    }

    private fun remoteRenderingControl(bShow: Boolean, bImmediately: Boolean) {
        if (bShow) {
            if (!AppState.app.mapControl(true, bImmediately)) {
                mbAlreadSetListener = false
            }
        } else if (!AppState.app.mapControl(false, bImmediately)) {
            mbAlreadSetListener = false
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        LogUtils.i(TAG, "onWindowFocusChanged: ")
        widgetControl!!.onWindowFocusChanged(firstWidgetViewtype, hasFocus)
        widgetControl!!.onWindowFocusChanged(secondWidgetViewtype, hasFocus)
        widgetControl!!.finishedCreate()
    }

    override fun onStop() {
        LogUtils.i(TAG, "onStop: ")
        if (mAirCompactView != null) {
            mAirCompactView!!.setViewShowing(false)
        }
    }

    override fun onDestory() {
        LogUtils.i(TAG, "onDestory: ")
        myHandler?.removeCallbacksAndMessages(null)
        launcherPresenter!!.unReference()
        LanguageManager.getInstance().unregisterMapVolumeLisenter(myLanguageLisenter!!)
        UsbStatusManager.getInstance().unregisterUsbStatusLisenter(this)
        widgetControl!!.onWidgetControlDestory(firstWidgetViewtype)
        widgetControl!!.onWidgetControlDestory(secondWidgetViewtype)
        AppState.app.removeSeatControlListener(this)
        AppState.app.unregisterAllMenuIconsChangedListener(this)
        AppState.app.setRenderingViewChangedListener(null)
        if (startActivityHelper != null) {
            startActivityHelper!!.onDestory()
            startActivityHelper = null
        }
        if (mGridColumnsDialog != null) {
            if (mGridColumnsDialog!!.isShowing) {
                mGridColumnsDialog!!.dismiss()
            }
            mGridColumnsDialog!!.onDestory()
            mGridColumnsDialog = null
        }
        // 兜底恢复地图悬浮窗触摸，防止异常路径导致地图永久不可点
        AppState.app.setMapWindowTouchable(true)
        mbInitOk = false
        mbFirstSaveWidget = true
        mbFirstSaveHomePage = true
        mbFirstSaveWidget = true
    }

    private fun getSelectorData(key: String, bDefault: Boolean): Int {
        LogUtils.d(TAG, "getSelectorData() key == $key")
        val values = sharedHelper!!.getIntSharedPreferences(key)
        LogUtils.d(TAG, "getSelectorData() values == $values")
        if (bDefault || values == -1) {
            if (LauncherUtils.SELECTOR_FIRST_DATA == key) {
                return 0
            }
            if (LauncherUtils.SELECTOR_SECOND_DATA == key) {
                return if (LauncherUtils.isAvcDevice()) 3 else 1
            }
            return values
        }
        return values
    }

    private fun sendAutoMapStartBroad() {
        LogUtils.d(TAG, "sendAutoMapStickyStartBroad()")
        val autoMapIntent = Intent("com.hsae.intent.action.launcher_startup")
        mContext!!.sendStickyBroadcast(autoMapIntent)
    }

    private fun sendAutoMapStartBroadAgain(delaytime: Int) {
        if (!LauncherUtils.isAppAlive(mContext!!, "com.baidu.mapauto")) {
            val sendRuanable: Runnable = object : Runnable {
                override fun run() {
                    if (LauncherUtils.isAppAlive(mContext!!, "com.baidu.mapauto")) {
                        LogUtils.d(TAG, "sendAutoMapStartBroadAgain(...) -> BaiduMap delay Send!!!!!!!")
                        sendAutoMapStartBroad()
                        return
                    }
                    sendNum++
                    myHandler!!.removeCallbacks(this)
                    if (sendNum < 25) {
                        myHandler!!.postDelayed(this, delaytime.toLong())
                    }
                }
            }
            myHandler!!.postDelayed(sendRuanable, delaytime.toLong())
        } else {
            LogUtils.d(TAG, "sendAutoMapStartBroadAgain(...) -> isAppAlive(com.baidu.mapauto) == false!")
        }
    }

    override fun onUsbMusicChange() {
        hasUsbMusic = IconStatusBean.getInstance().hasUsbMusic
        refreshIcons(LauncherUtils.getThemeTag(mContext!!))
    }

    override fun onMyMusicChange() {
        hasMyMusic = IconStatusBean.getInstance().hasMyMusic
        refreshIcons(LauncherUtils.getThemeTag(mContext!!))
    }

    override fun onUsbVideoChange() {
        videoEnable = IconStatusBean.getInstance().isVideoEnable
        refreshIcons(LauncherUtils.getThemeTag(mContext!!))
    }

    override fun onMyVideoChange() {
        videoEnable = IconStatusBean.getInstance().isVideoEnable
        refreshIcons(LauncherUtils.getThemeTag(mContext!!))
    }

    override fun onUsbPhotoChange() {
        photoEnable = IconStatusBean.getInstance().isPhotoEnable
        refreshIcons(LauncherUtils.getThemeTag(mContext!!))
    }

    override fun onMyPhotoChange() {
        photoEnable = IconStatusBean.getInstance().isPhotoEnable
        refreshIcons(LauncherUtils.getThemeTag(mContext!!))
    }

    override fun onIgnStatusChange() {
        ignEnable = IconStatusBean.getInstance().isIgnEnable
        svmEnable = IconStatusBean.getInstance().isSvmEnable
        LogUtils.i(TAG, "HomeScreenViewonIgnStatusChange() -> ignEnable:$ignEnable,svmEnable:$svmEnable")
        refreshIcons(LauncherUtils.getThemeTag(mContext!!))
    }

    override fun onPhoneStateChanged(isConnected: Boolean) {
        isCarlifeConnected = isConnected
        refreshIcons(LauncherUtils.getThemeTag(mContext!!))
    }

    @Subscribe(threadMode = ThreadMode.MainThread)
    fun onGearstatusChange(svmStatusEvent: SvmStatusEvent) {
        svmEnable = IconStatusBean.getInstance().isSvmEnable
        LogUtils.i(TAG, "onGearstatusChange -> svmEnable:$svmEnable")
        refreshIcons(LauncherUtils.getThemeTag(mContext!!))
    }

    @Subscribe(threadMode = ThreadMode.MainThread)
    fun onThirdPartyAppsChanged(event: ThirdPartyAppsChangedEvent) {
        LogUtils.i(TAG, "onThirdPartyAppsChanged()")
        if (!mbInitOk) {
            LogUtils.d(TAG, "onThirdPartyAppsChanged -> Init not finished!")
            return
        }
        if (startActivityHelper == null) {
            LogUtils.d(TAG, "onThirdPartyAppsChanged -> helper released!")
            return
        }
        if (iconMap != null) {
            iconMap!!.clear()
        }
        iconMap = HashMap()
        startActivityHelper?.initAllMenuData(null, iconMap!!)
        refreshIcons(LauncherUtils.getThemeTag(mContext!!))
    }

    @Subscribe(threadMode = ThreadMode.MainThread)
    fun onGridColumnsChanged(event: GridColumnsChangedEvent) {
        LogUtils.i(TAG, "onGridColumnsChanged(...) -> columns:${event.columns}")
        if (llShortcutBar == null || shortcutBar == null) {
            return
        }
        mColumns = event.columns
        slotViews = shortcutBar!!.apply(llShortcutBar!!, mColumns)
        attachSlotListeners()
        applyMapHeight(event.columns)
        syncServiceMapHeight(event.columns)
        buildExtraSlotKeys()
        refreshIcons(LauncherUtils.getThemeTag(mContext!!))
        saveHomePageEditStatus(true)
    }

    override fun onSeatControlOptionChanged(iState: Int) {
        miSeatSupport = iState
        if (!mbInitOk) {
            LogUtils.d(TAG, "onSeatControlOptionChanged -> iState:$iState,Init no finished!")
            return
        }
        if (startActivityHelper == null) {
            LogUtils.d(TAG, "onSeatControlOptionChanged -> iState:$iState,helper released!")
            return
        }
        LogUtils.d(TAG, "onSeatControlOptionChanged -> iState:$iState")
        if (iconMap != null) {
            iconMap!!.clear()
        } else {
            iconMap = HashMap()
        }
        startActivityHelper?.initAllMenuData(null, iconMap!!)
        refreshIcons(LauncherUtils.getThemeTag(mContext!!))
    }

    override fun onAllMenuIconsChanged(strPackage: String, bEnable: Boolean) {
        mstrIconPackage = strPackage
        mbIconEnable = bEnable
        if (!mbInitOk) {
            LogUtils.d(TAG, "onAllMenuIconsChanged -> strPackage:$strPackage,bEnable:$bEnable,Init no finished!")
            return
        }
        if (startActivityHelper == null) {
            LogUtils.d(TAG, "onAllMenuIconsChanged -> strPackage:$strPackage,helper released!")
            return
        }
        LogUtils.d(TAG, "onAllMenuIconsChanged -> strPackage:$strPackage,bEnable:$bEnable")
        if (iconMap != null) {
            iconMap!!.clear()
        }
        iconMap = HashMap()
        startActivityHelper?.initAllMenuData(null, iconMap!!)
        refreshIcons(LauncherUtils.getThemeTag(mContext!!))
    }

    private inner class MyLanguageLisenter : LanguageManager.LanguageLisenter {
        override fun onLanguageChange() {
            LogUtils.i(TAG, "HomeScreenView onLanguageChange")
            if (startActivityHelper == null) {
                LogUtils.d(TAG, "onLanguageChange -> helper released!")
                return
            }
            launcherPresenter!!.onLanguageChanged()
            startActivityHelper?.hideDialog()
            iconMap!!.clear()
            iconMap = HashMap()
            startActivityHelper?.initAllMenuData(null, iconMap!!)
            refreshIcons(LauncherUtils.getThemeTag(mContext!!))
        }
    }

    fun startBaiduMap() {
        LogUtils.d(TAG, "startBaiduMap +++")
        startActivityHelper!!.startIconIntent(iconMap!!.get(mContext!!.resources.getString(R.string.baidumap_package_name))!!)
    }

    companion object {
        private const val DELAY_TIME = 4000
        private const val GET_DATA = 3
        private const val MAO_KEY = "name"
        private const val MAO_VALUES = "Launcher"
        private const val MSG_DAY_AND_NIGHT_UPDATE = 4
        private const val MSG_HIDE_SURFACEVIEW = 6
        private const val MSG_START_RENDERING = 5
        private const val TAG = "HomeScreenView"
        private var mContext: Context? = null
    }
}
