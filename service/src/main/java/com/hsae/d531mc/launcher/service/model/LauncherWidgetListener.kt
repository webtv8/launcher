package com.hsae.d531mc.launcher.service.model
import com.hsae.d531mc.launcher.core.contract.LauncherModelListener
import com.hsae.d531mc.launcher.core.AppState
import com.hsae.d531mc.launcher.ui.utils.LauncherUtils
import com.hsae.d531mc.launcher.core.bean.LauncherWidgetBtPhoneBean
import com.hsae.d531mc.launcher.core.bean.LauncherWidgetWeatherBean
import com.hsae.d531mc.launcher.core.utils.LogUtils
import com.hsae.d531mc.launcher.core.bean.MusicInfo
import com.hsae.d531mc.launcher.ui.utils.UsbStatusManager
import com.hsae.d531mc.launcher.core.contract.AutoCoreStartListener
import android.media.source.AudioSource
import android.os.RemoteException
import com.hsae.autosdk.air.Air
import com.hsae.autosdk.bt.music.IBTMusicListener
import com.hsae.autosdk.bt.phone.IBTRemoteListener
import com.hsae.autosdk.bt.phone.info.BTRemoteDeviceInfo
import com.hsae.autosdk.bt.phone.info.CallInfo
import com.hsae.autosdk.carlife.ICarLifeListener
import com.hsae.autosdk.hmi.Hmi
import com.hsae.autosdk.online.IKaoLaFMListener
import com.hsae.autosdk.online.IQQMusicListener
import com.hsae.autosdk.os.Soc
import com.hsae.autosdk.radio.IRadioStateListener
import com.hsae.autosdk.radio.RadioInfo
import com.hsae.autosdk.source.Source
import com.hsae.autosdk.usb.music.IUsbMusicListener
import com.hsae.autosdk.usb.music.UsbMusicInfo
import com.hsae.autosdk.usb.photo.IUsbPhotoListener
import com.hsae.autosdk.usb.video.IUsbVideoListener

class LauncherWidgetListener internal constructor(
    private var modelListener: LauncherModelListener?,
    private var mLauncherModel: LauncherModel?
) {
    var btPhoneBean: LauncherWidgetBtPhoneBean? = null
    private var currentKaolaProgress: Int = 0
    @JvmField
    var currentSource: String? = null
    var mRadioInfo: RadioInfo? = null
    private var preSource: String? = null
    private var totleKaolaProgresss: Int = 0
    private var isAvOff: Boolean = false
    private val mBtDeviceList: MutableList<BTRemoteDeviceInfo> = ArrayList()
    private var mIGNState = -1

    private val mAutoCoreStartListener = object : AutoCoreStartListener {
        override fun onAutoCoreStartListener(bStart: Boolean) {
            LogUtils.i(TAG, "onAutoCoreStartListener +++")
            mSoc = Soc()
        }
    }

    val weatherBean = LauncherWidgetWeatherBean()
    val musicInfo = MusicInfo()
    private var mSoc: Soc = Soc()
    private val mSource: Source = Source()

    init {
        AppState.app.registerAutoCoreStartListener(mAutoCoreStartListener)
    }

    fun getCurrentSource(): String? = currentSource

    fun setCurrentSource(currentSource: String?) {
        this.currentSource = currentSource
    }

    fun uncoupled() {
        mLauncherModel = null
        modelListener = null
    }

    inner class UsbMusicListener : IUsbMusicListener.Stub() {
        @Throws(RemoteException::class)
        override fun onModeChanged(arg0: Int, arg1: Int) {
        }

        @Throws(RemoteException::class)
        override fun onPlayListIndexReceived(arg0: Int, arg1: Int) {
        }

        @Throws(RemoteException::class)
        override fun onPlaybackStateChanged(arg0: Int) {
            LogUtils.i(TAG, "UsbMusicListener onPlaybackStateChanged state:$arg0,curSource:$currentSource,preSource:$preSource")
            if (currentSource != null) {
                if (LauncherUtils.SOURCE_USB_MUSIC == currentSource || LauncherUtils.SOURCE_MY_MUSIC == currentSource || LauncherUtils.SOURCE_VOICE == currentSource || ((LauncherUtils.SOURCE_USB_MUSIC == preSource && LauncherUtils.SOURCE_BT_PHONE == currentSource) || ((LauncherUtils.SOURCE_MY_MUSIC == preSource && LauncherUtils.SOURCE_BT_PHONE == currentSource) || ((LauncherUtils.SOURCE_USB_MUSIC == preSource && LauncherUtils.SOURCE_DRIVE_TALK == currentSource) || (LauncherUtils.SOURCE_MY_MUSIC == preSource && LauncherUtils.SOURCE_DRIVE_TALK == currentSource))))) {
                    modelListener!!.upPlayStateChanged(arg0)
                    return
                } else {
                    LogUtils.w(TAG, "UsbMusicListener onPlaybackStateChanged -> no update!")
                    return
                }
            }
            LogUtils.w(TAG, "UsbMusicListener onPlaybackStateChanged -> currentSource == null!")
        }

        @Throws(RemoteException::class)
        override fun onTrackProgress(arg0: Long, arg1: Long) {
            val currentTimeSecond = arg0 / 1000
            val totalTimeSecond = arg1 / 1000
            if (curUsbTimePre != currentTimeSecond || curUsbTotalPre != totalTimeSecond) {
                curUsbTimePre = currentTimeSecond
                curUsbTotalPre = totalTimeSecond
                if (currentSource != null) {
                    if (LauncherUtils.SOURCE_USB_MUSIC == currentSource || LauncherUtils.SOURCE_MY_MUSIC == currentSource) {
                        modelListener!!.onTrackProgress(arg0, arg1)
                    }
                }
            }
        }

        @Throws(RemoteException::class)
        override fun syncUsbMusicInfo(usbInfo: UsbMusicInfo) {
            LogUtils.i(TAG, "UsbMusicListener syncUsbMusicInfo usbInfo $usbInfo,curSource:$currentSource,preSource:$preSource")
            if ((usbInfo != null && currentSource != null && LauncherUtils.SOURCE_USB_MUSIC == currentSource) || LauncherUtils.SOURCE_MY_MUSIC == currentSource) {
                musicInfo.name = usbInfo.getName()
                musicInfo.artist = usbInfo.getArtist()
                LogUtils.d(TAG, "UsbMusicListener usb music name is == " + usbInfo.getName())
                musicInfo.albumBitmap = usbInfo.getAlbumBitmap()
                if (LauncherUtils.SOURCE_USB_MUSIC == currentSource) {
                    musicInfo.strSource = LauncherUtils.SOURCE_USB_MUSIC
                } else if (LauncherUtils.SOURCE_MY_MUSIC == currentSource) {
                    musicInfo.strSource = LauncherUtils.SOURCE_MY_MUSIC
                } else {
                    musicInfo.strSource = null
                }
                modelListener!!.onUpMusicInfo(musicInfo)
                mSource.notifyAudioChangeInfo(usbInfo.getName(), 0L, 0L)
            }
        }

        override fun usbScanState(state: Int) {
            LogUtils.i(TAG, "UsbMusicListener usbScanState: $state")
            if (mSoc != null) {
                mSoc.setUsbScanStatus(state)
            } else {
                LogUtils.w(TAG, "UsbMusicListener usbScanState mSoc == null!")
            }
        }

        override fun hasUsbMusic(hasUsbMusic: Boolean) {
            LogUtils.i(TAG, "UsbMusicListener hasUsbMusic: $hasUsbMusic")
            if (mSoc != null) {
                mSoc.setUsbScanResult(1, hasUsbMusic)
                UsbStatusManager.getInstance().updateUsbMusicStatus(hasUsbMusic)
            } else {
                LogUtils.w(TAG, "UsbMusicListener hasUsbMusic mSoc == null!")
            }
        }

        override fun hasMyMusic(hasMyMusic: Boolean) {
            LogUtils.i(TAG, "UsbMusicListener hasMyMusic: $hasMyMusic")
            if (mSoc != null) {
                mSoc.setUsbScanResult(2, hasMyMusic)
                UsbStatusManager.getInstance().updateMyMusicStatus(hasMyMusic)
            } else {
                LogUtils.w(TAG, "UsbMusicListener hasMyMusic mSoc == null!")
            }
        }
    }

    inner class MyPhotoLisenter : IUsbPhotoListener.Stub() {
        override fun hasUsbPhoto(hasUsbPhoto: Boolean) {
            LogUtils.i(TAG, "MyPhotoLisenter hasUsbPhoto == $hasUsbPhoto")
            UsbStatusManager.getInstance().updateUsbPhotoStatus(hasUsbPhoto)
        }

        override fun hasMyPhoto(hasMyPhoto: Boolean) {
            LogUtils.i(TAG, "MyPhotoLisenter hasMyPhoto == $hasMyPhoto")
            UsbStatusManager.getInstance().updateMyPhotoStatus(hasMyPhoto)
        }
    }

    inner class CarlifeMusicLisenter : ICarLifeListener.Stub() {
        @Throws(RemoteException::class)
        override fun onPhoneStateChanged(phone: String, isConnected: Boolean) {
            LogUtils.i(TAG, "CarlifeMusicLisenter onPhoneStateChanged phone:$phone,isConnected:$isConnected")
            modelListener!!.onPhoneStateChanged(phone, isConnected)
        }

        @Throws(RemoteException::class)
        override fun onPlaybackStateChanged(state: Int) {
            LogUtils.i(TAG, "CarlifeMusicLisenter onPlaybackStateChanged state:$state,curSource:$currentSource,preSource:$preSource")
            if (currentSource != null) {
                if (LauncherUtils.SOURCE_CARLIFE_MUSIC == currentSource || LauncherUtils.SOURCE_VOICE == currentSource || ((LauncherUtils.SOURCE_CARLIFE_MUSIC == preSource && LauncherUtils.SOURCE_BT_PHONE == currentSource) || (LauncherUtils.SOURCE_CARLIFE_MUSIC == preSource && LauncherUtils.SOURCE_DRIVE_TALK == currentSource))) {
                    modelListener!!.upPlayStateChanged(state)
                    return
                } else {
                    LogUtils.w(TAG, "CarlifeMusicLisenter onPlaybackStateChanged -> no update!")
                    return
                }
            }
            LogUtils.w(TAG, "CarlifeMusicLisenter onPlaybackStateChanged) -> currentSource == null!")
        }

        @Throws(RemoteException::class)
        override fun onTrackProgress(position: Long, duration: Long) {
            val currentTimeSecond = position / 1000
            val totalTimeSecond = duration / 1000
            if (curCarlifeTimePre != currentTimeSecond || curCarlifeTotalPre != totalTimeSecond) {
                curCarlifeTimePre = currentTimeSecond
                curCarlifeTotalPre = totalTimeSecond
                modelListener!!.onTrackProgress(position, duration)
            }
        }

        @Throws(RemoteException::class)
        override fun syncCarLifeMusicInfo(carlifeMusicInfo: com.hsae.autosdk.carlife.CarLifeMusicInfo) {
            LogUtils.i(TAG, "CarlifeMusicLisenter ssyncCarLifeMusicInfo usbInfo $musicInfo,curSource:$currentSource,preSource:$preSource,avOff:$isAvOff")
            if (carlifeMusicInfo != null && currentSource != null && LauncherUtils.SOURCE_CARLIFE_MUSIC == currentSource) {
                musicInfo.name = carlifeMusicInfo.getName()
                musicInfo.artist = carlifeMusicInfo.getArtist()
                LogUtils.d(TAG, "CarlifeMusicLisenter carlife music name is == " + carlifeMusicInfo.getName())
                LogUtils.d(TAG, "CarlifeMusicLisenter carlife music singer name is == " + carlifeMusicInfo.getArtist())
                musicInfo.albumBitmap = carlifeMusicInfo.getAlbumBitmap()
                musicInfo.strSource = LauncherUtils.SOURCE_CARLIFE_MUSIC
                modelListener!!.onUpMusicInfo(musicInfo)
                mSource.notifyAudioChangeInfo(carlifeMusicInfo.getName(), 0L, 0L)
            }
        }
    }

    inner class RadioStateListener : IRadioStateListener.Stub() {
        private var bandType: String? = null

        fun setBandType(bandType: String) {
            this.bandType = bandType
        }

        @Throws(RemoteException::class)
        override fun onFrequencyChanged(radioInfo: RadioInfo) {
            LogUtils.i(TAG, "RadioStateListener onFrequencyChanged -> curSource:$currentSource,preSource:$preSource")
            if (currentSource == null || LauncherUtils.SOURCE_RADIO == currentSource || (LauncherUtils.SOURCE_VOICE == currentSource && LauncherUtils.SOURCE_RADIO == preSource)) {
                modelListener!!.updateRadioConnected(radioInfo)
            }
        }
    }

    inner class BTMusicListener : IBTMusicListener.Stub() {
        @Throws(RemoteException::class)
        override fun onModeChanged(arg0: Int, arg1: Int) {
        }

        @Throws(RemoteException::class)
        override fun onPlaybackStateChanged(arg0: Int) {
            val status = if (arg0 == 1) 0 else 1
            LogUtils.i(TAG, "BTMusicListener onPlaybackStateChanged:$arg0,curSource:$currentSource,preSource:$preSource")
            if (currentSource != null) {
                if (LauncherUtils.SOURCE_BT_MUSIC == currentSource || LauncherUtils.SOURCE_VOICE == currentSource || ((LauncherUtils.SOURCE_BT_MUSIC == preSource && LauncherUtils.SOURCE_BT_PHONE == currentSource) || (LauncherUtils.SOURCE_BT_MUSIC == preSource && LauncherUtils.SOURCE_DRIVE_TALK == currentSource))) {
                    modelListener!!.upPlayStateChanged(status)
                    return
                } else {
                    LogUtils.w(TAG, "BTMusicListener onPlaybackStateChanged -> no update!")
                    return
                }
            }
            LogUtils.w(TAG, "BTMusicListener onPlaybackStateChanged -> currentSource == null!")
        }

        @Throws(RemoteException::class)
        override fun onTrackProgress(arg0: Long, arg1: Long) {
            if (LauncherUtils.SOURCE_BT_MUSIC == currentSource || (LauncherUtils.SOURCE_VOICE == currentSource && LauncherUtils.SOURCE_BT_MUSIC == preSource)) {
                modelListener!!.onTrackProgress(arg0, arg1)
            }
        }

        @Throws(RemoteException::class)
        override fun syncBtMusicInfo(btInfo: com.hsae.autosdk.bt.music.BTMusicInfo) {
            LogUtils.i(TAG, "BTMusicListener syncBtMusicInfo -> curSource:$currentSource,preSource:$preSource,avOff:$isAvOff")
            if (btInfo != null && currentSource != null && LauncherUtils.SOURCE_BT_MUSIC == currentSource) {
                if ((musicInfo.name != null && btInfo.getName() != musicInfo.name) || musicInfo == null) {
                    mSource.notifyAudioChangeInfo(btInfo.getName(), 0L, 0L)
                }
                LogUtils.d(TAG, "BTMusicListener syncBtMusicInfo music name is == " + btInfo.getName())
                musicInfo.name = btInfo.getName()
                musicInfo.artist = btInfo.getArtist()
                musicInfo.albumBitmap = btInfo.getAlbumBitmap()
                musicInfo.strSource = LauncherUtils.SOURCE_BT_MUSIC
                modelListener!!.onUpMusicInfo(musicInfo)
            }
        }
    }

    inner class KaoLaLisenter : IKaoLaFMListener.Stub() {
        @Throws(RemoteException::class)
        override fun onKaoLaFMInfoChanged(info: com.hsae.autosdk.online.KaoLaFMInfo) {
            LogUtils.i(TAG, "KaoLaLisenter onKaoLaFMInfoChanged -> curSource:$currentSource,preSource:$preSource,avOff:$isAvOff")
            if (info != null && currentSource != null && LauncherUtils.SOURCE_KAOLA_FM == currentSource) {
                LogUtils.d(TAG, "onKaoLaFMInfoChanged " + info.getProgram())
                musicInfo.name = info.getProgram()
                musicInfo.artist = info.getClassification()
                musicInfo.albumBitmap = info.getBitmap()
                musicInfo.strSource = LauncherUtils.SOURCE_KAOLA_FM
                modelListener!!.onUpMusicInfo(musicInfo)
                mSource.notifyAudioChangeInfo(info.getProgram(), 0L, 0L)
            }
        }

        @Throws(RemoteException::class)
        override fun onProgressChange(progress: Int, totalProgress: Int) {
            modelListener!!.onTrackProgress(progress.toLong(), totalProgress.toLong())
        }

        @Throws(RemoteException::class)
        override fun onPlayStatusChange(status: Int) {
            LogUtils.i(TAG, "KaoLaLisenter onProgressChange onPlaybackStateChanged:$status,curSource:$currentSource,preSource:$preSource")
            if (currentSource != null) {
                if (LauncherUtils.SOURCE_KAOLA_FM == currentSource || LauncherUtils.SOURCE_VOICE == currentSource || ((LauncherUtils.SOURCE_KAOLA_FM == preSource && LauncherUtils.SOURCE_BT_PHONE == currentSource) || (LauncherUtils.SOURCE_KAOLA_FM == preSource && LauncherUtils.SOURCE_DRIVE_TALK == currentSource))) {
                    modelListener!!.upPlayStateChanged(status)
                    return
                } else {
                    LogUtils.w(TAG, "KaoLaLisenter onPlaybackStateChanged -> no update!")
                    return
                }
            }
            LogUtils.w(TAG, "KaoLaLisenter onPlaybackStateChanged -> currentSource == null!")
        }
    }

    inner class QQMusicLisenter : IQQMusicListener.Stub() {
        @Throws(RemoteException::class)
        override fun onModeChanged(shufflemode: Int, repeatmode: Int) {
        }

        @Throws(RemoteException::class)
        override fun onPlaybackStateChanged(state: Int) {
            LogUtils.i(TAG, "QQMusicLisenter onPlaybackStateChanged:$state,curSource:$currentSource， preSource:$preSource")
            if (currentSource != null) {
                if (LauncherUtils.SOURCE_QQ_MUSIC == currentSource || LauncherUtils.SOURCE_VOICE == currentSource || ((LauncherUtils.SOURCE_QQ_MUSIC == preSource && LauncherUtils.SOURCE_BT_PHONE == currentSource) || (LauncherUtils.SOURCE_QQ_MUSIC == preSource && LauncherUtils.SOURCE_DRIVE_TALK == currentSource))) {
                    modelListener!!.upPlayStateChanged(state)
                    return
                } else {
                    LogUtils.w(TAG, "QQMusicLisenter onPlaybackStateChanged -> no update!")
                    return
                }
            }
            LogUtils.w(TAG, "QQMusicLisenter onPlaybackStateChanged -> currentSource == null!")
        }

        @Throws(RemoteException::class)
        override fun onTrackProgress(position: Long, duration: Long) {
            if (curQQTimePre > position || position - curQQTimePre > 300) {
                curQQTimePre = position
                curQQTotalPre = duration
                modelListener!!.onTrackProgress(position, 1000 * duration)
            }
        }

        override fun onPlayListIndexReceived(index: Int, count: Int) {
            LogUtils.i(TAG, "QQMusicLisenter onPlayListIndexReceived index:$index,count:$count")
        }

        @Throws(RemoteException::class)
        override fun syncUsbMusicInfo(qqMusicInfo: com.hsae.autosdk.online.QQMusicInfo) {
            LogUtils.i(TAG, "QQMusicLisenter syncQQMusicInfo curSource:$currentSource,preSource:$preSource")
            if (qqMusicInfo != null && currentSource != null && LauncherUtils.SOURCE_QQ_MUSIC == currentSource) {
                LogUtils.d(TAG, "QQMusicLisenter getName:" + qqMusicInfo.getName())
                musicInfo.name = qqMusicInfo.getName()
                musicInfo.artist = qqMusicInfo.getArtist()
                musicInfo.albumBitmap = qqMusicInfo.getAlbumBitmap()
                musicInfo.strSource = LauncherUtils.SOURCE_QQ_MUSIC
                modelListener!!.onUpMusicInfo(musicInfo)
                mSource.notifyAudioChangeInfo(qqMusicInfo.getName(), 0L, 0L)
            }
        }
    }

    inner class UsbVideoLisenter : IUsbVideoListener.Stub() {
        @Throws(RemoteException::class)
        override fun onPlayStateChange(state: Int) {
            LogUtils.d(TAG, "UsbVideoLisenter onPlayStateChange state:$state,curSource:$currentSource,preSource:$preSource")
            if (currentSource != null) {
                if (LauncherUtils.SOURCE_USB_VIDEO == currentSource || LauncherUtils.SOURCE_MY_VIDEO == currentSource || LauncherUtils.SOURCE_VOICE == currentSource || ((LauncherUtils.SOURCE_USB_VIDEO == preSource && LauncherUtils.SOURCE_BT_PHONE == currentSource) || ((LauncherUtils.SOURCE_USB_VIDEO == preSource && LauncherUtils.SOURCE_MY_VIDEO == currentSource) || (LauncherUtils.SOURCE_USB_VIDEO == preSource && LauncherUtils.SOURCE_DRIVE_TALK == currentSource)))) {
                    modelListener!!.upPlayStateChanged(1)
                    return
                } else {
                    LogUtils.w(TAG, "UsbVideoLisenter onPlaybackStateChanged -> no update!")
                    return
                }
            }
            LogUtils.w(TAG, "UsbVideoLisenter onPlaybackStateChanged -> currentSource == null!")
        }

        @Throws(RemoteException::class)
        override fun onVideoChanged(path: String) {
            LogUtils.i(TAG, "UsbVideoLisenter onVideoChanged path:$path")
        }

        @Throws(RemoteException::class)
        override fun onVideoName(name: String) {
            // 原版此处三元表达式恒为真分支（jadx 保留），直接按 name 分支日志
            LogUtils.i(TAG, "UsbVideoLisenter onVideoName name:$name,curSource:$currentSource,preSource:$preSource,avOff:$isAvOff")
            if ((name != null && currentSource != null && LauncherUtils.SOURCE_USB_VIDEO == currentSource) || LauncherUtils.SOURCE_MY_VIDEO == currentSource) {
                musicInfo.name = name
                musicInfo.albumBitmap = null
                if (LauncherUtils.SOURCE_USB_VIDEO == currentSource) {
                    musicInfo.strSource = LauncherUtils.SOURCE_USB_VIDEO
                } else if (LauncherUtils.SOURCE_MY_VIDEO == currentSource) {
                    musicInfo.strSource = LauncherUtils.SOURCE_MY_VIDEO
                } else {
                    musicInfo.strSource = null
                }
                modelListener!!.onUpMusicInfo(musicInfo)
                mSource.notifyAudioChangeInfo(name, 0L, 0L)
            }
        }

        @Throws(RemoteException::class)
        override fun onTrackProgress(position: Long, duration: Long) {
            modelListener!!.onTrackProgress(position, duration)
        }

        override fun hasUsbVideo(hasUsbVideo: Boolean) {
            LogUtils.i(TAG, "UsbVideoLisenter hasUsbVideo: $hasUsbVideo")
            if (mSoc != null) {
                mSoc.setUsbScanResult(3, hasUsbVideo)
                UsbStatusManager.getInstance().updateUsbVideoStatus(hasUsbVideo)
            } else {
                LogUtils.w(TAG, "UsbVideoLisenter hasUsbVideo mSoc == null!")
            }
        }

        override fun hasMyVideo(hasMyVideo: Boolean) {
            LogUtils.i(TAG, "UsbVideoLisenter hasMyVideo: $hasMyVideo")
            if (mSoc != null) {
                mSoc.setUsbScanResult(4, hasMyVideo)
                UsbStatusManager.getInstance().updateMyVideoStatus(hasMyVideo)
            } else {
                LogUtils.w(TAG, "UsbVideoLisenter hasMyVideo mSoc == null!")
            }
        }
    }

    inner class BtPhoneListener : IBTRemoteListener.Stub() {
        @Throws(RemoteException::class)
        override fun syncBTRemoteDeviceInfo(arg0: BTRemoteDeviceInfo) {
            if (arg0 == null) {
                LogUtils.w(TAG, "BtPhoneListener syncBTRemoteDeviceInfo -> BTRemoteDeviceInfo == null!")
                return
            }
            LogUtils.i(TAG, "BtPhoneListener syncBTRemoteDeviceInfo devices:" + (arg0.getDevicesName() ?: "null") + ",HfpStatus:" + arg0.getHfpStatus() + ",A2dpStatus:" + arg0.getA2dpStatus() + ",ConnectStatus:" + arg0.getConnectStatus())
            if (mBtDeviceList != null) {
                if (!mBtDeviceList.contains(arg0)) {
                    mBtDeviceList.add(arg0)
                } else {
                    val position = mBtDeviceList.indexOf(arg0)
                    mBtDeviceList.removeAt(position)
                    mBtDeviceList.add(position, arg0)
                }
            }
            for (deviceInfo in mBtDeviceList) {
                if (deviceInfo.getHfpStatus() == 2) {
                    modelListener!!.onUpdateBtConnectStatus(deviceInfo.getHfpStatus())
                    return
                }
            }
            modelListener!!.onUpdateBtConnectStatus(arg0.getHfpStatus())
        }

        @Throws(RemoteException::class)
        override fun onBtPhoneStateChanged(arg0: Boolean) {
        }

        override fun onBtPowerStatusChanged(status: Int) {
            LogUtils.i(TAG, "BtPhoneListener onBtPowerStatusChanged : $status")
        }

        override fun onDeviceStatusChanged(deviceInfo: BTRemoteDeviceInfo) {
            LogUtils.i(TAG, "BtPhoneListener onDeviceStatusChanged")
        }

        override fun onPairRequest(address: String) {
            LogUtils.i(TAG, "BtPhoneListener onPairRequest : $address")
        }

        override fun onConnectRequest(address: String, profile: Int) {
            LogUtils.i(TAG, "BtPhoneListener onConnectRequest address = $address,profile : $profile")
        }

        override fun onLocalNameChanged(localName: String) {
            LogUtils.i(TAG, "BtPhoneListener onLocalNameChanged : $localName")
        }

        override fun onPinCodeChanged(pinCode: String) {
            LogUtils.i(TAG, "BtPhoneListener onPinCodeChanged : $pinCode")
        }

        override fun onPrivacyModeChanged(isPrivacy: Boolean) {
            LogUtils.i(TAG, "BtPhoneListener onPrivacyModeChanged,isPrivacy : $isPrivacy")
        }

        override fun onCallInfoChanged(callInfo: CallInfo) {
            LogUtils.i(TAG, "BtPhoneListener onCallStatusChanged : ")
        }

        override fun onCallTimeChanged(number: String, time: String) {
            LogUtils.i(TAG, "BtPhoneListener onCallTimeChanged,number : $number, time : $time")
            modelListener!!.onUpdateCallTime(number, time)
        }

        override fun onSCOStatusChanged(status: Int) {
            LogUtils.i(TAG, "BtPhoneListener onSCOStatusChanged : $status")
        }

        override fun onMicMuteStatusChanged(status: Int) {
            LogUtils.i(TAG, "BtPhoneListener onMicMuteStatusChanged : $status")
        }

        override fun onPhoneBookDownloadStatusChanged(downloadStatus: Int) {
            LogUtils.i(TAG, "BtPhoneListener onPhoneBookDownloadStatusChanged : $downloadStatus")
        }

        override fun onPhoneRecordDownloadStatusChanged(downloadStatus: Int) {
            LogUtils.i(TAG, "BtPhoneListener onPhoneRecordDownloadStatusChanged : $downloadStatus")
            modelListener!!.onUpdatePhoneRecordDownloadStatus(downloadStatus)
        }

        override fun onPhoneRecordUpdated() {
            LogUtils.i(TAG, "BtPhoneListener onPhoneRecordUpdated")
            modelListener!!.onPhoneRecordUpdated()
        }

        override fun onVisibleDeviceChanged(isComplete: Boolean, deviceName: String, address: String, strCOD: String, nRSSI: Int, status: Int) {
            LogUtils.i(TAG, "BtPhoneListener onVisibleDeviceChanged,isComplete:$isComplete, name:$deviceName, address:$address")
        }

        override fun onPairStatusChanged(address: String, pairStatus: Int) {
            LogUtils.i(TAG, "BtPhoneListener onPairStatusChanged,address:$address, pairStatus:$pairStatus")
        }

        override fun onCallStatusChanged(status: Int) {
            LogUtils.i(TAG, "BtPhoneListener onCallStatusChanged,status:$status")
            modelListener!!.onUpdateCallStatus(status)
            AppState.app.setBtPhoneCallStatus(status)
        }
    }

    inner class MySourChangeLisenter : AudioSource.SourceListener {
        override fun onSourceChanged(source: String) {
            LogUtils.i(TAG, "MySourChangeLisenter onSourceChanged -> new source:$source,currentSource:$currentSource")
            if (source != currentSource) {
                preSource = currentSource
                currentSource = source
                modelListener!!.onSourceChange(source)
                mLauncherModel!!.delayGetCurrentData(0)
            }
        }
    }

    inner class MyHmiCallLisenter : Hmi.HmiListener {
        override fun onAirConditionerInputKeyEvent(keyCode: Int, down: Boolean) {
            LogUtils.d(TAG, "MyHmiCallLisenter onAirConditionerInputKeyEvent keyCode == $keyCode")
            LogUtils.d(TAG, "MyHmiCallLisenter onAirConditionerInputKeyEvent down == $down")
        }

        override fun onWidgetShow(isShow: Boolean) {
            LogUtils.i(TAG, "MyHmiCallLisenter onWidgetShow isShow:$isShow")
            this@LauncherWidgetListener.isAvOff = isShow
            modelListener!!.onAVStatusChange(isShow)
        }
    }

    inner class OutTemperatureLisenter : Air.AirListener {
        override fun onAirConnectedResponse(isConnected: Boolean) {}
        override fun maxAcResponse(maxAc: Boolean, key: Int) {}
        override fun acResponse(ac: Boolean, key: Int) {}
        override fun internalRecycleResponse(ir: Boolean, key: Int) {}
        override fun outerCirculationResponse(oc: Boolean, key: Int) {}
        override fun dualResponse(dual: Boolean, key: Int) {}
        override fun modeResponse(mode: Int, key: Int) {}
        override fun airAmplifierResponse(aa: Boolean, key: Int) {}
        override fun frontDefrostResponse(fd: Boolean, key: Int) {}
        override fun rearDefrostResponse(rd: Boolean, key: Int) {}
        override fun displayStatusResponse(ds: Boolean, key: Int) {}
        override fun windSpeedResponse(ws: Int, key: Int) {}
        override fun leftTemperatureResponse(lt: Int, key: Int) {}
        override fun rightTemperatureResponse(rt: Int, key: Int) {}
        override fun autoStatusResponse(ds: Boolean, key: Int) {}
        override fun aqsResponse(aqs: Int) {}
        override fun lonResponse(lon: Int) {}

        override fun outResponse(outTemp: Int) {}

        override fun onTemperatureC(temper: Double) {
            LogUtils.i(TAG, "OutTemperatureLisenter onTemperatureC temper:$temper")
            if (modelListener != null) {
                modelListener!!.upWeatherOutSeide(temper)
            } else {
                LogUtils.w(TAG, "OutTemperatureLisenter onTemperatureC -> modelListener == null!")
            }
        }

        override fun onTemperatureF(temper: Int) {}
        override fun onTemperatureSeatC(temper: Double) {}
        override fun onTemperatureSeatF(temper: Int) {}
        override fun onDisplayAcMode(temper: Int) {}
        override fun onTemperatureUnit(temper: Int) {}
        override fun onAirCleanSystem(airCleanSystemState: Boolean) {}
        override fun onDisplayAuto(autoState: Boolean) {}
        override fun onDisplayIntake(acIntakeState: Boolean) {}
        override fun onDisplayAc(acState: Boolean) {}
        override fun onDisplayAcOperation(temper: Int) {}
        override fun onFrontLedStatus(frontDefoLedState: Boolean) {}
        override fun onDisplayMainBlower(temper: Int) {}
        override fun onDefogState(rearDefogState: Boolean) {}
        override fun onDriverHeat(driver: Boolean) {}
        override fun onDriverLevel(level: Int) {}
        override fun onRightHeat(right: Boolean) {}
        override fun onRightLevel(level: Int) {}
        override fun onAcSelfDiagnosis(temper: Int) {}
        override fun onSensorError(temper: Int) {}
        override fun onAcVariant(temper: Int) {}
        override fun onAcTemperatureRange(temper: Int) {}
        override fun onOptionSystem(temper: Int) {}
        override fun onAcOption2(temper: Int) {}
        override fun onACDiagCodeValue(status: Boolean, value: Byte) {}
        override fun onSeatDiagInfo(value0: Byte, value1: Byte, value2: Byte) {}
    }

    inner class MySocStatusListener : Soc.SocStatusListener {
        override fun onMcuUpdateProgress(percent: Int) {
            LogUtils.i(TAG, "MySocStatusListener onMcuUpdateProgress:$percent")
        }

        override fun onMcuUpdateState(index: Int) {
            LogUtils.i(TAG, "MySocStatusListener onMcuUpdateState index:$index")
        }

        override fun onPowerStatus(powerMode: Int, powerState: Int) {
            LogUtils.i(TAG, "MySocStatusListener onPowerStatus powerMode:$powerMode,powerState:$powerState")
        }

        override fun onPowerErrorDetection(errorType: Int, errorData: Int) {
            LogUtils.i(TAG, "MySocStatusListener onPowerErrorDetection errorType:$errorType,errorData:$errorData")
        }

        override fun onIGNStatus(state: Int) {
            LogUtils.i(TAG, "MySocStatusListener onIGNStatus state == $state")
            UsbStatusManager.getInstance().updateIGNStatus(state)
            mIGNState = state
        }

        override fun onADMStatus(state: Int) {
            LogUtils.i(TAG, "MySocStatusListener onADMStatus state:$state")
        }

        override fun onBatteryInfo(alertFlag: Int, batteryValue: Int, mode: Int, alertValue: Int) {
            LogUtils.i(TAG, "MySocStatusListener onBatteryInfo alertFlag:$alertFlag,batteryValue:$batteryValue,mode:$mode,alertValue:$alertValue")
        }

        override fun onAccOffStatus(isAccOff: Boolean) {
            LogUtils.i(TAG, "MySocStatusListener onAccOffStatus:$isAccOff")
        }

        override fun onBleCurrentUserName(userName: ByteArray) {}
    }

    companion object {
        private const val TAG = "LauncherWidgetListener"
        var curUsbTimePre: Long = -1
        var curUsbTotalPre: Long = -1
        var curCarlifeTimePre: Long = -1
        var curCarlifeTotalPre: Long = -1
        var curQQTimePre: Long = 0
        var curQQTotalPre: Long = 0
    }
}
