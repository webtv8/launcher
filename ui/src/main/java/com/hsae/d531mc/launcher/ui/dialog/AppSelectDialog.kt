package com.hsae.d531mc.launcher.ui.dialog

import android.app.Dialog
import android.content.Context
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.AdapterView
import android.widget.BaseAdapter
import android.widget.ImageView
import android.widget.ListView
import android.widget.TextView
import com.hsae.d531mc.launcher.core.AppState
import com.hsae.d531mc.launcher.core.utils.LogUtils
import com.hsae.d531mc.launcher.ui.R
import com.hsae.d531mc.launcher.ui.theme.AppIconSource
import com.hsae.d531mc.launcher.ui.theme.utils.BuiltinIconFactory
import com.hsae.d531mc.launcher.ui.utils.IconBean

/**
 * 应用选择弹框：640×480 卡片，列表展示全部可绑定应用（内置 + 第三方）。
 *
 * 列表项显示 48×48 图标与应用名称；自带应用图标走 [BuiltinIconFactory] 缓存，
 * 第三方应用直接使用系统原生 app 图标。选中项回调后立即关闭，按钮仅「关闭」。
 */
class AppSelectDialog(
    context: Context,
    private val windowType: Int = WindowManager.LayoutParams.TYPE_SYSTEM_DIALOG
) : Dialog(context, R.style.dialog) {
    private var mContext: Context? = context
    private val iconSource = AppIconSource.get(context)
    private val beans = iconSource.getAllIcons().toMutableList()
    private var onAppSelected: ((IconBean) -> Unit)? = null
    private var mapTouchableDisabled = false
    private val titleView: TextView?
    private var appAdapter: AppAdapter? = null

    init {
        initView()
        titleView = findViewById(R.id.dialog_title_tv) as? TextView
    }

    private fun initView() {
        val ctx = mContext ?: return
        val contentView = LayoutInflater.from(ctx).inflate(R.layout.app_select_dialog, null as ViewGroup?)
        super.setContentView(contentView)
        super.setCanceledOnTouchOutside(false)

        val dialogWindow = window ?: return
        val params = dialogWindow.attributes
        params.flags = WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM or
                WindowManager.LayoutParams.FLAG_DIM_BEHIND
        params.format = -3
        params.width = DIALOG_WIDTH
        params.height = DIALOG_HEIGHT
        params.dimAmount = 0.6f
        dialogWindow.setType(windowType)
        dialogWindow.setGravity(17)

        val listView = contentView.findViewById(R.id.app_select_list) as ListView
        appAdapter = AppAdapter(ctx.applicationContext)
        listView.adapter = appAdapter
        listView.onItemClickListener = AdapterView.OnItemClickListener { _, _, position, _ ->
            val bean = beans.getOrNull(position) ?: return@OnItemClickListener
            LogUtils.d(TAG, "app selected: ${bean.packageName}")
            onAppSelected?.invoke(bean)
            dismiss()
        }
        (contentView.findViewById(R.id.app_select_close_btn) as View).setOnClickListener { dismiss() }
    }

    override fun show() {
        if (mContext == null) return
        if (!mapTouchableDisabled) {
            AppState.app.setMapWindowTouchable(false)
            mapTouchableDisabled = true
        }
        titleView?.setText(R.string.app_select_dialog_title)
        super.show()
    }

    override fun dismiss() {
        restoreMapTouchable()
        super.dismiss()
    }

    /** 诊断触摸是否到达弹框，区分悬浮窗拦截与列表内部点击问题。 */
    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        LogUtils.d(TAG, "dispatchTouchEvent -> action:${event.action}")
        return super.dispatchTouchEvent(event)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (!hasFocus && isShowing) {
            dismiss()
        }
    }

    /** 选中任一应用后回调；回调执行前弹框保持，回调后由本类关闭。 */
    fun setOnAppSelectedListener(listener: ((IconBean) -> Unit)?) {
        onAppSelected = listener
    }

    /** 源数据刷新后更新当前弹窗中的应用列表。 */
    fun refreshApps() {
        if (mContext == null) return
        beans.clear()
        beans.addAll(iconSource.getAllIcons())
        appAdapter?.notifyDataSetChanged()
    }

    fun onDestroy() {
        if (isShowing) dismiss()
        restoreMapTouchable()
        onAppSelected = null
        appAdapter = null
        mContext = null
    }

    private fun restoreMapTouchable() {
        if (mapTouchableDisabled) {
            AppState.app.setMapWindowTouchable(true)
            mapTouchableDisabled = false
        }
    }

    private inner class AppAdapter(private val ctx: Context) : BaseAdapter() {
        override fun getCount(): Int = beans.size

        override fun getItem(position: Int): IconBean = beans[position]

        override fun getItemId(position: Int): Long = position.toLong()

        override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
            val view = convertView ?: LayoutInflater.from(ctx).inflate(R.layout.app_select_dialog_item, parent, false)
            val holder = view.tag as? ViewHolder ?: ViewHolder(view).also { view.tag = it }
            val bean = getItem(position)
            holder.name.text = bean.name ?: ""
            bindIcon(holder.icon, bean)
            return view
        }

        private fun bindIcon(iconView: ImageView, bean: IconBean) {
            iconView.setImageDrawable(null)
            if (bean.iconType == IconBean.ICON_TYPE_THIRD_PARTY) {
                val packageName = bean.packageName
                if (!packageName.isNullOrEmpty()) {
                    try {
                        iconView.setImageDrawable(ctx.packageManager.getApplicationIcon(packageName))
                    } catch (e: Exception) {
                        LogUtils.e(TAG, "getApplicationIcon($packageName) failed: ${e.message}")
                    }
                }
            } else if (bean.resource != 0) {
                val drawable = BuiltinIconFactory.getIcon(ctx, bean.resource)
                if (drawable != null) {
                    iconView.setImageDrawable(drawable)
                } else {
                    iconView.setImageResource(bean.resource)
                }
            } else {
                iconView.setImageResource(R.drawable.tk_nb_icon_plus)
            }
        }
    }

    private class ViewHolder(view: View) {
        val icon: ImageView = view.findViewById(R.id.app_select_item_icon) as ImageView
        val name: TextView = view.findViewById(R.id.app_select_item_name) as TextView
    }

    companion object {
        private const val TAG = "AppSelectDialog"
        private const val DIALOG_WIDTH = 640
        private const val DIALOG_HEIGHT = 480
    }
}
