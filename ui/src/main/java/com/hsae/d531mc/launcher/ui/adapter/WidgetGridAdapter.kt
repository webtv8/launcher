package com.hsae.d531mc.launcher.ui.adapter
import com.hsae.d531mc.launcher.core.utils.LogUtils
import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.ImageView
import com.hsae.d531mc.launcher.ui.R
class WidgetGridAdapter(private val mContext: Context, private val list: List<Int>?, private val map: Map<Int, Int>?) :
    BaseAdapter() {

    override fun getCount(): Int = list!!.size

    override fun getItem(i: Int): Any = list!![i]

    override fun getItemId(i: Int): Long = i.toLong()

    override fun getView(i: Int, view: View?, viewGroup: ViewGroup): View {
        var convertView = view
        var viewHolder: ViewHolder
        if (convertView == null) {
            convertView = LayoutInflater.from(mContext).inflate(R.layout.widget_sliding_item, null as ViewGroup?, false)
            viewHolder = ViewHolder()
            viewHolder.widgetView = convertView.findViewById(R.id.widget_item)
            viewHolder.widgetBg = convertView.findViewById(R.id.widget_item_bg)
            convertView.tag = viewHolder
        } else {
            viewHolder = convertView.tag as ViewHolder
        }
        try {
            if (viewHolder.widgetView != null) {
                if (list != null) {
                    LogUtils.d(TAG, "getView(...) -> list.get($i):" + list[i])
                    if (map != null) {
                        if (map[list[i]] != null) {
                            LogUtils.d(TAG, "getView(...) -> map.get(list.get($i)):" + map[list[i]])
                            viewHolder.widgetView!!.setBackgroundResource(map[list[i]]!!)
                        } else {
                            LogUtils.e(TAG, "getView(...) -> map.get(list.get(i)) == null!")
                        }
                    } else {
                        LogUtils.e(TAG, "getView(...) -> map == null!")
                    }
                } else {
                    LogUtils.e(TAG, "getView(...) -> list == null!")
                }
            } else {
                LogUtils.e(TAG, "getView(...) -> viewHolder.widgetView == null!")
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return convertView!!
    }

    inner class ViewHolder {
        var widgetBg: ImageView? = null
        var widgetView: ImageView? = null
    }

    companion object {
        private const val TAG = "WidgetGridAdapter"
    }
}
