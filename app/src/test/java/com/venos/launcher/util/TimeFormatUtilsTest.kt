package com.venos.launcher.util

import com.venos.launcher.domain.model.ClockTimeFormatOption
import com.venos.launcher.domain.model.DateFormatOption
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TimeFormatUtilsTest {

  private val sampleAfternoon = LocalDateTime.of(2026, 12, 18, 16, 5, 9)
  private val sampleMidnight = LocalDateTime.of(2026, 12, 18, 0, 0, 0)

  @Test
  fun formatClockDirect_handles24hAnd12hFormats() {
    assertEquals("16:05", TimeFormatUtils.formatClockDirect(sampleAfternoon, is24Hour = true, showSeconds = false, includeAmPm = false))
    assertEquals("16:05:09", TimeFormatUtils.formatClockDirect(sampleAfternoon, is24Hour = true, showSeconds = true, includeAmPm = false))
    assertEquals("4:05", TimeFormatUtils.formatClockDirect(sampleAfternoon, is24Hour = false, showSeconds = false, includeAmPm = false))
    val withAmPm = TimeFormatUtils.formatClockDirect(sampleAfternoon, is24Hour = false, showSeconds = false, includeAmPm = true)
    assertTrue(withAmPm.startsWith("4:05"))
    assertFalse(withAmPm == "4:05")
  }

  @Test
  fun formatClock_handlesCustomTimeFormatOptions() {
    assertEquals("04:05", TimeFormatUtils.formatClock(sampleAfternoon, isSystem24Hour = false, showSeconds = false, timeFormat = ClockTimeFormatOption.H12_PADDED))
    assertEquals("04:05:09", TimeFormatUtils.formatClock(sampleAfternoon, isSystem24Hour = false, showSeconds = true, timeFormat = ClockTimeFormatOption.H12_PADDED))
    assertEquals("16.05", TimeFormatUtils.formatClock(sampleAfternoon, isSystem24Hour = false, showSeconds = false, timeFormat = ClockTimeFormatOption.H24_DOT))
    assertEquals("16.05.09", TimeFormatUtils.formatClock(sampleAfternoon, isSystem24Hour = false, showSeconds = true, timeFormat = ClockTimeFormatOption.H24_DOT))
    assertEquals("1605", TimeFormatUtils.formatClock(sampleAfternoon, isSystem24Hour = false, showSeconds = false, timeFormat = ClockTimeFormatOption.MILITARY))
    assertEquals("1605:09", TimeFormatUtils.formatClock(sampleAfternoon, isSystem24Hour = false, showSeconds = true, timeFormat = ClockTimeFormatOption.MILITARY))
  }

  @Test
  fun formatDate_supportsAllDateFormats() {
    assertEquals("2026-12-18", TimeFormatUtils.formatDate(sampleAfternoon, DateFormatOption.ISO))
    assertTrue(TimeFormatUtils.formatDate(sampleAfternoon, DateFormatOption.COMPACT).isNotBlank())
    assertTrue(TimeFormatUtils.formatDate(sampleAfternoon, DateFormatOption.DAY_MONTH_YEAR).contains("2026"))
    assertTrue(TimeFormatUtils.formatDate(sampleAfternoon, DateFormatOption.WEEKDAY_ONLY).isNotBlank())
    val weekNum = TimeFormatUtils.formatDate(sampleAfternoon, DateFormatOption.WEEK_NUMBER)
    assertTrue(weekNum.startsWith("W") && weekNum.contains("·"))
  }

  @Test
  fun formatTimeInWords_formatsHoursAndMinutesClearly() {
    assertEquals("Four oh five", TimeFormatUtils.formatTimeInWords(sampleAfternoon, is24Hour = false))
    assertEquals("Sixteen oh five", TimeFormatUtils.formatTimeInWords(sampleAfternoon, is24Hour = true))
    assertEquals("Twelve o'clock", TimeFormatUtils.formatTimeInWords(sampleMidnight, is24Hour = false))
  }

  @Test
  fun formatFuzzyTime_roundsToNearestFiveMinutes() {
    assertEquals("Five past four", TimeFormatUtils.formatFuzzyTime(sampleAfternoon))
    assertEquals("Midnight", TimeFormatUtils.formatFuzzyTime(sampleMidnight))
    assertEquals("Noon", TimeFormatUtils.formatFuzzyTime(LocalDateTime.of(2026, 12, 18, 12, 1, 0)))
    assertEquals("Quarter past nine", TimeFormatUtils.formatFuzzyTime(LocalDateTime.of(2026, 12, 18, 9, 14, 0)))
    assertEquals("Half past nine", TimeFormatUtils.formatFuzzyTime(LocalDateTime.of(2026, 12, 18, 9, 31, 0)))
    assertEquals("Quarter to ten", TimeFormatUtils.formatFuzzyTime(LocalDateTime.of(2026, 12, 18, 9, 46, 0)))
    assertEquals("Five o'clock", TimeFormatUtils.formatFuzzyTime(LocalDateTime.of(2026, 12, 18, 16, 59, 0)))
  }
}
