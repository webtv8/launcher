package com.hsae.d531mc.launcher.ui.view
import com.hsae.d531mc.launcher.core.utils.LogUtils
import android.content.Context
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import android.util.AttributeSet
import android.widget.TextView
class AutoFitTextView(context: Context, attrs: AttributeSet) : TextView(context, attrs) {
    private var maxTextSize: Float = 0f
    private var minTextSize: Float = 0f
    private var testPaint: TextPaint? = null

    private fun initialise() {
        testPaint = TextPaint()
        testPaint!!.set(paint)
        maxTextSize = textSize
        if (maxTextSize <= DEFAULT_MIN_TEXT_SIZE) {
            maxTextSize = DEFAULT_MAX_TEXT_SIZE
        }
        minTextSize = DEFAULT_MIN_TEXT_SIZE
    }

    private fun refitText(text: String, textWidth: Int, textHeight: Int) {
        LogUtils.i("AutoFitTextView", "w:$textWidth h:$textHeight")
        if (textWidth > 0 && textHeight > 0) {
            val availableWidth = textWidth - paddingLeft - paddingRight
            val availableHeight = textHeight - paddingBottom - paddingTop
            val mult = lineSpacingMultiplier
            val add = lineSpacingExtra
            var trySize = maxTextSize
            if (testPaint == null) {
                testPaint = TextPaint()
            }
            testPaint!!.textSize = trySize
            var lineCount = 1
            while (trySize > minTextSize) {
                val layout = StaticLayout(text, testPaint, availableWidth, Layout.Alignment.ALIGN_NORMAL, mult, add, true)
                val displayH = layout.height
                if (displayH < availableHeight) {
                    lineCount = layout.lineCount
                    break
                }
                trySize -= 1.0f
                if (trySize <= minTextSize) {
                    trySize = minTextSize
                    break
                }
                testPaint!!.textSize = trySize
            }
            if (lineCount > 1) {
                setSingleLine(false)
                maxLines = lineCount
                ellipsize = TextUtils.TruncateAt.END
            }
            setTextSize(0, trySize)
        }
    }

    override fun onTextChanged(text: CharSequence, start: Int, before: Int, after: Int) {
        super.onTextChanged(text, start, before, after)
        refitText(text.toString(), width, height)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        if (w != oldw || h != oldh) {
            refitText(text.toString(), w, h)
        }
    }

    init {
        initialise()
    }

    companion object {
        private const val DEFAULT_MIN_TEXT_SIZE = 15.0f
        private const val DEFAULT_MAX_TEXT_SIZE = 50.0f
    }
}
