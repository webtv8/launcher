package com.hsae.d531mc.launcher.ui.view.widgetview
import com.hsae.d531mc.launcher.core.AppState
import com.hsae.d531mc.launcher.core.utils.LanguageManager
import com.hsae.d531mc.launcher.ui.presenter.LauncherPresenter
import com.hsae.d531mc.launcher.ui.utils.LauncherUtils
import com.hsae.d531mc.launcher.core.utils.LogUtils
import android.content.Context
import android.provider.Settings
import android.widget.LinearLayout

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

    fun initWidgetView(firstLayout: LinearLayout, secondLayout: LinearLayout, firstShow: Int, secondShow: Int) {
        addWidgetToLayout(firstLayout, firstShow)
        addWidgetToLayout(secondLayout, secondShow)
        mCurFirstIndex = firstShow
        mCurSecondIndex = secondShow
    }

    private fun addWidgetToLayout(linearLayout: LinearLayout, widgetIndex: Int) {
        when (widgetIndex) {
            0 -> {
                if (musicWidget == null) {
                    musicWidget = MusicWidgetView(mContext)
                }
                linearLayout.addView(musicWidget!!.getView())
            }
            1 -> {
                if (weatherWidget == null) {
                    weatherWidget = WeatherWidgetView(mContext)
                }
                linearLayout.addView(weatherWidget!!.getView())
            }
            2 -> {
                if (driveMsgWidget == null) {
                    driveMsgWidget = DriveMsgWidgetView(mContext)
                }
                linearLayout.addView(driveMsgWidget!!.getView())
            }
            3 -> {
                if (carlifeWidget == null) {
                    carlifeWidget = CarLifeWidgetView(mContext)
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
                    btPhoneWidget = BtPhoneWidgetView(mContext)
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

    fun onWidgetControlCreate(widgetShowFirst: Int, widgetShowSecond: Int) {
        LogUtils.d(TAG, "onWidgetControlCreate() : widgetShowFirst == $widgetShowFirst , widgetShowSecond == $widgetShowSecond")
        onFirstWidgetChanged(widgetShowFirst)
        onSecondWidgetChanged(widgetShowSecond)
    }

    fun onWidgetControlStart(index: Int, widgetShow: Int) {
        LogUtils.i(TAG, "onWidgetControlStart() widgetShow is  == $widgetShow")
        when (index) {
            0 -> mCurFirstIndex = widgetShow
            1 -> mCurSecondIndex = widgetShow
        }
        when (widgetShow) {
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

    fun onWidgetControlResume(widgetShow: Int) {
        LogUtils.i(TAG, "onWidgetControlResume() ")
        when (widgetShow) {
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

    fun onWindowFocusChanged(widgetShow: Int, hasFocus: Boolean) {
        LogUtils.i(TAG, "onWindowFocusChanged: ")
        when (widgetShow) {
            0 -> if (mbFirstStart && hasFocus) {
                saveMusicStatus(true)
            }
            6 -> if (mbFirstStart && hasFocus) {
                saveDriverTalkStatus(true)
            }
        }
    }

    fun onWidgetControlPause(widgetShow: Int) {
        when (widgetShow) {
            0 -> if (musicWidget != null) {
                saveMusicStatus(false)
            }
            6 -> if (mDriverTalkWidget != null) {
                saveDriverTalkStatus(false)
            }
        }
    }

    fun onWidgetControlStop(widgetShow: Int) {
        LogUtils.i(TAG, "onWidgetControlStop() widgetShow is  == $widgetShow")
        when (widgetShow) {
            0 -> if (musicWidget != null) {
                saveMusicStatus(false)
            }
            6 -> if (mDriverTalkWidget != null) {
                saveDriverTalkStatus(false)
            }
        }
    }

    fun onWidgetControlDestory(widgetShow: Int) {
        LogUtils.i(TAG, "onWidgetControlDestory() widgetShow is  == $widgetShow")
        when (widgetShow) {
            0 -> musicWidget?.unRegistLisenter(presenter)
            1 -> weatherWidget?.unRegistLisenter(presenter)
            3 -> carlifeWidget?.unRegistLisenter(presenter)
            4 -> clockWidget?.onStop()
            5 -> btPhoneWidget?.unRegistLisenter(presenter)
        }
    }

    fun onFirstWidgetChanged(widgetShowFirst: Int) {
        mCurFirstIndex = widgetShowFirst
        LogUtils.d(TAG, "onFirstWidgetChanged() widgetShowFirst == $widgetShowFirst")
        if (1 == widgetShowFirst) {
            weatherWidget!!.registLisenter(presenter)
            weatherWidget!!.onCreate()
            return
        }
        if (4 == widgetShowFirst && clockWidget != null && !clockWidget!!.isCreated()) {
            clockWidget!!.onCreate()
            clockWidget!!.onResume()
            return
        }
        if (widgetShowFirst == 0) {
            musicWidget?.registLisenter(presenter)
            return
        }
        if (5 == widgetShowFirst) {
            btPhoneWidget?.registLisenter(presenter)
            return
        }
        if (3 == widgetShowFirst) {
            carlifeWidget?.onStart()
            carlifeWidget?.registLisenter(presenter)
            return
        }
        if (2 == widgetShowFirst) {
            driveMsgWidget?.onStart()
        } else if (6 == widgetShowFirst && mDriverTalkWidget != null) {
            mDriverTalkWidget!!.registLisenter(presenter)
        }
    }

    fun onSecondWidgetChanged(widgetShowSecond: Int) {
        mCurSecondIndex = widgetShowSecond
        LogUtils.d(TAG, "onSecondWidgetChanged() widgetShowSecond == $widgetShowSecond")
        if (1 == widgetShowSecond) {
            weatherWidget!!.registLisenter(presenter)
            weatherWidget!!.onCreate()
        } else if (4 == widgetShowSecond && clockWidget != null && !clockWidget!!.isCreated()) {
            clockWidget!!.onCreate()
            clockWidget!!.onResume()
        } else if (widgetShowSecond == 0) {
            musicWidget?.registLisenter(presenter)
        } else if (5 == widgetShowSecond) {
            btPhoneWidget?.registLisenter(presenter)
        } else if (3 == widgetShowSecond) {
            carlifeWidget?.onStart()
            carlifeWidget?.registLisenter(presenter)
        } else if (2 == widgetShowSecond) {
            driveMsgWidget?.onStart()
        } else if (6 == widgetShowSecond && mDriverTalkWidget != null) {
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
            mbMusicIsFront = Settings.System.getInt(mContext.contentResolver, AppState.MUSIC_WIDGET_FRONT) == 1
        } catch (e: Settings.SettingNotFoundException) {
            e.printStackTrace()
        }
        if (LauncherUtils.isDriverTalkEnabled()) {
            try {
                mbDriverTalkIsFront = Settings.System.getInt(mContext.contentResolver, AppState.DRIVERTALK_WIDGET_FRONT) == 1
            } catch (e: Settings.SettingNotFoundException) {
                e.printStackTrace()
            }
        }
        LogUtils.d(TAG, "readSystemSettingsDatas() -> mbMusicIsFront:$mbMusicIsFront, mbDriverTalkIsFront:$mbDriverTalkIsFront")
    }

    private fun saveMusicStatus(bIsFront: Boolean) {
        LogUtils.d(TAG, "saveMusicStatus($bIsFront) -> Thread.getId():" + Thread.currentThread().id)
        if (mbMusicIsFront != bIsFront) {
            if (AppState.app != null) {
                AppState.app.saveMusicWidgetFront(AppState.MUSIC_WIDGET_FRONT, if (bIsFront) 1 else 0)
            }
            mbMusicIsFront = bIsFront
        } else {
            LogUtils.d(TAG, "saveMusicStatus(...) -> mbMusicIsFront == bIsFront : $bIsFront")
        }
    }

    private fun saveDriverTalkStatus(bIsFront: Boolean) {
        LogUtils.d(TAG, "saveDriverTalkStatus($bIsFront) +++")
        if (mbDriverTalkIsFront != bIsFront) {
            if (AppState.app != null) {
                AppState.app.saveDriverTalkWidgetFront(AppState.DRIVERTALK_WIDGET_FRONT, if (bIsFront) 1 else 0)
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
