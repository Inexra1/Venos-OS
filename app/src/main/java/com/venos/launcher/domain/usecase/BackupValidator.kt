package com.venos.launcher.domain.usecase

import com.squareup.moshi.JsonDataException
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import com.venos.launcher.domain.model.AccentColor
import com.venos.launcher.domain.model.AppSortOption
import com.venos.launcher.domain.model.BackgroundAtmosphere
import com.venos.launcher.domain.model.BackupPreferences
import com.venos.launcher.domain.model.BackupValidationResult
import com.venos.launcher.domain.model.ClockSizeOption
import com.venos.launcher.domain.model.ClockStyleOption
import com.venos.launcher.domain.model.ClockTapAction
import com.venos.launcher.domain.model.ClockTimeFormatOption
import com.venos.launcher.domain.model.ComponentKey
import com.venos.launcher.domain.model.DateFormatOption
import com.venos.launcher.domain.model.DateTapAction
import com.venos.launcher.domain.model.FavoritesLayoutOption
import com.venos.launcher.domain.model.FontStyleOption
import com.venos.launcher.domain.model.HomeDoubleTapAction
import com.venos.launcher.domain.model.HomeTopPaddingOption
import com.venos.launcher.domain.model.IconShapeOption
import com.venos.launcher.domain.model.IndexRailSizeOption
import com.venos.launcher.domain.model.IndexSideOption
import com.venos.launcher.domain.model.ListAlignmentOption
import com.venos.launcher.domain.model.ListSpacingOption
import com.venos.launcher.domain.model.SearchBarPosition
import com.venos.launcher.domain.model.SideMarginOption
import com.venos.launcher.domain.model.SurfaceCornerStyle
import com.venos.launcher.domain.model.TextCaseOption
import com.venos.launcher.domain.model.TextSizeOption
import com.venos.launcher.domain.model.TextWeightOption
import com.venos.launcher.domain.model.ThemeMode
import com.venos.launcher.domain.model.VenosBackup
import java.io.IOException

class BackupValidator(
  private val moshi: Moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build(),
) {
  private val adapter = moshi.adapter(VenosBackup::class.java).lenient()

  fun serialize(backup: VenosBackup): String =
    moshi.adapter(VenosBackup::class.java).indent("  ").toJson(backup)

  fun validateJson(rawJson: String): BackupValidationResult {
    if (rawJson.isBlank()) {
      return BackupValidationResult.Invalid("Backup file is empty.")
    }

    val parsed = try {
      adapter.fromJson(rawJson)
    } catch (e: JsonDataException) {
      return BackupValidationResult.Invalid("Malformed backup JSON: ${e.message ?: "invalid structure"}")
    } catch (e: IOException) {
      return BackupValidationResult.Invalid("Unable to parse backup JSON: ${e.message ?: "read error"}")
    } ?: return BackupValidationResult.Invalid("Backup file could not be decoded.")

    if (parsed.schemaVersion != VenosBackup.CURRENT_SCHEMA_VERSION) {
      return BackupValidationResult.Invalid(
        "Unsupported backup version ${parsed.schemaVersion}. Expected version ${VenosBackup.CURRENT_SCHEMA_VERSION}."
      )
    }

    if (parsed.exportedAtEpochMs <= 0L) {
      return BackupValidationResult.Invalid("Backup timestamp is missing or invalid.")
    }

    val prefError = validatePreferences(parsed.preferences)
    if (prefError != null) {
      return BackupValidationResult.Invalid(prefError)
    }

    for (fav in parsed.favorites) {
      if (ComponentKey.parse(fav.componentKey) == null) {
        return BackupValidationResult.Invalid("Invalid favorite component key: ${fav.componentKey}")
      }
      if (fav.position < 0) {
        return BackupValidationResult.Invalid("Favorite position cannot be negative.")
      }
    }

    for (folder in parsed.folders) {
      if (folder.name.isBlank()) {
        return BackupValidationResult.Invalid("Folder name cannot be blank.")
      }
      if (folder.sortOrder < 0) {
        return BackupValidationResult.Invalid("Folder sort order cannot be negative.")
      }
      for (key in folder.appComponentKeys) {
        if (ComponentKey.parse(key) == null) {
          return BackupValidationResult.Invalid("Invalid component key inside folder '${folder.name}': $key")
        }
      }
    }

    for (hiddenKey in parsed.hiddenApps) {
      if (ComponentKey.parse(hiddenKey) == null) {
        return BackupValidationResult.Invalid("Invalid hidden app component key: $hiddenKey")
      }
    }

    for (alias in parsed.aliases) {
      if (ComponentKey.parse(alias.componentKey) == null) {
        return BackupValidationResult.Invalid("Invalid alias component key: ${alias.componentKey}")
      }
      if (alias.customLabel.isBlank()) {
        return BackupValidationResult.Invalid("Custom label for ${alias.componentKey} cannot be blank.")
      }
    }

    for (recent in parsed.recentLaunches) {
      if (ComponentKey.parse(recent.componentKey) == null) {
        return BackupValidationResult.Invalid("Invalid recent launch component key: ${recent.componentKey}")
      }
      if (recent.lastLaunchedAt < 0L || recent.launchCount < 0) {
        return BackupValidationResult.Invalid("Invalid recent launch metrics for ${recent.componentKey}.")
      }
    }

    return BackupValidationResult.Valid(parsed)
  }

  private fun validatePreferences(prefs: BackupPreferences): String? {
    if (enumOrNull<ThemeMode>(prefs.themeMode) == null) return "Unknown theme mode '${prefs.themeMode}'."
    if (enumOrNull<AccentColor>(prefs.accentColor) == null) return "Unknown accent color '${prefs.accentColor}'."
    if (enumOrNull<SurfaceCornerStyle>(prefs.cornerStyle) == null) return "Unknown corner style '${prefs.cornerStyle}'."
    if (enumOrNull<FontStyleOption>(prefs.fontStyle) == null) return "Unknown font style '${prefs.fontStyle}'."
    if (enumOrNull<TextSizeOption>(prefs.textSize) == null) return "Unknown text size '${prefs.textSize}'."
    if (enumOrNull<TextWeightOption>(prefs.textWeight) == null) return "Unknown text weight '${prefs.textWeight}'."
    if (enumOrNull<TextCaseOption>(prefs.textCase) == null) return "Unknown text case '${prefs.textCase}'."
    if (enumOrNull<IconShapeOption>(prefs.iconShape) == null) return "Unknown icon shape '${prefs.iconShape}'."
    if (enumOrNull<ListSpacingOption>(prefs.listSpacing) == null) return "Unknown list spacing '${prefs.listSpacing}'."
    if (enumOrNull<ListAlignmentOption>(prefs.listAlignment) == null) return "Unknown list alignment '${prefs.listAlignment}'."
    if (enumOrNull<HomeTopPaddingOption>(prefs.homeTopPadding) == null) return "Unknown top spacing '${prefs.homeTopPadding}'."
    if (enumOrNull<SideMarginOption>(prefs.sideMargin) == null) return "Unknown side margin '${prefs.sideMargin}'."
    if (enumOrNull<BackgroundAtmosphere>(prefs.backgroundAtmosphere) == null) return "Unknown atmosphere '${prefs.backgroundAtmosphere}'."
    if (enumOrNull<ClockStyleOption>(prefs.clockStyle) == null) return "Unknown clock style '${prefs.clockStyle}'."
    if (enumOrNull<ClockSizeOption>(prefs.clockSize) == null) return "Unknown clock size '${prefs.clockSize}'."
    if (enumOrNull<ClockTimeFormatOption>(prefs.clockTimeFormat) == null) return "Unknown clock time format '${prefs.clockTimeFormat}'."
    if (enumOrNull<ClockTapAction>(prefs.clockTapAction) == null) return "Unknown clock tap action '${prefs.clockTapAction}'."
    if (enumOrNull<DateFormatOption>(prefs.dateFormat) == null) return "Unknown date format '${prefs.dateFormat}'."
    if (enumOrNull<DateTapAction>(prefs.dateTapAction) == null) return "Unknown date tap action '${prefs.dateTapAction}'."
    if (enumOrNull<SearchBarPosition>(prefs.searchBarPosition) == null) return "Unknown search bar position '${prefs.searchBarPosition}'."
    if (enumOrNull<IndexSideOption>(prefs.alphabetIndexSide) == null) return "Unknown index side '${prefs.alphabetIndexSide}'."
    if (enumOrNull<IndexRailSizeOption>(prefs.alphabetRailSize) == null) return "Unknown index rail size '${prefs.alphabetRailSize}'."
    if (enumOrNull<FavoritesLayoutOption>(prefs.favoritesLayout) == null) return "Unknown favorites layout '${prefs.favoritesLayout}'."
    if (enumOrNull<AppSortOption>(prefs.appSortOption) == null) return "Unknown app sort option '${prefs.appSortOption}'."
    if (enumOrNull<HomeDoubleTapAction>(prefs.doubleTapAction) == null) return "Unknown double-tap action '${prefs.doubleTapAction}'."
    if (prefs.iconSizeDp !in 20..56) return "Icon size ${prefs.iconSizeDp}dp is out of allowed range (20..56)."
    if (prefs.maxRecentApps !in 1..12) return "Max recent apps ${prefs.maxRecentApps} is out of allowed range (1..12)."
    if (prefs.greetingText.length > 60) return "Greeting text exceeds 60 characters."
    return null
  }

  private inline fun <reified T : Enum<T>> enumOrNull(value: String): T? =
    enumValues<T>().firstOrNull { it.name == value }
}
