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

class SearchAppsUseCase {

  fun normalize(text: String): String {
    if (text.isBlank()) return ""
    val decomposed = Normalizer.normalize(text.trim(), Normalizer.Form.NFD)
    return DIACRITIC_REGEX.replace(decomposed, "")
      .lowercase(Locale.ROOT)
      .replace(WHITESPACE_REGEX, " ")
      .trim()
  }

  fun search(
    apps: List<AppEntry>,
    rawQuery: String,
    includeHidden: Boolean = false,
    includePackageNames: Boolean = true,
  ): List<SearchResult> {
    val query = normalize(rawQuery)
    val candidates = if (includeHidden) apps else apps.filter { !it.isHidden }
    if (query.isEmpty()) {
      return candidates
        .sortedWith(
          compareByDescending<AppEntry> { it.lastLaunchedAt ?: 0L }
            .thenBy { normalize(it.effectiveLabel) }
        )
        .map { SearchResult(it, SearchMatchTier.PREFIX_LABEL) }
    }

    val results = mutableListOf<SearchResult>()
    for (app in candidates) {
      val tier = evaluateMatchTier(app, query, includePackageNames)
      if (tier != null) {
        results.add(SearchResult(app = app, matchTier = tier))
      }
    }

    return results.sortedWith(
      compareBy<SearchResult> { it.matchTier.priority }
        .thenByDescending { it.app.isFavorite }
        .thenByDescending { it.app.lastLaunchedAt ?: 0L }
        .thenBy { normalize(it.app.effectiveLabel) }
        .thenBy { it.app.componentKey }
    )
  }

  private fun evaluateMatchTier(
    app: AppEntry,
    normalizedQuery: String,
    includePackageNames: Boolean,
  ): SearchMatchTier? {
    val labelCandidates = buildList {
      add(normalize(app.effectiveLabel))
      val sys = normalize(app.systemLabel)
      if (sys != first()) add(sys)
    }

    var bestTier: SearchMatchTier? = null
    for (candidate in labelCandidates) {
      val tier = when {
        candidate == normalizedQuery -> SearchMatchTier.EXACT_LABEL
        candidate.startsWith(normalizedQuery) -> SearchMatchTier.PREFIX_LABEL
        matchesWordPrefix(candidate, normalizedQuery) -> SearchMatchTier.WORD_PREFIX_LABEL
        candidate.contains(normalizedQuery) -> SearchMatchTier.SUBSTRING_LABEL
        normalizedQuery.length >= 2 && isFuzzySubsequence(normalizedQuery, candidate) ->
          SearchMatchTier.FUZZY_LABEL
        else -> null
      }
      if (tier != null && (bestTier == null || tier.priority < bestTier.priority)) {
        bestTier = tier
      }
    }

    if (bestTier != null) return bestTier

    if (includePackageNames) {
      val pkg = normalize(app.packageName)
      if (pkg.contains(normalizedQuery)) {
        return SearchMatchTier.PACKAGE_NAME
      }
    }
    return null
  }

  private fun matchesWordPrefix(label: String, query: String): Boolean {
    // Scan separators in place instead of allocating a token list for every
    // installed app on each debounced search update.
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
      if (query[qi] == target[ti]) {
        qi++
      }
      ti++
    }
    return qi == query.length
  }

  companion object {
    private val DIACRITIC_REGEX = "\\p{InCombiningDiacriticalMarks}+".toRegex()
    private val WHITESPACE_REGEX = "\\s+".toRegex()
  }
}
