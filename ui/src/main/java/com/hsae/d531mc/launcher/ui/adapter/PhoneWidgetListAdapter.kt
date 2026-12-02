package com.hsae.d531mc.launcher.ui.adapter
import com.hsae.d531mc.launcher.core.utils.PhoneBean
import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.ImageView
import android.widget.TextView
import com.hsae.d531mc.launcher.ui.R
class PhoneWidgetListAdapter(private val mContext: Context, private val list: List<PhoneBean>) : BaseAdapter() {

    override fun getCount(): Int = list.size

    override fun getItem(i: Int): Any = list[i]

    override fun getItemId(i: Int): Long = i.toLong()

    override fun getView(i: Int, view: View?, viewGroup: ViewGroup): View {
        var convertView = view
        var viewHolder: ViewHolder
        if (convertView == null) {
            convertView = LayoutInflater.from(mContext).inflate(R.layout.phone_list_item, null as ViewGroup?, false)
            viewHolder = ViewHolder()
            viewHolder.imPhone = convertView.findViewById(R.id.im_phone)
            viewHolder.tvNumber = convertView.findViewById(R.id.tv_number)
            convertView.tag = viewHolder
        } else {
            viewHolder = convertView.tag as ViewHolder
        }
        val name = list[i].name
        val number = list[i].number
        val type = list[i].phoneType
        if (name != null && PHONE_COME != name) {
            viewHolder.tvNumber!!.text = name
        } else {
            viewHolder.tvNumber!!.text = number
        }
        if (PHONE_GO == type) {
            viewHolder.imPhone!!.setBackgroundResource(R.drawable.widget_blphone_go)
        } else if (PHONE_MISSED == type) {
            viewHolder.imPhone!!.setBackgroundResource(R.drawable.widget_blphone_missed)
        } else {
            viewHolder.imPhone!!.setBackgroundResource(R.drawable.widget_blphone_com)
        }
        return convertView!!
    }

    internal class ViewHolder {
        var imPhone: ImageView? = null
        var tvNumber: TextView? = null
    }

    companion object {
        private const val PHONE_COME = ""
        private const val PHONE_GO = "DC"
        private const val PHONE_MISSED = "MC"
        private const val TAG = "PhoneWidgetListAdapter"
    }
}
