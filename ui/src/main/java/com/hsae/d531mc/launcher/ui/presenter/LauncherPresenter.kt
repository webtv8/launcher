package com.hsae.d531mc.launcher.ui.presenter
import android.content.BroadcastReceiver
import com.hsae.d531mc.launcher.core.AppState
import com.hsae.d531mc.launcher.core.model.ILauncherModel
import com.hsae.d531mc.launcher.ui.utils.IView
import com.hsae.d531mc.launcher.core.contract.LauncherModelProvider
import com.hsae.d531mc.launcher.core.contract.LauncherModelListener
import com.hsae.d531mc.launcher.ui.utils.LauncherUtils
import com.hsae.d531mc.launcher.core.bean.LauncherWidgetBtPhoneBean
import com.hsae.d531mc.launcher.core.bean.LauncherWidgetWeatherBean
import com.hsae.d531mc.launcher.core.utils.LogUtils
import com.hsae.d531mc.launcher.core.bean.MusicInfo
import com.hsae.d531mc.launcher.ui.utils.StartActivityHelper
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.os.Message
import com.hsae.autosdk.bt.music.BTMusicProxy
import com.hsae.autosdk.bt.phone.BtPhoneProxy
import com.hsae.autosdk.carlife.CarLifeProxy
import com.hsae.autosdk.online.KaolaProxy
import com.hsae.autosdk.online.QQMusicProxy
import com.hsae.autosdk.radio.RadioInfo
import com.hsae.autosdk.radio.RadioProxy
import com.hsae.autosdk.settings.AutoSettings
import com.hsae.autosdk.source.Source
import com.hsae.autosdk.usb.music.UsbMusicProxy
import com.hsae.autosdk.usb.video.UsbVideoProxy

import com.hsae.d531mc.launcher.ui.R
class LauncherPresenter private constructor(private val mContext: Context) : LauncherModelListener {
    private var autoCoreListener: AutoCoreListener? = null
    private var avStatus: Boolean = false
    private var btPhoneLisenter: BtPhoneLisenter? = null
    private var btPhoneNumber: String? = null
    private var btPhoneTime: String? = null
    private var currentTime: Long = 0
    private var mIView: IView? = null
    // @Volatile：initModel() 在后台线程 post 中赋值，UI 线程点击时读取，保证可见性
    @Volatile
    private var mLauncherModel: ILauncherModel? = null
    private var mMusicInfoLast: MusicInfo? = null
    private var mStrCurrentSource: String? = null
    private var mbMusicControl: Boolean = false
    private var mbNeedShowWaiting: Boolean = false
    private var mbNeedUpdateMusicInfo: Boolean = false
    private var mbSourceChanged: Boolean = false
    private var mbTheSameMusicInfo: Boolean = false
    private var modelHandler: Handler? = null
    private var modelHandlerThread: HandlerThread? = null
    private var mstrMusicInfoSource: String? = null
    private var musicLisenter: MusicLisenter? = null
    private var outSideTemperature: Double = 0.toDouble()
    private var radioLisenter: RadioLisenter? = null
    private var totalTime: Long = 0
    private var weatherLisenter: WeatherLisenter? = null
    private val phoneStateLisenters = ArrayList<PhoneStateLisenter>()
    private var miPalyStatus = -1
    @Volatile
    private var phoneLinkState: Boolean = false
    private var mbMusicWidgetInit: Boolean = true
    private var miCallStatus = -1
    private var miConnectStatus = -1
    private var miDownloadStatus = -1

    var mHandler: Handler = Handler(Looper.getMainLooper()) { msg ->
        val what = msg.what
        when (what) {
            BTPHONE -> {
                // 原版 case 1 无 break，穿透到 case 2（MUSIC_PLAY_STATUS），按原语义合并
                if (btPhoneLisenter != null) {
                    val btPhoneBean = msg.obj as LauncherWidgetBtPhoneBean
                    btPhoneLisenter!!.onUpBtPhoneView(btPhoneBean)
                }
                LogUtils.i(TAG, "handleMessage(...) -> miPalyStatus == " + msg.arg1)
                if (mbSourceChanged || miPalyStatus != msg.arg1) {
                    miPalyStatus = msg.arg1
                    if (musicLisenter != null) {
                        musicLisenter!!.onPlayStateChanged(miPalyStatus)
                    }
                } else {
                    LogUtils.d(TAG, "handleMessage(...) -> miPalyStatus == msg.arg1 ：$miPalyStatus")
                }
                if (mbSourceChanged && musicLisenter != null) {
                    if (mbMusicWidgetInit) {
                        mbTheSameMusicInfo = false
                        mbMusicWidgetInit = false
                    }
                    if (mstrMusicInfoSource != null && mstrMusicInfoSource == mStrCurrentSource) {
                        LogUtils.d(TAG, "handleMessage(...) -> Force MusicInfo updates! mstrMusicInfoSource:$mstrMusicInfoSource")
                        musicLisenter!!.onUpMusicInfo(mMusicInfoLast)
                    } else {
                        LogUtils.d(TAG, "handleMessage(...) -> MusicInfo does not need to updates!")
                    }
                    mbSourceChanged = false
                }
            }
            MUSIC_PLAY_STATUS -> {
                LogUtils.i(TAG, "handleMessage(...) -> miPalyStatus == " + msg.arg1)
                if (mbSourceChanged || miPalyStatus != msg.arg1) {
                    miPalyStatus = msg.arg1
                    if (musicLisenter != null) {
                        musicLisenter!!.onPlayStateChanged(miPalyStatus)
                    }
                } else {
                    LogUtils.d(TAG, "handleMessage(...) -> miPalyStatus == msg.arg1 ：$miPalyStatus")
                }
                if (mbSourceChanged && musicLisenter != null) {
                    if (mbMusicWidgetInit) {
                        mbTheSameMusicInfo = false
                        mbMusicWidgetInit = false
                    }
                    if (mstrMusicInfoSource != null && mstrMusicInfoSource == mStrCurrentSource) {
                        LogUtils.d(TAG, "handleMessage(...) -> Force MusicInfo updates! mstrMusicInfoSource:$mstrMusicInfoSource")
                        musicLisenter!!.onUpMusicInfo(mMusicInfoLast)
                    } else {
                        LogUtils.d(TAG, "handleMessage(...) -> MusicInfo does not need to updates!")
                    }
                    mbSourceChanged = false
                }
            }
            MUSIC_PROGRESS -> {
                if (musicLisenter != null) {
                    musicLisenter!!.onTrackProgress(currentTime, totalTime)
                }
            }
            MUSIC_INFO -> {
                var bUpdate = false
                var bTheSameSource = false
                if (msg.obj != null) {
                    mstrMusicInfoSource = (msg.obj as MusicInfo).strSource
                    bTheSameSource = (mstrMusicInfoSource != null && mstrMusicInfoSource == mStrCurrentSource) ||
                        (mstrMusicInfoSource == null && mStrCurrentSource == null)
                    LogUtils.i(TAG, "handleMessage(...) -> MusicInfo Source:$mstrMusicInfoSource,bTheSameSource:$bTheSameSource")
                }
                if (mMusicInfoLast != null) {
                    if (!mMusicInfoLast!!.equals(msg.obj as MusicInfo?)) {
                        LogUtils.d(TAG, "handleMessage(...) -> The current musicInfo is different from the last time! Current:" + (msg.obj as MusicInfo).name + ",Last:" + mMusicInfoLast!!.name)
                        bUpdate = true
                        mbTheSameMusicInfo = false
                    } else {
                        LogUtils.d(TAG, "handleMessage(...) -> The current musicInfo is the same as last time! Current:" + mMusicInfoLast!!.hashCode() + ",mbNeedUpdateMusicInfo:$mbNeedUpdateMusicInfo")
                        mbTheSameMusicInfo = true
                        if (mbNeedUpdateMusicInfo) {
                            if (bTheSameSource) {
                                bUpdate = true
                                LogUtils.d(TAG, "handleMessage(...) -> Need update music info! mstrMusicInfoSource:$mstrMusicInfoSource")
                            } else {
                                LogUtils.d(TAG, "handleMessage(...) -> The strings mstrMusicInfoSource and mStrCurrentSource are not equal!")
                            }
                        }
                    }
                } else {
                    bUpdate = true
                }
                if (bUpdate) {
                    try {
                        mMusicInfoLast = (msg.obj as MusicInfo).clone()
                        msg.obj = null
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                    if (bTheSameSource) {
                        if (musicLisenter != null) {
                            LogUtils.i(TAG, "handleMessage(...) -> Update musicInfo currentMusicInfo.getName():" + mMusicInfoLast!!.name)
                            musicLisenter!!.onUpMusicInfo(mMusicInfoLast)
                            if (mbNeedUpdateMusicInfo) {
                                mbNeedUpdateMusicInfo = false
                            }
                        }
                    } else if (musicLisenter != null) {
                        LogUtils.w(TAG, "handleMessage(...) -> The source are not equal!Update musicInfo == null!")
                        musicLisenter!!.onUpMusicInfo(null)
                    }
                } else {
                    LogUtils.d(TAG, "handleMessage(...) -> MUSIC_INFO It doesn't need to be updated")
                }
            }
            SOURCE_CHANGE -> {
                mbSourceChanged = true
                if (msg.obj != null) {
                    if (mStrCurrentSource != null || LauncherUtils.SOURCE_EMPTY != msg.obj) {
                        mbNeedShowWaiting = false
                    } else {
                        LogUtils.d(TAG, "handleMessage(...) -> SOURCE_CHANGE mbNeedShowWaiting = true!")
                        mbNeedShowWaiting = true
                    }
                    mStrCurrentSource = msg.obj as String?
                }
                if (musicLisenter != null) {
                    LogUtils.d(TAG, "SOURCE_CHANGE send -> musicLisenter!")
                    musicLisenter!!.onSourceChange(mStrCurrentSource)
                }
                LogUtils.d(TAG, "SOURCE_CHANGE -> onSourceChanged(...)!")
                for (sourceListener in mListSourceChangedListeners) {
                    sourceListener?.onSourceChanged(mStrCurrentSource)
                }
            }
            CARLIFE_LINK_STATE -> {
                phoneLinkState = msg.arg1 == 1
                LogUtils.i(TAG, "CARLIFE_LINK_STATE : onPhoneStateChanged -> phoneLinkState:$phoneLinkState")
                val listeners = ArrayList(phoneStateLisenters)
                for (phoneStateLisenter in listeners) {
                    try {
                        phoneStateLisenter.onPhoneStateChanged(phoneLinkState)
                    } catch (e: RuntimeException) {
                        LogUtils.e(TAG, "CARLIFE_LINK_STATE listener failed: ${e.message}")
                    }
                }
            }
            BTPHONE_BT_CONNECT_STATUS -> {
                if (btPhoneLisenter != null) {
                    btPhoneLisenter!!.onUpdateBtConnectStatus(msg.arg1)
                }
            }
            BTPHONE_CALL_INFO -> {
                if (btPhoneLisenter != null) {
                    val btPhoneBean2 = msg.obj as LauncherWidgetBtPhoneBean
                    btPhoneLisenter!!.onUpdateCallInfo(btPhoneBean2)
                }
            }
            BTPHONE_CALL_TIME -> {
                if (btPhoneLisenter != null) {
                    btPhoneLisenter!!.onUpdateCallTime(btPhoneNumber, btPhoneTime)
                }
            }
            BTPHONE_DOWNLOAD_STATUS -> {
                if (btPhoneLisenter != null) {
                    btPhoneLisenter!!.onUpdatePhoneRecordDownloadStatus(msg.arg1)
                }
            }
            BTPHONE_CALL_STATUS -> {
                if (btPhoneLisenter != null) {
                    btPhoneLisenter!!.onUpdateCallStatus(msg.arg1)
                }
            }
            BTPHONE_RECORD_UPDATE -> {
                if (btPhoneLisenter != null) {
                    btPhoneLisenter!!.onPhoneRecordUpdated()
                }
            }
            OUT_SIDE_TEMPERATURE -> {
                outSideTemperature = msg.obj as Double
                if (weatherLisenter != null) {
                    LogUtils.d(TAG, "OUT_SIDE_TEMPERATURE send")
                    weatherLisenter!!.onUpWeatherOutSide(outSideTemperature)
                } else {
                    LogUtils.d(TAG, "OUT_SIDE_TEMPERATURE not send")
                }
            }
            AV_STATUS -> {
                avStatus = msg.arg1 == 1
                if (musicLisenter != null) {
                    LogUtils.i(TAG, "AV_STATUS send -> avStatus:$avStatus")
                    musicLisenter!!.onAvStatus(avStatus)
                } else {
                    LogUtils.d(TAG, "AV_STATUS not send")
                }
            }
            AUTOCORE_RESTART -> {
                autoCoreListener?.onRestart()
                AppState.app.setAutoCoreStarted(true)
            }
            RADIO -> {
                if (radioLisenter != null) {
                    val bean = msg.obj as RadioInfo
                    radioLisenter!!.onUpRadioView(bean)
                }
            }
        }
        if (what != MUSIC_PROGRESS) {
            LogUtils.i(TAG, "handleMessage $what")
        }
        false
    }

    private var miCurrentSource = -1

    private val mRunnableDelayToPlay = Runnable {
        if ((mbMusicControl && miPalyStatus != 0) || (!mbMusicControl && miPalyStatus == 0)) {
            LogUtils.d(TAG, "mRunnableDelayToPlay(...) -> mbMusicControl:$mbMusicControl")
            musicPlayOrPause()
        } else {
            LogUtils.d(TAG, "mRunnableDelayToPlay(...) -> The music " + (if (mbMusicControl) "has been played!" else "has been stopped!"))
        }
    }

    private val mListSourceChangedListeners = ArrayList<SourceChangedListener>()

    // 2026-11-20：修复转制丢失——原版 Java 构造函数末尾调用 initModel()（原版 smali
    // LauncherPresenter 构造函数 .line 215），Kotlin 转制时该调用被丢弃，mLauncherModel
    // 永远为 null，真机点击图标时 getTmsCallState 处 mLauncherModel!! 抛 NPE，导致
    // startIconIntent 全部被外层 catch 吞掉（点击无反应）。此处补回构造期初始化。
    // 注意：LauncherModel 的 AutoCoreReceiver 注册 / initProxy / 地图悬浮窗绑定链路
    // 随本修复首次真正生效，与原版行为对齐。
    init {
        initModel()
    }

    fun setCallStatus(iCallStatus: Int) {
        miCallStatus = iCallStatus
    }

    fun setConnectStatus(iConnectStatus: Int) {
        miConnectStatus = iConnectStatus
    }

    fun setDownloadStatus(iDownloadStatus: Int) {
        miDownloadStatus = iDownloadStatus
    }

    fun setMusicWidgetInit(bInit: Boolean) {
        mbMusicWidgetInit = bInit
    }

    fun getNeedShowWaiting(): Boolean = mbNeedShowWaiting

    fun setNeedShowWaiting(bWaiting: Boolean) {
        mbNeedShowWaiting = bWaiting
    }

    fun getMusicInfoStatus(): Boolean = mbTheSameMusicInfo

    fun setMusicInfoStatus(bTheSameMusicInfo: Boolean) {
        mbTheSameMusicInfo = bTheSameMusicInfo
    }

    fun setNeedUpdateMusicInfo(bUpdate: Boolean) {
        mbNeedUpdateMusicInfo = bUpdate
    }

    fun getMusicInfoLast(): MusicInfo? = mMusicInfoLast

    fun setMusicInfo(musicInfo: MusicInfo?) {
        mMusicInfoLast = musicInfo
    }

    fun getPhoneLinkState(): Boolean = phoneLinkState

    fun getPlayStatus(): Int = miPalyStatus

    fun getMusicInfo(): MusicInfo? = mMusicInfoLast

    fun getAvStatus(): Boolean = avStatus

    fun getCurrentSource(): String? = mStrCurrentSource

    fun getTimeCurrent(): Long = currentTime

    fun getTimeTotal(): Long = totalTime

    private fun initModel() {
        modelHandlerThread = HandlerThread("LauncherModelThread")
        modelHandlerThread!!.start()
        modelHandler = Handler(modelHandlerThread!!.looper)
        modelHandler!!.post {
            this@LauncherPresenter.mLauncherModel = LauncherModelProvider.create(this, modelHandlerThread!!, mContext)
        }
    }

    override fun getModelThread(): HandlerThread? = modelHandlerThread

    fun quitModelThread() {
        if (modelHandlerThread != null) {
            modelHandlerThread!!.quit()
        }
    }

    fun getCurSource(): String {
        val mSource = Source()
        return mSource.getCurrentSource()!!.toString()
    }

    fun getTmsCallState(): Boolean = mLauncherModel!!.getTmsCallState()

    fun isCarLifeConnected(): Boolean = phoneLinkState

    /** 主动读取 CarLife 当前连接状态，变化时同步缓存并通知监听者。 */
    fun refreshCarLifeConnection(): Boolean {
        val connected = try {
            CarLifeProxy.getInstance().isConnected()
        } catch (e: RuntimeException) {
            LogUtils.e(TAG, "refreshCarLifeConnection failed: ${e.message}")
            return phoneLinkState
        }
        if (connected != phoneLinkState) {
            LogUtils.i(TAG, "refreshCarLifeConnection -> $phoneLinkState -> $connected")
            phoneLinkState = connected
            mHandler.obtainMessage(CARLIFE_LINK_STATE, if (connected) 1 else 0, 0).sendToTarget()
        }
        return connected
    }

    fun updateBlStatus() {
        mLauncherModel!!.updateBlStatus()
    }

    fun updateBlStatusAndDialog(type: Int): Boolean = mLauncherModel!!.updateBlStatusAndDialog(type)

    fun isBluelinkActivation(): Boolean = mLauncherModel!!.isBluelinkActivation()

    override fun onAutoCoreRestart() {
        val msg = mHandler.obtainMessage(AUTOCORE_RESTART)
        mHandler.sendMessage(msg)
    }

    override fun updateRadioConnected(radioInfo: RadioInfo) {
        val msg = mHandler.obtainMessage(RADIO, radioInfo)
        mHandler.sendMessage(msg)
    }

    override fun onPhoneStateChanged(phone: String, isConnected: Boolean) {
        LogUtils.d(TAG, "onPhoneStateChanged(...) -> phone:$phone, isConnected:$isConnected")
        mHandler.obtainMessage(CARLIFE_LINK_STATE, if (isConnected) 1 else 0, 0).sendToTarget()
    }

    override fun upPlayStateChanged(status: Int) {
        LogUtils.d(TAG, "upPlayStateChanged(...) -> status:$status")
        mHandler.obtainMessage(MUSIC_PLAY_STATUS, status, 0).sendToTarget()
    }

    override fun onTrackProgress(arg0: Long, arg1: Long) {
        currentTime = arg0
        totalTime = arg1
        val currentTimeSecond = arg0 / 1000
        val totalTimeSecond = arg1 / 1000
        if (curTimePre != currentTimeSecond || curTotalPre != totalTimeSecond) {
            curTimePre = currentTimeSecond
            curTotalPre = totalTimeSecond
            mHandler.sendEmptyMessage(MUSIC_PROGRESS)
        }
    }

    override fun onUpMusicInfo(musicInfo: MusicInfo) {
        LogUtils.d(TAG, "onUpMusicInfo(...) -> musicInfo.hashCode():" + musicInfo.hashCode())
        val msg = mHandler.obtainMessage(MUSIC_INFO, musicInfo)
        mHandler.sendMessage(msg)
    }

    override fun onSourceChange(sourType: String?) {
        LogUtils.d(TAG, "onSourceChange(...) -> sourType:$sourType")
        mHandler.obtainMessage(SOURCE_CHANGE, sourType).sendToTarget()
    }

    override fun onAVStatusChange(status: Boolean) {
        LogUtils.d(TAG, "onAVStatusChange(...) -> status:$status")
        mHandler.obtainMessage(AV_STATUS, if (status) 1 else 0, 0).sendToTarget()
    }

    override fun updateBtPhone(btPhoneBean: LauncherWidgetBtPhoneBean) {
        val msg = mHandler.obtainMessage(BTPHONE, btPhoneBean)
        mHandler.sendMessage(msg)
    }

    override fun onUpdateBtConnectStatus(status: Int) {
        LogUtils.i(TAG, "onUpdateBtConnectStatus -> new status:$status -> miConnectStatus:$miConnectStatus")
        if (miConnectStatus != status) {
            miConnectStatus = status
            if (miConnectStatus != 2) {
                mHandler.removeMessages(BTPHONE_RECORD_UPDATE)
            }
        }
        val msg = mHandler.obtainMessage(BTPHONE_BT_CONNECT_STATUS)
        msg.arg1 = status
        mHandler.sendMessage(msg)
    }

    override fun onUpdateCallInfo(bluetoothPhoneBean: LauncherWidgetBtPhoneBean) {
        val msg = mHandler.obtainMessage(BTPHONE_CALL_INFO, bluetoothPhoneBean)
        mHandler.sendMessage(msg)
    }

    override fun onUpdateCallTime(number: String?, time: String?) {
        btPhoneNumber = number
        btPhoneTime = time
        mHandler.sendEmptyMessage(BTPHONE_CALL_TIME)
    }

    override fun onUpdatePhoneRecordDownloadStatus(downloadStatus: Int) {
        LogUtils.i(TAG, "onUpdatePhoneRecordDownloadStatus -> new status:$downloadStatus -> miDownloadStatus:$miDownloadStatus")
        if (miDownloadStatus != downloadStatus) {
            miDownloadStatus = downloadStatus
        }
        val msg = mHandler.obtainMessage(BTPHONE_DOWNLOAD_STATUS)
        msg.arg1 = downloadStatus
        mHandler.sendMessage(msg)
        miDownloadStatus = downloadStatus
    }

    override fun onPhoneRecordUpdated() {
        LogUtils.i(TAG, "onPhoneRecordUpdated -> curentStatus:$miCallStatus")
        mHandler.removeMessages(BTPHONE_RECORD_UPDATE)
        if (miCallStatus != 0) {
            mHandler.sendEmptyMessageDelayed(BTPHONE_RECORD_UPDATE, 200L)
        } else {
            mHandler.sendEmptyMessage(BTPHONE_RECORD_UPDATE)
        }
    }

    override fun onUpdateCallStatus(status: Int) {
        LogUtils.i(TAG, "onUpdateCallStatus -> new status:$status -> miCallStatus:$miCallStatus")
        if (miCallStatus != status) {
            miCallStatus = status
        }
        val msg = mHandler.obtainMessage(BTPHONE_CALL_STATUS)
        msg.arg1 = status
        mHandler.sendMessage(msg)
    }

    override fun upWeatherInfo(weatherBean: LauncherWidgetWeatherBean) {
        if (weatherLisenter != null) {
            weatherLisenter!!.onUpWeatherView(weatherBean)
        }
    }

    override fun upWeatherOutSeide(temper: Double) {
        LogUtils.d(TAG, "upWeatherOutSeide() -> temper:$temper")
        mHandler.obtainMessage(OUT_SIDE_TEMPERATURE, java.lang.Double.valueOf(temper)).sendToTarget()
    }

    override fun registAutoCoreReceiver(receiver: BroadcastReceiver, filter: IntentFilter) {
        LogUtils.d(TAG, "registAutoCoreReceiver")
        mContext.registerReceiver(receiver, filter)
    }

    override fun registWeatherReceiver(receiver: BroadcastReceiver, filter: IntentFilter) {
        LogUtils.d(TAG, "registWeatherReceiver")
        mContext.registerReceiver(receiver, filter)
    }

    override fun registWifiStatusReceiver(receiver: BroadcastReceiver, filter: IntentFilter) {
        LogUtils.d(TAG, "registWifiStatusReceiver")
        mContext.registerReceiver(receiver, filter)
    }

    override fun unRegistWifiStatusReceiver(receiver: BroadcastReceiver) {
        LogUtils.d(TAG, "unRegistWifiStatusReceiver")
        try {
            mContext.unregisterReceiver(receiver)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    override fun unRegistWeatherReceiver(receiver: BroadcastReceiver) {
        LogUtils.d(TAG, "unRegistWeatherReceiver")
        try {
            mContext.unregisterReceiver(receiver)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    override fun unRegistAutoCoreReceiver(receiver: BroadcastReceiver) {
        LogUtils.d(TAG, "unRegistAutoCoreReceiver")
        try {
            mContext.unregisterReceiver(receiver)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun onLanguageChanged() {
        mLauncherModel!!.onLanguageChanged()
    }

    fun unReference() {
        mLauncherModel!!.unReference()
    }

    fun getCurrentData() {
        mLauncherModel?.getCurrentData()
    }

    private fun getIntSource(sourceType: String?): Int {
        when (sourceType) {
            LauncherUtils.SOURCE_USB_MUSIC -> miCurrentSource = 0
            LauncherUtils.SOURCE_USB_VIDEO -> miCurrentSource = 1
            LauncherUtils.SOURCE_BT_MUSIC -> miCurrentSource = 2
            LauncherUtils.SOURCE_QQ_MUSIC -> miCurrentSource = 3
            LauncherUtils.SOURCE_KAOLA_FM -> miCurrentSource = 4
            LauncherUtils.SOURCE_RADIO -> miCurrentSource = 5
            LauncherUtils.SOURCE_EMPTY -> miCurrentSource = 6
            LauncherUtils.SOURCE_CARLIFE_MUSIC -> miCurrentSource = 7
            LauncherUtils.SOURCE_MY_MUSIC -> miCurrentSource = 8
            LauncherUtils.SOURCE_MY_VIDEO -> miCurrentSource = 9
            LauncherUtils.SOURCE_VOICE -> miCurrentSource = 10
            else -> {
                LogUtils.d(TAG, "getIntSource() -> Not int source value!")
                miCurrentSource = -1
            }
        }
        return miCurrentSource
    }

    fun callMediaPlay(iTpye: Int) {
        LogUtils.i(TAG, "callMediaPlay() -> iTpye:$iTpye")
        when (iTpye) {
            0 -> UsbMusicProxy.getInstance().show(true)
            1 -> UsbVideoProxy.getInstance().show()
            2 -> BTMusicProxy.getInstance().show()
            3 -> {
                QQMusicProxy.getInstance().show()
            }
            4 -> {
                KaolaProxy.getInstance().show()
            }
            5 -> RadioProxy.getInstance().show()
            7 -> CarLifeProxy.getInstance().showWithChanel(4)
            8 -> UsbMusicProxy.getInstance().showMyMusic(true)
            9 -> UsbVideoProxy.getInstance().showMyVideo()
            else -> {
                if (AutoSettings.getInstance().getAvStatus()) {
                    LogUtils.d(TAG, "callMediaPlay() -> default Set AV ON! source:$iTpye")
                    AutoSettings.getInstance().setAvStatus(false, true)
                } else {
                    LogUtils.d(TAG, "callMediaPlay() -> default! $iTpye")
                }
            }
        }
    }

    fun musicPlayControl(bPlay: Boolean) {
        mbMusicControl = bPlay
        if (mHandler != null) {
            mHandler.removeCallbacks(mRunnableDelayToPlay)
            mHandler.postDelayed(mRunnableDelayToPlay, 200L)
        }
    }

    fun musicPlayOrPause() {
        try {
            val bPlayStatus = miPalyStatus == 0
            LogUtils.d(TAG, "musicPlayOrPause() -> miCurrentSource:$mStrCurrentSource")
            LogUtils.d(TAG, "musicPlayOrPause() -> miPalyStatus:$bPlayStatus")
            when (getIntSource(mStrCurrentSource)) {
                0 -> if (bPlayStatus) {
                    UsbMusicProxy.getInstance().pause()
                } else {
                    UsbMusicProxy.getInstance().play(true)
                }
                1 -> {
                    if (bPlayStatus) {
                        UsbVideoProxy.getInstance().pause()
                    } else {
                        UsbVideoProxy.getInstance().play()
                    }
                    startAudioView(miCurrentSource)
                }
                2 -> if (bPlayStatus) {
                    BTMusicProxy.getInstance().pause()
                } else {
                    BTMusicProxy.getInstance().play()
                }
                3 -> if (bPlayStatus) {
                    QQMusicProxy.getInstance().pause()
                } else {
                    QQMusicProxy.getInstance().play()
                }
                4 -> if (bPlayStatus) {
                    KaolaProxy.getInstance().pause()
                } else {
                    KaolaProxy.getInstance().play()
                }
                7 -> if (bPlayStatus) {
                    CarLifeProxy.getInstance().pause()
                } else {
                    CarLifeProxy.getInstance().play()
                }
                8 -> if (bPlayStatus) {
                    UsbMusicProxy.getInstance().pause()
                } else {
                    UsbMusicProxy.getInstance().playMyMusic(true)
                }
                9 -> {
                    if (bPlayStatus) {
                        UsbVideoProxy.getInstance().pause()
                    } else {
                        UsbVideoProxy.getInstance().playMyVideo()
                    }
                    startAudioView(miCurrentSource)
                }
                else -> {
                    LogUtils.d(TAG, "musicPlayOrPause() -> Set AV on!")
                    AutoSettings.getInstance().setAvStatus(false, true)
                }
            }
        } catch (e: Exception) {
            LogUtils.e(TAG, "musicPlayOrPause() -> Exception Message is " + e.message)
        }
    }

    fun isShowBtDialog(): Boolean {
        if (!BtPhoneProxy.getInstance().getCallState() && !getInstance(mContext)!!.getTmsCallState()) {
            return false
        }
        StartActivityHelper.getInstance(mContext)!!.showCustomBtPhoneDialog()
        LogUtils.i(TAG, "showCustomBtPhoneDialog()!")
        return true
    }

    fun startAudioView(type: Int) {
        LogUtils.i(TAG, "startAudioView type == $type")
        if (type == 7 || !isShowBtDialog()) {
            val intent = Intent()
            intent.flags = 270532608
            when (type) {
                0 -> {
                    intent.setClassName(mContext.resources.getString(R.string.usb_package_name), mContext.resources.getString(R.string.usb_class_name))
                    LauncherUtils.startActivityAsCurrentUser(mContext, intent)
                }
                1 -> {
                    intent.setClassName(mContext.resources.getString(R.string.usb_package_name), mContext.resources.getString(R.string.video_class_name))
                    LauncherUtils.startActivityAsCurrentUser(mContext, intent)
                }
                2 -> {
                    intent.setClassName(mContext.resources.getString(R.string.bt_package_name), mContext.resources.getString(R.string.bt_class_name))
                    LauncherUtils.startActivityAsCurrentUser(mContext, intent)
                }
                3 -> {
                    intent.setClassName("com.hangsheng.qqmusic", "com.hangsheng.qqmusic.ui.activity.QQMusicActivity")
                    val bundle = Bundle()
                    bundle.putInt("intent_from", 0)
                    bundle.putBoolean(LauncherUtils.KEY_MUSIC_CONTROL, true)
                    intent.putExtras(bundle)
                    intent.addFlags(268435456)
                    LauncherUtils.startActivityAsCurrentUser(mContext, intent)
                }
                4 -> {
                    intent.setClassName("com.hangsheng.kaolafm", "com.hangsheng.kaolafm.activity.PlayActivity")
                    LauncherUtils.startActivityAsCurrentUser(mContext, intent)
                }
                5 -> {
                    intent.setClassName(mContext.resources.getString(R.string.radio_package_name), mContext.resources.getString(R.string.radio_class_name))
                    LauncherUtils.startActivityAsCurrentUser(mContext, intent)
                }
                7 -> startCarLifeApp()
                8 -> {
                    intent.setClassName(mContext.resources.getString(R.string.usb_package_name), mContext.resources.getString(R.string.usb_class_name))
                    intent.putExtra(MY_MUSIC_KEY, true)
                    LauncherUtils.startActivityAsCurrentUser(mContext, intent)
                }
                9 -> {
                    val videoStatus = UsbVideoProxy.getInstance().hasMyVideoExist()
                    if (videoStatus == 1) {
                        UsbVideoProxy.getInstance().showMyVideo()
                    } else {
                        LogUtils.d(TAG, "usb 内不存在video 数据")
                    }
                }
                else -> LogUtils.d(TAG, "startAudioView() -> default!")
            }
        }
    }

    private fun startCarLifeApp() {
        val isSatrCarLife = StartActivityHelper.getInstance(mContext)!!.getCanOpenCarLife()
        LogUtils.i(TAG, "isSatrCarLife == $isSatrCarLife")
        if (isSatrCarLife) {
            CarLifeProxy.getInstance().showWithChanel(4)
        } else {
            StartActivityHelper.getInstance(mContext)!!.showCustomCarLifeDialog()
        }
    }

    fun getRadioInfo(): RadioInfo? = mLauncherModel?.getRadioInfo()

    fun registRadioLisenter(lisenter: RadioLisenter) {
        radioLisenter = lisenter
    }

    fun unRegistRadioLisenter() {
        radioLisenter = null
    }

    fun registMusicLisenter(lisenter: MusicLisenter) {
        musicLisenter = lisenter
    }

    fun unRegistMusicLisenter() {
        musicLisenter = null
    }

    fun registPhoneStateLisenter(lisenter: PhoneStateLisenter) {
        if (!phoneStateLisenters.contains(lisenter)) {
            phoneStateLisenters.add(lisenter)
        }
    }

    fun unRegistPhoneStateLisenter(lisenter: PhoneStateLisenter) {
        if (phoneStateLisenters.contains(lisenter)) {
            phoneStateLisenters.remove(lisenter)
        }
    }

    fun registWeatherLisenter(lisenter: WeatherLisenter) {
        weatherLisenter = lisenter
    }

    fun unRegistWeatherLisenter() {
        weatherLisenter = null
    }

    fun registBtPhoneLisenter(lisenter: BtPhoneLisenter) {
        btPhoneLisenter = lisenter
    }

    fun unBtPhoneLisenter() {
        btPhoneLisenter = null
    }

    fun registerAutoCoreListener(listener: AutoCoreListener) {
        autoCoreListener = listener
    }

    fun registerSourceChangedListener(listener: SourceChangedListener) {
        LogUtils.d(TAG, "registerSourceChangedListener(" + listener.hashCode() + ")!")
        if (!mListSourceChangedListeners.contains(listener)) {
            mListSourceChangedListeners.add(listener)
            listener.onSourceChanged(mStrCurrentSource)
        }
    }

    fun unregisterSourceChangedListener(listener: SourceChangedListener) {
        LogUtils.d(TAG, "unregisterSourceChangedListener(...) -> mListSourceChangedListeners.size():" + mListSourceChangedListeners.size)
        mListSourceChangedListeners.remove(listener)
    }

    interface AutoCoreListener {
        fun onRestart()
    }

    interface BtPhoneLisenter {
        fun onPhoneRecordUpdated()

        fun onUpBtPhoneView(launcherWidgetBtPhoneBean: LauncherWidgetBtPhoneBean)

        fun onUpdateBtConnectStatus(i: Int)

        fun onUpdateCallInfo(launcherWidgetBtPhoneBean: LauncherWidgetBtPhoneBean)

        fun onUpdateCallStatus(i: Int)

        fun onUpdateCallTime(str: String?, str2: String?)

        fun onUpdatePhoneRecordDownloadStatus(i: Int)
    }

    interface MusicLisenter {
        fun onAvStatus(z: Boolean)

        fun onPlayStateChanged(i: Int)

        fun onSourceChange(str: String?)

        fun onTrackProgress(j: Long, j2: Long)

        fun onUpMusicInfo(musicInfo: MusicInfo?)
    }

    interface PhoneStateLisenter {
        fun onPhoneStateChanged(z: Boolean)
    }

    interface RadioLisenter {
        fun onUpRadioView(radioInfo: RadioInfo?)
    }

    interface SourceChangedListener {
        fun onSourceChanged(str: String?)
    }

    interface WeatherLisenter {
        fun onUpWeatherOutSide(d: Double)

        fun onUpWeatherView(launcherWidgetWeatherBean: LauncherWidgetWeatherBean)
    }

    companion object {
        const val ENABLE_REMOTE_PLAY_MUSIC = true

        private const val AUTOCORE_RESTART = 18
        private const val AV_STATUS = 17
        private const val BTPHONE = 1
        private const val BTPHONE_BT_CONNECT_STATUS = 10
        private const val BTPHONE_CALL_INFO = 11
        private const val BTPHONE_CALL_STATUS = 14
        private const val BTPHONE_CALL_TIME = 12
        private const val BTPHONE_DOWNLOAD_STATUS = 13
        private const val BTPHONE_RECORD_UPDATE = 15
        private const val CARLIFE_LINK_STATE = 6
        private const val HASE_VIDEO_STATUS = 1
        private const val MUSIC_INFO = 4
        private const val MUSIC_PLAY_STATUS = 2
        private const val MUSIC_PROGRESS = 3
        private const val MY_MUSIC_KEY = "isMyMusic"
        private const val OUT_SIDE_TEMPERATURE = 16
        private const val RADIO = 100
        private const val RADIO_GET = 10086
        private const val SOURCE_CHANGE = 5
        private const val TAG = "LauncherPresenter"

        var curTimePre: Long = -1
        var curTotalPre: Long = -1
        private var mLauncherPresenter: LauncherPresenter? = null

        @JvmStatic
        fun getInstance(context: Context?): LauncherPresenter? {
            if (mLauncherPresenter == null && context != null) {
                synchronized(LauncherPresenter::class.java) {
                    if (mLauncherPresenter == null) {
                        mLauncherPresenter = LauncherPresenter(context)
                    }
                }
            }
            return mLauncherPresenter
        }
    }
}
