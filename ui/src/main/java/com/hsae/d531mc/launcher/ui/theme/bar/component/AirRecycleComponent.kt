package com.hsae.d531mc.launcher.ui.theme.bar.component

import android.content.Context
import android.widget.ImageView
import android.widget.LinearLayout
import com.hsae.d531mc.launcher.ui.R
import com.hsae.d531mc.launcher.ui.theme.bar.BarState
import com.hsae.d531mc.launcher.ui.theme.contract.BarActionCallback

/** 内循环（1 格）：内循环状态高亮 */
class AirRecycleComponent(
    private val context: Context,
    private val gap: Int,
    private val state: BarState,
    private val callbackProvider: () -> BarActionCallback?
) : BarComponent {

    private lateinit var icon: ImageView

    override fun bind(container: LinearLayout) {
        icon = BarCells.createIcon(context, R.drawable.tk_nb_icon_internal, state, "air_recycle", gap = gap) {
            callbackProvider()?.onAirRecycleClick()
        }
        container.addView(icon)
    }

    override fun render(state: BarState) {
        // 状态码口径（对照旧条 internal_mode 系列）：0=禁用、1=内循环开、2=关；
        // enabled=false 置灰+普通卡片；仅状态 1 蓝色卡片高亮
        BarCells.renderSwitchCard(icon, context, state.airRecycle == 1, state.enabled)
    }
}
