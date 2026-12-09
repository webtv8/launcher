package com.hsae.d531mc.launcher
import com.hsae.d531mc.launcher.ui.R
import com.hsae.d531mc.launcher.core.AppState
import com.hsae.d531mc.launcher.core.event.GridColumnsChangedEvent
import com.hsae.d531mc.launcher.ui.utils.GridColumnsManager
import com.hsae.d531mc.launcher.core.event.HomeIconSelectedEvent
import com.hsae.d531mc.launcher.ui.utils.IconBean
import com.hsae.d531mc.launcher.core.utils.IconStatusBean
import com.hsae.d531mc.launcher.core.utils.LanguageManager
import com.hsae.d531mc.launcher.ui.presenter.LauncherPresenter
import com.hsae.d531mc.launcher.ui.utils.LauncherUtils
import com.hsae.d531mc.launcher.core.utils.LogUtils
import com.hsae.d531mc.launcher.ui.dialog.MenuDialog
import com.hsae.d531mc.launcher.ui.adapter.MyGridViewAdapter
import com.hsae.d531mc.launcher.ui.utils.MyOpenHelper
import com.hsae.d531mc.launcher.ui.adapter.MyViewPagerAdapter
import com.hsae.d531mc.launcher.ui.utils.SharedHelper
import com.hsae.d531mc.launcher.ui.utils.StartActivityHelper
import com.hsae.d531mc.launcher.core.event.SvmStatusEvent
import com.hsae.d531mc.launcher.core.event.ThemeChangeEvent
import com.hsae.d531mc.launcher.core.event.ThirdPartyAppsChangedEvent
import com.hsae.d531mc.launcher.ui.utils.UsbStatusManager
import com.hsae.d531mc.launcher.core.event.UserChangedEvent
import com.hsae.d531mc.launcher.core.contract.AllMenuIconsChangedListener
import com.hsae.d531mc.launcher.core.contract.SeatControlOptionListener
import android.app.Activity
import android.content.Intent
import android.database.sqlite.SQLiteDatabase
import android.os.Bundle
import android.os.Handler
import android.os.Message
import android.support.v4.view.ViewPager
import android.view.View
import android.view.ViewGroup
import android.widget.GridView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ListAdapter
import android.widget.RelativeLayout
import android.widget.TextView
import com.hsae.autosdk.settings.AutoSettings
import de.greenrobot.event.EventBus
import de.greenrobot.event.Subscribe
import de.greenrobot.event.ThreadMode

class MyMenuActivity : Activity(), UsbStatusManager.UsbStatusLisenter, LauncherPresenter.PhoneStateLisenter, SeatControlOptionListener, AllMenuIconsChangedListener {
    private var adapters: Array<MyGridViewAdapter?>? = null
    private var dbMap: MutableMap<String, IconBean>? = null
    private var group: LinearLayout? = null
    private var hasMyPhoto: Boolean = false
    private var hasMyVideo: Boolean = false
    private var hasUsbPhoto: Boolean = false
    private var hasUsbVideo: Boolean = false
    private var ignStatus: Int = 0
    private var imSettingMenu: ImageView? = null
    private var ivPoints: Array<ImageView?>? = null
    private var ivTitleIcon: ImageView? = null
    private var list: MutableList<IconBean>? = null
    private var llMyMenuBg: LinearLayout? = null
    private var mPresenter: LauncherPresenter? = null
    private var mbIconEnable: Boolean = false
    private var mbInitOk: Boolean = false
    private var menuDialog: MenuDialog? = null
    private var miSeatSupport: Int = 0
    private var mstrIconPackage: String? = null
    private var myMusicEnable: Boolean = false
    private var myOpenHelper: MyOpenHelper? = null
    private var readDatabase: SQLiteDatabase? = null
    private var rlNoneBg: RelativeLayout? = null
    private var sharedHelper: SharedHelper? = null
    private var startActivityHelper: StartActivityHelper? = null
    private var theme: Int = 0
    private var totalPage: Int = 0
    private var tvTitletitle: TextView? = null
    private var usbMusicEnable: Boolean = false
    private var viewPager: ViewPager? = null
    private var viewPagerAdapter: MyViewPagerAdapter? = null
    private var viewPagerList: MutableList<View>? = null
    // 列数 4/6/8 动态切换：mPageSize = 列数×行数（16/30/48）
    private var mColumns: Int = 4
    private var mPageSize: Int = 16
    private var mItemW: Int = 214
    private var mItemH: Int = 230
    private var ignEnable = false
    private var videoEnable = false
    private var photoEnable = false
    private var svmEnable = false
    private var isCarLifeConnected = false

    private var mLanguageLisenter: LanguageManager.LanguageLisenter = object : LanguageManager.LanguageLisenter {
        override fun onLanguageChange() {
            LogUtils.i(TAG, "onLanguageChange")
            try {
                (findViewById(R.id.tv_none_first) as TextView).setText(R.string.mymenu_none_text_first)
                (findViewById(R.id.tv_none_second_1) as TextView).setText(R.string.mymenu_none_text_second_left)
                (findViewById(R.id.tv_none_second_2) as TextView).setText(R.string.mymenu_none_text_second_right)
                tvTitletitle!!.setText(R.string.launcher_my_menu)
                startActivityHelper!!.initAllMenuData(null, dbMap)
                updateSelectedIcon()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private var myHandler: Handler = object : Handler() {
        override fun handleMessage(msg: Message) {
            super.handleMessage(msg)
            if (msg.what == 100) {
                LogUtils.d(TAG, "myHandler what == INIT_DB_LIST")
                initAdapter(theme)
                mbInitOk = true
                if (miSeatSupport != 0) {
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
            initDB()
            list = initDBData(list)
            myHandler.sendEmptyMessage(100)
        }
    }

    private val iconClickListener = View.OnClickListener { view ->
        when (view.id) {
            R.id.iv_custome_title_back -> {
                val intent = Intent()
                if (AppState.app.getMyMenuReturnHomeFlag()) {
                    intent.setClass(applicationContext, LauncherActivity::class.java)
                    LogUtils.d(TAG, "OnClickListener() -> Jump to home page!")
                } else {
                    intent.setClass(applicationContext, AllMenuActivity::class.java)
                    LogUtils.d(TAG, "OnClickListener() -> Jump to AllMenuActivity page!")
                }
                intent.putExtra(AllMenuActivity.ALL_MENU_ITEM_KEY, resources.getString(R.string.su2_MyMenu))
                startActivity(intent)
                finish()
            }
            R.id.iv_custome_setting_menu -> {
                if (!menuDialog!!.isShowing()) {
                    menuDialog!!.show()
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.my_menu)
        dbMap = HashMap()
        list = ArrayList()
        startActivityHelper = StartActivityHelper(this)
        startActivityHelper!!.initAllMenuData(null, dbMap)
        EventBus.getDefault().register(this)
        menuDialog = MenuDialog(this)
        mPresenter = LauncherPresenter.getInstance(applicationContext)
        mPresenter!!.registPhoneStateLisenter(this)
        UsbStatusManager.getInstance().registerUsbStatusLisenter(this)
        LanguageManager.getInstance().registerMapVolumeLisenter(mLanguageLisenter)
        miSeatSupport = AppState.app.getAirSeatState()
        initView()
        isCarLifeConnected = mPresenter!!.isCarLifeConnected()
        Thread(initDbListRunnable).start()
        AppState.app.setSeatControlListener(this)
        AppState.app.registerAllMenuIconsChangedListener(this)
        LogUtils.i(TAG, "onCreate ---")
    }

    private fun initView() {
        ivTitleIcon = findViewById(R.id.iv_custome_icon) as ImageView
        tvTitletitle = findViewById(R.id.tv_custome_title) as TextView
        tvTitletitle!!.setText(R.string.launcher_my_menu)
        imSettingMenu = findViewById(R.id.iv_custome_setting_menu) as ImageView
        imSettingMenu!!.visibility = View.VISIBLE
        imSettingMenu!!.setOnClickListener(iconClickListener)
        rlNoneBg = findViewById(R.id.rl_none) as RelativeLayout
        llMyMenuBg = findViewById(R.id.su2_my_menu) as LinearLayout
        val ivBack = findViewById(R.id.iv_custome_title_back) as ImageView
        viewPager = findViewById(R.id.viewpager) as ViewPager
        group = findViewById(R.id.points) as LinearLayout
        ivBack.setOnClickListener(iconClickListener)
        refreshTheme()
    }

    override fun onResume() {
        super.onResume()
        LogUtils.i(TAG, "onResume()")
        if (AppState.app != null) {
            AppState.app.saveHomePageLocation(AppState.CURRENT_HOME_PAGE_LOCATION, AppState.MY_MENU_FRONT)
            AppState.app.setSecondMenuReturnFlag(3)
        }
    }

    override fun onBackPressed() {
        super.onBackPressed()
    }

    private fun refreshTheme() {
        theme = LauncherActivity.themeTag
        when (theme) {
            0 -> {
                ivTitleIcon!!.setBackgroundResource(R.drawable.su2_mymenu_edit_1)
                llMyMenuBg!!.setBackgroundResource(R.drawable.su2_first_bg)
            }
            1 -> {
                ivTitleIcon!!.setBackgroundResource(R.drawable.su2_mymenu_edit_2)
                llMyMenuBg!!.setBackgroundResource(R.drawable.su2_second_bg)
            }
            2 -> {
                ivTitleIcon!!.setBackgroundResource(R.drawable.su2_mymenu_edit_3)
                llMyMenuBg!!.setBackgroundResource(R.drawable.su2_third_bg)
            }
        }
    }

    private fun initDB() {
        LogUtils.d(TAG, "initDB() ")
        myOpenHelper = MyOpenHelper.getInstance(applicationContext)
        sharedHelper = SharedHelper(this)
        readDatabase = MyOpenHelper.getReadDatabase(applicationContext)
    }

    private fun initAdapter(theme: Int) {
        mColumns = GridColumnsManager.getColumns(applicationContext)
        mPageSize = GridColumnsManager.getPageSize(mColumns)
        mItemW = if (theme == 1) GridColumnsManager.propItemWidth(mColumns, 215) else GridColumnsManager.propItemWidth(mColumns, 214)
        mItemH = GridColumnsManager.itemHeight(mColumns, if (theme == 1) 225 else 230)
        LogUtils.i(TAG, "initAdapter() -> columns:$mColumns,pageSize:$mPageSize")
        if (list!!.size > 0) {
            rlNoneBg!!.visibility = View.GONE
        } else {
            rlNoneBg!!.visibility = View.VISIBLE
        }
        totalPage = Math.ceil(list!!.size.toDouble() / mPageSize.toDouble()).toInt()
        LogUtils.i(TAG, "totalPage is  : $totalPage")
        viewPagerList = ArrayList()
        if (totalPage == 0) {
            totalPage++
        }
        adapters = arrayOfNulls(totalPage)
        for (i in 0 until totalPage) {
            val gridView = initGridView(theme)
            if (theme == 1) {
                adapters!![i] = MyGridViewAdapter(this, true, i, mPageSize, list!!, null, mItemW, mItemH, GridColumnsManager.getScale(mColumns))
                adapters!![i]!!.setVisibleStatus(true, true)
                gridView.setAdapter(adapters!![i] as ListAdapter)
            } else {
                adapters!![i] = MyGridViewAdapter(this, false, i, mPageSize, list!!, null, mItemW, mItemH, GridColumnsManager.getScale(mColumns))
                adapters!![i]!!.setVisibleStatus(true, true)
                gridView.setAdapter(adapters!![i] as ListAdapter)
            }
            adapters!![i]!!.setOnItemTouchListener(object : MyGridViewAdapter.OnItemTouchListener {
                override fun onTouchClickEvent(parent: ViewGroup?, v: View?, iPos: Int, bEnable: Boolean) {
                    val iPos2 = iPos - (gridView.adapter as MyGridViewAdapter).getmIndex() * mPageSize
                    if (iPos2 >= 0 && iPos2 < gridView.adapter.count) {
                        LogUtils.d(TAG, "setOnItemClickListener() position == $iPos2")
                        val iconBean = gridView.getItemAtPosition(iPos2) as IconBean
                        if (iconBean.notEnable) {
                            startActivityHelper!!.startIconIntent(iconBean)
                            AutoSettings.getInstance().SetBeepAction()
                            return
                        }
                        return
                    }
                    LogUtils.e(TAG, "setOnItemClickListener() IndexOutOfBounds position == $iPos2,getCount():" + gridView.adapter.count)
                }

                override fun onTouchLongClickEvent(parent: ViewGroup?, v: View?, iPos: Int, bEnable: Boolean) {}

                override fun onTouchCancelEvent(parent: ViewGroup?, v: View?, iPos: Int, bEnable: Boolean) {}
            })
            viewPagerList!!.add(gridView)
        }
        viewPagerAdapter = MyViewPagerAdapter(viewPagerList)
        viewPager!!.setAdapter(viewPagerAdapter)
        viewPager!!.setCurrentItem(0)
        group!!.removeAllViews()
        if (totalPage > 1) {
            ivPoints = arrayOfNulls(totalPage)
            for (i in 0 until totalPage) {
                ivPoints!![i] = ImageView(this)
                if (i == 0) {
                    ivPoints!![i]!!.setImageResource(R.drawable.page_focuese)
                } else {
                    ivPoints!![i]!!.setImageResource(R.drawable.page_unfocused)
                }
                ivPoints!![i]!!.setPadding(8, 8, 8, 8)
                group!!.addView(ivPoints!![i])
            }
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
        val gridView = (if (theme == 1) View.inflate(this, R.layout.mymenu_other_item, null) else View.inflate(this, R.layout.mymenu_item, null)) as GridView
        gridView.setNumColumns(mColumns)
        if (theme == 1) {
            gridView.setColumnWidth(GridColumnsManager.propItemWidth(mColumns, 215))
            gridView.setHorizontalSpacing(GridColumnsManager.hSpacing(mColumns, 12))
            gridView.setVerticalSpacing(GridColumnsManager.vSpacing(mColumns, 12))
        } else {
            gridView.setColumnWidth(GridColumnsManager.propItemWidth(mColumns, 214))
            gridView.setHorizontalSpacing(GridColumnsManager.hSpacing(mColumns, 16))
            gridView.setVerticalSpacing(GridColumnsManager.vSpacing(mColumns, 12))
        }
        return gridView
    }

    private fun initDBData(list: MutableList<IconBean>?): MutableList<IconBean> {
        val realList = list!!
        realList.clear()
        var dbList: List<IconBean> = ArrayList()
        var radioDbList: List<IconBean> = ArrayList()
        try {
            dbList = myOpenHelper!!.queryList(readDatabase!!, LauncherUtils.MY_MENU_ICON_TABLE_NAEM + AppState.mUserId, dbMap!!, dbList as MutableList<IconBean>)
            radioDbList = myOpenHelper!!.queryRadioList(readDatabase!!, LauncherUtils.MY_MENU_RADIO_TABLE_NAEM + AppState.mUserId, radioDbList as MutableList<IconBean>)
        } catch (e: Exception) {
            e.printStackTrace()
        }
        if (dbExist() && dbList != null) {
            LogUtils.d(TAG, "have Data!")
            for (iconBean in dbList) {
                if (iconBean != null) {
                    var bNeedAdd = true
                    if (resources.getString(R.string.su2_video) == iconBean.name) {
                        iconBean.notEnable = IconStatusBean.getInstance().isVideoEnable
                    } else if (resources.getString(R.string.su2_picture) == iconBean.name) {
                        iconBean.notEnable = IconStatusBean.getInstance().isPhotoEnable
                    } else if (resources.getString(R.string.su2_AirClean) == iconBean.name) {
                        iconBean.notEnable = IconStatusBean.getInstance().isIgnEnable
                    } else if (resources.getString(R.string.su2_usb_music) == iconBean.name) {
                        iconBean.notEnable = IconStatusBean.getInstance().hasUsbMusic
                    } else if (resources.getString(R.string.su2_my_music) == iconBean.name) {
                        iconBean.notEnable = IconStatusBean.getInstance().hasMyMusic
                    } else if (resources.getString(R.string.su2_Svm) == iconBean.name) {
                        if (AppState.mCameraType == 2 && LauncherUtils.isHighConfigurationCar()) {
                            LogUtils.d(TAG, "initDBData(...) -> SVM exists!")
                            iconBean.notEnable = IconStatusBean.getInstance().isSvmEnable
                        } else {
                            LogUtils.d(TAG, "initDBData(...) -> There is no SVM!")
                            bNeedAdd = false
                        }
                    } else if (resources.getString(R.string.bt_music) == iconBean.name) {
                        iconBean.notEnable = !isCarLifeConnected
                    } else if (resources.getString(R.string.ku_usm) == iconBean.name) {
                        iconBean.notEnable = LauncherUtils.judgeToShowUsm(IconStatusBean.getInstance().isIgnEnable)
                    } else if (resources.getString(R.string.air_seat_control) == iconBean.name) {
                        if (AppState.app.getAirSeatState() == 1) {
                            LogUtils.d(TAG, "initDBData() -> Seat control exists!")
                            iconBean.notEnable = IconStatusBean.getInstance().isIgnEnable
                        } else {
                            LogUtils.d(TAG, "initDBData(...) -> There is no Seat control!")
                            bNeedAdd = false
                        }
                    }
                    if (bNeedAdd) {
                        realList.add(iconBean)
                    }
                }
            }
            if (radioDbList != null && radioDbList.size != 0) {
                LogUtils.d(TAG, "存在Radio的icon数据")
                for (radioIcon in radioDbList) {
                    realList.add(radioIcon)
                }
            }
        }
        return realList
    }

    @Subscribe(threadMode = ThreadMode.MainThread)
    fun onMyMenuIconSelected(msg: HomeIconSelectedEvent) {
        LogUtils.d(TAG, "onMyMenuIconSelected msg.isMyMenuIconSelected == " + msg.isMyMenuIconSelected)
        if (msg.isMyMenuIconSelected) {
            updateSelectedIcon()
        }
    }

    @Subscribe(threadMode = ThreadMode.MainThread)
    fun onUserChanged(event: UserChangedEvent) {
        LogUtils.d(TAG, "onUserChanged(...) -> CurUserId:" + event.curUserId)
        updateSelectedIcon()
    }

    private fun updateSelectedIcon() {
        LogUtils.d(TAG, "updateSelectedIcon(...) +++")
        list = initDBData(list)
        for (iconBean in list!!) {
            LogUtils.d(TAG, "updateSelectedIcon name == " + iconBean.name)
        }
        initAdapter(theme)
    }

    override fun onDestroy() {
        super.onDestroy()
        LogUtils.i(TAG, "onDestroy()")
        AppState.app.removeSeatControlListener(this)
        AppState.app.unregisterAllMenuIconsChangedListener(this)
        LanguageManager.getInstance().unregisterMapVolumeLisenter(mLanguageLisenter)
        if (list != null) {
            list!!.clear()
            list = null
        }
        if (viewPagerList != null) {
            viewPagerList!!.clear()
            viewPagerList = null
            adapters = null
        }
        if (menuDialog != null) {
            menuDialog!!.onDestroy()
            menuDialog = null
        }
        EventBus.getDefault().unregister(this)
        UsbStatusManager.getInstance().unregisterUsbStatusLisenter(this)
        if (mPresenter != null) {
            mPresenter!!.unRegistPhoneStateLisenter(this)
            mPresenter = null
        }
        if (readDatabase != null) {
            readDatabase = null
        }
        if (myOpenHelper != null) {
            myOpenHelper = null
        }
        if (startActivityHelper != null) {
            startActivityHelper!!.onDestroy()
            startActivityHelper = null
        }
        if (myHandler != null) {
            myHandler.removeCallbacksAndMessages(null)
        }
        mbInitOk = false
    }

    @Synchronized
    fun dbExist(): Boolean {
        return !sharedHelper!!.getBooleanSharedPreferences(LauncherUtils.MY_MENU_ICON_SQL_FLAG)
    }

    override fun onStart() {
        super.onStart()
        LogUtils.i(TAG, "onStart: ")
    }

    override fun onStop() {
        super.onStop()
        if (menuDialog!!.isShowing()) {
            menuDialog!!.dismiss()
        }
        LogUtils.i(TAG, "onStop: ")
    }

    @Subscribe(threadMode = ThreadMode.MainThread)
    fun onThemeChange(msg: ThemeChangeEvent) {
        LogUtils.d(TAG, "onThemeChange msg.themeIsChanging == " + msg.themeIsChanging)
        if (msg.themeIsChanging) {
            refreshTheme()
            initAdapter(LauncherActivity.themeTag)
        }
    }

    override fun onUsbMusicChange() {
        usbMusicEnable = IconStatusBean.getInstance().hasUsbMusic
        LogUtils.d(TAG, "onUsbMusicChange hasUsbMusic == $usbMusicEnable")
        refreshUsbIconStatus(resources.getString(R.string.su2_usb_music), usbMusicEnable)
    }

    override fun onMyMusicChange() {
        myMusicEnable = IconStatusBean.getInstance().hasMyMusic
        LogUtils.d(TAG, "onMyMusicChange hasMyMusic == $myMusicEnable")
        refreshUsbIconStatus(resources.getString(R.string.su2_my_music), myMusicEnable)
    }

    override fun onUsbVideoChange() {
        videoEnable = IconStatusBean.getInstance().isVideoEnable
        refreshUsbIconStatus(resources.getString(R.string.su2_video), videoEnable)
    }

    override fun onMyVideoChange() {
        videoEnable = IconStatusBean.getInstance().isVideoEnable
        refreshUsbIconStatus(resources.getString(R.string.su2_video), videoEnable)
    }

    override fun onUsbPhotoChange() {
        photoEnable = IconStatusBean.getInstance().isPhotoEnable
        refreshUsbIconStatus(resources.getString(R.string.su2_picture), photoEnable)
    }

    override fun onMyPhotoChange() {
        photoEnable = IconStatusBean.getInstance().isPhotoEnable
        refreshUsbIconStatus(resources.getString(R.string.su2_picture), photoEnable)
    }

    override fun onIgnStatusChange() {
        ignEnable = IconStatusBean.getInstance().isIgnEnable
        svmEnable = IconStatusBean.getInstance().isSvmEnable
        LogUtils.d(TAG, "onIgnStatusChange() -> ignEnable:$ignEnable,svmEnable:$svmEnable")
        refreshUsbIconStatus(resources.getString(R.string.su2_AirClean), ignEnable)
        refreshUsbIconStatus(resources.getString(R.string.ku_usm), LauncherUtils.judgeToShowUsm(ignEnable))
        refreshUsbIconStatus(resources.getString(R.string.su2_Svm), svmEnable)
        refreshUsbIconStatus(resources.getString(R.string.air_seat_control), ignEnable)
    }

    override fun onPhoneStateChanged(isConnected: Boolean) {
        refreshUsbIconStatus(resources.getString(R.string.bt_music), !isConnected)
    }

    @Subscribe(threadMode = ThreadMode.MainThread)
    fun onGearstatusChange(svmStatusEvent: SvmStatusEvent) {
        svmEnable = IconStatusBean.getInstance().isSvmEnable
        LogUtils.d(TAG, "onGearstatusChange(...) -> svmEnable:$svmEnable")
        refreshUsbIconStatus(resources.getString(R.string.su2_Svm), svmEnable)
    }

    @Subscribe(threadMode = ThreadMode.MainThread)
    fun onGridColumnsChanged(event: GridColumnsChangedEvent) {
        LogUtils.d(TAG, "onGridColumnsChanged(...) -> columns:${event.columns}")
        updateSelectedIcon()
    }

    @Subscribe(threadMode = ThreadMode.MainThread)
    fun onThirdPartyAppsChanged(event: ThirdPartyAppsChangedEvent) {
        LogUtils.d(TAG, "onThirdPartyAppsChanged()")
        if (!mbInitOk) {
            LogUtils.d(TAG, "onThirdPartyAppsChanged -> Init not finished!")
            return
        }
        try {
            // 清空候选 map → 重建（含第三方段）→ 后台重读 DB 列表并刷新适配器
            dbMap!!.clear()
            startActivityHelper!!.initAllMenuData(null, dbMap)
            Thread(initDbListRunnable).start()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun refreshUsbIconStatus(iconName: String, enable: Boolean) {
        LogUtils.d(TAG, "refreshUsbIconStatus() iconName == $iconName")
        LogUtils.d(TAG, "refreshUsbIconStatus() enable == $enable")
        val index = startActivityHelper!!.getIconIndex(list!!, iconName)
        LogUtils.d(TAG, "refreshUsbIconStatus() == $index")
        if (index != -1 && index < list!!.size) {
            val iconBean = list!![index]
            iconBean.notEnable = enable
            list!![index] = iconBean
            if (adapters != null) {
                for (myGridViewAdpter in adapters!!) {
                    myGridViewAdpter!!.notifyDataSetChanged()
                }
                return
            }
            return
        }
        if (index == -1) {
            LogUtils.w(TAG, "refreshUsbIconStatus() index == -1")
        } else {
            LogUtils.w(TAG, "refreshUsbIconStatus() -> $iconName index >= " + list!!.size)
        }
    }

    override fun onSeatControlOptionChanged(iState: Int) {
        if (!mbInitOk && iState == 0) {
            LogUtils.i(TAG, "onSeatControlOptionChanged(...) -> iState:$iState,Init no finished!")
            return
        }
        LogUtils.i(TAG, "onSeatControlOptionChanged(...) -> iState:$iState")
        if (miSeatSupport != iState) {
            miSeatSupport = iState
            startActivityHelper!!.initAllMenuData(null, dbMap)
            updateSelectedIcon()
        }
    }

    override fun onAllMenuIconsChanged(strPackage: String, bEnable: Boolean) {
        mstrIconPackage = strPackage
        mbIconEnable = bEnable
        if (!mbInitOk) {
            LogUtils.i(TAG, "onAllMenuIconsChanged(...) -> strPackage:$strPackage,bEnable:$bEnable,Init no finished!")
            return
        }
        LogUtils.i(TAG, "onAllMenuIconsChanged(...) -> strPackage:$strPackage,bEnable:$bEnable")
        startActivityHelper!!.initAllMenuData(null, dbMap)
        updateSelectedIcon()
    }

    companion object {
        private const val START_RADIO_BAND = "start_radio_band"
        private const val START_RADIO_FREQUENCY = "start_radio_frequency"
        private const val START_RADIO_OWNER = "start_radio_owner"
        private const val TAG = "MyMenuActivityLog"
        private const val THEME_TABLE = "theme_table"
    }
}
