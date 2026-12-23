package com.venos.launcher.ui

import androidx.compose.foundation.layout.size
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import com.venos.launcher.domain.model.LauncherPreferences
import com.venos.launcher.domain.model.TextSizeOption
import com.venos.launcher.domain.model.ThemeMode
import com.venos.launcher.domain.usecase.SearchAppsUseCase
import com.venos.launcher.platform.apps.InstalledAppsProvider
import com.venos.launcher.ui.onboarding.OnboardingScreen
import com.venos.launcher.ui.search.SearchOverlay
import com.venos.launcher.ui.theme.VenosTheme
import androidx.test.core.app.ApplicationProvider
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.venos.launcher.domain.model.AppEntry
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LauncherUiFlowsTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  @Test
  fun onboardingFlow_advancesAndCanBeSkipped() {
    var completed = false
    var selectedTheme = ThemeMode.SYSTEM

    composeTestRule.setContent {
      var prefs by remember { mutableStateOf(LauncherPreferences()) }
      VenosTheme(preferences = prefs) {
        OnboardingScreen(
          preferences = prefs,
          isDefaultLauncher = false,
          onSelectTheme = {
            selectedTheme = it
            prefs = prefs.copy(themeMode = it)
          },
          onSelectTextSize = { prefs = prefs.copy(textSize = it) },
          onToggleIcons = { prefs = prefs.copy(showAppIcons = it) },
          onRequestDefaultLauncher = {},
          onOpenHomeSettings = {},
          onCompleteOnboarding = { completed = true },
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Welcome to Venos").assertIsDisplayed()
    composeTestRule.onNodeWithTag("onboarding_next_button").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithText("Tailor your space").assertIsDisplayed()
    composeTestRule.onNodeWithTag("onboarding_theme_amoled").performClick()
    composeTestRule.waitForIdle()
    assertTrue(selectedTheme == ThemeMode.AMOLED)

    composeTestRule.onNodeWithTag("onboarding_skip_button").performClick()
    composeTestRule.waitForIdle()
    assertTrue(completed)
  }

  @Test
  fun searchOverlay_filtersAppsAndSupportsClearButton() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appsProvider = InstalledAppsProvider(context)
    val searchUseCase = SearchAppsUseCase()
    val sampleApps = listOf(
      AppEntry(
        componentKey = "com.example.notes/com.example.notes.Main",
        packageName = "com.example.notes",
        activityName = "com.example.notes.Main",
        systemLabel = "Notes",
        customLabel = null,
        effectiveLabel = "Notes",
        sortLetter = "N",
        isFavorite = false,
        favoritePosition = null,
        folderIds = emptyList(),
        isHidden = false,
        lastLaunchedAt = null,
        launchCount = 0,
      ),
      AppEntry(
        componentKey = "com.example.music/com.example.music.Main",
        packageName = "com.example.music",
        activityName = "com.example.music.Main",
        systemLabel = "Music",
        customLabel = null,
        effectiveLabel = "Music",
        sortLetter = "M",
        isFavorite = false,
        favoritePosition = null,
        folderIds = emptyList(),
        isHidden = false,
        lastLaunchedAt = null,
        launchCount = 0,
      ),
    )

    composeTestRule.setContent {
      var query by remember { mutableStateOf("") }
      val results = searchUseCase.search(sampleApps, query)
      VenosTheme(preferences = LauncherPreferences(showAppIcons = false)) {
        SearchOverlay(
          query = query,
          results = results,
          preferences = LauncherPreferences(showAppIcons = false),
          appsProvider = appsProvider,
          onQueryChange = { query = it },
          onLaunchApp = {},
          onLongPressApp = {},
          onClose = {},
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("search_input").performTextInput("not")
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("search_result_com.example.notes").assertIsDisplayed()

    composeTestRule.onNodeWithTag("search_clear_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("search_result_com.example.music").assertIsDisplayed()
  }

  @Test
  fun searchOverlay_doesNotLaunchOrAcceptClicksFromStaleResults() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appsProvider = InstalledAppsProvider(context)
    val searchUseCase = SearchAppsUseCase()
    val notesApp = AppEntry(
      componentKey = "com.example.notes/com.example.notes.Main",
      packageName = "com.example.notes",
      activityName = "com.example.notes.Main",
      systemLabel = "Notes",
      customLabel = null,
      effectiveLabel = "Notes",
      sortLetter = "N",
      isFavorite = false,
      favoritePosition = null,
      folderIds = emptyList(),
      isHidden = false,
      lastLaunchedAt = null,
      launchCount = 0,
    )
    var launched = false

    composeTestRule.setContent {
      var query by remember { mutableStateOf("n") }
      // Deliberately keep the result generation label behind the live query to
      // model the debounce window while the user continues typing.
      val results = searchUseCase.search(listOf(notesApp), "n")
      VenosTheme(preferences = LauncherPreferences(showAppIcons = false)) {
        SearchOverlay(
          query = query,
          results = results,
          resultsQuery = "n",
          preferences = LauncherPreferences(
            showAppIcons = false,
            autoLaunchSingleSearchResult = true,
          ),
          appsProvider = appsProvider,
          onQueryChange = { query = it },
          onLaunchApp = { launched = true },
          onLongPressApp = {},
          onClose = {},
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("search_input").performTextInput("o")
    composeTestRule.waitForIdle()

    // A one-result prefix match must not auto-launch until its query is current.
    assertTrue(!launched)
    composeTestRule.onNodeWithTag("search_result_com.example.notes").assertIsDisplayed()
    composeTestRule.onNodeWithTag("search_result_com.example.notes").assertIsNotEnabled()
    assertTrue(!launched)
  }

  @Test
  fun alphabetIndexRail_selectsLetterOnTap() {
    var selectedLetter: String? = null
    composeTestRule.setContent {
      VenosTheme(preferences = LauncherPreferences()) {
        androidx.compose.foundation.layout.Box(
          modifier = androidx.compose.ui.Modifier.size(width = 240.dp, height = 420.dp)
        ) {
          com.venos.launcher.ui.home.AlphabetIndexRail(
            letters = listOf("A", "B", "C", "M", "Z"),
            side = com.venos.launcher.domain.model.IndexSideOption.RIGHT,
            popOutEnabled = true,
            hapticsEnabled = false,
            onSelectLetter = { letter, _ -> selectedLetter = letter },
            modifier = androidx.compose.ui.Modifier.align(androidx.compose.ui.Alignment.CenterEnd),
          )
        }
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("M").performClick()
    composeTestRule.waitForIdle()
    assertTrue(selectedLetter == "M")

    // Verify touching and holding the rail pops out the floating indicator bubble
    composeTestRule.onNodeWithTag("alphabet_index_rail").performTouchInput {
      down(center)
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("alphabet_scrub_indicator").assertIsDisplayed()
    composeTestRule.onNodeWithTag("alphabet_index_rail").performTouchInput {
      up()
    }
  }

  @Test
  fun settingsScreen_appliesLookPresetAndFiltersSections() {
    var latestPrefs = LauncherPreferences()
    composeTestRule.setContent {
      var prefs by remember { mutableStateOf(LauncherPreferences()) }
      val snackbar = remember { androidx.compose.material3.SnackbarHostState() }
      VenosTheme(preferences = prefs) {
        com.venos.launcher.ui.settings.SettingsScreen(
          uiState = com.venos.launcher.ui.settings.SettingsUiState(preferences = prefs),
          isDefaultLauncher = false,
          snackbarHostState = snackbar,
          onUpdatePreferences = { transform ->
            prefs = transform(prefs)
            latestPrefs = prefs
          },
          onRequestDefaultLauncher = {},
          onOpenManageFavorites = {},
          onOpenManageFolders = {},
          onOpenHiddenApps = {},
          onOpenCustomLabels = {},
          onOpenManageWidgets = {},
          onClearRecentLaunches = {},
          onExportBackup = {},
          onImportBackup = {},
          onResetToDefaults = {},
          onBack = {},
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("settings_live_preview").assertIsDisplayed()
    composeTestRule.onNodeWithTag("settings_preview_clock").assertIsDisplayed()

    composeTestRule.onNodeWithTag("settings_list")
      .performScrollToNode(hasTestTag("settings_preset_midnight_oled"))
    composeTestRule.onNodeWithTag("settings_preset_midnight_oled").performClick()
    composeTestRule.waitForIdle()
    assertTrue(latestPrefs.themeMode == ThemeMode.AMOLED)
    assertTrue(latestPrefs.monochromeIcons)
    composeTestRule.onNodeWithTag("settings_live_preview").assertIsDisplayed()
    composeTestRule.onNodeWithTag("settings_live_preview_badge").assertIsDisplayed()

    // Scroll to Clock style and tap Bold: preview stays visible automatically and reflects Bold clock
    composeTestRule.onNodeWithTag("settings_list")
      .performScrollToNode(hasTestTag("settings_clock_style_bold"))
    composeTestRule.onNodeWithTag("settings_clock_style_bold").performClick()
    composeTestRule.waitForIdle()
    assertTrue(latestPrefs.clockStyle == com.venos.launcher.domain.model.ClockStyleOption.BOLD)
    composeTestRule.onNodeWithTag("settings_live_preview").assertIsDisplayed()
    composeTestRule.onNodeWithTag("settings_preview_clock").assertIsDisplayed()
    composeTestRule.onNodeWithText("Clock: Bold").assertIsDisplayed()
    composeTestRule.onNodeWithTag("settings_clock_style_binary").assertDoesNotExist()

    // Verify new themes appear and apply cleanly
    composeTestRule.onNodeWithTag("settings_list")
      .performScrollToNode(hasTestTag("settings_theme_midnight"))
    composeTestRule.onNodeWithTag("settings_theme_midnight").performClick()
    composeTestRule.waitForIdle()
    assertTrue(latestPrefs.themeMode == ThemeMode.MIDNIGHT)
    composeTestRule.onNodeWithText("Theme: Midnight Navy").assertIsDisplayed()

    composeTestRule.onNodeWithTag("settings_list")
      .performScrollToNode(hasTestTag("settings_filter_input"))
    composeTestRule.onNodeWithTag("settings_filter_input").performTextInput("double-tap")
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("settings_live_preview").assertIsDisplayed()
    composeTestRule.onNodeWithTag("settings_list")
      .performScrollToNode(hasText("Double-tap empty space"))
    composeTestRule.onNodeWithText("Double-tap empty space").assertIsDisplayed()
  }
}
