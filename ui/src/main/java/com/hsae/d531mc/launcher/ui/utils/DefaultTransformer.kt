package com.hsae.d531mc.launcher.ui.utils
import android.support.v4.view.ViewPager
import android.view.View

class DefaultTransformer : ViewPager.PageTransformer {
    override fun transformPage(view: View, position: Float) {
        val alpha: Float = when {
            0.0f <= position && position <= 1.0f -> 1.0f - position
            -1.0f < position && position < 0.0f -> position + 1.0f
            else -> 0.0f
        }
        view.alpha = alpha
        view.translationX = view.width * (-position)
        view.translationY = position * view.height
    }
}
