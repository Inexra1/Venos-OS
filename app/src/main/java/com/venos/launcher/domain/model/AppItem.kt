package com.venos.launcher.domain.model

import android.content.ComponentName

data class ComponentKey(
  val packageName: String,
  val activityName: String,
) {
  val flattened: String
    get() = "$packageName/$activityName"

  fun toComponentName(): ComponentName = ComponentName(packageName, activityName)

  companion object {
    fun parse(flattened: String): ComponentKey? {
      val idx = flattened.indexOf('/')
      if (idx <= 0 || idx >= flattened.length - 1) return null
      val pkg = flattened.substring(0, idx).trim()
      val cls = flattened.substring(idx + 1).trim()
      if (pkg.isEmpty() || cls.isEmpty()) return null
      val resolvedCls = if (cls.startsWith(".")) "$pkg$cls" else cls
      return ComponentKey(packageName = pkg, activityName = resolvedCls)
    }

    fun from(packageName: String, activityName: String): ComponentKey =
      ComponentKey(packageName = packageName, activityName = activityName)
  }
}

data class InstalledAppRaw(
  val componentKey: String,
  val packageName: String,
  val activityName: String,
  val systemLabel: String,
  val isSystemApp: Boolean = false,
)

data class AppEntry(
  val componentKey: String,
  val packageName: String,
  val activityName: String,
  val systemLabel: String,
  val customLabel: String?,
  val effectiveLabel: String,
  val sortLetter: String,
  val isFavorite: Boolean,
  val favoritePosition: Int?,
  val folderIds: List<Long>,
  val isHidden: Boolean,
  val lastLaunchedAt: Long?,
  val launchCount: Int,
  val isSystemApp: Boolean = false,
)

data class AppSection(
  val letter: String,
  val apps: List<AppEntry>,
)

data class AppShortcutItem(
  val id: String,
  val packageName: String,
  val shortLabel: String,
  val longLabel: String?,
  val rank: Int,
)
