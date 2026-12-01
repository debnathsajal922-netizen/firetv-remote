package com.firetv.btremote.ui

import android.content.Context
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import kotlin.math.abs

class TouchpadView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    var sensitivity: Float = 1.5f
    var onMove: ((dx: Int, dy: Int) -> Unit)? = null
    var onScroll: ((wheel: Int) -> Unit)? = null
    var onTapClick: (() -> Unit)? = null

    private var lastX = 0f
    private var lastY = 0f
    private var downX = 0f
    private var downY = 0f
    private var downTime = 0L
    private var moved = false
    private var isTwoFingerScroll = false
    private var scrollAccumulator = 0f

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                lastX = event.x
                lastY = event.y
                downX = event.x
                downY = event.y
                downTime = System.currentTimeMillis()
                moved = false
                isTwoFingerScroll = false
                scrollAccumulator = 0f
                return true
            }

            MotionEvent.ACTION_POINTER_DOWN -> {
                if (event.pointerCount == 2) {
                    isTwoFingerScroll = true
                    moved = true
                    lastY = (event.getY(0) + event.getY(1)) / 2f
                    scrollAccumulator = 0f
                }
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                if (isTwoFingerScroll && event.pointerCount >= 2) {
                    val avgY = (event.getY(0) + event.getY(1)) / 2f
                    val dy = avgY - lastY
                    lastY = avgY
                    scrollAccumulator += dy
                    if (abs(scrollAccumulator) >= 35f) {
                        val wheel = if (scrollAccumulator > 0) -1 else 1
                        onScroll?.invoke(wheel)
                        scrollAccumulator = 0f
                    }
                } else if (!isTwoFingerScroll && event.pointerCount == 1) {
                    val dx = (event.x - lastX) * sensitivity
                    val dy = (event.y - lastY) * sensitivity
                    lastX = event.x
                    lastY = event.y

                    if (abs(event.x - downX) > 12f || abs(event.y - downY) > 12f) {
                        moved = true
                    }
                    val ix = dx.toInt()
                    val iy = dy.toInt()
                    if (ix != 0 || iy != 0) {
                        onMove?.invoke(ix, iy)
                    }
                }
                return true
            }

            MotionEvent.ACTION_UP -> {
                val duration = System.currentTimeMillis() - downTime
                if (!moved && !isTwoFingerScroll && duration < 250L) {
                    onTapClick?.invoke()
                    performClick()
                }
                isTwoFingerScroll = false
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    override fun performClick(): Boolean {
        return super.performClick()
    }
}
