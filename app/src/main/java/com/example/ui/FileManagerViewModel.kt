package com.example.ui

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DeviceStorageRepository
import com.example.data.FilePreferences
import com.example.data.UserPreferences
import com.example.model.BrowseMode
import com.example.model.ClipboardOperation
import com.example.model.ClipboardState
import com.example.model.FileCategory
import com.example.model.FileItem
import com.example.model.FilePreviewContent
import com.example.model.FolderStats
import com.example.model.SortOption
import com.example.model.StorageAccessState
import com.example.model.StorageSummary
import com.example.model.ViewMode
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

data class FileManagerUiState(
  val accessState: StorageAccessState = StorageAccessState.NEEDS_ALL_FILES_ACCESS,
  val browseMode: BrowseMode = BrowseMode.Home,
  val backStack: List<BrowseMode> = emptyList(),
  val currentFiles: List<FileItem> = emptyList(),
  val isLoadingFiles: Boolean = false,
  val storageSummary: StorageSummary = StorageSummary(
    volumes = emptyList(),
    categoryCounts = emptyMap(),
    categoryBytes = emptyMap(),
    totalScannedFiles = 0,
    totalScannedFolders = 0,
    isScanning = false,
  ),
  val searchQuery: String = "",
  val isSearchActive: Boolean = false,
  val searchResults: List<FileItem> = emptyList(),
  val isSearching: Boolean = false,
  val selectedPaths: Set<String> = emptySet(),
  val clipboard: ClipboardState? = null,
  val preferences: UserPreferences = UserPreferences(),
  val previewContent: FilePreviewContent? = null,
  val inspectItem: FileItem? = null,
  val inspectFolderStats: FolderStats? = null,
  val isLoadingFolderStats: Boolean = false,
  val primaryStoragePath: String = "",
  val statusMessage: String? = null,
) {
  val isSelectionMode: Boolean get() = selectedPaths.isNotEmpty()
  val canNavigateBack: Boolean get() = isSearchActive || isSelectionMode || browseMode != BrowseMode.Home
}

class FileManagerViewModel(application: Application) : AndroidViewModel(application) {

  private val repository = DeviceStorageRepository(application.applicationContext)
  private val preferences = FilePreferences(application.applicationContext)

  private val _uiState = MutableStateFlow(
    FileManagerUiState(
      accessState = repository.getStorageAccessState(),
      primaryStoragePath = repository.getPrimaryStoragePath(),
    ),
  )
  val uiState: StateFlow<FileManagerUiState> = _uiState.asStateFlow()

  private var scanJob: Job? = null
  private var loadJob: Job? = null
  private var searchJob: Job? = null
  private var statsJob: Job? = null

  init {
    viewModelScope.launch {
      preferences.preferencesFlow.collectLatest { prefs ->
        _uiState.update { it.copy(preferences = prefs) }
        refreshCurrentView()
      }
    }
    refreshStorageAndPermissions()
  }

  fun refreshStorageAndPermissions() {
    val access = repository.getStorageAccessState()
    val primaryPath = repository.getPrimaryStoragePath()
    _uiState.update {
      it.copy(
        accessState = access,
        primaryStoragePath = primaryPath,
      )
    }
    scanStorageSummary()
    refreshCurrentView()
  }

  private fun scanStorageSummary() {
    scanJob?.cancel()
    scanJob = viewModelScope.launch {
      _uiState.update {
        it.copy(storageSummary = it.storageSummary.copy(isScanning = true))
      }
      val volumes = repository.getStorageVolumes()
      _uiState.update {
        it.copy(storageSummary = it.storageSummary.copy(volumes = volumes))
      }
      if (_uiState.value.accessState == StorageAccessState.GRANTED) {
        val summary = repository.scanStorageSummary(_uiState.value.preferences.showHiddenFiles)
        _uiState.update { it.copy(storageSummary = summary) }
      } else {
        _uiState.update {
          it.copy(
            storageSummary = StorageSummary(
              volumes = volumes,
              categoryCounts = emptyMap(),
              categoryBytes = emptyMap(),
              totalScannedFiles = 0,
              totalScannedFolders = 0,
              isScanning = false,
            ),
          )
        }
      }
    }
  }

  fun openDirectory(path: String) {
    navigateTo(BrowseMode.Directory(path))
  }

  fun openBreadcrumb(path: String) {
    _uiState.update { state ->
      val newMode = BrowseMode.Directory(path)
      state.copy(
        browseMode = newMode,
        selectedPaths = emptySet(),
      )
    }
    refreshCurrentView()
  }

  fun openCategory(category: FileCategory) {
    if (category == FileCategory.ALL) {
      openDirectory(_uiState.value.primaryStoragePath)
    } else {
      navigateTo(BrowseMode.Category(category))
    }
  }

  fun openRecent() {
    navigateTo(BrowseMode.Recent)
  }

  fun goHome() {
    _uiState.update {
      it.copy(
        browseMode = BrowseMode.Home,
        backStack = emptyList(),
        selectedPaths = emptySet(),
        isSearchActive = false,
        searchQuery = "",
        searchResults = emptyList(),
      )
    }
  }

  private fun navigateTo(mode: BrowseMode) {
    _uiState.update { state ->
      if (state.browseMode == mode) return@update state
      state.copy(
        backStack = state.backStack + state.browseMode,
        browseMode = mode,
        selectedPaths = emptySet(),
        isSearchActive = false,
        searchQuery = "",
        searchResults = emptyList(),
      )
    }
    refreshCurrentView()
  }

  fun navigateBack(): Boolean {
    val state = _uiState.value
    if (state.isSelectionMode) {
      clearSelection()
      return true
    }
    if (state.isSearchActive) {
      setSearchActive(false)
      return true
    }
    val current = state.browseMode
    if (current is BrowseMode.Directory) {
      val parent = File(current.path).parentFile
      val isVolumeRoot = state.storageSummary.volumes.any { it.path == current.path } ||
        current.path == state.primaryStoragePath
      if (!isVolumeRoot && parent != null && parent.exists() && parent.canRead()) {
        _uiState.update { it.copy(browseMode = BrowseMode.Directory(parent.absolutePath)) }
        refreshCurrentView()
        return true
      }
    }
    if (state.backStack.isNotEmpty()) {
      val previous = state.backStack.last()
      _uiState.update {
        it.copy(
          browseMode = previous,
          backStack = it.backStack.dropLast(1),
          selectedPaths = emptySet(),
        )
      }
      refreshCurrentView()
      return true
    }
    if (current != BrowseMode.Home) {
      goHome()
      return true
    }
    return false
  }

  fun refreshCurrentView() {
    val state = _uiState.value
    val prefs = state.preferences
    val mode = state.browseMode
    if (mode == BrowseMode.Home) {
      _uiState.update { it.copy(currentFiles = emptyList(), isLoadingFiles = false) }
      return
    }
    loadJob?.cancel()
    loadJob = viewModelScope.launch {
      _uiState.update { it.copy(isLoadingFiles = true) }
      val items = when (mode) {
        BrowseMode.Home -> emptyList()
        is BrowseMode.Directory -> repository.listDirectory(
          path = mode.path,
          showHidden = prefs.showHiddenFiles,
          sortOption = prefs.sortOption,
        )
        is BrowseMode.Category -> repository.getFilesForCategory(
          category = mode.category,
          showHidden = prefs.showHiddenFiles,
          sortOption = prefs.sortOption,
        )
        BrowseMode.Recent -> repository.getRecentFiles(
          showHidden = prefs.showHiddenFiles,
        )
      }
      _uiState.update { it.copy(currentFiles = items, isLoadingFiles = false) }
    }
  }

  fun setSearchActive(active: Boolean) {
    _uiState.update {
      it.copy(
        isSearchActive = active,
        searchQuery = if (active) it.searchQuery else "",
        searchResults = if (active) it.searchResults else emptyList(),
        isSearching = false,
      )
    }
  }

  fun updateSearchQuery(query: String) {
    _uiState.update { it.copy(searchQuery = query) }
    searchJob?.cancel()
    if (query.isBlank()) {
      _uiState.update { it.copy(searchResults = emptyList(), isSearching = false) }
      return
    }
    searchJob = viewModelScope.launch {
      _uiState.update { it.copy(isSearching = true) }
      delay(220)
      val state = _uiState.value
      val scopeRoot = (state.browseMode as? BrowseMode.Directory)?.path
      val results = repository.searchFiles(
        query = query,
        rootPath = scopeRoot,
        showHidden = state.preferences.showHiddenFiles,
        sortOption = state.preferences.sortOption,
      )
      _uiState.update { it.copy(searchResults = results, isSearching = false) }
    }
  }

  fun toggleItemSelection(path: String) {
    _uiState.update { state ->
      val next = if (path in state.selectedPaths) {
        state.selectedPaths - path
      } else {
        state.selectedPaths + path
      }
      state.copy(selectedPaths = next)
    }
  }

  fun selectAllVisible() {
    _uiState.update { state ->
      val visible = if (state.isSearchActive) state.searchResults else state.currentFiles
      state.copy(selectedPaths = visible.map { it.path }.toSet())
    }
  }

  fun clearSelection() {
    _uiState.update { it.copy(selectedPaths = emptySet()) }
  }

  fun toggleViewMode() {
    val next = if (_uiState.value.preferences.viewMode == ViewMode.LIST) {
      ViewMode.GRID
    } else {
      ViewMode.LIST
    }
    viewModelScope.launch { preferences.setViewMode(next) }
  }

  fun setSortOption(option: SortOption) {
    viewModelScope.launch { preferences.setSortOption(option) }
  }

  fun toggleShowHidden() {
    val next = !_uiState.value.preferences.showHiddenFiles
    viewModelScope.launch {
      preferences.setShowHiddenFiles(next)
      scanStorageSummary()
    }
  }

  fun togglePinFolder(path: String) {
    viewModelScope.launch {
      preferences.togglePinnedPath(path)
    }
  }

  fun createFolder(name: String) {
    val dirMode = _uiState.value.browseMode as? BrowseMode.Directory ?: return
    viewModelScope.launch {
      val result = repository.createFolder(dirMode.path, name)
      result.onSuccess {
        showStatus("Folder \"${it.name}\" created")
        refreshStorageAndPermissions()
      }.onFailure {
        showStatus(it.message ?: "Failed to create folder")
      }
    }
  }

  fun renameItem(item: FileItem, newName: String) {
    viewModelScope.launch {
      val result = repository.renameFile(item.path, newName)
      result.onSuccess {
        showStatus("Renamed to \"${it.name}\"")
        clearSelection()
        refreshStorageAndPermissions()
      }.onFailure {
        showStatus(it.message ?: "Rename failed")
      }
    }
  }

  fun deleteItems(items: List<FileItem>) {
    if (items.isEmpty()) return
    viewModelScope.launch {
      val result = repository.deleteFiles(items.map { it.path })
      result.onSuccess { count ->
        showStatus("Deleted $count item${if (count == 1) "" else "s"}")
        clearSelection()
        refreshStorageAndPermissions()
      }.onFailure {
        showStatus(it.message ?: "Could not delete item(s)")
      }
    }
  }

  fun stageClipboard(items: List<FileItem>, operation: ClipboardOperation) {
    if (items.isEmpty()) return
    _uiState.update {
      it.copy(
        clipboard = ClipboardState(items = items, operation = operation),
        selectedPaths = emptySet(),
        statusMessage = if (operation == ClipboardOperation.COPY) {
          "Copied ${items.size} item(s). Open destination folder and tap Paste."
        } else {
          "Ready to move ${items.size} item(s). Open destination folder and tap Paste."
        },
      )
    }
  }

  fun clearClipboard() {
    _uiState.update { it.copy(clipboard = null) }
  }

  fun pasteClipboardHere() {
    val clipboard = _uiState.value.clipboard ?: return
    val dest = (_uiState.value.browseMode as? BrowseMode.Directory)?.path ?: return
    viewModelScope.launch {
      val isMove = clipboard.operation == ClipboardOperation.MOVE
      val result = repository.copyOrMoveFiles(
        sourcePaths = clipboard.items.map { it.path },
        destinationDirPath = dest,
        move = isMove,
      )
      result.onSuccess { count ->
        _uiState.update { it.copy(clipboard = null) }
        showStatus("${if (isMove) "Moved" else "Copied"} $count item${if (count == 1) "" else "s"}")
        refreshStorageAndPermissions()
      }.onFailure {
        showStatus(it.message ?: "Paste failed")
      }
    }
  }

  fun openPreview(item: FileItem) {
    if (item.isDirectory) {
      openDirectory(item.path)
      return
    }
    viewModelScope.launch {
      val content = repository.readPreview(item)
      _uiState.update { it.copy(previewContent = content) }
    }
  }

  fun dismissPreview() {
    _uiState.update { it.copy(previewContent = null) }
  }

  fun inspectFile(item: FileItem) {
    statsJob?.cancel()
    _uiState.update {
      it.copy(
        inspectItem = item,
        inspectFolderStats = null,
        isLoadingFolderStats = item.isDirectory,
      )
    }
    if (item.isDirectory) {
      statsJob = viewModelScope.launch {
        val stats = repository.computeFolderStats(item.path)
        _uiState.update {
          it.copy(
            inspectFolderStats = stats,
            isLoadingFolderStats = false,
          )
        }
      }
    }
  }

  fun dismissInspect() {
    statsJob?.cancel()
    _uiState.update {
      it.copy(
        inspectItem = null,
        inspectFolderStats = null,
        isLoadingFolderStats = false,
      )
    }
  }

  fun buildOpenIntent(item: FileItem): Intent? = repository.buildOpenFileIntent(item)

  fun buildShareIntent(item: FileItem): Intent? = repository.buildShareFileIntent(item)

  fun showStatus(message: String) {
    _uiState.update { it.copy(statusMessage = message) }
  }

  fun consumeStatusMessage() {
    _uiState.update { it.copy(statusMessage = null) }
  }
}
