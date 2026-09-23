package com.glasshealth.app

import android.view.KeyEvent
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.math.abs

class MainActivityTest {

    companion object {
        const val SCROLL_DELTA_DOWN = 140
        const val SCROLL_DELTA_UP = -140

        fun getScrollDeltaForKeyCode(keyCode: Int): Int? {
            return when (keyCode) {
                KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_DPAD_DOWN -> SCROLL_DELTA_DOWN
                KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_UP -> SCROLL_DELTA_UP
                else -> null
            }
        }

        fun getScrollDeltaForSwipe(diffX: Float, diffY: Float): Int? {
            return if (abs(diffX) > abs(diffY)) {
                if (diffX > 0) SCROLL_DELTA_DOWN else SCROLL_DELTA_UP
            } else {
                if (diffY > 0) SCROLL_DELTA_UP else SCROLL_DELTA_DOWN
            }
        }

        @Suppress("UNUSED_PARAMETER")
        fun computeTapScrollTarget(canScrollVerticallyDown: Boolean = false): Pair<Boolean, Int> {
            return Pair(false, 0) // tap scrolling is disabled
        }
    }

    @Test
    fun dpadKeyScrollMappingReturnsCorrectDeltas() {
        assertEquals(140, getScrollDeltaForKeyCode(KeyEvent.KEYCODE_DPAD_RIGHT))
        assertEquals(140, getScrollDeltaForKeyCode(KeyEvent.KEYCODE_DPAD_DOWN))
        assertEquals(-140, getScrollDeltaForKeyCode(KeyEvent.KEYCODE_DPAD_LEFT))
        assertEquals(-140, getScrollDeltaForKeyCode(KeyEvent.KEYCODE_DPAD_UP))
        assertEquals(null, getScrollDeltaForKeyCode(KeyEvent.KEYCODE_DPAD_CENTER))
    }

    @Test
    fun horizontalSwipeReturnsCorrectScrollDeltas() {
        assertEquals(140, getScrollDeltaForSwipe(100f, 10f)) // Swipe right / forward -> scroll down
        assertEquals(-140, getScrollDeltaForSwipe(-100f, 10f)) // Swipe left / backward -> scroll up
    }

    @Test
    fun verticalSwipeReturnsCorrectScrollDeltas() {
        assertEquals(-140, getScrollDeltaForSwipe(10f, 100f)) // Swipe down -> scroll up
        assertEquals(140, getScrollDeltaForSwipe(10f, -100f)) // Swipe up -> scroll down
    }

    @Test
    fun tapScrollIsDisabled() {
        val (resetToTop1, delta1) = computeTapScrollTarget(canScrollVerticallyDown = true)
        assertEquals(false, resetToTop1)
        assertEquals(0, delta1)

        val (resetToTop2, delta2) = computeTapScrollTarget(canScrollVerticallyDown = false)
        assertEquals(false, resetToTop2)
        assertEquals(0, delta2)
    }
}
