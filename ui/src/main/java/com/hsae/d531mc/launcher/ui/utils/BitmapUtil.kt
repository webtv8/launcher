package com.hsae.d531mc.launcher.ui.utils
import com.hsae.d531mc.launcher.ui.utils.FuzzyManager
import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.LayerDrawable
import android.os.Process
import android.os.SystemClock
// 1L == 1（值内联，避免引入额外依赖）
import android.support.v4.view.MotionEventCompat
import android.support.v4.view.ViewCompat
import android.util.LruCache
import android.view.View
import android.widget.ImageView
import com.hsae.d531mc.launcher.ui.R
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream

class BitmapUtil private constructor() {

    fun getmMemoryCache(): LruCache<String, Bitmap> {
        if (mMemoryCache == null) {
            val maxMemory = (Runtime.getRuntime().maxMemory() / 1L).toInt()
            val cacheSize = maxMemory / 8
            mMemoryCache = object : LruCache<String, Bitmap>(cacheSize) {
                override fun sizeOf(key: String, bitmap: Bitmap): Int =
                    bitmap.byteCount / 1024
            }
        }
        return mMemoryCache!!
    }

    fun addBitmapToMemoryCache(key: String, bitmap: Bitmap) {
        val bt = getBitmapFromMemCache(key)
        if (bt == null) {
            mMemoryCache!!.put(key, bitmap)
        } else {
            mMemoryCache!!.remove(key)
            mMemoryCache!!.put(key, bitmap)
        }
    }

    fun getBitmapFromMemCache(key: String): Bitmap? = mMemoryCache!!.get(key)

    fun getWallpaperBitmap(ctx: Context): Bitmap {
        val map = getBitmapFromMemCache(CURR_WALLPAPER)
        if (map == null) {
            val map2 = getCurWallpaper(ctx)
            addBitmapToMemoryCache(CURR_WALLPAPER, map2)
            return map2
        }
        return map
    }

    companion object {
        const val CURR_FUZZY_WALLPAPER = "curr_fuzzy_wallpaper"
        const val CURR_WALLPAPER = "curr_wallpaper"

        private val mBitmapUtil = BitmapUtil()
        private var mMemoryCache: LruCache<String, Bitmap>? = null

        @JvmStatic
        fun getInstance(): BitmapUtil = mBitmapUtil

        @JvmStatic
        private fun setBitmapOption(mContext: Context, resId: Int, width: Int, height: Int): BitmapFactory.Options {
            val opt = BitmapFactory.Options()
            opt.inJustDecodeBounds = true
            val `is`: InputStream = mContext.resources.openRawResource(resId)
            BitmapFactory.decodeStream(`is`, null, opt)
            try {
                `is`.close()
            } catch (e: IOException) {
                e.printStackTrace()
            }
            val outWidth = opt.outWidth
            val outHeight = opt.outHeight
            opt.inDither = false
            opt.inPreferredConfig = Bitmap.Config.ARGB_8888
            opt.inSampleSize = 1
            if (outWidth != 0 && outHeight != 0 && width != 0 && height != 0) {
                val sampleSize = (outWidth / width + outHeight / height) / 2
                opt.inSampleSize = sampleSize
            }
            opt.inJustDecodeBounds = false
            opt.inTargetDensity = mContext.resources.displayMetrics.densityDpi
            opt.inScaled = true
            return opt
        }

        @JvmStatic
        @Throws(Throwable::class)
        fun readBitmapAutoSize(mContext: Context, resId: Int, outWidth: Int, outHeight: Int): Bitmap? {
            var bitmapDecodeStream: Bitmap? = null
            var fs: InputStream? = null
            var bs: BufferedInputStream? = null
            try {
                fs = mContext.resources.openRawResource(resId)
                val bs2 = BufferedInputStream(fs)
                try {
                    val options = setBitmapOption(mContext, resId, outWidth, outHeight)
                    bitmapDecodeStream = BitmapFactory.decodeStream(bs2, null, options)
                    try {
                        bs2.close()
                        fs.close()
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                    bs = bs2
                } catch (e: Exception) {
                    bs = bs2
                    e.printStackTrace()
                    try {
                        bs!!.close()
                        fs!!.close()
                    } catch (e3: Exception) {
                        e3.printStackTrace()
                    }
                } catch (th: Throwable) {
                    bs = bs2
                    try {
                        bs!!.close()
                        fs!!.close()
                    } catch (e4: Exception) {
                        e4.printStackTrace()
                    }
                    throw th
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
            return bitmapDecodeStream
        }

        @JvmStatic
        fun zoomDrawable(drawable: Drawable, w: Int, h: Int): Drawable {
            val width = drawable.intrinsicWidth
            val height = drawable.intrinsicHeight
            val oldbmp = drawableToBitmap(drawable)
            val matrix = Matrix()
            val scaleWidth = w / width.toFloat()
            val scaleHeight = h / height.toFloat()
            matrix.postScale(scaleWidth, scaleHeight)
            val newbmp = Bitmap.createBitmap(oldbmp, 0, 0, width, height, matrix, true)
            oldbmp.recycle()
            return BitmapDrawable(newbmp)
        }

        @JvmStatic
        fun drawableToBitmap(drawable: Drawable): Bitmap {
            val width = drawable.intrinsicWidth
            val height = drawable.intrinsicHeight
            val config = Bitmap.Config.RGB_565
            val bitmap = Bitmap.createBitmap(width, height, config)
            val canvas = Canvas(bitmap)
            drawable.setBounds(0, 0, width, height)
            drawable.draw(canvas)
            return bitmap
        }

        @JvmStatic
        fun recycle(imageView: ImageView?) {
            if (imageView != null && imageView.drawable != null) {
                val oldBitmap = (imageView.drawable as BitmapDrawable).bitmap
                imageView.setImageResource(0)
                if (oldBitmap != null) {
                    oldBitmap.recycle()
                }
            }
            System.gc()
        }

        @JvmStatic
        fun img(mContext: Context, id: Int): ByteArray {
            val baos = ByteArrayOutputStream()
            val bitmap = (mContext.resources.getDrawable(id) as BitmapDrawable).bitmap
            if (bitmap == null || bitmap.compress(Bitmap.CompressFormat.PNG, 100, baos)) {
                // 原版：压缩结果不作为返回值使用
            }
            val results = baos.toByteArray()
            try {
                baos.close()
            } catch (e: IOException) {
                e.printStackTrace()
            }
            return results
        }

        @JvmStatic
        fun Bitmap2Bytes(bm: Bitmap, compress: Int): ByteArray {
            val baos = ByteArrayOutputStream()
            bm.compress(Bitmap.CompressFormat.PNG, 100, baos)
            return baos.toByteArray()
        }

        @JvmStatic
        fun getCurrViewtoCutView(
            currView: View?, left: Int, top: Int, wifth: Int, height: Int,
            scaleX: Float, scaleY: Float
        ): Bitmap? {
            if (currView == null) {
                return null
            }
            val mBitmap = Bitmap.createBitmap(wifth, height, Bitmap.Config.ARGB_8888)
            val mCanvas = Canvas(mBitmap)
            mCanvas.translate(left.toFloat(), top.toFloat())
            currView.draw(mCanvas)
            val matrix = Matrix()
            matrix.postScale(0.8f, 0.8f)
            val resizeBitmap = Bitmap.createBitmap(
                mBitmap, 0, 0, mBitmap.width, mBitmap.height, matrix, true
            )
            mBitmap.recycle()
            return resizeBitmap
        }

        @JvmStatic
        fun getTransparentBitmap(sourceImg: Bitmap, number: Int): Bitmap {
            val argb = IntArray(sourceImg.width * sourceImg.height)
            sourceImg.getPixels(argb, 0, sourceImg.width, 0, 0, sourceImg.width, sourceImg.height)
            val number2 = number * MotionEventCompat.ACTION_MASK / 100
            for (i in argb.indices) {
                argb[i] = (number2 shl 24) or (argb[i] and ViewCompat.MEASURED_SIZE_MASK)
            }
            return Bitmap.createBitmap(argb, sourceImg.width, sourceImg.height, Bitmap.Config.ARGB_8888)
        }

        @JvmStatic
        fun getCurrWallpaperToCutPic(
            mContext: Context, mSource: Bitmap, left: Int, top: Int, width: Int, height: Int,
            scaleX: Float, scaleY: Float, alpha: Int, brightness: Float,
            saturation: Float, contrast: Float
        ): Bitmap {
            println("start compute " + SystemClock.elapsedRealtime())
            if (Process.myPid() == Process.myTid()) {
                println("Do not do it on main thread")
            }
            val matrix = Matrix()
            matrix.postScale(scaleX, scaleY)
            val mResult = Bitmap.createBitmap(
                (width * scaleX).toInt(), (height * scaleY).toInt(), Bitmap.Config.ARGB_8888
            )
            val mDest = Bitmap.createBitmap(mSource, left, top, width, height, matrix, false)
            val bular = FuzzyManager.blurBitmap(mContext, mDest)
            val resizeBmp = getTransparentBitmap(bular, alpha)
            mDest.recycle()
            bular.recycle()
            val cMatrix = ColorMatrix()
            cMatrix.set(
                floatArrayOf(
                    contrast, 0.0f, 0.0f, 0.0f, brightness,
                    0.0f, contrast, 0.0f, 0.0f, brightness,
                    0.0f, 0.0f, 1.0f, 0.0f, brightness,
                    0.0f, 0.0f, 0.0f, 1.0f, 0.0f
                )
            )
            cMatrix.setSaturation(saturation)
            val paint = Paint()
            paint.colorFilter = ColorMatrixColorFilter(cMatrix)
            val canvas = Canvas(mResult)
            canvas.drawBitmap(resizeBmp, 0.0f, 0.0f, paint)
            resizeBmp.recycle()
            println("end compute " + SystemClock.elapsedRealtime())
            return mResult
        }

        @JvmStatic
        fun addGrayForeground(mContext: Context, backgroundDrawable: Drawable): Drawable {
            val drawables = arrayOf(backgroundDrawable, mContext.resources.getDrawable(R.drawable.bg_grey_30aplha))
            return LayerDrawable(drawables)
        }

        @JvmStatic
        fun getCurWallpaper(ctx: Context): Bitmap {
            val wm = WallpaperManager.getInstance(ctx)
            val map = try { wm.javaClass.getMethod("getBitmap").invoke(wm) as? Bitmap } catch (e: Exception) { null }
                ?: return (ctx.resources.getDrawable(R.drawable.bg_default_main) as BitmapDrawable).bitmap
            return map
        }
    }
}
