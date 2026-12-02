package com.hsae.d531mc.launcher.ui.utils
import android.graphics.drawable.Drawable
import java.io.Serializable

class IconBean : Serializable {
    companion object {
        /** 内置图标：三态资源 id 由编译期 R.drawable 提供 */
        const val ICON_TYPE_BUILTIN = 0

        /** 第三方应用图标：动态合成 Drawable，resource* 保持 0 */
        const val ICON_TYPE_THIRD_PARTY = 1
    }

    var className: String? = null
    var name: String? = null
    var notEnable: Boolean = true
    var packageName: String? = null
    var resource: Int = 0
    var resource1: Int = 0
    var resource2: Int = 0

    /** 图标来源类型：内置 / 第三方 */
    var iconType: Int = ICON_TYPE_BUILTIN

    /** 第三方应用合成图标，仅 iconType == ICON_TYPE_THIRD_PARTY 时有效 */
    var iconDrawable: Drawable? = null
}
