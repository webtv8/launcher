package com.hsae.d531mc.launcher.ui.view.widgetview
import com.hsae.d531mc.launcher.core.event.BitmapEvent
import com.hsae.d531mc.launcher.ui.presenter.LauncherPresenter
import com.hsae.d531mc.launcher.ui.utils.LauncherUtils
import com.hsae.d531mc.launcher.core.utils.LogUtils
import com.hsae.d531mc.launcher.core.bean.MusicInfo
import com.hsae.d531mc.launcher.ui.utils.SharedHelper
import com.hsae.d531mc.launcher.slideing.WidgetSlidingChoose
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.drawable.Drawable
import android.os.Handler
import android.os.Message
import android.os.SystemClock
import com.hsae.d531mc.launcher.ui.view.widgetview.RoundedBitmapDrawable
import android.text.TextUtils
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.RelativeLayout
import android.widget.TextView
import com.hsae.autosdk.bt.music.BTMusicProxy
import com.hsae.autosdk.carlife.CarLifeProxy
import com.hsae.autosdk.hmi.HmiConst
import com.hsae.autosdk.online.KaolaProxy
import com.hsae.autosdk.online.QQMusicProxy
import com.hsae.autosdk.radio.Radio
import com.hsae.autosdk.radio.RadioInfo
import com.hsae.autosdk.settings.AutoSettings
import com.hsae.autosdk.source.Source
import com.hsae.autosdk.source.SourceConst
import com.hsae.autosdk.usb.music.UsbMusicProxy
import com.hsae.autosdk.usb.video.UsbVideoProxy
import com.hsae.d531mc.launcher.core.air.presenter.IAirConditionPresenter
import com.hsae.d531mc.launcher.core.utils.AirUtils

import com.hsae.d531mc.launcher.ui.R
import de.greenrobot.event.EventBus
import de.greenrobot.event.Subscribe
import de.greenrobot.event.ThreadMode
import java.util.Locale

class MusicWidgetView : MyBaseWidgetView, LauncherPresenter.MusicLisenter, LauncherPresenter.RadioLisenter, LauncherPresenter.PhoneStateLisenter {
    private var AM: String = "AM"
    // [定制] CarLife 连接状态：用于音乐卡片在 CarLife 未连接时兼容系统音乐控件
    private var isCarlifeConnected: Boolean = false
    // [定制·新主题] 卡片布局资源：默认旧桌面纵向布局，新桌面可切换为横向布局
    private var cardLayoutRes: Int = R.layout.widget_media_layout
    private var KHz: String = "kHz"
    private var MHz: String = "MHz"
    private val MUSIC_WIDGET_HEIGHT = 260
    private val MUSIC_WIDGET_WIDTH = 438
    private var avStatus: Boolean = false
    private var avStatusChanged: Boolean = false
    private var btMusicNex: Button? = null
    private var btMusicPlayOrPause: Button? = null
    private var btMusicPre: Button? = null
    private var btRadioNext: Button? = null
    private var btRadioPre: Button? = null
    private var circleProgressBar: CircleProgressBar? = null
    private var curAmNumStr: String = "--"
    private var curFmNumStr: String = "--"
    private var imLineFirst: ImageView? = null
    private var imLineSecond: ImageView? = null
    private var intentFilter: IntentFilter? = null
    private var llKaolaClassification: LinearLayout? = null
    private var llMusicSingler: LinearLayout? = null
    private lateinit var mContext: Context
    private var mCurTime: Long = 0
    var mDrawableLast: Drawable? = null
    private var mHandler: Handler? = null
    private var mRadio: Radio? = null
    private var mRadioCallback: Radio.RadioListener? = null
    private var mRadioInfo: RadioInfo? = null
    private lateinit var mRunbleKaolaDelayShow: Runnable
    private lateinit var mRunnableClearStarting: Runnable
    private var mbAlreadyRegisgerEventBus: Boolean = false
    private var mbCarLifeSource: Boolean = false
    private var mbDriverTalk: Boolean = false
    private var mbFirstRuning: Boolean = false
    private var mbMusicPlayOrPause: Boolean = false
    private var miCurrentSource: Int = 0
    private var miRadioStatus = -1
    private var mivMusicWidgetBg: ImageView? = null
    private var mstrCurrentSource: String? = null
    private var musicArtist: String? = null
    private var musicName: String? = null
    private var musicWidgetBg: RelativeLayout? = null
    // [定制] 歌手下方的水平播放进度条
    private var musicProgressBar: ProgressBar? = null
    private var myOnLongClickListener: View.OnLongClickListener? = null
    private var myOnclickLisenter: View.OnClickListener? = null
    private var palyStatus: Boolean = false
    private var preSource = -1
    private var radioWidgetBg: RelativeLayout? = null
    private var rlDefaultBg: FrameLayout? = null
    private var rootView: View? = null
    private var sharedHelper: SharedHelper? = null
    private var tvDefaultText: TextView? = null
    private var tvKaoLaCategory: TextView? = null
    private var tvKaolaProgram: TextView? = null
    private var tvMusicName: TextView? = null
    private var tvMusicSinger: TextView? = null
    private var tvMusicTitle: TextView? = null
    private var tvNumber: TextView? = null
    private var tvNumberUnit: TextView? = null
    private var tvRadioTitle: TextView? = null
    private var usbBroadcast: UsbBroadcast? = null

    constructor(context: Context) : this(context, null)

    constructor(context: Context, attrs: AttributeSet?) : this(context, attrs, 0)

    constructor(context: Context, attrs: AttributeSet?, defStyleAttr: Int) : super(context, attrs, defStyleAttr) {
        mHandler = Handler { message ->
            when (message.what) {
                MESSAGE_REFRESH_BITMAP -> {
                    if (mivMusicWidgetBg != null) {
                        mDrawableLast = message.obj as Drawable?
                        if (mDrawableLast != null && !judgetToShowDefaultBackground()) {
                            LogUtils.d(TAG, "handleMessage(...) -> drawable.hashCode():" + mDrawableLast!!.hashCode())
                            mivMusicWidgetBg!!.setImageDrawable(mDrawableLast)
                        } else {
                            LogUtils.w(TAG, "handleMessage(...) -> drawable == null！")
                            mivMusicWidgetBg!!.setImageDrawable(resources.getDrawable(R.drawable.widget_music_default_bg))
                        }
                    } else {
                        LogUtils.w(TAG, "handleMessage(...) -> mivMusicWidgetBg == null！")
                    }
                }
            }
            false
        }
        mRunbleKaolaDelayShow = Runnable {
            if (tvMusicName == null || tvKaolaProgram == null) {
                LogUtils.w(TAG, "mRunbleKaolaDelayShow() -> tvMusicName == null || tvKaolaProgram == null")
            }
            if (miCurrentSource == 4 && judgeToShowUnknown(false)) {
                tvMusicName!!.text = mContext.resources.getString(R.string.widget_music_not_get)
                tvKaolaProgram!!.text = mContext.resources.getString(R.string.widget_music_not_get)
            }
        }
        myOnclickLisenter = View.OnClickListener { view ->
            mbMusicPlayOrPause = false
            val appCtx = mContext.applicationContext
            when (view.id) {
                R.id.widget_fm_bg -> {
                    if (!LauncherPresenter.getInstance(appCtx)!!.isShowBtDialog()) {
                        LogUtils.i(TAG, "onClick() widget_fm_bg -> Set AV on!")
                        AutoSettings.getInstance().setAvStatus(false, true)
                        LauncherPresenter.getInstance(appCtx)!!.startAudioView(miCurrentSource)
                    }
                }
                R.id.widget_fm_pre -> {
                    if (!LauncherPresenter.getInstance(appCtx)!!.isShowBtDialog()) {
                        switchPresetPre()
                    }
                }
                R.id.widget_fm_next -> {
                    if (!LauncherPresenter.getInstance(appCtx)!!.isShowBtDialog()) {
                        switchPresetNext()
                    }
                }
                R.id.rl_default_bg -> {
                    LogUtils.i(TAG, "onClick() rl_default_bg -> mbDriverTalk:$mbDriverTalk")
                    if (mbDriverTalk) {
                        LogUtils.d(TAG, "onClick(...) -> It's driverTalk mode!")
                    } else {
                        LogUtils.d(TAG, "onClick(...) -> Set AV on!")
                        AutoSettings.getInstance().setAvStatus(false, true)
                    }
                }
                R.id.rl_music_widget_bg -> {
                    LogUtils.i(TAG, "onClick() rl_music_widget_bg -> miCurrentSource:$miCurrentSource,mbCarLifeSource:$mbCarLifeSource,isCarlifeConnected:$isCarlifeConnected")
                    // [定制] CarLife 未连接时兼容系统音乐：残留的 CarLife 音源(7)不再拉起 CarLife，改为打开系统音乐播放器
                    val effectiveSource = if (!isCarlifeConnected && miCurrentSource == 7) 8 else miCurrentSource
                    if (effectiveSource == 3) {
                        LauncherPresenter.getInstance(appCtx)!!.startAudioView(effectiveSource)
                    } else if (effectiveSource == 10) {
                        if (mbCarLifeSource && isCarlifeConnected) {
                            LauncherPresenter.getInstance(appCtx)!!.startAudioView(7)
                        } else {
                            LauncherPresenter.getInstance(appCtx)!!.isShowBtDialog()
                        }
                    } else if (!LauncherPresenter.getInstance(appCtx)!!.isShowBtDialog()) {
                        LauncherPresenter.getInstance(mContext)!!.callMediaPlay(effectiveSource)
                    }
                }
                R.id.widget_music_pre -> {
                    LogUtils.i(TAG, "onClick() music pre")
                    if (!LauncherPresenter.getInstance(appCtx)!!.isShowBtDialog()) {
                        musicPre()
                    }
                }
                R.id.widget_music_play_or_pause -> {
                    LogUtils.i(TAG, "onClick() music play/pause")
                    if (!LauncherPresenter.getInstance(appCtx)!!.isShowBtDialog()) {
                        musicPlayOrPause()
                        mbMusicPlayOrPause = true
                    }
                }
                R.id.widget_music_next -> {
                    LogUtils.i(TAG, "onClick() music next")
                    if (!LauncherPresenter.getInstance(appCtx)!!.isShowBtDialog()) {
                        musicNext()
                    }
                }
            }
        }
        myOnLongClickListener = View.OnLongClickListener { view ->
            when (view.id) {
                R.id.widget_fm_bg, R.id.rl_default_bg, R.id.rl_music_widget_bg -> {
                    val intent = Intent(mContext, WidgetSlidingChoose::class.java)
                    LauncherUtils.startActivityAsCurrentUser(mContext, intent, true)
                }
            }
            true
        }
        mRunnableClearStarting = Runnable {
            val appCtx = mContext.applicationContext
            LogUtils.i(TAG, "mRunnableClearStarting -> mbFirstRuning:$mbFirstRuning,avStatus:$avStatus")
            if (mbFirstRuning) {
                mbFirstRuning = false
            }
            if (LauncherPresenter.getInstance(appCtx)!!.getNeedShowWaiting()) {
                LauncherPresenter.getInstance(appCtx)!!.setNeedShowWaiting(false)
                if (!avStatus) {
                    LogUtils.d(TAG, "mRunnableClearStarting() -> changedDefaultText(...)!")
                    changedDefaultText(mbDriverTalk)
                } else {
                    LogUtils.d(TAG, "mRunnableClearStarting() -> setNeedShowWaiting(false)!")
                }
            }
        }
        mCurTime = -1L
        mRadioCallback = object : Radio.RadioListener {
            override fun onScanEnd() {
                LogUtils.i(TAG, "RadioListener -> onScanEnd")
            }

            override fun onAstEnd() {
                LogUtils.i(TAG, "RadioListener -> onAstEnd")
            }

            override fun onAutoSearchEnd() {
                LogUtils.i(TAG, "RadioListener -> onAutoSearchEnd")
            }

            override fun onFrequencyChanged(i: Int, v: Double, iStatus: Int) {
                if (miRadioStatus != iStatus) {
                    LogUtils.i(TAG, "RadioListener -> onFrequencyChanged -> onFrequencyChanged status:$iStatus")
                    miRadioStatus = iStatus
                }
            }

            override fun onRadioPresetIndex(b: Byte) {}
            override fun onRadioStationBand(i: Int) {}
            override fun onRadioStationCount(b: Byte) {}
            override fun onRadioStopParameter(bytes: ByteArray) {}
            override fun onRadioStationList(doubles: DoubleArray, i: Int) {}
        }
        mContext = context
        mRadio = Radio()
        sharedHelper = SharedHelper(mContext!!)
        initView(context)
        usbBroadcast = UsbBroadcast()
        intentFilter = IntentFilter()
        intentFilter!!.addAction("android.intent.action.MEDIA_MOUNTED")
        intentFilter!!.addAction("android.intent.action.MEDIA_UNMOUNTED")
        intentFilter!!.addAction("android.intent.action.MEDIA_BAD_REMOVAL")
        intentFilter!!.addAction("android.intent.action.MEDIA_EJECT")
        intentFilter!!.addDataScheme("file")
        mbAlreadyRegisgerEventBus = false
        if (LauncherPresenter.getInstance(context.applicationContext)!!.getCurrentSource() != null) {
            onSourceChange(LauncherPresenter.getInstance(context.applicationContext)!!.getCurrentSource()!!)
            onUpMusicInfo(LauncherPresenter.getInstance(context.applicationContext)!!.getMusicInfo())
            onPlayStateChanged(LauncherPresenter.getInstance(context.applicationContext)!!.getPlayStatus())
            onTrackProgress(LauncherPresenter.getInstance(context.applicationContext)!!.getTimeCurrent(), LauncherPresenter.getInstance(context.applicationContext)!!.getTimeTotal())
            onAvStatus(LauncherPresenter.getInstance(context.applicationContext)!!.getAvStatus())
        } else {
            LogUtils.i(TAG, "MusicWidgetView(...) -> getCurrentSource() == null!")
            mbFirstRuning = true
        }
    }

    override fun onWidgetLanguageChanged() {
        LogUtils.i(TAG, "onMusicLanguageChanged() ")
        setTitleText()
        changedDefaultText(mbDriverTalk)
        tvKaoLaCategory!!.text = resources.getString(R.string.widget_music_kaola_classification)
        if (miCurrentSource == 4) {
            if (judgeToShowUnknown(true)) {
                tvMusicName!!.text = resources.getString(R.string.kaola_loading)
                tvKaolaProgram!!.text = resources.getString(R.string.kaola_loading)
                LogUtils.i(TAG, "onMusicLanguageChanged() -> Kaola FM show loading!!!")
            }
            return
        }
        if (miCurrentSource == 2) {
            if ("Not Provided" == musicName) {
                LogUtils.i(TAG, "onWidgetLanguageChanged() -> not_provided!")
                musicName = resources.getString(R.string.not_provided)
            }
            tvMusicName!!.text = musicName
            return
        }
        if (miCurrentSource == 7) {
            if (TextUtils.isEmpty(musicName)) {
                LogUtils.w(TAG, "onWidgetLanguageChanged() -> TextUtils.isEmpty(musicName)!")
                return
            }
            val strTemp = musicName!!.trim()
            if (isStringEquals(resources.getString(R.string.baidu_carlife_playing_en), resources.getString(R.string.baidu_carlife_playing_zh), strTemp)) {
                tvMusicName!!.text = resources.getString(R.string.baidu_carlife_playing)
                if (mivMusicWidgetBg != null) {
                    mivMusicWidgetBg!!.setImageDrawable(resources.getDrawable(R.drawable.widget_music_default_bg))
                    LogUtils.i(TAG, "onWidgetLanguageChanged(...) -> Showing default background!")
                }
                LogUtils.w(TAG, "onWidgetLanguageChanged() -> CarLife show playing!")
            }
        }
    }

    fun getResourcesByLocale(res: Resources, localeName: String): Resources {
        val conf = Configuration(res.configuration)
        conf.locale = Locale(localeName)
        return Resources(res.assets, res.displayMetrics, conf)
    }

    private fun resetLocale(res: Resources, locale: Locale) {
        val conf = Configuration(res.configuration)
        conf.locale = locale
        Resources(res.assets, res.displayMetrics, conf)
    }

    override fun onCreate() {
        LogUtils.i(TAG, "onCreate()")
    }

    override fun onStart() {
        LogUtils.d(TAG, "onStart()")
    }

    override fun onResume() {
        LogUtils.i(TAG, "onResume()")
    }

    override fun onStop() {
        LogUtils.d(TAG, "onStop()")
    }

    /** [定制] CarLife 连接状态变化：断开时清除残留的 CarLife 音源标记，让卡片回到系统音乐控件。 */
    override fun onPhoneStateChanged(z: Boolean) {
        isCarlifeConnected = z
        LogUtils.i(TAG, "onPhoneStateChanged -> isCarlifeConnected:$z")
        if (!z && mbCarLifeSource) {
            mbCarLifeSource = false
        }
    }

    override fun onDestroy() {
        LogUtils.i(TAG, "onDestroy()")
    }

    override fun isCreated(): Boolean = false

    override fun registLisenter(presenter: LauncherPresenter) {
        LogUtils.i(TAG, "registLisenter")
        presenter.setMusicWidgetInit(true)
        presenter.registMusicLisenter(this)
        presenter.registRadioLisenter(this)
        // [定制] 注册 CarLife 连接状态监听，未连接时音乐卡片走系统音乐控件
        presenter.registPhoneStateLisenter(this)
        isCarlifeConnected = presenter.isCarLifeConnected()
        mContext.registerReceiver(usbBroadcast, intentFilter)
        if (!mbAlreadyRegisgerEventBus) {
            EventBus.getDefault().register(this)
            mbAlreadyRegisgerEventBus = true
        } else {
            LogUtils.d(TAG, "registLisenter() -> mbAlreadyRegisgerEventBus = true！")
        }
        if (mRadio != null) {
            mRadio!!.registerListener(mRadioCallback)
        }
    }

    override fun unRegistLisenter(presenter: LauncherPresenter) {
        LogUtils.i(TAG, "unRegistLisenter")
        presenter.unRegistMusicLisenter()
        presenter.unRegistRadioLisenter()
        presenter.unRegistPhoneStateLisenter(this)
        try {
            mContext.unregisterReceiver(usbBroadcast)
        } catch (e: Exception) {
            e.printStackTrace()
        }
        if (mbAlreadyRegisgerEventBus) {
            EventBus.getDefault().unregister(this)
            mbAlreadyRegisgerEventBus = false
        } else {
            LogUtils.d(TAG, "unregistLisenter() -> mbAlreadyRegisgerEventBus = false！")
        }
        if (mRadio != null) {
            mRadio!!.unRegisterListener(mRadioCallback)
        }
    }

    private fun initView(context: Context) {
        removeAllViews()
        rootView = LayoutInflater.from(context).inflate(cardLayoutRes, this as ViewGroup, false)
        tvDefaultText = rootView!!.findViewById(R.id.tv_media_widget_derault)
        rlDefaultBg = rootView!!.findViewById(R.id.rl_default_bg)
        rlDefaultBg!!.setOnLongClickListener(myOnLongClickListener)
        tvMusicTitle = rootView!!.findViewById(R.id.widget_music_title)
        tvMusicName = rootView!!.findViewById(R.id.widget_music_name)
        tvMusicSinger = rootView!!.findViewById(R.id.widget_music_singer)
        // [定制·新主题] 歌曲名/歌手过长时从右往左跑马灯滚动（selected 才能触发 marquee）
        tvMusicName?.isSelected = true
        tvMusicSinger?.isSelected = true
        btMusicNex = rootView!!.findViewById(R.id.widget_music_pre)
        btMusicPre = rootView!!.findViewById(R.id.widget_music_next)
        btMusicPlayOrPause = rootView!!.findViewById(R.id.widget_music_play_or_pause)
        circleProgressBar = rootView!!.findViewById(R.id.circleProgressBar)
        musicProgressBar = rootView!!.findViewById(R.id.music_progress_bar)
        musicWidgetBg = rootView!!.findViewById(R.id.rl_music_widget_bg)
        mivMusicWidgetBg = rootView!!.findViewById(R.id.widget_music_bg)
        llKaolaClassification = rootView!!.findViewById(R.id.ll_kaola_classification)
        tvKaolaProgram = rootView!!.findViewById(R.id.widget_kaola_program)
        tvKaoLaCategory = rootView!!.findViewById(R.id.widget_kaola_category)
        llMusicSingler = rootView!!.findViewById(R.id.ll_singer)
        imLineFirst = rootView!!.findViewById(R.id.im_line_first)
        imLineSecond = rootView!!.findViewById(R.id.im_line_second)
        btMusicNex!!.setOnClickListener(myOnclickLisenter)
        btMusicPre!!.setOnClickListener(myOnclickLisenter)
        btMusicPlayOrPause!!.setOnClickListener(myOnclickLisenter)
        musicWidgetBg!!.setOnLongClickListener(myOnLongClickListener)
        musicWidgetBg!!.setOnClickListener(myOnclickLisenter)
        rlDefaultBg!!.setOnClickListener(myOnclickLisenter)
        radioWidgetBg = rootView!!.findViewById(R.id.widget_fm_bg)
        tvRadioTitle = rootView!!.findViewById(R.id.widget_fm_title)
        btRadioPre = rootView!!.findViewById(R.id.widget_fm_pre)
        btRadioNext = rootView!!.findViewById(R.id.widget_fm_next)
        tvNumber = rootView!!.findViewById(R.id.widget_fm_number)
        tvNumberUnit = rootView!!.findViewById(R.id.widget_fm_unit)
        btRadioPre!!.setOnClickListener(myOnclickLisenter)
        btRadioNext!!.setOnClickListener(myOnclickLisenter)
        radioWidgetBg!!.setOnLongClickListener(myOnLongClickListener)
        radioWidgetBg!!.setOnClickListener(myOnclickLisenter)
    }

    override fun getView(): View? = rootView

    /**
     * [定制·新主题] 切换为新主题横向卡片布局。必须在构造后立即调用（initView 已在构造中执行），
     * 这里重新加载横向布局并重新绑定所有控件引用，控制逻辑完全复用。
     */
    fun useHorizontalLayout() {
        cardLayoutRes = R.layout.widget_media_horizontal
        initView(mContext)
    }

    private fun setMusicPlayStatus(bPlay: Boolean) {
        if (btMusicPlayOrPause == null) {
            LogUtils.e(TAG, "setMusicPlayStatus(...) -> btMusicPlayOrPause == null！")
            return
        }
        LogUtils.i(TAG, "setMusicPlayStatus(...) -> bPlay：$bPlay")
        // [定制·新主题] 横向卡片使用裁切后等大的按钮切图，保证三个按钮视觉尺寸一致
        val horizontal = cardLayoutRes == R.layout.widget_media_horizontal
        if (bPlay) {
            btMusicPlayOrPause!!.setBackgroundResource(
                if (horizontal) R.drawable.widget_music_btn_selec_pause else R.drawable.widget_fm_selec_pause
            )
        } else {
            btMusicPlayOrPause!!.setBackgroundResource(
                if (horizontal) R.drawable.widget_music_btn_selec_play else R.drawable.widget_fm_selec_play
            )
        }
    }

    override fun onPlayStateChanged(arg0: Int) {
        LogUtils.i(TAG, "onPlayStateChanged(...) -> current palyStatus:" + (arg0 == 0) + ",last palyStatus:$palyStatus")
        if (arg0 == 0) {
            if (!palyStatus) {
                palyStatus = true
                setMusicPlayStatus(true)
            } else {
                LogUtils.d(TAG, "onPlayStateChanged(...) -> palyStatus already playing!")
            }
        } else {
            if (palyStatus) {
                palyStatus = false
                setMusicPlayStatus(false)
            } else {
                LogUtils.d(TAG, "onPlayStateChanged(...) -> palyStatus already pausing!")
            }
        }
        mbMusicPlayOrPause = palyStatus
    }

    override fun onTrackProgress(arg0: Long, arg1: Long) {
        if (arg1 != 0L && arg1 != -1L) {
            val progress = (100 * arg0 / arg1).toInt()
            circleProgressBar!!.setProgress(progress)
            // [定制] 同步更新歌手下方的水平播放进度条
            if (musicProgressBar != null) {
                musicProgressBar!!.progress = progress
            }
        }
    }

    override fun onUpMusicInfo(musicInfoIn: MusicInfo?) {
        LogUtils.i(TAG, "onUpMusicInfo() miCurrentSource == $miCurrentSource,avStatus == $avStatus")
        if (miCurrentSource == 10 || miCurrentSource == 9) {
            LogUtils.d(TAG, "onUpMusicInfo() miCurrentSource == $miCurrentSource,return!")
            return
        }
        if (musicInfoIn != null) {
            LogUtils.i(TAG, "onUpMusicInfo() musicInfo == " + (musicInfoIn.name ?: "NULL"))
            if (miCurrentSource != 6) {
                if (!LauncherPresenter.getInstance(mContext.applicationContext)!!.getMusicInfoStatus()) {
                    val bitemap = musicInfoIn.albumBitmap
                    if (bitemap != null) {
                        EventBus.getDefault().post(BitmapEvent(bitemap))
                    } else {
                        LogUtils.w(TAG, "onUpMusicInfo() -> bitmap is null")
                        if (mivMusicWidgetBg != null) {
                            mivMusicWidgetBg!!.setImageDrawable(resources.getDrawable(R.drawable.widget_music_default_bg))
                        }
                        mDrawableLast = null
                        LauncherPresenter.getInstance(mContext)!!.setMusicInfo(null)
                        LauncherPresenter.getInstance(mContext)!!.setMusicInfoStatus(false)
                    }
                } else if (mDrawableLast != null) {
                    LogUtils.w(TAG, "onUpMusicInfo(...) -> It's the same music info! drawable.hashCode():" + mDrawableLast!!.hashCode())
                    if (mivMusicWidgetBg != null) {
                        mivMusicWidgetBg!!.setImageDrawable(mDrawableLast)
                    }
                } else {
                    LogUtils.w(TAG, "onUpMusicInfo() -> It's the same music info! mDrawableLast == null!")
                }
                if (musicName != null && "" != musicName && musicName == musicInfoIn.name &&
                    musicArtist != null && musicArtist == musicInfoIn.artist
                ) {
                    if (judgetToShowDefaultBackground()) {
                        LogUtils.i(TAG, "onUpMusicInfo() -> Baidu CarLife is playing! return!")
                        return
                    } else {
                        LogUtils.d(TAG, "not update musicName == $musicName")
                        return
                    }
                }
                musicName = musicInfoIn.name
                musicArtist = musicInfoIn.artist
                if (musicName != null) {
                    musicName = musicName!!.trim()
                }
                if (musicArtist != null) {
                    musicArtist = musicArtist!!.trim()
                }
                LogUtils.d(TAG, "歌曲名 ： " + (musicName ?: "null!"))
                LogUtils.d(TAG, "歌手 ： " + (musicArtist ?: "null!"))
                if (!judgeToShowUnknown(true) && !judgetToShowDefaultBackground()) {
                    if (TextUtils.isEmpty(musicName)) {
                        musicName = mContext.resources.getString(R.string.widget_music_unknow)
                    } else if ("Not Provided" == musicName) {
                        LogUtils.d(TAG, "onUpMusicInfo() -> not_provided!")
                        musicName = resources.getString(R.string.not_provided)
                    }
                    if (TextUtils.isEmpty(musicArtist)) {
                        musicArtist = mContext.resources.getString(R.string.widget_music_unknow)
                    }
                }
                tvMusicName!!.text = musicName
                tvKaolaProgram!!.text = musicArtist
                if (miCurrentSource == 1 || miCurrentSource == 9) {
                    tvMusicSinger!!.text = ""
                } else {
                    tvMusicSinger!!.text = musicArtist
                }
                return
            }
            LogUtils.i(TAG, "onUpMusicInfo(...) -> miCurrentSource == SOURCE_EMPTY_TYPE!")
            return
        }
        LogUtils.w(TAG, "onUpMusicInfo() musicInfo == null!")
    }

    private fun judgeToShowUnknown(bDelayJudge: Boolean): Boolean {
        mHandler!!.removeCallbacks(mRunbleKaolaDelayShow)
        var bShowUnknown = false
        if (miCurrentSource == 4) {
            if (TextUtils.isEmpty(musicName) || TextUtils.isEmpty(musicArtist)) {
                LogUtils.w(TAG, "judgeToShowUnknown() -> TextUtils.isEmpty(musicName) || TextUtils.isEmpty(musicArtist)!")
                return false
            }
            val strTemp = musicName!!.replace(" ".toRegex(), "")
            bShowUnknown = isStringEquals(resources.getString(R.string.kaola_loading_en), resources.getString(R.string.kaola_loading_zh), strTemp)
            if (!bShowUnknown) {
                val strTemp2 = musicArtist!!.replace(" ".toRegex(), "")
                bShowUnknown = isStringEquals(resources.getString(R.string.kaola_loading_en), resources.getString(R.string.kaola_loading_zh), strTemp2)
            }
            if (bShowUnknown) {
                if (bDelayJudge) {
                    LogUtils.i(TAG, "judgeToShowUnknown() -> postDelayed change unknown!!!")
                    mHandler!!.postDelayed(mRunbleKaolaDelayShow, 20000L)
                } else {
                    LogUtils.d(TAG, "judgeToShowUnknown() -> bDelayJudge == false!")
                }
            } else {
                LogUtils.d(TAG, "judgeToShowUnknown() -> bShowUnknown == false!")
            }
        } else {
            LogUtils.d(TAG, "judgeToShowUnknown(...) -> miCurrentSource != SOURCE_KAOLA_FM_TYPE!")
        }
        return bShowUnknown
    }

    private fun judgetToShowDefaultBackground(): Boolean {
        if (miCurrentSource == 7) {
            if (TextUtils.isEmpty(musicName)) {
                LogUtils.w(TAG, "judgetToShowDefaultBackground() -> TextUtils.isEmpty(musicName)!")
                return false
            }
            val strTemp = musicName!!.trim()
            if (!isStringEquals(resources.getString(R.string.baidu_carlife_playing_en), resources.getString(R.string.baidu_carlife_playing_zh), strTemp) || mivMusicWidgetBg == null) {
                return false
            }
            mivMusicWidgetBg!!.setImageDrawable(resources.getDrawable(R.drawable.widget_music_default_bg))
            LogUtils.i(TAG, "judgetToShowDefaultBackground(...) -> Showing default background!")
            return true
        }
        LogUtils.d(TAG, "judgetToShowDefaultBackground(...) -> miCurrentSource != SOURCE_CARLIFE_MUSIC_TYPE!")
        return false
    }

    private fun isStringEquals(strEn: String?, strZh: String?, strMark: String): Boolean {
        if (strEn != null && strEn == strMark) {
            return true
        }
        if (strZh != null && strZh == strMark) {
            return true
        }
        if (strEn != null && strEn.toLowerCase().trim() == strMark.toLowerCase().trim()) {
            LogUtils.d(TAG, "isStringEquals() -> toLowerCase() musicName:$strMark")
            return true
        }
        LogUtils.d(TAG, "isStringEquals() -> musicName:$strMark")
        return false
    }

    override fun onSourceChange(sourceType: String?) {
        LogUtils.i(TAG, "sourceType == $sourceType")
        if (!currentSourceChanged(sourceType)) {
            if (miCurrentSource != preSource) {
                LogUtils.i(TAG, "sourceType == $sourceType,Clear drawable!")
                mDrawableLast = null
                LauncherPresenter.getInstance(mContext)!!.setMusicInfo(null)
                LauncherPresenter.getInstance(mContext)!!.setMusicInfoStatus(false)
            }
            if (miCurrentSource != 10 && miCurrentSource != 1 && miCurrentSource != 9) {
                refreshWidget()
                preSource = miCurrentSource
            } else {
                LogUtils.d(TAG, "onSourceChange() -> miCurrentSource:$miCurrentSource,sourceType:$sourceType")
            }
        }
    }

    private fun currentSourceChanged(sourceType: String?): Boolean {
        mstrCurrentSource = sourceType
        if (LauncherUtils.SOURCE_VOICE != sourceType) {
            sharedHelper!!.setStringSharedPreferences(LauncherUtils.LAST_SOURCE, sourceType)
        }
        when (sourceType) {
            LauncherUtils.SOURCE_USB_MUSIC -> miCurrentSource = 0
            LauncherUtils.SOURCE_USB_VIDEO -> miCurrentSource = 1
            LauncherUtils.SOURCE_BT_MUSIC -> miCurrentSource = 2
            LauncherUtils.SOURCE_QQ_MUSIC -> miCurrentSource = 3
            LauncherUtils.SOURCE_KAOLA_FM -> miCurrentSource = 4
            LauncherUtils.SOURCE_RADIO -> miCurrentSource = 5
            LauncherUtils.SOURCE_EMPTY -> miCurrentSource = 6
            LauncherUtils.SOURCE_CARLIFE_MUSIC -> {
                miCurrentSource = 7
                mbCarLifeSource = true
            }
            LauncherUtils.SOURCE_MY_MUSIC -> miCurrentSource = 8
            LauncherUtils.SOURCE_MY_VIDEO -> {
                miCurrentSource = 9
                mbCarLifeSource = false
                return true
            }
            LauncherUtils.SOURCE_VOICE -> {
                miCurrentSource = 10
                return true
            }
            LauncherUtils.SOURCE_BT_PHONE -> {
                LogUtils.w(TAG, "onSourceChange(...) -> SOURCE_BT_PHONE : return!")
                return true
            }
        }
        if (LauncherUtils.SOURCE_CARLIFE_MUSIC != sourceType) {
            mbCarLifeSource = false
        }
        if (preSource != miCurrentSource) {
            return false
        }
        LogUtils.w(TAG, "onSourceChange(...) -> preSource == miCurrentSource : return!")
        return true
    }

    override fun onAvStatus(avStatusIn: Boolean) {
        avStatus = avStatusIn
        val app = Source.getInstance().getCurrentSource()
        if (currentSourceChanged(app.toString())) {
            LogUtils.i(TAG, "onAvStatus() -> avStatus:$avStatusIn, Current source no changed:" + app.toString())
        } else {
            LogUtils.i(TAG, "onAvStatus() -> avStatus:$avStatusIn, getCurrentSource():" + app.toString())
            preSource = miCurrentSource
        }
        if (avStatus) {
            hideDefaultText(miCurrentSource)
            return
        }
        if (miCurrentSource != 10 && miCurrentSource != 1 && miCurrentSource != 9) {
            LogUtils.i(TAG, "onAvStatus() -> AV on -> setTitleText()! miCurrentSource:$miCurrentSource")
            setTitleText()
            setMusicSingerView()
            hideDefaultText(miCurrentSource)
            return
        }
        LogUtils.i(TAG, "onAvStatus() -> AV on -> No change title! miCurrentSource:$miCurrentSource,mbDriverTalk:$mbDriverTalk")
        if (mbDriverTalk && miCurrentSource == 10) {
            hideDefaultText(preSource)
        }
    }

    fun refreshWidget() {
        LogUtils.i(TAG, "refreshWidget() avStatus:$avStatus")
        if (!avStatus) {
            setTitleText()
            setMusicSingerView()
            hideDefaultText(miCurrentSource)
        }
        resetDefaultInfo()
    }

    override fun onUpRadioView(radioInfo: RadioInfo?) {
        if (avStatus) {
            LogUtils.w(TAG, "onUpRadioView(...) -> It's AV Off -> return!")
            return
        }
        if (radioInfo == null) {
            LogUtils.w(TAG, "onUpRadioView(...) -> radioInfo == null!")
            return
        }
        if (1 == radioInfo.getBand()) {
            if ("AM" != tvRadioTitle!!.text.toString()) {
                tvRadioTitle!!.text = "AM"
            }
            if (KHz != tvNumberUnit!!.text.toString()) {
                tvNumberUnit!!.text = KHz
            }
            curAmNumStr = "" + radioInfo.getFrequency().toInt()
            tvNumber!!.text = curAmNumStr
        } else if (3 == radioInfo.getBand()) {
            if ("FM" != tvRadioTitle!!.text.toString()) {
                tvRadioTitle!!.text = "FM"
            }
            if (MHz != tvNumberUnit!!.text.toString()) {
                tvNumberUnit!!.text = MHz
            }
            curFmNumStr = "" + (Math.round(radioInfo.getFrequency() * 10.0) / 10.0)
            tvNumber!!.text = curFmNumStr
        }
        mRadioInfo = radioInfo
    }

    private fun hideDefaultText(iSource: Int) {
        LogUtils.i(TAG, "hideDefaultText() -> mstrCurrentSource:" + (mstrCurrentSource ?: "NULL") + ", iSource:$iSource")
        if (mstrCurrentSource != null && mstrCurrentSource == LauncherUtils.SOURCE_DRIVE_TALK) {
            if (!mbDriverTalk) {
                changedDefaultText(true)
            }
            mbDriverTalk = true
        } else {
            changedDefaultText(false)
            if (mbDriverTalk) {
                mbDriverTalk = false
            }
        }
        if (iSource == 6 || avStatus || mbDriverTalk) {
            LogUtils.i(TAG, "hide radio and music rootView")
            tvDefaultText!!.visibility = View.VISIBLE
            radioWidgetBg!!.visibility = View.GONE
            musicWidgetBg!!.visibility = View.GONE
            return
        }
        if (iSource == 10) {
            LogUtils.i(TAG, "hideDefaultText() -> miCurrentSource == SOURCE_VOICE_TYPE!")
            return
        }
        if (iSource == 5) {
            tvDefaultText!!.visibility = View.GONE
            musicWidgetBg!!.visibility = View.GONE
            radioWidgetBg!!.visibility = View.VISIBLE
            LogUtils.i(TAG, "hideDefaultText() -> Showing radio view!")
            return
        }
        tvDefaultText!!.visibility = View.GONE
        radioWidgetBg!!.visibility = View.GONE
        musicWidgetBg!!.visibility = View.VISIBLE
    }

    private fun resetDefaultInfo() {
        LogUtils.i(TAG, "resetDefaultInfo() -> miCurrentSource:$miCurrentSource")
        if (miCurrentSource != 10 && preSource != 10) {
            mivMusicWidgetBg!!.setImageDrawable(resources.getDrawable(R.drawable.widget_music_default_bg))
            musicName = null
            musicArtist = null
            tvMusicName!!.text = ""
            tvKaolaProgram!!.text = ""
            tvMusicSinger!!.text = ""
            circleProgressBar!!.setProgress(0)
            if (musicProgressBar != null) musicProgressBar!!.progress = 0
            LauncherPresenter.getInstance(mContext.applicationContext)!!.setNeedUpdateMusicInfo(true)
        }
        if (miCurrentSource == 5) {
            val radioInfo = LauncherPresenter.getInstance(mContext)!!.getRadioInfo()
            if (radioInfo == null) {
                val modeList = AutoSettings.getInstance().getModeSource()
                if (!modeList[0]) {
                    tvRadioTitle!!.text = "AM"
                    tvNumber!!.text = curAmNumStr
                    tvNumberUnit!!.text = KHz
                    LogUtils.i(TAG, "resetDefaultInfo() -> setText(AM)!")
                    return
                }
                tvRadioTitle!!.text = "FM"
                tvNumber!!.text = curFmNumStr
                tvNumberUnit!!.text = MHz
                LogUtils.i(TAG, "resetDefaultInfo() -> setText(FM)!")
                return
            }
            LogUtils.d(TAG, "resetDefaultInfo() -> onUpRadioView(radioInfo)!")
            onUpRadioView(radioInfo)
        }
    }

    private fun changedDefaultText(bDriverTalk: Boolean) {
        if (tvDefaultText == null) {
            LogUtils.e(TAG, "changedDefaultText(...) -> tvDefaultText == null!")
            return
        }
        if (bDriverTalk) {
            LogUtils.i(TAG, "changedDefaultText() -> drivertalk_active!")
            tvDefaultText!!.text = resources.getString(R.string.launcher_feature_unavailable_while_drivertalk_active)
            tvDefaultText!!.textSize = 28.0f
        } else {
            if (avStatus || !mbFirstRuning) {
                if (!avStatus && LauncherPresenter.getInstance(mContext.applicationContext)!!.getNeedShowWaiting()) {
                    LogUtils.i(TAG, "changedDefaultText() -> Reshow waiting system start!")
                    tvDefaultText!!.text = resources.getString(R.string.please_wait_while_the_system_starts)
                    tvDefaultText!!.textSize = 28.0f
                    if (mHandler != null) {
                        mHandler!!.removeCallbacks(mRunnableClearStarting)
                        mHandler!!.postDelayed(mRunnableClearStarting, 10000L)
                    }
                } else {
                    tvDefaultText!!.text = resources.getString(R.string.widget_meida_default_title)
                    tvDefaultText!!.textSize = 45.0f
                    LauncherPresenter.getInstance(mContext.applicationContext)!!.setNeedShowWaiting(false)
                }
            } else {
                LogUtils.i(TAG, "changedDefaultText() -> waiting system start!")
                tvDefaultText!!.text = resources.getString(R.string.please_wait_while_the_system_starts)
                tvDefaultText!!.textSize = 28.0f
                if (mHandler != null) {
                    mHandler!!.removeCallbacks(mRunnableClearStarting)
                    mHandler!!.postDelayed(mRunnableClearStarting, 10000L)
                }
            }
            LogUtils.d(TAG, "hideDefaultText() -> default_title!")
        }
        if (mbFirstRuning) {
            mbFirstRuning = false
        }
    }

    private fun setTitleText() {
        LogUtils.d(TAG, "setTitleText -> miCurrentSource:$miCurrentSource")
        when (miCurrentSource) {
            0 -> tvMusicTitle!!.text = resources.getString(R.string.source_usb_music)
            1 -> tvMusicTitle!!.text = resources.getString(R.string.source_usb_video)
            2 -> tvMusicTitle!!.text = resources.getString(R.string.source_bt_music)
            3 -> tvMusicTitle!!.text = resources.getString(R.string.su2_qqmusic)
            4 -> tvMusicTitle!!.text = resources.getString(R.string.source_kaola_fm)
            7 -> tvMusicTitle!!.text = resources.getString(R.string.source_carlife_music)
            8 -> tvMusicTitle!!.text = resources.getString(R.string.su2_my_music)
            9 -> tvMusicTitle!!.text = resources.getString(R.string.source_my_video)
        }
    }

    private fun setMusicSingerView() {
        LogUtils.i(TAG, "setMusicSingerView() miCurrentSource == $miCurrentSource")
        when (miCurrentSource) {
            0, 1, 2, 3, 7, 8, 9 -> {
                llMusicSingler!!.visibility = View.VISIBLE
                llKaolaClassification!!.visibility = View.INVISIBLE
                if (miCurrentSource == 1 || miCurrentSource == 9) {
                    imLineFirst!!.visibility = View.GONE
                    imLineSecond!!.visibility = View.GONE
                } else {
                    imLineFirst!!.visibility = View.VISIBLE
                    imLineSecond!!.visibility = View.VISIBLE
                }
            }
            4 -> {
                llKaolaClassification!!.visibility = View.VISIBLE
                llMusicSingler!!.visibility = View.INVISIBLE
            }
        }
    }

    private fun musicPlayOrPause() {
        try {
            val appCtx = mContext.applicationContext
            LogUtils.i(TAG, "musicPlayOrPause miCurrentSource:$miCurrentSource,palyStatus:$palyStatus")
            when (miCurrentSource) {
                0 -> if (palyStatus) {
                    UsbMusicProxy.getInstance().pause()
                } else {
                    UsbMusicProxy.getInstance().play(true)
                }
                1 -> {
                    if (palyStatus) {
                        UsbVideoProxy.getInstance().pause()
                    } else {
                        UsbVideoProxy.getInstance().play()
                    }
                    LauncherPresenter.getInstance(appCtx)!!.startAudioView(miCurrentSource)
                }
                2 -> if (palyStatus) {
                    BTMusicProxy.getInstance().pause()
                } else {
                    BTMusicProxy.getInstance().play()
                }
                3 -> if (palyStatus) {
                    QQMusicProxy.getInstance().pause()
                } else {
                    QQMusicProxy.getInstance().play()
                }
                4 -> if (palyStatus) {
                    KaolaProxy.getInstance().pause()
                } else {
                    KaolaProxy.getInstance().play()
                }
                7 -> if (palyStatus) {
                    CarLifeProxy.getInstance().pause()
                } else {
                    CarLifeProxy.getInstance().play()
                }
                8 -> if (palyStatus) {
                    UsbMusicProxy.getInstance().pause()
                } else {
                    UsbMusicProxy.getInstance().playMyMusic(true)
                }
                9 -> {
                    if (palyStatus) {
                        UsbVideoProxy.getInstance().pause()
                    } else {
                        UsbVideoProxy.getInstance().playMyVideo()
                    }
                    LauncherPresenter.getInstance(appCtx)!!.startAudioView(miCurrentSource)
                }
            }
        } catch (e: Exception) {
            LogUtils.e(TAG, " Exception Message is " + e.message)
        }
    }

    private fun musicPre() {
        if (mCurTime == -1L || SystemClock.elapsedRealtime() - mCurTime >= 300) {
            mCurTime = SystemClock.elapsedRealtime()
            try {
                LogUtils.i(TAG, "musicPre miCurrentSource == $miCurrentSource")
                when (miCurrentSource) {
                    0, 8 -> UsbMusicProxy.getInstance().prev()
                    1, 9 -> {
                        UsbVideoProxy.getInstance().prev()
                        LauncherPresenter.getInstance(mContext.applicationContext)!!.startAudioView(miCurrentSource)
                    }
                    2 -> BTMusicProxy.getInstance().prev()
                    3 -> QQMusicProxy.getInstance().prev()
                    4 -> KaolaProxy.getInstance().prev()
                    7 -> CarLifeProxy.getInstance().onHmiChanged(HmiConst.HMI.SEEKDOWN.ordinal, HmiConst.HMI.State.SHORT_UP.id())
                }
            } catch (e: Exception) {
                LogUtils.e(TAG, " Exception Message is " + e.message)
            }
        }
    }

    private fun musicNext() {
        if (mCurTime == -1L || SystemClock.elapsedRealtime() - mCurTime >= 300) {
            mCurTime = SystemClock.elapsedRealtime()
            try {
                LogUtils.i(TAG, "musicNext miCurrentSource == $miCurrentSource")
                when (miCurrentSource) {
                    0, 8 -> UsbMusicProxy.getInstance().next()
                    1, 9 -> {
                        UsbVideoProxy.getInstance().next()
                        LauncherPresenter.getInstance(mContext.applicationContext)!!.startAudioView(miCurrentSource)
                    }
                    2 -> BTMusicProxy.getInstance().next()
                    3 -> QQMusicProxy.getInstance().next()
                    4 -> KaolaProxy.getInstance().next()
                    7 -> CarLifeProxy.getInstance().onHmiChanged(HmiConst.HMI.SEEKUP.ordinal, HmiConst.HMI.State.SHORT_UP.id())
                }
            } catch (e: Exception) {
                LogUtils.e(TAG, "Exception Message is " + e.message)
            }
        }
    }

    private fun switchPresetNext() {
        if (mRadio != null) {
            try {
                if (mRadioInfo != null) {
                    if (1 == mRadioInfo!!.getBand()) {
                        radioSeek(true, 1)
                    } else if (3 == mRadioInfo!!.getBand()) {
                        radioSeek(true, 3)
                    }
                    if (AutoSettings.getInstance().getMuteStatus()) {
                        AutoSettings.getInstance().setMuteStatus(false)
                    }
                }
            } catch (e: Exception) {
                LogUtils.e(TAG, "switchPresetNext: Exception is " + e.message)
            }
        }
    }

    private fun switchPresetPre() {
        if (mRadio != null) {
            try {
                if (mRadioInfo != null) {
                    if (1 == mRadioInfo!!.getBand()) {
                        radioSeek(false, 1)
                    } else if (3 == mRadioInfo!!.getBand()) {
                        radioSeek(false, 3)
                    }
                    if (AutoSettings.getInstance().getMuteStatus()) {
                        AutoSettings.getInstance().setMuteStatus(false)
                    }
                }
            } catch (e: Exception) {
                LogUtils.e(TAG, "switchPresetNext: Exception is " + e.message)
            }
        }
    }

    private fun radioSeek(bUp: Boolean, iRadioBand: Int) {
        if (mRadio == null) {
            LogUtils.e(TAG, "radioSeek -> mRadio == null！")
        } else {
            LogUtils.i(TAG, "radioSeek -> bUp:$bUp,iRadioBand:$iRadioBand")
        }
        if (isRadioScaning()) {
            stopSearchByUser(miRadioStatus)
        } else if (bUp) {
            mRadio!!.seekUp(iRadioBand)
        } else {
            mRadio!!.seekDown(iRadioBand)
        }
    }

    private fun getAppointSizeBitmap(bm: Bitmap, newWidth: Int, newHeight: Int, iTargetWith: Int, iTargetHeight: Int): Bitmap {
        val bitmap = setImgSize(bm, newWidth, newHeight)
        val bmNew = Bitmap.createBitmap(iTargetWith, iTargetHeight, Bitmap.Config.ARGB_8888)
        LogUtils.d(TAG, "getAppointSizeBitmap -> Before iTargetWith:" + bmNew.width + ",iTargetHeight:" + bmNew.height + ",source width:" + bitmap.width + ",source height:" + bitmap.height)
        val canvas = Canvas(bmNew)
        val paint = Paint()
        val fXOffset = (bmNew.width - bitmap.width).toFloat()
        val fYOffset = (bmNew.height - bitmap.height).toFloat()
        canvas.drawBitmap(bitmap, if (fXOffset != 0.0f) fXOffset / 2.0f else 0.0f, if (fYOffset != 0.0f) fYOffset / 2.0f else 0.0f, paint)
        canvas.save()
        canvas.restore()
        LogUtils.d(TAG, "getAppointSizeBitmap -> After newWidth:" + bmNew.width + ",newHeight:" + bmNew.height)
        return bmNew
    }

    fun setImgSize(bm: Bitmap, newWidth: Int, newHeight: Int): Bitmap {
        val width = bm.width
        val height = bm.height
        LogUtils.d(TAG, "setImgSize -> Before target Width:$newWidth,target Height:$newHeight,origin width:$width,origin height:$height")
        val scaleWidth = newWidth / width.toFloat()
        val scaleHeight = newHeight / height.toFloat()
        val matrix = Matrix()
        matrix.postScale(scaleWidth, scaleHeight)
        val newbm = Bitmap.createBitmap(bm, 0, 0, width, height, matrix, true)
        LogUtils.d(TAG, "setImgSize -> After newWidth:" + newbm.width + ",newHeight:" + newbm.height)
        return newbm
    }

    inner class UsbBroadcast : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent != null) {
                val strAction = intent.action
                if (strAction == null) {
                    LogUtils.w(TAG, "onReceive(...) -> strAction == null!")
                    return
                }
                LogUtils.i(TAG, "onReceive(...) -> USB onReceive strAction:$strAction")
                if (strAction == "android.intent.action.MEDIA_UNMOUNTED" || strAction == "android.intent.action.MEDIA_BAD_REMOVAL") {
                    LogUtils.i(TAG, "onReceive(...) -> usb remove")
                    if (miCurrentSource == 0) {
                        musicName = null
                        musicArtist = null
                        tvMusicName!!.text = ""
                        tvMusicSinger!!.text = ""
                        circleProgressBar!!.setProgress(0)
                        if (musicProgressBar != null) musicProgressBar!!.progress = 0
                        LauncherPresenter.getInstance(mContext.applicationContext)!!.setNeedUpdateMusicInfo(true)
                    }
                }
            } else {
                LogUtils.w(TAG, "onReceive(...) -> intent == null!")
            }
        }
    }

    @Subscribe(threadMode = ThreadMode.BackgroundThread)
    fun onLoadBitmapEvent(bitmapEvent: BitmapEvent) {
        var drawable: Drawable? = null
        LogUtils.d(TAG, "onLoadBitmapEvent(...) -> currentThread().getId:" + Thread.currentThread().id)
        try {
            LogUtils.d(TAG, "onLoadBitmapEvent() -> Start:" + System.currentTimeMillis())
            val bitemapTemp = LauncherUtils.rsBlur(mContext!!, bitmapEvent.bitmapCurrent!!)
            var iWidth = bitmapEvent.bitmapCurrent!!.width
            var iHeight = bitmapEvent.bitmapCurrent!!.height
            val iScalse: Float = if (iWidth / iHeight <= 1) {
                (438.0 / iWidth.toDouble()).toFloat()
            } else {
                (260.0 / iHeight.toDouble()).toFloat()
            }
            LogUtils.d(TAG, "onLoadBitmapEvent() -> getWidth:$iWidth,iHeight:$iHeight")
            var bitmapDrawable: RoundedBitmapDrawable? = null
            try {
                bitmapDrawable = RoundedBitmapDrawable(getAppointSizeBitmap(bitemapTemp, Math.round(iWidth * iScalse), Math.round(iHeight * iScalse), MUSIC_WIDGET_WIDTH, MUSIC_WIDGET_HEIGHT))
            } catch (e: Exception) {
                e.printStackTrace()
            }
            if (bitmapDrawable != null) {
                bitmapDrawable.setAntiAlias(true)
                bitmapDrawable.setGravity(17)
                bitmapDrawable.setCornerRadius(6.0f)
                LogUtils.i(TAG, "onLoadBitmapEvent() -> bitmap size == " + bitemapTemp.byteCount)
                bitmapDrawable.alpha = 80
                drawable = bitmapDrawable
            }
            LogUtils.d(TAG, "onLoadBitmapEvent() -> Stop:" + System.currentTimeMillis())
        } catch (e: Exception) {
            e.printStackTrace()
            drawable = resources.getDrawable(R.drawable.widget_music_default_bg)
        }
        mHandler!!.removeMessages(MESSAGE_REFRESH_BITMAP)
        mHandler!!.obtainMessage(MESSAGE_REFRESH_BITMAP, drawable).sendToTarget()
    }

    fun stopSearchByUser(iStatus: Int): Boolean {
        LogUtils.i(TAG, "stopSearchByUser -> iStatus: $iStatus")
        when (miRadioStatus) {
            17 -> {
                mRadio!!.cancelScan()
                return true
            }
            19, 20 -> {
                mRadio!!.cancelSeek()
                return true
            }
            21, 22 -> {
                mRadio!!.cancleFastSeek()
                return true
            }
            23 -> {
                mRadio!!.cancleAutoStore()
                return true
            }
            else -> return false
        }
    }

    private fun isRadioScaning(): Boolean {
        when (miRadioStatus) {
            17, 19, 20, 21, 22, 23 -> return true
            else -> return false
        }
    }

    companion object {
        private const val ACTION_DRIVER_TALK = "action.drivertalk"
        private const val HASE_VIDEO_STATUS = 1
        private const val KEY_FOUCS = "foucs"
        private const val MESSAGE_REFRESH_BITMAP = 10
        private const val MY_MUSIC_KEY = "isMyMusic"
        private const val TAG = "MusicWidgetView"
    }
}
