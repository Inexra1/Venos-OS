package com.venos.launcher.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.venos.launcher.data.repository.HomeCatalogState
import com.venos.launcher.data.repository.LauncherRepository
import com.venos.launcher.domain.model.AppEntry
import com.venos.launcher.domain.model.LauncherFolder
import com.venos.launcher.domain.model.LauncherPreferences
import com.venos.launcher.domain.model.LauncherWidgetItem
import com.venos.launcher.domain.model.WidgetProviderOption
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
  val preferences: LauncherPreferences = LauncherPreferences(),
  val favorites: List<AppEntry> = emptyList(),
  val folders: List<LauncherFolder> = emptyList(),
  val hiddenApps: List<AppEntry> = emptyList(),
  val customLabeledApps: List<AppEntry> = emptyList(),
  val allVisibleApps: List<AppEntry> = emptyList(),
  val recentCount: Int = 0,
  val widgets: List<LauncherWidgetItem> = emptyList(),
)

private data class SettingsCatalogState(
  val favorites: List<AppEntry>,
  val folders: List<LauncherFolder>,
  val hiddenApps: List<AppEntry>,
  val customLabeledApps: List<AppEntry>,
  val allVisibleApps: List<AppEntry>,
  val recentCount: Int,
  val widgets: List<LauncherWidgetItem>,
)

class SettingsViewModel(
  private val repository: LauncherRepository,
) : ViewModel() {

  private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
  val messages: SharedFlow<String> = _messages.asSharedFlow()

  // Catalog-derived lists are stable across preference-only updates. Build the
  // visible-app projection only when the installed/organized catalog changes.
  private val catalogState = repository.homeCatalogFlow.map { catalog ->
    SettingsCatalogState(
      favorites = catalog.favoriteApps,
      folders = catalog.folders,
      hiddenApps = catalog.hiddenApps,
      customLabeledApps = catalog.customLabeledApps,
      allVisibleApps = catalog.allApps
        .asSequence()
        .filterNot { it.isHidden }
        .sortedBy { it.effectiveLabel.lowercase() }
        .toList(),
      recentCount = catalog.recentApps.size,
      widgets = catalog.widgets,
    )
  }

  val uiState: StateFlow<SettingsUiState> = combine(
    repository.preferencesFlow,
    catalogState,
  ) { prefs, catalog ->
    SettingsUiState(
      preferences = prefs,
      favorites = catalog.favorites,
      folders = catalog.folders,
      hiddenApps = catalog.hiddenApps,
      customLabeledApps = catalog.customLabeledApps,
      allVisibleApps = catalog.allVisibleApps,
      recentCount = catalog.recentCount,
      widgets = catalog.widgets,
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5_000),
    initialValue = SettingsUiState(),
  )

  fun updatePreferences(transform: (LauncherPreferences) -> LauncherPreferences) {
    viewModelScope.launch {
      repository.updatePreferences(transform)
    }
  }

  fun reorderFavorites(orderedKeys: List<String>) {
    viewModelScope.launch { repository.reorderFavorites(orderedKeys) }
  }

  fun removeFavorite(app: AppEntry) {
    viewModelScope.launch { repository.toggleFavorite(app.componentKey, currentlyFavorite = true) }
  }

  fun createFolder(name: String) {
    viewModelScope.launch { repository.createFolder(name) }
  }

  fun renameFolder(folderId: Long, name: String) {
    viewModelScope.launch { repository.renameFolder(folderId, name) }
  }

  fun deleteFolder(folderId: Long) {
    viewModelScope.launch { repository.deleteFolder(folderId) }
  }

  fun reorderFolders(orderedIds: List<Long>) {
    viewModelScope.launch { repository.reorderFolders(orderedIds) }
  }

  fun toggleAppInFolder(folder: LauncherFolder, app: AppEntry) {
    viewModelScope.launch {
      val isMember = folder.apps.any { it.componentKey == app.componentKey }
      if (isMember) {
        repository.removeAppFromFolder(folder.id, app.componentKey)
      } else {
        repository.addAppToFolder(folder.id, app.componentKey)
      }
    }
  }

  fun unhideApp(app: AppEntry) {
    viewModelScope.launch { repository.setAppHidden(app.componentKey, false) }
  }

  fun resetCustomLabel(app: AppEntry) {
    viewModelScope.launch { repository.setAppCustomLabel(app.componentKey, null) }
  }

  fun clearRecentLaunches() {
    viewModelScope.launch {
      repository.clearRecentLaunches()
      _messages.emit("Recent launches cleared.")
    }
  }

  suspend fun loadWidgetProviders(): List<WidgetProviderOption> =
    repository.getAvailableWidgetProviders()

  fun reorderWidgets(orderedIds: List<Int>) {
    viewModelScope.launch { repository.reorderWidgets(orderedIds) }
  }

  fun updateWidgetHeight(appWidgetId: Int, heightDp: Int) {
    viewModelScope.launch { repository.updateWidgetHeight(appWidgetId, heightDp) }
  }

  fun removeWidget(appWidgetId: Int) {
    viewModelScope.launch { repository.removeWidgetPlacement(appWidgetId) }
  }

  suspend fun exportBackupJson(): String = repository.exportBackupJson()

  fun importBackupJson(rawJson: String) {
    viewModelScope.launch {
      try {
        val result = repository.importBackupJson(rawJson)
        if (result.isSuccess) {
          _messages.emit("Backup imported successfully.")
        } else {
          _messages.emit(result.exceptionOrNull()?.message ?: "Invalid backup file.")
        }
      } catch (cancelled: CancellationException) {
        throw cancelled
      } catch (error: Exception) {
        _messages.emit(error.message ?: "Backup could not be imported.")
      }
    }
  }

  fun resetToDefaults() {
    viewModelScope.launch {
      repository.resetAllToDefaults()
      _messages.emit("Venos Launcher reset to defaults.")
    }
  }

  class Factory(private val repository: LauncherRepository) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = SettingsViewModel(repository) as T
  }
}
