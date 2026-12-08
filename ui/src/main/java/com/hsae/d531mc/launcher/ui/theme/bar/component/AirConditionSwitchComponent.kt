package com.hsae.d531mc.launcher.ui.theme.bar.component

import android.content.Context
import android.widget.ImageView
import android.widget.LinearLayout
import com.hsae.d531mc.launcher.core.utils.LogUtils
import com.hsae.d531mc.launcher.ui.R
import com.hsae.d531mc.launcher.ui.theme.bar.BarState
import com.hsae.d531mc.launcher.ui.theme.contract.BarActionCallback

/** A-C 开关（1 格）：独立于温度组内的 A-C 图标，两者状态同步高亮 */
class AirConditionSwitchComponent(
    private val context: Context,
    private val gap: Int,
    private val state: BarState,
    private val callbackProvider: () -> BarActionCallback?
) : BarComponent {

    private lateinit var icon: ImageView

    override fun bind(container: LinearLayout) {
        icon = BarCells.createIcon(context, R.drawable.tk_nb_icon_air_condition, state, "ac_switch", gap = gap) {
            callbackProvider()?.onAirConditionClick()
        }
        icon.setOnLongClickListener {
            LogUtils.i(TAG, "ac_switch long clicked, ignOn=${state.ignOn}")
            if (state.enabled) callbackProvider()?.onAirConditionLongClick()
            else LogUtils.w(TAG, "ac_switch long click ignored: ign off")
            true
        }
        container.addView(icon)
    }

    override fun render(state: BarState) {
        // 开关类高亮：enabled=false 置灰+普通卡片；打开态蓝色卡片背景，关闭态普通卡片背景
        BarCells.renderSwitchCard(icon, context, state.airConditionOn, state.enabled)
    }

    companion object {
        private const val TAG = "AirConditionSwitchComponent"
    }
}
