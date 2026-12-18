package com.venos.launcher.domain.usecase

import com.venos.launcher.domain.model.AppEntry
import com.venos.launcher.domain.model.AppSection
import com.venos.launcher.domain.model.AppSortOption
import java.text.Collator
import java.text.Normalizer
import java.util.Locale

class AppSortingAndGroupingUseCase {

  fun computeSortLetter(label: String): String {
    val trimmed = label.trim()
    if (trimmed.isEmpty()) return "#"
    val normalized = Normalizer.normalize(trimmed, Normalizer.Form.NFD)
      .replace("\\p{InCombiningDiacriticalMarks}+".toRegex(), "")
    val first = normalized.firstOrNull { !it.isWhitespace() } ?: return "#"
    val upper = first.uppercaseChar()
    return if (upper in 'A'..'Z') upper.toString() else "#"
  }

  fun sortApps(
    apps: List<AppEntry>,
    sortOption: AppSortOption = AppSortOption.ALPHABETICAL,
    locale: Locale = Locale.getDefault(),
  ): List<AppEntry> {
    val collator = Collator.getInstance(locale).apply { strength = Collator.PRIMARY }
    val alphaComparator = Comparator<AppEntry> { a, b ->
      val labelCmp = collator.compare(a.effectiveLabel, b.effectiveLabel)
      if (labelCmp != 0) labelCmp else a.componentKey.compareTo(b.componentKey)
    }

    return when (sortOption) {
      AppSortOption.ALPHABETICAL -> apps.sortedWith(alphaComparator)
      AppSortOption.RECENT_FIRST -> apps.sortedWith { a, b ->
        val aTime = a.lastLaunchedAt ?: 0L
        val bTime = b.lastLaunchedAt ?: 0L
        when {
          aTime != bTime -> bTime.compareTo(aTime)
          else -> alphaComparator.compare(a, b)
        }
      }
    }
  }

  fun buildSections(
    apps: List<AppEntry>,
    hideFavorites: Boolean,
    sortOption: AppSortOption,
    locale: Locale = Locale.getDefault(),
  ): List<AppSection> {
    val visible = apps.filter { app ->
      !app.isHidden && (!hideFavorites || !app.isFavorite)
    }
    val sorted = sortApps(visible, sortOption, locale)

    if (sortOption == AppSortOption.RECENT_FIRST) {
      val recent = sorted.filter { (it.lastLaunchedAt ?: 0L) > 0L }
      val rest = sorted.filter { (it.lastLaunchedAt ?: 0L) <= 0L }
      val sections = mutableListOf<AppSection>()
      if (recent.isNotEmpty()) {
        sections.add(AppSection(letter = "★", apps = recent))
      }
      sections.addAll(groupAlphabetically(rest))
      return sections
    }

    return groupAlphabetically(sorted)
  }

  fun groupAlphabetically(sortedApps: List<AppEntry>): List<AppSection> {
    if (sortedApps.isEmpty()) return emptyList()
    val grouped = linkedMapOf<String, MutableList<AppEntry>>()
    for (app in sortedApps) {
      val letter = app.sortLetter.ifBlank { computeSortLetter(app.effectiveLabel) }
      grouped.getOrPut(letter) { mutableListOf() }.add(app)
    }
    // Keep # at the end when grouping alphabetically
    val keys = grouped.keys.sortedWith { a, b ->
      when {
        a == "#" && b == "#" -> 0
        a == "#" -> 1
        b == "#" -> -1
        else -> a.compareTo(b)
      }
    }
    return keys.map { key -> AppSection(letter = key, apps = grouped.getValue(key)) }
  }

  fun extractIndexLetters(sections: List<AppSection>): List<String> =
    sections.map { it.letter }.distinct()
}
