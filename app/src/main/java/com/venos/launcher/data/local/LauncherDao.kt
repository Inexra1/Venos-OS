package com.venos.launcher.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

data class BackupOrganizationSnapshot(
  val favorites: List<FavoriteEntity>,
  val folders: List<FolderEntity>,
  val folderApps: List<FolderAppEntity>,
  val hiddenApps: List<HiddenAppEntity>,
  val aliases: List<AppAliasEntity>,
  val recentLaunches: List<RecentLaunchEntity>,
)

@Dao
interface LauncherDao {

  // Favorites
  @Query("SELECT * FROM favorites ORDER BY position ASC")
  fun observeFavorites(): Flow<List<FavoriteEntity>>

  @Query("SELECT * FROM favorites ORDER BY position ASC")
  suspend fun getFavoritesOnce(): List<FavoriteEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertFavorite(favorite: FavoriteEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertFavorites(favorites: List<FavoriteEntity>)

  @Query("DELETE FROM favorites WHERE componentKey = :componentKey")
  suspend fun deleteFavorite(componentKey: String)

  @Query("DELETE FROM favorites")
  suspend fun clearFavorites()

  @Query("SELECT COALESCE(MAX(position), -1) FROM favorites")
  suspend fun getMaxFavoritePosition(): Int

  @Transaction
  suspend fun addFavoriteAtEnd(componentKey: String) {
    val existing = getFavoritesOnce()
    if (existing.any { it.componentKey == componentKey }) return
    val nextPos = (existing.maxOfOrNull { it.position } ?: -1) + 1
    upsertFavorite(FavoriteEntity(componentKey = componentKey, position = nextPos))
  }

  @Transaction
  suspend fun reorderFavorites(orderedComponentKeys: List<String>) {
    clearFavorites()
    val entities = orderedComponentKeys.distinct().mapIndexed { index, key ->
      FavoriteEntity(componentKey = key, position = index)
    }
    if (entities.isNotEmpty()) {
      upsertFavorites(entities)
    }
  }

  // Folders
  @Query("SELECT * FROM folders ORDER BY sortOrder ASC, id ASC")
  fun observeFolders(): Flow<List<FolderEntity>>

  @Query("SELECT * FROM folders ORDER BY sortOrder ASC, id ASC")
  suspend fun getFoldersOnce(): List<FolderEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertFolder(folder: FolderEntity): Long

  @Update
  suspend fun updateFolders(folders: List<FolderEntity>)

  @Query("UPDATE folders SET name = :name WHERE id = :folderId")
  suspend fun renameFolder(folderId: Long, name: String)

  @Query("DELETE FROM folders WHERE id = :folderId")
  suspend fun deleteFolder(folderId: Long)

  @Query("DELETE FROM folders")
  suspend fun clearFolders()

  @Transaction
  suspend fun createFolder(name: String, initialComponentKeys: List<String> = emptyList()): Long {
    val existing = getFoldersOnce()
    val nextOrder = (existing.maxOfOrNull { it.sortOrder } ?: -1) + 1
    val id = insertFolder(FolderEntity(name = name.trim(), sortOrder = nextOrder))
    initialComponentKeys.distinct().forEachIndexed { index, key ->
      upsertFolderApp(FolderAppEntity(folderId = id, componentKey = key, position = index))
    }
    return id
  }

  @Transaction
  suspend fun reorderFolders(orderedFolderIds: List<Long>) {
    val current = getFoldersOnce().associateBy { it.id }
    val updated = orderedFolderIds.mapIndexedNotNull { index, id ->
      current[id]?.copy(sortOrder = index)
    }
    if (updated.isNotEmpty()) {
      updateFolders(updated)
    }
  }

  // Folder membership
  @Query("SELECT * FROM folder_apps ORDER BY folderId ASC, position ASC")
  fun observeFolderApps(): Flow<List<FolderAppEntity>>

  @Query("SELECT * FROM folder_apps WHERE folderId = :folderId ORDER BY position ASC")
  suspend fun getAppsInFolderOnce(folderId: Long): List<FolderAppEntity>

  @Query("SELECT * FROM folder_apps ORDER BY folderId ASC, position ASC")
  suspend fun getFolderAppsOnce(): List<FolderAppEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertFolderApp(entity: FolderAppEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertFolderApps(entities: List<FolderAppEntity>)

  @Query("DELETE FROM folder_apps WHERE folderId = :folderId AND componentKey = :componentKey")
  suspend fun removeAppFromFolder(folderId: Long, componentKey: String)

  @Query("DELETE FROM folder_apps WHERE folderId = :folderId")
  suspend fun clearFolderApps(folderId: Long)

  @Query("DELETE FROM folder_apps")
  suspend fun clearAllFolderApps()

  @Transaction
  suspend fun addAppToFolder(folderId: Long, componentKey: String) {
    val existing = getAppsInFolderOnce(folderId)
    if (existing.any { it.componentKey == componentKey }) return
    val nextPos = (existing.maxOfOrNull { it.position } ?: -1) + 1
    upsertFolderApp(FolderAppEntity(folderId = folderId, componentKey = componentKey, position = nextPos))
  }

  @Transaction
  suspend fun replaceFolderApps(folderId: Long, orderedComponentKeys: List<String>) {
    clearFolderApps(folderId)
    val entities = orderedComponentKeys.distinct().mapIndexed { index, key ->
      FolderAppEntity(folderId = folderId, componentKey = key, position = index)
    }
    if (entities.isNotEmpty()) {
      upsertFolderApps(entities)
    }
  }

  // Hidden apps
  @Query("SELECT * FROM hidden_apps ORDER BY hiddenAt DESC")
  fun observeHiddenApps(): Flow<List<HiddenAppEntity>>

  @Query("SELECT * FROM hidden_apps")
  suspend fun getHiddenAppsOnce(): List<HiddenAppEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun hideApp(entity: HiddenAppEntity)

  @Query("DELETE FROM hidden_apps WHERE componentKey = :componentKey")
  suspend fun unhideApp(componentKey: String)

  @Query("DELETE FROM hidden_apps")
  suspend fun clearHiddenApps()

  // Custom labels (aliases)
  @Query("SELECT * FROM app_aliases")
  fun observeAliases(): Flow<List<AppAliasEntity>>

  @Query("SELECT * FROM app_aliases")
  suspend fun getAliasesOnce(): List<AppAliasEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun setAlias(entity: AppAliasEntity)

  @Query("DELETE FROM app_aliases WHERE componentKey = :componentKey")
  suspend fun clearAlias(componentKey: String)

  @Query("DELETE FROM app_aliases")
  suspend fun clearAllAliases()

  // Recent launches
  @Query("SELECT * FROM recent_launches ORDER BY lastLaunchedAt DESC")
  fun observeRecentLaunches(): Flow<List<RecentLaunchEntity>>

  @Query("SELECT * FROM recent_launches")
  suspend fun getRecentLaunchesOnce(): List<RecentLaunchEntity>

  @Query("SELECT * FROM recent_launches WHERE componentKey = :componentKey LIMIT 1")
  suspend fun getRecentLaunch(componentKey: String): RecentLaunchEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertRecentLaunch(entity: RecentLaunchEntity)

  @Query("DELETE FROM recent_launches")
  suspend fun clearRecentLaunches()

  @Transaction
  suspend fun recordLaunch(componentKey: String, timestampMs: Long) {
    val previous = getRecentLaunch(componentKey)
    val nextCount = (previous?.launchCount ?: 0) + 1
    upsertRecentLaunch(
      RecentLaunchEntity(
        componentKey = componentKey,
        lastLaunchedAt = timestampMs,
        launchCount = nextCount,
      )
    )
  }

  // Widgets
  @Query("SELECT * FROM widget_placements ORDER BY sortOrder ASC, appWidgetId ASC")
  fun observeWidgetPlacements(): Flow<List<WidgetPlacementEntity>>

  @Query("SELECT * FROM widget_placements ORDER BY sortOrder ASC, appWidgetId ASC")
  suspend fun getWidgetPlacementsOnce(): List<WidgetPlacementEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertWidgetPlacement(entity: WidgetPlacementEntity)

  @Update
  suspend fun updateWidgetPlacements(entities: List<WidgetPlacementEntity>)

  @Query("DELETE FROM widget_placements WHERE appWidgetId = :appWidgetId")
  suspend fun deleteWidgetPlacement(appWidgetId: Int)

  @Query("UPDATE widget_placements SET heightDp = :heightDp WHERE appWidgetId = :appWidgetId")
  suspend fun updateWidgetHeight(appWidgetId: Int, heightDp: Int)

  @Transaction
  suspend fun addWidgetPlacement(
    appWidgetId: Int,
    providerPackage: String,
    providerClass: String,
    label: String,
    heightDp: Int,
  ) {
    val existing = getWidgetPlacementsOnce()
    val nextOrder = (existing.maxOfOrNull { it.sortOrder } ?: -1) + 1
    upsertWidgetPlacement(
      WidgetPlacementEntity(
        appWidgetId = appWidgetId,
        providerPackage = providerPackage,
        providerClass = providerClass,
        label = label,
        sortOrder = nextOrder,
        heightDp = heightDp.coerceIn(72, 480),
      )
    )
  }

  @Transaction
  suspend fun reorderWidgets(orderedIds: List<Int>) {
    val current = getWidgetPlacementsOnce().associateBy { it.appWidgetId }
    val updated = orderedIds.mapIndexedNotNull { index, id ->
      current[id]?.copy(sortOrder = index)
    }
    if (updated.isNotEmpty()) {
      updateWidgetPlacements(updated)
    }
  }

  // Read all backup-managed tables under one Room transaction so an export
  // cannot combine rows from different points in a concurrent edit.
  @Transaction
  suspend fun getBackupOrganizationSnapshot(): BackupOrganizationSnapshot =
    BackupOrganizationSnapshot(
      favorites = getFavoritesOnce(),
      folders = getFoldersOnce(),
      folderApps = getFolderAppsOnce(),
      hiddenApps = getHiddenAppsOnce(),
      aliases = getAliasesOnce(),
      recentLaunches = getRecentLaunchesOnce(),
    )

  // Atomic Reset & Restore
  @Transaction
  suspend fun clearAllUserOrganization() {
    clearFavorites()
    clearAllFolderApps()
    clearFolders()
    clearHiddenApps()
    clearAllAliases()
    clearRecentLaunches()
  }

  @Transaction
  suspend fun replaceAllOrganizationData(
    favorites: List<FavoriteEntity>,
    foldersWithApps: List<Pair<FolderEntity, List<String>>>,
    hiddenApps: List<HiddenAppEntity>,
    aliases: List<AppAliasEntity>,
    recentLaunches: List<RecentLaunchEntity>,
  ) {
    clearAllUserOrganization()
    if (favorites.isNotEmpty()) upsertFavorites(favorites)
    for ((folder, appKeys) in foldersWithApps) {
      val folderId = insertFolder(folder.copy(id = 0L))
      val memberEntities = appKeys.distinct().mapIndexed { idx, key ->
        FolderAppEntity(folderId = folderId, componentKey = key, position = idx)
      }
      if (memberEntities.isNotEmpty()) {
        upsertFolderApps(memberEntities)
      }
    }
    for (hidden in hiddenApps) {
      hideApp(hidden)
    }
    for (alias in aliases) {
      setAlias(alias)
    }
    for (recent in recentLaunches) {
      upsertRecentLaunch(recent)
    }
  }
}
