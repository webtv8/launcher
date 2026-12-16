package com.hsae.d531mc.launcher
import com.hsae.d531mc.launcher.ui.R
import com.hsae.d531mc.launcher.core.AppState
import com.hsae.d531mc.launcher.ui.view.menuview.DragGridBaseAdapter
import com.hsae.d531mc.launcher.ui.view.menuview.DragGridView
import com.hsae.d531mc.launcher.ui.dialog.AllMenuDialog
import com.hsae.d531mc.launcher.core.event.GridColumnsChangedEvent
import com.hsae.d531mc.launcher.ui.utils.GridColumnsManager
import com.hsae.d531mc.launcher.ui.utils.IconBean
import com.hsae.d531mc.launcher.ui.theme.utils.AppListFilter
import com.hsae.d531mc.launcher.core.utils.IconStatusBean
import com.hsae.d531mc.launcher.core.utils.LanguageManager
import com.hsae.d531mc.launcher.ui.utils.LauncherUtils
import com.hsae.d531mc.launcher.core.utils.LogUtils
import com.hsae.d531mc.launcher.ui.utils.MyOpenHelper
import com.hsae.d531mc.launcher.ui.adapter.MyViewPagerAdapter
import com.hsae.d531mc.launcher.ui.utils.SharedHelper
import com.hsae.d531mc.launcher.ui.utils.StartActivityHelper
import com.hsae.d531mc.launcher.core.event.SvmStatusEvent
import com.hsae.d531mc.launcher.core.event.ThemeChangeEvent
import com.hsae.d531mc.launcher.core.event.ThirdPartyAppsChangedEvent
import com.hsae.d531mc.launcher.ui.utils.ThirdPartyIconFactory
import com.hsae.d531mc.launcher.ui.utils.UsbStatusManager
import com.hsae.d531mc.launcher.core.event.UserChangedEvent
import com.hsae.d531mc.launcher.core.contract.AllMenuIconsChangedListener
import com.hsae.d531mc.launcher.core.contract.SeatControlOptionListener
import android.app.Activity
import android.content.Intent
import android.content.res.Configuration
import android.database.sqlite.SQLiteDatabase
import android.os.Bundle
import android.os.Handler
import android.os.Message
import android.os.RemoteException
import android.support.v4.view.ViewPager
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.AbsListView
import android.widget.BaseAdapter
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ListAdapter
import android.widget.RelativeLayout
import android.widget.TextView
import com.hsae.autosdk.reverse.Reverse
import com.hsae.autosdk.settings.AutoSettings
import com.hsae.autosdk.vehicle.Vehicle
import de.greenrobot.event.EventBus
import de.greenrobot.event.Subscribe
import de.greenrobot.event.ThreadMode

class AllMenuActivity : Activity(), UsbStatusManager.UsbStatusLisenter, SeatControlOptionListener, AllMenuIconsChangedListener {
    private var btphoneIntent: Intent? = null
    private var currentAdapter: MyGridViewAdpter? = null
    private var dbList: List<IconBean>? = null
    private var dbMap: MutableMap<String, IconBean>? = null
    private var gridAdapter: MyGridViewAdpter? = null
    private var gridViews: Array<DragGridView?>? = null
    private var group: LinearLayout? = null
    private var ivPoints: Array<ImageView?>? = null
    private var ivSettingMenu: ImageView? = null
    private var ivTitleBarIcon: ImageView? = null
    private var menuDialog: AllMenuDialog? = null
    private var kaolaIntent: Intent? = null
    private var llall_menu: LinearLayout? = null
    private var mMapItemPageNum: HashMap<String, ItemPageNum>? = null
    private var mbCreateOk: Boolean = false
    private var mbIconEnable: Boolean = false
    private var mbInitOk: Boolean = false
    private var mediaIntent: Intent? = null
    private var miInitCount: Int = 0
    private var miSeatSupport: Int = 0
    private var miUserId: Int = 0
    private var mstrIconPackage: String? = null
    private var myGridViewAdpters: Array<MyGridViewAdpter?>? = null
    private var myLanguageLisenter: MyLanguageLisenter? = null
    private var myOpenHelper: MyOpenHelper? = null
    private var pictureIntent: Intent? = null
    private var qqMusicIntent: Intent? = null
    private var radioIntent: Intent? = null
    private var readDatabase: SQLiteDatabase? = null
    private var rlViewPagerBg: RelativeLayout? = null
    private var sharedHelper: SharedHelper? = null
    private var startActivityHelper: StartActivityHelper? = null
    private var totalPage: Int = 0
    private var tvSwitch: TextView? = null
    private var tvTitleBarTitle: TextView? = null
    private var videoIntent: Intent? = null
    private var viewPager: ViewPager? = null
    private var viewPagerAdapter: MyViewPagerAdapter? = null
    private var viewPagerList: MutableList<View>? = null
    private var TABLE_NAEM = "item_position"
    private var themeTag: Int = 0
    private var list: MutableList<IconBean> = ArrayList()
    private var mListCurrent: MutableList<IconBean> = ArrayList()

    /** 应用列表模式：仅显示 CarLife/导航/第三方安装应用，不显示系统其他内置图标。
     *  复用全部菜单的整套 UI 与适配器，只在数据层过滤；此模式下不持久化拖拽排序。 */
    private var mFilterMode: Boolean = false
    // 列数 4/6/8 动态切换：mPageSize = 列数×行数（16/30/48），item 尺寸整体等比缩放
    private var mColumns: Int = 4
    private var mPageSize: Int = 16
    private var mItemW: Int = 214
    private var mItemH: Int = 230
    private val miArrayId = intArrayOf(R.drawable.public_first_pre_bg, R.drawable.public_second_pre_bg, R.drawable.public_third_pre_bg)
    private var ignEnable = false
    private var videoEnable = false
    private var photoEnable = false
    private var svmEnable = false
    private var mbFirstStart = true

    private var myHandler: Handler = object : Handler() {
        override fun handleMessage(msg: Message) {
            super.handleMessage(msg)
            when (msg.what) {
                GET_DATA -> {
                    IconStatusBean.getInstance().cameraType = msg.arg1
                    IconStatusBean.getInstance().svmStatus = msg.arg2
                    svmEnable = IconStatusBean.getInstance().isSvmEnable
                    ignEnable = IconStatusBean.getInstance().isIgnEnable
                    LogUtils.d(TAG, "handleMessage(...) -> ignEnable:$ignEnable,svmEnable:$svmEnable")
                    refreshUsbIconStatus(resources.getString(R.string.ku_usm), LauncherUtils.judgeToShowUsm(ignEnable))
                    refreshUsbIconStatus(resources.getString(R.string.su2_Svm), svmEnable)
                    refreshUsbIconStatus(resources.getString(R.string.air_seat_control), ignEnable)
                    if (!mbInitOk && miSeatSupport != 0) {
                        mbInitOk = true
                        onSeatControlOptionChanged(miSeatSupport)
                    }
                    if (mstrIconPackage != null && resources.getString(R.string.ble_package_name) == mstrIconPackage) {
                        onAllMenuIconsChanged(mstrIconPackage!!, mbIconEnable)
                        mstrIconPackage = null
                    }
                }
                100 -> {
                    LogUtils.d(TAG, "myHandler what == INIT_DB_LIST! bDbEnable:" + msg.arg1 + ",bDataChanged:" + msg.arg2)
                    if (msg.arg1 == 1) {
                        if (dbList != null && dbList!!.size != 0) {
                            LogUtils.d(TAG, "handleMessage(...) -> dbList.size():" + dbList!!.size + ",list.size()：" + list.size)
                            if (list.size != dbList!!.size) {
                                myOpenHelper!!.clearTable(readDatabase!!, TABLE_NAEM + AppState.mUserId)
                                sharedHelper!!.setBooleanSharedPreferences(LauncherUtils.ALL_MENU_SQL_FLAG + AppState.mUserId, true)
                                LogUtils.w(TAG, "handleMessage(...) -> Clear db table datas!")
                                mListCurrent.clear()
                                mListCurrent.addAll(list)
                                saveAllMenuEditStatus(true)
                            } else {
                                mListCurrent.clear()
                                mListCurrent.addAll(dbList!!)
                                LogUtils.i(TAG, "handleMessage(...) -> init data from db!")
                                saveAllMenuEditStatus(false)
                            }
                        } else {
                            LogUtils.w(TAG, "handleMessage(...) -> dbList == null || dbList.size() == 0")
                        }
                    } else {
                        LogUtils.w(TAG, "handleMessage(...) -> Database data is abnormal!")
                        mListCurrent.clear()
                        mListCurrent.addAll(list)
                        saveAllMenuEditStatus(msg.arg2 == 1)
                    }
                    // 应用列表入口固定置顶：兼容旧数据库里该入口在末尾的顺序
                    moveAppListEntryToFront()
                    // 应用列表模式：在构建分页适配器前过滤数据源（CarLife/导航/第三方）
                    applyAppFilter()
                    initAdapter(themeTag)
                    if (!mbInitOk && miSeatSupport != 0) {
                        mbInitOk = true
                        onSeatControlOptionChanged(miSeatSupport)
                    }
                }
            }
        }
    }

    private var mRunnableInitData: Runnable = object : Runnable {
        override fun run() {
            miSeatSupport = AppState.app.getAirSeatState()
            if (miSeatSupport == 0 && miInitCount < 10) {
                if (myHandler != null) {
                    LogUtils.i(TAG, "mRunnableInitData() -> postDelayed(100) -> miSeatSupport:$miSeatSupport,miInitCount:$miInitCount")
                    myHandler.postDelayed(this, 100L)
                    miInitCount++
                    return
                }
                return
            }
            LogUtils.i(TAG, "mRunnableInitData() -> initDate() -> miSeatSupport:$miSeatSupport")
            initDate()
            mbCreateOk = true
        }
    }

    private val iconClickListener = View.OnClickListener { view ->
        when (view.id) {
            R.id.iv_custome_title_back -> {
                val intent = Intent()
                intent.setClass(applicationContext, LauncherActivity::class.java)
                startActivity(intent)
            }
            R.id.iv_custome_setting_menu -> {
                if (menuDialog != null && !menuDialog!!.isShowing) {
                    menuDialog!!.show()
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        LogUtils.i(TAG, "onCreate")
        super.onCreate(savedInstanceState)
        mFilterMode = intent?.getBooleanExtra(EXTRA_FILTER_APPS, false) == true
        LogUtils.i(TAG, "onCreate -> mFilterMode:$mFilterMode")
        setContentView(R.layout.all_menu)
        startActivityHelper = StartActivityHelper(this)
        initView()
        menuDialog = AllMenuDialog(this)
        refreshBackGround()
        mRunnableInitData.run()
    }

    private fun initDBData(): List<IconBean>? {
        val listTmp = ArrayList<IconBean>()
        try {
            LogUtils.i(TAG, "initDBData() -> Table name：$TABLE_NAEM$miUserId")
            val dbList = myOpenHelper!!.queryList(readDatabase!!, TABLE_NAEM + miUserId, dbMap!!, listTmp)
            return if (dbList != null) {
                dbList
            } else null
        } catch (e: Exception) {
            e.printStackTrace()
            return null
        }
    }

    private fun initDB() {
        LogUtils.d(TAG, "initDB: ")
        myOpenHelper = MyOpenHelper.getInstance(applicationContext)
        sharedHelper = SharedHelper(this)
        readDatabase = MyOpenHelper.getReadDatabase(applicationContext)
    }

    private fun initView() {
        themeTag = LauncherActivity.themeTag
        val ivBack = findViewById(R.id.iv_custome_title_back) as ImageView
        ivSettingMenu = findViewById(R.id.iv_custome_setting_menu) as ImageView
        ivSettingMenu!!.visibility = View.VISIBLE
        ivSettingMenu!!.setOnClickListener(iconClickListener)
        ivTitleBarIcon = findViewById(R.id.iv_custome_icon) as ImageView
        ivTitleBarIcon!!.setBackgroundResource(R.drawable.su2_all_menu)
        if (themeTag == 0) {
            ivTitleBarIcon!!.setBackgroundResource(R.drawable.all_menu_edit1)
        } else if (themeTag == 1) {
            ivTitleBarIcon!!.setBackgroundResource(R.drawable.all_menu_edit2)
        } else {
            ivTitleBarIcon!!.setBackgroundResource(R.drawable.all_menu_edit3)
        }
        tvTitleBarTitle = findViewById(R.id.tv_custome_title) as TextView
        tvTitleBarTitle!!.setText(R.string.launcher_all_menu)
        llall_menu = findViewById(R.id.su2_all_menu) as LinearLayout
        viewPager = findViewById(R.id.viewpager) as ViewPager
        group = findViewById(R.id.points) as LinearLayout
        ivBack.setOnClickListener(iconClickListener)
        AppState.app.setSeatControlListener(this)
        AppState.app.registerAllMenuIconsChangedListener(this)
    }

    private fun initDate() {
        dbMap = HashMap()
        startActivityHelper!!.initData(list, dbMap!!)
        miUserId = AppState.mUserId
        myLanguageLisenter = MyLanguageLisenter()
        LanguageManager.getInstance().registerMapVolumeLisenter(myLanguageLisenter!!)
        UsbStatusManager.getInstance().registerUsbStatusLisenter(this)
        EventBus.getDefault().register(this)
        Thread(Runnable {
            initDbList(true)
            var status = 0
            var cameratype = 0
            try {
                status = Vehicle.getInstance().getGearStatus()
                cameratype = Reverse.getInstance().getCameraType()
                LogUtils.d(TAG, "GearStatus:$status")
            } catch (e: RemoteException) {
                e.printStackTrace()
            }
            val msg = Message()
            msg.what = GET_DATA
            msg.arg1 = cameratype
            msg.arg2 = status
            myHandler.sendMessage(msg)
        }).start()
    }

    @Synchronized
    private fun initDbList(bFirstStart: Boolean): Boolean {
        LogUtils.d(TAG, "initDbList() mUserId：$miUserId")
        initDB()
        dbList = null
        var bDbEanble = false
        var bDataChanged = false
        if (dbExist()) {
            bDbEanble = true
            var bEquals = true
            dbList = initDBData()
            var i = 0
            while (i < dbList!!.size) {
                val iconBean = dbList!![i]
                if (iconBean == null) {
                    bDbEanble = false
                    LogUtils.d(TAG, "initDbList() -> iconBean == null!")
                } else {
                    LogUtils.d(TAG, "initDbList() -> iconBean.name：" + iconBean.name)
                    val iconBeanDefault: IconBean? = list[i]
                    if (bEquals && (iconBeanDefault == null || iconBeanDefault.name != iconBean.name)) {
                        bEquals = false
                    }
                    var j = dbList!!.size - 1
                    while (i < j) {
                        val iconBeanLast = dbList!![j]
                        if (iconBeanLast == null) {
                            bDbEanble = false
                            LogUtils.w(TAG, "initDbList() -> iconBeanLast == null!")
                        } else if (iconBean.name != null && iconBean.name == iconBeanLast.name) {
                            bDbEanble = false
                            LogUtils.d(TAG, "initDbList() -> iconBean.name == iconBeanLast.name ：" + iconBean.name)
                        }
                        j--
                    }
                }
                if (!bDbEanble) {
                    bDataChanged = true
                    myOpenHelper!!.clearTable(readDatabase!!, TABLE_NAEM + miUserId)
                    sharedHelper!!.setBooleanSharedPreferences(LauncherUtils.ALL_MENU_SQL_FLAG + miUserId, true)
                    LogUtils.w(TAG, "initDbList(...) -> Clear db table datas!Using default data!")
                    break
                }
                i++
            }
            if (bDbEanble) {
                if (bEquals) {
                    bDbEanble = false
                    bDataChanged = true
                    myOpenHelper!!.clearTable(readDatabase!!, TABLE_NAEM + miUserId)
                    sharedHelper!!.setBooleanSharedPreferences(LauncherUtils.ALL_MENU_SQL_FLAG + miUserId, true)
                    dbList = null
                    LogUtils.w(TAG, "initDbList(...) -> The same item! Clear db table datas!Using default data!")
                } else {
                    LogUtils.i(TAG, "initDbList() -> Using db data!")
                }
            } else {
                LogUtils.i(TAG, "initDbList() -> Using default data!")
                dbList = null
            }
        } else {
            bDataChanged = false
        }
        myHandler.obtainMessage(100, if (bDbEanble) 1 else 0, if (bDataChanged) 1 else 0).sendToTarget()
        return bDbEanble
    }

    private fun judgeToSaveCurrentPageNum(strName: String, iPos: Int) {
        if (mMapItemPageNum == null) {
            mMapItemPageNum = HashMap()
        }
        if (mMapItemPageNum!!.get(strName) == null) {
            mMapItemPageNum!!.put(strName, ItemPageNum(strName, iPos, if (iPos >= mPageSize) 1 else 0))
        } else {
            mMapItemPageNum!!.get(strName)!!.setPos(iPos)
            mMapItemPageNum!!.get(strName)!!.setPage(if (iPos < mPageSize) 0 else 1)
        }
        LogUtils.d(TAG, "judgeToSaveCurrentPageNum() -> name:$strName,pos:$iPos,Page num:" + (mMapItemPageNum!!.get(strName)!!.getPage() + 1))
    }

    private fun refreshColumns() {
        mColumns = GridColumnsManager.getColumns(applicationContext)
        mPageSize = GridColumnsManager.getPageSize(mColumns)
        LogUtils.i(TAG, "refreshColumns() -> columns:$mColumns,pageSize:$mPageSize")
    }

    /**
     * 应用列表模式的数据过滤：只保留 CarLife、导航类内置图标与全部第三方安装应用，
     * 移除系统其他内置图标（收音机/电话/设置/蓝牙/USB 音乐等）。
     * 就地过滤 mListCurrent，使适配器/分页/点击全部沿用现有逻辑，仅内容变化。
     */
    /** 把虚拟「应用列表」入口移到首位；旧数据库保存的顺序可能把它放在末尾，此处统一纠正。 */
    private fun moveAppListEntryToFront() {
        if (mFilterMode) return
        val index = mListCurrent.indexOfFirst { it != null && AppListFilter.APP_LIST_PACKAGE == it.packageName }
        if (index > 0) {
            val entry = mListCurrent.removeAt(index)
            mListCurrent.add(0, entry)
            LogUtils.i(TAG, "moveAppListEntryToFront: $index -> 0")
        }
    }

    private fun applyAppFilter() {
        if (!mFilterMode) return
        val kept = mListCurrent.filter { bean ->
            bean != null && com.hsae.d531mc.launcher.ui.theme.utils.AppListFilter.shouldShow(
                bean.packageName,
                bean.iconType == IconBean.ICON_TYPE_THIRD_PARTY
            )
        }
        LogUtils.i(TAG, "applyAppFilter -> ${mListCurrent.size} -> ${kept.size}")
        mListCurrent.clear()
        mListCurrent.addAll(kept)
    }

    private fun initAdapter(theme: Int) {
        refreshColumns()
        mItemW = if (theme == 1) GridColumnsManager.propItemWidth(mColumns, 215) else GridColumnsManager.propItemWidth(mColumns, 214)
        mItemH = GridColumnsManager.itemHeight(mColumns, if (theme == 1) 225 else 230)
        totalPage = Math.ceil(mListCurrent.size.toDouble() / mPageSize.toDouble()).toInt()
        LogUtils.i(TAG, "totalPage is  : $totalPage")
        viewPagerList = ArrayList()
        myGridViewAdpters = arrayOfNulls(totalPage)
        gridViews = arrayOfNulls(totalPage)
        for (i in 0 until totalPage) {
            val gridView = initGridView(theme)
            gridViews!![i] = gridView
            if (theme == 1) {
                myGridViewAdpters!![i] = MyGridViewAdpter(true, i, mPageSize)
                myGridViewAdpters!![i]!!.setVisibleStatus(true)
                gridView.setAdapter(myGridViewAdpters!![i] as ListAdapter)
            } else {
                myGridViewAdpters!![i] = MyGridViewAdpter(false, i, mPageSize)
                myGridViewAdpters!![i]!!.setVisibleStatus(true)
                gridView.setAdapter(myGridViewAdpters!![i] as ListAdapter)
            }
            viewPagerList!!.add(gridView)
        }
        viewPagerAdapter = MyViewPagerAdapter(viewPagerList)
        viewPager!!.setAdapter(viewPagerAdapter)
        // 圆点无条件清空重建：列数切换到单页（totalPage==1）时若保留旧圆点，
        // 会出现"1 页内容却显示多个分页圆点"的残留（对齐 MyMenuActivity 写法）
        group!!.removeAllViews()
        if (totalPage > 1) {
            ivPoints = arrayOfNulls(totalPage)
            for (i in 0 until totalPage) {
                ivPoints!![i] = ImageView(this)
                if (i == 0) {
                    LogUtils.d(TAG, "position is 0 ")
                    viewPager!!.setCurrentItem(0)
                    ivPoints!![i]!!.setImageResource(R.drawable.page_focuese)
                } else {
                    ivPoints!![i]!!.setImageResource(R.drawable.page_unfocused)
                }
                ivPoints!![i]!!.setPadding(8, 8, 8, 8)
                group!!.addView(ivPoints!![i])
            }
            viewPager!!.setOnPageChangeListener(object : ViewPager.SimpleOnPageChangeListener() {
                override fun onPageSelected(position: Int) {
                    LogUtils.i(TAG, "onPageSelected(...) -> position:$position")
                    AppState.app.setAllMenuCurrentPage(position)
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
    }

    private fun initGridView(theme: Int): DragGridView {
        val gridView = (if (theme == 1) View.inflate(this, R.layout.item_other_gridview, null) else View.inflate(this, R.layout.item_gridview, null)) as DragGridView
        gridView.setNumColumns(mColumns)
        if (theme == 1) {
            gridView.setColumnWidth(GridColumnsManager.propItemWidth(mColumns, 214))
            gridView.setHorizontalSpacing(GridColumnsManager.hSpacing(mColumns, 8))
            gridView.setVerticalSpacing(GridColumnsManager.vSpacing(mColumns, 10))
        } else {
            gridView.setColumnWidth(mItemW)
            gridView.setHorizontalSpacing(GridColumnsManager.hSpacing(mColumns, 16))
            gridView.setVerticalSpacing(GridColumnsManager.vSpacing(mColumns, 12))
        }
        return gridView
    }

    /** 非 4 列时按整体缩放系数调整 item 尺寸（图标+文字整体等比缩小） */
    private fun applyItemSize(view: View, isSecondStyle: Boolean) {
        if (mColumns == 4) {
            return
        }
        view.layoutParams = AbsListView.LayoutParams(mItemW, mItemH)
        val scale = GridColumnsManager.getScale(mColumns)
        val tv = view.findViewById(R.id.tv_name) as TextView
        tv.textSize = GridColumnsManager.textSize(scale)
        if (isSecondStyle) {
            (tv.layoutParams as ViewGroup.MarginLayoutParams).topMargin = (116 * scale).toInt()
            // 主题1 图标显式尺寸（原图标 214×220 等比），弃用 background 铺满拉伸
            val bgIcon = view.findViewById(R.id.su2_all_menu_item) as ImageView
            val bgIconLp = bgIcon.layoutParams
            bgIconLp.width = mItemW
            bgIconLp.height = mItemW * 220 / 215
            bgIcon.scaleType = ImageView.ScaleType.FIT_XY
            bgIcon.layoutParams = bgIconLp
        } else {
            // 主题0/2 图标显式尺寸（原图标 200×214 等比），弃用 scaleX/scaleY 中心缩放
            val icon = view.findViewById(R.id.tv_icon) as ImageView
            val iconLp = icon.layoutParams
            iconLp.width = mItemW * 200 / 214
            iconLp.height = mItemW * 214 / 214
            icon.scaleType = ImageView.ScaleType.FIT_XY
            icon.layoutParams = iconLp
            // 文字底边与图标底边对齐（回到图标底部预留带内）；item 高按 4/行数 缩，
            // alignParentBottom 会使文字悬在图标下方
            val tvLp = tv.layoutParams as RelativeLayout.LayoutParams
            tvLp.addRule(RelativeLayout.ALIGN_PARENT_BOTTOM, 0)
            tvLp.addRule(RelativeLayout.ALIGN_BOTTOM, R.id.tv_icon)
            tv.layoutParams = tvLp
        }
    }

    private fun saveAllMenuEditStatus(bChanged: Boolean) {
        // 应用列表模式是过滤后的虚拟视图，禁止持久化，避免覆盖「全部菜单」的真实排序数据
        if (mFilterMode) {
            LogUtils.d(TAG, "saveAllMenuEditStatus() -> skip in filter mode")
            return
        }
        LogUtils.d(TAG, "saveAllMenuEditStatus() -> size():" + mListCurrent.size + ",bChanged:$bChanged")
        if (bChanged || mbFirstStart) {
            if (myHandler != null) {
                myHandler.post {
                    var iIndex = -1
                    for (iconBean in mListCurrent) {
                        iIndex++
                        if (iconBean != null) {
                            judgeToSaveCurrentPageNum(iconBean.name!!, iIndex)
                        }
                    }
                }
            }
        }
        if (mbFirstStart) {
            mbFirstStart = false
        }
    }

    private fun refreshBackGround() {
        LogUtils.d(TAG, "refreshBackGround")
        if (themeTag == 1) {
            llall_menu!!.setBackgroundResource(R.drawable.su2_second_bg)
        } else if (themeTag == 2) {
            llall_menu!!.setBackgroundResource(R.drawable.su2_third_bg)
        } else {
            llall_menu!!.setBackgroundResource(R.drawable.su2_first_bg)
        }
    }

    override fun onUsbMusicChange() {}

    override fun onMyMusicChange() {}

    override fun onResume() {
        super.onResume()
        if (AppState.app != null) {
            AppState.app.saveHomePageLocation(AppState.CURRENT_HOME_PAGE_LOCATION, AppState.ALL_MENU_FRONT)
            AppState.app.setSecondMenuReturnFlag(2)
            AppState.app.setMyMenuReturnHomeFlag(false)
        }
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
        LogUtils.d(TAG, "onIgnStatusChange() -> Vehicle.getInstance().isAccOn():" + Vehicle.getInstance().isAccOn())
        refreshUsbIconStatus(resources.getString(R.string.su2_AirClean), ignEnable)
        refreshUsbIconStatus(resources.getString(R.string.ku_usm), LauncherUtils.judgeToShowUsm(ignEnable))
        refreshUsbIconStatus(resources.getString(R.string.su2_Svm), svmEnable)
        refreshUsbIconStatus(resources.getString(R.string.air_seat_control), ignEnable)
    }

    fun refreshUsbIconStatus(iconName: String, enable: Boolean) {
        LogUtils.d(TAG, "refreshUsbIconStatus() iconName == $iconName")
        LogUtils.d(TAG, "refreshUsbIconStatus() enable == $enable")
        val index = startActivityHelper!!.getIconIndex(mListCurrent, iconName)
        LogUtils.d(TAG, "refreshUsbIconStatus() -> iconName:$iconName,index:$index,mListCurrent.size():" + mListCurrent.size)
        if (index != -1 && index < mListCurrent.size) {
            val iconBean = mListCurrent[index]
            iconBean.notEnable = enable
            mListCurrent[index] = iconBean
            if (myGridViewAdpters != null) {
                for (myGridViewAdpter in myGridViewAdpters!!) {
                    LogUtils.d(TAG, "refreshUsbIconStatus() -> MyGridViewAdpter +++")
                    myGridViewAdpter!!.notifyDataSetChanged()
                }
                return
            }
            return
        }
        if (index == -1) {
            LogUtils.d(TAG, "refreshUsbIconStatus() -> $iconName is no exist!")
        } else {
            LogUtils.d(TAG, "refreshUsbIconStatus() -> $iconName index >= " + mListCurrent.size)
        }
    }

    override fun onSeatControlOptionChanged(iState: Int) {
        if ((!mbInitOk && iState == 0) || !mbCreateOk) {
            LogUtils.i(TAG, "onSeatControlOptionChanged(...) -> iState:$iState,mbCreateOk:$mbCreateOk,Init no finished!")
            return
        }
        LogUtils.i(TAG, "onSeatControlOptionChanged(...) -> iState:$iState")
        if (miSeatSupport != iState) {
            miSeatSupport = iState
            var bNeedSaveDb = false
            if (iState == 1) {
                if (dbMap != null && !dbMap!!.containsKey(resources.getString(R.string.air_seat_control_package_name))) {
                    startActivityHelper!!.initData(list, dbMap!!)
                    LogUtils.d(TAG, "onSeatControlOptionChanged(iState == 1) -> initData(list, dbMap!!)!")
                }
                if (mListCurrent != null) {
                    var iBeforeIndex = -1
                    try {
                        iBeforeIndex = startActivityHelper!!.getIconIndex(mListCurrent, resources.getString(R.string.ku_usm))
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                    LogUtils.i(TAG, "onSeatControlOptionChanged(iState == 1) -> iUsmIndex：$iBeforeIndex,mListCurrent.size:" + mListCurrent.size)
                    if (iBeforeIndex != -1 && iBeforeIndex < mListCurrent.size) {
                        mListCurrent.add(iBeforeIndex + 1, dbMap!!.get(resources.getString(R.string.air_seat_control_package_name))!!)
                    } else if (mListCurrent.size >= mPageSize) {
                        mListCurrent.add(mPageSize + 1, dbMap!!.get(resources.getString(R.string.air_seat_control_package_name))!!)
                    } else {
                        mListCurrent.add(dbMap!!.get(resources.getString(R.string.air_seat_control_package_name))!!)
                    }
                    bNeedSaveDb = true
                }
            } else if (iState == -1) {
                if (dbMap != null && dbMap!!.containsKey(resources.getString(R.string.air_seat_control_package_name))) {
                    startActivityHelper!!.initData(list, dbMap!!)
                    LogUtils.d(TAG, "onSeatControlOptionChanged(iState == -1) -> initData(list, dbMap!!)!")
                }
                val iIndex = startActivityHelper!!.getIconIndex(mListCurrent, resources.getString(R.string.air_seat_control))
                if (iIndex != -1 && iIndex < mListCurrent.size) {
                    mListCurrent.removeAt(iIndex)
                    bNeedSaveDb = true
                    LogUtils.d(TAG, "onSeatControlOptionChanged(...) -> mListCurrent.remove(...)!")
                }
            } else {
                refreshUsbIconStatus(resources.getString(R.string.air_seat_control), false)
            }
            if (bNeedSaveDb) {
                if (dbExist()) {
                    LogUtils.d(TAG, "onSeatControlOptionChanged() -> dbreset: updataData")
                    myHandler.post {
                        myOpenHelper!!.clearTable(readDatabase!!, TABLE_NAEM + AppState.mUserId)
                        myOpenHelper!!.insertData(readDatabase!!, TABLE_NAEM + AppState.mUserId, mListCurrent)
                    }
                } else {
                    LogUtils.d(TAG, "onSeatControlOptionChanged() -> dbreset: insertData")
                    myHandler.post {
                        myOpenHelper!!.insertData(readDatabase!!, TABLE_NAEM + AppState.mUserId, mListCurrent)
                        sharedHelper!!.setBooleanSharedPreferences(LauncherUtils.ALL_MENU_SQL_FLAG + AppState.mUserId, false)
                    }
                }
                if (iState == 1) {
                    refreshUsbIconStatus(resources.getString(R.string.air_seat_control), ignEnable)
                } else if (myGridViewAdpters != null) {
                    for (myGridViewAdpter in myGridViewAdpters!!) {
                        LogUtils.d(TAG, "MyGridViewAdpter ++")
                        myGridViewAdpter!!.notifyDataSetChanged()
                    }
                }
                saveAllMenuEditStatus(true)
                return
            }
            LogUtils.d(TAG, "onSeatControlOptionChanged() -> Not need to save db!")
        }
    }

    override fun onAllMenuIconsChanged(strPackage: String, bEnable: Boolean) {
        mstrIconPackage = strPackage
        mbIconEnable = bEnable
        if (!mbInitOk) {
            LogUtils.i(TAG, "onAllMenuIconsChanged(...) -> strPackage:$strPackage,bEnable:$bEnable,Init no finished!")
        } else {
            LogUtils.i(TAG, "onAllMenuIconsChanged(...) -> strPackage:$strPackage,bEnable:$bEnable")
            refreshView(true)
        }
    }

    private inner class MyGridViewAdpter internal constructor(
        theme: Boolean,
        mIndex: Int,
        private val mPargerSize: Int
    ) : BaseAdapter(), DragGridBaseAdapter {
        private var bHighConfigCar: Boolean = false
        private var bLongPress: Boolean = false
        private var isSecondStyle: Boolean = theme
        private var miIndex: Int = mIndex
        private var tmpList: List<IconBean>? = null
        private var mHidePosition: Int = -1
        private var visibleStatus: Boolean = true
        private var isScrool: Boolean = false
        private var curPage: Int = 0

        fun getMiIndex(): Int = miIndex

        private val mRunnableJudgeItemLongPress = Runnable {
            LogUtils.d(TAG, "mRunnableJudgeItemLongPress() -> OnItemLongClickListener(...) -> miIndex:$miIndex")
            bLongPress = true
            try {
                currentAdapter = myGridViewAdpters!![miIndex]
                gridViews!![miIndex]!!.setIndex(currentAdapter!!.getMiIndex() * mPageSize)
                gridViews!![miIndex]!!.postLongThread()
            } catch (e: Exception) {
                e.printStackTrace()
            }
            AutoSettings.getInstance().SetBeepAction()
        }

        init {
            LogUtils.d(TAG, "MyGridViewAdpter() isSecondStyle is : $isSecondStyle")
            LogUtils.d(TAG, "MyGridViewAdpter() miIndex is : $mIndex")
            LogUtils.d(TAG, "MyGridViewAdpter() mPargerSize is : $mPargerSize")
            if (gridViews!![miIndex] != null) {
                gridViews!![miIndex]!!.setOnStopDragListener(object : DragGridView.OnStopDragListener {
                    override fun onStopDragListener() {
                        LogUtils.d(TAG, "OnStopDragListener() +++")
                        bLongPress = false
                    }
                })
            }
        }

        override fun isEnabled(position: Int): Boolean = true

        override fun getCount(): Int {
            return if (mListCurrent.size > (miIndex + 1) * mPargerSize) mPargerSize else mListCurrent.size - miIndex * mPargerSize
        }

        override fun getItem(arg0: Int): Any {
            LogUtils.d(TAG, "getItemId  is :" + (miIndex * mPargerSize + arg0))
            return mListCurrent[miIndex * mPargerSize + arg0]
        }

        override fun getItemId(arg0: Int): Long = (miIndex * mPargerSize + arg0).toLong()

        override fun getView(position: Int, view: View?, parent: ViewGroup?): View {
            var view2: View? = null
            val pos = position + miIndex * mPargerSize
            if (isSecondStyle) {
                view2 = LayoutInflater.from(this@AllMenuActivity).inflate(R.layout.all_menu_item_other, parent, false)
                applyItemSize(view2!!, true)
                val holder = SecondViewHolder()
                holder.llItemImage = view2!!.findViewById(R.id.su2_all_menu_item) as ImageView
                holder.tvItemName = view2.findViewById(R.id.tv_name) as TextView
                val iconBean = mListCurrent[pos]
                if (iconBean != null) {
                    if (iconBean.iconType == IconBean.ICON_TYPE_THIRD_PARTY) {
                        // 第三方图标为合成好的整体 Drawable，无三态资源；按当前主题从工厂取
                        holder.llItemImage!!.background =
                            ThirdPartyIconFactory.getIcon(applicationContext, iconBean.packageName, themeTag) ?: iconBean.iconDrawable
                    } else {
                        holder.llItemImage!!.setBackgroundResource(iconBean.resource1)
                    }
                    holder.tvItemName!!.text = iconBean.name
                    if (!iconBean.notEnable && visibleStatus) {
                        holder.llItemImage!!.alpha = 0.2f
                    } else {
                        holder.llItemImage!!.alpha = 1.0f
                    }
                } else {
                    LogUtils.d(TAG, "IconBean == null")
                }
            } else {
                view2 = LayoutInflater.from(this@AllMenuActivity).inflate(R.layout.all_menu_item, null as ViewGroup?)
                applyItemSize(view2!!, false)
                val holder2 = ViewHolder()
                holder2.tv = view2!!.findViewById(R.id.tv_name) as TextView
                holder2.tvIcon = view2.findViewById(R.id.tv_icon) as ImageView
                val iconBean2 = mListCurrent[pos]
                if (iconBean2 != null) {
                    holder2.tv!!.text = iconBean2.name
                    when (themeTag) {
                        0 -> {
                            if (iconBean2.iconType == IconBean.ICON_TYPE_THIRD_PARTY) {
                                holder2.tvIcon!!.background =
                                    ThirdPartyIconFactory.getIcon(applicationContext, iconBean2.packageName, themeTag) ?: iconBean2.iconDrawable
                                holder2.tvIcon!!.setImageDrawable(null)
                            } else {
                                holder2.tvIcon!!.setBackgroundResource(iconBean2.resource)
                                holder2.tvIcon!!.setImageDrawable(resources.getDrawable(R.drawable.public_first_icon_selector))
                            }
                        }
                        2 -> {
                            if (iconBean2.iconType == IconBean.ICON_TYPE_THIRD_PARTY) {
                                holder2.tvIcon!!.background =
                                    ThirdPartyIconFactory.getIcon(applicationContext, iconBean2.packageName, themeTag) ?: iconBean2.iconDrawable
                                holder2.tvIcon!!.setImageDrawable(null)
                            } else {
                                holder2.tvIcon!!.setBackgroundResource(iconBean2.resource2)
                                holder2.tvIcon!!.setImageDrawable(resources.getDrawable(R.drawable.public_third_icon_selector))
                            }
                        }
                    }
                    if (!iconBean2.notEnable && visibleStatus) {
                        holder2.tvIcon!!.alpha = 0.2f
                    } else {
                        holder2.tvIcon!!.alpha = 1.0f
                    }
                } else {
                    LogUtils.d(TAG, "IconBean == null")
                }
            }
            if (view2 != null) {
                (view2 as ViewGroup).getChildAt(0).tag = Integer.valueOf(pos)
                view2.setOnTouchListener { v, event ->
                    if (v == null) {
                        LogUtils.e(TAG, "OnTouchListener() -> v == null getAction():" + event.action)
                        return@setOnTouchListener false
                    }
                    LogUtils.d(TAG, "OnTouchListener() -> getAction():" + event.action)
                    val ivView = (v as ViewGroup).getChildAt(0) as ImageView
                    val tvView = v.getChildAt(1) as TextView
                    val bChanged = ivView.alpha == 1.0f
                    if (ivView.tag != null) {
                        val iItemPos = (ivView.tag as Int).toInt()
                        when (event.action) {
                            MotionEvent.ACTION_DOWN -> {
                                if (myHandler != null) {
                                    myHandler.removeCallbacks(mRunnableJudgeItemLongPress)
                                    myHandler.postDelayed(mRunnableJudgeItemLongPress, 500L)
                                    LogUtils.d(TAG, "getView(...) -> onClick(ACTION_DOWN) -> postDelayed(...)!")
                                } else {
                                    LogUtils.d(TAG, "getView(...) -> onClick(ACTION_DOWN) -> myHandler == null!")
                                }
                                ivView.setImageDrawable(resources.getDrawable(miArrayId[themeTag]))
                                ivView.scaleType = ImageView.ScaleType.FIT_XY
                                tvView.alpha = 0.55f
                                bLongPress = false
                            }
                            MotionEvent.ACTION_UP -> {
                                if (myHandler != null) {
                                    myHandler.removeCallbacks(mRunnableJudgeItemLongPress)
                                }
                                if (bLongPress) {
                                    if (gridViews!![miIndex] != null) {
                                        gridViews!![miIndex]!!.finishedDrag()
                                    }
                                    bLongPress = false
                                } else if (ivView != null && bChanged) {
                                    if (mListCurrent != null) {
                                        if (iItemPos >= 0 && iItemPos < mListCurrent.size) {
                                            val iconBean3 = mListCurrent[iItemPos]
                                            if (iconBean3 != null) {
                                                if (!iconBean3.notEnable) {
                                                    LogUtils.d(TAG, "getView(...) -> onClick(ACTION_UP) -> iconBean.notEnable == false! iItemPos:$iItemPos")
                                                } else {
                                                    LogUtils.d(TAG, "getView(...) -> onClick(ACTION_UP) -> startActivityHelper.startIconIntent()! iItemPos:$iItemPos")
                                                    startActivityHelper!!.startIconIntent(iconBean3)
                                                }
                                            } else {
                                                LogUtils.d(TAG, "getView(...) -> onClick(ACTION_UP) -> iconBean == null! iItemPos:$iItemPos")
                                            }
                                        } else {
                                            LogUtils.d(TAG, "getView(...) -> onClick(ACTION_UP) -> iItemPos < 0 || iItemPos >= mListCurrent.size()! iItemPos:$iItemPos")
                                        }
                                    } else {
                                        LogUtils.d(TAG, "getView(...) -> onClick(ACTION_UP) -> mListCurrent == null! iItemPos:$iItemPos")
                                    }
                                    AutoSettings.getInstance().SetBeepAction()
                                } else if (ivView != null) {
                                    LogUtils.d(TAG, "getView(...) -> onClick(ACTION_UP) -> View disabled!")
                                }
                                if (ivView != null) {
                                    ivView.setImageDrawable(null)
                                    if (tvView.alpha == 0.55f) {
                                        tvView.alpha = 1.0f
                                    }
                                } else {
                                    LogUtils.d(TAG, "getView(...) -> onClick(ACTION_UP) -> v == null!")
                                }
                            }
                            MotionEvent.ACTION_CANCEL -> {
                                if (myHandler != null) {
                                    myHandler.removeCallbacks(mRunnableJudgeItemLongPress)
                                }
                                if (!bLongPress) {
                                    bLongPress = false
                                } else {
                                    LogUtils.d(TAG, "getView(...) -> onClick(ACTION_CANCEL) -> ACTION_CANCEL bLongPress == true!")
                                }
                                if (ivView != null) {
                                    ivView.setImageDrawable(null)
                                    if (tvView.alpha == 0.55f) {
                                        tvView.alpha = 1.0f
                                    }
                                } else {
                                    LogUtils.d(TAG, "getView(...) -> onClick(ACTION_CANCEL) -> v == null!")
                                }
                            }
                        }
                    } else {
                        LogUtils.d(TAG, "getView(...) -> onClick(...) -> v.getTag() == null!")
                    }
                    if (!bLongPress) {
                        return@setOnTouchListener true
                    }
                    LogUtils.d(TAG, "getView(...) -> onClick(...) -> bLongPress == true!")
                    false
                }
            } else {
                LogUtils.d(TAG, "getView(...) -> vClickEvent == null!")
            }
            if (position == mHidePosition) {
                view2!!.visibility = View.INVISIBLE
            }
            return view2!!
        }

        fun setVisibleStatus(visibleStatus: Boolean) {
            this.visibleStatus = visibleStatus
        }

        override fun onStartDrag() {
            bHighConfigCar = LauncherUtils.isHighConfigurationCar()
            if (myHandler != null) {
                myHandler.removeCallbacks(mRunnableJudgeItemLongPress)
            }
            if (bHighConfigCar) {
                LogUtils.d(TAG, "onStartDrag() -> Drag start!")
                tmpList = ArrayList(mListCurrent)
                if (tmpList != null) {
                    LogUtils.d(TAG, "onStartDrag(...) -> tmpList.size():" + tmpList!!.size)
                    for (i in tmpList!!.indices) {
                        try {
                            val icon = tmpList!![i]
                            if (icon != null) {
                                LogUtils.d(TAG, "onStartDrag(...) -> icon.name:" + (icon.name ?: "NULL"))
                            } else {
                                LogUtils.d(TAG, "onStartDrag(...) -> icon == null!")
                            }
                        } catch (e: Exception) {
                            e.printStackTrace()
                            return
                        }
                    }
                    return
                }
                LogUtils.d(TAG, "onStartDrag(...) -> mListCurrent == null!")
                return
            }
            LogUtils.d(TAG, "onStartDrag() -> It's AVC device!")
        }

        override fun reorderItems(oldPosition: Int, newPosition: Int) {
            if (oldPosition < newPosition) {
                for (i in oldPosition until newPosition) {
                    java.util.Collections.swap(mListCurrent, i, i + 1)
                }
            } else if (oldPosition > newPosition) {
                var i2 = oldPosition
                while (i2 > newPosition) {
                    java.util.Collections.swap(mListCurrent, i2, i2 - 1)
                    i2--
                }
            }
            LogUtils.d(TAG, "reorderItems(...)1:  oldPosition == $oldPosition")
            LogUtils.d(TAG, "reorderItems(...)1: newPosition == $newPosition")
        }

        fun reorderItems(list: List<IconBean>, oldPosition: Int, newPosition: Int) {
            LogUtils.d(TAG, "reorderItems(...)2:  oldPosition == $oldPosition")
            LogUtils.d(TAG, "reorderItems(...)2: newPosition == $newPosition")
            if (oldPosition < newPosition) {
                for (i in oldPosition until newPosition) {
                    java.util.Collections.swap(list, i, i + 1)
                }
                return
            }
            if (oldPosition > newPosition) {
                var i2 = oldPosition
                while (i2 > newPosition) {
                    java.util.Collections.swap(list, i2, i2 - 1)
                    i2--
                }
            }
        }

        override fun onStopDrag(oldPosition: Int, newPosition: Int, moveX: Int, moveY: Int) {
            LogUtils.d(TAG, "stop Drag!!!!!!!!!!!!!!")
            LogUtils.d(TAG, "stop old:$oldPosition,new:$newPosition")
            if (isScrool) {
                if (isScrool && curPage == 1) {
                    var iNewPosition = newPosition + mPageSize
                    if (iNewPosition > mListCurrent.size - 1) {
                        reorderItems(tmpList!!, oldPosition, mListCurrent.size - 1)
                        LogUtils.d(TAG, "onStopDrag(...) -> Collections.swap(tmpList, oldPosition, newPosition) -> Step 1!")
                    } else if (iNewPosition <= mListCurrent.size - 1 && oldPosition <= mListCurrent.size - 1 && iNewPosition != oldPosition && iNewPosition != -1) {
                        LogUtils.d(TAG, "onStopDrag(...) -> Collections.swap(tmpList, oldPosition, newPosition) -> Step 2!")
                        java.util.Collections.swap(tmpList!!, oldPosition, iNewPosition)
                    }
                } else if (isScrool && curPage == 0) {
                    var iNewPosition2 = gridViews!![0]!!.pointToPosition(moveX, moveY)
                    if (iNewPosition2 <= mListCurrent.size - 1 && oldPosition <= mListCurrent.size - 1 && iNewPosition2 != oldPosition && iNewPosition2 != -1) {
                        LogUtils.d(TAG, "onStopDrag(...) -> Collections.swap(tmpList, oldPosition, newPosition) -> Step 2!")
                        java.util.Collections.swap(tmpList!!, oldPosition + mPageSize, iNewPosition2)
                    }
                }
                mListCurrent.clear()
                mListCurrent.addAll(tmpList!!)
            }
            isScrool = false
            for (myGridViewAdpter in myGridViewAdpters!!) {
                myGridViewAdpter!!.notifyDataSetChanged()
            }
            if (oldPosition != newPosition) {
                if (mListCurrent != null) {
                    myHandler.post {
                        saveAllMenuEditStatus(true)
                        for (i in mListCurrent.indices) {
                            val icon = mListCurrent[i]
                            if (icon != null) {
                                LogUtils.d(TAG, "onStopDrag(...) -> icon.name:" + (icon.name ?: "NULL"))
                            } else {
                                LogUtils.d(TAG, "onStopDrag(...) -> icon == null!")
                            }
                        }
                    }
                    LogUtils.d(TAG, "onStopDrag(...) -> After mListCurrent.size()：" + mListCurrent.size)
                } else {
                    LogUtils.d(TAG, "onStopDrag(...) -> After mListCurrent == null!")
                }
                // 应用列表模式：拖拽仅调整本次展示顺序，不写入数据库
                if (mFilterMode) {
                    LogUtils.d(TAG, "onStopDrag(...) -> skip db save in filter mode")
                    return
                }
                if (dbExist()) {
                    LogUtils.d(TAG, "onStopDrag(...) -> dbreset: updataData")
                    myHandler.post {
                        myOpenHelper!!.updataData(readDatabase!!, TABLE_NAEM + AppState.mUserId, mListCurrent)
                    }
                    return
                }
                LogUtils.d(TAG, "onStopDrag(...) -> dbreset: insertData")
                myHandler.post {
                    myOpenHelper!!.insertData(readDatabase!!, TABLE_NAEM + AppState.mUserId, mListCurrent)
                    sharedHelper!!.setBooleanSharedPreferences(LauncherUtils.ALL_MENU_SQL_FLAG + AppState.mUserId, false)
                }
                return
            }
            LogUtils.d(TAG, "onStopDrag(...) -> oldPosition == newPosition：$newPosition")
        }

        override fun onScrool(page: Int) {
            if (bHighConfigCar) {
                LogUtils.d(TAG, "onScrool(...) -> Start onScroll，page:$page,curPage:$curPage")
                isScrool = true
                if (viewPager != null && viewPager!!.currentItem != page) {
                    viewPager!!.setCurrentItem(page, true)
                    curPage = page
                    return
                }
                return
            }
            LogUtils.d(TAG, "onScrool(...) -> isHighConfigurationCar() == false!")
        }

        override fun setHideItem(hidePosition: Int) {
            mHidePosition = hidePosition
            notifyDataSetChanged()
        }

        inner class ViewHolder {
            var tv: TextView? = null
            var tvIcon: ImageView? = null
        }

        inner class SecondViewHolder {
            var llItemImage: ImageView? = null
            var tvItemName: TextView? = null
        }
    }

    override fun onStart() {
        super.onStart()
        LogUtils.d(TAG, "onStart: ")
    }

    override fun onNewIntent(intent: Intent) {
        var iPage: Int
        super.onNewIntent(intent)
        if (intent != null && mMapItemPageNum != null) {
            var strName = intent.getStringExtra(ALL_MENU_ITEM_KEY)
            iPage = if (strName != null && mMapItemPageNum!!.get(strName) != null) {
                mMapItemPageNum!!.get(strName)!!.getPage()
            } else {
                AppState.app.getAllMenuCurrentPage()
            }
            LogUtils.i(TAG, "onNewIntent() -> strName:" + (strName ?: "null") + ",iPage:$iPage")
        } else {
            iPage = AppState.app.getAllMenuCurrentPage()
            LogUtils.w(TAG, "onNewIntent() -> getAllMenuCurrentPage():$iPage")
        }
        if (viewPager != null) {
            viewPager!!.setCurrentItem(iPage, false)
        }
    }

    override fun onStop() {
        super.onStop()
        if (menuDialog != null && menuDialog!!.isShowing) {
            menuDialog!!.dismiss()
        }
        LogUtils.d(TAG, "onStop: ")
    }

    @Synchronized
    fun dbExist(): Boolean {
        var z = false
        if (sharedHelper != null) {
            if (sharedHelper!!.getBooleanSharedPreferences(LauncherUtils.ALL_MENU_SQL_FLAG + AppState.mUserId)) {
                LogUtils.d(TAG, "dbExist() -> getBooleanSharedPreferences() == true! return false!")
            } else {
                LogUtils.i(TAG, "dbExist() -> return true!")
                z = true
            }
        } else {
            LogUtils.d(TAG, "dbExist() -> sharedHelper == null! return false!")
        }
        return z
    }

    override fun onDestroy() {
        super.onDestroy()
        LogUtils.d(TAG, "onDestroy() ")
        EventBus.getDefault().unregister(this)
        LanguageManager.getInstance().unregisterMapVolumeLisenter(myLanguageLisenter!!)
        UsbStatusManager.getInstance().unregisterUsbStatusLisenter(this)
        AppState.app.removeSeatControlListener(this)
        AppState.app.unregisterAllMenuIconsChangedListener(this)
        if (menuDialog != null) {
            menuDialog!!.onDestroy()
            menuDialog = null
        }
        mbInitOk = false
        mbCreateOk = false
        mbFirstStart = true
        if (startActivityHelper != null) {
            startActivityHelper!!.onDestroy()
            startActivityHelper = null
        }
        if (myHandler != null) {
            myHandler.removeCallbacksAndMessages(null)
        }
    }

    @Subscribe(threadMode = ThreadMode.MainThread)
    fun onUserChanged(event: UserChangedEvent) {
        LogUtils.d(TAG, "onUserChanged(...) -> CurUserId:" + event.curUserId)
        refreshView(true)
    }

    @Subscribe(threadMode = ThreadMode.MainThread)
    fun onThemeChange(msg: ThemeChangeEvent) {
        LogUtils.d(TAG, "onThemeChange msg.themeIsChanging == " + msg.themeIsChanging)
        if (msg.themeIsChanging) {
            refreshView(false)
        }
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
        refreshView(false)
    }

    @Subscribe(threadMode = ThreadMode.MainThread)
    fun onThirdPartyAppsChanged(event: ThirdPartyAppsChangedEvent) {
        LogUtils.d(TAG, "onThirdPartyAppsChanged()")
        // 与语言切换同链路：清空数据 → initData（含第三方段）→ 重建适配器
        refreshView(true)
    }

    @Synchronized
    private fun refreshView(updateData: Boolean) {
        if (updateData) {
            dbMap = HashMap()
            list = ArrayList()
            startActivityHelper!!.initData(list, dbMap!!)
            miUserId = AppState.mUserId
            Thread { initDbList(false) }.start()
        }
        themeTag = LauncherActivity.themeTag
        LogUtils.d(TAG, "refreshView: getThemeTag() == $themeTag")
        if (!updateData) {
            LogUtils.d(TAG, "refreshView(false) -> initAdapter(themeTag)!")
            if (viewPagerList != null) {
                viewPagerList!!.clear()
            }
            initAdapter(themeTag)
        }
        refreshBackGround()
        if (themeTag == 0) {
            ivTitleBarIcon!!.setBackgroundResource(R.drawable.all_menu_edit1)
        } else if (themeTag == 1) {
            ivTitleBarIcon!!.setBackgroundResource(R.drawable.all_menu_edit2)
        } else {
            ivTitleBarIcon!!.setBackgroundResource(R.drawable.all_menu_edit3)
        }
    }

    private inner class MyLanguageLisenter : LanguageManager.LanguageLisenter {
        override fun onLanguageChange() {
            LogUtils.d(TAG, "AllMenu onLanguageChange()! -> Thread.getId():" + Thread.currentThread().id)
            refreshView(true)
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        LogUtils.d(TAG, "onConfigurationChanged(...) -> newConfig:" + newConfig.orientation)
    }

    private inner class ItemPageNum internal constructor(
        private var strName: String,
        private var iPos: Int,
        private var iPage: Int
    ) {
        fun getName(): String = strName

        fun setName(strName: String) {
            this.strName = strName
        }

        fun getPos(): Int = iPos

        fun setPos(iPos: Int) {
            this.iPos = iPos
        }

        fun getPage(): Int = iPage

        fun setPage(iPage: Int) {
            this.iPage = iPage
        }

        override fun toString(): String {
            return "ItemPageNum{strName='$strName', iPos=$iPos, iPage=$iPage}"
        }
    }

    companion object {
        const val ALL_MENU_ITEM_KEY = "item_key"
        /** Intent 布尔参数：应用列表模式（仅 CarLife/导航/第三方，隐藏系统其他应用）。 */
        const val EXTRA_FILTER_APPS = "filter_apps"
        private const val GET_DATA = 3
        private const val PAGE_TWO_SECOND_POSITION = 17
        private const val TAG = "AllMenuActivityLog"
        private const val THEME_TABLE = "theme_table"
    }
}
