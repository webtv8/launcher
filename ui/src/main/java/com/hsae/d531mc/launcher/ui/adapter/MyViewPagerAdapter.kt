package com.hsae.d531mc.launcher.ui.adapter
import android.support.v4.view.PagerAdapter
import android.view.View
import android.view.ViewGroup

class MyViewPagerAdapter(private val viewList: List<View>?) : PagerAdapter() {

    override fun getItemPosition(`object`: Any?): Int = -2

    override fun getCount(): Int = viewList?.size ?: 0

    override fun isViewFromObject(arg0: View, arg1: Any): Boolean = arg0 === arg1

    override fun instantiateItem(container: ViewGroup, position: Int): Any {
        container.addView(viewList!![position])
        return viewList[position]
    }

    override fun destroyItem(container: ViewGroup, position: Int, `object`: Any) {
        container.removeView(`object` as View)
    }
}
