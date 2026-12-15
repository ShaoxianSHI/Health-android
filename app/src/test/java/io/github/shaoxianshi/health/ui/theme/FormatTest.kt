package io.github.shaoxianshi.health.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Test

class FormatTest {
    @Test
    fun durationFormattingHandlesShortAndLongValues() {
        assertEquals("15:32", formatClockDuration(931.93))
        assertEquals("1:02:05", formatClockDuration(3725.0))
        assertEquals("—", formatClockDuration(null))
        assertEquals("5 小时 49 分", formatMinutes(349))
        assertEquals("8 小时", formatMinutes(480))
        assertEquals("5m", formatMinutesCompact(5))
        assertEquals("5h 49m", formatMinutesCompact(349))
        assertEquals("1 小时 30 分", formatHoursMinutes(5400.0))
    }

    @Test
    fun distanceAndPaceRespectUnitSystem() {
        assertEquals("1.78 公里", formatDistance(1778.0, imperial = false))
        assertEquals("1.10 英里", formatDistance(1778.0, imperial = true))
        assertEquals("5'00\"/km", formatPaceOrSpeed("running", 3.3333, imperial = false))
        assertEquals("14.9 km/h", formatPaceOrSpeed("cycling", 4.148, imperial = false))
        assertEquals("6'26\"/mi", formatPaceOrSpeed("running", 4.1667, imperial = true))
    }

    @Test
    fun labelsCoverGarminEnumsAndFallbacks() {
        assertEquals("良好", sleepScoreLabel(82, "GOOD"))
        assertEquals("一般", sleepScoreLabel(72, "FAIR"))
        assertEquals("偏低", sleepScoreLabel(42, null))
        assertEquals("放松", stressLabel(20))
        assertEquals("适中", stressLabel(38))
        assertEquals("很高", stressLabel(85))
        assertEquals("均衡", hrvStatusLabel("BALANCED"))
        assertEquals("偏低", hrvStatusLabel("LOW"))
        assertEquals("恢复", trainingEffectLabel("RECOVERY"))
        assertEquals("阈值", trainingEffectLabel("THRESHOLD"))
        assertEquals("骑行", activityTypeLabel("cycling"))
        assertEquals(SportGroup.Cycle, sportGroup("mountain_biking"))
    }
}
