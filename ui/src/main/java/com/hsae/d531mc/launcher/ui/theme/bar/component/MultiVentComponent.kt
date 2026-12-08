package com.hsae.d531mc.launcher.ui.theme.bar.component

import android.content.Context
import android.widget.ImageView
import android.widget.LinearLayout
import com.hsae.d531mc.launcher.ui.R
import com.hsae.d531mc.launcher.ui.theme.bar.BarState
import com.hsae.d531mc.launcher.ui.theme.contract.BarActionCallback

/** Multi Vent（1 格）：车辆上报打开时高亮，IGN OFF 时禁用。 */
class MultiVentComponent(
    private val context: Context,
    private val gap: Int,
    private val state: BarState,
    private val callbackProvider: () -> BarActionCallback?
) : BarComponent {

    private lateinit var icon: ImageView

    override fun bind(container: LinearLayout) {
        icon = BarCells.createIcon(context, R.drawable.tk_nb_icon_multi_vent, state, "multi_vent", gap = gap) {
            callbackProvider()?.onMultiVentClick()
        }
        container.addView(icon)
    }

    override fun render(state: BarState) {
        BarCells.renderSwitchCard(icon, context, state.multiVentOn, state.enabled)
    }
}
