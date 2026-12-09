package com.hsae.d531mc.launcher
import com.hsae.d531mc.launcher.ui.R
import com.hsae.d531mc.launcher.core.AppState
import com.hsae.d531mc.launcher.core.event.GridColumnsChangedEvent
import com.hsae.d531mc.launcher.ui.utils.GridColumnsManager
import com.hsae.d531mc.launcher.ui.utils.IconBean
import com.hsae.d531mc.launcher.core.utils.IconStatusBean
import com.hsae.d531mc.launcher.core.utils.LanguageManager
import com.hsae.d531mc.launcher.ui.presenter.LauncherPresenter
import com.hsae.d531mc.launcher.ui.utils.LauncherUtils
import com.hsae.d531mc.launcher.core.utils.LogUtils
import com.hsae.d531mc.launcher.ui.utils.StartActivityHelper
import com.hsae.d531mc.launcher.core.event.ThemeChangeEvent
import com.hsae.d531mc.launcher.ui.utils.UsbStatusManager
import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.AbsListView
import android.widget.BaseAdapter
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

class SecondaryMenuActivity : Activity(), UsbStatusManager.UsbStatusLisenter, LauncherPresenter.PhoneStateLisenter {
    private var gridAdapter: GridAdapter? = null
    private var gridView: GridView? = null
    private var ivTitleIcon: ImageView? = null
    private var llMusicBg: LinearLayout? = null
    private var mPresenter: LauncherPresenter? = null
    private var myMusicEnable: Boolean = false
    private var startActivityHelper: StartActivityHelper? = null
    private var startStyle: Int = 0
    private var tvTitletitle: TextView? = null
    private var usbMusicEnable: Boolean = false
    private var list: MutableList<IconBean> = ArrayList()
    private val miArrayId = intArrayOf(R.drawable.public_first_pre_bg, R.drawable.public_second_pre_bg, R.drawable.public_third_pre_bg)
    private var themeTag: Int = 0
    private var isCarLifeConnected = false
    private var isThemeChanged = false
    // 列数 4/6/8 动态切换：二级菜单单页网格跟随配置
    private var mColumns: Int = 4
    private var mItemW: Int = 214
    private var mItemH: Int = 230
    private var mHandler: Handler = Handler()

    private var mLanguageLisenter: LanguageManager.LanguageLisenter = object : LanguageManager.LanguageLisenter {
        override fun onLanguageChange() {
            try {
                if (startStyle != 0 || !mPresenter!!.isCarLifeConnected()) {
                    isCarLifeConnected = false
                } else {
                    isCarLifeConnected = true
                }
                list.clear()
                if (startStyle == 0) {
                    LogUtils.i(TAG, "onLanguageChange -> initMusicView()")
                    usbMusicEnable = IconStatusBean.getInstance().hasUsbMusic
                    myMusicEnable = IconStatusBean.getInstance().hasMyMusic
                    initMusicView()
                } else {
                    LogUtils.i(TAG, "onLanguageChange -> initBaiduView()")
                    initBaiduView()
                }
                themeTag = LauncherActivity.themeTag
                refreshTheme(themeTag)
                if (gridAdapter != null) {
                    gridAdapter!!.notifyDataSetChanged()
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private val iconClickListener = View.OnClickListener { view ->
        when (view.id) {
            R.id.iv_custome_title_back -> {
                when (AppState.app.getSecondMenuReturnFlag()) {
                    1 -> {
                        val intent = Intent()
                        intent.setClass(applicationContext, LauncherActivity::class.java)
                        startActivity(intent)
                        LogUtils.i(TAG, "OnClickListener() -> Jump to LauncherActivity page!")
                    }
                    2 -> {
                        val intent2 = Intent()
                        intent2.setClass(applicationContext, AllMenuActivity::class.java)
                        if (startStyle == 0) {
                            intent2.putExtra(AllMenuActivity.ALL_MENU_ITEM_KEY, resources.getString(R.string.su2_music))
                        } else {
                            intent2.putExtra(AllMenuActivity.ALL_MENU_ITEM_KEY, resources.getString(R.string.su2_baidu))
                        }
                        startActivity(intent2)
                        LogUtils.i(TAG, "OnClickListener() -> Jump to AllMenuActivity page!")
                    }
                    3 -> {
                        val intent3 = Intent()
                        intent3.setClass(applicationContext, MyMenuActivity::class.java)
                        startActivity(intent3)
                        LogUtils.i(TAG, "OnClickListener() -> Jump to MyMenuActivity page!")
                    }
                    else -> LogUtils.d(TAG, "OnClickListener() -> default!")
                }
                finish()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        LogUtils.i(TAG, "SecondaryMenuActivity onCreate")
        setContentView(R.layout.su2_music)
        val ivBack = findViewById(R.id.iv_custome_title_back) as ImageView
        llMusicBg = findViewById(R.id.su2_music) as LinearLayout
        ivBack.setOnClickListener(iconClickListener)
        gridView = findViewById(R.id.gridview) as GridView
        mColumns = GridColumnsManager.getColumns(applicationContext)
        applyGridColumns()
        ivTitleIcon = findViewById(R.id.iv_custome_icon) as ImageView
        tvTitletitle = findViewById(R.id.tv_custome_title) as TextView
        startActivityHelper = StartActivityHelper(this)
        try {
            val intent = intent
            startStyle = intent.getIntExtra(
                LauncherUtils.SECINDARY_MENU_KEY,
                if (AppState.app.getSecondMenuCurrentPage() == AppState.BAIDU_MENU_FRONT) 1 else 0
            )
        } catch (e: Exception) {
            LogUtils.i(TAG, "Exception:$e")
        }
        mPresenter = LauncherPresenter.getInstance(this)
        list.clear()
        if (startStyle == 0) {
            LogUtils.d(TAG, "onCreate: initMusicView() usbEnable:$usbMusicEnable myMusicEnable:$myMusicEnable")
            initMusicView()
        } else {
            LogUtils.d(TAG, "onCreate: initBaiduView()")
            initBaiduView()
        }
        themeTag = LauncherActivity.themeTag
        mHandler.post { refreshTheme(themeTag) }
        UsbStatusManager.getInstance().registerUsbStatusLisenter(this)
        mPresenter!!.registPhoneStateLisenter(this)
        LanguageManager.getInstance().registerMapVolumeLisenter(mLanguageLisenter)
        EventBus.getDefault().register(this)
        if (startStyle == 0) {
            isCarLifeConnected = mPresenter!!.isCarLifeConnected()
            usbMusicEnable = IconStatusBean.getInstance().hasUsbMusic
            myMusicEnable = IconStatusBean.getInstance().hasMyMusic
            refreshGridView()
            refreshUsbIconStatus(resources.getString(R.string.su2_usb_music), usbMusicEnable)
            refreshUsbIconStatus(resources.getString(R.string.su2_my_music), myMusicEnable)
            refreshUsbIconStatus(resources.getString(R.string.bt_music), !isCarLifeConnected)
            refreshUsbIconStatus(resources.getString(R.string.su2_CarLife), isCarLifeConnected)
            LogUtils.d(TAG, "onCreate(...) -> isCarLifeConnected:$isCarLifeConnected")
            gridAdapter!!.notifyDataSetChanged()
        } else {
            refreshGridView()
        }
        LogUtils.d("David", "SecondaryMenuActivity onCreate done")
    }

    private fun refreshTheme(theme: Int) {
        LogUtils.d(TAG, "refreshTheme() themeTag == $themeTag")
        when (themeTag) {
            0 -> {
                if (startStyle == 0) {
                    ivTitleIcon!!.setBackgroundResource(R.drawable.su2_music_edit_1)
                } else {
                    ivTitleIcon!!.setBackgroundResource(R.drawable.su2_baidu_edit_1)
                }
                llMusicBg!!.setBackgroundResource(R.drawable.su2_first_bg)
            }
            1 -> {
                llMusicBg!!.setBackgroundResource(R.drawable.su2_second_bg)
                if (startStyle == 0) {
                    ivTitleIcon!!.setBackgroundResource(R.drawable.su2_music_edit_2)
                } else {
                    ivTitleIcon!!.setBackgroundResource(R.drawable.su2_baidu_edit_2)
                }
            }
            2 -> {
                if (startStyle == 0) {
                    ivTitleIcon!!.setBackgroundResource(R.drawable.su2_music_edit_3)
                } else {
                    ivTitleIcon!!.setBackgroundResource(R.drawable.su2_baidu_edit_3)
                }
                llMusicBg!!.setBackgroundResource(R.drawable.su2_third_bg)
            }
        }
    }

    private fun initBaiduView() {
        tvTitletitle!!.setText(R.string.su2_baidu)
        initIcon(getString(R.string.su2_baidumap), getString(R.string.baidumap_package_name), getString(R.string.baidumap_class_name), R.drawable.su2_map_menu_icon_1, R.drawable.su2_map_menu_icon_2, R.drawable.su2_map_menu_icon_3)
        initIcon(getString(R.string.su2_baidu_menu), getString(R.string.baid_menu_package_name), getString(R.string.baid_menu_package_name), R.drawable.su2_map_icon_1, R.drawable.su2_map_icon_2, R.drawable.su2_map_icon_3)
        initIcon(getString(R.string.su2_duerOS), getString(R.string.DuerOS_package_name), getString(R.string.DuerOS_class_name), R.drawable.su2_dueros_icon_1, R.drawable.su2_dueros_icon_2, R.drawable.su2_dueros_icon_3)
        initIcon(getString(R.string.su2_baidu_weather), getString(R.string.baidumap_package_name), getString(R.string.baid_weather_package_name), R.drawable.su2_weather_icon_1, R.drawable.su2_weather_icon_2, R.drawable.su2_weather_icon_3)
        initIcon(getString(R.string.su2_baidu_violation), getString(R.string.baidumap_package_name), getString(R.string.su2_baidu_violation), R.drawable.su2_violation_icon_1, R.drawable.su2_violation_icon_2, R.drawable.su2_violation_icon_3)
        initIcon(getString(R.string.su2_baidu_park), getString(R.string.baidumap_package_name), getString(R.string.baid_park_package_name), R.drawable.su2_park_icon_1, R.drawable.su2_park_icon_2, R.drawable.su2_park_icon_3)
        initIcon(getString(R.string.su2_baidu_home), getString(R.string.baid_home_package_name), getString(R.string.baid_home_package_name), R.drawable.su2_cartohome_icon_1, R.drawable.su2_cartohome_icon_2, R.drawable.su2_cartohome_icon_3)
    }

    private fun initMusicView() {
        tvTitletitle!!.setText(R.string.su2_music)
        initIcon(getString(R.string.su2_my_music), getString(R.string.usb_package_name), getString(R.string.my_music_package_name), R.drawable.su2_my_music_icon_1, R.drawable.su2_my_music_icon_2_nor, R.drawable.su2_my_music_icon_3)
        initIcon(getString(R.string.su2_usb_music), getString(R.string.usb_package_name), getString(R.string.usb_class_name), R.drawable.su2_usb_music_icon_1, R.drawable.su2_usb_icon_2_nor, R.drawable.su2_usb_music_icon_3)
        initIcon(getString(R.string.bt_music), getString(R.string.bt_package_name), getString(R.string.bt_class_name), R.drawable.su2_btmusic_icon_1, R.drawable.su2_bt_music_icon_2_nor, R.drawable.su2_btmusic_icon_3)
        initIcon(getString(R.string.su2_CarLife), getString(R.string.CarLife_package_name), getString(R.string.CarLife_class_name), R.drawable.su2_carlife_icon_1, R.drawable.su2_carlife_icon_2_nor, R.drawable.su2_carlife_icon_3)
        if (LauncherUtils.isHighConfigurationCar()) {
            initIcon(getString(R.string.su2_qqmusic), getString(R.string.qqmusic_package_name), getString(R.string.qqmusic_class_name), R.drawable.su2_qqmusic_icon_1, R.drawable.su2_qqmusic_icon_2_nor, R.drawable.su2_qqmusic_icon_3)
            initIcon(getString(R.string.su2_kaola), getString(R.string.kaola_package_name), getString(R.string.kaola_class_name), R.drawable.su2_kaola_icon_1, R.drawable.su2_kaola_icon_2_nor, R.drawable.su2_kaola_icon_3)
            LogUtils.d(TAG, "initMusicView() -> isHighConfigurationCar() == true!")
            return
        }
        LogUtils.d(TAG, "initMusicView() -> isHighConfigurationCar() == false!")
    }

    private fun refreshGridView() {
        gridAdapter = GridAdapter()
        gridView!!.setAdapter(gridAdapter as ListAdapter)
    }

    /** 按列数配置注入网格列数/列宽/间距，并计算 item 缩放尺寸 */
    private fun applyGridColumns() {
        if (gridView == null) {
            return
        }
        gridView!!.setNumColumns(mColumns)
        gridView!!.setColumnWidth(GridColumnsManager.propItemWidth(mColumns, 214))
        gridView!!.setHorizontalSpacing(GridColumnsManager.hSpacing(mColumns, 12))
        gridView!!.setVerticalSpacing(GridColumnsManager.vSpacing(mColumns, 12))
        mItemW = GridColumnsManager.propItemWidth(mColumns, 214)
        mItemH = GridColumnsManager.itemHeight(mColumns, 230)
        LogUtils.i(TAG, "applyGridColumns() -> columns:$mColumns,itemW:$mItemW,itemH:$mItemH")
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

    private fun initIcon(name: String, packageName: String, className: String, resource: Int, resource1: Int, resource2: Int) {
        val iconBean = IconBean()
        iconBean.name = name
        iconBean.packageName = packageName
        iconBean.className = className
        iconBean.resource = resource
        iconBean.resource1 = resource1
        iconBean.resource2 = resource2
        if (getString(R.string.su2_usb_music) == name) {
            iconBean.notEnable = usbMusicEnable
        } else if (getString(R.string.su2_my_music) == name) {
            iconBean.notEnable = myMusicEnable
        } else if (getString(R.string.bt_music) == name) {
            iconBean.notEnable = !isCarLifeConnected
        } else if (getString(R.string.su2_CarLife) == name) {
            iconBean.notEnable = isCarLifeConnected
        }
        list.add(iconBean)
        LogUtils.d("David", "initIcon" + iconBean.name)
    }

    override fun onResume() {
        super.onResume()
        LogUtils.i(TAG, "onResume() -> startStyle:$startStyle")
        if (AppState.app != null) {
            AppState.app.saveHomePageLocation(AppState.CURRENT_HOME_PAGE_LOCATION, AppState.SECOND_MENU_FRONT)
            AppState.app.setSecondMenuCurrentPage(if (startStyle == 0) AppState.SECOND_MENU_FRONT else AppState.BAIDU_MENU_FRONT)
        }
    }

    override fun onUsbMusicChange() {
        val hasUsbMusic = IconStatusBean.getInstance().hasUsbMusic
        LogUtils.d(TAG, "onUsbMusicChange hasUsbMusic == $hasUsbMusic")
        refreshUsbIconStatus(resources.getString(R.string.su2_usb_music), hasUsbMusic)
        gridAdapter!!.notifyDataSetChanged()
    }

    override fun onMyMusicChange() {
        val hasMyMusic = IconStatusBean.getInstance().hasMyMusic
        LogUtils.d(TAG, "onMyMusicChange hasMyMusic == $hasMyMusic")
        refreshUsbIconStatus(resources.getString(R.string.su2_my_music), hasMyMusic)
        gridAdapter!!.notifyDataSetChanged()
    }

    override fun onUsbVideoChange() {}

    override fun onMyVideoChange() {}

    override fun onUsbPhotoChange() {}

    override fun onMyPhotoChange() {}

    override fun onIgnStatusChange() {
        LogUtils.d(TAG, "SecondaryMenuActivity() ->  onIgnStatusChange!")
    }

    override fun onPhoneStateChanged(isConnected: Boolean) {
        LogUtils.d(TAG, "onPhoneStateChanged(...) ->  isConnected:$isConnected")
        isCarLifeConnected = isConnected
        refreshUsbIconStatus(resources.getString(R.string.bt_music), !isConnected)
        refreshUsbIconStatus(resources.getString(R.string.su2_CarLife), isConnected)
        gridAdapter!!.notifyDataSetChanged()
    }

    private inner class GridAdapter : BaseAdapter() {
        override fun getCount(): Int = list.size

        override fun getItem(i: Int): Any = list[i]

        override fun getItemId(i: Int): Long = 0L

        override fun isEnabled(position: Int): Boolean = true

        override fun getView(i: Int, view: View?, viewGroup: ViewGroup?): View? {
            var convertView = view
            val holder: ViewHolder
            val secondholder: SecondViewHolder
            if (isThemeChanged) {
                convertView = null
                isThemeChanged = false
            }
            when (themeTag) {
                0, 2 -> {
                    var h: ViewHolder
                    if (convertView == null) {
                        convertView = LayoutInflater.from(this@SecondaryMenuActivity).inflate(R.layout.all_menu_item, null as ViewGroup?)
                        applyItemSize(convertView!!, false)
                        h = ViewHolder()
                        h.tv = convertView!!.findViewById(R.id.tv_name) as TextView
                        h.tvIcon = convertView.findViewById(R.id.tv_icon) as ImageView
                        convertView.tag = h
                        holder = h
                    } else {
                        holder = convertView.tag as ViewHolder
                    }
                    val iconBean = list[i]
                    if (iconBean != null) {
                        holder.tv!!.text = iconBean.name
                        if (themeTag == 0) {
                            holder.tvIcon!!.setBackgroundResource(iconBean.resource)
                            holder.tvIcon!!.setImageDrawable(resources.getDrawable(R.drawable.public_first_icon_selector))
                        } else {
                            holder.tvIcon!!.setBackgroundResource(iconBean.resource2)
                            holder.tvIcon!!.setImageDrawable(resources.getDrawable(R.drawable.public_third_icon_selector))
                        }
                        if (!iconBean.notEnable) {
                            holder.tvIcon!!.alpha = 0.2f
                        } else {
                            holder.tvIcon!!.alpha = 1.0f
                        }
                    }
                }
                1 -> {
                    var s: SecondViewHolder
                    if (convertView == null) {
                        convertView = LayoutInflater.from(this@SecondaryMenuActivity).inflate(R.layout.all_menu_item_other, null as ViewGroup?)
                        applyItemSize(convertView!!, true)
                        s = SecondViewHolder()
                        s.llItemImage = convertView!!.findViewById(R.id.su2_all_menu_item) as ImageView
                        s.tvItemName = convertView.findViewById(R.id.tv_name) as TextView
                        convertView.tag = s
                        secondholder = s
                    } else {
                        secondholder = convertView.tag as SecondViewHolder
                    }
                    val secondIconBean = list[i]
                    if (secondIconBean != null) {
                        secondholder.tvItemName!!.text = secondIconBean.name
                        secondholder.llItemImage!!.setBackgroundResource(secondIconBean.resource1)
                        if (!secondIconBean.notEnable) {
                            secondholder.llItemImage!!.alpha = 0.2f
                        } else {
                            secondholder.llItemImage!!.alpha = 1.0f
                        }
                    }
                }
            }
            if (convertView != null) {
                (convertView as ViewGroup).getChildAt(0).tag = Integer.valueOf(i)
                convertView.setOnTouchListener { v, event ->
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
                                LogUtils.d(TAG, "getView(...) -> onClick(ACTION_DOWN) -> ACTION_DOWN")
                                ivView.setImageDrawable(resources.getDrawable(miArrayId[themeTag]))
                                ivView.scaleType = ImageView.ScaleType.FIT_XY
                                tvView.alpha = 0.55f
                            }
                            MotionEvent.ACTION_UP -> {
                                if (ivView != null && bChanged) {
                                    if (list != null) {
                                        if (iItemPos >= 0 && iItemPos < list.size) {
                                            val iconBean2 = list[iItemPos]
                                            if (iconBean2 != null) {
                                                if (!iconBean2.notEnable) {
                                                    LogUtils.d(TAG, "getView(...) -> onClick(ACTION_UP) -> iconBean.notEnable == false! iItemPos:$iItemPos")
                                                } else {
                                                    LogUtils.d(TAG, "getView(...) -> onClick(ACTION_UP) -> startActivityHelper.startIconIntent()! iItemPos:$iItemPos")
                                                    startActivityHelper!!.startIconIntent(iconBean2)
                                                }
                                            } else {
                                                LogUtils.d(TAG, "getView(...) -> onClick(ACTION_UP) -> iconBean == null! iItemPos:$iItemPos")
                                            }
                                        } else {
                                            LogUtils.d(TAG, "getView(...) -> onClick(ACTION_UP) -> iItemPos < 0 || iItemPos >= list.size()! iItemPos:$iItemPos")
                                        }
                                    } else {
                                        LogUtils.d(TAG, "getView(...) -> onClick(ACTION_UP) -> list == null! iItemPos:$iItemPos")
                                    }
                                    AutoSettings.getInstance().SetBeepAction()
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
                                LogUtils.d(TAG, "getView(...) -> onClick(ACTION_CANCEL) -> ACTION_CANCEL")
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
                        LogUtils.w(TAG, "getView(...) -> onClick(...) -> v.getTag() == null!")
                    }
                    true
                }
            } else {
                LogUtils.w(TAG, "getView(...) -> vClickEvent == null!")
            }
            return convertView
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

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        LogUtils.d(TAG, "onNewIntent() ")
        val style = intent.getIntExtra(
            LauncherUtils.SECINDARY_MENU_KEY,
            if (AppState.app.getSecondMenuCurrentPage() == AppState.BAIDU_MENU_FRONT) 1 else 0
        )
        LogUtils.i(TAG, "onNewIntent() startStyle:$startStyle,sytle:$style")
        if (startStyle != style) {
            startStyle = style
            if (startStyle == 0 && mPresenter!!.isCarLifeConnected()) {
                isCarLifeConnected = true
            } else {
                isCarLifeConnected = false
            }
            list.clear()
            if (startStyle == 0) {
                LogUtils.d(TAG, "onNewIntent: initMusicView()")
                usbMusicEnable = IconStatusBean.getInstance().hasUsbMusic
                myMusicEnable = IconStatusBean.getInstance().hasMyMusic
                initMusicView()
            } else {
                LogUtils.d(TAG, "onNewIntent: initBaiduView()")
                initBaiduView()
            }
            themeTag = LauncherActivity.themeTag
            refreshTheme(themeTag)
            if (gridAdapter != null) {
                gridAdapter!!.notifyDataSetChanged()
            }
        }
    }

    override fun onStart() {
        super.onStart()
        LogUtils.i(TAG, "onStart: ")
    }

    override fun onPause() {
        super.onPause()
        isThemeChanged = false
    }

    override fun onStop() {
        super.onStop()
        LogUtils.i(TAG, "onStop: ")
    }

    override fun onDestroy() {
        super.onDestroy()
        LogUtils.i(TAG, "onDestroy: ")
        EventBus.getDefault().unregister(this)
        UsbStatusManager.getInstance().unregisterUsbStatusLisenter(this)
        LanguageManager.getInstance().unregisterMapVolumeLisenter(mLanguageLisenter)
        mPresenter!!.unRegistPhoneStateLisenter(this)
        if (startActivityHelper != null) {
            startActivityHelper!!.onDestroy()
            startActivityHelper = null
        }
        mPresenter = null
        if (gridView != null) {
            gridView = null
        }
        if (gridAdapter != null) {
            gridAdapter = null
        }
        if (mHandler != null) {
            mHandler.removeCallbacksAndMessages(null)
        }
    }

    @Subscribe(threadMode = ThreadMode.MainThread)
    fun onThemeChange(msg: ThemeChangeEvent) {
        LogUtils.d(TAG, "onThemeChange msg.themeIsChanging == " + msg.themeIsChanging)
        isThemeChanged = true
        if (msg.themeIsChanging) {
            themeTag = LauncherActivity.themeTag
            refreshTheme(themeTag)
            refreshGridView()
        }
    }

    @Subscribe(threadMode = ThreadMode.MainThread)
    fun onGridColumnsChanged(event: GridColumnsChangedEvent) {
        LogUtils.d(TAG, "onGridColumnsChanged(...) -> columns:${event.columns}")
        mColumns = event.columns
        applyGridColumns()
        isThemeChanged = true
        refreshGridView()
    }

    fun refreshUsbIconStatus(iconName: String, enable: Boolean) {
        if (startStyle == 1) {
            LogUtils.d(TAG, "refreshUsbIconStatus() baidu icon not refresh")
            return
        }
        LogUtils.d(TAG, "refreshUsbIconStatus() iconName == $iconName")
        LogUtils.d(TAG, "refreshUsbIconStatus() enable == $enable")
        val index = startActivityHelper!!.getIconIndex(list, iconName)
        LogUtils.d(TAG, "refreshUsbIconStatus() == $index")
        if (index != -1 && index < list.size) {
            val iconBean = list[index]
            iconBean.notEnable = enable
            list[index] = iconBean
        } else if (index == -1) {
            LogUtils.d(TAG, "refreshUsbIconStatus() index == -1")
        } else {
            LogUtils.d(TAG, "refreshUsbIconStatus() -> $iconName index >= " + list.size)
        }
    }

    companion object {
        private const val TAG = "SecondaryMenuActivityLog"
        private const val THEME_TABLE = "theme_table"
    }
}
