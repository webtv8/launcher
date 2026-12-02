package com.hsae.d531mc.launcher.ui.adapter
import com.hsae.d531mc.launcher.ui.utils.GridColumnsManager
import com.hsae.d531mc.launcher.ui.utils.IconBean
import com.hsae.d531mc.launcher.ui.LauncherActivity
import com.hsae.d531mc.launcher.core.utils.LogUtils
import com.hsae.d531mc.launcher.ui.utils.ThirdPartyIconFactory
import android.content.Context
import android.os.Handler
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.AbsListView
import android.widget.BaseAdapter
import android.widget.ImageView
import android.widget.RelativeLayout
import android.widget.TextView
import com.hsae.d531mc.launcher.ui.R
class MyGridViewAdapter(
    private val mContext: Context,
    theme: Boolean,
    private var mIndex: Int,
    private var mPargerSize: Int,
    mList: List<IconBean>?,
    mListPosition: List<String>?,
    // 图标列数切换：item 缩放尺寸（>0 时生效）；mItemScale 为图标+文字整体缩放系数
    private val mItemWidth: Int = 0,
    private val mItemHeight: Int = 0,
    private val mItemScale: Float = 1f
) : BaseAdapter() {
    private var isRadioSliding: Boolean = false
    private var isSecondStyle: Boolean = theme
    private var list: List<IconBean>? = mList
    private var listPosition: List<String>? = mListPosition
    private var mBottomPkgList: List<String>? = null
    private var mOnItemTouchListener: OnItemTouchListener? = null
    private var mViewGroupLast: ViewGroup? = null
    private var mViewLast: View? = null
    private var mbClick: Boolean = false
    private var mbEnable: Boolean = false
    private var mbLongPress: Boolean = false
    private var miPressId: Int = 0
    private var visibleStatus: Boolean = true
    private var onlyIconVisiable: Boolean = true

    private val mHandler: Handler = Handler()
    private val miArrayId = intArrayOf(
        R.drawable.public_first_pre_bg, R.drawable.public_second_pre_bg, R.drawable.public_third_pre_bg
    )
    private var miPosition = -1

    private val mRunnableJudgeItemLongPress = Runnable {
        mbLongPress = true
        if (mOnItemTouchListener != null) {
            mOnItemTouchListener!!.onTouchLongClickEvent(mViewGroupLast, mViewLast, miPosition, mbEnable)
            LogUtils.d(TAG, "mRunnableJudgeItemLongPress() -> It's long press!")
        } else {
            LogUtils.d(TAG, "mRunnableJudgeItemLongPress() -> mOnItemTouchListener == null!")
        }
    }

    private val mOnTouchListener = View.OnTouchListener { view, event ->
        if (view == null) {
            LogUtils.w(TAG, "OnTouchListener() -> view == null!")
            return@OnTouchListener false
        }
        val ivView = (view as ViewGroup).getChildAt(0) as ImageView
        val tvView = view.getChildAt(1) as TextView
        mViewLast = view
        mViewGroupLast = tvView.tag as ViewGroup?
        mbEnable = ivView.alpha == 1.0f
        miPosition = ivView.tag as Int
        if (miPosition >= 0 && miPosition < list!!.size) {
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    LogUtils.d(TAG, "OnTouchListener() -> ACTION_DOWN! iPos:$miPosition")
                    ivView.setImageDrawable(mContext.resources.getDrawable(miArrayId[LauncherActivity.themeTag]))
                    ivView.scaleType = ImageView.ScaleType.FIT_XY
                    tvView.alpha = 0.55f
                    mbClick = true
                    mbLongPress = false
                    mHandler.removeCallbacks(mRunnableJudgeItemLongPress)
                    mHandler.postDelayed(mRunnableJudgeItemLongPress, 500L)
                    miPressId = view.id
                }
                MotionEvent.ACTION_UP -> {
                    LogUtils.d(TAG, "OnTouchListener() -> ACTION_UP!")
                    mHandler.removeCallbacks(mRunnableJudgeItemLongPress)
                    miPressId = -1
                    ivView.setImageDrawable(null)
                    if (tvView.alpha == 0.55f) {
                        tvView.alpha = 1.0f
                    }
                    if (!mbClick || mbLongPress || !mbEnable) {
                        if (mbLongPress) {
                            LogUtils.d(TAG, "OnTouchListener() -> mbLongPress == true!")
                            mbLongPress = false
                            if (mOnItemTouchListener != null) {
                                LogUtils.d(TAG, "OnTouchListener(ACTION_UP) -> Long press finished!")
                                mOnItemTouchListener!!.onTouchCancelEvent(mViewGroupLast, view, miPosition, mbEnable)
                            } else {
                                LogUtils.d(TAG, "OnTouchListener(ACTION_UP) -> mbLongPress == null!")
                            }
                        } else {
                            if (mbEnable) {
                                LogUtils.d(TAG, "OnTouchListener() -> View disabled!")
                            } else {
                                LogUtils.d(TAG, "OnTouchListener() -> mbClick == false!")
                            }
                        }
                    } else {
                        mbClick = false
                        if (mOnItemTouchListener != null) {
                            mOnItemTouchListener!!.onTouchClickEvent(mViewGroupLast, view, miPosition, mbEnable)
                        } else {
                            LogUtils.d(TAG, "OnTouchListener(ACTION_UP) -> mOnItemTouchListener == null!")
                        }
                    }
                }
                MotionEvent.ACTION_MOVE -> LogUtils.d(TAG, "OnTouchListener() -> ACTION_MOVE!")
                MotionEvent.ACTION_CANCEL -> {
                    LogUtils.d(TAG, "OnTouchListener(ACTION_UP) -> ACTION_CANCEL!")
                    ivView.setImageDrawable(null)
                    if (tvView.alpha == 0.55f) {
                        tvView.alpha = 1.0f
                    }
                    if (mOnItemTouchListener != null) {
                        mOnItemTouchListener!!.onTouchCancelEvent(mViewGroupLast, view, miPosition, mbEnable)
                    } else {
                        LogUtils.d(TAG, "OnTouchListener(ACTION_CANCEL) -> mOnItemTouchListener == null!")
                    }
                    mHandler.removeCallbacks(mRunnableJudgeItemLongPress)
                    mbLongPress = false
                    miPressId = -1
                    mViewLast = null
                    mViewGroupLast = null
                    miPosition = -1
                    mbEnable = false
                    return@OnTouchListener false
                }
            }
        } else {
            LogUtils.w(TAG, "OnTouchListener() -> iPos < 0 || iPos > list!!.size!")
        }
        true
    }

    override fun isEnabled(position: Int): Boolean = true

    fun setRadioSliding(radioSliding: Boolean) {
        isRadioSliding = radioSliding
    }

    fun getmIndex(): Int = mIndex

    fun setIconBeanList(list: List<IconBean>?) {
        if (list != null) this.list = list
    }

    fun setBottomPkgList(list: List<String>?) {
        mBottomPkgList = list
    }

    override fun getCount(): Int =
        if (list!!.size > (mIndex + 1) * mPargerSize) mPargerSize else list!!.size - mIndex * mPargerSize

    override fun getItem(arg0: Int): Any {
        LogUtils.d(TAG, "getItemId  is :" + (mIndex * mPargerSize + arg0))
        return list!![mIndex * mPargerSize + arg0]
    }

    override fun getItemId(arg0: Int): Long = (mIndex * mPargerSize + arg0).toLong()

    override fun getView(position: Int, view: View?, parent: ViewGroup): View? {
        val pos = position + mIndex * mPargerSize
        val view2: View
        if (isSecondStyle) {
            view2 = LayoutInflater.from(mContext).inflate(R.layout.all_menu_item_other, parent, false)
            applyItemSize(view2)
            val holder = SecondViewHolder()
            holder.llItemImage = view2.findViewById(R.id.su2_all_menu_item)
            holder.tvItemName = view2.findViewById(R.id.tv_name)
            val iconBean = list!![pos]
            if (iconBean != null) {
                if (iconBean.iconType == IconBean.ICON_TYPE_THIRD_PARTY) {
                    // 第三方图标为合成好的整体 Drawable，无三态资源；按当前主题从工厂取
                    holder.llItemImage!!.background =
                        ThirdPartyIconFactory.getIcon(mContext, iconBean.packageName, LauncherActivity.themeTag) ?: iconBean.iconDrawable
                } else {
                    holder.llItemImage!!.setBackground(mContext.resources.getDrawable(iconBean.resource1))
                }
                holder.tvItemName!!.text = iconBean.name
                if (!iconBean.notEnable && visibleStatus) {
                    if (onlyIconVisiable) {
                        holder.llItemImage!!.alpha = 0.2f
                    }
                } else if (visibleStatus && onlyIconVisiable) {
                    holder.llItemImage!!.alpha = 1.0f
                }
            }
            if (onlyIconVisiable) {
                setTransparency(holder.llItemImage!!, pos)
            } else {
                setTransparency(view2, pos)
            }
        } else {
            view2 = LayoutInflater.from(mContext).inflate(R.layout.all_menu_item, null as ViewGroup?)
            applyItemSize(view2)
            val holder2 = ViewHolder()
            holder2.tv = view2.findViewById(R.id.tv_name)
            holder2.tvIcon = view2.findViewById(R.id.tv_icon)
            val iconBean2 = list!![pos]
            if (iconBean2 != null) {
                holder2.tv!!.text = iconBean2.name
                LogUtils.d(TAG, "themeTag : " + LauncherActivity.themeTag)
                when (LauncherActivity.themeTag) {
                    0 -> {
                        if (iconBean2.iconType == IconBean.ICON_TYPE_THIRD_PARTY) {
                            holder2.tvIcon!!.background =
                                ThirdPartyIconFactory.getIcon(mContext, iconBean2.packageName, LauncherActivity.themeTag) ?: iconBean2.iconDrawable
                            holder2.tvIcon!!.setImageDrawable(null)
                        } else {
                            holder2.tvIcon!!.setBackgroundResource(iconBean2.resource)
                            holder2.tvIcon!!.setImageDrawable(mContext.resources.getDrawable(R.drawable.public_first_icon_selector))
                        }
                    }
                    2 -> {
                        if (iconBean2.iconType == IconBean.ICON_TYPE_THIRD_PARTY) {
                            holder2.tvIcon!!.background =
                                ThirdPartyIconFactory.getIcon(mContext, iconBean2.packageName, LauncherActivity.themeTag) ?: iconBean2.iconDrawable
                            holder2.tvIcon!!.setImageDrawable(null)
                        } else {
                            holder2.tvIcon!!.setBackgroundResource(iconBean2.resource2)
                            holder2.tvIcon!!.setImageDrawable(mContext.resources.getDrawable(R.drawable.public_third_icon_selector))
                        }
                    }
                }
                if (!iconBean2.notEnable && visibleStatus) {
                    if (onlyIconVisiable) {
                        holder2.tvIcon!!.alpha = 0.2f
                    }
                } else if (visibleStatus && onlyIconVisiable) {
                    holder2.tvIcon!!.alpha = 1.0f
                }
            }
            if (onlyIconVisiable) {
                setTransparency(holder2.tvIcon!!, pos)
            } else {
                setTransparency(view2, pos)
            }
        }
        if (pos >= list!!.size) {
            LogUtils.d(TAG, "getView() -> pos >= list!!.size()!")
            return null
        }
        if (list!![pos] != null) {
            if (!onlyIconVisiable && !list!![pos].notEnable && visibleStatus) {
                view2.alpha = 0.2f
            } else if (visibleStatus) {
                view2.alpha = 1.0f
            }
        } else {
            LogUtils.d(TAG, "getView() -> list!!.get(pos) == null! pos：$pos")
        }
        if ((view2 as ViewGroup).getChildAt(0) != null) {
            view2.getChildAt(0).tag = Integer.valueOf(pos)
            if (view2.getChildAt(1) != null) {
                view2.getChildAt(1).tag = parent
                view2.setOnTouchListener(mOnTouchListener)
                return view2
            }
            LogUtils.w(TAG, "getView() -> view.getChildAt(1) == null!")
            return view2
        }
        LogUtils.w(TAG, "getView() -> view.getChildAt(0) == null!")
        return view2
    }

    fun setVisibleStatus(visibleStatus: Boolean, onlyIconVisiable: Boolean) {
        this.visibleStatus = visibleStatus
        this.onlyIconVisiable = onlyIconVisiable
    }

    /** 非 4 列时按整体缩放系数调整 item 尺寸（图标+文字整体等比缩小） */
    private fun applyItemSize(view: View) {
        if (mItemWidth <= 0 || mItemScale >= 1f) {
            return
        }
        view.layoutParams = AbsListView.LayoutParams(mItemWidth, mItemHeight)
        val tv = view.findViewById(R.id.tv_name) as TextView
        tv.textSize = GridColumnsManager.textSize(mItemScale)
        if (isSecondStyle) {
            (tv.layoutParams as ViewGroup.MarginLayoutParams).topMargin = (116 * mItemScale).toInt()
            // 主题1 图标显式尺寸（原图标 214×220 等比），弃用 background 铺满拉伸
            val bgIcon = view.findViewById(R.id.su2_all_menu_item) as ImageView
            val bgIconLp = bgIcon.layoutParams
            bgIconLp.width = mItemWidth
            bgIconLp.height = mItemWidth * 220 / 215
            bgIcon.scaleType = ImageView.ScaleType.FIT_XY
            bgIcon.layoutParams = bgIconLp
        } else {
            // 主题0/2 图标显式尺寸（原图标 200×214 等比），弃用 scaleX/scaleY 中心缩放
            val icon = view.findViewById(R.id.tv_icon) as ImageView
            val iconLp = icon.layoutParams
            iconLp.width = mItemWidth * 200 / 214
            iconLp.height = mItemWidth * 214 / 214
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

    private fun setTransparency(view: View, pos: Int) {
        LogUtils.d(TAG, "setTransparency() isRadioSliding == $isRadioSliding")
        if (isRadioSliding) {
            if (listPosition != null && listPosition!!.contains(list!![pos].name)) {
                view.alpha = 0.2f
                return
            } else {
                view.alpha = 1.0f
                return
            }
        }
        if (mBottomPkgList != null) {
            if (mBottomPkgList!!.contains(list!![pos].packageName)) {
                view.alpha = 0.2f
            } else {
                view.alpha = 1.0f
            }
        }
        if (listPosition != null) {
            if (listPosition!!.contains(list!!.get(pos).packageName)) {
                view.alpha = 0.2f
            } else {
                view.alpha = 1.0f
            }
        }
    }

    fun setOnItemTouchListener(listener: OnItemTouchListener?) {
        mOnItemTouchListener = listener
    }

    internal class ViewHolder {
        var tv: TextView? = null
        var tvIcon: ImageView? = null
    }

    internal class SecondViewHolder {
        var llItemImage: ImageView? = null
        var tvItemName: TextView? = null
    }

    interface OnItemTouchListener {
        fun onTouchCancelEvent(viewGroup: ViewGroup?, view: View?, i: Int, z: Boolean)

        fun onTouchClickEvent(viewGroup: ViewGroup?, view: View?, i: Int, z: Boolean)

        fun onTouchLongClickEvent(viewGroup: ViewGroup?, view: View?, i: Int, z: Boolean)
    }

    companion object {
        const val LONG_PRESS_TIME_OUT = 500

        private const val TAG = "MyGridViewAdapter"
        private const val THEME_TABLE = "theme_table"
    }
}
