package com.hsae.d531mc.launcher.ui.slideing
import com.hsae.d531mc.launcher.core.utils.ActivityManagerUtils
import com.hsae.d531mc.launcher.core.AppState
import com.hsae.d531mc.launcher.ui.utils.GridColumnsManager
import com.hsae.d531mc.launcher.core.event.HomeIconSelectedEvent
import com.hsae.d531mc.launcher.ui.utils.IconBean
import com.hsae.d531mc.launcher.ui.LauncherActivity
import com.hsae.d531mc.launcher.ui.utils.LauncherUtils
import com.hsae.d531mc.launcher.core.utils.LogUtils
import com.hsae.d531mc.launcher.ui.adapter.MyGridViewAdapter
import com.hsae.d531mc.launcher.ui.adapter.MyViewPagerAdapter
import com.hsae.d531mc.launcher.ui.utils.SharedHelper
import com.hsae.d531mc.launcher.ui.utils.ShortcutBarHelper
import com.hsae.d531mc.launcher.ui.utils.StartActivityHelper
import com.hsae.d531mc.launcher.core.event.ThemeChangeEvent
import com.hsae.d531mc.launcher.core.event.ThirdPartyAppsChangedEvent
import com.hsae.d531mc.launcher.ui.utils.ThirdPartyIconFactory
import com.hsae.d531mc.launcher.core.contract.AllMenuIconsChangedListener
import com.hsae.d531mc.launcher.core.contract.SeatControlOptionListener
import android.app.Activity
import android.os.Bundle
import android.support.v4.view.ViewPager
import android.view.DragEvent
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.GridView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ListAdapter
import android.widget.RelativeLayout
import android.widget.TextView
import com.hsae.autosdk.settings.AutoSettings

import com.hsae.d531mc.launcher.ui.R
import de.greenrobot.event.EventBus
import de.greenrobot.event.Subscribe
import de.greenrobot.event.ThreadMode

class HomeSlidingChoose : Activity(), SeatControlOptionListener, AllMenuIconsChangedListener {
    private var adapters: Array<MyGridViewAdapter?>? = null
    private var currentAdapter: MyGridViewAdapter? = null
    private var currentNum: Int = 0
    private var currentView: View? = null
    private var firstIcon: Int = 0
    private var firstTitle: String? = null
    private var fourIcon: Int = 0
    private var fourTitle: String? = null
    private var group: LinearLayout? = null
    private var iconMap: MutableMap<String, IconBean>? = null
    private var iconMapBaidu: MutableMap<String, IconBean>? = null
    private var iconMapMusic: MutableMap<String, IconBean>? = null
    private var ivBack: ImageView? = null
    private var ivPoints: Array<ImageView?>? = null
    private var ivTitleIcon: ImageView? = null
    private var list: MutableList<IconBean>? = null
    private var llBackCut: LinearLayout? = null
    private var llThemeBg: LinearLayout? = null
    private var mBottomList: MutableList<IconBean>? = null
    private var mBottomPkgList: MutableList<String>? = null
    private var mCurList: MutableList<IconBean>? = null
    private var mbIconEnable: Boolean = false
    private var mbInitOk: Boolean = false
    private var mbShowAll: Boolean = false
    private var miSeatSupport: Int = 0
    private var mlistSecond: MutableList<IconBean>? = null
    private var mstrIconPackage: String? = null
    private var positionList: MutableList<String>? = null
    private var sHelper: SharedHelper? = null
    private var secondIcon: Int = 0
    private var secondTitle: String? = null
    private var startActivityHelper: StartActivityHelper? = null
    private var thirdIcon: Int = 0
    private var thirdTitle: String? = null
    private var totalPage: Int = 0
    private var tvTitletitle: TextView? = null
    private var viewPager: ViewPager? = null
    private var viewPagerAdapter: MyViewPagerAdapter? = null
    private var viewPagerList: MutableList<View>? = null
    private var x: Float = 0.toFloat()
    private var y: Float = 0.toFloat()
    private var themeTag: Int = 0
    private val mPageSize = 12
    private val firstPosition = 0
    private var secondPosition = 1
    private var thirdPosition = 2
    private var fourPosition = 3
    private var hasChanged = false
    private var isDrop = false

    // 快捷栏槽位跟随列数设置（4/6/8），网格本身固定 4列×3行不参与切换
    private var mColumns: Int = 4
    private var shortcutBar: ShortcutBarHelper? = null
    private var slotViews: List<ShortcutBarHelper.Slot> = emptyList()
    private var cfgKeys: List<String> = ArrayList()
    private var dropTargetIndex: Int = -1

    /** 可编辑槽位（第 2~N 槽）的标题持久化键，数量 = 列数 - 1 */
    private fun buildSlotKeys() {
        val keys = ArrayList<String>()
        keys.add(LauncherUtils.SECOND_TITLE)
        keys.add(LauncherUtils.THIRD_TITLE)
        keys.add(LauncherUtils.FOUR_TITLE)
        for (i in 0 until mColumns - 4) {
            keys.add(LauncherUtils.EXTRA_SLOT_TITLE_KEYS[i])
        }
        cfgKeys = keys
    }

    private val myDragLisenter = View.OnDragListener { view, dragEvent ->
        val action = dragEvent.action
        when (action) {
            DragEvent.ACTION_DRAG_STARTED -> {
                LogUtils.d(TAG, "开始拖拽")
                true
            }
            DragEvent.ACTION_DRAG_LOCATION -> {
                x = dragEvent.x
                y = dragEvent.y
                true
            }
            DragEvent.ACTION_DROP -> {
                LogUtils.d(TAG, "释放拖拽的view currentNum = $currentNum")
                val targetIndex = findDropSlotIndex(x)
                if (targetIndex >= 0) {
                    LogUtils.d(TAG, "onDrag: slot index $targetIndex")
                    isDrop = true
                    hasChanged = true
                    dropTargetIndex = targetIndex
                    saveItemResource(targetIndex)
                    currentAdapter!!.setBottomPkgList(mBottomPkgList)
                }
                true
            }
            DragEvent.ACTION_DRAG_ENDED -> {
                LogUtils.d(TAG, "结束拖拽")
                if (isInFirstSlot(x) || !isDrop) {
                    currentView!!.alpha = 1.0f
                } else if (dropTargetIndex >= 0 && dropTargetIndex < cfgKeys.size && dropTargetIndex + 1 < slotViews.size) {
                    val slot = slotViews[dropTargetIndex + 1]
                    val dropBean = getCurrentIconBean()!!
                    val name = dropBean.name
                    if (dropBean.iconType == IconBean.ICON_TYPE_THIRD_PARTY) {
                        // 第三方图标无三态资源，按当前主题从工厂取合成 Drawable
                        val dropIcon = ThirdPartyIconFactory.getIcon(applicationContext, dropBean.packageName, themeTag) ?: dropBean.iconDrawable
                        if (themeTag != 1) {
                            slot.normalTitle.text = name
                            slot.normalIcon.background = dropIcon
                        } else {
                            slot.otherTitle.text = name
                            slot.otherIcon.background = dropIcon
                        }
                    } else {
                        val iconRes = getIcon(cfgKeys[dropTargetIndex])
                        if (themeTag != 1) {
                            slot.normalTitle.text = name
                            slot.normalIcon.setBackgroundResource(iconRes)
                        } else {
                            slot.otherTitle.text = name
                            slot.otherIcon.setBackgroundResource(iconRes)
                        }
                    }
                    x = 0.0f
                    y = 0.0f
                    dropTargetIndex = -1
                } else {
                    LogUtils.d(TAG, "onDrag: 取消阴影")
                    currentView!!.alpha = 1.0f
                }
                if (isDrop) {
                    isDrop = false
                }
                AutoSettings.getInstance().SetBeepAction()
                for (adapter in adapters!!) {
                    adapter!!.notifyDataSetChanged()
                }
                true
            }
            DragEvent.ACTION_DRAG_ENTERED -> {
                LogUtils.d(TAG, "拖拽的view进入监听的view时")
                true
            }
            DragEvent.ACTION_DRAG_EXITED -> {
                LogUtils.d(TAG, "拖拽的view离开监听的view时")
                isDrop = false
                true
            }
            else -> true
        }
    }

    private val iconClickListener = View.OnClickListener { view ->
        when (view.id) {
            R.id.iv_custome_title_back -> {
                if (!mbShowAll) {
                    updateFirstMenuIcon()
                } else {
                    finish()
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.home_sliding_choose)
        initDefaultPosition()
        initDefaultItemData()
        sHelper = SharedHelper(this)
        positionList = ArrayList()
        mBottomPkgList = ArrayList()
        mBottomList = ArrayList()
        iconMap = HashMap()
        themeTag = LauncherActivity.themeTag
        startActivityHelper = StartActivityHelper(this)
        // 快捷栏槽位跟随列数设置（4/6/8）；网格本身保持固定 4列×3行。
        // 列数与槽位键须在 initPositionList()（内部 initIconData 按槽位键加载）之前就绪
        mColumns = GridColumnsManager.getColumns(applicationContext)
        buildSlotKeys()
        initGrideList()
        initPositionList()
        initView()
        initGridData()
        EventBus.getDefault().register(this)
        ActivityManagerUtils.getInstance().registerActivity(this)
        AppState.app.setSeatControlListener(this)
        AppState.app.registerAllMenuIconsChangedListener(this)
        mbInitOk = true
        if (miSeatSupport != 0) {
            onSeatControlOptionChanged(miSeatSupport)
        }
        if (mstrIconPackage != null && resources.getString(R.string.ble_package_name) == mstrIconPackage) {
            onAllMenuIconsChanged(mstrIconPackage!!, mbIconEnable)
            mstrIconPackage = null
        }
    }

    private fun initDefaultPosition() {
        if (LauncherUtils.isAvcDevice()) {
            secondPosition = 0
            thirdPosition = 2
            fourPosition = 5
        } else {
            secondPosition = 4
            thirdPosition = 7
            fourPosition = 16
        }
    }

    private fun initPositionList() {
        positionList!!.add(getPosition(LauncherUtils.SECOND_POSITION).toString())
        positionList!!.add(getPosition(LauncherUtils.THIRD_POSITION).toString())
        positionList!!.add(getPosition(LauncherUtils.FOUR_POSITION).toString())
        initIconData()
    }

    private fun getIconFormMap(
        listSave: MutableList<IconBean>?, strKey: String,
        mapAll: Map<String, IconBean>?, mapMusic: Map<String, IconBean>?, mapBaidu: Map<String, IconBean>?
    ): Boolean {
        if (mapAll != null && mapAll.get(strKey) != null) {
            listSave!!.add(mapAll[strKey]!!)
            return true
        }
        if (mapMusic != null && mapMusic.get(strKey) != null) {
            listSave!!.add(mapMusic[strKey]!!)
            return true
        }
        if (mapBaidu != null && mapBaidu.get(strKey) != null) {
            listSave!!.add(mapBaidu[strKey]!!)
            return true
        }
        return false
    }

    private fun initIconData() {
        mBottomPkgList!!.clear()
        mBottomList!!.clear()
        if (iconMapMusic == null) {
            iconMapMusic = HashMap()
        } else {
            iconMapMusic!!.clear()
        }
        startActivityHelper!!.initMusicView(iconMapMusic)
        if (iconMapBaidu == null) {
            iconMapBaidu = HashMap()
        } else {
            iconMapBaidu!!.clear()
        }
        startActivityHelper!!.initBaiduView(iconMapBaidu)
        var setDefault = false
        for (key in cfgKeys) {
            val strTemp = getPositionPkg(key)
            if (!setDefault && !getIconFormMap(mBottomList, strTemp, iconMap, iconMapMusic, iconMapBaidu)) {
                LogUtils.d(TAG, "initIconData() -> $key set default!")
                setDefault = true
            } else {
                LogUtils.d(TAG, "initIconData() -> $key add ($strTemp)!")
            }
        }
        if (!setDefault) {
            for (i in 0 until mBottomList!!.size) {
                var bDefault = false
                if (mBottomList!![i] != null) {
                    if (i + 1 < mBottomList!!.size) {
                        if (mBottomList!![i + 1] != null) {
                            if (mBottomList!![i].packageName == null) {
                                LogUtils.w(TAG, "initIconData() -> item($i).packageName == null!")
                                bDefault = true
                            } else if (mBottomList!![i].packageName == mBottomList!![i + 1].packageName) {
                                LogUtils.w(TAG, "initIconData() -> item($i) equals item(" + (i + 1) + "),Set default!")
                                bDefault = true
                            }
                        } else {
                            LogUtils.w(TAG, "initIconData() -> item(" + (i + 1) + ") == null!")
                            bDefault = true
                        }
                    } else if (mBottomList!![i].packageName == mBottomList!![0].packageName) {
                        LogUtils.w(TAG, "initIconData() -> item($i) equals item(0),Set default!")
                        bDefault = true
                    }
                } else {
                    LogUtils.w(TAG, "initIconData() -> item($i) == null!")
                    bDefault = true
                }
                if (bDefault) {
                    setDefault = true
                    break
                }
            }
        }
        if (setDefault) {
            mBottomList!!.clear()
            for (i in cfgKeys.indices) {
                val bean = iconMap!!.get(defaultCfgPkg(i))!!
                mBottomList!!.add(bean)
                sHelper!!.setStringSharedPreferences(cfgKeys[i], bean.packageName!!, i == cfgKeys.size - 1)
            }
            hasChanged = true
            LogUtils.d(TAG, "initIconData() -> Reset default!")
        }
        for (bean in mBottomList!!) {
            mBottomPkgList!!.add(bean.packageName!!)
        }
    }

    /** 可编辑槽位默认包名：第 2~4 槽沿用原默认（车型相关），第 5~8 槽取公共默认 */
    private fun defaultCfgPkg(cfgIndex: Int): String = when (cfgIndex) {
        0 -> secondTitle!!
        1 -> thirdTitle!!
        2 -> fourTitle!!
        else -> GridColumnsManager.defaultExtraSlotPkg(applicationContext, cfgIndex - 3)
    }

    private fun slotIconKey(titleKey: String): String = when (titleKey) {
        LauncherUtils.SECOND_TITLE -> LauncherUtils.SECOND_ICON
        LauncherUtils.THIRD_TITLE -> LauncherUtils.THIRD_ICON
        LauncherUtils.FOUR_TITLE -> LauncherUtils.FOUR_ICON
        else -> titleKey + "_icon"
    }

    private fun slotPositionKey(titleKey: String): String = when (titleKey) {
        LauncherUtils.SECOND_TITLE -> LauncherUtils.SECOND_POSITION
        LauncherUtils.THIRD_TITLE -> LauncherUtils.THIRD_POSITION
        LauncherUtils.FOUR_TITLE -> LauncherUtils.FOUR_POSITION
        else -> titleKey + "_position"
    }

    private fun initDefaultItemData() {
        firstTitle = getString(R.string.launcher_all_menu)
        firstIcon = R.drawable.su2_all_menu
        if (LauncherUtils.isAvcDevice()) {
            secondTitle = getString(R.string.radio_package_name)
            thirdTitle = getString(R.string.secondary_music_package_name)
            fourTitle = getString(R.string.CarLife_package_name)
            secondIcon = R.drawable.su2_radio_icon_1
            thirdIcon = R.drawable.su2_music_icon_1
            fourIcon = R.drawable.su2_carlife_icon_1
            return
        }
        secondTitle = getString(R.string.secondary_music_package_name)
        thirdTitle = getString(R.string.secondary_baidu_package_name)
        fourTitle = getString(R.string.secondary_mymenu_package_name)
        secondIcon = R.drawable.su2_music_icon_1
        thirdIcon = R.drawable.su2_baidu_icon_1
        fourIcon = R.drawable.su2_mymenu_icon_1
    }

    private fun getTitle(key: String): String {
        LogUtils.d(TAG, "getTitle: key == $key")
        LogUtils.d(TAG, "getTitle: title == " + sHelper!!.getStringSharedPreferences(key))
        if (sHelper!!.getStringSharedPreferences(key) != null) {
            return sHelper!!.getStringSharedPreferences(key)!!
        }
        if (LauncherUtils.FIRST_TITLE == key) {
            return firstTitle!!
        }
        if (LauncherUtils.SECOND_TITLE == key) {
            return secondTitle!!
        }
        if (LauncherUtils.THIRD_TITLE == key) {
            return thirdTitle!!
        }
        return fourTitle!!
    }

    private fun getIcon(key: String): Int {
        when (themeTag) {
            0 -> return getCurrentIconBean()!!.resource
            1 -> return getCurrentIconBean()!!.resource1
            2 -> return getCurrentIconBean()!!.resource2
            else -> return getCurrentIconBean()!!.resource
        }
    }

    private fun getPosition(key: String): Int {
        LogUtils.d(TAG, "getPosition: key == $key")
        LogUtils.d(TAG, "getPosition: id == " + sHelper!!.getIntSharedPreferences(key))
        if (sHelper!!.getIntSharedPreferences(key) != -1) {
            return sHelper!!.getIntSharedPreferences(key)
        }
        if (LauncherUtils.FIRST_POSITION == key) {
            return firstPosition
        }
        if (LauncherUtils.SECOND_POSITION == key) {
            return secondPosition
        }
        if (LauncherUtils.THIRD_POSITION == key) {
            return thirdPosition
        }
        return fourPosition
    }

    private fun getPositionPkg(key: String): String {
        LogUtils.d(TAG, "getPosition: key == $key")
        LogUtils.d(TAG, "getPosition: id == " + sHelper!!.getStringSharedPreferences(key))
        if (sHelper!!.getStringSharedPreferences(key) != null) {
            return sHelper!!.getStringSharedPreferences(key)!!
        }
        if (LauncherUtils.FIRST_TITLE == key) {
            return firstTitle!!
        }
        if (LauncherUtils.SECOND_TITLE == key) {
            return secondTitle!!
        }
        if (LauncherUtils.THIRD_TITLE == key) {
            return thirdTitle!!
        }
        return fourTitle!!
    }

    private fun initView() {
        ivTitleIcon = findViewById(R.id.iv_custome_icon) as ImageView
        if (themeTag == 0) {
            ivTitleIcon!!.setBackgroundResource(R.drawable.all_menu_edit1)
        } else if (themeTag == 1) {
            ivTitleIcon!!.setBackgroundResource(R.drawable.all_menu_edit2)
        } else {
            ivTitleIcon!!.setBackgroundResource(R.drawable.all_menu_edit3)
        }
        tvTitletitle = findViewById(R.id.tv_custome_title) as TextView
        tvTitletitle!!.setText(R.string.select_home_icon)
        ivBack = findViewById(R.id.iv_custome_title_back) as ImageView
        ivBack!!.setOnClickListener(iconClickListener)
        viewPager = findViewById(R.id.home_select_viewpager) as ViewPager
        group = findViewById(R.id.points) as LinearLayout
        llThemeBg = findViewById(R.id.ll_sliding_bg) as LinearLayout
        // 快捷栏槽位全部动态生成（第 1 槽固定全部菜单入口，第 2~N 槽可编辑），生成后设置标题
        llBackCut = findViewById(R.id.ll_select_home_style_cute_bg) as LinearLayout
        shortcutBar = ShortcutBarHelper(this)
        slotViews = shortcutBar!!.apply(llBackCut!!, mColumns)
        try {
            slotViews[0].normalTitle.text = getTitle(LauncherUtils.FIRST_TITLE)
            slotViews[1].normalTitle.text = mBottomList!![0].name
            slotViews[2].normalTitle.text = mBottomList!![1].name
            slotViews[3].normalTitle.text = mBottomList!![2].name
        } catch (e: Exception) {
            e.printStackTrace()
        }
        llBackCut!!.setOnDragListener(myDragLisenter)
    }

    private fun initGridData() {
        if (mCurList != null) {
            mCurList!!.clear()
        } else {
            mCurList = ArrayList()
        }
        mCurList!!.addAll(list!!)
        mbShowAll = true
        initAdapter(themeTag)
        refreshIcons(themeTag)
    }

    private fun initGrideList() {
        list = ArrayList()
        mlistSecond = ArrayList()
        mCurList = mlistSecond
        startActivityHelper!!.initData(list, iconMap)
        startActivityHelper!!.initBaiduView(iconMap)
        startActivityHelper!!.initMusicView(iconMap)
    }

    private fun getCurrentIconBean(): IconBean? {
        val currentPosition: Int
        if (currentAdapter!!.getmIndex() == 0) {
            LogUtils.d(TAG, "changeItemPosition:  index == 0, position = $currentNum")
            currentPosition = currentNum
        } else {
            LogUtils.d(TAG, "changeItemPosition: index == 1, position =$currentNum" + currentAdapter!!.getmIndex() * mPageSize)
            currentPosition = currentNum + currentAdapter!!.getmIndex() * mPageSize
        }
        return mCurList!![currentPosition]
    }

    // smali 为 if SECOND / else if THIRD / else FOUR 互斥分支（jadx 展平致 FOUR 块看似无条件执行），按互斥语义还原；
    // 泛化为按可编辑槽位下标写入（第 5~8 槽同规则持久化）
    private fun saveItemResource(cfgIndex: Int) {
        val currentPosition: Int
        if (currentAdapter!!.getmIndex() == 0) {
            LogUtils.d(TAG, "changeItemPosition:  index == 0, position = $currentNum")
            currentPosition = currentNum
        } else {
            LogUtils.d(TAG, "changeItemPosition: index == 1, position =$currentNum" + currentAdapter!!.getmIndex() * mPageSize)
            currentPosition = currentNum + currentAdapter!!.getmIndex() * mPageSize
        }
        val iconBean = mCurList!![currentPosition]
        val titleKey = cfgKeys[cfgIndex]
        val iconKey = slotIconKey(titleKey)
        val posKey = slotPositionKey(titleKey)
        mBottomList!!.add(cfgIndex, iconBean)
        sHelper!!.setStringSharedPreferences(titleKey, iconBean.packageName, false)
        sHelper!!.setIntSharedPreferences(posKey, currentPosition, false)
        if (cfgIndex < positionList!!.size) {
            positionList!![cfgIndex] = iconBean.packageName!!
        } else {
            positionList!!.add(iconBean.packageName!!)
        }
        mBottomPkgList!![cfgIndex] = iconBean.packageName!!
        when (themeTag) {
            0 -> sHelper!!.setIntSharedPreferences(iconKey, iconBean.resource, true)
            1 -> sHelper!!.setIntSharedPreferences(iconKey, iconBean.resource1, true)
            2 -> sHelper!!.setIntSharedPreferences(iconKey, iconBean.resource2, true)
        }
    }

    /** 按落点 x 坐标定位目标槽位（可编辑槽，返回 0 基下标；未命中返回 -1） */
    private fun findDropSlotIndex(x: Float): Int {
        for (i in 1 until slotViews.size) {
            val container = slotViews[i].container
            if (x >= container.left && x <= container.right) {
                return i - 1
            }
        }
        return -1
    }

    private fun isInFirstSlot(x: Float): Boolean {
        if (slotViews.isEmpty()) {
            return x > 34.0f && x < 248.0f
        }
        val container = slotViews[0].container
        return x >= container.left && x <= container.right
    }

    private fun updateFirstMenuIcon() {
        list!!.clear()
        iconMap!!.clear()
        startActivityHelper!!.initData(list, iconMap)
        initIconData()
        initGridData()
        viewPagerAdapter!!.notifyDataSetChanged()
        group!!.visibility = View.VISIBLE
        for (i in 0 until totalPage) {
            if (i == 0) {
                ivPoints!![i]!!.setImageResource(R.drawable.page_focuese)
            } else {
                ivPoints!![i]!!.setImageResource(R.drawable.page_unfocused)
            }
        }
    }

    @Subscribe(threadMode = ThreadMode.MainThread)
    fun onThemeChange(msg: ThemeChangeEvent) {
        LogUtils.d(TAG, "onThemeChange msg.isThemeIsChanging == " + msg.themeIsChanging)
        if (msg.themeIsChanging) {
            refreshView()
        }
    }

    private fun refreshView() {
        themeTag = LauncherActivity.themeTag
        LogUtils.d(TAG, "refreshView: getThemeTag() == $themeTag")
        viewPagerList!!.clear()
        initAdapter(themeTag)
        refreshIcons(themeTag)
        if (themeTag == 0) {
            ivTitleIcon!!.setBackgroundResource(R.drawable.all_menu_edit1)
        } else if (themeTag == 1) {
            ivTitleIcon!!.setBackgroundResource(R.drawable.all_menu_edit2)
        } else {
            ivTitleIcon!!.setBackgroundResource(R.drawable.all_menu_edit3)
        }
    }

    fun refreshIcons(theme: Int) {
        LogUtils.d(TAG, "refreshIcons($theme)!")
        when (theme) {
            1 -> llThemeBg!!.setBackgroundResource(R.drawable.su2_second_bg)
            2 -> llThemeBg!!.setBackgroundResource(R.drawable.su2_third_bg)
            else -> llThemeBg!!.setBackgroundResource(R.drawable.su2_first_bg)
        }
        // 统一刷新全部动态槽位：第 1 槽固定全部菜单；第 2~N 槽 mBottomList[cfgIndex = i-1]
        for (i in slotViews.indices) {
            val slot = slotViews[i]
            if (i == 0) {
                val firstTitle = getTitle(LauncherUtils.FIRST_TITLE)
                if (theme == 1) {
                    slot.normalItem.visibility = View.GONE
                    slot.otherItem.visibility = View.VISIBLE
                    slot.otherIcon.setBackgroundResource(R.drawable.su2_all_menu_icon_2)
                    slot.otherTitle.text = firstTitle
                } else {
                    slot.otherItem.visibility = View.GONE
                    slot.normalItem.visibility = View.VISIBLE
                    slot.normalIcon.setBackgroundResource(if (theme == 2) R.drawable.su2_all_menu_icon_3 else R.drawable.su2_all_menu)
                    slot.normalTitle.text = firstTitle
                }
                continue
            }
            val cfgIndex = i - 1
            if (cfgIndex >= mBottomList!!.size) {
                break
            }
            val bean = mBottomList!![cfgIndex] ?: continue
            if (theme == 1) {
                slot.normalItem.visibility = View.GONE
                slot.otherItem.visibility = View.VISIBLE
                slot.otherTitle.text = bean.name
                if (bean.iconType == IconBean.ICON_TYPE_THIRD_PARTY) {
                    // 第三方图标为合成好的整体 Drawable，无三态资源；按当前主题从工厂取
                    slot.otherIcon.background = ThirdPartyIconFactory.getIcon(applicationContext, bean.packageName, theme) ?: bean.iconDrawable
                } else {
                    slot.otherIcon.setBackgroundResource(bean.resource1)
                }
            } else {
                slot.otherItem.visibility = View.GONE
                slot.normalItem.visibility = View.VISIBLE
                slot.normalTitle.text = bean.name
                if (bean.iconType == IconBean.ICON_TYPE_THIRD_PARTY) {
                    slot.normalIcon.background = ThirdPartyIconFactory.getIcon(applicationContext, bean.packageName, theme) ?: bean.iconDrawable
                } else {
                    slot.normalIcon.setBackgroundResource(if (theme == 2) bean.resource2 else bean.resource)
                }
            }
        }
    }

    private fun initAdapter(theme: Int) {
        totalPage = Math.ceil(list!!.size.toDouble() / mPageSize.toDouble()).toInt()
        LogUtils.d(TAG, "totalPage is  : $totalPage")
        LogUtils.d(TAG, "theme is  : $theme")
        viewPagerList = ArrayList()
        adapters = arrayOfNulls(totalPage)
        for (i in 0 until totalPage) {
            val gridView = initGridView(theme)
            if (theme == 1) {
                adapters!![i] = MyGridViewAdapter(this, true, i, mPageSize, mCurList, mBottomPkgList)
                adapters!![i]!!.setVisibleStatus(false, false)
                gridView.setAdapter(adapters!![i] as ListAdapter)
                adapters!![i]!!.setBottomPkgList(mBottomPkgList)
            } else {
                adapters!![i] = MyGridViewAdapter(this, false, i, mPageSize, mCurList, mBottomPkgList)
                adapters!![i]!!.setVisibleStatus(false, false)
                gridView.setAdapter(adapters!![i] as ListAdapter)
                adapters!![i]!!.setBottomPkgList(mBottomPkgList)
            }
            adapters!![i]!!.setOnItemTouchListener(object : MyGridViewAdapter.OnItemTouchListener {
                override fun onTouchClickEvent(parent: ViewGroup?, v: View?, iPos: Int, bEnable: Boolean) {
                    currentAdapter = (parent as AdapterView<*>).adapter as MyGridViewAdapter
                    val iPos2 = iPos - currentAdapter!!.getmIndex() * mPageSize
                    if (iPos2 >= 0 && iPos2 < gridView.adapter.count) {
                        val iconBean = gridView.getItemAtPosition(iPos2) as IconBean
                        if (application.getString(R.string.su2_music) == iconBean.name) {
                            if (mlistSecond != null && !mlistSecond!!.isEmpty()) {
                                mlistSecond!!.clear()
                            }
                            mlistSecond!!.addAll(startActivityHelper!!.initMusicView(null))
                            mCurList = mlistSecond
                            mbShowAll = false
                            currentAdapter!!.setIconBeanList(mlistSecond)
                            currentAdapter!!.notifyDataSetChanged()
                            viewPagerList!!.clear()
                            viewPagerList!!.add(gridView)
                            viewPagerAdapter!!.notifyDataSetChanged()
                            group!!.visibility = View.GONE
                            AutoSettings.getInstance().SetBeepAction()
                        }
                        if (application.getString(R.string.su2_baidu) == iconBean.name) {
                            if (mlistSecond != null && !mlistSecond!!.isEmpty()) {
                                mlistSecond!!.clear()
                            }
                            mlistSecond!!.addAll(startActivityHelper!!.initBaiduView(null))
                            mCurList = mlistSecond
                            mbShowAll = false
                            currentAdapter!!.setIconBeanList(mlistSecond)
                            currentAdapter!!.notifyDataSetChanged()
                            viewPagerList!!.clear()
                            viewPagerList!!.add(gridView)
                            viewPagerAdapter!!.notifyDataSetChanged()
                            group!!.visibility = View.GONE
                            AutoSettings.getInstance().SetBeepAction()
                            return
                        }
                        return
                    }
                    LogUtils.d(TAG, "onTouchClickEvent(...) -> iPos < 0 || iPos > gridView.getAdapter().getCount()")
                }

                override fun onTouchLongClickEvent(parent: ViewGroup?, view: View?, iPos: Int, bEnable: Boolean) {
                    currentAdapter = (parent as AdapterView<*>).adapter as MyGridViewAdapter
                    val shadowBuilder = View.DragShadowBuilder(view)
                    val index = currentAdapter!!.getmIndex()
                    LogUtils.i(TAG, "onTouchLongClickEvent(...) -> iPos:$iPos")
                    try {
                        if (!mBottomPkgList!!.contains(mCurList!![iPos].packageName)) {
                            view!!.startDrag(null, shadowBuilder, null, 0)
                            currentNum = iPos - mPageSize * index
                            currentView = view
                            currentView!!.alpha = 0.2f
                            AutoSettings.getInstance().SetBeepAction()
                        } else {
                            LogUtils.d(TAG, "onTouchLongClickEvent(...) -> mBottomPkgList.contains(mCurList.get(iPos).packageName)!")
                        }
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }

                override fun onTouchCancelEvent(parent: ViewGroup?, v: View?, iPos: Int, bEnable: Boolean) {
                    if (bEnable) {
                        if (currentView != null) {
                            currentView!!.alpha = 1.0f
                            return
                        }
                        return
                    }
                    LogUtils.d(TAG, "onTouchCancelEvent(...) -> bEnable == false!")
                }
            })
            viewPagerList!!.add(gridView)
        }
        viewPagerAdapter = MyViewPagerAdapter(viewPagerList)
        viewPager!!.setAdapter(viewPagerAdapter)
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
        // 固定 4 列：不参与列数切换；布局与 MyMenuActivity 共用，必须显式注入防污染
        gridView.setNumColumns(4)
        return gridView
    }

    override fun onStart() {
        super.onStart()
        LogUtils.d(TAG, "onStart()")
    }

    override fun onStop() {
        super.onStop()
        LogUtils.i(TAG, "onStop()")
        if (hasChanged) {
            EventBus.getDefault().post(HomeIconSelectedEvent(true, false, false))
            hasChanged = false
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (list != null) {
            list!!.clear()
            list = null
        }
        if (mCurList != null) {
            mCurList!!.clear()
            mCurList = null
        }
        if (mBottomList != null) {
            mBottomList!!.clear()
            mBottomList = null
        }
        if (iconMap != null) {
            iconMap!!.clear()
            iconMap = null
        }
        if (iconMapMusic != null) {
            iconMapMusic!!.clear()
            iconMapMusic = null
        }
        if (iconMapBaidu != null) {
            iconMapBaidu!!.clear()
            iconMapBaidu = null
        }
        if (viewPagerList != null) {
            viewPagerList!!.clear()
            viewPagerList = null
        }
        EventBus.getDefault().unregister(this)
        ActivityManagerUtils.getInstance().unRegisterActivity(this)
        AppState.app.removeSeatControlListener(this)
        AppState.app.unregisterAllMenuIconsChangedListener(this)
        mbInitOk = false
        if (startActivityHelper != null) {
            startActivityHelper!!.onDestroy()
            startActivityHelper = null
        }
    }

    override fun onSeatControlOptionChanged(iState: Int) {
        miSeatSupport = iState
        if (!mbInitOk) {
            LogUtils.d(TAG, "onSeatControlOptionChanged(...) -> iState:$iState,Init no finished!")
            return
        }
        LogUtils.d(TAG, "onSeatControlOptionChanged(...) -> iState:$iState,mbShowAll:$mbShowAll")
        if (mbShowAll) {
            updateFirstMenuIcon()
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
        if (mbShowAll) {
            updateFirstMenuIcon()
        }
    }

    @Subscribe(threadMode = ThreadMode.MainThread)
    fun onThirdPartyAppsChanged(event: ThirdPartyAppsChangedEvent) {
        LogUtils.i(TAG, "onThirdPartyAppsChanged()")
        if (!mbInitOk) {
            LogUtils.i(TAG, "onThirdPartyAppsChanged(...) -> Init not finished!")
            return
        }
        // 分类视图（音乐/百度）不含第三方应用，仅全量视图需要重建
        if (mbShowAll) {
            updateFirstMenuIcon()
        }
    }

    companion object {
        private const val TAG = "HomeSlidingChoose"
        private const val THEME_TABLE = "theme_table"
    }
}
