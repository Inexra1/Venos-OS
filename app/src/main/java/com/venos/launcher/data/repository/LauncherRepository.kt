package com.venos.launcher.data.repository

import com.venos.launcher.data.local.AppAliasEntity
import com.venos.launcher.data.local.FavoriteEntity
import com.venos.launcher.data.local.FolderEntity
import com.venos.launcher.data.local.HiddenAppEntity
import com.venos.launcher.data.local.LauncherDao
import com.venos.launcher.data.local.RecentLaunchEntity
import com.venos.launcher.data.preferences.PreferencesDataStore
import com.venos.launcher.domain.model.AppEntry
import com.venos.launcher.domain.model.AppShortcutItem
import com.venos.launcher.domain.model.BackupAlias
import com.venos.launcher.domain.model.BackupFavorite
import com.venos.launcher.domain.model.BackupFolder
import com.venos.launcher.domain.model.BackupPreferences
import com.venos.launcher.domain.model.BackupRecentLaunch
import com.venos.launcher.domain.model.BackupValidationResult
import com.venos.launcher.domain.model.LauncherFolder
import com.venos.launcher.domain.model.LauncherPreferences
import com.venos.launcher.domain.model.LauncherWidgetItem
import com.venos.launcher.domain.model.VenosBackup
import com.venos.launcher.domain.model.WidgetProviderOption
import com.venos.launcher.domain.usecase.AppSortingAndGroupingUseCase
import com.venos.launcher.domain.usecase.BackupValidator
import com.venos.launcher.platform.apps.AppsLoadState
import com.venos.launcher.platform.apps.InstalledAppsProvider
import com.venos.launcher.platform.widgets.VenosAppWidgetHost
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map

data class HomeCatalogState(
  val isLoading: Boolean = true,
  val errorMessage: String? = null,
  val allApps: List<AppEntry> = emptyList(),
  val favoriteApps: List<AppEntry> = emptyList(),
  val recentApps: List<AppEntry> = emptyList(),
  val hiddenApps: List<AppEntry> = emptyList(),
  val customLabeledApps: List<AppEntry> = emptyList(),
  val folders: List<LauncherFolder> = emptyList(),
  val widgets: List<LauncherWidgetItem> = emptyList(),
)

private data class LocalOrgSnapshot(
  val favorites: List<FavoriteEntity>,
  val folders: List<FolderEntity>,
  val folderApps: List<com.venos.launcher.data.local.FolderAppEntity>,
  val hiddenApps: List<HiddenAppEntity>,
  val aliases: List<AppAliasEntity>,
  val recentLaunches: List<RecentLaunchEntity>,
)

class LauncherRepository(
  private val dao: LauncherDao,
  private val preferencesStore: PreferencesDataStore,
  val appsProvider: InstalledAppsProvider,
  val widgetHost: VenosAppWidgetHost,
  private val sortingUseCase: AppSortingAndGroupingUseCase = AppSortingAndGroupingUseCase(),
  private val backupValidator: BackupValidator = BackupValidator(),
) {
  val preferencesFlow: Flow<LauncherPreferences> = preferencesStore.preferences

  private val orgSnapshotFlow: Flow<LocalOrgSnapshot> = combine(
    dao.observeFavorites(),
    dao.observeFolders(),
    dao.observeFolderApps(),
    dao.observeHiddenApps(),
    dao.observeAliases(),
    dao.observeRecentLaunches(),
  ) { array ->
    @Suppress("UNCHECKED_CAST")
    LocalOrgSnapshot(
      favorites = array[0] as List<FavoriteEntity>,
      folders = array[1] as List<FolderEntity>,
      folderApps = array[2] as List<com.venos.launcher.data.local.FolderAppEntity>,
      hiddenApps = array[3] as List<HiddenAppEntity>,
      aliases = array[4] as List<AppAliasEntity>,
      recentLaunches = array[5] as List<RecentLaunchEntity>,
    )
  }

  // WidgetManager calls are Binder IPC; keep them on IO rather than the UI
  // dispatcher or the CPU dispatcher used for catalog transformations.
  val widgetsFlow: Flow<List<LauncherWidgetItem>> = dao.observeWidgetPlacements().map { list ->
    list.map { entity ->
      val info = widgetHost.getBoundProviderInfo(entity.appWidgetId)
      LauncherWidgetItem(
        appWidgetId = entity.appWidgetId,
        providerPackage = entity.providerPackage,
        providerClass = entity.providerClass,
        label = entity.label,
        sortOrder = entity.sortOrder,
        heightDp = entity.heightDp,
        isAvailable = info != null,
      )
    }
  }.flowOn(Dispatchers.IO)

  val homeCatalogFlow: Flow<HomeCatalogState> = combine(
    appsProvider.appsState,
    orgSnapshotFlow,
    widgetsFlow,
  ) { appsLoadState, org, widgets ->
    when (appsLoadState) {
      is AppsLoadState.Loading -> HomeCatalogState(isLoading = true)
      is AppsLoadState.Error -> HomeCatalogState(
        isLoading = false,
        errorMessage = appsLoadState.message,
      )
      is AppsLoadState.Loaded -> {
        val favMap = org.favorites.associateBy { it.componentKey }
        val hiddenSet = org.hiddenApps.map { it.componentKey }.toSet()
        val aliasMap = org.aliases.associate { it.componentKey to it.customLabel }
        val recentMap = org.recentLaunches.associateBy { it.componentKey }
        val folderIdsByApp = org.folderApps.groupBy({ it.componentKey }, { it.folderId })

        val entries = appsLoadState.apps.map { raw ->
          val alias = aliasMap[raw.componentKey]?.takeIf { it.isNotBlank() }
          val effective = alias ?: raw.systemLabel
          val fav = favMap[raw.componentKey]
          val recent = recentMap[raw.componentKey]
          AppEntry(
            componentKey = raw.componentKey,
            packageName = raw.packageName,
            activityName = raw.activityName,
            systemLabel = raw.systemLabel,
            customLabel = alias,
            effectiveLabel = effective,
            sortLetter = sortingUseCase.computeSortLetter(effective),
            isFavorite = fav != null,
            favoritePosition = fav?.position,
            folderIds = folderIdsByApp[raw.componentKey].orEmpty(),
            isHidden = raw.componentKey in hiddenSet,
            lastLaunchedAt = recent?.lastLaunchedAt,
            launchCount = recent?.launchCount ?: 0,
            isSystemApp = raw.isSystemApp,
          )
        }

        val entriesByKey = entries.associateBy { it.componentKey }

        val favorites = entries
          .filter { it.isFavorite && !it.isHidden }
          .sortedBy { it.favoritePosition ?: Int.MAX_VALUE }

        val recentApps = entries
          .filter { !it.isHidden && (it.lastLaunchedAt ?: 0L) > 0L }
          .sortedByDescending { it.lastLaunchedAt ?: 0L }

        val hidden = entries
          .filter { it.isHidden }
          .sortedBy { it.effectiveLabel.lowercase() }

        val customLabeled = entries
          .filter { it.customLabel != null }
          .sortedBy { it.effectiveLabel.lowercase() }

        val folderMembers = org.folderApps.groupBy { it.folderId }
        val folders = org.folders.map { folder ->
          val memberApps = folderMembers[folder.id].orEmpty()
            .sortedBy { it.position }
            .mapNotNull { member -> entriesByKey[member.componentKey] }
            .filter { !it.isHidden }
          LauncherFolder(
            id = folder.id,
            name = folder.name,
            sortOrder = folder.sortOrder,
            apps = memberApps,
          )
        }

        HomeCatalogState(
          isLoading = false,
          allApps = entries,
          favoriteApps = favorites,
          recentApps = recentApps,
          hiddenApps = hidden,
          customLabeledApps = customLabeled,
          folders = folders,
          widgets = widgets,
        )
      }
    }
  }.flowOn(Dispatchers.Default)

  suspend fun updatePreferences(transform: (LauncherPreferences) -> LauncherPreferences) {
    preferencesStore.update(transform)
  }

  suspend fun launchApp(app: AppEntry): Result<Unit> {
    val result = appsProvider.launchApp(app.componentKey)
    if (result.isSuccess) {
      dao.recordLaunch(app.componentKey, System.currentTimeMillis())
    }
    return result
  }

  suspend fun toggleFavorite(componentKey: String, currentlyFavorite: Boolean) {
    if (currentlyFavorite) {
      dao.deleteFavorite(componentKey)
    } else {
      dao.addFavoriteAtEnd(componentKey)
    }
  }

  suspend fun reorderFavorites(orderedKeys: List<String>) {
    dao.reorderFavorites(orderedKeys)
  }

  suspend fun createFolder(name: String, initialKeys: List<String> = emptyList()): Long {
    val cleanName = name.trim()
    if (cleanName.isEmpty()) return -1L
    return dao.createFolder(cleanName, initialKeys)
  }

  suspend fun renameFolder(folderId: Long, newName: String) {
    val clean = newName.trim()
    if (clean.isNotEmpty()) {
      dao.renameFolder(folderId, clean)
    }
  }

  suspend fun deleteFolder(folderId: Long) {
    dao.deleteFolder(folderId)
  }

  suspend fun reorderFolders(orderedIds: List<Long>) {
    dao.reorderFolders(orderedIds)
  }

  suspend fun addAppToFolder(folderId: Long, componentKey: String) {
    dao.addAppToFolder(folderId, componentKey)
  }

  suspend fun removeAppFromFolder(folderId: Long, componentKey: String) {
    dao.removeAppFromFolder(folderId, componentKey)
  }

  suspend fun setAppCustomLabel(componentKey: String, newLabel: String?) {
    val clean = newLabel?.trim().orEmpty()
    if (clean.isEmpty()) {
      dao.clearAlias(componentKey)
    } else {
      dao.setAlias(AppAliasEntity(componentKey = componentKey, customLabel = clean))
    }
  }

  suspend fun setAppHidden(componentKey: String, hidden: Boolean) {
    if (hidden) {
      dao.hideApp(HiddenAppEntity(componentKey = componentKey))
    } else {
      dao.unhideApp(componentKey)
    }
  }

  suspend fun clearRecentLaunches() {
    dao.clearRecentLaunches()
  }

  suspend fun addWidgetPlacement(
    appWidgetId: Int,
    providerPackage: String,
    providerClass: String,
    label: String,
    heightDp: Int,
  ) {
    dao.addWidgetPlacement(appWidgetId, providerPackage, providerClass, label, heightDp)
  }

  suspend fun removeWidgetPlacement(appWidgetId: Int) {
    dao.deleteWidgetPlacement(appWidgetId)
    widgetHost.deleteWidgetId(appWidgetId)
  }

  suspend fun reorderWidgets(orderedIds: List<Int>) {
    dao.reorderWidgets(orderedIds)
  }

  suspend fun updateWidgetHeight(appWidgetId: Int, heightDp: Int) {
    dao.updateWidgetHeight(appWidgetId, heightDp.coerceIn(72, 480))
  }

  suspend fun getAvailableWidgetProviders(): List<WidgetProviderOption> =
    widgetHost.getAvailableProviders()

  suspend fun getShortcuts(packageName: String): List<AppShortcutItem> =
    appsProvider.getShortcutsForPackage(packageName)

  fun launchShortcut(packageName: String, shortcutId: String): Result<Unit> =
    appsProvider.launchShortcut(packageName, shortcutId)

  fun openAppInfo(packageName: String): Result<Unit> =
    appsProvider.openAppInfo(packageName)

  suspend fun exportBackupJson(): String {
    val prefs = preferencesStore.preferences.first()
    val favorites = dao.getFavoritesOnce().map { BackupFavorite(it.componentKey, it.position) }
    val folders = dao.getFoldersOnce()
    // Fetch memberships in one query instead of issuing one query per folder.
    val folderAppsById = dao.getFolderAppsOnce()
      .groupBy({ it.folderId }, { it.componentKey })
    val backupFolders = folders.map { folder ->
      BackupFolder(
        name = folder.name,
        sortOrder = folder.sortOrder,
        appComponentKeys = folderAppsById[folder.id].orEmpty(),
      )
    }
    val hidden = dao.getHiddenAppsOnce().map { it.componentKey }
    val aliases = dao.getAliasesOnce().map { BackupAlias(it.componentKey, it.customLabel) }
    val recents = dao.getRecentLaunchesOnce().map {
      BackupRecentLaunch(it.componentKey, it.lastLaunchedAt, it.launchCount)
    }

    val backup = VenosBackup(
      schemaVersion = VenosBackup.CURRENT_SCHEMA_VERSION,
      exportedAtEpochMs = System.currentTimeMillis(),
      preferences = BackupPreferences(
        themeMode = prefs.themeMode.name,
        accentColor = prefs.accentColor.name,
        cornerStyle = prefs.cornerStyle.name,
        fontStyle = prefs.fontStyle.name,
        textSize = prefs.textSize.name,
        textWeight = prefs.textWeight.name,
        textCase = prefs.textCase.name,
        showAppIcons = prefs.showAppIcons,
        iconSizeDp = prefs.iconSizeDp,
        iconShape = prefs.iconShape.name,
        monochromeIcons = prefs.monochromeIcons,
        listSpacing = prefs.listSpacing.name,
        listAlignment = prefs.listAlignment.name,
        homeTopPadding = prefs.homeTopPadding.name,
        sideMargin = prefs.sideMargin.name,
        backgroundAtmosphere = prefs.backgroundAtmosphere.name,
        showSurfaceCards = prefs.showSurfaceCards,
        showRowDividers = prefs.showRowDividers,
        showClock = prefs.showClock,
        clockStyle = prefs.clockStyle.name,
        clockSize = prefs.clockSize.name,
        clockTimeFormat = prefs.clockTimeFormat.name,
        showClockSeconds = prefs.showClockSeconds,
        clockTapAction = prefs.clockTapAction.name,
        showDate = prefs.showDate,
        dateFormat = prefs.dateFormat.name,
        dateTapAction = prefs.dateTapAction.name,
        showGreeting = prefs.showGreeting,
        greetingText = prefs.greetingText,
        searchBarPosition = prefs.searchBarPosition.name,
        showAlphabetIndex = prefs.showAlphabetIndex,
        alphabetIndexSide = prefs.alphabetIndexSide.name,
        alphabetPopOut = prefs.alphabetPopOut,
        alphabetRailSize = prefs.alphabetRailSize.name,
        showLetterHeadings = prefs.showLetterHeadings,
        stickySectionHeaders = prefs.stickySectionHeaders,
        showSectionCounts = prefs.showSectionCounts,
        showFavoritesSection = prefs.showFavoritesSection,
        favoritesLayout = prefs.favoritesLayout.name,
        hideFavoritesFromAllApps = prefs.hideFavoritesFromAllApps,
        showRecentApps = prefs.showRecentApps,
        maxRecentApps = prefs.maxRecentApps,
        appSortOption = prefs.appSortOption.name,
        pullDownToSearch = prefs.pullDownToSearch,
        doubleTapAction = prefs.doubleTapAction.name,
        autoLaunchSingleSearchResult = prefs.autoLaunchSingleSearchResult,
        showKeyboardOnSearchOpen = prefs.showKeyboardOnSearchOpen,
        hapticsEnabled = prefs.hapticsEnabled,
        reducedMotion = prefs.reducedMotion,
        showWidgetsSection = prefs.showWidgetsSection,
        searchIncludePackageNames = prefs.searchIncludePackageNames,
      ),
      favorites = favorites,
      folders = backupFolders,
      hiddenApps = hidden,
      aliases = aliases,
      recentLaunches = recents,
    )
    return backupValidator.serialize(backup)
  }

  suspend fun importBackupJson(rawJson: String): Result<Unit> {
    return when (val result = backupValidator.validateJson(rawJson)) {
      is BackupValidationResult.Invalid -> Result.failure(IllegalArgumentException(result.reason))
      is BackupValidationResult.Valid -> {
        val backup = result.backup
        val favorites = backup.favorites
          .distinctBy { it.componentKey }
          .sortedBy { it.position }
          .mapIndexed { idx, fav -> FavoriteEntity(fav.componentKey, idx) }
        val foldersWithApps = backup.folders
          .sortedBy { it.sortOrder }
          .mapIndexed { idx, folder ->
            FolderEntity(name = folder.name.trim(), sortOrder = idx) to folder.appComponentKeys
          }
        val hidden = backup.hiddenApps.distinct().map { HiddenAppEntity(it) }
        val aliases = backup.aliases
          .distinctBy { it.componentKey }
          .map { AppAliasEntity(it.componentKey, it.customLabel.trim()) }
        val recents = backup.recentLaunches
          .distinctBy { it.componentKey }
          .map { RecentLaunchEntity(it.componentKey, it.lastLaunchedAt, it.launchCount) }

        dao.replaceAllOrganizationData(
          favorites = favorites,
          foldersWithApps = foldersWithApps,
          hiddenApps = hidden,
          aliases = aliases,
          recentLaunches = recents,
        )
        // Room and DataStore cannot share a single transaction. Commit the
        // database replacement first so a database failure never leaves the
        // user's preferences changed while their organization data is old.
        preferencesStore.applyBackupPreferences(backup.preferences)
        Result.success(Unit)
      }
    }
  }

  suspend fun resetAllToDefaults() {
    // Keep preferences unchanged if the Room reset fails. Room and DataStore
    // cannot participate in one transaction, so clear the database first.
    dao.clearAllUserOrganization()
    preferencesStore.resetToDefaults(keepOnboardingCompleted = true)
  }
}
