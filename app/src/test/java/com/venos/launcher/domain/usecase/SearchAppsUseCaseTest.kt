package com.venos.launcher.domain.usecase

import com.venos.launcher.domain.model.AppEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchAppsUseCaseTest {

  private val searchUseCase = SearchAppsUseCase()

  private fun app(
    pkg: String,
    systemLabel: String,
    customLabel: String? = null,
    isHidden: Boolean = false,
  ): AppEntry = AppEntry(
    componentKey = "$pkg/$pkg.MainActivity",
    packageName = pkg,
    activityName = "$pkg.MainActivity",
    systemLabel = systemLabel,
    customLabel = customLabel,
    effectiveLabel = customLabel ?: systemLabel,
    sortLetter = "A",
    isFavorite = false,
    favoritePosition = null,
    folderIds = emptyList(),
    isHidden = isHidden,
    lastLaunchedAt = null,
    launchCount = 0,
  )

  @Test
  fun normalize_stripsAccentsAndWhitespace() {
    assertEquals("cafe notes", searchUseCase.normalize("  Café   Nótes "))
  }

  @Test
  fun search_ranksExactBeforePrefixBeforeWordBeforeSubstringBeforeFuzzyBeforePackage() {
    val apps = listOf(
      app("com.example.cam", "Supercamera"),
      app("com.camera.hiddenpkg", "Lens Studio"),
      app("com.example.camfx", "Camera"),
      app("com.example.campro", "Camera Pro"),
      app("com.example.cma", "Clam Era"),
      app("com.example.mycam", "My Camera"),
    )

    val results = searchUseCase.search(apps, "camera", includePackageNames = true)
    assertEquals(
      listOf("Camera", "Camera Pro", "My Camera", "Supercamera", "Clam Era", "Lens Studio"),
      results.map { it.app.effectiveLabel },
    )
    assertEquals(SearchMatchTier.EXACT_LABEL, results[0].matchTier)
    assertEquals(SearchMatchTier.PREFIX_LABEL, results[1].matchTier)
    assertEquals(SearchMatchTier.WORD_PREFIX_LABEL, results[2].matchTier)
    assertEquals(SearchMatchTier.SUBSTRING_LABEL, results[3].matchTier)
    assertEquals(SearchMatchTier.FUZZY_LABEL, results[4].matchTier)
    assertEquals(SearchMatchTier.PACKAGE_NAME, results[5].matchTier)
  }

  @Test
  fun search_supportsFuzzyMatchAndCustomAliasesAndExcludesHidden() {
    val apps = listOf(
      app("com.google.android.gm", "Gmail", customLabel = "Work Mail"),
      app("com.secret.vault", "Work Vault", isHidden = true),
    )

    val aliasResults = searchUseCase.search(apps, "wml")
    assertEquals(1, aliasResults.size)
    assertEquals("Work Mail", aliasResults.first().app.effectiveLabel)
    assertEquals(SearchMatchTier.FUZZY_LABEL, aliasResults.first().matchTier)

    // System label still remains searchable when aliased
    val systemLabelResults = searchUseCase.search(apps, "gmail")
    assertTrue(systemLabelResults.any { it.app.packageName == "com.google.android.gm" })
  }
}
