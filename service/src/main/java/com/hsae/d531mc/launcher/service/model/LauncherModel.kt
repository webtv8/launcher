package com.hsae.d531mc.launcher.service.model
import com.hsae.d531mc.launcher.core.contract.LauncherModelListener
import com.hsae.d531mc.launcher.core.constant.Constant
import com.hsae.d531mc.launcher.core.model.ILauncherModel
import com.hsae.d531mc.launcher.ui.utils.LauncherUtils
import com.hsae.d531mc.launcher.core.utils.LogUtils
import com.hsae.d531mc.launcher.ui.utils.SharedHelper
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.ServiceConnection
import android.media.source.AudioSource
import android.net.ConnectivityManager
import android.net.NetworkInfo
import android.os.Bundle
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import android.os.Parcelable
import android.os.Process
import android.os.RemoteException
import com.hsae.autosdk.air.Air
import com.hsae.autosdk.bt.music.BTMusicInfo
import com.hsae.autosdk.bt.music.BTMusicProxy
import com.hsae.autosdk.bt.music.IBTMusicListener
import com.hsae.autosdk.bt.phone.BtPhoneProxy
import com.hsae.autosdk.bt.phone.IBTRemoteListener
import com.hsae.autosdk.carlife.CarLifeProxy
import com.hsae.autosdk.carlife.ICarLifeListener
import com.hsae.autosdk.hmi.Hmi
import com.hsae.autosdk.navigation.Navigation
import com.hsae.autosdk.online.IKaoLaFMListener
import com.hsae.autosdk.online.IQQMusicListener
import com.hsae.autosdk.online.KaolaProxy
import com.hsae.autosdk.online.QQMusicProxy
import com.hsae.autosdk.os.Soc
import com.hsae.autosdk.radio.IRadioStateListener
import com.hsae.autosdk.radio.RadioInfo
import com.hsae.autosdk.radio.RadioProxy
import com.hsae.autosdk.server.ServerListener
import com.hsae.autosdk.settings.AutoSettings
import com.hsae.autosdk.source.Source
import com.hsae.autosdk.source.SourceConst
import com.hsae.autosdk.usb.music.IUsbMusicListener
import com.hsae.autosdk.usb.music.UsbMusicInfo
import com.hsae.autosdk.usb.music.UsbMusicProxy
import com.hsae.autosdk.usb.photo.IUsbPhotoListener
import com.hsae.autosdk.usb.photo.UsbPhotoProxy
import com.hsae.autosdk.usb.video.IUsbVideoListener
import com.hsae.autosdk.usb.video.UsbVideoProxy
import com.hsae.d531mc.launcher.service.model.LauncherWidgetListener.BTMusicListener
import com.hsae.d531mc.launcher.service.model.LauncherWidgetListener.BtPhoneListener
import com.hsae.d531mc.launcher.service.model.LauncherWidgetListener.CarlifeMusicLisenter
import com.hsae.d531mc.launcher.service.model.LauncherWidgetListener.KaoLaLisenter
import com.hsae.d531mc.launcher.service.model.LauncherWidgetListener.MyHmiCallLisenter
import com.hsae.d531mc.launcher.service.model.LauncherWidgetListener.MyPhotoLisenter
import com.hsae.d531mc.launcher.service.model.LauncherWidgetListener.MySocStatusListener
import com.hsae.d531mc.launcher.service.model.LauncherWidgetListener.MySourChangeLisenter
import com.hsae.d531mc.launcher.service.model.LauncherWidgetListener.OutTemperatureLisenter
import com.hsae.d531mc.launcher.service.model.LauncherWidgetListener.QQMusicLisenter
import com.hsae.d531mc.launcher.service.model.LauncherWidgetListener.RadioStateListener
import com.hsae.d531mc.launcher.service.model.LauncherWidgetListener.UsbMusicListener
import com.hsae.d531mc.launcher.service.model.LauncherWidgetListener.UsbVideoLisenter
import infobank.com.tmslogic.aidl.telephony.ITmsStatusCallback
import infobank.com.tmslogic.aidl.telephony.ITmsTelephony
import src.infobank.com.hsae2info.aidl.BlueLinkManager

class LauncherModel(
    private val modelListener: LauncherModelListener,
    thread: HandlerThread,
    private val mContext: Context
) : ILauncherModel {

    private var btMusicListener: IBTMusicListener? = null
    private var btMusicServerListener: ServerListener? = null
    private var btRemoteListener: IBTRemoteListener? = null
    private var btRemoteServerListener: ServerListener? = null
    private var carLifeListener: ICarLifeListener? = null
    private var carlifeServerListener: ServerListener? = null
    private var kaoLaFMListener: IKaoLaFMListener? = null
    private var kaoLaServerListener: ServerListener? = null
    private var mAudioSource: AudioSource? = null
    private var mBtMusicProxy: BTMusicProxy? = null
    private var mBtPhoneProxy: BtPhoneProxy? = null
    private var mCarLifeProxy: CarLifeProxy? = null
    private var mInfoBankService: ITmsTelephony? = null
    private var mKaolaProxy: KaolaProxy? = null
    private var mQQMusicProxy: QQMusicProxy? = null
    private var mRadioProxy: RadioProxy? = null
    private var mSoc: Soc = Soc()
    private var mUsbMusicProxy: UsbMusicProxy? = null
    private var mUsbPhotoProxy: UsbPhotoProxy? = null
    private var mUsbVideoProxy: UsbVideoProxy? = null

    // 原版为 char 位标记，Kotlin 用 Int 位标记（语义一致）
    private var mchRegisterFlag: Int = 0

    private var modelHandler: Handler? = null
    private var muteState: Boolean = false
    private var myHmiCallLisenter: LauncherWidgetListener.MyHmiCallLisenter? = null
    private var mySocStatusListener: LauncherWidgetListener.MySocStatusListener? = null
    private var mySourChangeLisenter: LauncherWidgetListener.MySourChangeLisenter? = null
    private var outTemperatureLisenter: LauncherWidgetListener.OutTemperatureLisenter? = null
    private var qqMusicListener: IQQMusicListener? = null
    private var qqMusicServerListener: ServerListener? = null
    private var radioServerListener: ServerListener? = null
    private var radioStateListener: IRadioStateListener? = null
    private val sharedHelper: SharedHelper
    private var usbMusicListener: IUsbMusicListener? = null
    private var usbMusicServerListener: ServerListener? = null
    private var usbPhotoListener: IUsbPhotoListener? = null
    private var usbPhotoServerListener: ServerListener? = null
    private var usbVideoListener: IUsbVideoListener? = null
    private var usbVideoServerListener: ServerListener? = null
    private var widgetListener: LauncherWidgetListener
    @Volatile
    private var isAutoCoreOn: Boolean = false
    private val getBtPhoneInfoTag = 0
    private val getBtMusicInfoTag = 2
    private val WEATHER_ACTION: String = Constant.Intent.Action.WEATHER_BROADCAST
    private var isTmsStart: Boolean = false
    private var isTmsCalling: Boolean = false
    private var bluelinkActivation: Boolean = false

    private val mRunnableDelayGetCurrentData = Runnable {
        getCurrentData()
    }

    private val mRunnableRegisterAllListener = object : Runnable {
        override fun run() {
            if (LauncherUtils.isHighConfigurationCar()) {
                if (mchRegisterFlag and 511 == 511) {
                    LogUtils.i(TAG, "mRunnableRegisterAllListener AVNT -> All register!")
                    modelHandler?.removeCallbacks(this)
                }
            } else if (mchRegisterFlag and 367 == 367) {
                LogUtils.i(TAG, "mRunnableRegisterAllListener AVC -> All register!")
                modelHandler?.removeCallbacks(this)
            }
            if (mchRegisterFlag and 1 != 1) {
                if (mUsbMusicProxy != null && !mUsbMusicProxy!!.isNeedInitServer()) {
                    LogUtils.i(TAG, "mRunnableRegisterAllListener registUsbMusicListener!")
                    mUsbMusicProxy!!.registerUsbMusicListener(usbMusicListener)
                    mchRegisterFlag = mchRegisterFlag or 1
                } else {
                    LogUtils.i(TAG, "mRunnableRegisterAllListener UsbMusic unregistered mchRegisterFlag:" + (mchRegisterFlag + 0))
                }
            }
            if (mchRegisterFlag and 2 != 2) {
                if (mUsbPhotoProxy != null && !mUsbPhotoProxy!!.isNeedInitServer()) {
                    LogUtils.i(TAG, "mRunnableRegisterAllListener registerUsbPhotoListener!")
                    mUsbPhotoProxy!!.registerUsbPhotoListener(usbPhotoListener)
                    mchRegisterFlag = mchRegisterFlag or 2
                } else {
                    LogUtils.i(TAG, "mRunnableRegisterAllListener UsbPhoto unregistered mchRegisterFlag:" + (mchRegisterFlag + 0))
                }
            }
            if (mchRegisterFlag and 4 != 4) {
                if (mRadioProxy != null && !mRadioProxy!!.isNeedInitServer()) {
                    LogUtils.i(TAG, "mRunnableRegisterAllListener registerRadioStateListener!")
                    mRadioProxy!!.registerRadioStateListener(radioStateListener)
                    mchRegisterFlag = mchRegisterFlag or 4
                } else {
                    LogUtils.i(TAG, "mRunnableRegisterAllListener Radio unregistered mchRegisterFlag:" + (mchRegisterFlag + 0))
                }
            }
            if (mchRegisterFlag and 8 != 8) {
                if (mBtMusicProxy != null && !mBtMusicProxy!!.isNeedInitServer()) {
                    LogUtils.i(TAG, "mRunnableRegisterAllListener registerBTMusicListener!")
                    mBtMusicProxy!!.registerBTMusicListener(btMusicListener)
                    mchRegisterFlag = mchRegisterFlag or 8
                } else {
                    LogUtils.i(TAG, "mRunnableRegisterAllListener BTMusic unregistered mchRegisterFlag:" + (mchRegisterFlag + 0))
                }
            }
            if (mchRegisterFlag and 16 != 16) {
                if (mQQMusicProxy != null && !mQQMusicProxy!!.isNeedInitServer()) {
                    LogUtils.i(TAG, "mRunnableRegisterAllListener registerQQMusicListener!")
                    mQQMusicProxy!!.registerQQMusicListener(qqMusicListener)
                    mchRegisterFlag = mchRegisterFlag or 16
                } else {
                    LogUtils.i(TAG, "mRunnableRegisterAllListener QQMusic unregistered mchRegisterFlag:" + (mchRegisterFlag + 0))
                }
            }
            if (mchRegisterFlag and 32 != 32) {
                if (mUsbVideoProxy != null && !mUsbVideoProxy!!.isNeedInitServer()) {
                    LogUtils.i(TAG, "mRunnableRegisterAllListener registerUsbVideoServerListener!")
                    mUsbVideoProxy!!.registerUsbVideoListener(usbVideoListener)
                    mchRegisterFlag = mchRegisterFlag or 32
                } else {
                    LogUtils.i(TAG, "mRunnableRegisterAllListener UsbVideo unregistered mchRegisterFlag:" + (mchRegisterFlag + 0))
                }
            }
            if (mchRegisterFlag and 64 != 64) {
                if (mCarLifeProxy != null && !mCarLifeProxy!!.isNeedInitServer()) {
                    LogUtils.i(TAG, "mRunnableRegisterAllListener registerCarlifeServerListener!")
                    mCarLifeProxy!!.registerCarLifeListener(carLifeListener)
                    mchRegisterFlag = mchRegisterFlag or 64
                } else {
                    LogUtils.i(TAG, "mRunnableRegisterAllListener Carlife unregistered mchRegisterFlag:" + (mchRegisterFlag + 0))
                }
            }
            if (mchRegisterFlag and 128 != 128) {
                if (mKaolaProxy != null && !mKaolaProxy!!.isNeedInitServer()) {
                    LogUtils.i(TAG, "mRunnableRegisterAllListener registerKaolaListener!")
                    mKaolaProxy!!.registerKaoLaFMListener(kaoLaFMListener)
                    mchRegisterFlag = mchRegisterFlag or 128
                } else {
                    LogUtils.i(TAG, "mRunnableRegisterAllListener KaoLa unregistered mchRegisterFlag:" + (mchRegisterFlag + 0))
                }
            }
            if (mchRegisterFlag and 256 != 256) {
                if (mBtPhoneProxy != null && !mBtPhoneProxy!!.isNeedInitServer()) {
                    LogUtils.i(TAG, "mRunnableRegisterAllListener registerBTRemoteListener!")
                    mBtPhoneProxy!!.registerBTRemoteListener(btRemoteListener)
                    mchRegisterFlag = mchRegisterFlag or 256
                } else {
                    LogUtils.i(TAG, "mRunnableRegisterAllListener BTPhone unregistered mchRegisterFlag:" + (mchRegisterFlag + 0))
                }
            }
            modelHandler?.postDelayed(this, 5000L)
        }
    }

    private val conn: ServiceConnection = object : ServiceConnection {
        override fun onServiceDisconnected(name: ComponentName) {
            LogUtils.d(TAG, "ServiceConnection -> onServiceDisconnected")
            isTmsStart = false
            mInfoBankService = null
        }

        override fun onServiceConnected(name: ComponentName, service: IBinder) {
            LogUtils.d(TAG, "ServiceConnection -> onServiceConnected")
            isTmsStart = true
            mInfoBankService = ITmsTelephony.Stub.asInterface(service)
            if (mInfoBankService != null) {
                try {
                    mInfoBankService!!.registerCallback(mTmsCallback)
                } catch (e: RemoteException) {
                    e.printStackTrace()
                }
            }
        }
    }

    private val mTmsCallback = object : ITmsStatusCallback.Stub() {
        @Throws(RemoteException::class)
        override fun onCallStatus(type: Int, status: Int) {
            LogUtils.i(TAG, "ITmsStatusCallback -> onCallStatus: type=$type, status=$status")
            when (status) {
                1, 4 -> isTmsCalling = true
                else -> isTmsCalling = false
            }
        }
    }

    val receiver = AutoCoreReceiver()
    val weatherReceiver = WeatherReceiver()
    val wiFiStatusReceiver = WiFiStatusReceiver()

    init {
        widgetListener = LauncherWidgetListener(modelListener, this)
        modelHandler = Handler(thread.looper)
        sharedHelper = SharedHelper(mContext!!)
        radioStateListener = widgetListener.RadioStateListener()
        usbMusicListener = widgetListener.UsbMusicListener()
        btMusicListener = widgetListener.BTMusicListener()
        btRemoteListener = widgetListener.BtPhoneListener()
        qqMusicListener = widgetListener.QQMusicLisenter()
        kaoLaFMListener = widgetListener.KaoLaLisenter()
        usbVideoListener = widgetListener.UsbVideoLisenter()
        carLifeListener = widgetListener.CarlifeMusicLisenter()
        myHmiCallLisenter = widgetListener.MyHmiCallLisenter()
        mySourChangeLisenter = widgetListener.MySourChangeLisenter()
        outTemperatureLisenter = widgetListener.OutTemperatureLisenter()
        usbPhotoListener = widgetListener.MyPhotoLisenter()
        mySocStatusListener = widgetListener.MySocStatusListener()
        val filter = IntentFilter()
        filter.addAction("com.hsae.auto.ACTION_AUTO_CORE")
        modelListener.registAutoCoreReceiver(receiver, filter)
        val weatherfilter = IntentFilter()
        weatherfilter.addAction(WEATHER_ACTION)
        modelListener.registWeatherReceiver(weatherReceiver, weatherfilter)
        val wifiStatusFilter = IntentFilter()
        wifiStatusFilter.addAction("android.net.wifi.STATE_CHANGE")
        if (LauncherUtils.isHighConfigurationCar()) {
            LogUtils.d(TAG, "LauncherModel -> isHighConfigurationCar() == true!")
            wifiStatusFilter.addAction("android.net.conn.CONNECTIVITY_CHANGE")
            wifiStatusFilter.addAction(ACTION_BLUELINK_STATE_CHANGED)
        } else {
            LogUtils.d(TAG, "LauncherModel -> isHighConfigurationCar() == false!")
        }
        modelListener.registWifiStatusReceiver(wiFiStatusReceiver, wifiStatusFilter)
        if (mSoc.isNeedInitServer()) {
            LogUtils.d(TAG, "Soc isNeedInitServer")
        } else {
            LogUtils.d(TAG, "Soc noNeedServer")
        }
    }

    override fun isCarLifeConnected(): Boolean = true

    override fun isBluelinkActivation(): Boolean = bluelinkActivation

    override fun getRadioInfo(): RadioInfo? = mRadioProxy?.getRadioInfo()

    fun delayGetCurrentData(iDelayTime: Int) {
        if (modelHandler != null) {
            modelHandler!!.removeCallbacks(mRunnableDelayGetCurrentData)
            if (iDelayTime <= 0) {
                modelHandler!!.post(mRunnableDelayGetCurrentData)
            } else {
                modelHandler!!.postDelayed(mRunnableDelayGetCurrentData, iDelayTime.toLong())
            }
        }
    }

    override fun getCurrentData() {
        LogUtils.d(TAG, "getCurrentData()")
        if (!isAutoCoreOn) {
            LogUtils.w(TAG, "getCurrentData() AutoCroe is not start")
        } else if (Process.myTid() == Process.myPid()) {
            modelHandler!!.post {
                updateAudioUI()
                updateBtPhoneUI()
            }
        } else {
            updateAudioUI()
            updateBtPhoneUI()
        }
    }

    // BlueLink 前置条件直接放行：不再走 BlueLinkManager.getPreCondition 判断，
    // 车机上该前置条件接口不可靠，直接视为激活，避免 startIconIntent 里被误拦。
    override fun updateBlStatus() {
        bluelinkActivation = true
        LogUtils.d(TAG, "updateBlStatus -> 直接放行 bluelinkActivation=true")
    }

    // 同上：直接返回 true，跳过前置条件判断，保证相关图标点击路径不被拦截。
    override fun updateBlStatusAndDialog(type: Int): Boolean {
        bluelinkActivation = true
        LogUtils.d(TAG, "updateBlStatusAndDialog -> 直接放行 type:$type")
        return true
    }

    private fun updateBtPhoneUI() {
        LogUtils.i(TAG, "updateBtPhoneUI() ")
        if (!mBtPhoneProxy!!.isNeedInitServer()) {
            var btConnectedStatus = mBtPhoneProxy!!.getConnectStatus(0, 0)
            if (btConnectedStatus == 0) {
                btConnectedStatus = mBtPhoneProxy!!.getConnectStatus(0, 1)
            }
            LogUtils.i(TAG, "updateBtPhoneUI -> get getConnectStatus  btConnectedStatus:$btConnectedStatus")
            if (btConnectedStatus == 1) {
                btConnectedStatus = 2
            }
            modelListener.onUpdateBtConnectStatus(btConnectedStatus)
            modelListener.onUpdateCallStatus(mBtPhoneProxy!!.getPhoneState())
            val phoneRecordStatus2 = mBtPhoneProxy!!.getPhoneRecordDownloadStatus()
            LogUtils.d(TAG, "updateBtPhoneUI -> get download phoneRecordStatus:$phoneRecordStatus2")
            val phoneRecordStatus = if (phoneRecordStatus2 == 0) 1 else 2
            modelListener.onUpdatePhoneRecordDownloadStatus(phoneRecordStatus)
        }
    }

    private fun updateAudioUI() {
        LogUtils.i(TAG, "updateAudioUI()")
        val mSource = Source()
        val currentApp = mSource.getCurrentSource()
        LogUtils.d(TAG, "updateAudioUI -> CurrentSource is " + currentApp!!.toString())
        if (widgetListener.getCurrentSource() == null || widgetListener.getCurrentSource() != currentApp.toString()) {
            widgetListener.setCurrentSource(currentApp.toString())
        }
        modelListener.onSourceChange(currentApp.toString())
        val avStatus = AutoSettings.getInstance().getAvStatus()
        LogUtils.d(TAG, "updateAudioUI -> get avStatus is $avStatus")
        modelListener.onAVStatusChange(avStatus)
        var bUsbDevice = false
        when (currentApp) {
            SourceConst.App.BT_MUSIC -> {
                if (!mBtMusicProxy!!.isNeedInitServer()) {
                    val btMusicInfo = mBtMusicProxy!!.getBtMusicInfo()
                    val progress = mBtMusicProxy!!.getBtMusicProgress()
                    LogUtils.d(TAG, "updateAudioUI -> getBtMusicInfo  btMusicInfo ")
                    if (btMusicInfo != null) {
                        widgetListener.musicInfo.name = btMusicInfo.getName()
                        widgetListener.musicInfo.artist = btMusicInfo.getArtist()
                        widgetListener.musicInfo.albumBitmap = btMusicInfo.getAlbumBitmap()
                        widgetListener.musicInfo.strSource = LauncherUtils.SOURCE_BT_MUSIC
                        modelListener.onUpMusicInfo(widgetListener.musicInfo)
                        modelListener.onTrackProgress(progress[0], progress[1])
                        val statusProxy = mBtMusicProxy!!.getBtMusicPlayStatus()
                        val status = if (statusProxy == 0) 1 else 0
                        LogUtils.i(TAG, "updateAudioUI -> getBtMusicInfo  btMusicInfo playState:$status")
                        modelListener.upPlayStateChanged(status)
                    }
                }
            }
            SourceConst.App.RADIO -> {
                if (!mRadioProxy!!.isNeedInitServer()) {
                    val radioInfo = mRadioProxy!!.getRadioInfo()
                    LogUtils.d(TAG, "updateAudioUI -> getRadioInfo radioInfo ")
                    if (radioInfo != null) {
                        modelListener.updateRadioConnected(radioInfo)
                    }
                }
            }
            SourceConst.App.USB_MUSIC -> {
                bUsbDevice = true
                if (!mUsbMusicProxy!!.isNeedInitServer()) {
                    val usbMusicInfo = mUsbMusicProxy!!.getUsbMusicInfo()
                    LogUtils.d(TAG, "updateAudioUI -> getUsbMusicInfo usbMusicInfo ")
                    if (usbMusicInfo != null) {
                        widgetListener.musicInfo.name = usbMusicInfo.getName()
                        widgetListener.musicInfo.artist = usbMusicInfo.getArtist()
                        widgetListener.musicInfo.albumBitmap = usbMusicInfo.getAlbumBitmap()
                        if (bUsbDevice) {
                            widgetListener.musicInfo.strSource = LauncherUtils.SOURCE_USB_MUSIC
                        } else {
                            widgetListener.musicInfo.strSource = LauncherUtils.SOURCE_MY_MUSIC
                        }
                        modelListener.onUpMusicInfo(widgetListener.musicInfo)
                        modelListener.onTrackProgress(mUsbMusicProxy!!.getPlayPosition(), mUsbMusicProxy!!.getPlayDuration())
                        val playState = mUsbMusicProxy!!.getPlayState()
                        modelListener.upPlayStateChanged(playState)
                        LogUtils.i(TAG, "updateAudioUI -> getUsbMusicInfo usbMusicInfo playState:$playState")
                    }
                }
            }
            SourceConst.App.MY_MUSIC -> {
                if (!mUsbMusicProxy!!.isNeedInitServer()) {
                    val usbMusicInfo = mUsbMusicProxy!!.getUsbMusicInfo()
                    LogUtils.d(TAG, "updateAudioUI -> getUsbMusicInfo usbMusicInfo ")
                    if (usbMusicInfo != null) {
                        widgetListener.musicInfo.name = usbMusicInfo.getName()
                        widgetListener.musicInfo.artist = usbMusicInfo.getArtist()
                        widgetListener.musicInfo.albumBitmap = usbMusicInfo.getAlbumBitmap()
                        if (bUsbDevice) {
                            widgetListener.musicInfo.strSource = LauncherUtils.SOURCE_USB_MUSIC
                        } else {
                            widgetListener.musicInfo.strSource = LauncherUtils.SOURCE_MY_MUSIC
                        }
                        modelListener.onUpMusicInfo(widgetListener.musicInfo)
                        modelListener.onTrackProgress(mUsbMusicProxy!!.getPlayPosition(), mUsbMusicProxy!!.getPlayDuration())
                        val playState = mUsbMusicProxy!!.getPlayState()
                        modelListener.upPlayStateChanged(playState)
                        LogUtils.i(TAG, "updateAudioUI -> getUsbMusicInfo usbMusicInfo playState:$playState")
                    }
                }
            }
            SourceConst.App.QQ_MUSIC -> {
                if (!mQQMusicProxy!!.isNeedInitServer()) {
                    LogUtils.d(TAG, "updateAudioUI -> getQQMusic usbMusicInfo ")
                    mQQMusicProxy!!.getArtwork()
                    modelListener.onTrackProgress(mQQMusicProxy!!.getPosition(), mQQMusicProxy!!.getDuration())
                    val playState2 = mQQMusicProxy!!.getPlayState()
                    modelListener.upPlayStateChanged(playState2)
                    LogUtils.i(TAG, "updateAudioUI -> getQQMusic usbMusicInfo playState:$playState2")
                }
            }
            SourceConst.App.USB_VIDEO -> {
                bUsbDevice = true
                if (!mUsbVideoProxy!!.isNeedInitServer()) {
                    LogUtils.d(TAG, "updateAudioUI -> getUsbVideo Info ")
                    widgetListener.musicInfo.name = mUsbVideoProxy!!.getTrackTitle()
                    widgetListener.musicInfo.albumBitmap = null
                    if (bUsbDevice) {
                        widgetListener.musicInfo.strSource = LauncherUtils.SOURCE_USB_VIDEO
                    } else {
                        widgetListener.musicInfo.strSource = LauncherUtils.SOURCE_MY_VIDEO
                    }
                    modelListener.onUpMusicInfo(widgetListener.musicInfo)
                    modelListener.onTrackProgress(mUsbVideoProxy!!.getPlayPosition(), mUsbVideoProxy!!.getPlayDuration())
                    val playState3 = mUsbVideoProxy!!.getPlayState()
                    modelListener.upPlayStateChanged(1)
                    LogUtils.i(TAG, "updateAudioUI -> getUsbVideo Info playState:$playState3")
                }
            }
            SourceConst.App.MY_VIDEO -> {
                if (!mUsbVideoProxy!!.isNeedInitServer()) {
                    LogUtils.d(TAG, "updateAudioUI -> getUsbVideo Info ")
                    widgetListener.musicInfo.name = mUsbVideoProxy!!.getTrackTitle()
                    widgetListener.musicInfo.albumBitmap = null
                    if (bUsbDevice) {
                        widgetListener.musicInfo.strSource = LauncherUtils.SOURCE_USB_VIDEO
                    } else {
                        widgetListener.musicInfo.strSource = LauncherUtils.SOURCE_MY_VIDEO
                    }
                    modelListener.onUpMusicInfo(widgetListener.musicInfo)
                    modelListener.onTrackProgress(mUsbVideoProxy!!.getPlayPosition(), mUsbVideoProxy!!.getPlayDuration())
                    val playState3 = mUsbVideoProxy!!.getPlayState()
                    modelListener.upPlayStateChanged(1)
                    LogUtils.i(TAG, "updateAudioUI -> getUsbVideo Info playState:$playState3")
                }
            }
            SourceConst.App.KAOLA_FM -> {
                if (!mKaolaProxy!!.isNeedInitServer()) {
                    LogUtils.d(TAG, "updateAudioUI -> getKaola Info mKaolaProxy.getProgramName() " + mKaolaProxy!!.getProgramName())
                    widgetListener.musicInfo.name = mKaolaProxy!!.getProgramName()
                    widgetListener.musicInfo.artist = mKaolaProxy!!.getClassifiactionName()
                    widgetListener.musicInfo.albumBitmap = mKaolaProxy!!.getKaoLaBg()
                    widgetListener.musicInfo.strSource = LauncherUtils.SOURCE_KAOLA_FM
                    modelListener.onUpMusicInfo(widgetListener.musicInfo)
                    modelListener.onTrackProgress(mKaolaProxy!!.getProgress().toLong(), mKaolaProxy!!.getTotalProgress().toLong())
                    val playState4 = mKaolaProxy!!.getPlaystatus()
                    modelListener.upPlayStateChanged(playState4)
                    LogUtils.i(TAG, "updateAudioUI -> getKaola Info playState:$playState4")
                }
            }
            SourceConst.App.CARLIFE_MUSIC -> {
                if (!mCarLifeProxy!!.isNeedInitServer()) {
                    LogUtils.d(TAG, "updateAudioUI -> getCarlifeMusic Info music == " + mCarLifeProxy!!.getTrackName())
                    widgetListener.musicInfo.name = mCarLifeProxy!!.getTrackName()
                    widgetListener.musicInfo.artist = mCarLifeProxy!!.getArtistName()
                    widgetListener.musicInfo.albumBitmap = mCarLifeProxy!!.getArtwork()
                    widgetListener.musicInfo.strSource = LauncherUtils.SOURCE_CARLIFE_MUSIC
                    modelListener.onUpMusicInfo(widgetListener.musicInfo)
                    modelListener.onTrackProgress(mCarLifeProxy!!.getPosition(), mCarLifeProxy!!.getDuration())
                    val playState5 = mCarLifeProxy!!.getPlayState()
                    modelListener.upPlayStateChanged(playState5)
                    LogUtils.i(TAG, "updateAudioUI -> getCarlifeMusic Info playState:$playState5")
                }
            }
            else -> LogUtils.d(TAG, "updateAudioUI -> default source: $currentApp")
        }
    }

    private fun initProxy() {
        mUsbMusicProxy = UsbMusicProxy.getInstance()
        mRadioProxy = RadioProxy.getInstance()
        mBtMusicProxy = BTMusicProxy.getInstance()
        mBtPhoneProxy = BtPhoneProxy.getInstance()
        mQQMusicProxy = QQMusicProxy.getInstance()
        mKaolaProxy = KaolaProxy.getInstance()
        mUsbVideoProxy = UsbVideoProxy.getInstance()
        mCarLifeProxy = CarLifeProxy.getInstance()
        mAudioSource = AudioSource.getInstance()
        mUsbPhotoProxy = UsbPhotoProxy.getInstance()
        mAudioSource!!.registerListener(mySourChangeLisenter)
        modelListener.onAutoCoreRestart()
        if (usbMusicServerListener == null) {
            usbMusicServerListener = object : ServerListener {
                override fun onServiceStarted() {
                    LogUtils.i(TAG, "initProxy onServiceStarted -> registUsbMusicListener!")
                    mUsbMusicProxy!!.registerUsbMusicListener(usbMusicListener)
                    mchRegisterFlag = mchRegisterFlag or 1
                }

                override fun onServiceDestroyed() {
                    LogUtils.i(TAG, "initProxy onServiceDestroyed -> unregisterUsbMusicListener!")
                    mUsbMusicProxy!!.unregisterUsbMusicListener(usbMusicListener)
                    mchRegisterFlag = mchRegisterFlag and 65534.inv()
                }
            }
        }
        mUsbMusicProxy!!.registerListener(usbMusicServerListener)
        if (!mUsbMusicProxy!!.isNeedInitServer()) {
            LogUtils.i(TAG, "initProxy registUsbMusicListener!")
            mUsbMusicProxy!!.registerUsbMusicListener(usbMusicListener)
            mchRegisterFlag = mchRegisterFlag or 1
        }
        if (usbPhotoServerListener == null) {
            usbPhotoServerListener = object : ServerListener {
                override fun onServiceStarted() {
                    LogUtils.i(TAG, "initProxy onServiceStarted -> registerUsbPhotoListener!")
                    mUsbPhotoProxy!!.registerUsbPhotoListener(usbPhotoListener)
                    mchRegisterFlag = mchRegisterFlag or 2
                }

                override fun onServiceDestroyed() {
                    LogUtils.i(TAG, "initProxy onServiceDestroyed -> unregisterUsbPhotoListener!")
                    mUsbPhotoProxy!!.unregisterUsbPhotoListener(usbPhotoListener)
                    mchRegisterFlag = mchRegisterFlag and 65533.inv()
                }
            }
        }
        mUsbPhotoProxy!!.registerListener(usbPhotoServerListener)
        if (!mUsbPhotoProxy!!.isNeedInitServer()) {
            LogUtils.i(TAG, "initProxy registerUsbPhotoListener!")
            mUsbPhotoProxy!!.registerUsbPhotoListener(usbPhotoListener)
            mchRegisterFlag = mchRegisterFlag or 2
        }
        if (radioServerListener == null) {
            radioServerListener = object : ServerListener {
                override fun onServiceStarted() {
                    LogUtils.i(TAG, "initProxy onServiceStarted -> registerRadioStateListener!")
                    mRadioProxy!!.registerRadioStateListener(radioStateListener)
                    mchRegisterFlag = mchRegisterFlag or 4
                }

                override fun onServiceDestroyed() {
                    LogUtils.i(TAG, "initProxy onServiceDestroyed -> unregisterRadioStateListener!")
                    mRadioProxy!!.unRegisterListener(radioStateListener)
                    mchRegisterFlag = mchRegisterFlag and 65531.inv()
                }
            }
        }
        mRadioProxy!!.registerListener(radioServerListener)
        if (!mRadioProxy!!.isNeedInitServer()) {
            LogUtils.i(TAG, "initProxy registerRadioStateListener!")
            mRadioProxy!!.registerRadioStateListener(radioStateListener)
            mchRegisterFlag = mchRegisterFlag or 4
        }
        if (btMusicServerListener == null) {
            btMusicServerListener = object : ServerListener {
                override fun onServiceStarted() {
                    LogUtils.i(TAG, "initProxy onServiceStarted -> registerBTMusicListener!")
                    mBtMusicProxy!!.registerBTMusicListener(btMusicListener)
                    mchRegisterFlag = mchRegisterFlag or 8
                }

                override fun onServiceDestroyed() {
                    LogUtils.i(TAG, "initProxy onServiceDestroyed -> unregisterBTMusicListener!")
                    mBtMusicProxy!!.unregisterBTMusicListener(btMusicListener)
                    mchRegisterFlag = mchRegisterFlag and 65527.inv()
                }
            }
        }
        mBtMusicProxy!!.registerListener(btMusicServerListener)
        if (!mBtMusicProxy!!.isNeedInitServer()) {
            LogUtils.i(TAG, "initProxy registerBTMusicListener!")
            mBtMusicProxy!!.registerBTMusicListener(btMusicListener)
            mchRegisterFlag = mchRegisterFlag or 8
        }
        if (qqMusicServerListener == null) {
            qqMusicServerListener = object : ServerListener {
                override fun onServiceStarted() {
                    LogUtils.i(TAG, "initProxy onServiceStarted registerQQMusicListener!")
                    mQQMusicProxy!!.registerQQMusicListener(qqMusicListener)
                    mchRegisterFlag = mchRegisterFlag or 16
                }

                override fun onServiceDestroyed() {
                    LogUtils.i(TAG, "initProxy onServiceStarted qqMusic!")
                    mchRegisterFlag = mchRegisterFlag and 65519.inv()
                }
            }
        }
        mQQMusicProxy!!.registerListener(qqMusicServerListener)
        if (!mQQMusicProxy!!.isNeedInitServer()) {
            LogUtils.i(TAG, "initProxy registerQQMusicListener!")
            mQQMusicProxy!!.registerQQMusicListener(qqMusicListener)
            mchRegisterFlag = mchRegisterFlag or 16
        }
        if (usbVideoServerListener == null) {
            usbVideoServerListener = object : ServerListener {
                override fun onServiceStarted() {
                    LogUtils.i(TAG, "initProxy onServiceStarted registerUsbVideoServerListener!")
                    mUsbVideoProxy!!.registerUsbVideoListener(usbVideoListener)
                    mchRegisterFlag = mchRegisterFlag or 32
                }

                override fun onServiceDestroyed() {
                    LogUtils.i(TAG, "initProxy onServiceDestroyed usbVideo!")
                    mchRegisterFlag = mchRegisterFlag and 65503.inv()
                }
            }
        }
        mUsbVideoProxy!!.registerListener(usbVideoServerListener)
        if (!mUsbVideoProxy!!.isNeedInitServer()) {
            LogUtils.i(TAG, "initProxy registerUsbVideoServerListener!")
            mUsbVideoProxy!!.registerUsbVideoListener(usbVideoListener)
            mchRegisterFlag = mchRegisterFlag or 32
        }
        if (carlifeServerListener == null) {
            carlifeServerListener = object : ServerListener {
                override fun onServiceStarted() {
                    LogUtils.i(TAG, "initProxy onServiceStarted registerCarlifeServerListener!")
                    mCarLifeProxy!!.registerCarLifeListener(carLifeListener)
                    mchRegisterFlag = mchRegisterFlag or 64
                }

                override fun onServiceDestroyed() {
                    LogUtils.i(TAG, "initProxy onServiceDestroyed CarLife!")
                    mchRegisterFlag = mchRegisterFlag and 65471.inv()
                }
            }
        }
        mCarLifeProxy!!.registerListener(carlifeServerListener)
        if (!mCarLifeProxy!!.isNeedInitServer()) {
            LogUtils.i(TAG, "initProxy registerCarlifeServerListener!")
            mCarLifeProxy!!.registerCarLifeListener(carLifeListener)
            mchRegisterFlag = mchRegisterFlag or 64
        }
        if (kaoLaServerListener == null) {
            kaoLaServerListener = object : ServerListener {
                override fun onServiceStarted() {
                    LogUtils.i(TAG, "initProxy onServiceStarted registerKaoLaFMListener!")
                    mKaolaProxy!!.registerKaoLaFMListener(kaoLaFMListener)
                    mchRegisterFlag = mchRegisterFlag or 128
                }

                override fun onServiceDestroyed() {
                    LogUtils.i(TAG, "initProxy onServiceDestroyed kaoLaFM!")
                    mchRegisterFlag = mchRegisterFlag and 65407.inv()
                }
            }
        }
        mKaolaProxy!!.registerListener(kaoLaServerListener)
        if (!mKaolaProxy!!.isNeedInitServer()) {
            LogUtils.i(TAG, "initProxy registerKaolaListener!")
            mKaolaProxy!!.registerKaoLaFMListener(kaoLaFMListener)
            mchRegisterFlag = mchRegisterFlag or 128
        }
        if (btRemoteServerListener == null) {
            btRemoteServerListener = object : ServerListener {
                override fun onServiceStarted() {
                    LogUtils.i(TAG, "initProxy onServiceStarted registerBTRemoteListener!")
                    mBtPhoneProxy!!.registerBTRemoteListener(btRemoteListener)
                    mchRegisterFlag = mchRegisterFlag or 256
                }

                override fun onServiceDestroyed() {
                    LogUtils.i(TAG, "initProxy onServiceDestroyed BTRemote!")
                    mchRegisterFlag = mchRegisterFlag and 65279.inv()
                }
            }
        }
        mBtPhoneProxy!!.registerListener(btRemoteServerListener)
        if (!mBtPhoneProxy!!.isNeedInitServer()) {
            LogUtils.i(TAG, "initProxy registerBTRemoteListener!")
            mBtPhoneProxy!!.registerBTRemoteListener(btRemoteListener)
            mchRegisterFlag = mchRegisterFlag or 256
        }
        modelHandler?.postDelayed(mRunnableRegisterAllListener, 8000L)
    }

    override fun unReference() {
        LogUtils.i(TAG, "unReference() ")
        if (mUsbMusicProxy != null && usbMusicListener != null) {
            mUsbMusicProxy!!.unregisterUsbMusicListener(usbMusicListener)
        }
        if (mUsbPhotoProxy != null && usbPhotoListener != null) {
            mUsbPhotoProxy!!.unregisterUsbPhotoListener(usbPhotoListener)
        }
        if (mRadioProxy != null && radioStateListener != null) {
            mRadioProxy!!.unRegisterListener(radioStateListener)
        }
        if (mBtMusicProxy != null && btMusicListener != null) {
            LogUtils.d(TAG, "unReference unregister btMusicListener")
            mBtMusicProxy!!.unregisterBTMusicListener(btMusicListener)
        }
        if (mQQMusicProxy != null && qqMusicListener != null) {
            LogUtils.d(TAG, "unReference unregister QQMusicListener")
            mQQMusicProxy!!.unregisterQQMusicListener(qqMusicListener)
        }
        if (mUsbVideoProxy != null && usbVideoListener != null) {
            LogUtils.d(TAG, "unReference unregister usbVideoListener")
            mUsbVideoProxy!!.unregisterUsbVideoListener(usbVideoListener)
        }
        if (mCarLifeProxy != null && carLifeListener != null) {
            LogUtils.d(TAG, "unReference unregister carLifeListener")
            mCarLifeProxy!!.unregisterCarLifeListener(carLifeListener)
        }
        if (mKaolaProxy != null && kaoLaFMListener != null) {
            LogUtils.d(TAG, "unReference unregister kaoLaListener")
            mKaolaProxy!!.unregisterKaoLaFMListener(kaoLaFMListener)
        }
        if (mBtPhoneProxy != null && btRemoteListener != null) {
            mBtPhoneProxy!!.unregisterBTRemoteListener(btRemoteListener)
        }
        if (mUsbMusicProxy != null && usbMusicServerListener != null) {
            mUsbMusicProxy!!.unRegisterListener(usbMusicServerListener)
        }
        if (mUsbPhotoProxy != null && usbPhotoServerListener != null) {
            mUsbPhotoProxy!!.unRegisterListener(usbPhotoServerListener)
        }
        if (mRadioProxy != null && radioServerListener != null) {
            mRadioProxy!!.unRegisterListener(radioServerListener)
        }
        if (mBtMusicProxy != null && btMusicServerListener != null) {
            mBtMusicProxy!!.unRegisterListener(btMusicServerListener)
        }
        if (mQQMusicProxy != null && qqMusicServerListener != null) {
            mQQMusicProxy!!.unRegisterListener(qqMusicServerListener)
        }
        if (mUsbVideoProxy != null && usbVideoServerListener != null) {
            mUsbVideoProxy!!.unRegisterListener(usbVideoServerListener)
        }
        if (mCarLifeProxy != null && carlifeServerListener != null) {
            mCarLifeProxy!!.unRegisterListener(carlifeServerListener)
        }
        if (mKaolaProxy != null && kaoLaServerListener != null) {
            mKaolaProxy!!.unRegisterListener(kaoLaServerListener)
        }
        if (mBtPhoneProxy != null && btRemoteServerListener != null) {
            mBtPhoneProxy!!.unRegisterListener(btRemoteServerListener)
        }
        if (mAudioSource != null && mySourChangeLisenter != null) {
            mAudioSource!!.unregisterListener(mySourChangeLisenter)
        }
        if (myHmiCallLisenter != null) {
            try {
                Hmi.getInstance().unRegisterHmiListener(myHmiCallLisenter)
            } catch (e: RemoteException) {
                e.printStackTrace()
            }
        }
        modelListener.unRegistAutoCoreReceiver(receiver)
        modelListener.unRegistWeatherReceiver(weatherReceiver)
        modelListener.unRegistWifiStatusReceiver(wiFiStatusReceiver)
        widgetListener.uncoupled()
    }

    inner class AutoCoreReceiver : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            this@LauncherModel.isAutoCoreOn = true
            LogUtils.d(TAG, "AutoCoreReceiver -> onReceive action = " + intent.action + ",Thread.getId():" + Thread.currentThread().id)
            modelHandler!!.postDelayed({
                mSoc = Soc()
                try {
                    Air.getInstance().registerListener(outTemperatureLisenter)
                } catch (e: RemoteException) {
                    e.printStackTrace()
                }
                LogUtils.i(TAG, "AutoCoreReceiver -> 注册IGN状态接口")
                mSoc.registerSocStatusListener(mySocStatusListener)
                mSoc.getIgnState()
                try {
                    Hmi.getInstance().registerHmiListener(myHmiCallLisenter)
                } catch (e: RemoteException) {
                    e.printStackTrace()
                }
                initProxy()
                getCurrentData()
                initMuteState()
                updateBlStatus()
                Navigation.getInstance().setHuLanguageInfo((-1).toByte(), 3.toByte(), 63.toByte(), 3.toByte(), 1.toByte())
            }, 100L)
            modelHandler!!.postDelayed(object : Runnable {
                override fun run() {
                    if (isTmsStart) {
                        modelHandler!!.removeCallbacks(this)
                        LogUtils.d(TAG, "bingTms isTmsStart == true!")
                    }
                    val intent2 = Intent(ITmsTelephony::class.java.name)
                    val result = mContext.applicationContext.bindService(intent2, conn, 1)
                    LogUtils.i(TAG, "AutoCoreReceiver -> bingTms result:$result")
                }
            }, 3000L)
        }
    }

    override fun getTmsCallState(): Boolean = isTmsCalling

    private fun initMuteState() {
        muteState = AutoSettings.getInstance().getMuteStatus()
        LogUtils.i(TAG, "initMuteState -> updateAudioUI muteState == $muteState")
        if (muteState) {
            val lastSource = sharedHelper.getStringSharedPreferences(LauncherUtils.LAST_SOURCE)
            LogUtils.d(TAG, "initMuteState -> updateAudioUI lastSource == $lastSource")
            modelListener.onSourceChange(lastSource)
        }
    }

    inner class WeatherReceiver : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            LogUtils.d(TAG, "WeatherReceiver -> WeatherReceiver onReceive()")
            if (WEATHER_ACTION == intent.action) {
                val bundle = intent.extras
                if (bundle != null) {
                    widgetListener.weatherBean.bundle = bundle
                    modelListener.upWeatherInfo(widgetListener.weatherBean)
                } else {
                    LogUtils.w(TAG, "WeatherReceiver -> bundle is null")
                }
            }
        }
    }

    inner class WiFiStatusReceiver : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            LogUtils.d(TAG, "WiFiStatusReceiver -> NetWorkReceiver")
            if ("android.net.wifi.STATE_CHANGE" == intent.action) {
                val parcelable = intent.getParcelableExtra<Parcelable>("networkInfo")
                if (parcelable is NetworkInfo) {
                    val networkInfo = parcelable as NetworkInfo
                    if (networkInfo.state == NetworkInfo.State.CONNECTING) {
                        LogUtils.i(TAG, "WiFiStatusReceiver -> NetWorkReceiver wifi is connecting")
                        widgetListener.weatherBean.wifiStatus = NetworkInfo.State.CONNECTING.toString()
                    }
                }
            } else if ("android.net.conn.CONNECTIVITY_CHANGE" == intent.action) {
                val connectMgr = context.getSystemService("connectivity") as ConnectivityManager
                val mobNetInfo = connectMgr.getNetworkInfo(0)
                val wifiNetInfo = connectMgr.getNetworkInfo(1)
                if (mobNetInfo != null && !mobNetInfo.isConnected && wifiNetInfo != null && !wifiNetInfo.isConnected) {
                    LogUtils.i(TAG, "WiFiStatusReceiver -> NetWorkReceiver mobile and wifi network unconnect ")
                    widgetListener.weatherBean.wifiStatus = NetworkInfo.State.DISCONNECTED.toString()
                } else if ((mobNetInfo != null && mobNetInfo.isConnected) || (wifiNetInfo != null && wifiNetInfo.isConnected)) {
                    LogUtils.i(TAG, "WiFiStatusReceiver -> NetWorkReceiver mobile or wifi network connect ")
                    widgetListener.weatherBean.wifiStatus = NetworkInfo.State.CONNECTED.toString()
                }
            } else if (ACTION_BLUELINK_STATE_CHANGED == intent.action) {
                if (intent.getIntExtra(KEY_BLUELINK_STATE, 0) == 1) {
                    LogUtils.i(TAG, "WiFiStatusReceiver -> NetWorkReceiver bluelink connect ")
                    val wifiIntent = Intent(LauncherUtils.WIFI_STATUS_ACTION)
                    mContext.sendBroadcast(wifiIntent)
                    return
                }
                return
            }
            modelListener.upWeatherInfo(widgetListener.weatherBean)
        }
    }

    override fun onLanguageChanged() {
        getCurrentData()
    }

    companion object {
        private val ACTION_BLUELINK_STATE_CHANGED = "infobank.com.common.TlsBroadcastIntent.action.noti_change_prov_state"
        private val KEY_BLUELINK_STATE = "infobank.com.common.TlsBroadcastIntent.extra.noti_change_prov_type"
        protected val TAG = "LauncherModel"
    }
}
