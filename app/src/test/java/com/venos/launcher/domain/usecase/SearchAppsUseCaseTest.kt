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
  @Test
  fun search_preparedIndexMatchesListBasedSearchAcrossQueries() {
    val apps = listOf(
      app("com.example.mail", "Gmail", customLabel = "Work Inbox"),
      app("com.example.cafe", "Café Notes"),
      app("com.example.hidden", "Hidden Notes", isHidden = true),
      app("com.example.calendar", "Planner"),
    )
    val index = searchUseCase.index(apps)

    listOf("work", "gmail", "cafe", "notes", "calendar", "", "  ").forEach { query ->
      assertEquals(
        searchUseCase.search(apps, query, includePackageNames = true),
        searchUseCase.search(index, query, includePackageNames = true),
      )
    }
  }

  @Test
  fun search_preparedIndexReflectsTheCatalogSnapshot() {
    val original = app("com.example.mail", "Gmail")
    val originalIndex = searchUseCase.index(listOf(original))
    val renamed = original.copy(
      customLabel = "Inbox",
      effectiveLabel = "Inbox",
    )
    val updatedIndex = searchUseCase.index(listOf(renamed))

    assertEquals("Gmail", searchUseCase.search(originalIndex, "gmail").single().app.effectiveLabel)
    assertEquals("Inbox", searchUseCase.search(updatedIndex, "inbox").single().app.effectiveLabel)
  }

  @Test
  fun search_excludesHiddenAppsUnlessExplicitlyIncluded() {
    val apps = listOf(
      app("com.visible.notes", "Notes"),
      app("com.hidden.notes", "Notes Vault", isHidden = true),
    )

    assertEquals(
      listOf("com.visible.notes"),
      searchUseCase.search(apps, "notes").map { it.app.packageName },
    )
    assertEquals(
      listOf("com.hidden.notes", "com.visible.notes"),
      searchUseCase.search(apps, "notes", includeHidden = true)
        .sortedBy { it.app.packageName }
        .map { it.app.packageName },
    )
  }

  @Test
  fun search_respectsPackageNameSearchPreference() {
    val apps = listOf(app("com.example.calendar", "Planner"))

    assertTrue(searchUseCase.search(apps, "calendar", includePackageNames = false).isEmpty())
    assertEquals(
      SearchMatchTier.PACKAGE_NAME,
      searchUseCase.search(apps, "calendar", includePackageNames = true).single().matchTier,
    )
  }

  @Test
  fun search_blankQueryOrdersMostRecentlyUsedFirst() {
    val apps = listOf(
      app("com.example.alpha", "Alpha"),
      app("com.example.beta", "Beta").copy(lastLaunchedAt = 20L),
      app("com.example.gamma", "Gamma").copy(lastLaunchedAt = 10L),
    )

    assertEquals(
      listOf("Beta", "Gamma", "Alpha"),
      searchUseCase.search(apps, "   ").map { it.app.effectiveLabel },
    )
  }

  @Test
  fun search_customAliasAndOriginalLabelAreBothSearchable() {
    val apps = listOf(
      app("com.example.mail", "Gmail", customLabel = "Work Inbox"),
    )

    assertEquals("Work Inbox", searchUseCase.search(apps, "work inbox").single().app.effectiveLabel)
    assertEquals("Work Inbox", searchUseCase.search(apps, "gmail").single().app.effectiveLabel)
  }

  @Test
  fun search_matchesWordPrefixesAcrossSupportedSeparators() {
    val apps = listOf(
      app("com.example.photo", "Photo-Editor"),
      app("com.example.audio", "Audio_Player"),
      app("com.example.google", "Google.Photos"),
      app("com.example.graph", "Graphite"),
    )

    assertEquals("Photo-Editor", searchUseCase.search(apps, "ed", includePackageNames = false).single().app.effectiveLabel)
    assertEquals("Audio_Player", searchUseCase.search(apps, "pl", includePackageNames = false).single().app.effectiveLabel)
    val phResults = searchUseCase.search(apps, "ph", includePackageNames = false)
    assertEquals(
      SearchMatchTier.PREFIX_LABEL,
      phResults.first { it.app.effectiveLabel == "Photo-Editor" }.matchTier,
    )
    assertEquals(
      SearchMatchTier.WORD_PREFIX_LABEL,
      phResults.first { it.app.effectiveLabel == "Google.Photos" }.matchTier,
    )
    assertEquals(
      SearchMatchTier.SUBSTRING_LABEL,
      phResults.first { it.app.effectiveLabel == "Graphite" }.matchTier,
    )
  }

  @Test
  fun search_matchesAccentedLabelsUsingNormalizedQuery() {
    val apps = listOf(
      app("com.example.cafe", "Café Notes"),
      app("com.example.other", "Other"),
    )

    val results = searchUseCase.search(apps, "cafe", includePackageNames = false)

    assertEquals(listOf("com.example.cafe"), results.map { it.app.packageName })
    assertEquals(SearchMatchTier.PREFIX_LABEL, results.single().matchTier)
  }

  @Test
  fun search_blankQueryStillExcludesHiddenApps() {
    val apps = listOf(
      app("com.example.visible", "Visible"),
      app("com.example.hidden", "Hidden", isHidden = true),
    )

    assertEquals(
      listOf("Visible"),
      searchUseCase.search(apps, "  ").map { it.app.effectiveLabel },
    )
    assertEquals(
      listOf("Hidden", "Visible"),
      searchUseCase.search(apps, "  ", includeHidden = true)
        .map { it.app.effectiveLabel },
    )
  }

  @Test
  fun search_usesComponentKeyAsFinalStableTieBreaker() {
    val apps = listOf(
      app("com.example.zeta", "Notes"),
      app("com.example.alpha", "Notes"),
    )

    assertEquals(
      listOf("com.example.alpha", "com.example.zeta"),
      searchUseCase.search(apps, "notes", includePackageNames = false)
        .map { it.app.packageName },
    )
  }

  @Test
  fun search_prefersFavoritesWithinTheSameMatchTier() {
    val apps = listOf(
      app("com.example.notes", "Notes"),
      app("com.example.notesplus", "Notes").copy(isFavorite = true),
    )

    assertEquals(
      listOf("com.example.notesplus", "com.example.notes"),
      searchUseCase.search(apps, "notes").map { it.app.packageName },
    )
  }

}
