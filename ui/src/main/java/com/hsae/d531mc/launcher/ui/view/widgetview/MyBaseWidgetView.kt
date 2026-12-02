package com.hsae.d531mc.launcher.ui.view.widgetview
import com.hsae.d531mc.launcher.ui.presenter.LauncherPresenter
import android.content.Context
import android.util.AttributeSet
import android.view.View
import android.widget.LinearLayout
abstract class MyBaseWidgetView : LinearLayout {
    abstract fun getView(): View?

    abstract fun isCreated(): Boolean

    abstract fun onCreate()

    abstract fun onDestroy()

    abstract fun onResume()

    abstract fun onStart()

    abstract fun onStop()

    abstract fun onWidgetLanguageChanged()

    abstract fun registLisenter(launcherPresenter: LauncherPresenter)

    abstract fun unRegistLisenter(launcherPresenter: LauncherPresenter)

    constructor(context: Context) : super(context)

    constructor(context: Context, attrs: AttributeSet?) : super(context, attrs)

    constructor(context: Context, attrs: AttributeSet?, defStyleAttr: Int) : super(context, attrs, defStyleAttr)
}
