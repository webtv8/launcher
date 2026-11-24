package com.hsae.d531mc.launcher.slideing

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Message
import android.support.v4.view.ViewPager
import android.text.TextUtils
import android.view.DragEvent
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.GridView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ListAdapter
import android.widget.TextView
import com.hsae.autosdk.settings.AutoSettings
import com.hsae.d531mc.launcher.LauncherActivity
import com.hsae.d531mc.launcher.LauncherApplication
import com.hsae.d531mc.launcher.R
import com.hsae.d531mc.launcher.adapter.MyGridViewAdapter
import com.hsae.d531mc.launcher.adapter.MyViewPagerAdapter
import com.hsae.d531mc.launcher.eventtools.HomeIconSelectedEvent
import com.hsae.d531mc.launcher.eventtools.ThemeChangeEvent
import com.hsae.d531mc.launcher.eventtools.ThirdPartyAppsChangedEvent
import com.hsae.d531mc.launcher.utils.IconBean
import com.hsae.d531mc.launcher.utils.LauncherUtils
import com.hsae.d531mc.launcher.utils.LogUtils
import com.hsae.d531mc.launcher.utils.MyOpenHelper
import com.hsae.d531mc.launcher.utils.SharedHelper
import com.hsae.d531mc.launcher.utils.StartActivityHelper
import de.greenrobot.event.EventBus
import de.greenrobot.event.Subscribe
import de.greenrobot.event.ThreadMode

class MyMenuSlidingChoose : Activity(), LauncherApplication.SeatControlOptionListener, LauncherApplication.AllMenuIconsChangedListener {
    var dbList: List<IconBean>? = null
    private var currentAdapter: MyGridViewAdapter? = null
    private var adapters: Array<MyGridViewAdapter?>? = null
    private var dbMap: MutableMap<String, IconBean>? = null
    private var gridView: GridView? = null
    private var group: LinearLayout? = null
    private var indexMap: MutableMap<String, Int>? = null
    private var ivBack: ImageView? = null
    private var ivPoints: Array<ImageView?>? = null
    private var ivTitleIcon: ImageView? = null
    private var llAllBg: LinearLayout? = null
    private var mAllMap: MutableMap<String, IconBean>? = null
    private var mCurLeftList: MutableList<IconBean>? = null
    private var mCurRightList: MutableList<IconBean>? = null
    private var mLeftAdapter: MyGridViewAdapter? = null
    private var mLeftGridView: GridView? = null
    private var mLeftList: MutableList<IconBean>? = null
    private var mListEmptyTv: TextView? = null
    private var mRightList: MutableList<IconBean>? = null
    private var mSecondLeftList: List<IconBean>? = null
    private var mbEditRadio: Boolean = false
    private var mbIconEnable: Boolean = false
    private var mbInitOk: Boolean = false
    private var mbSecondList: Boolean = false
    private var miSeatSupport: Int = 0
    private var mstrIconPackage: String? = null
    private var myOpenHelper: MyOpenHelper? = null
    private var positionList: MutableList<String>? = null
    private var readDatabase: android.database.sqlite.SQLiteDatabase? = null
    private var sharedHelper: SharedHelper? = null
    private var startActivityHelper: StartActivityHelper? = null
    private var totalPage: Int = 0
    private var touchList: Boolean = false
    private var tvTitletitle: TextView? = null
    private var viewPager: ViewPager? = null
    private var viewPagerAdapter: MyViewPagerAdapter? = null
    private var viewPagerList: MutableList<View>? = null
    private var themeTag: Int = 0
    private val mLeftListPageSize = 100
    private val mRightListPageSize = 100
    private var slidingStyle: Int = -1

    private var myHandler: Handler = object : Handler() {
        override fun handleMessage(msg: Message) {
            super.handleMessage(msg)
            if (msg.what == 100) {
                LogUtils.d(TAG, "myHandler what == INIT_DB_LIST")
                positionList!!.clear()
                mCurRightList!!.clear()
                mCurLeftList!!.clear()
                mCurRightList!!.addAll(dbList!!)
                mCurLeftList!!.addAll(mLeftList!!)
                for (iconBean in mCurRightList!!) {
                    if (mbEditRadio) {
                        if (iconBean != null && iconBean.name != null) {
                            positionList!!.add(iconBean.name!!)
                            LogUtils.d(TAG, "positionList.add(" + iconBean.name + "),Edit radio!")
                        }
                    } else if (iconBean != null && iconBean.packageName != null) {
                        positionList!!.add(iconBean.packageName!!)
                        LogUtils.d(TAG, "positionList.add(" + iconBean.name + "),Edit shortcut button!")
                    }
                }
                initAdapter(themeTag)
                initListAdapter(themeTag)
                mbInitOk = true
                if (!mbEditRadio && miSeatSupport != 0) {
                    onSeatControlOptionChanged(miSeatSupport)
                }
                if (mstrIconPackage != null && resources.getString(R.string.ble_package_name) == mstrIconPackage) {
                    onAllMenuIconsChanged(mstrIconPackage!!, mbIconEnable)
                    mstrIconPackage = null
                }
            }
        }
    }

    private var initDbListRunnable: Runnable = object : Runnable {
        override fun run() {
            LogUtils.d(TAG, "initDbListRunnable run()")
            var bEditRadio = false
            if (slidingStyle != 0) {
                mLeftList!!.clear()
                dbMap!!.clear()
                mAllMap!!.clear()
                startActivityHelper!!.initData(mLeftList, dbMap)
                startActivityHelper!!.initAllMenuData(null, mAllMap)
                for (icon in mLeftList!!) {
                    LogUtils.d(TAG, "initDbListRunnable(...) ->  icon：" + (icon?.name ?: "null"))
                }
                var i = mLeftList!!.size - 1
                while (i > 0) {
                    if (mLeftList!![i].name == getString(R.string.su2_MyMenu)) {
                        mLeftList!!.removeAt(i)
                        break
                    }
                    i--
                }
                dbList = initDBData()
            } else {
                initAllRadioData()
                dbList = myOpenHelper!!.queryRadioList(readDatabase!!, LauncherUtils.MY_MENU_RADIO_TABLE_NAEM + LauncherApplication.mUserId, mRightList!!)
                bEditRadio = true
            }
            if (!bEditRadio && dbList != null && dbList!!.size != 0) {
                var iIndex = -1
                for (iconBean in dbList!!) {
                    iIndex++
                    if (iconBean != null) {
                        if (getString(R.string.air_seat_control) == iconBean.name && LauncherApplication.getInstance()!!.getAirSeatState() != 1) {
                            LogUtils.d(TAG, "initDbListRunnable(...) ->  dbList.remove(...) iconBean:" + iconBean.name)
                            (dbList as MutableList<IconBean>).remove(iconBean)
                            break
                        }
                    } else {
                        LogUtils.w(TAG, "initDbListRunnable(...) -> iconBean == null! iIndex:$iIndex")
                    }
                }
            }
            myHandler.sendEmptyMessage(100)
        }
    }

    private val iconClickListener = View.OnClickListener { view ->
        when (view.id) {
            R.id.iv_custome_title_back -> {
                if (mbSecondList) {
                    initGridData()
                    mbSecondList = false
                } else {
                    finish()
                }
            }
        }
    }

    private val myDragLisenter = View.OnDragListener { view, dragEvent ->
        val action = dragEvent.action
        when (action) {
            DragEvent.ACTION_DRAG_STARTED -> {
                LogUtils.d(TAG, "开始拖拽,systemTime:" + System.currentTimeMillis())
                AutoSettings.getInstance().SetBeepAction()
            }
            DragEvent.ACTION_DRAG_LOCATION -> {
                currentX = dragEvent.x
                currentY = dragEvent.y
            }
            DragEvent.ACTION_DRAG_ENDED -> {
                LogUtils.d(TAG, "currentX == $currentX")
                if (currentX <= 313.0f || !touchList) {
                    if (currentX >= 313.0f || !touchList) {
                        if (currentX >= 190.0f || touchList || currentX == 0.0f) {
                            if ((currentX > 190.0f && !touchList) || (currentX == 0.0f && !touchList)) {
                                LogUtils.d(TAG, "grid currentX  == $currentX")
                                LogUtils.d(TAG, " grid reset")
                                currentView!!.alpha = 1.0f
                                currentX = 0.0f
                            }
                        } else {
                            LogUtils.d(TAG, " mRightList.remove")
                            if (slidingStyle == 0) {
                                val radioIndex = getRadioListIndex(mCurRightList!![currentListPosition].name)
                                LogUtils.d(TAG, "delete radio icon index == $radioIndex")
                                if (radioIndex == -1) {
                                    positionList!!.remove(mCurRightList!![currentListPosition].name)
                                    mCurLeftList!!.add(mCurRightList!![currentListPosition])
                                    mLeftAdapter!!.notifyDataSetChanged()
                                    mLeftGridView!!.smoothScrollToPosition(getRadioListIndex(mCurRightList!![currentListPosition].name))
                                    myOpenHelper!!.delectRadioSingleData(readDatabase!!, LauncherUtils.MY_MENU_RADIO_TABLE_NAEM + LauncherApplication.mUserId, mCurRightList!![currentListPosition])
                                } else {
                                    mLeftGridView!!.smoothScrollToPosition(radioIndex)
                                    myOpenHelper!!.delectRadioSingleData(readDatabase!!, LauncherUtils.MY_MENU_RADIO_TABLE_NAEM + LauncherApplication.mUserId, mCurRightList!![currentListPosition])
                                    LogUtils.d(TAG, " mRightList.remove name == " + mCurRightList!![currentListPosition].name)
                                    positionList!!.remove(mCurRightList!![currentListPosition].name)
                                }
                            } else {
                                val index = getListIndex(mCurRightList!![currentListPosition])
                                if (index >= 0) {
                                    mLeftGridView!!.smoothScrollToPosition(index)
                                }
                                myOpenHelper!!.delectSingleData(readDatabase!!, LauncherUtils.MY_MENU_ICON_TABLE_NAEM + LauncherApplication.mUserId, mCurRightList!![currentListPosition])
                                if (positionList!!.contains(mCurRightList!![currentListPosition].packageName)) {
                                    positionList!!.remove(mCurRightList!![currentListPosition].packageName)
                                }
                            }
                            mCurRightList!!.removeAt(currentListPosition)
                            currentX = 0.0f
                        }
                    } else {
                        LogUtils.d(TAG, "mLeftList currentX  == $currentX")
                        LogUtils.d(TAG, " mLeftList reset")
                        currentView!!.alpha = 1.0f
                        currentX = 0.0f
                    }
                } else {
                    LogUtils.d(TAG, " mRightList.add")
                    mCurRightList!!.add(mCurLeftList!![currentListPosition])
                    if (slidingStyle != 0) {
                        positionList!!.add(mCurLeftList!![currentListPosition].packageName!!)
                        try {
                            myOpenHelper!!.insetSingleData(readDatabase!!, LauncherUtils.MY_MENU_ICON_TABLE_NAEM + LauncherApplication.mUserId, mCurLeftList!![currentListPosition])
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                        LogUtils.d(TAG, "--------------------------------size " + mCurRightList!!.size)
                        gridView!!.smoothScrollToPosition(mCurRightList!!.size - 1)
                    } else {
                        LogUtils.d(TAG, "mLeftList.get(currentListPosition).name == " + mCurLeftList!![currentListPosition].name)
                        positionList!!.add(mCurLeftList!![currentListPosition].name!!)
                        myOpenHelper!!.insetRadioSingleData(readDatabase!!, LauncherUtils.MY_MENU_RADIO_TABLE_NAEM + LauncherApplication.mUserId, mCurLeftList!![currentListPosition])
                    }
                    if (!dbExist()) {
                        sharedHelper!!.setBooleanSharedPreferences(LauncherUtils.MY_MENU_ICON_SQL_FLAG, false)
                    }
                    currentX = 0.0f
                }
                if (!judgeToShowMultiPage(mCurRightList!!, mRightListPageSize, totalPage)) {
                    for (i in 0 until totalPage) {
                        adapters!![i]!!.notifyDataSetChanged()
                    }
                }
                mLeftAdapter!!.notifyDataSetChanged()
                AutoSettings.getInstance().SetBeepAction()
                LogUtils.d(TAG, "结束拖拽")
            }
            DragEvent.ACTION_DRAG_ENTERED -> LogUtils.d(TAG, "拖拽的view进入监听的view时")
            DragEvent.ACTION_DRAG_EXITED -> LogUtils.d(TAG, "拖拽的view离开监听的view时")
        }
        true
    }

    private var currentListPosition: Int = 0
    private var currentView: View? = null
    private var currentX: Float = 0.toFloat()
    private var currentY: Float = 0.toFloat()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.mymenu_sliding_choose)
        mLeftList = ArrayList()
        mCurLeftList = ArrayList()
        mRightList = ArrayList()
        mCurRightList = ArrayList()
        positionList = ArrayList()
        startActivityHelper = StartActivityHelper(this)
        slidingStyle = intent.getIntExtra(LauncherUtils.SLIDING_STYLE, 0)
        initView()
        dbMap = HashMap()
        mAllMap = HashMap()
        refreshTheme()
        initDB()
        initGridData()
        LauncherApplication.getInstance()!!.setSeatControlListener(this)
        LauncherApplication.getInstance()!!.registerAllMenuIconsChangedListener(this)
        EventBus.getDefault().register(this)
    }

    override fun onResume() {
        super.onResume()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        val newStyle = intent.getIntExtra(LauncherUtils.SLIDING_STYLE, 0)
        if (newStyle != slidingStyle || newStyle == 0) {
            slidingStyle = newStyle
            mListEmptyTv!!.visibility = View.GONE
            mLeftGridView!!.visibility = View.VISIBLE
            if (newStyle == 0) {
                tvTitletitle!!.setText(R.string.select_mymenu_radio)
            } else {
                tvTitletitle!!.setText(R.string.select_mymenu_icon)
            }
            initGridData()
        }
    }

    private fun refreshTheme() {
        themeTag = LauncherActivity.themeTag
        when (themeTag) {
            0 -> {
                ivTitleIcon!!.setBackgroundResource(R.drawable.su2_mymenu_edit_1)
                llAllBg!!.setBackgroundResource(R.drawable.su2_first_bg)
            }
            1 -> {
                ivTitleIcon!!.setBackgroundResource(R.drawable.su2_mymenu_edit_2)
                llAllBg!!.setBackgroundResource(R.drawable.su2_second_bg)
            }
            2 -> {
                ivTitleIcon!!.setBackgroundResource(R.drawable.su2_mymenu_edit_3)
                llAllBg!!.setBackgroundResource(R.drawable.su2_third_bg)
            }
        }
    }

    private fun initView() {
        ivTitleIcon = findViewById(R.id.iv_custome_icon) as ImageView
        ivTitleIcon!!.setBackgroundResource(R.drawable.su2_mymenu_icon_1)
        tvTitletitle = findViewById(R.id.tv_custome_title) as TextView
        if (slidingStyle == 0) {
            tvTitletitle!!.setText(R.string.select_mymenu_radio)
            mbEditRadio = true
        } else {
            tvTitletitle!!.setText(R.string.select_mymenu_icon)
            mbEditRadio = false
        }
        ivBack = findViewById(R.id.iv_custome_title_back) as ImageView
        ivBack!!.setOnClickListener(iconClickListener)
        viewPager = findViewById(R.id.mymenu_select_viewpager) as ViewPager
        group = findViewById(R.id.points) as LinearLayout
        mListEmptyTv = findViewById(R.id.tv_list_empty) as TextView
        mLeftGridView = findViewById(R.id.gl_list_gride) as GridView
        llAllBg = findViewById(R.id.all_bg) as LinearLayout
        llAllBg!!.setOnDragListener(myDragLisenter)
    }

    private fun initDB() {
        LogUtils.d(TAG, "initDB: ")
        myOpenHelper = MyOpenHelper.getInstance(applicationContext)
        sharedHelper = SharedHelper(this)
        readDatabase = MyOpenHelper.getReadDatabase(applicationContext)
    }

    private fun initDBData(): List<IconBean>? {
        val dbList = myOpenHelper!!.queryList(readDatabase!!, LauncherUtils.MY_MENU_ICON_TABLE_NAEM + LauncherApplication.mUserId, mAllMap!!, mRightList!!)
        return if (dbList != null) {
            dbList
        } else null
    }

    private fun initListAdapter(themeTag: Int) {
        if (themeTag == 1) {
            mLeftAdapter = MyGridViewAdapter(this, true, 0, mLeftListPageSize, mCurLeftList, positionList)
            mLeftAdapter!!.setVisibleStatus(false, false)
        } else {
            mLeftAdapter = MyGridViewAdapter(this, false, 0, mLeftListPageSize, mCurLeftList, positionList)
            mLeftAdapter!!.setVisibleStatus(false, false)
        }
        if (slidingStyle == 0) {
            mLeftAdapter!!.setRadioSliding(true)
        } else {
            mLeftAdapter!!.setRadioSliding(false)
        }
        mLeftGridView!!.setAdapter(mLeftAdapter as ListAdapter)
        mLeftAdapter!!.setOnItemTouchListener(object : MyGridViewAdapter.OnItemTouchListener {
            override fun onTouchClickEvent(parent: ViewGroup?, v: View?, iPos: Int, bEnable: Boolean) {
                val iconBean = mLeftGridView!!.getItemAtPosition(iPos) as IconBean
                if (application.getString(R.string.su2_music) == iconBean.name) {
                    if (mSecondLeftList != null && !mSecondLeftList!!.isEmpty()) {
                        (mSecondLeftList as MutableList<IconBean>).clear()
                    }
                    mSecondLeftList = startActivityHelper!!.initMusicView(dbMap)
                    mCurLeftList!!.clear()
                    mCurLeftList!!.addAll(mSecondLeftList!!)
                    mLeftAdapter!!.setIconBeanList(mCurLeftList)
                    mLeftAdapter!!.notifyDataSetChanged()
                    mLeftGridView!!.post {
                        mLeftGridView!!.setSelection(0)
                    }
                    mbSecondList = true
                    AutoSettings.getInstance().SetBeepAction()
                }
                if (application.getString(R.string.su2_baidu) == iconBean.name) {
                    if (mSecondLeftList != null && !mSecondLeftList!!.isEmpty()) {
                        (mSecondLeftList as MutableList<IconBean>).clear()
                    }
                    mSecondLeftList = startActivityHelper!!.initBaiduView(dbMap)
                    mCurLeftList!!.clear()
                    mCurLeftList!!.addAll(mSecondLeftList!!)
                    mLeftAdapter!!.setIconBeanList(mCurLeftList)
                    mLeftAdapter!!.notifyDataSetChanged()
                    mLeftGridView!!.post {
                        mLeftGridView!!.setSelection(0)
                    }
                    mbSecondList = true
                    AutoSettings.getInstance().SetBeepAction()
                }
            }

            override fun onTouchLongClickEvent(parent: ViewGroup?, view: View?, iPos: Int, bEnable: Boolean) {
                if (positionList != null && mCurLeftList != null && mCurLeftList!!.size > iPos) {
                    if (slidingStyle != 0 || positionList!!.contains(mCurLeftList!![iPos].name)) {
                        if (slidingStyle == 1 && !positionList!!.contains(mCurLeftList!![iPos].packageName)) {
                            val shadowBuilder = View.DragShadowBuilder(view)
                            view!!.startDrag(null, shadowBuilder, null, 0)
                        }
                    } else {
                        val shadowBuilder2 = View.DragShadowBuilder(view)
                        view!!.startDrag(null, shadowBuilder2, null, 0)
                    }
                }
                currentListPosition = iPos
                touchList = true
                currentView = view
                currentView!!.alpha = 0.2f
            }

            override fun onTouchCancelEvent(parent: ViewGroup?, v: View?, iPos: Int, bEnable: Boolean) {
                LogUtils.d(TAG, "onTouchCancelEvent(...) 1 -> iPos:$iPos,bEnable:$bEnable")
                if (mLeftAdapter != null) {
                    mLeftAdapter!!.notifyDataSetChanged()
                }
            }
        })
        if (mCurLeftList != null && mCurLeftList!!.size == 0) {
            mListEmptyTv!!.visibility = View.VISIBLE
            mLeftGridView!!.visibility = View.GONE
        }
    }

    private fun initGridData() {
        LogUtils.d(TAG, "initGridData() ")
        Thread(initDbListRunnable).start()
    }

    private fun getListIndex(iconBean: IconBean?): Int {
        try {
            for (bean in mCurLeftList!!) {
                if (!TextUtils.isEmpty(bean.packageName)) {
                    LogUtils.d(TAG, "getListIndex(...) -> bean.packageName:" + bean.packageName)
                    if (iconBean != null) {
                        if (iconBean.name != null) {
                            LogUtils.d(TAG, "getListIndex(...) -> iconBean.name:" + bean.name)
                        } else {
                            LogUtils.d(TAG, "getListIndex(...) -> iconBean.name:null！")
                        }
                        if (iconBean.packageName != null) {
                            LogUtils.d(TAG, "getListIndex(...) -> iconBean.packageName:" + bean.packageName)
                        } else {
                            LogUtils.d(TAG, "getListIndex(...) -> iconBean.packageName:null！")
                        }
                    } else {
                        LogUtils.d(TAG, "getListIndex(...) -> iconBean.packageName: iconBean == null!")
                    }
                    if (bean.packageName == iconBean!!.packageName) {
                        return mCurLeftList!!.indexOf(bean)
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        LogUtils.d(TAG, " getListIndex() index == -1")
        return -1
    }

    private fun getRadioListIndex(title: String?): Int {
        var index = 0
        for (iconBean in mCurLeftList!!) {
            if (title == iconBean.name) {
                LogUtils.d(TAG, "getRadioListIndex() index == $index")
                return index
            }
            index++
        }
        return -1
    }

    private fun countTotalPage(list: List<*>?, iPageSize: Int): Int {
        if (list == null) {
            return -1
        }
        LogUtils.d(TAG, "list.size() * 1.0 / iPageSize:" + (list.size * 1.0 / iPageSize))
        return Math.ceil(list.size * 1.0 / iPageSize).toInt()
    }

    private fun judgeToShowMultiPage(listCurrent: List<IconBean>?, iPageSize: Int, iCurTotalPage: Int): Boolean {
        if (listCurrent != null) {
            LogUtils.d(TAG, "judgeToShowMultiPage(...) -> listCurrent.size():" + listCurrent.size + ",iCurTotalPage:" + iCurTotalPage)
            val iPage = countTotalPage(listCurrent, iPageSize)
            if (iPage != iCurTotalPage) {
                LogUtils.w(TAG, "judgeToShowMultiPage() -> initAdapter(themeTag)!")
                initAdapter(themeTag)
                return true
            }
        } else {
            LogUtils.w(TAG, "judgeToShowMultiPage() -> listCurrent == null!")
        }
        return false
    }

    private fun initAdapter(theme: Int) {
        totalPage = countTotalPage(mCurRightList, mRightListPageSize)
        viewPagerList = ArrayList()
        if (totalPage == 0) {
            totalPage++
        }
        LogUtils.d(TAG, "totalPage is  : $totalPage")
        adapters = arrayOfNulls(totalPage)
        for (i in 0 until totalPage) {
            val gridView = initGridView(theme)
            this.gridView = gridView
            if (theme == 1) {
                adapters!![i] = MyGridViewAdapter(this, true, i, mRightListPageSize, mCurRightList, null)
                adapters!![i]!!.setVisibleStatus(false, false)
                gridView.setAdapter(adapters!![i] as ListAdapter)
            } else {
                adapters!![i] = MyGridViewAdapter(this, false, i, mRightListPageSize, mCurRightList, null)
                adapters!![i]!!.setVisibleStatus(false, false)
                gridView.setAdapter(adapters!![i] as ListAdapter)
            }
            adapters!![i]!!.setOnItemTouchListener(object : MyGridViewAdapter.OnItemTouchListener {
                override fun onTouchClickEvent(parent: ViewGroup?, v: View?, iPos: Int, bEnable: Boolean) {}

                override fun onTouchLongClickEvent(parent: ViewGroup?, view: View?, iPos: Int, bEnable: Boolean) {
                    currentAdapter = (parent as AdapterView<*>).adapter as MyGridViewAdapter
                    val shadowBuilder = View.DragShadowBuilder(view)
                    view!!.startDrag(null, shadowBuilder, null, 0)
                    currentListPosition = iPos
                    touchList = false
                    currentView = view
                    currentView!!.alpha = 0.2f
                }

                override fun onTouchCancelEvent(parent: ViewGroup?, v: View?, iPos: Int, bEnable: Boolean) {
                    LogUtils.d(TAG, "onTouchCancelEvent(...) 2 -> iPos:$iPos,bEnable:$bEnable")
                    if (bEnable && currentView != null) {
                        currentView!!.alpha = 1.0f
                    }
                }
            })
            viewPagerList!!.add(gridView)
        }
        viewPagerAdapter = MyViewPagerAdapter(viewPagerList)
        viewPager!!.setAdapter(viewPagerAdapter)
        if (totalPage > 1) {
            ivPoints = arrayOfNulls(totalPage)
            group!!.removeAllViews()
            for (i in 0 until totalPage) {
                ivPoints!![i] = ImageView(this)
                if (i == 0) {
                    ivPoints!![i]!!.setImageResource(R.drawable.page_focuese)
                } else {
                    ivPoints!![i]!!.setImageResource(R.drawable.page_unfocused)
                }
                ivPoints!![i]!!.setPadding(8, 8, 8, 8)
                group!!.addView(ivPoints!![i])
                if (ivPoints!![i]!!.visibility != View.VISIBLE) {
                    ivPoints!![i]!!.visibility = View.VISIBLE
                }
            }
        } else {
            group!!.removeAllViews()
        }
        viewPager!!.setOnPageChangeListener(object : ViewPager.SimpleOnPageChangeListener() {
            override fun onPageSelected(position: Int) {
                for (i in 0 until totalPage) {
                    if (i == position) {
                        ivPoints!![i]!!.setImageResource(R.drawable.page_focuese)
                    } else {
                        ivPoints!![i]!!.setImageResource(R.drawable.page_unfocused)
                    }
                }
            }
        })
    }

    private fun initGridView(theme: Int): GridView {
        return (if (theme == 1) View.inflate(this, R.layout.mymenu_item_other_gridview, null) else View.inflate(this, R.layout.mymenu_item_gridview, null)) as GridView
    }

    override fun onStart() {
        super.onStart()
        LogUtils.i(TAG, "onStart() ")
    }

    override fun onPause() {
        super.onPause()
        LogUtils.i(TAG, "onPause() ")
        try {
            EventBus.getDefault().post(HomeIconSelectedEvent(false, true, false))
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    override fun onStop() {
        super.onStop()
        LogUtils.i(TAG, "onStop() ")
    }

    override fun onDestroy() {
        super.onDestroy()
        LogUtils.i(TAG, "onDestroy() ")
        LauncherApplication.getInstance()!!.removeSeatControlListener(this)
        LauncherApplication.getInstance()!!.unregisterAllMenuIconsChangedListener(this)
        EventBus.getDefault().unregister(this)
        if (readDatabase != null) {
            readDatabase = null
        }
        if (myOpenHelper != null) {
            myOpenHelper = null
        }
        if (sharedHelper != null) {
            sharedHelper = null
        }
        if (startActivityHelper != null) {
            startActivityHelper!!.onDestory()
            startActivityHelper = null
        }
        mbInitOk = false
    }

    @Synchronized
    fun dbExist(): Boolean {
        return !sharedHelper!!.getBooleanSharedPreferences(LauncherUtils.MY_MENU_ICON_SQL_FLAG)
    }

    fun initAllRadioData() {
        LogUtils.d(TAG, "initAllRadioData() ")
        val stringList = ArrayList<String>()
        var title = ""
        val cursor = if (LauncherApplication.mUserId == 0) {
            contentResolver.query(CONTENT_URI_COLLECT, null, null, null, "frequency ASC")
        } else if (LauncherApplication.mUserId == 1) {
            contentResolver.query(CONTENT_URI_COLLECT_ONE, null, null, null, "frequency ASC")
        } else {
            contentResolver.query(CONTENT_URI_COLLECT_TWO, null, null, null, "frequency ASC")
        }
        cursor!!.moveToFirst()
        cursor!!.count
        mLeftList!!.clear()
        cursor!!.moveToFirst()
        while (!cursor!!.isAfterLast()) {
            val iconBean = IconBean()
            val band = cursor!!.getInt(cursor!!.getColumnIndex("band"))
            val frequency = java.lang.Double.valueOf(cursor.getString(cursor!!.getColumnIndex("frequency"))).toDouble()
            val index = cursor!!.getInt(cursor!!.getColumnIndex("list_index"))
            LogUtils.d(TAG, "getAllRadioData: band : $band")
            LogUtils.d(TAG, "getAllRadioData: frequency : $frequency")
            LogUtils.d(TAG, "getAllRadioData: index : $index")
            if (1 == band) {
                val newFrequency = frequency.toInt()
                title = "AM $newFrequency"
            } else if (3 == band) {
                val newFrequency2 = Math.round(10.0 * frequency) / 10.0
                title = "FM $newFrequency2"
            }
            if (!stringList.contains(title)) {
                stringList.add(title)
                iconBean.name = title
                iconBean.packageName = index.toString()
                iconBean.resource = R.drawable.su2_radio_icon_1
                iconBean.resource1 = R.drawable.su2_radio_icon_2
                iconBean.resource2 = R.drawable.su2_radio_icon_3
                mLeftList!!.add(iconBean)
            }
            cursor!!.moveToNext()
        }
        cursor!!.close()
    }

    @Subscribe(threadMode = ThreadMode.MainThread)
    fun onThirdPartyAppsChanged(event: ThirdPartyAppsChangedEvent) {
        LogUtils.i(TAG, "onThirdPartyAppsChanged()")
        if (!mbInitOk) {
            LogUtils.i(TAG, "onThirdPartyAppsChanged(...) -> Init not finished!")
            return
        }
        if (mbEditRadio) {
            // 收音机编辑模式不含第三方应用
            return
        }
        // 复用后台重建链路：initData/initAllMenuData（含第三方段）→ 重读 DB → 刷新
        Thread(initDbListRunnable).start()
    }

    @Subscribe(threadMode = ThreadMode.MainThread)
    fun onThemeChange(msg: ThemeChangeEvent) {
        LogUtils.d(TAG, "onThemeChange msg.themeIsChanging == " + msg.themeIsChanging)
        if (msg.themeIsChanging) {
            refreshTheme()
            initAdapter(themeTag)
            initListAdapter(themeTag)
        }
    }

    private fun judgeListContain(list: List<IconBean>?, strName: String?): Int {
        var iIndex = -1
        if (list == null || list.size <= 0) {
            return -1
        }
        for (icon in list) {
            iIndex++
            if (icon != null && strName != null && strName == icon.name) {
                return iIndex
            }
        }
        return -1
    }

    override fun onSeatControlOptionChanged(iState: Int) {
        var iIndex: Int
        var iIndex2: Int
        miSeatSupport = iState
        if (!mbInitOk || mbEditRadio) {
            if (mbEditRadio) {
                LogUtils.d(TAG, "onSeatControlOptionChanged(...) -> iState:$iState,It's editing radio!")
                return
            }
            LogUtils.d(TAG, "onSeatControlOptionChanged(...) -> iState:$iState,Init no finished!")
            return
        }
        LogUtils.d(TAG, "onSeatControlOptionChanged(...) -> iState:$iState")
        var bNeedSaveDb = false
        if (iState == 1) {
            if (mCurLeftList != null && judgeListContain(mCurLeftList, resources.getString(R.string.air_seat_control)) == -1) {
                val iconBean = IconBean()
                iconBean.name = resources.getString(R.string.air_seat_control)
                iconBean.packageName = resources.getString(R.string.air_seat_control_package_name)
                iconBean.className = resources.getString(R.string.air_seat_control_class_name)
                iconBean.resource = R.drawable.su2_seat_control_icon_1
                iconBean.resource1 = R.drawable.su2_seat_control_icon_2_nor
                iconBean.resource2 = R.drawable.su2_seat_control_icon_3
                if (mCurLeftList != null && mCurLeftList!!.size > 8) {
                    mCurLeftList!!.add(8, iconBean)
                    bNeedSaveDb = true
                    LogUtils.d(TAG, "onSeatControlOptionChanged(...) -> mCurLeftList.add(8, iconBean)!")
                } else if (mCurLeftList == null) {
                    LogUtils.w(TAG, "onSeatControlOptionChanged(...) -> mCurLeftList == null!")
                } else {
                    LogUtils.d(TAG, "onSeatControlOptionChanged(...) -> mCurLeftList.size()：" + mCurLeftList!!.size)
                }
            }
        } else if (iState == -1) {
            try {
                var iIndex2 = judgeListContain(mCurLeftList, resources.getString(R.string.air_seat_control))
                if (mCurLeftList != null && iIndex2 != -1) {
                    mCurLeftList!!.removeAt(iIndex2)
                    bNeedSaveDb = true
                }
                var iIndex = judgeListContain(mCurRightList, resources.getString(R.string.air_seat_control))
                if (mCurRightList != null && iIndex != -1) {
                    mCurRightList!!.removeAt(iIndex)
                    if (positionList != null) {
                        positionList!!.removeAt(iIndex)
                    }
                }
                for (i in 0 until totalPage) {
                    if (adapters!![i] != null) {
                        adapters!![i]!!.notifyDataSetChanged()
                    }
                }
                if (mLeftAdapter != null) {
                    mLeftAdapter!!.notifyDataSetChanged()
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        if (bNeedSaveDb) {
            if (dbExist()) {
                myHandler.post {
                    LogUtils.d(TAG, "onSeatControlOptionChanged() -> dbreset: updataData slidingStyle:$slidingStyle")
                    if (slidingStyle == 0) {
                        myOpenHelper!!.clearTable(readDatabase!!, LauncherUtils.MY_MENU_RADIO_TABLE_NAEM + LauncherApplication.mUserId)
                        myOpenHelper!!.insertData(readDatabase!!, LauncherUtils.MY_MENU_RADIO_TABLE_NAEM + LauncherApplication.mUserId, mCurRightList!!)
                    } else {
                        myOpenHelper!!.clearTable(readDatabase!!, LauncherUtils.MY_MENU_ICON_TABLE_NAEM + LauncherApplication.mUserId)
                        myOpenHelper!!.insertData(readDatabase!!, LauncherUtils.MY_MENU_ICON_TABLE_NAEM + LauncherApplication.mUserId, mCurRightList!!)
                    }
                }
                return
            } else {
                myHandler.post {
                    LogUtils.d(TAG, "onSeatControlOptionChanged() -> dbreset: insertData slidingStyle:$slidingStyle")
                    if (slidingStyle == 0) {
                        myOpenHelper!!.insertData(readDatabase!!, LauncherUtils.MY_MENU_RADIO_TABLE_NAEM + LauncherApplication.mUserId, mCurRightList!!)
                    } else {
                        myOpenHelper!!.insertData(readDatabase!!, LauncherUtils.MY_MENU_ICON_TABLE_NAEM + LauncherApplication.mUserId, mCurRightList!!)
                    }
                    sharedHelper!!.setBooleanSharedPreferences(LauncherUtils.MY_MENU_ICON_SQL_FLAG, false)
                }
                return
            }
        }
        LogUtils.d(TAG, "onSeatControlOptionChanged() -> Not need to save db!")
    }

    override fun onAllMenuIconsChanged(strPackage: String, bEnable: Boolean) {
        mstrIconPackage = strPackage
        mbIconEnable = bEnable
        if (!mbInitOk || mbEditRadio) {
            if (mbEditRadio) {
                LogUtils.i(TAG, "onAllMenuIconsChanged(...) -> strPackage:$strPackage,bEnable:$bEnable,It's editing radio!")
                return
            }
            LogUtils.i(TAG, "onAllMenuIconsChanged(...) -> strPackage:$strPackage,bEnable:$bEnable,Init no finished!")
            return
        }
        LogUtils.i(TAG, "onAllMenuIconsChanged(...) -> strPackage:$strPackage,bEnable:$bEnable")
        initGridData()
    }

    companion object {
        val CONTENT_URI_COLLECT: Uri = Uri.parse("content://com.hsae.radio.provider/collect")
        val CONTENT_URI_COLLECT_ONE: Uri = Uri.parse("content://com.hsae.radio.provider/collect_1")
        val CONTENT_URI_COLLECT_TWO: Uri = Uri.parse("content://com.hsae.radio.provider/collect_2")

        private const val TAG = "MyMenuSlidingChoose"
        private const val THEME_TABLE = "theme_table"
    }
}
