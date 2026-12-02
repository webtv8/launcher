package com.hsae.d531mc.launcher.ui.view.menuview
import com.hsae.d531mc.launcher.core.utils.LogUtils
import android.app.Activity
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Rect
import android.os.Handler
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import android.view.ViewTreeObserver
import android.view.WindowManager
import android.view.animation.AccelerateDecelerateInterpolator
import android.widget.GridView
import android.widget.ImageView
import android.widget.ListAdapter
import com.hsae.autosdk.settings.AutoSettings
import com.nineoldandroids.animation.Animator
import com.nineoldandroids.animation.AnimatorListenerAdapter
import com.nineoldandroids.animation.AnimatorSet
import com.nineoldandroids.animation.ObjectAnimator
import java.util.LinkedList

class DragGridView(context: Context, attrs: AttributeSet?) : GridView(context, attrs) {
    private var curPosition: Int = 0
    private var dragResponseMS: Long = 0
    private var isDrag: Boolean = false
    private var isScrool: Boolean = false
    private var mAnimationEnd: Boolean = true
    private var mColumnWidth: Int = 0
    private var mDownScrollBorder: Int = 0
    private var mDownX: Int = 0
    private var mDownY: Int = 0
    private var mDragAdapter: DragGridBaseAdapter? = null
    private var mDragBitmap: Bitmap? = null
    private var mDragImageView: ImageView? = null
    private var mDragPosition: Int = 0
    private val mHandler: Handler
    private var mHorizontalSpacing: Int = 0
    private var mIndex: Int = 0
    private val mLongClickRunnable: Runnable
    private var mNumColumns: Int = -1
    private var mNumColumnsSet: Boolean = false
    private var mOffset2Left: Int = 0
    private var mOffset2Top: Int = 0
    private var mOnStopDragListener: OnStopDragListener? = null
    private var mPoint2ItemLeft: Int = 0
    private var mPoint2ItemTop: Int = 0
    private lateinit var mScrollRunnable: Runnable
    private var mStartDragItemView: View? = null
    private var mStatusHeight: Int = 0
    private var mUpScrollBorder: Int = 0
    private var mWindowLayoutParams: WindowManager.LayoutParams? = null
    private val mWindowManager: WindowManager
    private var moveX: Int = 0
    private var moveY: Int = 0
    private var prePosition: Int = 0

    init {
        mStartDragItemView = null
        mHandler = Handler()
        mLongClickRunnable = Runnable {
            parent.requestDisallowInterceptTouchEvent(true)
            LogUtils.d(TAG, "run: mLongClickRunnable")
            this@DragGridView.isDrag = true
            mStartDragItemView!!.visibility = View.INVISIBLE
            createDragImage(mDragBitmap, mDownX, mDownY)
            mDragAdapter!!.onStartDrag()
        }
        isScrool = false
        mScrollRunnable = object : Runnable {
            override fun run() {
            if (firstVisiblePosition == 0 || lastVisiblePosition == count - 1) {
                mHandler.removeCallbacks(this)
            }
            val scrollY: Int
            if (moveY <= mUpScrollBorder) {
                if (moveY < mDownScrollBorder) {
                    scrollY = -SPEED
                    mHandler.postDelayed(this, 25L)
                } else {
                    scrollY = 0
                    mHandler.removeCallbacks(this)
                }
            } else {
                scrollY = SPEED
                mHandler.postDelayed(this, 25L)
            }
            smoothScrollBy(scrollY, 10)
            }
        }
        mIndex = 0
        mWindowManager = getContext().getSystemService("window") as WindowManager
        mStatusHeight = getStatusHeight(getContext())
        if (!mNumColumnsSet) {
            mNumColumns = -1
        }
    }

    fun postLongThread() {
        parent.requestDisallowInterceptTouchEvent(true)
        mHandler.postDelayed(mLongClickRunnable, dragResponseMS)
    }

    fun finishedDrag() {
        onStopDrag()
    }

    override fun setAdapter(adapter: ListAdapter) {
        super.setAdapter(adapter)
        if (adapter is DragGridBaseAdapter) {
            mDragAdapter = adapter
        } else {
            throw IllegalStateException("the adapter must be implements DragGridAdapter")
        }
    }

    override fun setNumColumns(numColumns: Int) {
        super.setNumColumns(numColumns)
        mNumColumnsSet = true
        mNumColumns = numColumns
    }

    override fun setColumnWidth(columnWidth: Int) {
        super.setColumnWidth(columnWidth)
        mColumnWidth = columnWidth
    }

    override fun setHorizontalSpacing(horizontalSpacing: Int) {
        super.setHorizontalSpacing(horizontalSpacing)
        mHorizontalSpacing = horizontalSpacing
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        var numFittedColumns: Int
        if (mNumColumns == -1) {
            if (mColumnWidth > 0) {
                val gridWidth = Math.max(MeasureSpec.getSize(widthMeasureSpec) - paddingLeft - paddingRight, 0)
                numFittedColumns = gridWidth / mColumnWidth
                if (numFittedColumns > 0) {
                    while (numFittedColumns != 1 && mColumnWidth * numFittedColumns + (numFittedColumns - 1) * mHorizontalSpacing > gridWidth) {
                        numFittedColumns--
                    }
                } else {
                    numFittedColumns = 1
                }
            } else {
                numFittedColumns = 2
            }
            mNumColumns = numFittedColumns
        }
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
    }

    fun setDragResponseMS(dragResponseMS: Long) {
        this.dragResponseMS = dragResponseMS
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        when (ev.action) {
            MotionEvent.ACTION_DOWN -> {
                mDownX = ev.x.toInt()
                mDownY = ev.y.toInt()
                mDragPosition = pointToPosition(mDownX, mDownY)
                prePosition = mDragPosition
                curPosition = mDragPosition
                if (mDragPosition == -1) {
                    LogUtils.d(TAG, "dispatchTouchEvent(...) -> INVALID_POSITION!")
                    return super.dispatchTouchEvent(ev)
                }
                mStartDragItemView = getChildAt(mDragPosition - firstVisiblePosition)
                mPoint2ItemTop = mDownY - mStartDragItemView!!.top
                mPoint2ItemLeft = mDownX - mStartDragItemView!!.left
                mOffset2Top = (ev.rawY - mDownY).toInt()
                mOffset2Left = (ev.rawX - mDownX).toInt()
                mDownScrollBorder = height / 5
                mUpScrollBorder = height * 4 / 5
                mStartDragItemView!!.isDrawingCacheEnabled = true
                mDragBitmap = Bitmap.createBitmap(mStartDragItemView!!.drawingCache)
                mStartDragItemView!!.destroyDrawingCache()
            }
            MotionEvent.ACTION_UP -> {
                mHandler.removeCallbacks(mLongClickRunnable)
                mHandler.removeCallbacks(mScrollRunnable)
            }
            MotionEvent.ACTION_MOVE -> {
                val moveX = ev.x.toInt()
                val moveY = ev.y.toInt()
                if (!isTouchInItem(mStartDragItemView, moveX, moveY)) {
                    LogUtils.d(TAG, "dispatchTouchEvent(...) -> ACTION_DOWN isTouchInItem:false!")
                    mHandler.removeCallbacks(mLongClickRunnable)
                }
            }
        }
        return super.dispatchTouchEvent(ev)
    }

    private fun isTouchInItem(dragView: View?, x: Int, y: Int): Boolean {
        if (dragView == null) {
            return false
        }
        val leftOffset = dragView.left
        val topOffset = dragView.top
        return x >= leftOffset && x <= dragView.width + leftOffset && y >= topOffset && y <= dragView.height + topOffset
    }

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        if (isDrag) {
            if (ev.action == MotionEvent.ACTION_UP) {
                LogUtils.d(TAG, "onInterceptTouchEvent(...) -> ACTION_UP -> onTouchEvent(ev)!")
                onTouchEvent(ev)
                return true
            }
            LogUtils.d(TAG, "onInterceptTouchEvent(...) -> getAction()：" + ev.action)
            return true
        }
        return super.onInterceptTouchEvent(ev)
    }

    override fun onTouchEvent(ev: MotionEvent): Boolean {
        if (isDrag && mDragImageView != null) {
            when (ev.action) {
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    onStopDrag()
                    isDrag = false
                    return true
                }
                MotionEvent.ACTION_MOVE -> {
                    moveX = ev.x.toInt()
                    moveY = ev.y.toInt()
                    if (moveX < 40 && mIndex == 16) {
                        mDragAdapter!!.onScrool(0)
                    } else if (moveX > 920 && mIndex == 0) {
                        mDragAdapter!!.onScrool(1)
                    }
                    if (moveX < 0 || moveX > 960) {
                        isScrool = true
                    } else {
                        isScrool = false
                    }
                    if (moveX < 0) {
                        moveX += 960
                    }
                    if (moveX > 960) {
                        moveX -= 960
                    }
                    onDragItem(moveX, moveY)
                    return true
                }
                else -> return true
            }
        }
        return super.onTouchEvent(ev)
    }

    private fun createDragImage(bitmap: Bitmap?, downX: Int, downY: Int) {
        mWindowLayoutParams = WindowManager.LayoutParams()
        mWindowLayoutParams!!.format = -3
        mWindowLayoutParams!!.gravity = 51
        mWindowLayoutParams!!.x = downX - mPoint2ItemLeft + mOffset2Left
        mWindowLayoutParams!!.y = downY - mPoint2ItemTop + mOffset2Top - mStatusHeight
        mWindowLayoutParams!!.alpha = 0.55f
        mWindowLayoutParams!!.width = -2
        mWindowLayoutParams!!.height = -2
        mWindowLayoutParams!!.flags = 24
        mDragImageView = ImageView(context)
        mDragImageView!!.setImageBitmap(bitmap)
        mWindowManager.addView(mDragImageView, mWindowLayoutParams)
    }

    private fun removeDragImage() {
        if (mDragImageView != null) {
            mWindowManager.removeView(mDragImageView)
            mDragImageView = null
        }
    }

    private fun onDragItem(moveX: Int, moveY: Int) {
        mWindowLayoutParams!!.x = moveX - mPoint2ItemLeft + mOffset2Left
        mWindowLayoutParams!!.y = moveY - mPoint2ItemTop + mOffset2Top - mStatusHeight
        mWindowManager.updateViewLayout(mDragImageView, mWindowLayoutParams)
        onSwapItem(moveX, moveY)
        mHandler.post(mScrollRunnable)
    }

    fun setIndex(index: Int) {
        mIndex = index
    }

    private fun onSwapItem(moveX: Int, moveY: Int) {
        LogUtils.d(TAG, "onSwapItem: mIndex = $mIndex")
        LogUtils.d(TAG, "onSwapItem: moveX == $moveX")
        LogUtils.d(TAG, "onSwapItem: moveY == $moveY")
        val tempPosition = pointToPosition(moveX, moveY)
        LogUtils.d(TAG, "old:" + mDragPosition + "new:" + tempPosition + "index:" + mIndex)
        if (tempPosition != mDragPosition && tempPosition != -1 && mAnimationEnd) {
            if (!isScrool) {
                mDragAdapter!!.reorderItems(mDragPosition + mIndex, mIndex + tempPosition)
                mDragAdapter!!.setHideItem(tempPosition)
                val observer = viewTreeObserver
                observer.addOnPreDrawListener(object : ViewTreeObserver.OnPreDrawListener {
                    override fun onPreDraw(): Boolean {
                        observer.removeOnPreDrawListener(this)
                        animateReorder(mDragPosition, tempPosition)
                        mDragPosition = tempPosition
                        return true
                    }
                })
            }
            curPosition = tempPosition
        }
    }

    private fun createTranslationAnimations(view: View, startX: Float, endX: Float, startY: Float, endY: Float): AnimatorSet {
        val animX = ObjectAnimator.ofFloat(view, "translationX", startX, endX)
        val animY = ObjectAnimator.ofFloat(view, "translationY", startY, endY)
        val animSetXY = AnimatorSet()
        animSetXY.playTogether(animX, animY)
        return animSetXY
    }

    private fun animateReorder(oldPosition: Int, newPosition: Int) {
        val isForward = newPosition > oldPosition
        val resultList = LinkedList<Animator>()
        if (isForward) {
            for (pos in oldPosition until newPosition) {
                val view = getChildAt(pos - firstVisiblePosition)
                println(pos)
                if ((pos + 1) % mNumColumns == 0) {
                    resultList.add(
                        createTranslationAnimations(
                            view, (-view.width * (mNumColumns - 1)).toFloat(), 0.0f,
                            view.height.toFloat(), 0.0f
                        )
                    )
                } else {
                    resultList.add(createTranslationAnimations(view, view.width.toFloat(), 0.0f, 0.0f, 0.0f))
                }
            }
        } else {
            var pos2 = oldPosition
            while (pos2 > newPosition) {
                val view2 = getChildAt(pos2 - firstVisiblePosition)
                if ((mNumColumns + pos2) % mNumColumns == 0) {
                    resultList.add(
                        createTranslationAnimations(
                            view2, (view2.width * (mNumColumns - 1)).toFloat(), 0.0f,
                            (-view2.height).toFloat(), 0.0f
                        )
                    )
                } else {
                    resultList.add(createTranslationAnimations(view2, (-view2.width).toFloat(), 0.0f, 0.0f, 0.0f))
                }
                pos2--
            }
        }
        val resultSet = AnimatorSet()
        resultSet.playTogether(resultList)
        resultSet.duration = 300L
        resultSet.setInterpolator(android.view.animation.AccelerateDecelerateInterpolator())
        resultSet.addListener(object : AnimatorListenerAdapter() {
            override fun onAnimationStart(animation: Animator) {
                mAnimationEnd = false
            }

            override fun onAnimationEnd(animation: Animator) {
                mAnimationEnd = true
            }
        })
        resultSet.start()
    }

    private fun onStopDrag() {
        mDragAdapter!!.onStopDrag(prePosition, curPosition, moveX, moveY)
        val view = getChildAt(mDragPosition - firstVisiblePosition)
        if (view != null) {
            view.visibility = View.VISIBLE
        }
        mDragAdapter!!.setHideItem(-1)
        removeDragImage()
        if (mOnStopDragListener != null) {
            mOnStopDragListener!!.onStopDragListener()
        }
        isDrag = false
        AutoSettings.getInstance().SetBeepAction()
    }

    fun setOnStopDragListener(listener: OnStopDragListener) {
        mOnStopDragListener = listener
    }

    interface OnStopDragListener {
        fun onStopDragListener()
    }

    companion object {
        private const val TAG = "DragGridView"
        private const val SPEED = 20

        private fun getStatusHeight(context: Context): Int {
            val localRect = Rect()
            (context as Activity).window.decorView.getWindowVisibleDisplayFrame(localRect)
            val statusHeight = localRect.top
            if (statusHeight == 0) {
                return try {
                    val localClass = Class.forName("com.android.internal.R\$dimen")
                    val localObject = localClass.newInstance()
                    val i5 = Integer.parseInt(localClass.getField("status_bar_height").get(localObject).toString())
                    context.resources.getDimensionPixelSize(i5)
                } catch (e: Exception) {
                    e.printStackTrace()
                    statusHeight
                }
            }
            return statusHeight
        }
    }
}
