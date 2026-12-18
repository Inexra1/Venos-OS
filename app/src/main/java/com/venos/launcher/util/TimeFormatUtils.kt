package com.venos.launcher.util

import android.content.Context
import android.text.format.DateFormat
import com.venos.launcher.domain.model.ClockTimeFormatOption
import com.venos.launcher.domain.model.DateFormatOption
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.temporal.WeekFields
import java.util.Locale

object TimeFormatUtils {

  fun formatClock(
    context: Context,
    now: LocalDateTime,
    showSeconds: Boolean,
    timeFormat: ClockTimeFormatOption = ClockTimeFormatOption.SYSTEM,
  ): String = formatClock(
    now = now,
    isSystem24Hour = DateFormat.is24HourFormat(context),
    showSeconds = showSeconds,
    timeFormat = timeFormat,
  )

  fun formatClock(
    now: LocalDateTime,
    isSystem24Hour: Boolean,
    showSeconds: Boolean,
    timeFormat: ClockTimeFormatOption = ClockTimeFormatOption.SYSTEM,
  ): String {
    val locale = Locale.getDefault()
    return when (timeFormat) {
      ClockTimeFormatOption.H24_DOT -> {
        val pattern = if (showSeconds) "HH.mm.ss" else "HH.mm"
        now.format(DateTimeFormatter.ofPattern(pattern, locale))
      }
      ClockTimeFormatOption.MILITARY -> {
        val pattern = if (showSeconds) "HHmm:ss" else "HHmm"
        now.format(DateTimeFormatter.ofPattern(pattern, locale))
      }
      ClockTimeFormatOption.H12_PADDED -> {
        val pattern = if (showSeconds) "hh:mm:ss" else "hh:mm"
        now.format(DateTimeFormatter.ofPattern(pattern, locale))
      }
      ClockTimeFormatOption.H12_NO_AMPM -> {
        formatClockDirect(now, is24Hour = false, showSeconds = showSeconds, includeAmPm = false)
      }
      ClockTimeFormatOption.H12_AMPM -> {
        formatClockDirect(now, is24Hour = false, showSeconds = showSeconds, includeAmPm = true)
      }
      ClockTimeFormatOption.H24 -> {
        formatClockDirect(now, is24Hour = true, showSeconds = showSeconds, includeAmPm = false)
      }
      ClockTimeFormatOption.SYSTEM -> {
        formatClockDirect(now, is24Hour = isSystem24Hour, showSeconds = showSeconds, includeAmPm = !isSystem24Hour)
      }
    }
  }

  fun formatClockDirect(
    now: LocalDateTime,
    is24Hour: Boolean,
    showSeconds: Boolean,
    includeAmPm: Boolean,
  ): String {
    val pattern = when {
      is24Hour && showSeconds -> "HH:mm:ss"
      is24Hour -> "HH:mm"
      showSeconds && includeAmPm -> "h:mm:ss a"
      showSeconds -> "h:mm:ss"
      includeAmPm -> "h:mm a"
      else -> "h:mm"
    }
    return now.format(DateTimeFormatter.ofPattern(pattern, Locale.getDefault()))
  }

  fun resolveIs24Hour(context: Context, timeFormat: ClockTimeFormatOption): Boolean =
    when (timeFormat) {
      ClockTimeFormatOption.SYSTEM -> DateFormat.is24HourFormat(context)
      ClockTimeFormatOption.H24,
      ClockTimeFormatOption.H24_DOT,
      ClockTimeFormatOption.MILITARY -> true
      ClockTimeFormatOption.H12_AMPM,
      ClockTimeFormatOption.H12_NO_AMPM,
      ClockTimeFormatOption.H12_PADDED -> false
    }

  fun formatDate(
    now: LocalDateTime,
    dateFormat: DateFormatOption = DateFormatOption.FULL,
  ): String {
    val locale = Locale.getDefault()
    return when (dateFormat) {
      DateFormatOption.FULL -> now.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale))
      DateFormatOption.COMPACT -> now.format(DateTimeFormatter.ofPattern("EEE, MMM d", locale))
      DateFormatOption.DAY_MONTH_YEAR -> now.format(DateTimeFormatter.ofPattern("d MMM yyyy", locale))
      DateFormatOption.WEEKDAY_ONLY -> now.format(DateTimeFormatter.ofPattern("EEEE", locale))
      DateFormatOption.WEEK_NUMBER -> {
        val week = now.get(WeekFields.of(locale).weekOfWeekBasedYear())
        val short = now.format(DateTimeFormatter.ofPattern("MMM d", locale))
        "W$week · $short"
      }
      DateFormatOption.NUMERIC -> now.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.SHORT).withLocale(locale))
      DateFormatOption.ISO -> now.format(DateTimeFormatter.ISO_LOCAL_DATE)
    }
  }

  fun formatTimeInWords(now: LocalDateTime, is24Hour: Boolean = false): String {
    val hourNum = if (is24Hour) now.hour else {
      val h = now.hour % 12
      if (h == 0) 12 else h
    }
    val hourWord = numberToWord(hourNum, capitalize = true)
    val minute = now.minute
    return when {
      minute == 0 -> "$hourWord o'clock"
      minute < 10 -> "$hourWord oh ${numberToWord(minute, capitalize = false)}"
      else -> "$hourWord ${numberToWord(minute, capitalize = false)}"
    }
  }

  fun formatFuzzyTime(now: LocalDateTime): String {
    val roundedMinute = ((now.minute + 2) / 5) * 5
    val carryHour = if (roundedMinute >= 60) 1 else 0
    val displayMinute = roundedMinute % 60
    val targetHour24 = (now.hour + carryHour) % 24
    val nextHour24 = (now.hour + 1) % 24

    fun hourName(h24: Int): String {
      return when (h24) {
        0 -> "midnight"
        12 -> "noon"
        else -> {
          val h12 = if (h24 % 12 == 0) 12 else h24 % 12
          numberToWord(h12, capitalize = false)
        }
      }
    }

    val phrase = when (displayMinute) {
      0 -> if (targetHour24 == 0 || targetHour24 == 12) hourName(targetHour24) else "${hourName(targetHour24)} o'clock"
      5 -> "five past ${hourName(now.hour)}"
      10 -> "ten past ${hourName(now.hour)}"
      15 -> "quarter past ${hourName(now.hour)}"
      20 -> "twenty past ${hourName(now.hour)}"
      25 -> "twenty-five past ${hourName(now.hour)}"
      30 -> "half past ${hourName(now.hour)}"
      35 -> "twenty-five to ${hourName(nextHour24)}"
      40 -> "twenty to ${hourName(nextHour24)}"
      45 -> "quarter to ${hourName(nextHour24)}"
      50 -> "ten to ${hourName(nextHour24)}"
      else -> "five to ${hourName(nextHour24)}"
    }
    return phrase.replaceFirstChar { it.uppercase() }
  }

  private fun numberToWord(n: Int, capitalize: Boolean): String {
    val ones = arrayOf(
      "zero", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine",
      "ten", "eleven", "twelve", "thirteen", "fourteen", "fifteen", "sixteen", "seventeen",
      "eighteen", "nineteen",
    )
    val tens = arrayOf("", "", "twenty", "thirty", "forty", "fifty")
    val word = when {
      n < 20 -> ones[n]
      n % 10 == 0 -> tens[n / 10]
      else -> "${tens[n / 10]}-${ones[n % 10]}"
    }
    return if (capitalize) word.replaceFirstChar { it.uppercase() } else word
  }

  fun defaultGreeting(now: LocalDateTime): String = when (now.hour) {
    in 5..11 -> "Good morning"
    in 12..16 -> "Good afternoon"
    in 17..21 -> "Good evening"
    else -> "Quiet night"
  }
}
