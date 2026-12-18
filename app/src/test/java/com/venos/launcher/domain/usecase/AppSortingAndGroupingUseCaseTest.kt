package com.venos.launcher.domain.usecase

import com.venos.launcher.domain.model.AppEntry
import com.venos.launcher.domain.model.AppSortOption
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class AppSortingAndGroupingUseCaseTest {

  private val useCase = AppSortingAndGroupingUseCase()

  private fun fakeApp(
    pkg: String,
    label: String,
    isFavorite: Boolean = false,
    isHidden: Boolean = false,
    lastLaunchedAt: Long? = null,
  ): AppEntry = AppEntry(
    componentKey = "$pkg/$pkg.MainActivity",
    packageName = pkg,
    activityName = "$pkg.MainActivity",
    systemLabel = label,
    customLabel = null,
    effectiveLabel = label,
    sortLetter = useCase.computeSortLetter(label),
    isFavorite = isFavorite,
    favoritePosition = if (isFavorite) 0 else null,
    folderIds = emptyList(),
    isHidden = isHidden,
    lastLaunchedAt = lastLaunchedAt,
    launchCount = if (lastLaunchedAt != null) 1 else 0,
  )

  @Test
  fun computeSortLetter_normalizesDiacriticsAndSymbols() {
    assertEquals("E", useCase.computeSortLetter("École"))
    assertEquals("A", useCase.computeSortLetter("  álbum"))
    assertEquals("#", useCase.computeSortLetter("1Password"))
    assertEquals("#", useCase.computeSortLetter("99 Bottles"))
    assertEquals("#", useCase.computeSortLetter(""))
  }

  @Test
  fun buildSections_groupsAlphabeticallyAndPlacesHashLast() {
    val apps = listOf(
      fakeApp("com.num", "1Password"),
      fakeApp("com.b", "Browser"),
      fakeApp("com.a", "Alarm"),
      fakeApp("com.a2", "Álbum"),
    )

    val sections = useCase.buildSections(
      apps = apps,
      hideFavorites = false,
      sortOption = AppSortOption.ALPHABETICAL,
      locale = Locale.US,
    )

    assertEquals(listOf("A", "B", "#"), sections.map { it.letter })
    assertEquals(listOf("Alarm", "Álbum"), sections[0].apps.map { it.effectiveLabel })
    assertEquals(listOf("A", "B", "#"), useCase.extractIndexLetters(sections))
  }

  @Test
  fun buildSections_hidesFavoritesAndHiddenAppsWhenConfigured() {
    val apps = listOf(
      fakeApp("com.fav", "Calendar", isFavorite = true),
      fakeApp("com.hid", "HiddenTool", isHidden = true),
      fakeApp("com.vis", "Notes"),
    )

    val sections = useCase.buildSections(
      apps = apps,
      hideFavorites = true,
      sortOption = AppSortOption.ALPHABETICAL,
      locale = Locale.US,
    )

    assertEquals(1, sections.size)
    assertEquals(listOf("Notes"), sections[0].apps.map { it.effectiveLabel })
  }

  @Test
  fun buildSections_recentFirstPlacesRecentlyOpenedStarSectionAtTop() {
    val apps = listOf(
      fakeApp("com.old", "Alpha", lastLaunchedAt = 1_000L),
      fakeApp("com.new", "Zeta", lastLaunchedAt = 5_000L),
      fakeApp("com.never", "Beta", lastLaunchedAt = null),
    )

    val sections = useCase.buildSections(
      apps = apps,
      hideFavorites = false,
      sortOption = AppSortOption.RECENT_FIRST,
      locale = Locale.US,
    )

    assertEquals(listOf("★", "B"), sections.map { it.letter })
    assertEquals(listOf("Zeta", "Alpha"), sections[0].apps.map { it.effectiveLabel })
  }
}
