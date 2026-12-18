package com.venos.launcher.ui.settings

import android.os.Build
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Label
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.RestorePage
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.venos.launcher.BuildConfig
import com.venos.launcher.R
import com.venos.launcher.domain.model.AccentColor
import com.venos.launcher.domain.model.AppSortOption
import com.venos.launcher.domain.model.BackgroundAtmosphere
import com.venos.launcher.domain.model.ClockSizeOption
import com.venos.launcher.domain.model.ClockStyleOption
import com.venos.launcher.domain.model.ClockTapAction
import com.venos.launcher.domain.model.ClockTimeFormatOption
import com.venos.launcher.domain.model.DateFormatOption
import com.venos.launcher.domain.model.DateTapAction
import com.venos.launcher.domain.model.FavoritesLayoutOption
import com.venos.launcher.domain.model.FontStyleOption
import com.venos.launcher.domain.model.HomeDoubleTapAction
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
import com.venos.launcher.domain.model.TextSizeOption
import com.venos.launcher.domain.model.TextWeightOption
import com.venos.launcher.domain.model.ThemeMode
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
  uiState: SettingsUiState,
  isDefaultLauncher: Boolean,
  snackbarHostState: SnackbarHostState,
  onUpdatePreferences: ((LauncherPreferences) -> LauncherPreferences) -> Unit,
  onRequestDefaultLauncher: () -> Unit,
  onOpenManageFavorites: () -> Unit,
  onOpenManageFolders: () -> Unit,
  onOpenHiddenApps: () -> Unit,
  onOpenCustomLabels: () -> Unit,
  onOpenManageWidgets: () -> Unit,
  onClearRecentLaunches: () -> Unit,
  onExportBackup: () -> Unit,
  onImportBackup: () -> Unit,
  onResetToDefaults: () -> Unit,
  onBack: () -> Unit,
) {
  val prefs = uiState.preferences
  var showResetDialog by remember { mutableStateOf(false) }
  var showGreetingDialog by remember { mutableStateOf(false) }
  var filterQuery by remember { mutableStateOf("") }
  var activePreviewHint by remember { mutableStateOf<String?>(null) }

  fun updateWithPreview(
    hint: String,
    transform: (LauncherPreferences) -> LauncherPreferences,
  ) {
    activePreviewHint = hint
    onUpdatePreferences(transform)
  }

  val q = filterQuery.trim().lowercase().replace('-', ' ')
  fun matches(vararg keywords: String): Boolean =
    q.isEmpty() || keywords.any { it.lowercase().replace('-', ' ').contains(q) }

  val populateList: LazyListScope.() -> Unit = {
    item(key = "settings_filter_bar") {
      OutlinedTextField(
        value = filterQuery,
        onValueChange = { filterQuery = it },
        singleLine = true,
        placeholder = { Text("Filter settings (clock, icons, gestures…)") },
        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
        trailingIcon = {
          if (filterQuery.isNotEmpty()) {
            IconButton(onClick = { filterQuery = "" }) {
              Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.search_clear))
            }
          }
        },
        shape = MaterialTheme.shapes.large,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("settings_filter_input"),
      )
    }

    if (matches("default home launcher")) {
      item(key = "default_home") {
        SettingsActionCard(
          icon = Icons.Outlined.Home,
          title = stringResource(R.string.settings_default_launcher),
          subtitle = if (isDefaultLauncher) stringResource(R.string.onboarding_default_confirmed)
          else stringResource(R.string.onboarding_default_pending),
          onClick = onRequestDefaultLauncher,
          modifier = Modifier.testTag("settings_default_launcher_row"),
        )
      }
    }

    // APPEARANCE
    val showPresets = matches("preset", "look", "style", "zen", "oled", "mono", "swiss", "paper", "navy", "botanical", "moss")
    val showThemeCard = matches("theme", "dark", "light", "amoled", "sepia", "paper", "midnight", "navy", "forest", "dusk", "accent", "color", "teal", "emerald", "gold", "marigold", "crimson", "corner", "roundness", "atmosphere", "glow", "card", "divider")
    val showTypographyCard = matches("font", "typography", "text", "size", "weight", "case", "uppercase", "lowercase", "icon", "shape", "monochrome")
    val showLayoutCard = matches("layout", "spacing", "padding", "margin", "alignment", "search bar", "top", "thumb")
    val showClockDateCard = matches("clock", "analog", "words", "fuzzy", "split", "framed", "time", "format", "12h", "24h", "dot", "military", "seconds", "date", "iso", "weekday", "week", "calendar", "alarm", "greeting")
    val showSectionsCard = matches("favorites", "pills", "alphabet", "index", "rail", "pop", "letter", "heading", "sticky", "count")

    if (showPresets || showThemeCard || showTypographyCard || showLayoutCard || showClockDateCard || showSectionsCard) {
      item(key = "sec_appearance") {
        SectionTitle(stringResource(R.string.settings_section_appearance))
      }
    }

    if (showPresets) {
      item(key = "look_presets") {
        LookPresetsCard(
          onApplyPreset = { preset ->
            updateWithPreview("Preset: ${preset.title}", preset.apply)
          },
        )
      }
    }

        if (showThemeCard) {
          item(key = "theme_card") {
            Surface(
              shape = MaterialTheme.shapes.medium,
              color = MaterialTheme.colorScheme.surface,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
              ) {
                ChipSelectorGroup(
                  title = stringResource(R.string.settings_theme),
                  options = ThemeMode.entries,
                  selected = prefs.themeMode,
                  labelOf = { it.label },
                  onSelect = { mode -> updateWithPreview("Theme: ${mode.label}") { it.copy(themeMode = mode) } },
                  tagPrefix = "settings_theme",
                )

                ChipSelectorGroup(
                  title = stringResource(R.string.settings_accent),
                  options = AccentColor.entries.filter {
                    it != AccentColor.DYNAMIC || Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                  },
                  selected = prefs.accentColor,
                  labelOf = { it.label },
                  onSelect = { accent -> updateWithPreview("Accent: ${accent.label}") { it.copy(accentColor = accent) } },
                )

                ChipSelectorGroup(
                  title = "Corner roundness",
                  options = SurfaceCornerStyle.entries,
                  selected = prefs.cornerStyle,
                  labelOf = { it.label },
                  onSelect = { style -> updateWithPreview("Corners: ${style.label}") { it.copy(cornerStyle = style) } },
                  tagPrefix = "settings_corner_style",
                )

                ChipSelectorGroup(
                  title = "Background atmosphere",
                  options = BackgroundAtmosphere.entries,
                  selected = prefs.backgroundAtmosphere,
                  labelOf = { it.label },
                  onSelect = { atm -> updateWithPreview("Atmosphere: ${atm.label}") { it.copy(backgroundAtmosphere = atm) } },
                )

                SettingsSwitchRow(
                  title = "Soft cards behind app rows",
                  checked = prefs.showSurfaceCards,
                  onCheckedChange = { v -> updateWithPreview(if (v) "Row cards: On" else "Row cards: Off") { it.copy(showSurfaceCards = v) } },
                )

                if (!prefs.showSurfaceCards) {
                  SettingsSwitchRow(
                    title = "Subtle dividers between app rows",
                    checked = prefs.showRowDividers,
                    onCheckedChange = { v -> updateWithPreview(if (v) "Dividers: On" else "Dividers: Off") { it.copy(showRowDividers = v) } },
                  )
                }
              }
            }
          }
        }

        if (showTypographyCard) {
          item(key = "typography_icons_card") {
            Surface(
              shape = MaterialTheme.shapes.medium,
              color = MaterialTheme.colorScheme.surface,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
              ) {
                ChipSelectorGroup(
                  title = "Font family",
                  options = FontStyleOption.entries,
                  selected = prefs.fontStyle,
                  labelOf = { it.label },
                  onSelect = { font -> updateWithPreview("Font: ${font.label}") { it.copy(fontStyle = font) } },
                  tagPrefix = "settings_font",
                )

                ChipSelectorGroup(
                  title = stringResource(R.string.settings_text_size),
                  options = TextSizeOption.entries,
                  selected = prefs.textSize,
                  labelOf = { it.label },
                  onSelect = { size -> updateWithPreview("Text size: ${size.label}") { it.copy(textSize = size) } },
                )

                ChipSelectorGroup(
                  title = stringResource(R.string.settings_text_weight),
                  options = TextWeightOption.entries,
                  selected = prefs.textWeight,
                  labelOf = { it.label },
                  onSelect = { weight -> updateWithPreview("Text weight: ${weight.label}") { it.copy(textWeight = weight) } },
                )

                ChipSelectorGroup(
                  title = "App name casing",
                  options = TextCaseOption.entries,
                  selected = prefs.textCase,
                  labelOf = { it.label },
                  onSelect = { c -> updateWithPreview("Case: ${c.label}") { it.copy(textCase = c) } },
                )

                HorizontalDivider()

                SettingsSwitchRow(
                  title = stringResource(R.string.settings_show_icons),
                  checked = prefs.showAppIcons,
                  onCheckedChange = { v -> updateWithPreview(if (v) "Icons: Shown" else "Icons: Hidden") { it.copy(showAppIcons = v) } },
                )

                if (prefs.showAppIcons) {
                  Column {
                    Text(
                      text = "${stringResource(R.string.settings_icon_size)}: ${prefs.iconSizeDp} dp",
                      style = MaterialTheme.typography.bodyMedium,
                    )
                    Slider(
                      value = prefs.iconSizeDp.toFloat(),
                      onValueChange = { v ->
                        val dp = v.roundToInt().coerceIn(24, 52)
                        updateWithPreview("Icon size: $dp dp") { it.copy(iconSizeDp = dp) }
                      },
                      valueRange = 24f..52f,
                    )
                  }

                  ChipSelectorGroup(
                    title = "Icon shape",
                    options = IconShapeOption.entries,
                    selected = prefs.iconShape,
                    labelOf = { it.label },
                    onSelect = { shape -> updateWithPreview("Icon shape: ${shape.label}") { it.copy(iconShape = shape) } },
                  )

                  SettingsSwitchRow(
                    title = "Monochrome app icons",
                    checked = prefs.monochromeIcons,
                    onCheckedChange = { v -> updateWithPreview(if (v) "Monochrome icons: On" else "Monochrome icons: Off") { it.copy(monochromeIcons = v) } },
                  )
                }
              }
            }
          }
        }

        if (showLayoutCard) {
          item(key = "home_layout_card") {
            Surface(
              shape = MaterialTheme.shapes.medium,
              color = MaterialTheme.colorScheme.surface,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
              ) {
                ChipSelectorGroup(
                  title = "Top breathing space",
                  options = HomeTopPaddingOption.entries,
                  selected = prefs.homeTopPadding,
                  labelOf = { it.label },
                  onSelect = { pad -> updateWithPreview("Top space: ${pad.label}") { it.copy(homeTopPadding = pad) } },
                  tagPrefix = "settings_top_padding",
                )

                ChipSelectorGroup(
                  title = "Side margins",
                  options = SideMarginOption.entries,
                  selected = prefs.sideMargin,
                  labelOf = { it.label },
                  onSelect = { margin -> updateWithPreview("Margins: ${margin.label}") { it.copy(sideMargin = margin) } },
                )

                ChipSelectorGroup(
                  title = stringResource(R.string.settings_list_spacing),
                  options = ListSpacingOption.entries,
                  selected = prefs.listSpacing,
                  labelOf = { it.label },
                  onSelect = { spacing -> updateWithPreview("Spacing: ${spacing.label}") { it.copy(listSpacing = spacing) } },
                )

                ChipSelectorGroup(
                  title = stringResource(R.string.settings_list_alignment),
                  options = ListAlignmentOption.entries,
                  selected = prefs.listAlignment,
                  labelOf = { it.label },
                  onSelect = { align -> updateWithPreview("Alignment: ${align.label}") { it.copy(listAlignment = align) } },
                )

                ChipSelectorGroup(
                  title = "Search bar placement",
                  options = SearchBarPosition.entries,
                  selected = prefs.searchBarPosition,
                  labelOf = { it.label },
                  onSelect = { pos -> updateWithPreview("Search bar: ${pos.label}") { it.copy(searchBarPosition = pos) } },
                )
              }
            }
          }
        }

        if (showClockDateCard) {
          item(key = "clock_date_card") {
            Surface(
              shape = MaterialTheme.shapes.medium,
              color = MaterialTheme.colorScheme.surface,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
              ) {
                SettingsSwitchRow(
                  title = stringResource(R.string.settings_show_clock),
                  checked = prefs.showClock,
                  onCheckedChange = { v -> updateWithPreview(if (v) "Clock: Shown" else "Clock: Hidden") { it.copy(showClock = v) } },
                )
                if (prefs.showClock) {
                  ChipSelectorGroup(
                    title = "Clock style",
                    options = ClockStyleOption.entries,
                    selected = prefs.clockStyle,
                    labelOf = { it.label },
                    onSelect = { style -> updateWithPreview("Clock: ${style.label}") { it.copy(clockStyle = style) } },
                    tagPrefix = "settings_clock_style",
                  )
                  ChipSelectorGroup(
                    title = "Clock size",
                    options = ClockSizeOption.entries,
                    selected = prefs.clockSize,
                    labelOf = { it.label },
                    onSelect = { size -> updateWithPreview("Clock size: ${size.label}") { it.copy(clockSize = size) } },
                    tagPrefix = "settings_clock_size",
                  )
                  ChipSelectorGroup(
                    title = "Time format",
                    options = ClockTimeFormatOption.entries,
                    selected = prefs.clockTimeFormat,
                    labelOf = { it.label },
                    onSelect = { fmt -> updateWithPreview("Time: ${fmt.label}") { it.copy(clockTimeFormat = fmt) } },
                    tagPrefix = "settings_time_format",
                  )
                  SettingsSwitchRow(
                    title = stringResource(R.string.settings_show_seconds),
                    checked = prefs.showClockSeconds,
                    onCheckedChange = { v -> updateWithPreview(if (v) "Seconds: On" else "Seconds: Off") { it.copy(showClockSeconds = v) } },
                  )
                  ChipSelectorGroup(
                    title = "When tapping clock",
                    options = ClockTapAction.entries,
                    selected = prefs.clockTapAction,
                    labelOf = { it.label },
                    onSelect = { action -> updateWithPreview("Clock tap: ${action.label}") { it.copy(clockTapAction = action) } },
                  )
                }

                HorizontalDivider()

                SettingsSwitchRow(
                  title = stringResource(R.string.settings_show_date),
                  checked = prefs.showDate,
                  onCheckedChange = { v -> updateWithPreview(if (v) "Date: Shown" else "Date: Hidden") { it.copy(showDate = v) } },
                )
                if (prefs.showDate) {
                  ChipSelectorGroup(
                    title = "Date format",
                    options = DateFormatOption.entries,
                    selected = prefs.dateFormat,
                    labelOf = { it.label },
                    onSelect = { fmt -> updateWithPreview("Date: ${fmt.label}") { it.copy(dateFormat = fmt) } },
                    tagPrefix = "settings_date_format",
                  )
                  ChipSelectorGroup(
                    title = "When tapping date",
                    options = DateTapAction.entries,
                    selected = prefs.dateTapAction,
                    labelOf = { it.label },
                    onSelect = { action -> updateWithPreview("Date tap: ${action.label}") { it.copy(dateTapAction = action) } },
                  )
                }

                HorizontalDivider()

                SettingsSwitchRow(
                  title = stringResource(R.string.settings_show_greeting),
                  checked = prefs.showGreeting,
                  onCheckedChange = { v -> updateWithPreview(if (v) "Greeting: Shown" else "Greeting: Hidden") { it.copy(showGreeting = v) } },
                )
                if (prefs.showGreeting) {
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .clickable { showGreetingDialog = true }
                      .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(stringResource(R.string.settings_greeting_text), style = MaterialTheme.typography.bodyLarge)
                      Text(
                        text = prefs.greetingText.ifBlank { "Automatic (Good morning / afternoon / evening)" },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                    Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null)
                  }
                }
              }
            }
          }
        }

        if (showSectionsCard) {
          item(key = "sections_index_card") {
            Surface(
              shape = MaterialTheme.shapes.medium,
              color = MaterialTheme.colorScheme.surface,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
              ) {
                SettingsSwitchRow(
                  title = stringResource(R.string.settings_show_favorites),
                  checked = prefs.showFavoritesSection,
                  onCheckedChange = { v -> updateWithPreview(if (v) "Favorites: Shown" else "Favorites: Hidden") { it.copy(showFavoritesSection = v) } },
                )
                if (prefs.showFavoritesSection) {
                  ChipSelectorGroup(
                    title = "Favorites style",
                    options = FavoritesLayoutOption.entries,
                    selected = prefs.favoritesLayout,
                    labelOf = { it.label },
                    onSelect = { layout -> updateWithPreview("Favorites: ${layout.label}") { it.copy(favoritesLayout = layout) } },
                  )
                }

                HorizontalDivider()

                SettingsSwitchRow(
                  title = stringResource(R.string.settings_show_alphabet),
                  checked = prefs.showAlphabetIndex,
                  onCheckedChange = { v -> updateWithPreview(if (v) "Alphabet rail: Shown" else "Alphabet rail: Hidden") { it.copy(showAlphabetIndex = v) } },
                )
                if (prefs.showAlphabetIndex) {
                  ChipSelectorGroup(
                    title = "Alphabet index side",
                    options = IndexSideOption.entries,
                    selected = prefs.alphabetIndexSide,
                    labelOf = { it.label },
                    onSelect = { side -> updateWithPreview("Index side: ${side.label}") { it.copy(alphabetIndexSide = side) } },
                  )
                  ChipSelectorGroup(
                    title = "Alphabet rail size",
                    options = IndexRailSizeOption.entries,
                    selected = prefs.alphabetRailSize,
                    labelOf = { it.label },
                    onSelect = { size -> updateWithPreview("Index size: ${size.label}") { it.copy(alphabetRailSize = size) } },
                    tagPrefix = "settings_rail_size",
                  )
                  SettingsSwitchRow(
                    title = "Alphabet pop-out indicator",
                    checked = prefs.alphabetPopOut,
                    onCheckedChange = { v -> updateWithPreview(if (v) "Pop-out: On" else "Pop-out: Off") { it.copy(alphabetPopOut = v) } },
                  )
                }

                HorizontalDivider()

                SettingsSwitchRow(
                  title = stringResource(R.string.settings_show_letter_headings),
                  checked = prefs.showLetterHeadings,
                  onCheckedChange = { v -> updateWithPreview(if (v) "Headings: Shown" else "Headings: Hidden") { it.copy(showLetterHeadings = v) } },
                )
                if (prefs.showLetterHeadings) {
                  SettingsSwitchRow(
                    title = stringResource(R.string.settings_sticky_headers),
                    checked = prefs.stickySectionHeaders,
                    onCheckedChange = { v -> updateWithPreview(if (v) "Sticky headers: On" else "Sticky headers: Off") { it.copy(stickySectionHeaders = v) } },
                  )
                }
                SettingsSwitchRow(
                  title = "Show app counts in section headers",
                  checked = prefs.showSectionCounts,
                  onCheckedChange = { v -> updateWithPreview(if (v) "Section counts: On" else "Section counts: Off") { it.copy(showSectionCounts = v) } },
                )
              }
            }
          }
        }

        // BEHAVIOR & GESTURES
        val showBehavior = matches("behavior", "sort", "recent", "favorites", "search", "package", "keyboard", "pull", "double-tap", "tap", "gesture", "haptic", "motion", "widget")
        if (showBehavior) {
          item(key = "sec_behavior") {
            SectionTitle(stringResource(R.string.settings_section_behavior))
          }
          item(key = "behavior_card") {
            Surface(
              shape = MaterialTheme.shapes.medium,
              color = MaterialTheme.colorScheme.surface,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                ChipSelectorGroup(
                  title = stringResource(R.string.settings_sort_order),
                  options = AppSortOption.entries,
                  selected = prefs.appSortOption,
                  labelOf = { it.label },
                  onSelect = { option -> updateWithPreview("Sort: ${option.label}") { it.copy(appSortOption = option) } },
                )

                SettingsSwitchRow(
                  title = stringResource(R.string.settings_hide_favorites_all),
                  checked = prefs.hideFavoritesFromAllApps,
                  onCheckedChange = { v -> updateWithPreview(if (v) "Hide favs in All Apps: On" else "Hide favs in All Apps: Off") { it.copy(hideFavoritesFromAllApps = v) } },
                )
                SettingsSwitchRow(
                  title = stringResource(R.string.settings_show_recent),
                  checked = prefs.showRecentApps,
                  onCheckedChange = { v -> updateWithPreview(if (v) "Recent apps: Shown" else "Recent apps: Hidden") { it.copy(showRecentApps = v) } },
                )
                if (prefs.showRecentApps) {
                  Column {
                    Text(
                      text = "Recently opened limit: ${prefs.maxRecentApps} apps",
                      style = MaterialTheme.typography.bodyMedium,
                    )
                    Slider(
                      value = prefs.maxRecentApps.toFloat(),
                      onValueChange = { v ->
                        val count = v.roundToInt().coerceIn(1, 8)
                        updateWithPreview("Recent limit: $count") { it.copy(maxRecentApps = count) }
                      },
                      valueRange = 1f..8f,
                      steps = 6,
                    )
                  }
                }

                HorizontalDivider()

                ChipSelectorGroup(
                  title = "Double-tap empty space",
                  options = HomeDoubleTapAction.entries,
                  selected = prefs.doubleTapAction,
                  labelOf = { it.label },
                  onSelect = { action -> updateWithPreview("Double-tap: ${action.label}") { it.copy(doubleTapAction = action) } },
                  tagPrefix = "settings_double_tap",
                )

                SettingsSwitchRow(
                  title = stringResource(R.string.settings_pull_down_search),
                  checked = prefs.pullDownToSearch,
                  onCheckedChange = { v -> updateWithPreview(if (v) "Pull-down search: On" else "Pull-down search: Off") { it.copy(pullDownToSearch = v) } },
                )
                SettingsSwitchRow(
                  title = "Open keyboard automatically in Search",
                  checked = prefs.showKeyboardOnSearchOpen,
                  onCheckedChange = { v -> updateWithPreview(if (v) "Auto-keyboard: On" else "Auto-keyboard: Off") { it.copy(showKeyboardOnSearchOpen = v) } },
                )
                SettingsSwitchRow(
                  title = stringResource(R.string.settings_search_package),
                  checked = prefs.searchIncludePackageNames,
                  onCheckedChange = { v -> updateWithPreview(if (v) "Package search: On" else "Package search: Off") { it.copy(searchIncludePackageNames = v) } },
                )
                SettingsSwitchRow(
                  title = "Auto-launch single search match",
                  checked = prefs.autoLaunchSingleSearchResult,
                  onCheckedChange = { v -> updateWithPreview(if (v) "Auto-launch match: On" else "Auto-launch match: Off") { it.copy(autoLaunchSingleSearchResult = v) } },
                )

                HorizontalDivider()

                SettingsSwitchRow(
                  title = stringResource(R.string.settings_haptics),
                  checked = prefs.hapticsEnabled,
                  onCheckedChange = { v -> updateWithPreview(if (v) "Haptics: On" else "Haptics: Off") { it.copy(hapticsEnabled = v) } },
                )
                SettingsSwitchRow(
                  title = stringResource(R.string.settings_reduced_motion),
                  checked = prefs.reducedMotion,
                  onCheckedChange = { v -> updateWithPreview(if (v) "Reduced motion: On" else "Reduced motion: Off") { it.copy(reducedMotion = v) } },
                )
                SettingsSwitchRow(
                  title = stringResource(R.string.settings_show_widgets),
                  checked = prefs.showWidgetsSection,
                  onCheckedChange = { v -> updateWithPreview(if (v) "Widgets area: Shown" else "Widgets area: Hidden") { it.copy(showWidgetsSection = v) } },
                )
              }
            }
          }
        }

        // ORGANIZATION
        val showOrg = matches("organization", "favorites", "folders", "hidden", "labels", "custom", "widgets", "recent", "clear")
        if (showOrg) {
          item(key = "sec_org") {
            SectionTitle(stringResource(R.string.settings_section_organization))
          }
          item(key = "org_favorites") {
            SettingsActionCard(
              icon = Icons.Outlined.StarOutline,
              title = stringResource(R.string.settings_manage_favorites),
              subtitle = "${uiState.favorites.size} pinned apps",
              onClick = onOpenManageFavorites,
            )
          }
          item(key = "org_folders") {
            SettingsActionCard(
              icon = Icons.Outlined.Folder,
              title = stringResource(R.string.settings_manage_folders),
              subtitle = "${uiState.folders.size} folders",
              onClick = onOpenManageFolders,
            )
          }
          item(key = "org_hidden") {
            SettingsActionCard(
              icon = Icons.Outlined.VisibilityOff,
              title = stringResource(R.string.settings_hidden_apps),
              subtitle = "${uiState.hiddenApps.size} hidden",
              onClick = onOpenHiddenApps,
            )
          }
          item(key = "org_labels") {
            SettingsActionCard(
              icon = Icons.Outlined.Label,
              title = stringResource(R.string.settings_custom_labels),
              subtitle = "${uiState.customLabeledApps.size} customized",
              onClick = onOpenCustomLabels,
            )
          }
          item(key = "org_widgets") {
            SettingsActionCard(
              icon = Icons.Outlined.Widgets,
              title = stringResource(R.string.widgets_manage),
              subtitle = "${uiState.widgets.size} widgets placed",
              onClick = onOpenManageWidgets,
            )
          }
          item(key = "org_clear_recent") {
            SettingsActionCard(
              icon = Icons.Outlined.DeleteSweep,
              title = stringResource(R.string.settings_clear_recent),
              subtitle = "${uiState.recentCount} tracked locally",
              onClick = onClearRecentLaunches,
            )
          }
        }

        // DATA & BACKUP
        val showData = matches("data", "backup", "export", "import", "json", "reset", "defaults")
        if (showData) {
          item(key = "sec_data") {
            SectionTitle(stringResource(R.string.settings_section_data))
          }
          item(key = "data_export") {
            SettingsActionCard(
              icon = Icons.Outlined.Backup,
              title = stringResource(R.string.settings_export_backup),
              subtitle = "Save versioned JSON using Android Files",
              onClick = onExportBackup,
              modifier = Modifier.testTag("settings_export_backup"),
            )
          }
          item(key = "data_import") {
            SettingsActionCard(
              icon = Icons.Outlined.RestorePage,
              title = stringResource(R.string.settings_import_backup),
              subtitle = "Validate and restore a Venos JSON backup",
              onClick = onImportBackup,
              modifier = Modifier.testTag("settings_import_backup"),
            )
          }
          item(key = "data_reset") {
            SettingsActionCard(
              icon = Icons.Outlined.Restore,
              title = stringResource(R.string.settings_reset_defaults),
              subtitle = "Restore default settings and organization",
              onClick = { showResetDialog = true },
              modifier = Modifier.testTag("settings_reset_defaults"),
            )
          }
        }

        // ABOUT
        val showAbout = matches("about", "version", "privacy", "offline", "notices", "licenses")
        if (showAbout) {
          item(key = "sec_about") {
            SectionTitle(stringResource(R.string.settings_section_about))
          }
          item(key = "about_card") {
            Surface(
              shape = MaterialTheme.shapes.medium,
              color = MaterialTheme.colorScheme.surface,
              modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp),
            ) {
              Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Icon(Icons.Outlined.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                  Column {
                    Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleMedium)
                    Text(
                      text = "Version ${BuildConfig.VERSION_NAME} (${BuildConfig.APPLICATION_ID})",
                      style = MaterialTheme.typography.bodyMedium,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
                HorizontalDivider()
                Row(
                  verticalAlignment = Alignment.Top,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Icon(Icons.Outlined.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                  Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(stringResource(R.string.settings_privacy_title), style = MaterialTheme.typography.labelLarge)
                    Text(
                      text = stringResource(R.string.settings_privacy_body),
                      style = MaterialTheme.typography.bodyMedium,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
                HorizontalDivider()
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                  Text(stringResource(R.string.settings_notices_title), style = MaterialTheme.typography.labelLarge)
                  Text(
                    text = stringResource(R.string.settings_notices_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          }
        }

        val anySectionMatched = matches("default home launcher") ||
          showPresets || showThemeCard || showTypographyCard ||
          showLayoutCard || showClockDateCard || showSectionsCard ||
          showBehavior || showOrg || showData || showAbout
        if (!anySectionMatched) {
          item(key = "settings_filter_empty") {
            Surface(
              shape = MaterialTheme.shapes.medium,
              color = MaterialTheme.colorScheme.surface,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
              ) {
                Text(
                  text = "No matching settings",
                  style = MaterialTheme.typography.titleMedium,
                )
                Text(
                  text = "Try searching for clock, icons, font, gestures, or backup.",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
  }

  Scaffold(
    containerColor = MaterialTheme.colorScheme.background,
    snackbarHost = { SnackbarHost(snackbarHostState) },
    contentWindowInsets = WindowInsets.safeDrawing,
    topBar = {
      TopAppBar(
        title = { Text(stringResource(R.string.settings_title)) },
        navigationIcon = {
          IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.onboarding_back))
          }
        },
      )
    },
  ) { innerPadding ->
    BoxWithConstraints(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
    ) {
      val isWide = maxWidth >= 840.dp
      if (isWide) {
        Row(
          modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 12.dp),
          horizontalArrangement = Arrangement.spacedBy(24.dp),
          verticalAlignment = Alignment.Top,
        ) {
          Column(
            modifier = Modifier
              .weight(0.42f)
              .padding(top = 4.dp),
          ) {
            LiveHomePreviewCard(
              preferences = prefs,
              activeHint = activePreviewHint,
            )
          }
          LazyColumn(
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
              .weight(0.58f)
              .fillMaxHeight()
              .testTag("settings_list"),
            content = populateList,
          )
        }
      } else {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          modifier = Modifier.fillMaxSize(),
        ) {
          Box(
            modifier = Modifier
              .widthIn(max = 680.dp)
              .fillMaxWidth()
              .padding(horizontal = 20.dp, vertical = 6.dp),
          ) {
            LiveHomePreviewCard(
              preferences = prefs,
              activeHint = activePreviewHint,
            )
          }
          HorizontalDivider(
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
          )
          LazyColumn(
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
              .widthIn(max = 680.dp)
              .weight(1f)
              .fillMaxWidth()
              .testTag("settings_list"),
            content = populateList,
          )
        }
      }
    }
  }

  if (showResetDialog) {
    AlertDialog(
      onDismissRequest = { showResetDialog = false },
      title = { Text(stringResource(R.string.settings_reset_confirm_title)) },
      text = { Text(stringResource(R.string.settings_reset_confirm_body)) },
      confirmButton = {
        TextButton(
          onClick = {
            activePreviewHint = "Restored defaults"
            onResetToDefaults()
            showResetDialog = false
          },
          modifier = Modifier.testTag("confirm_reset_button"),
        ) {
          Text(stringResource(R.string.confirm))
        }
      },
      dismissButton = {
        TextButton(onClick = { showResetDialog = false }) {
          Text(stringResource(R.string.cancel))
        }
      },
    )
  }

  if (showGreetingDialog) {
    var draft by remember(prefs.greetingText) { mutableStateOf(prefs.greetingText) }
    AlertDialog(
      onDismissRequest = { showGreetingDialog = false },
      title = { Text(stringResource(R.string.settings_greeting_text)) },
      text = {
        OutlinedTextField(
          value = draft,
          onValueChange = { draft = it.take(60) },
          singleLine = true,
          label = { Text("Leave blank for automatic greeting") },
          modifier = Modifier.fillMaxWidth(),
        )
      },
      confirmButton = {
        TextButton(
          onClick = {
            val cleaned = draft.trim()
            updateWithPreview(if (cleaned.isEmpty()) "Greeting: Automatic" else "Greeting: $cleaned") {
              it.copy(greetingText = cleaned)
            }
            showGreetingDialog = false
          },
        ) {
          Text(stringResource(R.string.save))
        }
      },
      dismissButton = {
        TextButton(onClick = { showGreetingDialog = false }) {
          Text(stringResource(R.string.cancel))
        }
      },
    )
  }
}
