package com.venos.launcher.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.venos.launcher.domain.model.ClockSizeOption
import com.venos.launcher.domain.model.ClockStyleOption
import com.venos.launcher.domain.model.ClockTimeFormatOption
import com.venos.launcher.domain.model.LauncherPreferences
import com.venos.launcher.domain.model.ListAlignmentOption
import com.venos.launcher.util.TimeFormatUtils
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun VenosClockDisplay(
  now: LocalDateTime,
  formattedClock: String,
  is24Hour: Boolean,
  preferences: LauncherPreferences,
  horizontalAlign: Alignment.Horizontal,
  modifier: Modifier = Modifier,
  previewScale: Float = 1f,
) {
  val sizeScale = when (preferences.clockSize) {
    ClockSizeOption.COMPACT -> 0.78f
    ClockSizeOption.MEDIUM -> 1.0f
    ClockSizeOption.LARGE -> 1.22f
  }
  val clockScaleFactor = sizeScale * previewScale

  val scaledDisplayLarge = MaterialTheme.typography.displayLarge.copy(
    fontSize = MaterialTheme.typography.displayLarge.fontSize * clockScaleFactor,
    lineHeight = MaterialTheme.typography.displayLarge.lineHeight * clockScaleFactor,
  )
  val scaledDisplaySmall = MaterialTheme.typography.displaySmall.copy(
    fontSize = MaterialTheme.typography.displaySmall.fontSize * clockScaleFactor,
    lineHeight = MaterialTheme.typography.displaySmall.lineHeight * clockScaleFactor,
  )
  val scaledWords = MaterialTheme.typography.headlineMedium.copy(
    fontSize = MaterialTheme.typography.headlineMedium.fontSize * clockScaleFactor,
    lineHeight = MaterialTheme.typography.headlineMedium.lineHeight * clockScaleFactor,
  )
  val analogDiameterDp = (
    when (preferences.clockSize) {
      ClockSizeOption.COMPACT -> 82.dp
      ClockSizeOption.MEDIUM -> 104.dp
      ClockSizeOption.LARGE -> 132.dp
    }
    ) * previewScale

  when (preferences.clockStyle) {
    ClockStyleOption.MINIMAL -> {
      Text(
        text = formattedClock,
        style = scaledDisplayLarge,
        color = MaterialTheme.colorScheme.onBackground,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
      )
    }
    ClockStyleOption.BOLD -> {
      Text(
        text = formattedClock,
        style = scaledDisplayLarge,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onBackground,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
      )
    }
    ClockStyleOption.STACKED -> {
      val hourText = now.format(DateTimeFormatter.ofPattern(if (is24Hour) "HH" else "hh", Locale.getDefault()))
      val minText = now.format(DateTimeFormatter.ofPattern(if (preferences.showClockSeconds) "mm:ss" else "mm", Locale.getDefault()))
      Column(
        horizontalAlignment = horizontalAlign,
        modifier = modifier,
      ) {
        Text(
          text = hourText,
          style = scaledDisplayLarge,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
          text = minText,
          style = scaledDisplayLarge,
          color = MaterialTheme.colorScheme.primary,
        )
      }
    }
    ClockStyleOption.SPLIT -> {
      val hourPattern = when {
        preferences.clockTimeFormat == ClockTimeFormatOption.H12_PADDED -> "hh"
        is24Hour -> "HH"
        else -> "h"
      }
      val hourText = now.format(DateTimeFormatter.ofPattern(hourPattern, Locale.getDefault()))
      val sep = when (preferences.clockTimeFormat) {
        ClockTimeFormatOption.H24_DOT -> "."
        ClockTimeFormatOption.MILITARY -> ""
        else -> ":"
      }
      val secSep = if (preferences.clockTimeFormat == ClockTimeFormatOption.H24_DOT) "." else ":"
      val minText = now.format(
        DateTimeFormatter.ofPattern(if (preferences.showClockSeconds) "mm${secSep}ss" else "mm", Locale.getDefault())
      )
      val showAmPm = !is24Hour &&
        preferences.clockTimeFormat != ClockTimeFormatOption.H12_NO_AMPM &&
        preferences.clockTimeFormat != ClockTimeFormatOption.H12_PADDED
      val amPm = if (showAmPm) {
        now.format(DateTimeFormatter.ofPattern("a", Locale.getDefault()))
      } else null
      Row(
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy((2f * previewScale).dp),
        modifier = modifier,
      ) {
        Text(
          text = hourText,
          style = scaledDisplayLarge,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
          text = "$sep$minText",
          style = scaledDisplayLarge,
          fontWeight = FontWeight.Light,
          color = MaterialTheme.colorScheme.primary,
        )
        if (amPm != null) {
          Text(
            text = amPm,
            style = MaterialTheme.typography.labelLarge.copy(
              fontSize = MaterialTheme.typography.labelLarge.fontSize * previewScale.coerceAtLeast(0.75f),
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = (4f * previewScale).dp, bottom = (6f * previewScale).dp),
          )
        }
      }
    }
    ClockStyleOption.FRAMED -> {
      Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
        tonalElevation = 2.dp,
        modifier = modifier.padding(vertical = (2f * previewScale).dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy((12f * previewScale).dp),
          modifier = Modifier.padding(
            horizontal = (16f * previewScale).dp,
            vertical = (10f * previewScale).dp,
          ),
        ) {
          Box(
            modifier = Modifier
              .size(width = (4f * previewScale).coerceAtLeast(2.5f).dp, height = 28.dp * clockScaleFactor)
              .clip(MaterialTheme.shapes.small)
              .background(MaterialTheme.colorScheme.primary),
          )
          Text(
            text = formattedClock,
            style = scaledDisplaySmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
    ClockStyleOption.COMPACT -> {
      Text(
        text = formattedClock,
        style = scaledDisplaySmall,
        color = MaterialTheme.colorScheme.onBackground,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
      )
    }
    ClockStyleOption.ANALOG -> {
      AnalogClockFace(
        now = now,
        showSeconds = preferences.showClockSeconds,
        accessibleLabel = formattedClock,
        diameter = analogDiameterDp,
        modifier = modifier.padding(vertical = (4f * previewScale).dp),
      )
    }
    ClockStyleOption.WORDS -> {
      Text(
        text = TimeFormatUtils.formatTimeInWords(now, is24Hour = is24Hour),
        style = scaledWords,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = modifier,
      )
    }
    ClockStyleOption.FUZZY -> {
      Text(
        text = TimeFormatUtils.formatFuzzyTime(now),
        style = scaledWords,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = modifier,
      )
    }
  }
}

@Composable
fun AnalogClockFace(
  now: LocalDateTime,
  showSeconds: Boolean,
  accessibleLabel: String,
  modifier: Modifier = Modifier,
  diameter: Dp = 104.dp,
) {
  val ringColor = MaterialTheme.colorScheme.outlineVariant
  val tickColor = MaterialTheme.colorScheme.onSurfaceVariant
  val hourColor = MaterialTheme.colorScheme.onBackground
  val minuteColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.85f)
  val accentColor = MaterialTheme.colorScheme.primary

  Canvas(
    modifier = modifier
      .size(diameter)
      .semantics { contentDescription = accessibleLabel },
  ) {
    val radius = size.minDimension / 2f
    val center = Offset(size.width / 2f, size.height / 2f)

    drawCircle(
      color = ringColor,
      radius = radius - 1.5.dp.toPx(),
      center = center,
      style = Stroke(width = 1.5.dp.toPx()),
    )

    for (i in 0 until 12) {
      val angle = Math.toRadians((i * 30 - 90).toDouble())
      val isCardinal = i % 3 == 0
      val inner = radius - if (isCardinal) radius * 0.2f else radius * 0.12f
      val outer = radius - (radius * 0.06f)
      drawLine(
        color = if (isCardinal) hourColor.copy(alpha = 0.7f) else tickColor.copy(alpha = 0.45f),
        start = Offset(
          center.x + (inner * kotlin.math.cos(angle)).toFloat(),
          center.y + (inner * kotlin.math.sin(angle)).toFloat(),
        ),
        end = Offset(
          center.x + (outer * kotlin.math.cos(angle)).toFloat(),
          center.y + (outer * kotlin.math.sin(angle)).toFloat(),
        ),
        strokeWidth = if (isCardinal) 1.8.dp.toPx() else 1.dp.toPx(),
        cap = StrokeCap.Round,
      )
    }

    val hourFraction = (now.hour % 12) + now.minute / 60f
    val minuteFraction = now.minute + now.second / 60f
    val hourAngle = Math.toRadians((hourFraction * 30f - 90f).toDouble())
    val minuteAngle = Math.toRadians((minuteFraction * 6f - 90f).toDouble())

    drawLine(
      color = hourColor,
      start = center,
      end = Offset(
        center.x + (radius * 0.50f * kotlin.math.cos(hourAngle)).toFloat(),
        center.y + (radius * 0.50f * kotlin.math.sin(hourAngle)).toFloat(),
      ),
      strokeWidth = (radius * 0.07f).coerceAtLeast(2.dp.toPx()),
      cap = StrokeCap.Round,
    )

    drawLine(
      color = minuteColor,
      start = center,
      end = Offset(
        center.x + (radius * 0.74f * kotlin.math.cos(minuteAngle)).toFloat(),
        center.y + (radius * 0.74f * kotlin.math.sin(minuteAngle)).toFloat(),
      ),
      strokeWidth = (radius * 0.05f).coerceAtLeast(1.5.dp.toPx()),
      cap = StrokeCap.Round,
    )

    if (showSeconds) {
      val secAngle = Math.toRadians((now.second * 6f - 90f).toDouble())
      drawLine(
        color = accentColor,
        start = center,
        end = Offset(
          center.x + (radius * 0.80f * kotlin.math.cos(secAngle)).toFloat(),
          center.y + (radius * 0.80f * kotlin.math.sin(secAngle)).toFloat(),
        ),
        strokeWidth = 1.2.dp.toPx(),
        cap = StrokeCap.Round,
      )
    }

    drawCircle(
      color = accentColor,
      radius = (radius * 0.07f).coerceAtLeast(2.5.dp.toPx()),
      center = center,
    )
  }
}

fun listAlignmentToHorizontal(alignment: ListAlignmentOption): Alignment.Horizontal = when (alignment) {
  ListAlignmentOption.START -> Alignment.Start
  ListAlignmentOption.CENTER -> Alignment.CenterHorizontally
  ListAlignmentOption.END -> Alignment.End
}
