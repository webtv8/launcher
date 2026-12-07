package com.hsae.d531mc.launcher.ui.theme.bar.component

import android.widget.LinearLayout
import com.hsae.d531mc.launcher.ui.theme.bar.BarState

/**
 * 悬浮条控制组件契约：bind 负责把自身视图按占格 weight 加入容器，
 * render 按共享状态快照重绘；组件不持有状态，只做渲染与点击意图上报。
 * callbackProvider 延迟解引用，规避"先建 View 后挂适配器"的构造顺序问题。
 */
interface BarComponent {
    fun bind(container: LinearLayout)
    fun render(state: BarState)
}
