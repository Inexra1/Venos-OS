package com.venos.launcher.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.venos.launcher.domain.model.AccentColor
import com.venos.launcher.domain.model.AppSortOption
import com.venos.launcher.domain.model.BackgroundAtmosphere
import com.venos.launcher.domain.model.BackupPreferences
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
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.venosDataStore: DataStore<Preferences> by preferencesDataStore(name = "venos_preferences")

class PreferencesDataStore(
  private val dataStore: DataStore<Preferences>,
) {
  constructor(context: Context) : this(context.applicationContext.venosDataStore)

  val preferences: Flow<LauncherPreferences> = dataStore.data
    .catch { exception ->
      if (exception is IOException) emit(emptyPreferences()) else throw exception
    }
    .map(::readPreferences)

  private fun readPreferences(prefs: Preferences): LauncherPreferences = LauncherPreferences(
    onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
    themeMode = enumOrDefault(prefs[Keys.THEME_MODE], ThemeMode.SYSTEM),
    accentColor = enumOrDefault(prefs[Keys.ACCENT_COLOR], AccentColor.SAGE),
    cornerStyle = enumOrDefault(prefs[Keys.CORNER_STYLE], SurfaceCornerStyle.SOFT),
    fontStyle = enumOrDefault(prefs[Keys.FONT_STYLE], FontStyleOption.VENOS),
    textSize = enumOrDefault(prefs[Keys.TEXT_SIZE], TextSizeOption.DEFAULT),
    textWeight = enumOrDefault(prefs[Keys.TEXT_WEIGHT], TextWeightOption.REGULAR),
    textCase = enumOrDefault(prefs[Keys.TEXT_CASE], TextCaseOption.NORMAL),
    showAppIcons = prefs[Keys.SHOW_APP_ICONS] ?: true,
    iconSizeDp = (prefs[Keys.ICON_SIZE_DP] ?: 36).coerceIn(20, 56),
    iconShape = enumOrDefault(prefs[Keys.ICON_SHAPE], IconShapeOption.SQUIRCLE),
    monochromeIcons = prefs[Keys.MONOCHROME_ICONS] ?: false,
    listSpacing = enumOrDefault(prefs[Keys.LIST_SPACING], ListSpacingOption.BALANCED),
    listAlignment = enumOrDefault(prefs[Keys.LIST_ALIGNMENT], ListAlignmentOption.START),
    homeTopPadding = enumOrDefault(prefs[Keys.HOME_TOP_PADDING], HomeTopPaddingOption.BALANCED),
    sideMargin = enumOrDefault(prefs[Keys.SIDE_MARGIN], SideMarginOption.STANDARD),
    backgroundAtmosphere = enumOrDefault(prefs[Keys.BACKGROUND_ATMOSPHERE], BackgroundAtmosphere.AURORA),
    showSurfaceCards = prefs[Keys.SHOW_SURFACE_CARDS] ?: false,
    showRowDividers = prefs[Keys.SHOW_ROW_DIVIDERS] ?: false,
    showClock = prefs[Keys.SHOW_CLOCK] ?: true,
    clockStyle = enumOrDefault(prefs[Keys.CLOCK_STYLE], ClockStyleOption.MINIMAL),
    clockSize = enumOrDefault(prefs[Keys.CLOCK_SIZE], ClockSizeOption.MEDIUM),
    clockTimeFormat = enumOrDefault(prefs[Keys.CLOCK_TIME_FORMAT], ClockTimeFormatOption.SYSTEM),
    showClockSeconds = prefs[Keys.SHOW_CLOCK_SECONDS] ?: false,
    clockTapAction = enumOrDefault(prefs[Keys.CLOCK_TAP_ACTION], ClockTapAction.ALARM),
    showDate = prefs[Keys.SHOW_DATE] ?: true,
    dateFormat = enumOrDefault(prefs[Keys.DATE_FORMAT], DateFormatOption.FULL),
    dateTapAction = enumOrDefault(prefs[Keys.DATE_TAP_ACTION], DateTapAction.CALENDAR),
    showGreeting = prefs[Keys.SHOW_GREETING] ?: true,
    greetingText = prefs[Keys.GREETING_TEXT] ?: "",
    searchBarPosition = enumOrDefault(prefs[Keys.SEARCH_BAR_POSITION], SearchBarPosition.TOP),
    showAlphabetIndex = prefs[Keys.SHOW_ALPHABET_INDEX] ?: true,
    alphabetIndexSide = enumOrDefault(prefs[Keys.ALPHABET_INDEX_SIDE], IndexSideOption.RIGHT),
    alphabetPopOut = prefs[Keys.ALPHABET_POP_OUT] ?: true,
    alphabetRailSize = enumOrDefault(prefs[Keys.ALPHABET_RAIL_SIZE], IndexRailSizeOption.STANDARD),
    showLetterHeadings = prefs[Keys.SHOW_LETTER_HEADINGS] ?: true,
    stickySectionHeaders = prefs[Keys.STICKY_SECTION_HEADERS] ?: false,
    showSectionCounts = prefs[Keys.SHOW_SECTION_COUNTS] ?: false,
    showFavoritesSection = prefs[Keys.SHOW_FAVORITES_SECTION] ?: true,
    favoritesLayout = enumOrDefault(prefs[Keys.FAVORITES_LAYOUT], FavoritesLayoutOption.LIST),
    hideFavoritesFromAllApps = prefs[Keys.HIDE_FAVORITES_FROM_ALL_APPS] ?: false,
    showRecentApps = prefs[Keys.SHOW_RECENT_APPS] ?: true,
    maxRecentApps = (prefs[Keys.MAX_RECENT_APPS] ?: 4).coerceIn(1, 12),
    appSortOption = enumOrDefault(prefs[Keys.APP_SORT_OPTION], AppSortOption.ALPHABETICAL),
    pullDownToSearch = prefs[Keys.PULL_DOWN_TO_SEARCH] ?: true,
    doubleTapAction = enumOrDefault(prefs[Keys.DOUBLE_TAP_ACTION], HomeDoubleTapAction.SEARCH),
    autoLaunchSingleSearchResult = prefs[Keys.AUTO_LAUNCH_SINGLE_SEARCH_RESULT] ?: false,
    showKeyboardOnSearchOpen = prefs[Keys.SHOW_KEYBOARD_ON_SEARCH_OPEN] ?: true,
    hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
    reducedMotion = prefs[Keys.REDUCED_MOTION] ?: false,
    showWidgetsSection = prefs[Keys.SHOW_WIDGETS_SECTION] ?: true,
    searchIncludePackageNames = prefs[Keys.SEARCH_INCLUDE_PACKAGE_NAMES] ?: true,
  )

  suspend fun update(transform: (LauncherPreferences) -> LauncherPreferences) {
    dataStore.edit { mutable ->
      val current = readPreferences(mutable)
      val next = transform(current)
      mutable[Keys.ONBOARDING_COMPLETED] = next.onboardingCompleted
      mutable[Keys.THEME_MODE] = next.themeMode.name
      mutable[Keys.ACCENT_COLOR] = next.accentColor.name
      mutable[Keys.CORNER_STYLE] = next.cornerStyle.name
      mutable[Keys.FONT_STYLE] = next.fontStyle.name
      mutable[Keys.TEXT_SIZE] = next.textSize.name
      mutable[Keys.TEXT_WEIGHT] = next.textWeight.name
      mutable[Keys.TEXT_CASE] = next.textCase.name
      mutable[Keys.SHOW_APP_ICONS] = next.showAppIcons
      mutable[Keys.ICON_SIZE_DP] = next.iconSizeDp.coerceIn(20, 56)
      mutable[Keys.ICON_SHAPE] = next.iconShape.name
      mutable[Keys.MONOCHROME_ICONS] = next.monochromeIcons
      mutable[Keys.LIST_SPACING] = next.listSpacing.name
      mutable[Keys.LIST_ALIGNMENT] = next.listAlignment.name
      mutable[Keys.HOME_TOP_PADDING] = next.homeTopPadding.name
      mutable[Keys.SIDE_MARGIN] = next.sideMargin.name
      mutable[Keys.BACKGROUND_ATMOSPHERE] = next.backgroundAtmosphere.name
      mutable[Keys.SHOW_SURFACE_CARDS] = next.showSurfaceCards
      mutable[Keys.SHOW_ROW_DIVIDERS] = next.showRowDividers
      mutable[Keys.SHOW_CLOCK] = next.showClock
      mutable[Keys.CLOCK_STYLE] = next.clockStyle.name
      mutable[Keys.CLOCK_SIZE] = next.clockSize.name
      mutable[Keys.CLOCK_TIME_FORMAT] = next.clockTimeFormat.name
      mutable[Keys.SHOW_CLOCK_SECONDS] = next.showClockSeconds
      mutable[Keys.CLOCK_TAP_ACTION] = next.clockTapAction.name
      mutable[Keys.SHOW_DATE] = next.showDate
      mutable[Keys.DATE_FORMAT] = next.dateFormat.name
      mutable[Keys.DATE_TAP_ACTION] = next.dateTapAction.name
      mutable[Keys.SHOW_GREETING] = next.showGreeting
      mutable[Keys.GREETING_TEXT] = next.greetingText.take(60)
      mutable[Keys.SEARCH_BAR_POSITION] = next.searchBarPosition.name
      mutable[Keys.SHOW_ALPHABET_INDEX] = next.showAlphabetIndex
      mutable[Keys.ALPHABET_INDEX_SIDE] = next.alphabetIndexSide.name
      mutable[Keys.ALPHABET_POP_OUT] = next.alphabetPopOut
      mutable[Keys.ALPHABET_RAIL_SIZE] = next.alphabetRailSize.name
      mutable[Keys.SHOW_LETTER_HEADINGS] = next.showLetterHeadings
      mutable[Keys.STICKY_SECTION_HEADERS] = next.stickySectionHeaders
      mutable[Keys.SHOW_SECTION_COUNTS] = next.showSectionCounts
      mutable[Keys.SHOW_FAVORITES_SECTION] = next.showFavoritesSection
      mutable[Keys.FAVORITES_LAYOUT] = next.favoritesLayout.name
      mutable[Keys.HIDE_FAVORITES_FROM_ALL_APPS] = next.hideFavoritesFromAllApps
      mutable[Keys.SHOW_RECENT_APPS] = next.showRecentApps
      mutable[Keys.MAX_RECENT_APPS] = next.maxRecentApps.coerceIn(1, 12)
      mutable[Keys.APP_SORT_OPTION] = next.appSortOption.name
      mutable[Keys.PULL_DOWN_TO_SEARCH] = next.pullDownToSearch
      mutable[Keys.DOUBLE_TAP_ACTION] = next.doubleTapAction.name
      mutable[Keys.AUTO_LAUNCH_SINGLE_SEARCH_RESULT] = next.autoLaunchSingleSearchResult
      mutable[Keys.SHOW_KEYBOARD_ON_SEARCH_OPEN] = next.showKeyboardOnSearchOpen
      mutable[Keys.HAPTICS_ENABLED] = next.hapticsEnabled
      mutable[Keys.REDUCED_MOTION] = next.reducedMotion
      mutable[Keys.SHOW_WIDGETS_SECTION] = next.showWidgetsSection
      mutable[Keys.SEARCH_INCLUDE_PACKAGE_NAMES] = next.searchIncludePackageNames
    }
  }

  suspend fun applyBackupPreferences(backup: BackupPreferences) {
    update { current ->
      current.copy(
        themeMode = enumOrDefault(backup.themeMode, ThemeMode.SYSTEM),
        accentColor = enumOrDefault(backup.accentColor, AccentColor.SAGE),
        cornerStyle = enumOrDefault(backup.cornerStyle, SurfaceCornerStyle.SOFT),
        fontStyle = enumOrDefault(backup.fontStyle, FontStyleOption.VENOS),
        textSize = enumOrDefault(backup.textSize, TextSizeOption.DEFAULT),
        textWeight = enumOrDefault(backup.textWeight, TextWeightOption.REGULAR),
        textCase = enumOrDefault(backup.textCase, TextCaseOption.NORMAL),
        showAppIcons = backup.showAppIcons,
        iconSizeDp = backup.iconSizeDp.coerceIn(20, 56),
        iconShape = enumOrDefault(backup.iconShape, IconShapeOption.SQUIRCLE),
        monochromeIcons = backup.monochromeIcons,
        listSpacing = enumOrDefault(backup.listSpacing, ListSpacingOption.BALANCED),
        listAlignment = enumOrDefault(backup.listAlignment, ListAlignmentOption.START),
        homeTopPadding = enumOrDefault(backup.homeTopPadding, HomeTopPaddingOption.BALANCED),
        sideMargin = enumOrDefault(backup.sideMargin, SideMarginOption.STANDARD),
        backgroundAtmosphere = enumOrDefault(backup.backgroundAtmosphere, BackgroundAtmosphere.AURORA),
        showSurfaceCards = backup.showSurfaceCards,
        showRowDividers = backup.showRowDividers,
        showClock = backup.showClock,
        clockStyle = enumOrDefault(backup.clockStyle, ClockStyleOption.MINIMAL),
        clockSize = enumOrDefault(backup.clockSize, ClockSizeOption.MEDIUM),
        clockTimeFormat = enumOrDefault(backup.clockTimeFormat, ClockTimeFormatOption.SYSTEM),
        showClockSeconds = backup.showClockSeconds,
        clockTapAction = enumOrDefault(backup.clockTapAction, ClockTapAction.ALARM),
        showDate = backup.showDate,
        dateFormat = enumOrDefault(backup.dateFormat, DateFormatOption.FULL),
        dateTapAction = enumOrDefault(backup.dateTapAction, DateTapAction.CALENDAR),
        showGreeting = backup.showGreeting,
        greetingText = backup.greetingText.take(60),
        searchBarPosition = enumOrDefault(backup.searchBarPosition, SearchBarPosition.TOP),
        showAlphabetIndex = backup.showAlphabetIndex,
        alphabetIndexSide = enumOrDefault(backup.alphabetIndexSide, IndexSideOption.RIGHT),
        alphabetPopOut = backup.alphabetPopOut,
        alphabetRailSize = enumOrDefault(backup.alphabetRailSize, IndexRailSizeOption.STANDARD),
        showLetterHeadings = backup.showLetterHeadings,
        stickySectionHeaders = backup.stickySectionHeaders,
        showSectionCounts = backup.showSectionCounts,
        showFavoritesSection = backup.showFavoritesSection,
        favoritesLayout = enumOrDefault(backup.favoritesLayout, FavoritesLayoutOption.LIST),
        hideFavoritesFromAllApps = backup.hideFavoritesFromAllApps,
        showRecentApps = backup.showRecentApps,
        maxRecentApps = backup.maxRecentApps.coerceIn(1, 12),
        appSortOption = enumOrDefault(backup.appSortOption, AppSortOption.ALPHABETICAL),
        pullDownToSearch = backup.pullDownToSearch,
        doubleTapAction = enumOrDefault(backup.doubleTapAction, HomeDoubleTapAction.SEARCH),
        autoLaunchSingleSearchResult = backup.autoLaunchSingleSearchResult,
        showKeyboardOnSearchOpen = backup.showKeyboardOnSearchOpen,
        hapticsEnabled = backup.hapticsEnabled,
        reducedMotion = backup.reducedMotion,
        showWidgetsSection = backup.showWidgetsSection,
        searchIncludePackageNames = backup.searchIncludePackageNames,
      )
    }
  }

  suspend fun resetToDefaults(keepOnboardingCompleted: Boolean = true) {
    val defaults = LauncherPreferences(onboardingCompleted = keepOnboardingCompleted)
    update { defaults }
  }

  private inline fun <reified T : Enum<T>> enumOrDefault(raw: String?, default: T): T =
    if (raw == null) default else enumValues<T>().firstOrNull { it.name == raw } ?: default

  private object Keys {
    val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val ACCENT_COLOR = stringPreferencesKey("accent_color")
    val CORNER_STYLE = stringPreferencesKey("corner_style")
    val FONT_STYLE = stringPreferencesKey("font_style")
    val TEXT_SIZE = stringPreferencesKey("text_size")
    val TEXT_WEIGHT = stringPreferencesKey("text_weight")
    val TEXT_CASE = stringPreferencesKey("text_case")
    val SHOW_APP_ICONS = booleanPreferencesKey("show_app_icons")
    val ICON_SIZE_DP = intPreferencesKey("icon_size_dp")
    val ICON_SHAPE = stringPreferencesKey("icon_shape")
    val MONOCHROME_ICONS = booleanPreferencesKey("monochrome_icons")
    val LIST_SPACING = stringPreferencesKey("list_spacing")
    val LIST_ALIGNMENT = stringPreferencesKey("list_alignment")
    val HOME_TOP_PADDING = stringPreferencesKey("home_top_padding")
    val SIDE_MARGIN = stringPreferencesKey("side_margin")
    val BACKGROUND_ATMOSPHERE = stringPreferencesKey("background_atmosphere")
    val SHOW_SURFACE_CARDS = booleanPreferencesKey("show_surface_cards")
    val SHOW_ROW_DIVIDERS = booleanPreferencesKey("show_row_dividers")
    val SHOW_CLOCK = booleanPreferencesKey("show_clock")
    val CLOCK_STYLE = stringPreferencesKey("clock_style")
    val CLOCK_SIZE = stringPreferencesKey("clock_size")
    val CLOCK_TIME_FORMAT = stringPreferencesKey("clock_time_format")
    val SHOW_CLOCK_SECONDS = booleanPreferencesKey("show_clock_seconds")
    val CLOCK_TAP_ACTION = stringPreferencesKey("clock_tap_action")
    val SHOW_DATE = booleanPreferencesKey("show_date")
    val DATE_FORMAT = stringPreferencesKey("date_format")
    val DATE_TAP_ACTION = stringPreferencesKey("date_tap_action")
    val SHOW_GREETING = booleanPreferencesKey("show_greeting")
    val GREETING_TEXT = stringPreferencesKey("greeting_text")
    val SEARCH_BAR_POSITION = stringPreferencesKey("search_bar_position")
    val SHOW_ALPHABET_INDEX = booleanPreferencesKey("show_alphabet_index")
    val ALPHABET_INDEX_SIDE = stringPreferencesKey("alphabet_index_side")
    val ALPHABET_POP_OUT = booleanPreferencesKey("alphabet_pop_out")
    val ALPHABET_RAIL_SIZE = stringPreferencesKey("alphabet_rail_size")
    val SHOW_LETTER_HEADINGS = booleanPreferencesKey("show_letter_headings")
    val STICKY_SECTION_HEADERS = booleanPreferencesKey("sticky_section_headers")
    val SHOW_SECTION_COUNTS = booleanPreferencesKey("show_section_counts")
    val SHOW_FAVORITES_SECTION = booleanPreferencesKey("show_favorites_section")
    val FAVORITES_LAYOUT = stringPreferencesKey("favorites_layout")
    val HIDE_FAVORITES_FROM_ALL_APPS = booleanPreferencesKey("hide_favorites_from_all_apps")
    val SHOW_RECENT_APPS = booleanPreferencesKey("show_recent_apps")
    val MAX_RECENT_APPS = intPreferencesKey("max_recent_apps")
    val APP_SORT_OPTION = stringPreferencesKey("app_sort_option")
    val PULL_DOWN_TO_SEARCH = booleanPreferencesKey("pull_down_to_search")
    val DOUBLE_TAP_ACTION = stringPreferencesKey("double_tap_action")
    val AUTO_LAUNCH_SINGLE_SEARCH_RESULT = booleanPreferencesKey("auto_launch_single_search_result")
    val SHOW_KEYBOARD_ON_SEARCH_OPEN = booleanPreferencesKey("show_keyboard_on_search_open")
    val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
    val REDUCED_MOTION = booleanPreferencesKey("reduced_motion")
    val SHOW_WIDGETS_SECTION = booleanPreferencesKey("show_widgets_section")
    val SEARCH_INCLUDE_PACKAGE_NAMES = booleanPreferencesKey("search_include_package_names")
  }
}
