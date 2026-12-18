package com.venos.launcher.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "favorites")
data class FavoriteEntity(
  @PrimaryKey val componentKey: String,
  val position: Int,
)

@Entity(tableName = "folders")
data class FolderEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val name: String,
  val sortOrder: Int,
)

@Entity(
  tableName = "folder_apps",
  primaryKeys = ["folderId", "componentKey"],
  foreignKeys = [
    ForeignKey(
      entity = FolderEntity::class,
      parentColumns = ["id"],
      childColumns = ["folderId"],
      onDelete = ForeignKey.CASCADE,
    )
  ],
  indices = [Index(value = ["folderId"]), Index(value = ["componentKey"])],
)
data class FolderAppEntity(
  val folderId: Long,
  val componentKey: String,
  val position: Int,
)

@Entity(tableName = "hidden_apps")
data class HiddenAppEntity(
  @PrimaryKey val componentKey: String,
  val hiddenAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "app_aliases")
data class AppAliasEntity(
  @PrimaryKey val componentKey: String,
  val customLabel: String,
)

@Entity(tableName = "recent_launches")
data class RecentLaunchEntity(
  @PrimaryKey val componentKey: String,
  val lastLaunchedAt: Long,
  val launchCount: Int,
)

@Entity(tableName = "widget_placements")
data class WidgetPlacementEntity(
  @PrimaryKey val appWidgetId: Int,
  val providerPackage: String,
  val providerClass: String,
  val label: String,
  val sortOrder: Int,
  val heightDp: Int,
)
