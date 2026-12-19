package com.venos.launcher.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LauncherDaoTest {

  private lateinit var db: VenosDatabase
  private lateinit var dao: LauncherDao

  @Before
  fun setUp() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    db = Room.inMemoryDatabaseBuilder(context, VenosDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    dao = db.launcherDao()
  }

  @After
  fun tearDown() {
    db.close()
  }

  @Test
  fun favoriteOrdering_appendsAndReordersDeterministically() = runBlocking {
    dao.addFavoriteAtEnd("com.a/A")
    dao.addFavoriteAtEnd("com.b/B")
    dao.addFavoriteAtEnd("com.c/C")

    assertEquals(listOf("com.a/A", "com.b/B", "com.c/C"), dao.getFavoritesOnce().map { it.componentKey })

    dao.reorderFavorites(listOf("com.c/C", "com.a/A", "com.b/B"))
    val reordered = dao.observeFavorites().first()
    assertEquals(listOf("com.c/C", "com.a/A", "com.b/B"), reordered.map { it.componentKey })
    assertEquals(listOf(0, 1, 2), reordered.map { it.position })
  }

  @Test
  fun folderMembership_bulkReadOrdersMembersByFolderAndPosition() = runBlocking {
    val firstFolder = dao.createFolder("First", listOf("com.a/A", "com.b/B"))
    val secondFolder = dao.createFolder("Second", listOf("com.c/C"))
    dao.addAppToFolder(firstFolder, "com.d/D")

    val memberships = dao.getFolderAppsOnce()
    assertEquals(
      listOf(
        firstFolder to "com.a/A",
        firstFolder to "com.b/B",
        firstFolder to "com.d/D",
        secondFolder to "com.c/C",
      ),
      memberships.map { it.folderId to it.componentKey },
    )
  }

  @Test
  fun folderMembership_createsAddsRemovesAndCascadesOnDelete() = runBlocking {
    val folderId = dao.createFolder("Daily", listOf("com.a/A"))
    dao.addAppToFolder(folderId, "com.b/B")
    dao.addAppToFolder(folderId, "com.b/B") // duplicate should be ignored

    val members = dao.getAppsInFolderOnce(folderId)
    assertEquals(listOf("com.a/A", "com.b/B"), members.map { it.componentKey })

    dao.removeAppFromFolder(folderId, "com.a/A")
    assertEquals(listOf("com.b/B"), dao.getAppsInFolderOnce(folderId).map { it.componentKey })

    dao.deleteFolder(folderId)
    assertTrue(dao.getAppsInFolderOnce(folderId).isEmpty())
    assertTrue(dao.getFoldersOnce().isEmpty())
  }
}
