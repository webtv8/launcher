package com.hsae.d531mc.launcher.slideing

import android.app.Activity
import android.os.Bundle
import android.view.DragEvent
import android.view.View
import android.widget.AdapterView
import android.widget.GridView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ListAdapter
import android.widget.TextView
import com.hsae.autosdk.settings.AutoSettings
import com.hsae.d531mc.launcher.ActivityManagerUtils
import com.hsae.d531mc.launcher.LauncherActivity
import com.hsae.d531mc.launcher.LauncherApplication
import com.hsae.d531mc.launcher.R
import com.hsae.d531mc.launcher.adapter.WidgetGridAdapter
import com.hsae.d531mc.launcher.eventtools.HomeIconSelectedEvent
import com.hsae.d531mc.launcher.eventtools.ThemeChangeEvent
import com.hsae.d531mc.launcher.utils.LauncherUtils
import com.hsae.d531mc.launcher.utils.LogUtils
import com.hsae.d531mc.launcher.utils.SharedHelper
import de.greenrobot.event.EventBus
import de.greenrobot.event.Subscribe
import de.greenrobot.event.ThreadMode
import java.util.ArrayList
import java.util.HashMap
import java.util.Locale

class WidgetSlidingChoose : Activity() {
    private var DEFAULT_FIRST_BG: Int = 0
    private var DEFAULT_SECOND_BG: Int = 0
    private var TEMPORARY_BG: Int = 0
    private var adapter: WidgetGridAdapter? = null
    private var currentPosition: Int = 0
    private var currentView: View? = null
    private var currentX: Float = 0.toFloat()
    private var currentY: Float = 0.toFloat()
    private var dataMap: MutableMap<Int, Int>? = null
    private var gridView: GridView? = null
    private var ivBack: ImageView? = null
    private var ivFirstWidget: ImageView? = null
    private var ivSecondWidget: ImageView? = null
    private var ivTitleIcon: ImageView? = null
    private var mListWidget: MutableList<Int>? = null
    private var rlSelectedBg: LinearLayout? = null
    private var rlWidgetBg: LinearLayout? = null
    private var sharedHelper: SharedHelper? = null
    private var tvTitletitle: TextView? = null

    private var FIRST_LEFT_MARGIN = 162
    private var FIRST_RIGHT_MARGIN = 362
    private var SECOND_LEFT_MARGIN = 630
    private var SECOND_RIGHT_MARGIN = 830
    private var WIDGET_BOTTOM_MARGIN = 220
    private var WIDGET_TOP_MARGIN = 40
    private val GRID_FIRST_DATA = "grid_first_data"
    private val GRID_SECOND_DATA = "grid_second_data"
    private val GRID_THREE_DATA = "grid_third_data"
    private val GRID_FOUR_DATA = "grid_four_data"
    private val GRID_FIVE_DATA = "grid_five_data"
    private var dataMapPositionZero = 0
    private var dataMapPositionOne = 1
    private var dataMapPositionTwo = 2
    private var dataMapPositionThree = 3
    private var dataMapPositionFour = 4
    private var dataMapPositionFive = 5
    private var dataMapPositionSix = 6
    private var hasChanged = false

    private val mRunnableDragCancel = Runnable {
        if (currentView != null) {
            val viewHolderview = currentView!!.tag as WidgetGridAdapter.ViewHolder
            if (viewHolderview.widgetBg!!.visibility != View.GONE) {
                LogUtils.d(TAG, "mRunnableDragCancel() -> widgetBg.setVisibility(View.GONE)!")
                viewHolderview.widgetBg!!.visibility = View.GONE
                startBeep()
            }
        }
    }

    private val myOnDragListener = View.OnDragListener { view, dragEvent ->
        val action = dragEvent.action
        when (action) {
            DragEvent.ACTION_DRAG_STARTED -> {
                LogUtils.d(TAG, "OnDragListener(...) -> 开始拖拽,currentTimeMillis：" + System.currentTimeMillis())
                if (LauncherApplication.getHandler() != null) {
                    LauncherApplication.getHandler()!!.removeCallbacks(mRunnableDragCancel)
                }
                startBeep()
                true
            }
            DragEvent.ACTION_DRAG_LOCATION -> {
                currentX = dragEvent.x
                currentY = dragEvent.y
                true
            }
            DragEvent.ACTION_DROP -> {
                LogUtils.d(TAG, "释放拖拽的view")
                if (currentX > FIRST_LEFT_MARGIN && currentX < FIRST_RIGHT_MARGIN && currentY < WIDGET_BOTTOM_MARGIN && currentY > WIDGET_TOP_MARGIN) {
                    LogUtils.d(TAG, "释放在FirstWidgert")
                    TEMPORARY_BG = DEFAULT_FIRST_BG
                    DEFAULT_FIRST_BG = mListWidget!![currentPosition]
                    ivFirstWidget!!.setBackgroundResource(dataMap!![DEFAULT_FIRST_BG]!!)
                    mListWidget!![currentPosition] = TEMPORARY_BG
                    adapter!!.notifyDataSetChanged()
                    hasChanged = true
                } else if (currentX > SECOND_LEFT_MARGIN && currentX < SECOND_RIGHT_MARGIN && currentY < WIDGET_BOTTOM_MARGIN && currentY > WIDGET_TOP_MARGIN) {
                    LogUtils.d(TAG, "释放在SecondWidgert")
                    TEMPORARY_BG = DEFAULT_SECOND_BG
                    DEFAULT_SECOND_BG = mListWidget!![currentPosition]
                    ivSecondWidget!!.setBackgroundResource(dataMap!![DEFAULT_SECOND_BG]!!)
                    mListWidget!![currentPosition] = TEMPORARY_BG
                    adapter!!.notifyDataSetChanged()
                    hasChanged = true
                } else {
                    LogUtils.d(TAG, "do nothing")
                }
                true
            }
            DragEvent.ACTION_DRAG_ENDED -> {
                LogUtils.d(TAG, "结束拖拽")
                if (currentView != null) {
                    val viewHolderview = currentView!!.tag as WidgetGridAdapter.ViewHolder
                    if (viewHolderview.widgetBg!!.visibility != View.GONE) {
                        LogUtils.d(TAG, "myOnDragListener() -> widgetBg.setVisibility(View.GONE)!")
                        viewHolderview.widgetBg!!.visibility = View.GONE
                    }
                }
                startBeep()
                true
            }
            DragEvent.ACTION_DRAG_ENTERED -> {
                LogUtils.d(TAG, "拖拽的view进入监听的view时")
                true
            }
            DragEvent.ACTION_DRAG_EXITED -> {
                LogUtils.d(TAG, "拖拽的view离开监听的view时")
                true
            }
            else -> true
        }
    }

    private val myOnclickLisenter = View.OnClickListener { view ->
        when (view.id) {
            R.id.iv_custome_title_back -> finish()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.widget_sliding_layout)
        sharedHelper = SharedHelper(this)
        mListWidget = ArrayList()
        dataMap = HashMap()
        initMap()
        initData()
        initView()
        ActivityManagerUtils.getInstance().registerActivity(this)
        EventBus.getDefault().register(this)
    }

    private fun initMap() {
        val bDriverTalkEnabled = LauncherUtils.isDriverTalkEnabled()
        LogUtils.d(TAG, "initMap() -> bDriverTalkEnabled == $bDriverTalkEnabled")
        val language = resources.configuration.locale.language
        if (LauncherUtils.isAvcDevice()) {
            if (language.endsWith("zh")) {
                dataMap!![dataMapPositionZero] = R.drawable.widget_sliding_music
                dataMap!![dataMapPositionOne] = R.drawable.widget_sliding_weather
                if (LauncherUtils.isNuflCar()) {
                    dataMap!![dataMapPositionTwo] = R.drawable.widget_sliding_drive_message_nu
                } else {
                    dataMap!![dataMapPositionTwo] = R.drawable.widget_sliding_drive_message
                }
                dataMap!![dataMapPositionThree] = R.drawable.widget_sliding_carlife_avc
                dataMap!![dataMapPositionFour] = R.drawable.widget_sliding_clock
                dataMap!![dataMapPositionFive] = R.drawable.widget_sliding_bt_phone
                if (bDriverTalkEnabled) {
                    dataMap!![dataMapPositionSix] = R.drawable.widget_sliding_driver_talk
                }
            } else {
                dataMap!![dataMapPositionZero] = R.drawable.widget_sliding_music_en
                dataMap!![dataMapPositionOne] = R.drawable.widget_sliding_weather_en
                if (LauncherUtils.isNuflCar()) {
                    dataMap!![dataMapPositionTwo] = R.drawable.widget_sliding_drive_message_nu_en
                } else {
                    dataMap!![dataMapPositionTwo] = R.drawable.widget_sliding_drive_message_en
                }
                dataMap!![dataMapPositionThree] = R.drawable.widget_sliding_carlife_avc_en
                dataMap!![dataMapPositionFour] = R.drawable.widget_sliding_clock_en
                dataMap!![dataMapPositionFive] = R.drawable.widget_sliding_bt_phone_en
                if (bDriverTalkEnabled) {
                    dataMap!![dataMapPositionSix] = R.drawable.widget_sliding_driver_talk_en
                }
            }
        } else {
            if (language.endsWith("zh")) {
                dataMap!![dataMapPositionZero] = R.drawable.widget_sliding_music
                dataMap!![dataMapPositionOne] = R.drawable.widget_sliding_weather
                if (LauncherUtils.isNuflCar()) {
                    dataMap!![dataMapPositionTwo] = R.drawable.widget_sliding_drive_message_nu
                } else {
                    dataMap!![dataMapPositionTwo] = R.drawable.widget_sliding_drive_message
                }
                dataMap!![dataMapPositionThree] = R.drawable.widget_sliding_carlife
                dataMap!![dataMapPositionFour] = R.drawable.widget_sliding_clock
                dataMap!![dataMapPositionFive] = R.drawable.widget_sliding_bt_phone
                if (bDriverTalkEnabled) {
                    dataMap!![dataMapPositionSix] = R.drawable.widget_sliding_driver_talk
                }
            } else {
                dataMap!![dataMapPositionZero] = R.drawable.widget_sliding_music_en
                dataMap!![dataMapPositionOne] = R.drawable.widget_sliding_weather_en
                if (LauncherUtils.isNuflCar()) {
                    dataMap!![dataMapPositionTwo] = R.drawable.widget_sliding_drive_message_nu_en
                } else {
                    dataMap!![dataMapPositionTwo] = R.drawable.widget_sliding_drive_message_en
                }
                dataMap!![dataMapPositionThree] = R.drawable.widget_sliding_carlife_en
                dataMap!![dataMapPositionFour] = R.drawable.widget_sliding_clock_en
                dataMap!![dataMapPositionFive] = R.drawable.widget_sliding_bt_phone_en
                if (bDriverTalkEnabled) {
                    dataMap!![dataMapPositionSix] = R.drawable.widget_sliding_driver_talk_en
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        LogUtils.i(TAG, "onResume()")
    }

    private fun initData() {
        val bDriverTalkEnabled = LauncherUtils.isDriverTalkEnabled()
        val bAvcDevice = LauncherUtils.isAvcDevice()
        LogUtils.d(TAG, "initData() -> bDriverTalkEnabled == $bDriverTalkEnabled,bAvcDevice == $bAvcDevice")
        val list = ArrayList<Int>()
        list.clear()
        list.add(getSelectorData(LauncherUtils.SELECTOR_FIRST_DATA, true))
        list.add(getSelectorData(LauncherUtils.SELECTOR_SECOND_DATA, true))
        list.add(getSelectorData(GRID_FIRST_DATA, true))
        list.add(getSelectorData(GRID_SECOND_DATA, true))
        if (bAvcDevice) {
            if (bDriverTalkEnabled) {
                list.add(getSelectorData(GRID_THREE_DATA, true))
            }
        } else {
            list.add(getSelectorData(GRID_THREE_DATA, true))
            list.add(getSelectorData(GRID_FOUR_DATA, true))
            if (bDriverTalkEnabled) {
                list.add(getSelectorData(GRID_FIVE_DATA, true))
            }
        }
        DEFAULT_FIRST_BG = getSelectorData(LauncherUtils.SELECTOR_FIRST_DATA, false)
        DEFAULT_SECOND_BG = getSelectorData(LauncherUtils.SELECTOR_SECOND_DATA, false)
        if (!bDriverTalkEnabled) {
            if (DEFAULT_FIRST_BG == dataMapPositionSix) {
                DEFAULT_FIRST_BG = getSelectorData(LauncherUtils.SELECTOR_FIRST_DATA, true)
                LogUtils.d(TAG, "initData() -> DEFAULT_FIRST_BG set default!")
            }
            if (DEFAULT_SECOND_BG == dataMapPositionSix) {
                DEFAULT_SECOND_BG = getSelectorData(LauncherUtils.SELECTOR_SECOND_DATA, true)
                LogUtils.d(TAG, "initData() -> SELECTOR_SECOND_DATA set default!")
            }
        }
        var iData = getSelectorData(GRID_FIRST_DATA, false)
        if (!mListWidget!!.contains(iData)) {
            mListWidget!!.add(iData)
        } else {
            LogUtils.e(TAG, "initData() -> mListWidget.contains(GRID_FIRST_DATA)!")
        }
        iData = getSelectorData(GRID_SECOND_DATA, false)
        if (!mListWidget!!.contains(iData)) {
            mListWidget!!.add(iData)
        } else {
            LogUtils.e(TAG, "initData() -> mListWidget.contains(GRID_SECOND_DATA)!")
        }
        if (!bAvcDevice) {
            var iData3 = getSelectorData(GRID_THREE_DATA, false)
            if (!mListWidget!!.contains(iData3)) {
                mListWidget!!.add(iData3)
            } else {
                LogUtils.e(TAG, "initData() -> mListWidget.contains(GRID_THREE_DATA)!")
            }
            iData3 = getSelectorData(GRID_FOUR_DATA, false)
            if (!mListWidget!!.contains(iData3)) {
                mListWidget!!.add(iData3)
            } else {
                LogUtils.e(TAG, "initData() -> mListWidget.contains(GRID_FOUR_DATA)!")
            }
            if (bDriverTalkEnabled) {
                val iData5 = getSelectorData(GRID_FIVE_DATA, false)
                if (!mListWidget!!.contains(iData5)) {
                    mListWidget!!.add(iData5)
                } else {
                    LogUtils.e(TAG, "initData() -> mListWidget.contains(GRID_FIVE_DATA)! avnt version!")
                }
            }
        } else if (bDriverTalkEnabled) {
            val iData6 = getSelectorData(GRID_THREE_DATA, false)
            if (!mListWidget!!.contains(iData6)) {
                mListWidget!!.add(iData6)
            } else {
                LogUtils.e(TAG, "initData() -> mListWidget.contains(GRID_THREE_DATA)! avc version!")
            }
        }
        var bChanged = false
        if (mListWidget!!.contains(DEFAULT_FIRST_BG)) {
            mListWidget!!.remove(Integer.valueOf(DEFAULT_FIRST_BG))
            bChanged = true
        }
        if (!bChanged && mListWidget!!.contains(DEFAULT_SECOND_BG)) {
            mListWidget!!.remove(Integer.valueOf(DEFAULT_SECOND_BG))
            bChanged = true
        }
        if (bAvcDevice) {
            if (!bChanged && mListWidget!!.contains(dataMapPositionOne)) {
                mListWidget!!.remove(Integer.valueOf(dataMapPositionOne))
                bChanged = true
            }
            if (!bChanged && mListWidget!!.contains(dataMapPositionTwo)) {
                mListWidget!!.remove(Integer.valueOf(dataMapPositionOne))
                bChanged = true
            }
            if (!bChanged && (DEFAULT_FIRST_BG == dataMapPositionOne || DEFAULT_SECOND_BG == dataMapPositionOne)) {
                bChanged = true
            }
            if (!bChanged && (DEFAULT_FIRST_BG == dataMapPositionTwo || DEFAULT_SECOND_BG == dataMapPositionTwo)) {
                bChanged = true
            }
        }
        if (bChanged || list.size - 2 != mListWidget!!.size || DEFAULT_FIRST_BG == DEFAULT_SECOND_BG) {
            LogUtils.w(TAG, "initData() -> Data abnormity!")
            DEFAULT_FIRST_BG = list[0]
            DEFAULT_SECOND_BG = list[1]
            mListWidget!!.clear()
            for (i in 2 until list.size) {
                mListWidget!!.add(list[i])
                LogUtils.w(TAG, "initData() -> mListWidget.add( $i )!")
            }
            list.clear()
            hasChanged = true
        }
    }

    private fun initView() {
        ivTitleIcon = findViewById(R.id.iv_custome_icon) as ImageView
        tvTitletitle = findViewById(R.id.tv_custome_title) as TextView
        if (LauncherActivity.themeTag == 0) {
            ivTitleIcon!!.setBackgroundResource(R.drawable.all_menu_edit1)
        } else if (LauncherActivity.themeTag == 1) {
            ivTitleIcon!!.setBackgroundResource(R.drawable.all_menu_edit2)
        } else {
            ivTitleIcon!!.setBackgroundResource(R.drawable.all_menu_edit3)
        }
        ivFirstWidget = findViewById(R.id.im_first_widget) as ImageView
        ivSecondWidget = findViewById(R.id.im_second_widget) as ImageView
        ivBack = findViewById(R.id.iv_custome_title_back) as ImageView
        gridView = findViewById(R.id.widget_gride) as GridView
        rlWidgetBg = findViewById(R.id.rl_widget_sliding) as LinearLayout
        rlSelectedBg = findViewById(R.id.rl_selected_bg) as LinearLayout
        tvTitletitle!!.setText(R.string.select_widget)
        ivFirstWidget!!.setBackgroundResource(dataMap!![DEFAULT_FIRST_BG]!!)
        ivSecondWidget!!.setBackgroundResource(dataMap!![DEFAULT_SECOND_BG]!!)
        ivBack!!.setOnClickListener(myOnclickLisenter)
        rlSelectedBg!!.setOnDragListener(myOnDragListener)
        adapter = WidgetGridAdapter(this, mListWidget!!, dataMap!!)
        gridView!!.setAdapter(adapter as ListAdapter)
        gridView!!.setOnItemLongClickListener(AdapterView.OnItemLongClickListener { adapterView, view, i, l ->
            LogUtils.d(TAG, "onItemLongClick(...) -> currentPosition:$i,currentTimeMillis：" + System.currentTimeMillis())
            val shadowBuilder = View.DragShadowBuilder(view)
            view.startDrag(null, shadowBuilder, null, 0)
            if (view != null) {
                currentView = view
                val viewHolderview = view.tag as WidgetGridAdapter.ViewHolder
                viewHolderview.widgetBg!!.visibility = View.VISIBLE
                if (LauncherApplication.getHandler() != null) {
                    LauncherApplication.getHandler()!!.postDelayed(mRunnableDragCancel, 200L)
                }
            }
            currentPosition = i
            true
        })
    }

    override fun onPause() {
        super.onPause()
        LogUtils.i(TAG, "onPause()")
    }

    override fun onStop() {
        super.onStop()
        LogUtils.i(TAG, "onStop()")
        if (hasChanged) {
            saveSelectorData(DEFAULT_FIRST_BG, DEFAULT_SECOND_BG)
            saveGridData(mListWidget)
            EventBus.getDefault().post(HomeIconSelectedEvent(false, false, true))
            hasChanged = false
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        LogUtils.i(TAG, "onDestroy()")
        dataMap = null
        ActivityManagerUtils.getInstance().unRegisterActivity(this)
        if (LauncherApplication.getHandler() != null) {
            LauncherApplication.getHandler()!!.removeCallbacks(mRunnableDragCancel)
        }
        EventBus.getDefault().unregister(this)
    }

    private fun saveGridData(list: List<Int>?) {
        if (list == null) {
            LogUtils.w(TAG, "saveGridData() -> mListWidget == null!")
            return
        }
        var i = 0
        while (i < list.size) {
            val bCommit = i == list.size - 1
            when (i) {
                0 -> sharedHelper!!.setIntSharedPreferences(GRID_FIRST_DATA, list[i], bCommit)
                1 -> sharedHelper!!.setIntSharedPreferences(GRID_SECOND_DATA, list[i], bCommit)
                2 -> sharedHelper!!.setIntSharedPreferences(GRID_THREE_DATA, list[i], bCommit)
                3 -> sharedHelper!!.setIntSharedPreferences(GRID_FOUR_DATA, list[i], bCommit)
                4 -> sharedHelper!!.setIntSharedPreferences(GRID_FIVE_DATA, list[i], bCommit)
                else -> LogUtils.d(TAG, "saveGridData() -> default grid[$i] == " + list[i])
            }
            LogUtils.d(TAG, "saveGridData() -> grid[$i] == " + list[i])
            i++
        }
    }

    private fun saveSelectorData(arg0: Int, arg1: Int) {
        LogUtils.d(TAG, "saveSelectorData()")
        sharedHelper!!.setIntSharedPreferences(LauncherUtils.SELECTOR_FIRST_DATA, arg0, false)
        sharedHelper!!.setIntSharedPreferences(LauncherUtils.SELECTOR_SECOND_DATA, arg1, false)
        LogUtils.d(TAG, "saveGridData() SELECTOR_FIRST_DATA save values == $arg0")
        LogUtils.d(TAG, "saveGridData() SELECTOR_SECOND_DATA save values == $arg1")
    }

    private fun getSelectorData(key: String, bDefault: Boolean): Int {
        LogUtils.d(TAG, "getSelectorData() key == $key")
        var values = -1
        if (!bDefault) {
            values = sharedHelper!!.getIntSharedPreferences(key)
        }
        LogUtils.d(TAG, "getSelectorData() values == $values")
        if (bDefault || values == -1) {
            if (LauncherUtils.isAvcDevice()) {
                if (LauncherUtils.SELECTOR_FIRST_DATA == key) {
                    return dataMapPositionZero
                }
                if (LauncherUtils.SELECTOR_SECOND_DATA == key) {
                    return dataMapPositionThree
                }
                if (GRID_FIRST_DATA == key) {
                    return dataMapPositionFour
                }
                if (GRID_SECOND_DATA == key) {
                    return dataMapPositionFive
                }
                if (GRID_THREE_DATA == key) {
                    return dataMapPositionSix
                }
                return values
            }
            if (LauncherUtils.SELECTOR_FIRST_DATA == key) {
                return dataMapPositionZero
            }
            if (LauncherUtils.SELECTOR_SECOND_DATA == key) {
                return dataMapPositionOne
            }
            if (GRID_FIRST_DATA == key) {
                return dataMapPositionTwo
            }
            if (GRID_SECOND_DATA == key) {
                return dataMapPositionThree
            }
            if (GRID_THREE_DATA == key) {
                return dataMapPositionFour
            }
            if (GRID_FOUR_DATA == key) {
                return dataMapPositionFive
            }
            if (GRID_FIVE_DATA == key) {
                return dataMapPositionSix
            }
            return values
        }
        return values
    }

    @Subscribe(threadMode = ThreadMode.MainThread)
    fun onThemeChange(msg: ThemeChangeEvent) {
        LogUtils.i(TAG, "onThemeChange -> isThemeIsChanging:" + msg.themeIsChanging + ",themeTag:" + LauncherActivity.themeTag)
        if (ivTitleIcon != null && msg.themeIsChanging) {
            if (LauncherActivity.themeTag == 0) {
                ivTitleIcon!!.setBackgroundResource(R.drawable.all_menu_edit1)
            } else if (LauncherActivity.themeTag == 1) {
                ivTitleIcon!!.setBackgroundResource(R.drawable.all_menu_edit2)
            } else {
                ivTitleIcon!!.setBackgroundResource(R.drawable.all_menu_edit3)
            }
        }
    }

    private fun startBeep() {
        AutoSettings.getInstance().SetBeepAction()
    }

    companion object {
        private const val TAG = "WidgetSlidingChoose"
    }
}
