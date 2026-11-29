package com.agoria.app.ui.office

import com.agoria.app.ui.office.officeTintAt
import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Test

/** Pure JVM tests for [officeTintAt] (extracted from [officeTint]). */
class OfficeTintTest {

    @Test
    fun midnightIsNight() {
        assertEquals(Color(0x8C0B1030), officeTintAt(0))
    }

    @Test
    fun fiveAmIsNight() {
        assertEquals(Color(0x8C0B1030), officeTintAt(5 * 60))
    }

    @Test
    fun sevenAmIsDawn() {
        assertEquals(Color(0x1AFFB27A), officeTintAt(7 * 60))
    }

    @Test
    fun eightAmIsClear() {
        assertEquals(Color(0x00FFFFFF), officeTintAt(8 * 60))
    }

    @Test
    fun fivePmIsClear() {
        assertEquals(Color(0x00FFFFFF), officeTintAt(17 * 60))
    }

    @Test
    fun sixThirtyPmIsDusk() {
        assertEquals(Color(0x2EFF9A3C), officeTintAt(18 * 60 + 30))
    }

    @Test
    fun eightPmIsNight() {
        assertEquals(Color(0x661B1B4B), officeTintAt(20 * 60))
    }

    @Test
    fun tenPmIsNight() {
        assertEquals(Color(0x8C0B1030), officeTintAt(22 * 60))
    }

    @Test
    fun endOfDayIsNight() {
        assertEquals(Color(0x8C0B1030), officeTintAt(24 * 60))
    }

    @Test
    fun betweenKeyframesInterpolates() {
        // 7:30am is halfway between 7am (0x1AFFB27A) and 8am (0x00FFFFFF).
        // Just verify it differs from both endpoints (interpolation happened).
        val c = officeTintAt(7 * 60 + 30)
        assertEquals(false, c == Color(0x1AFFB27A))
        assertEquals(false, c == Color(0x00FFFFFF))
    }
}
