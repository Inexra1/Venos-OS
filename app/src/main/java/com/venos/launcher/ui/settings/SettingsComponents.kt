package com.venos.launcher.ui.settings

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.venos.launcher.domain.model.AccentColor
import com.venos.launcher.domain.model.AppSortOption
import com.venos.launcher.domain.model.BackgroundAtmosphere
import com.venos.launcher.domain.model.ClockSizeOption
import com.venos.launcher.domain.model.ClockStyleOption
import com.venos.launcher.domain.model.ClockTimeFormatOption
import com.venos.launcher.domain.model.DateFormatOption
import com.venos.launcher.domain.model.FavoritesLayoutOption
import com.venos.launcher.domain.model.FontStyleOption
import com.venos.launcher.domain.model.HomeTopPaddingOption
import com.venos.launcher.domain.model.IconShapeOption
import com.venos.launcher.domain.model.IndexRailSizeOption
import com.venos.launcher.domain.model.IndexSideOption
import com.venos.launcher.domain.model.LauncherPreferences
import com.venos.launcher.domain.model.ListAlignmentOption
import com.venos.launcher.domain.model.ListSpacingOption
import com.venos.launcher.domain.model.SearchBarPosition
import com.venos.launcher.domain.model.SideMarginOption
import com.venos.launcher.domain.model.SurfaceCornerStyle
import com.venos.launcher.domain.model.TextCaseOption
import com.venos.launcher.domain.model.ThemeMode
import com.venos.launcher.ui.components.VenosClockDisplay
import com.venos.launcher.ui.components.listAlignmentToHorizontal
import com.venos.launcher.ui.components.shapeForIcon
import com.venos.launcher.util.TimeFormatUtils
import java.time.LocalDateTime
import java.util.Locale
import kotlinx.coroutines.delay

data class LookPreset(
  val id: String,
  val title: String,
  val subtitle: String,
  val apply: (LauncherPreferences) -> LauncherPreferences,
)

val VenosLookPresets = listOf(
  LookPreset(
    id = "zen_minimal",
    title = "Zen Minimal",
    subtitle = "Warm Sage · Aurora",
    apply = { p ->
      p.copy(
        themeMode = ThemeMode.SYSTEM,
        accentColor = AccentColor.SAGE,
        fontStyle = FontStyleOption.VENOS,
        cornerStyle = SurfaceCornerStyle.SOFT,
        backgroundAtmosphere = BackgroundAtmosphere.AURORA,
        clockStyle = ClockStyleOption.MINIMAL,
        clockSize = ClockSizeOption.MEDIUM,
        showSurfaceCards = false,
        showRowDividers = false,
        monochromeIcons = false,
        showAppIcons = true,
      )
    },
  ),
  LookPreset(
    id = "midnight_oled",
    title = "Midnight OLED",
    subtitle = "AMOLED · Monochrome",
    apply = { p ->
      p.copy(
        themeMode = ThemeMode.AMOLED,
        accentColor = AccentColor.COBALT,
        fontStyle = FontStyleOption.GEOMETRIC,
        cornerStyle = SurfaceCornerStyle.PILLOW,
        backgroundAtmosphere = BackgroundAtmosphere.VIGNETTE,
        clockStyle = ClockStyleOption.BOLD,
        clockSize = ClockSizeOption.LARGE,
        showSurfaceCards = true,
        showRowDividers = false,
        monochromeIcons = true,
        showAppIcons = true,
      )
    },
  ),
  LookPreset(
    id = "terminal_mono",
    title = "Terminal Mono",
    subtitle = "24h · Text-first",
    apply = { p ->
      p.copy(
        themeMode = ThemeMode.DARK,
        accentColor = AccentColor.AMBER,
        fontStyle = FontStyleOption.MONO,
        cornerStyle = SurfaceCornerStyle.SHARP,
        backgroundAtmosphere = BackgroundAtmosphere.SOLID,
        clockStyle = ClockStyleOption.COMPACT,
        clockTimeFormat = ClockTimeFormatOption.H24,
        showSurfaceCards = false,
        showRowDividers = true,
        showAppIcons = false,
        textCase = TextCaseOption.LOWERCASE,
      )
    },
  ),
  LookPreset(
    id = "swiss_editorial",
    title = "Swiss Editorial",
    subtitle = "Crisp · Words clock",
    apply = { p ->
      p.copy(
        themeMode = ThemeMode.LIGHT,
        accentColor = AccentColor.CORAL,
        fontStyle = FontStyleOption.VENOS,
        cornerStyle = SurfaceCornerStyle.SHARP,
        backgroundAtmosphere = BackgroundAtmosphere.SOLID,
        clockStyle = ClockStyleOption.WORDS,
        clockSize = ClockSizeOption.MEDIUM,
        dateFormat = DateFormatOption.COMPACT,
        listSpacing = ListSpacingOption.AIRY,
        homeTopPadding = HomeTopPaddingOption.RELAXED,
        showSurfaceCards = false,
        showRowDividers = true,
        iconShape = IconShapeOption.SHARP,
        showAppIcons = true,
        monochromeIcons = false,
      )
    },
  ),
  LookPreset(
    id = "paper_journal",
    title = "Warm Paper",
    subtitle = "Sepia · Marigold · Fuzzy",
    apply = { p ->
      p.copy(
        themeMode = ThemeMode.SEPIA,
        accentColor = AccentColor.GOLD,
        fontStyle = FontStyleOption.VENOS,
        cornerStyle = SurfaceCornerStyle.SOFT,
        backgroundAtmosphere = BackgroundAtmosphere.AURORA,
        clockStyle = ClockStyleOption.FUZZY,
        clockSize = ClockSizeOption.MEDIUM,
        dateFormat = DateFormatOption.DAY_MONTH_YEAR,
        showSurfaceCards = true,
        showRowDividers = false,
        monochromeIcons = false,
        showAppIcons = true,
      )
    },
  ),
  LookPreset(
    id = "nordic_navy",
    title = "Nordic Navy",
    subtitle = "Midnight · Ocean Teal",
    apply = { p ->
      p.copy(
        themeMode = ThemeMode.MIDNIGHT,
        accentColor = AccentColor.TEAL,
        fontStyle = FontStyleOption.GEOMETRIC,
        cornerStyle = SurfaceCornerStyle.SOFT,
        backgroundAtmosphere = BackgroundAtmosphere.AURORA,
        clockStyle = ClockStyleOption.SPLIT,
        clockSize = ClockSizeOption.LARGE,
        showSurfaceCards = false,
        showRowDividers = false,
        monochromeIcons = false,
        showAppIcons = true,
      )
    },
  ),
  LookPreset(
    id = "botanical_dark",
    title = "Botanical Moss",
    subtitle = "Forest · Emerald · Framed",
    apply = { p ->
      p.copy(
        themeMode = ThemeMode.FOREST,
        accentColor = AccentColor.EMERALD,
        fontStyle = FontStyleOption.VENOS,
        cornerStyle = SurfaceCornerStyle.PILLOW,
        backgroundAtmosphere = BackgroundAtmosphere.VIGNETTE,
        clockStyle = ClockStyleOption.FRAMED,
        clockSize = ClockSizeOption.MEDIUM,
        showSurfaceCards = true,
        showRowDividers = false,
        monochromeIcons = false,
        showAppIcons = true,
      )
    },
  ),
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LookPresetsCard(
  onApplyPreset: (LookPreset) -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = MaterialTheme.shapes.medium,
    color = MaterialTheme.colorScheme.surface,
    modifier = modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Outlined.AutoAwesome,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(18.dp),
        )
        Text("Quick look presets", style = MaterialTheme.typography.titleMedium)
      }
      Text(
        text = "Apply a curated aesthetic in one tap, then fine-tune any control below.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        VenosLookPresets.forEach { preset ->
          OutlinedButton(
            onClick = { onApplyPreset(preset) },
            shape = MaterialTheme.shapes.small,
            modifier = Modifier.testTag("settings_preset_${preset.id}"),
          ) {
            Column(horizontalAlignment = Alignment.Start) {
              Text(preset.title, style = MaterialTheme.typography.labelLarge)
              Text(
                text = preset.subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun LiveHomePreviewCard(
  preferences: LauncherPreferences,
  modifier: Modifier = Modifier,
  activeHint: String? = null,
  previewNow: LocalDateTime? = null,
) {
  val context = LocalContext.current
  var liveNow by remember { mutableStateOf(previewNow ?: LocalDateTime.now()) }
  LaunchedEffect(previewNow, preferences.showClockSeconds) {
    if (previewNow != null) {
      liveNow = previewNow
    } else {
      while (true) {
        liveNow = LocalDateTime.now()
        val delayMs = if (preferences.showClockSeconds) {
          1_000L - (System.currentTimeMillis() % 1_000L)
        } else {
          60_000L - (System.currentTimeMillis() % 60_000L)
        }
        delay(delayMs.coerceAtLeast(250L))
      }
    }
  }

  val now = previewNow ?: liveNow
  val is24 = TimeFormatUtils.resolveIs24Hour(context, preferences.clockTimeFormat)
  val formattedClock = TimeFormatUtils.formatClock(
    context = context,
    now = now,
    showSeconds = preferences.showClockSeconds,
    timeFormat = preferences.clockTimeFormat,
  )
  val align = listAlignmentToHorizontal(preferences.listAlignment)
  val primaryTint = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
  val surfaceBg = MaterialTheme.colorScheme.surface
  val previewSidePad = when (preferences.sideMargin) {
    SideMarginOption.NARROW -> 10.dp
    SideMarginOption.STANDARD -> 14.dp
    SideMarginOption.WIDE -> 20.dp
  }
  val previewTopPad = when (preferences.homeTopPadding) {
    HomeTopPaddingOption.COMPACT -> 4.dp
    HomeTopPaddingOption.BALANCED -> 7.dp
    HomeTopPaddingOption.RELAXED -> 11.dp
    HomeTopPaddingOption.THUMB_REACH -> 15.dp
  }
  val rowVertPad = when (preferences.listSpacing) {
    ListSpacingOption.TIGHT -> 2.dp
    ListSpacingOption.BALANCED -> 4.dp
    ListSpacingOption.AIRY -> 6.dp
  }

  Surface(
    shape = MaterialTheme.shapes.medium,
    color = surfaceBg,
    tonalElevation = 1.dp,
    modifier = modifier
      .fillMaxWidth()
      .then(if (preferences.reducedMotion) Modifier else Modifier.animateContentSize())
      .testTag("settings_live_preview"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .background(
          brush = when (preferences.backgroundAtmosphere) {
            BackgroundAtmosphere.SOLID -> Brush.verticalGradient(listOf(surfaceBg, surfaceBg))
            BackgroundAtmosphere.AURORA -> Brush.radialGradient(listOf(primaryTint, surfaceBg))
            BackgroundAtmosphere.VIGNETTE -> Brush.verticalGradient(listOf(primaryTint, surfaceBg))
          }
        )
        .padding(start = previewSidePad, end = previewSidePad, top = 10.dp, bottom = 10.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          modifier = Modifier.weight(1f),
        ) {
          Text(
            text = "LIVE PREVIEW",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
          )
          if (!activeHint.isNullOrBlank()) {
            Surface(
              shape = MaterialTheme.shapes.small,
              color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
              modifier = Modifier.testTag("settings_live_preview_badge"),
            ) {
              Text(
                text = activeHint,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
              )
            }
          }
        }
        if (preferences.searchBarPosition == SearchBarPosition.COMPACT) {
          Icon(
            imageVector = Icons.Outlined.Search,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(14.dp),
          )
        }
      }

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(top = previewTopPad),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (preferences.showAlphabetIndex && preferences.alphabetIndexSide == IndexSideOption.LEFT) {
          MiniAlphabetRailPreview(
            railSize = preferences.alphabetRailSize,
            popOut = preferences.alphabetPopOut,
            side = IndexSideOption.LEFT,
          )
        }

        Column(
          modifier = Modifier.weight(1.08f),
          horizontalAlignment = align,
          verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          if (preferences.showGreeting) {
            Text(
              text = preferences.greetingText.trim().ifBlank { TimeFormatUtils.defaultGreeting(now) },
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.primary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          if (preferences.showClock) {
            VenosClockDisplay(
              now = now,
              formattedClock = formattedClock,
              is24Hour = is24,
              preferences = preferences,
              horizontalAlign = align,
              previewScale = 0.54f,
              modifier = Modifier.testTag("settings_preview_clock"),
            )
          }
          if (preferences.showDate) {
            Text(
              text = TimeFormatUtils.formatDate(now, preferences.dateFormat),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.testTag("settings_preview_date"),
            )
          }
          if (preferences.searchBarPosition == SearchBarPosition.TOP) {
            Spacer(modifier = Modifier.height(2.dp))
            MiniSearchPillPreview()
          }
        }

        Column(
          modifier = Modifier.weight(0.92f),
          horizontalAlignment = align,
          verticalArrangement = Arrangement.spacedBy(rowVertPad),
        ) {
          if (preferences.showFavoritesSection) {
            if (preferences.favoritesLayout == FavoritesLayoutOption.CHIPS) {
              Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                listOf("Mail", "Notes").forEach { fav ->
                  Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                  ) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(2.dp),
                      modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    ) {
                      Icon(
                        imageVector = Icons.Outlined.StarOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(10.dp),
                      )
                      Text(
                        text = formatPreviewLabel(fav, preferences.textCase),
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                      )
                    }
                  }
                }
              }
            } else {
              PreviewAppRow(
                name = "Mail",
                preferences = preferences,
                showStar = true,
                verticalPadDp = rowVertPad,
              )
            }
          }

          if (preferences.showRecentApps) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(
                imageVector = Icons.Outlined.History,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(11.dp),
              )
              Text(
                text = "Recent (${preferences.maxRecentApps})",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
              )
            }
          }

          if (preferences.showLetterHeadings) {
            val headingText = if (preferences.showSectionCounts) "C · 2" else "C"
            Text(
              text = if (preferences.stickySectionHeaders) "$headingText ▾" else headingText,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.primary,
            )
          }

          val sampleNames = if (preferences.appSortOption == AppSortOption.RECENT_FIRST) {
            listOf("Messages", "Calendar")
          } else {
            listOf("Calendar", "Messages")
          }
          sampleNames.forEachIndexed { idx, rawName ->
            PreviewAppRow(
              name = rawName,
              preferences = preferences,
              showStar = false,
              verticalPadDp = rowVertPad,
            )
            if (!preferences.showSurfaceCards && preferences.showRowDividers && idx == 0) {
              HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            }
          }
        }

        if (preferences.showAlphabetIndex && preferences.alphabetIndexSide == IndexSideOption.RIGHT) {
          MiniAlphabetRailPreview(
            railSize = preferences.alphabetRailSize,
            popOut = preferences.alphabetPopOut,
            side = IndexSideOption.RIGHT,
          )
        }
      }

      if (preferences.searchBarPosition == SearchBarPosition.BOTTOM) {
        MiniSearchPillPreview(modifier = Modifier.padding(top = 2.dp))
      }
    }
  }
}

@Composable
private fun MiniSearchPillPreview(modifier: Modifier = Modifier) {
  Surface(
    shape = MaterialTheme.shapes.large,
    color = MaterialTheme.colorScheme.background.copy(alpha = 0.72f),
    modifier = modifier.fillMaxWidth(),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
      Icon(
        imageVector = Icons.Outlined.Search,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(12.dp),
      )
      Text(
        text = "Search apps",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
      )
    }
  }
}

@Composable
private fun PreviewAppRow(
  name: String,
  preferences: LauncherPreferences,
  showStar: Boolean,
  verticalPadDp: androidx.compose.ui.unit.Dp,
) {
  val display = formatPreviewLabel(name, preferences.textCase)
  val iconDp = (preferences.iconSizeDp * 0.46f).coerceIn(14f, 24f).dp
  val rowBody = @Composable {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 6.dp, vertical = verticalPadDp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = when (preferences.listAlignment) {
        ListAlignmentOption.START -> Arrangement.Start
        ListAlignmentOption.CENTER -> Arrangement.Center
        ListAlignmentOption.END -> Arrangement.End
      },
    ) {
      if (preferences.showAppIcons) {
        Box(
          contentAlignment = Alignment.Center,
          modifier = Modifier
            .padding(end = 6.dp)
            .size(iconDp)
            .clip(shapeForIcon(preferences.iconShape, iconDp))
            .background(
              if (preferences.monochromeIcons) MaterialTheme.colorScheme.surfaceVariant
              else MaterialTheme.colorScheme.primaryContainer
            ),
        ) {
          Icon(
            imageVector = if (showStar) Icons.Outlined.StarOutline else Icons.Outlined.Widgets,
            contentDescription = null,
            tint = if (preferences.monochromeIcons) MaterialTheme.colorScheme.onSurfaceVariant
            else MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.size(iconDp * 0.58f),
          )
        }
      }
      Text(
        text = display,
        style = MaterialTheme.typography.bodyMedium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
  if (preferences.showSurfaceCards) {
    Surface(
      shape = MaterialTheme.shapes.small,
      color = MaterialTheme.colorScheme.background.copy(alpha = 0.65f),
      modifier = Modifier.fillMaxWidth(),
    ) {
      rowBody()
    }
  } else {
    rowBody()
  }
}

@Composable
private fun MiniAlphabetRailPreview(
  railSize: IndexRailSizeOption,
  popOut: Boolean,
  side: IndexSideOption,
) {
  val fontSp = when (railSize) {
    IndexRailSizeOption.COMPACT -> 8.sp
    IndexRailSizeOption.STANDARD -> 9.sp
    IndexRailSizeOption.COMFORTABLE -> 10.sp
  }
  val railWidth = when (railSize) {
    IndexRailSizeOption.COMPACT -> 14.dp
    IndexRailSizeOption.STANDARD -> 18.dp
    IndexRailSizeOption.COMFORTABLE -> 22.dp
  }
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(2.dp),
  ) {
    if (popOut && side == IndexSideOption.RIGHT) {
      Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
          .size(16.dp)
          .clip(CircleShape)
          .background(MaterialTheme.colorScheme.primary),
      ) {
        Text(
          text = "M",
          fontSize = 8.sp,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onPrimary,
        )
      }
    }
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(1.dp),
      modifier = Modifier.width(railWidth),
    ) {
      listOf("★", "A", "C", "M", "Z").forEach { letter ->
        Text(
          text = letter,
          fontSize = fontSp,
          lineHeight = fontSp,
          fontWeight = if (letter == "M") FontWeight.Bold else FontWeight.Medium,
          color = if (letter == "M") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
    if (popOut && side == IndexSideOption.LEFT) {
      Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
          .size(16.dp)
          .clip(CircleShape)
          .background(MaterialTheme.colorScheme.primary),
      ) {
        Text(
          text = "M",
          fontSize = 8.sp,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onPrimary,
        )
      }
    }
  }
}

private fun formatPreviewLabel(label: String, textCase: TextCaseOption): String = when (textCase) {
  TextCaseOption.NORMAL -> label
  TextCaseOption.LOWERCASE -> label.lowercase(Locale.getDefault())
  TextCaseOption.UPPERCASE -> label.uppercase(Locale.getDefault())
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun <T : Enum<T>> ChipSelectorGroup(
  title: String,
  options: List<T>,
  selected: T,
  labelOf: (T) -> String,
  onSelect: (T) -> Unit,
  tagPrefix: String? = null,
) {
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Text(title, style = MaterialTheme.typography.labelLarge)
    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      options.forEach { option ->
        FilterChip(
          selected = selected == option,
          onClick = { onSelect(option) },
          label = { Text(labelOf(option)) },
          modifier = if (tagPrefix != null) {
            Modifier.testTag("${tagPrefix}_${option.name.lowercase()}")
          } else {
            Modifier
          },
        )
      }
    }
  }
}

@Composable
fun SectionTitle(text: String) {
  Text(
    text = text,
    style = MaterialTheme.typography.labelLarge,
    color = MaterialTheme.colorScheme.primary,
    modifier = Modifier
      .padding(top = 8.dp, start = 4.dp)
      .semantics { heading() },
  )
}

@Composable
fun SettingsSwitchRow(
  title: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  subtitle: String? = null,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier
      .fillMaxWidth()
      .clickable { onCheckedChange(!checked) }
      .padding(vertical = 4.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(
      modifier = Modifier
        .weight(1f)
        .padding(end = 12.dp),
    ) {
      Text(
        text = title,
        style = MaterialTheme.typography.bodyLarge,
      )
      if (subtitle != null) {
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
    Switch(checked = checked, onCheckedChange = onCheckedChange)
  }
}

@Composable
fun SettingsActionCard(
  icon: ImageVector,
  title: String,
  subtitle: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = MaterialTheme.shapes.medium,
    color = MaterialTheme.colorScheme.surface,
    modifier = modifier
      .fillMaxWidth()
      .clickable(onClick = onClick),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
      )
      Column(modifier = Modifier.weight(1f)) {
        Text(text = title, style = MaterialTheme.typography.titleMedium)
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Icon(
        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}
