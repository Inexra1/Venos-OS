package com.venos.launcher.domain.usecase

import com.venos.launcher.domain.model.AppEntry
import java.text.Normalizer
import java.util.Locale

enum class SearchMatchTier(val priority: Int) {
  EXACT_LABEL(0),
  PREFIX_LABEL(1),
  WORD_PREFIX_LABEL(2),
  SUBSTRING_LABEL(3),
  FUZZY_LABEL(4),
  PACKAGE_NAME(5),
}

data class SearchResult(
  val app: AppEntry,
  val matchTier: SearchMatchTier,
)

/**
 * A catalog snapshot with normalized searchable fields prepared once per catalog
 * update, rather than once for every keystroke.
 */
class SearchIndex internal constructor(internal val entries: List<IndexedApp>)

internal data class IndexedApp(
  val app: AppEntry,
  val effectiveLabel: String,
  val systemLabel: String,
  val packageName: String,
)

class SearchAppsUseCase {

  fun normalize(text: String): String {
    if (text.isBlank()) return ""
    val decomposed = Normalizer.normalize(text.trim(), Normalizer.Form.NFD)
    return DIACRITIC_REGEX.replace(decomposed, "")
      .lowercase(Locale.ROOT)
      .replace(WHITESPACE_REGEX, " ")
      .trim()
  }

  fun index(apps: List<AppEntry>): SearchIndex = SearchIndex(
    apps.map { app ->
      IndexedApp(
        app = app,
        effectiveLabel = normalize(app.effectiveLabel),
        systemLabel = if (app.systemLabel == app.effectiveLabel) {
          ""
        } else {
          normalize(app.systemLabel)
        },
        packageName = normalize(app.packageName),
      )
    }
  )

  fun search(
    apps: List<AppEntry>,
    rawQuery: String,
    includeHidden: Boolean = false,
    includePackageNames: Boolean = true,
  ): List<SearchResult> = search(
    index = index(apps),
    rawQuery = rawQuery,
    includeHidden = includeHidden,
    includePackageNames = includePackageNames,
  )

  fun search(
    index: SearchIndex,
    rawQuery: String,
    includeHidden: Boolean = false,
    includePackageNames: Boolean = true,
  ): List<SearchResult> {
    val query = normalize(rawQuery)
    if (query.isEmpty()) {
      return index.entries.asSequence()
        .filter { includeHidden || !it.app.isHidden }
        .sortedWith(
          compareByDescending<IndexedApp> { it.app.lastLaunchedAt ?: 0L }
            .thenBy { it.effectiveLabel }
        )
        .map { SearchResult(it.app, SearchMatchTier.PREFIX_LABEL) }
        .toList()
    }

    val results = mutableListOf<Pair<IndexedApp, SearchMatchTier>>()
    for (entry in index.entries) {
      if (!includeHidden && entry.app.isHidden) continue
      val tier = evaluateMatchTier(entry, query, includePackageNames)
      if (tier != null) {
        results.add(entry to tier)
      }
    }

    return results.sortedWith(
      compareBy<Pair<IndexedApp, SearchMatchTier>> { it.second.priority }
        .thenByDescending { it.first.app.isFavorite }
        .thenByDescending { it.first.app.lastLaunchedAt ?: 0L }
        .thenBy { it.first.effectiveLabel }
        .thenBy { it.first.app.componentKey }
    ).map { (entry, tier) -> SearchResult(entry.app, tier) }
  }

  private fun evaluateMatchTier(
    entry: IndexedApp,
    query: String,
    includePackageNames: Boolean,
  ): SearchMatchTier? {
    val effectiveTier = evaluateLabel(entry.effectiveLabel, query)
    val systemTier = entry.systemLabel.takeIf { it.isNotEmpty() }
      ?.let { evaluateLabel(it, query) }
    val bestTier = when {
      effectiveTier == null -> systemTier
      systemTier == null -> effectiveTier
      effectiveTier.priority <= systemTier.priority -> effectiveTier
      else -> systemTier
    }

    if (bestTier != null) return bestTier
    if (includePackageNames && entry.packageName.contains(query)) {
      return SearchMatchTier.PACKAGE_NAME
    }
    return null
  }

  private fun evaluateLabel(candidate: String, query: String): SearchMatchTier? =
    when {
      candidate == query -> SearchMatchTier.EXACT_LABEL
      candidate.startsWith(query) -> SearchMatchTier.PREFIX_LABEL
      matchesWordPrefix(candidate, query) -> SearchMatchTier.WORD_PREFIX_LABEL
      candidate.contains(query) -> SearchMatchTier.SUBSTRING_LABEL
      query.length >= 2 && isFuzzySubsequence(query, candidate) -> SearchMatchTier.FUZZY_LABEL
      else -> null
    }

  private fun matchesWordPrefix(label: String, query: String): Boolean {
    var index = 0
    while (index < label.length) {
      val isWordStart = index == 0 || label[index - 1] == ' ' ||
        label[index - 1] == '-' || label[index - 1] == '_' ||
        label[index - 1] == '.'
      if (isWordStart && label.startsWith(query, index)) return true
      index++
    }
    return false
  }

  private fun isFuzzySubsequence(query: String, target: String): Boolean {
    var qi = 0
    var ti = 0
    while (qi < query.length && ti < target.length) {
      if (query[qi] == target[ti]) qi++
      ti++
    }
    return qi == query.length
  }

  companion object {
    private val DIACRITIC_REGEX = "\\p{InCombiningDiacriticalMarks}+".toRegex()
    private val WHITESPACE_REGEX = "\\s+".toRegex()
  }
}
