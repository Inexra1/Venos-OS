package com.venos.launcher.domain.model

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class VenosBackup(
  val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
  val exportedAtEpochMs: Long,
  val preferences: BackupPreferences,
  val favorites: List<BackupFavorite> = emptyList(),
  val folders: List<BackupFolder> = emptyList(),
  val hiddenApps: List<String> = emptyList(),
  val aliases: List<BackupAlias> = emptyList(),
  val recentLaunches: List<BackupRecentLaunch> = emptyList(),
) {
  companion object {
    const val CURRENT_SCHEMA_VERSION = 1
  }
}

@JsonClass(generateAdapter = true)
data class BackupPreferences(
  val themeMode: String = ThemeMode.SYSTEM.name,
  val accentColor: String = AccentColor.SAGE.name,
  val cornerStyle: String = SurfaceCornerStyle.SOFT.name,
  val fontStyle: String = FontStyleOption.VENOS.name,
  val textSize: String = TextSizeOption.DEFAULT.name,
  val textWeight: String = TextWeightOption.REGULAR.name,
  val textCase: String = TextCaseOption.NORMAL.name,
  val showAppIcons: Boolean = true,
  val iconSizeDp: Int = 36,
  val iconShape: String = IconShapeOption.SQUIRCLE.name,
  val monochromeIcons: Boolean = false,
  val listSpacing: String = ListSpacingOption.BALANCED.name,
  val listAlignment: String = ListAlignmentOption.START.name,
  val homeTopPadding: String = HomeTopPaddingOption.BALANCED.name,
  val sideMargin: String = SideMarginOption.STANDARD.name,
  val backgroundAtmosphere: String = BackgroundAtmosphere.AURORA.name,
  val showSurfaceCards: Boolean = false,
  val showRowDividers: Boolean = false,
  val showClock: Boolean = true,
  val clockStyle: String = ClockStyleOption.MINIMAL.name,
  val clockSize: String = ClockSizeOption.MEDIUM.name,
  val clockTimeFormat: String = ClockTimeFormatOption.SYSTEM.name,
  val showClockSeconds: Boolean = false,
  val clockTapAction: String = ClockTapAction.ALARM.name,
  val showDate: Boolean = true,
  val dateFormat: String = DateFormatOption.FULL.name,
  val dateTapAction: String = DateTapAction.CALENDAR.name,
  val showGreeting: Boolean = true,
  val greetingText: String = "",
  val searchBarPosition: String = SearchBarPosition.TOP.name,
  val showAlphabetIndex: Boolean = true,
  val alphabetIndexSide: String = IndexSideOption.RIGHT.name,
  val alphabetPopOut: Boolean = true,
  val alphabetRailSize: String = IndexRailSizeOption.STANDARD.name,
  val showLetterHeadings: Boolean = true,
  val stickySectionHeaders: Boolean = false,
  val showSectionCounts: Boolean = false,
  val showFavoritesSection: Boolean = true,
  val favoritesLayout: String = FavoritesLayoutOption.LIST.name,
  val hideFavoritesFromAllApps: Boolean = false,
  val showRecentApps: Boolean = true,
  val maxRecentApps: Int = 4,
  val appSortOption: String = AppSortOption.ALPHABETICAL.name,
  val pullDownToSearch: Boolean = true,
  val doubleTapAction: String = HomeDoubleTapAction.SEARCH.name,
  val autoLaunchSingleSearchResult: Boolean = false,
  val showKeyboardOnSearchOpen: Boolean = true,
  val hapticsEnabled: Boolean = true,
  val reducedMotion: Boolean = false,
  val showWidgetsSection: Boolean = true,
  val searchIncludePackageNames: Boolean = true,
)

@JsonClass(generateAdapter = true)
data class BackupFavorite(
  val componentKey: String,
  val position: Int,
)

@JsonClass(generateAdapter = true)
data class BackupFolder(
  val name: String,
  val sortOrder: Int,
  val appComponentKeys: List<String> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class BackupAlias(
  val componentKey: String,
  val customLabel: String,
)

@JsonClass(generateAdapter = true)
data class BackupRecentLaunch(
  val componentKey: String,
  val lastLaunchedAt: Long,
  val launchCount: Int,
)

sealed class BackupValidationResult {
  data class Valid(val backup: VenosBackup) : BackupValidationResult()
  data class Invalid(val reason: String) : BackupValidationResult()
}
