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
    if (query.isEmpty()) {
      val candidates = if (includeHidden) apps else apps.filter { !it.isHidden }
      return candidates
        .sortedWith(
          compareByDescending<AppEntry> { it.lastLaunchedAt ?: 0L }
            .thenBy { normalize(it.effectiveLabel) }
        )
        .map { SearchResult(it, SearchMatchTier.PREFIX_LABEL) }
    }

    val results = mutableListOf<SearchResult>()
    for (app in apps) {
      // Skip hidden entries in place rather than allocating a filtered copy of
      // the complete app catalog on every non-empty search update.
      if (!includeHidden && app.isHidden) continue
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
    // Evaluate the effective label and original system label directly. Building
    // a temporary list for every installed app on each query creates avoidable
    // short-lived allocations while the user types.
    val effectiveTier = evaluateLabel(app.effectiveLabel, normalizedQuery)
    val systemTier = if (app.systemLabel == app.effectiveLabel) {
      null
    } else {
      evaluateLabel(app.systemLabel, normalizedQuery)
    }
    val bestTier = when {
      effectiveTier == null -> systemTier
      systemTier == null -> effectiveTier
      effectiveTier.priority <= systemTier.priority -> effectiveTier
      else -> systemTier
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

  private fun evaluateLabel(rawLabel: String, query: String): SearchMatchTier? {
    val candidate = normalize(rawLabel)
    return when {
      candidate == query -> SearchMatchTier.EXACT_LABEL
      candidate.startsWith(query) -> SearchMatchTier.PREFIX_LABEL
      matchesWordPrefix(candidate, query) -> SearchMatchTier.WORD_PREFIX_LABEL
      candidate.contains(query) -> SearchMatchTier.SUBSTRING_LABEL
      query.length >= 2 && isFuzzySubsequence(query, candidate) -> SearchMatchTier.FUZZY_LABEL
      else -> null
    }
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
