package com.venos.launcher.domain.usecase

import com.venos.launcher.domain.model.BackupAlias
import com.venos.launcher.domain.model.BackupFavorite
import com.venos.launcher.domain.model.BackupFolder
import com.venos.launcher.domain.model.BackupPreferences
import com.venos.launcher.domain.model.BackupValidationResult
import com.venos.launcher.domain.model.VenosBackup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupValidatorTest {

  private val validator = BackupValidator()

  @Test
  fun validateJson_acceptsValidSerializedBackup() {
    val backup = VenosBackup(
      schemaVersion = VenosBackup.CURRENT_SCHEMA_VERSION,
      exportedAtEpochMs = 1_700_000_000_000L,
      preferences = BackupPreferences(
        themeMode = "AMOLED",
        accentColor = "COBALT",
        cornerStyle = "PILLOW",
        fontStyle = "GEOMETRIC",
        homeTopPadding = "THUMB_REACH",
        sideMargin = "WIDE",
        clockStyle = "SPLIT",
        clockSize = "LARGE",
        clockTimeFormat = "MILITARY",
        clockTapAction = "SEARCH",
        dateFormat = "WEEK_NUMBER",
        dateTapAction = "NONE",
        alphabetRailSize = "COMFORTABLE",
        doubleTapAction = "TOGGLE_THEME",
        iconShape = "CIRCLE",
        iconSizeDp = 40,
      ),
      favorites = listOf(BackupFavorite("com.example.mail/com.example.mail.MainActivity", 0)),
      folders = listOf(BackupFolder("Work", 0, listOf("com.example.mail/com.example.mail.MainActivity"))),
      hiddenApps = listOf("com.example.bloat/com.example.bloat.Main"),
      aliases = listOf(BackupAlias("com.example.mail/com.example.mail.MainActivity", "Inbox")),
    )

    val json = validator.serialize(backup)
    val result = validator.validateJson(json)
    assertTrue(result is BackupValidationResult.Valid)
    val valid = result as BackupValidationResult.Valid
    assertEquals("AMOLED", valid.backup.preferences.themeMode)
    assertEquals("PILLOW", valid.backup.preferences.cornerStyle)
    assertEquals("THUMB_REACH", valid.backup.preferences.homeTopPadding)
    assertEquals("LARGE", valid.backup.preferences.clockSize)
    assertEquals("TOGGLE_THEME", valid.backup.preferences.doubleTapAction)
    assertEquals("SPLIT", valid.backup.preferences.clockStyle)
    assertEquals("MILITARY", valid.backup.preferences.clockTimeFormat)
    assertEquals("WEEK_NUMBER", valid.backup.preferences.dateFormat)
    assertEquals("Work", valid.backup.folders.first().name)
  }

  @Test
  fun validateJson_rejectsMalformedUnsupportedAndOutOfBoundsBackups() {
    assertTrue(validator.validateJson("") is BackupValidationResult.Invalid)
    assertTrue(validator.validateJson("{not valid json") is BackupValidationResult.Invalid)

    val wrongVersion = VenosBackup(
      schemaVersion = 99,
      exportedAtEpochMs = 1_700_000_000_000L,
      preferences = BackupPreferences(),
    )
    assertTrue(validator.validateJson(validator.serialize(wrongVersion)) is BackupValidationResult.Invalid)

    val invalidComponent = VenosBackup(
      schemaVersion = 1,
      exportedAtEpochMs = 1_700_000_000_000L,
      preferences = BackupPreferences(),
      favorites = listOf(BackupFavorite("missing_slash", 0)),
    )
    assertTrue(validator.validateJson(validator.serialize(invalidComponent)) is BackupValidationResult.Invalid)

    val badIconSize = VenosBackup(
      schemaVersion = 1,
      exportedAtEpochMs = 1_700_000_000_000L,
      preferences = BackupPreferences(iconSizeDp = 500),
    )
    assertTrue(validator.validateJson(validator.serialize(badIconSize)) is BackupValidationResult.Invalid)

    val blankFolder = VenosBackup(
      schemaVersion = 1,
      exportedAtEpochMs = 1_700_000_000_000L,
      preferences = BackupPreferences(),
      folders = listOf(BackupFolder("   ", 0)),
    )
    assertTrue(validator.validateJson(validator.serialize(blankFolder)) is BackupValidationResult.Invalid)
  }
}
