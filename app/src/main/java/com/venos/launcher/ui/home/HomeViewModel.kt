package com.venos.launcher.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.venos.launcher.data.repository.HomeCatalogState
import com.venos.launcher.data.repository.LauncherRepository
import com.venos.launcher.domain.model.AppEntry
import com.venos.launcher.domain.model.AppSection
import com.venos.launcher.domain.model.AppShortcutItem
import com.venos.launcher.domain.model.LauncherFolder
import com.venos.launcher.domain.model.LauncherPreferences
import com.venos.launcher.domain.model.LauncherWidgetItem
import com.venos.launcher.domain.usecase.AppSortingAndGroupingUseCase
import com.venos.launcher.domain.usecase.SearchAppsUseCase
import com.venos.launcher.domain.usecase.SearchIndex
import com.venos.launcher.domain.usecase.SearchResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeUiState(
  val isLoading: Boolean = true,
  val preferencesLoaded: Boolean = false,
  val errorMessage: String? = null,
  val preferences: LauncherPreferences = LauncherPreferences(),
  val favoriteApps: List<AppEntry> = emptyList(),
  val recentApps: List<AppEntry> = emptyList(),
  val folders: List<LauncherFolder> = emptyList(),
  val sections: List<AppSection> = emptyList(),
  val indexLetters: List<String> = emptyList(),
  val allVisibleAppsCount: Int = 0,
  val widgets: List<LauncherWidgetItem> = emptyList(),
  val isSearchOpen: Boolean = false,
  val searchQuery: String = "",
  val searchResultsQuery: String = "",
  val searchResults: List<SearchResult> = emptyList(),
  val selectedAppForSheet: AppEntry? = null,
  val selectedAppShortcuts: List<AppShortcutItem> = emptyList(),
  val openedFolder: LauncherFolder? = null,
)

class HomeViewModel(
  private val repository: LauncherRepository,
  private val sortingUseCase: AppSortingAndGroupingUseCase = AppSortingAndGroupingUseCase(),
  private val searchUseCase: SearchAppsUseCase = SearchAppsUseCase(),
) : ViewModel() {

  private val searchOpen = MutableStateFlow(false)
  private val searchQuery = MutableStateFlow("")
  private val selectedAppKey = MutableStateFlow<String?>(null)
  private val shortcutsForSelected = MutableStateFlow<List<AppShortcutItem>>(emptyList())
  private val openedFolderId = MutableStateFlow<Long?>(null)

  private val _isDefaultLauncher = MutableStateFlow(false)
  val isDefaultLauncher: StateFlow<Boolean> = _isDefaultLauncher.asStateFlow()

  private val _toastMessages = MutableSharedFlow<String>(extraBufferCapacity = 4)
  val toastMessages: SharedFlow<String> = _toastMessages.asSharedFlow()

  // Keep catalog sorting/grouping separate from search input. Typing should not
  // rebuild the full alphabetical app sections on every key press.
  private data class HomeBaseState(
    val catalog: HomeCatalogState,
    val preferences: LauncherPreferences,
    val sections: List<AppSection>,
    val indexLetters: List<String>,
    val visibleAppsCount: Int,
    val searchIndex: SearchIndex,
  )

  private data class HomeSectionState(
    val catalog: HomeCatalogState,
    val sections: List<AppSection>,
    val indexLetters: List<String>,
    val visibleAppsCount: Int,
    val searchIndex: SearchIndex,
  )

  // Sorting depends on only two preferences. Keep this projection distinct so
  // theme, clock, spacing, and other UI-only changes do not regroup the app list.
  private val sectionConfigFlow = repository.preferencesFlow
    .map { prefs ->
      (prefs.hideFavoritesFromAllApps && prefs.showFavoritesSection) to prefs.appSortOption
    }
    .distinctUntilChanged()

  private val homeSectionsState = combine(
    repository.homeCatalogFlow,
    sectionConfigFlow,
  ) { catalog, sectionConfig ->
    val sections = sortingUseCase.buildSections(
      apps = catalog.allApps,
      hideFavorites = sectionConfig.first,
      sortOption = sectionConfig.second,
    )
    HomeSectionState(
      catalog = catalog,
      sections = sections,
      indexLetters = sortingUseCase.extractIndexLetters(sections),
      visibleAppsCount = sections.sumOf { it.apps.size },
      searchIndex = searchUseCase.index(catalog.allApps),
    )
  }.flowOn(Dispatchers.Default)

  private val homeBaseState: StateFlow<HomeBaseState> = combine(
    homeSectionsState,
    repository.preferencesFlow,
  ) { sectionState, prefs ->
    HomeBaseState(
      catalog = sectionState.catalog,
      preferences = prefs,
      sections = sectionState.sections,
      indexLetters = sectionState.indexLetters,
      visibleAppsCount = sectionState.visibleAppsCount,
      searchIndex = sectionState.searchIndex,
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5_000),
    initialValue = HomeBaseState(
      catalog = HomeCatalogState(),
      preferences = LauncherPreferences(),
      sections = emptyList(),
      indexLetters = emptyList(),
      visibleAppsCount = 0,
      searchIndex = searchUseCase.index(emptyList()),
    ),
  )

  private data class SearchResultsState(
    val query: String,
    val results: List<SearchResult>,
  )

  private val debouncedSearchQuery = searchQuery
    .debounce(120)
    .distinctUntilChanged()

  // Keep the query and its results in one value. This prevents a brief mismatch
  // where the UI could pair a new debounced query with the previous result list.
  private val searchResultsState: StateFlow<SearchResultsState> = combine(
    homeBaseState,
    searchOpen,
    debouncedSearchQuery,
  ) { base, isSearch, debouncedQuery ->
    SearchResultsState(
      query = debouncedQuery,
      results = if (isSearch) {
        searchUseCase.search(
          index = base.searchIndex,
          rawQuery = debouncedQuery,
          includeHidden = false,
          includePackageNames = base.preferences.searchIncludePackageNames,
        )
      } else {
        emptyList()
      },
    )
  }.flowOn(Dispatchers.Default).stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5_000),
    initialValue = SearchResultsState(query = "", results = emptyList()),
  )

  val uiState: StateFlow<HomeUiState> = combine(
    homeBaseState,
    searchOpen,
    searchQuery,
    searchResultsState,
    selectedAppKey,
    shortcutsForSelected,
    openedFolderId,
  ) { array ->
    val base = array[0] as HomeBaseState
    val catalog = base.catalog
    val prefs = base.preferences
    val isSearch = array[1] as Boolean
    val query = array[2] as String
    val searchState = array[3] as SearchResultsState
    val selectedKey = array[4] as String?
    @Suppress("UNCHECKED_CAST")
    val shortcuts = array[5] as List<AppShortcutItem>
    val folderId = array[6] as Long?

    val selectedApp = selectedKey?.let { key -> catalog.allApps.firstOrNull { it.componentKey == key } }
    val folder = folderId?.let { id -> catalog.folders.firstOrNull { it.id == id } }

    HomeUiState(
      isLoading = catalog.isLoading,
      preferencesLoaded = true,
      errorMessage = catalog.errorMessage,
      preferences = prefs,
      favoriteApps = catalog.favoriteApps,
      recentApps = catalog.recentApps.take(prefs.maxRecentApps),
      folders = catalog.folders,
      sections = base.sections,
      indexLetters = base.indexLetters,
      allVisibleAppsCount = base.visibleAppsCount,
      widgets = catalog.widgets,
      isSearchOpen = isSearch,
      searchQuery = query,
      searchResultsQuery = searchState.query,
      searchResults = searchState.results,
      selectedAppForSheet = selectedApp,
      selectedAppShortcuts = if (selectedApp != null) shortcuts else emptyList(),
      openedFolder = folder,
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5_000),
    initialValue = HomeUiState(),
  )

  fun setDefaultLauncherStatus(isDefault: Boolean) {
    _isDefaultLauncher.value = isDefault
  }

  fun refreshApps() {
    repository.appsProvider.refreshAsync()
  }

  fun openSearch() {
    searchOpen.value = true
  }

  fun closeSearch() {
    searchOpen.value = false
    searchQuery.value = ""
  }

  fun updateSearchQuery(query: String) {
    searchQuery.value = query
  }

  fun openAppSheet(app: AppEntry) {
    selectedAppKey.value = app.componentKey
    shortcutsForSelected.value = emptyList()
    viewModelScope.launch {
      val shortcuts = repository.getShortcuts(app.packageName)
      if (selectedAppKey.value == app.componentKey) {
        shortcutsForSelected.value = shortcuts
      }
    }
  }

  fun closeAppSheet() {
    selectedAppKey.value = null
    shortcutsForSelected.value = emptyList()
  }

  fun openFolder(folderId: Long) {
    openedFolderId.value = folderId
  }

  fun closeFolder() {
    openedFolderId.value = null
  }

  fun launchApp(app: AppEntry) {
    viewModelScope.launch {
      val result = repository.launchApp(app)
      if (result.isSuccess) {
        closeSearch()
        closeAppSheet()
        closeFolder()
      } else {
        _toastMessages.emit("Unable to open ${app.effectiveLabel}. It may have been uninstalled or disabled.")
      }
    }
  }

  fun launchShortcut(shortcut: AppShortcutItem) {
    val result = repository.launchShortcut(shortcut.packageName, shortcut.id)
    if (result.isSuccess) {
      closeAppSheet()
    } else {
      viewModelScope.launch {
        _toastMessages.emit("Could not launch shortcut.")
      }
    }
  }

  fun openAppInfo(app: AppEntry) {
    val result = repository.openAppInfo(app.packageName)
    if (result.isSuccess) {
      closeAppSheet()
    } else {
      viewModelScope.launch {
        _toastMessages.emit("Unable to open App info.")
      }
    }
  }

  fun toggleFavorite(app: AppEntry) {
    viewModelScope.launch {
      repository.toggleFavorite(app.componentKey, app.isFavorite)
    }
  }

  fun setAppHidden(app: AppEntry, hidden: Boolean) {
    viewModelScope.launch {
      repository.setAppHidden(app.componentKey, hidden)
      if (hidden) closeAppSheet()
    }
  }

  fun renameApp(app: AppEntry, newLabel: String?) {
    viewModelScope.launch {
      repository.setAppCustomLabel(app.componentKey, newLabel)
    }
  }

  fun createFolderAndAdd(name: String, app: AppEntry) {
    viewModelScope.launch {
      repository.createFolder(name, listOf(app.componentKey))
    }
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

  fun renameFolder(folderId: Long, newName: String) {
    viewModelScope.launch {
      repository.renameFolder(folderId, newName)
    }
  }

  fun deleteFolder(folderId: Long) {
    viewModelScope.launch {
      repository.deleteFolder(folderId)
      if (openedFolderId.value == folderId) closeFolder()
    }
  }

  fun removeWidget(appWidgetId: Int) {
    viewModelScope.launch {
      repository.removeWidgetPlacement(appWidgetId)
    }
  }

  fun completeOnboarding() {
    viewModelScope.launch {
      repository.updatePreferences { it.copy(onboardingCompleted = true) }
    }
  }

  fun updateThemeMode(mode: com.venos.launcher.domain.model.ThemeMode) {
    viewModelScope.launch {
      repository.updatePreferences { it.copy(themeMode = mode) }
    }
  }

  fun updateTextSize(size: com.venos.launcher.domain.model.TextSizeOption) {
    viewModelScope.launch {
      repository.updatePreferences { it.copy(textSize = size) }
    }
  }

  fun updateShowIcons(show: Boolean) {
    viewModelScope.launch {
      repository.updatePreferences { it.copy(showAppIcons = show) }
    }
  }

  fun toggleLightDarkTheme(currentlyDark: Boolean) {
    viewModelScope.launch {
      repository.updatePreferences { prefs ->
        val next = if (currentlyDark) {
          com.venos.launcher.domain.model.ThemeMode.LIGHT
        } else {
          com.venos.launcher.domain.model.ThemeMode.DARK
        }
        prefs.copy(themeMode = next)
      }
    }
  }

  class Factory(private val repository: LauncherRepository) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = HomeViewModel(repository) as T
  }
}
