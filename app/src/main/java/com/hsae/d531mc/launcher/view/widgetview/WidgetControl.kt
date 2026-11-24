package com.hsae.d531mc.launcher.view.widgetview

import android.content.Context
import android.provider.Settings
import android.widget.LinearLayout
import com.hsae.d531mc.launcher.LanguageManager
import com.hsae.d531mc.launcher.LauncherApplication
import com.hsae.d531mc.launcher.presenter.LauncherPresenter
import com.hsae.d531mc.launcher.utils.LauncherUtils
import com.hsae.d531mc.launcher.utils.LogUtils

class WidgetControl(context: Context, launcherPresenter: LauncherPresenter) {
    private var btPhoneWidget: MyBaseWidgetView? = null
    private var carlifeWidget: MyBaseWidgetView? = null
    private var clockWidget: MyBaseWidgetView? = null
    private var driveMsgWidget: MyBaseWidgetView? = null
    private var mContext: Context
    private var mDriverTalkWidget: MyBaseWidgetView? = null
    private var mbDriverTalkIsFront: Boolean = false
    private var mbMusicIsFront: Boolean = false
    private var musicWidget: MyBaseWidgetView? = null
    private var myLanguageLisenter: MyLanguageLisenter? = null
    private var presenter: LauncherPresenter
    private var weatherWidget: MyBaseWidgetView? = null
    private var mCurFirstIndex = -1
    private var mCurSecondIndex = -1
    private var mbFirstStart = true

    init {
        LogUtils.d(TAG, "WidgetControl() +++")
        mContext = context
        presenter = launcherPresenter
        initWidget()
        myLanguageLisenter = MyLanguageLisenter()
        LanguageManager.getInstance().registerMapVolumeLisenter(myLanguageLisenter!!)
        readSystemSettingsDatas()
    }

    private fun initWidget() {}

    fun initWightView(firstLayout: LinearLayout, secondLayout: LinearLayout, firstShow: Int, secondShow: Int) {
        addWidgetToLayout(firstLayout, firstShow)
        addWidgetToLayout(secondLayout, secondShow)
        mCurFirstIndex = firstShow
        mCurSecondIndex = secondShow
    }

    private fun addWidgetToLayout(linearLayout: LinearLayout, widgetIndex: Int) {
        when (widgetIndex) {
            0 -> {
                if (musicWidget == null) {
                    musicWidget = MusicWightView(mContext)
                }
                linearLayout.addView(musicWidget!!.getView())
            }
            1 -> {
                if (weatherWidget == null) {
                    weatherWidget = WeatherWightView(mContext)
                }
                linearLayout.addView(weatherWidget!!.getView())
            }
            2 -> {
                if (driveMsgWidget == null) {
                    driveMsgWidget = DriveMsgWightView(mContext)
                }
                linearLayout.addView(driveMsgWidget!!.getView())
            }
            3 -> {
                if (carlifeWidget == null) {
                    carlifeWidget = CarLifeWightView(mContext)
                }
                linearLayout.addView(carlifeWidget!!.getView())
            }
            4 -> {
                if (clockWidget == null) {
                    clockWidget = ClockWidgetView(mContext)
                }
                linearLayout.addView(clockWidget!!.getView())
            }
            5 -> {
                if (btPhoneWidget == null) {
                    btPhoneWidget = BtPhoneWightView(mContext)
                }
                linearLayout.addView(btPhoneWidget!!.getView())
            }
            6 -> {
                if (mDriverTalkWidget == null) {
                    mDriverTalkWidget = DriverTalkWidgetView(mContext)
                }
                linearLayout.addView(mDriverTalkWidget!!.getView())
            }
        }
    }

    fun onWidgetControlCreate(wightShowFirst: Int, wightShowSecond: Int) {
        LogUtils.d(TAG, "onWidgetControlCreate() : wightShowFirst == $wightShowFirst , wightShowSecond == $wightShowSecond")
        onFirstWidgetChanged(wightShowFirst)
        onSecondWidgetChanged(wightShowSecond)
    }

    fun onWidgetControlStart(index: Int, wightShow: Int) {
        LogUtils.i(TAG, "onWidgetControlStart() wightShow is  == $wightShow")
        when (index) {
            0 -> mCurFirstIndex = wightShow
            1 -> mCurSecondIndex = wightShow
        }
        when (wightShow) {
            0 -> musicWidget?.registLisenter(presenter)
            1 -> weatherWidget?.registLisenter(presenter)
            2 -> driveMsgWidget?.onStart()
            3 -> {
                carlifeWidget?.onStart()
                carlifeWidget?.registLisenter(presenter)
            }
            4 -> clockWidget?.onStart()
            5 -> btPhoneWidget?.registLisenter(presenter)
            6 -> mDriverTalkWidget?.registLisenter(presenter)
        }
    }

    fun onWidgetControlResume(wightShow: Int) {
        LogUtils.i(TAG, "onWidgetControlResume() ")
        when (wightShow) {
            0 -> if (!mbFirstStart) {
                saveMusicStatus(true)
            }
            4 -> clockWidget?.onResume()
            5 -> btPhoneWidget?.onResume()
            6 -> {
                mDriverTalkWidget?.onResume()
                if (!mbFirstStart) {
                    saveDriverTalkStatus(true)
                }
            }
        }
    }

    fun finishedCreate() {
        mbFirstStart = false
    }

    fun onWindowFocusChanged(wightShow: Int, hasFocus: Boolean) {
        LogUtils.i(TAG, "onWindowFocusChanged: ")
        when (wightShow) {
            0 -> if (mbFirstStart && hasFocus) {
                saveMusicStatus(true)
            }
            6 -> if (mbFirstStart && hasFocus) {
                saveDriverTalkStatus(true)
            }
        }
    }

    fun onWidgetControlPause(wightShow: Int) {
        when (wightShow) {
            0 -> if (musicWidget != null) {
                saveMusicStatus(false)
            }
            6 -> if (mDriverTalkWidget != null) {
                saveDriverTalkStatus(false)
            }
        }
    }

    fun onWidgetControlStop(wightShow: Int) {
        LogUtils.i(TAG, "onWidgetControlStop() wightShow is  == $wightShow")
        when (wightShow) {
            0 -> if (musicWidget != null) {
                saveMusicStatus(false)
            }
            6 -> if (mDriverTalkWidget != null) {
                saveDriverTalkStatus(false)
            }
        }
    }

    fun onWidgetControlDestory(wightShow: Int) {
        LogUtils.i(TAG, "onWidgetControlDestory() wightShow is  == $wightShow")
        when (wightShow) {
            0 -> musicWidget?.unRegistLisenter(presenter)
            1 -> weatherWidget?.unRegistLisenter(presenter)
            3 -> carlifeWidget?.unRegistLisenter(presenter)
            4 -> clockWidget?.onStop()
            5 -> btPhoneWidget?.unRegistLisenter(presenter)
        }
    }

    fun onFirstWidgetChanged(wightShowFirst: Int) {
        mCurFirstIndex = wightShowFirst
        LogUtils.d(TAG, "onFirstWidgetChanged() wightShowFirst == $wightShowFirst")
        if (1 == wightShowFirst) {
            weatherWidget!!.registLisenter(presenter)
            weatherWidget!!.onCreate()
            return
        }
        if (4 == wightShowFirst && clockWidget != null && !clockWidget!!.isCreated()) {
            clockWidget!!.onCreate()
            clockWidget!!.onResume()
            return
        }
        if (wightShowFirst == 0) {
            musicWidget?.registLisenter(presenter)
            return
        }
        if (5 == wightShowFirst) {
            btPhoneWidget?.registLisenter(presenter)
            return
        }
        if (3 == wightShowFirst) {
            carlifeWidget?.onStart()
            carlifeWidget?.registLisenter(presenter)
            return
        }
        if (2 == wightShowFirst) {
            driveMsgWidget?.onStart()
        } else if (6 == wightShowFirst && mDriverTalkWidget != null) {
            mDriverTalkWidget!!.registLisenter(presenter)
        }
    }

    fun onSecondWidgetChanged(wightShowSecond: Int) {
        mCurSecondIndex = wightShowSecond
        LogUtils.d(TAG, "onSecondWidgetChanged() wightShowSecond == $wightShowSecond")
        if (1 == wightShowSecond) {
            weatherWidget!!.registLisenter(presenter)
            weatherWidget!!.onCreate()
        } else if (4 == wightShowSecond && clockWidget != null && !clockWidget!!.isCreated()) {
            clockWidget!!.onCreate()
            clockWidget!!.onResume()
        } else if (wightShowSecond == 0) {
            musicWidget?.registLisenter(presenter)
        } else if (5 == wightShowSecond) {
            btPhoneWidget?.registLisenter(presenter)
        } else if (3 == wightShowSecond) {
            carlifeWidget?.onStart()
            carlifeWidget?.registLisenter(presenter)
        } else if (2 == wightShowSecond) {
            driveMsgWidget?.onStart()
        } else if (6 == wightShowSecond && mDriverTalkWidget != null) {
            mDriverTalkWidget!!.registLisenter(presenter)
        }
        if (4 != mCurFirstIndex && 4 != mCurSecondIndex && clockWidget != null && clockWidget!!.isCreated()) {
            clockWidget!!.onDestroy()
            clockWidget = null
        }
        if (1 != mCurFirstIndex && 1 != mCurSecondIndex && weatherWidget != null) {
            weatherWidget!!.unRegistLisenter(presenter)
            weatherWidget!!.onDestroy()
            weatherWidget = null
        }
        if (mCurFirstIndex != 0 && mCurSecondIndex != 0) {
            saveMusicStatus(false)
            if (musicWidget != null) {
                musicWidget!!.unRegistLisenter(presenter)
                musicWidget = null
            }
        }
        if (6 != mCurFirstIndex && 6 != mCurSecondIndex) {
            saveDriverTalkStatus(false)
            if (mDriverTalkWidget != null) {
                mDriverTalkWidget!!.unRegistLisenter(presenter)
                mDriverTalkWidget = null
            }
        }
        if (5 != mCurFirstIndex && 5 != mCurSecondIndex && btPhoneWidget != null) {
            btPhoneWidget!!.unRegistLisenter(presenter)
            btPhoneWidget = null
        }
        if (3 != mCurFirstIndex && 3 != mCurSecondIndex && carlifeWidget != null) {
            carlifeWidget!!.unRegistLisenter(presenter)
            carlifeWidget = null
        }
        if (2 != mCurFirstIndex && 2 != mCurSecondIndex && driveMsgWidget != null) {
            driveMsgWidget!!.onStop()
            driveMsgWidget = null
        }
        if (mCurFirstIndex == 0 || 5 == mCurFirstIndex || 3 == mCurFirstIndex || mCurSecondIndex == 0 || 5 == mCurSecondIndex || 3 == mCurSecondIndex) {
            presenter.getCurrentData()
        } else {
            saveMusicStatus(false)
        }
    }

    private inner class MyLanguageLisenter : LanguageManager.LanguageLisenter {
        override fun onLanguageChange() {
            LogUtils.d(TAG, "MyLanguageLisenter onLanguageChange()")
            weatherWidget?.onWidgetLanguageChanged()
            clockWidget?.onWidgetLanguageChanged()
            musicWidget?.onWidgetLanguageChanged()
            btPhoneWidget?.onWidgetLanguageChanged()
            carlifeWidget?.onWidgetLanguageChanged()
            driveMsgWidget?.onWidgetLanguageChanged()
            mDriverTalkWidget?.onWidgetLanguageChanged()
        }
    }

    private fun readSystemSettingsDatas() {
        try {
            mbMusicIsFront = Settings.System.getInt(mContext.contentResolver, LauncherApplication.MUSIC_WIDGET_FRONT) == 1
        } catch (e: Settings.SettingNotFoundException) {
            e.printStackTrace()
        }
        if (LauncherUtils.isDriverTalkEnabled()) {
            try {
                mbDriverTalkIsFront = Settings.System.getInt(mContext.contentResolver, LauncherApplication.DRIVERTALK_WIDGET_FRONT) == 1
            } catch (e: Settings.SettingNotFoundException) {
                e.printStackTrace()
            }
        }
        LogUtils.d(TAG, "readSystemSettingsDatas() -> mbMusicIsFront:$mbMusicIsFront, mbDriverTalkIsFront:$mbDriverTalkIsFront")
    }

    private fun saveMusicStatus(bIsFront: Boolean) {
        LogUtils.d(TAG, "saveMusicStatus($bIsFront) -> Thread.getId():" + Thread.currentThread().id)
        if (mbMusicIsFront != bIsFront) {
            if (LauncherApplication.getInstance() != null) {
                LauncherApplication.getInstance()!!.saveMusicWidgetFront(LauncherApplication.MUSIC_WIDGET_FRONT, if (bIsFront) 1 else 0)
            }
            mbMusicIsFront = bIsFront
        } else {
            LogUtils.d(TAG, "saveMusicStatus(...) -> mbMusicIsFront == bIsFront : $bIsFront")
        }
    }

    private fun saveDriverTalkStatus(bIsFront: Boolean) {
        LogUtils.d(TAG, "saveDriverTalkStatus($bIsFront) +++")
        if (mbDriverTalkIsFront != bIsFront) {
            if (LauncherApplication.getInstance() != null) {
                LauncherApplication.getInstance()!!.saveDriverTalkWidgetFront(LauncherApplication.DRIVERTALK_WIDGET_FRONT, if (bIsFront) 1 else 0)
            }
            mbDriverTalkIsFront = bIsFront
        } else {
            LogUtils.d(TAG, "saveDriverTalkStatus(...) -> mbDriverTalkIsFront == bIsFront : $bIsFront")
        }
    }

    companion object {
        private const val TAG = "WidgetControl"
    }
}
