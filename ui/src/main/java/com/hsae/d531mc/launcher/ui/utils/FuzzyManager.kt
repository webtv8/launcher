package com.hsae.d531mc.launcher.ui.utils
import android.content.Context
import android.graphics.Bitmap
import android.renderscript.Allocation
import android.renderscript.Element
import android.renderscript.RenderScript
import android.renderscript.ScriptIntrinsicBlur
import android.support.v4.view.MotionEventCompat
import android.support.v4.view.ViewCompat

object FuzzyManager {

    @JvmStatic
    fun gaussBlur(data: IntArray, width: Int, height: Int, radius: Int, sigma: Float) {
        val pa = (1.0 / (Math.sqrt(6.283185307179586) * sigma.toDouble())).toFloat()
        val pb = -1.0f / (2.0f * sigma * sigma)
        val gaussMatrix = FloatArray(radius * 2 + 1)
        var gaussSum = 0.0f
        var i = 0
        var x = -radius
        while (x <= radius) {
            val g = (pa * Math.exp((x * pb * x).toDouble())).toFloat()
            gaussMatrix[i] = g
            gaussSum += g
            x++
            i++
        }
        val length = gaussMatrix.size
        for (i2 in 0 until length) {
            gaussMatrix[i2] = gaussMatrix[i2] / gaussSum
        }
        // 横向模糊
        for (y in 0 until height) {
            for (x2 in 0 until width) {
                var r = 0.0f
                var g2 = 0.0f
                var b = 0.0f
                var gaussSum2 = 0.0f
                for (j in -radius..radius) {
                    val k = x2 + j
                    if (k >= 0 && k < width) {
                        val index = y * width + k
                        val color = data[index]
                        val cr = (16711680 and color) shr 16
                        val cg = (65280 and color) shr 8
                        val cb = color and MotionEventCompat.ACTION_MASK
                        r += cr * gaussMatrix[j + radius]
                        g2 += cg * gaussMatrix[j + radius]
                        b += cb * gaussMatrix[j + radius]
                        gaussSum2 += gaussMatrix[j + radius]
                    }
                }
                val index2 = y * width + x2
                val cr2 = (r / gaussSum2).toInt()
                val cg2 = (g2 / gaussSum2).toInt()
                val cb2 = (b / gaussSum2).toInt()
                data[index2] = (cr2 shl 16) or (cg2 shl 8) or cb2 or ViewCompat.MEASURED_STATE_MASK
            }
        }
        // 纵向模糊
        for (x3 in 0 until width) {
            for (y2 in 0 until height) {
                var r2 = 0.0f
                var g3 = 0.0f
                var b2 = 0.0f
                var gaussSum3 = 0.0f
                for (j2 in -radius..radius) {
                    val k2 = y2 + j2
                    if (k2 >= 0 && k2 < height) {
                        val index3 = k2 * width + x3
                        val color2 = data[index3]
                        val cr3 = (16711680 and color2) shr 16
                        val cg3 = (65280 and color2) shr 8
                        val cb3 = color2 and MotionEventCompat.ACTION_MASK
                        r2 += cr3 * gaussMatrix[j2 + radius]
                        g3 += cg3 * gaussMatrix[j2 + radius]
                        b2 += cb3 * gaussMatrix[j2 + radius]
                        gaussSum3 += gaussMatrix[j2 + radius]
                    }
                }
                val index4 = y2 * width + x3
                val cr4 = (r2 / gaussSum3).toInt()
                val cg4 = (g3 / gaussSum3).toInt()
                val cb4 = (b2 / gaussSum3).toInt()
                data[index4] = (cr4 shl 16) or (cg4 shl 8) or cb4 or ViewCompat.MEASURED_STATE_MASK
            }
        }
    }

    @JvmStatic
    fun blurBitmap(mContext: Context, bitmap: Bitmap): Bitmap {
        val outBitmap = Bitmap.createBitmap(bitmap.width, bitmap.height, Bitmap.Config.ARGB_8888)
        val rs = RenderScript.create(mContext.applicationContext)
        val blurScript = ScriptIntrinsicBlur.create(rs, Element.U8_4(rs))
        val allIn = Allocation.createFromBitmap(rs, bitmap)
        val allOut = Allocation.createFromBitmap(rs, outBitmap)
        blurScript.setRadius(25.0f)
        blurScript.setInput(allIn)
        blurScript.forEach(allOut)
        allOut.copyTo(outBitmap)
        rs.destroy()
        return outBitmap
    }

    @JvmStatic
    fun doBlur(sentBitmap: Bitmap, radius: Int, canReuseInBitmap: Boolean): Bitmap? {
        val bitmap: Bitmap = if (canReuseInBitmap) {
            sentBitmap
        } else {
            sentBitmap.copy(sentBitmap.config, true)
        }
        if (radius < 1) {
            return null
        }
        val w = bitmap.width
        val h = bitmap.height
        val pix = IntArray(w * h)
        bitmap.getPixels(pix, 0, w, 0, 0, w, h)
        val wm = w - 1
        val hm = h - 1
        val wh = w * h
        val div = radius + radius + 1
        val r = IntArray(wh)
        val g = IntArray(wh)
        val b = IntArray(wh)
        val vmin = IntArray(Math.max(w, h))
        val divsum = (div + 1) shr 1
        val divsum2 = divsum * divsum
        val dv = IntArray(divsum2 * 256)
        for (i in 0 until divsum2 * 256) {
            dv[i] = i / divsum2
        }
        var yi = 0
        var yw = 0
        val stack = Array(div) { IntArray(3) }
        val r1 = radius + 1
        // 纵向第一遍
        for (y in 0 until h) {
            var bsum = 0
            var gsum = 0
            var rsum = 0
            var boutsum = 0
            var goutsum = 0
            var routsum = 0
            var binsum = 0
            var ginsum = 0
            var rinsum = 0
            for (i2 in -radius..radius) {
                val p = pix[Math.min(wm, Math.max(i2, 0)) + yi]
                val sir = stack[i2 + radius]
                sir[0] = (16711680 and p) shr 16
                sir[1] = (65280 and p) shr 8
                sir[2] = p and MotionEventCompat.ACTION_MASK
                val rbs = r1 - Math.abs(i2)
                rsum += sir[0] * rbs
                gsum += sir[1] * rbs
                bsum += sir[2] * rbs
                if (i2 > 0) {
                    rinsum += sir[0]
                    ginsum += sir[1]
                    binsum += sir[2]
                } else {
                    routsum += sir[0]
                    goutsum += sir[1]
                    boutsum += sir[2]
                }
            }
            var stackpointer = radius
            for (x in 0 until w) {
                r[yi] = dv[rsum]
                g[yi] = dv[gsum]
                b[yi] = dv[bsum]
                var rsum2 = rsum - routsum
                var gsum2 = gsum - goutsum
                var bsum2 = bsum - boutsum
                val stackstart = stackpointer - radius + div
                val sir2 = stack[stackstart % div]
                var routsum2 = routsum - sir2[0]
                var goutsum2 = goutsum - sir2[1]
                var boutsum2 = boutsum - sir2[2]
                if (y == 0) {
                    vmin[x] = Math.min(x + radius + 1, wm)
                }
                val p2 = pix[vmin[x] + yw]
                sir2[0] = (16711680 and p2) shr 16
                sir2[1] = (65280 and p2) shr 8
                sir2[2] = p2 and MotionEventCompat.ACTION_MASK
                val rinsum2 = rinsum + sir2[0]
                val ginsum2 = ginsum + sir2[1]
                val binsum2 = binsum + sir2[2]
                rsum = rsum2 + rinsum2
                gsum = gsum2 + ginsum2
                bsum = bsum2 + binsum2
                stackpointer = (stackpointer + 1) % div
                val sir3 = stack[stackpointer % div]
                routsum = routsum2 + sir3[0]
                goutsum = goutsum2 + sir3[1]
                boutsum = boutsum2 + sir3[2]
                rinsum = rinsum2 - sir3[0]
                ginsum = ginsum2 - sir3[1]
                binsum = binsum2 - sir3[2]
                yi++
            }
            yw += w
        }
        // 横向第二遍
        for (x2 in 0 until w) {
            var bsum3 = 0
            var gsum3 = 0
            var rsum3 = 0
            var boutsum3 = 0
            var goutsum3 = 0
            var routsum3 = 0
            var binsum3 = 0
            var ginsum3 = 0
            var rinsum3 = 0
            var yp = -radius * w
            for (i3 in -radius..radius) {
                val yi2 = Math.max(0, yp) + x2
                val sir4 = stack[i3 + radius]
                sir4[0] = r[yi2]
                sir4[1] = g[yi2]
                sir4[2] = b[yi2]
                val rbs2 = r1 - Math.abs(i3)
                rsum3 += r[yi2] * rbs2
                gsum3 += g[yi2] * rbs2
                bsum3 += b[yi2] * rbs2
                if (i3 > 0) {
                    rinsum3 += sir4[0]
                    ginsum3 += sir4[1]
                    binsum3 += sir4[2]
                } else {
                    routsum3 += sir4[0]
                    goutsum3 += sir4[1]
                    boutsum3 += sir4[2]
                }
                if (i3 < hm) {
                    yp += w
                }
            }
            var yi3 = x2
            var stackpointer2 = radius
            for (y2 in 0 until h) {
                pix[yi3] = ((-16777216) and pix[yi3]) or (dv[rsum3] shl 16) or (dv[gsum3] shl 8) or dv[bsum3]
                var rsum4 = rsum3 - routsum3
                var gsum4 = gsum3 - goutsum3
                var bsum4 = bsum3 - boutsum3
                val stackstart2 = stackpointer2 - radius + div
                val sir5 = stack[stackstart2 % div]
                var routsum4 = routsum3 - sir5[0]
                var goutsum4 = goutsum3 - sir5[1]
                var boutsum4 = boutsum3 - sir5[2]
                if (x2 == 0) {
                    vmin[y2] = Math.min(y2 + r1, hm) * w
                }
                val p3 = x2 + vmin[y2]
                sir5[0] = r[p3]
                sir5[1] = g[p3]
                sir5[2] = b[p3]
                val rinsum4 = rinsum3 + sir5[0]
                val ginsum4 = ginsum3 + sir5[1]
                val binsum4 = binsum3 + sir5[2]
                rsum3 = rsum4 + rinsum4
                gsum3 = gsum4 + ginsum4
                bsum3 = bsum4 + binsum4
                stackpointer2 = (stackpointer2 + 1) % div
                val sir6 = stack[stackpointer2]
                routsum3 = routsum4 + sir6[0]
                goutsum3 = goutsum4 + sir6[1]
                boutsum3 = boutsum4 + sir6[2]
                rinsum3 = rinsum4 - sir6[0]
                ginsum3 = ginsum4 - sir6[1]
                binsum3 = binsum4 - sir6[2]
                yi3 += w
            }
        }
        bitmap.setPixels(pix, 0, w, 0, 0, w, h)
        return bitmap
    }
}
