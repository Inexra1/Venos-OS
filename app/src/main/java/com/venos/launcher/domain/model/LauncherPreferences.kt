package com.venos.launcher.domain.model

enum class ThemeMode(val label: String) {
  SYSTEM("System"),
  LIGHT("Light"),
  DARK("Dark"),
  AMOLED("AMOLED Black"),
  SEPIA("Warm Paper"),
  MIDNIGHT("Midnight Navy"),
  FOREST("Deep Forest"),
  DUSK("Warm Dusk"),
}

enum class AccentColor(val label: String) {
  DYNAMIC("Material You"),
  SAGE("Sage"),
  TEAL("Ocean Teal"),
  COBALT("Cobalt"),
  EMERALD("Emerald"),
  AMBER("Amber"),
  GOLD("Marigold"),
  ROSE("Rose"),
  CRIMSON("Crimson"),
  SLATE("Slate"),
  VIOLET("Violet"),
  CORAL("Coral"),
}

enum class FontStyleOption(val label: String) {
  VENOS("Venos Editorial"),
  GEOMETRIC("Space Grotesk"),
  MONO("JetBrains Mono"),
  SYSTEM("System Default"),
}

enum class TextSizeOption(val label: String, val scale: Float) {
  COMPACT("Compact", 0.9f),
  DEFAULT("Default", 1.0f),
  COMFORTABLE("Comfortable", 1.12f),
  LARGE("Large", 1.24f),
}

enum class TextWeightOption(val label: String) {
  LIGHT("Light"),
  REGULAR("Regular"),
  MEDIUM("Medium"),
  BOLD("Semibold"),
}

enum class TextCaseOption(val label: String) {
  NORMAL("Default"),
  LOWERCASE("lowercase"),
  UPPERCASE("UPPERCASE"),
}

enum class IconShapeOption(val label: String) {
  SQUIRCLE("Squircle"),
  CIRCLE("Circle"),
  ROUNDED("Rounded"),
  SHARP("Subtle"),
}

enum class ListSpacingOption(val label: String, val verticalPaddingDp: Int) {
  TIGHT("Tight", 7),
  BALANCED("Balanced", 12),
  AIRY("Airy", 17),
}

enum class ListAlignmentOption(val label: String) {
  START("Left"),
  CENTER("Centered"),
  END("Right"),
}

enum class ClockStyleOption(val label: String) {
  MINIMAL("Minimal"),
  BOLD("Bold"),
  STACKED("Stacked"),
  SPLIT("Split"),
  FRAMED("Framed"),
  COMPACT("Compact"),
  ANALOG("Analog"),
  WORDS("Words"),
  FUZZY("Fuzzy"),
}

enum class ClockTimeFormatOption(val label: String) {
  SYSTEM("System"),
  H12_AMPM("12h AM/PM"),
  H12_NO_AMPM("12h Clean"),
  H12_PADDED("12h (04:05)"),
  H24("24-hour"),
  H24_DOT("24h Dot (16.05)"),
  MILITARY("Military (1605)"),
}

enum class DateFormatOption(val label: String) {
  FULL("Full"),
  COMPACT("Short"),
  DAY_MONTH_YEAR("18 Dec 2026"),
  WEEKDAY_ONLY("Weekday"),
  WEEK_NUMBER("Week #"),
  NUMERIC("Numeric"),
  ISO("ISO"),
}

enum class BackgroundAtmosphere(val label: String) {
  SOLID("Flat"),
  AURORA("Soft Glow"),
  VIGNETTE("Framed"),
}

enum class SearchBarPosition(val label: String) {
  TOP("Top Pill"),
  BOTTOM("Bottom Thumb"),
  COMPACT("Header Icon"),
}

enum class FavoritesLayoutOption(val label: String) {
  LIST("Single Column"),
  CHIPS("Compact Pills"),
}

enum class IndexSideOption(val label: String) {
  RIGHT("Right"),
  LEFT("Left"),
}

enum class AppSortOption(val label: String) {
  ALPHABETICAL("Alphabetical"),
  RECENT_FIRST("Recently opened first"),
}

enum class SurfaceCornerStyle(val label: String) {
  SHARP("Crisp"),
  SOFT("Soft"),
  PILLOW("Pillow"),
}

enum class HomeTopPaddingOption(val label: String, val topDp: Int) {
  COMPACT("Compact", 10),
  BALANCED("Balanced", 24),
  RELAXED("Airy", 56),
  THUMB_REACH("Thumb-friendly", 104),
}

enum class SideMarginOption(val label: String, val horizontalDp: Int) {
  NARROW("Narrow", 14),
  STANDARD("Standard", 20),
  WIDE("Editorial", 30),
}

enum class ClockSizeOption(val label: String) {
  COMPACT("Compact"),
  MEDIUM("Standard"),
  LARGE("Oversized"),
}

enum class ClockTapAction(val label: String) {
  NONE("Do nothing"),
  ALARM("Open Alarms"),
  SEARCH("Open Search"),
}

enum class DateTapAction(val label: String) {
  NONE("Do nothing"),
  CALENDAR("Open Calendar"),
}

enum class HomeDoubleTapAction(val label: String) {
  NONE("Off"),
  SEARCH("Open Search"),
  SETTINGS("Open Settings"),
  TOGGLE_THEME("Switch Light / Dark"),
}

enum class IndexRailSizeOption(val label: String) {
  COMPACT("Slim"),
  STANDARD("Standard"),
  COMFORTABLE("Large"),
}

data class LauncherPreferences(
  val onboardingCompleted: Boolean = false,
  val themeMode: ThemeMode = ThemeMode.SYSTEM,
  val accentColor: AccentColor = AccentColor.SAGE,
  val cornerStyle: SurfaceCornerStyle = SurfaceCornerStyle.SOFT,
  val fontStyle: FontStyleOption = FontStyleOption.VENOS,
  val textSize: TextSizeOption = TextSizeOption.DEFAULT,
  val textWeight: TextWeightOption = TextWeightOption.REGULAR,
  val textCase: TextCaseOption = TextCaseOption.NORMAL,
  val showAppIcons: Boolean = true,
  val iconSizeDp: Int = 36,
  val iconShape: IconShapeOption = IconShapeOption.SQUIRCLE,
  val monochromeIcons: Boolean = false,
  val listSpacing: ListSpacingOption = ListSpacingOption.BALANCED,
  val listAlignment: ListAlignmentOption = ListAlignmentOption.START,
  val homeTopPadding: HomeTopPaddingOption = HomeTopPaddingOption.BALANCED,
  val sideMargin: SideMarginOption = SideMarginOption.STANDARD,
  val backgroundAtmosphere: BackgroundAtmosphere = BackgroundAtmosphere.AURORA,
  val showSurfaceCards: Boolean = false,
  val showRowDividers: Boolean = false,
  val showClock: Boolean = true,
  val clockStyle: ClockStyleOption = ClockStyleOption.MINIMAL,
  val clockSize: ClockSizeOption = ClockSizeOption.MEDIUM,
  val clockTimeFormat: ClockTimeFormatOption = ClockTimeFormatOption.SYSTEM,
  val showClockSeconds: Boolean = false,
  val clockTapAction: ClockTapAction = ClockTapAction.ALARM,
  val showDate: Boolean = true,
  val dateFormat: DateFormatOption = DateFormatOption.FULL,
  val dateTapAction: DateTapAction = DateTapAction.CALENDAR,
  val showGreeting: Boolean = true,
  val greetingText: String = "",
  val searchBarPosition: SearchBarPosition = SearchBarPosition.TOP,
  val showAlphabetIndex: Boolean = true,
  val alphabetIndexSide: IndexSideOption = IndexSideOption.RIGHT,
  val alphabetPopOut: Boolean = true,
  val alphabetRailSize: IndexRailSizeOption = IndexRailSizeOption.STANDARD,
  val showLetterHeadings: Boolean = true,
  val stickySectionHeaders: Boolean = false,
  val showSectionCounts: Boolean = false,
  val showFavoritesSection: Boolean = true,
  val favoritesLayout: FavoritesLayoutOption = FavoritesLayoutOption.LIST,
  val hideFavoritesFromAllApps: Boolean = false,
  val showRecentApps: Boolean = true,
  val maxRecentApps: Int = 4,
  val appSortOption: AppSortOption = AppSortOption.ALPHABETICAL,
  val pullDownToSearch: Boolean = true,
  val doubleTapAction: HomeDoubleTapAction = HomeDoubleTapAction.SEARCH,
  val autoLaunchSingleSearchResult: Boolean = false,
  val showKeyboardOnSearchOpen: Boolean = true,
  val hapticsEnabled: Boolean = true,
  val reducedMotion: Boolean = false,
  val showWidgetsSection: Boolean = true,
  val searchIncludePackageNames: Boolean = true,
)
