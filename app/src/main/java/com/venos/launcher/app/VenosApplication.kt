package com.venos.launcher.app

import android.app.Application
import com.venos.launcher.data.local.VenosDatabase
import com.venos.launcher.data.preferences.PreferencesDataStore
import com.venos.launcher.data.repository.LauncherRepository
import com.venos.launcher.platform.apps.InstalledAppsProvider
import com.venos.launcher.platform.widgets.VenosAppWidgetHost

class AppContainer(application: Application) {
  val database: VenosDatabase by lazy { VenosDatabase.create(application) }
  val preferencesDataStore: PreferencesDataStore by lazy { PreferencesDataStore(application) }
  val appsProvider: InstalledAppsProvider by lazy { InstalledAppsProvider(application) }
  val widgetHost: VenosAppWidgetHost by lazy { VenosAppWidgetHost(application) }
  val repository: LauncherRepository by lazy {
    LauncherRepository(
      dao = database.launcherDao(),
      preferencesStore = preferencesDataStore,
      appsProvider = appsProvider,
      widgetHost = widgetHost,
    )
  }
}

class VenosApplication : Application() {
  lateinit var container: AppContainer
    private set

  override fun onCreate() {
    super.onCreate()
    container = AppContainer(this)
    container.appsProvider.startObserving()
  }
}
