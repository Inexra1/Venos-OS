package com.venos.launcher.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
  entities = [
    FavoriteEntity::class,
    FolderEntity::class,
    FolderAppEntity::class,
    HiddenAppEntity::class,
    AppAliasEntity::class,
    RecentLaunchEntity::class,
    WidgetPlacementEntity::class,
  ],
  version = 1,
  exportSchema = false,
)
abstract class VenosDatabase : RoomDatabase() {
  abstract fun launcherDao(): LauncherDao

  companion object {
    fun create(context: Context): VenosDatabase =
      Room.databaseBuilder(
        context.applicationContext,
        VenosDatabase::class.java,
        "venos_launcher.db",
      ).build()
  }
}
