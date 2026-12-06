package com.example.ui

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.BrowseMode
import com.example.model.ClipboardOperation
import com.example.model.FileItem
import com.example.model.StorageAccessState
import com.example.ui.components.CreateFolderDialog
import com.example.ui.components.DeleteConfirmDialog
import com.example.ui.components.FileBrowserView
import com.example.ui.components.FilePreviewDialog
import com.example.ui.components.FilePropertiesSheet
import com.example.ui.components.HomeDashboard
import com.example.ui.components.RenameFileDialog
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FileManagerScreen(viewModel: FileManagerViewModel) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val context = LocalContext.current
  val snackbarHostState = remember { SnackbarHostState() }

  var showCreateFolderDialog by remember { mutableStateOf(false) }
  var renameTarget by remember { mutableStateOf<FileItem?>(null) }
  var deleteTargets by remember { mutableStateOf<List<FileItem>>(emptyList()) }

  val legacyPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestMultiplePermissions(),
  ) {
    viewModel.refreshStorageAndPermissions()
  }

  val requestStorageAccess: () -> Unit = {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      val appSettingsIntent = Intent(
        Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
        Uri.parse("package:${context.packageName}"),
      )
      val launched = runCatching {
        context.startActivity(appSettingsIntent)
      }.isSuccess
      if (!launched) {
        runCatching {
          context.startActivity(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
        }
      }
    } else {
      legacyPermissionLauncher.launch(
        arrayOf(
          Manifest.permission.READ_EXTERNAL_STORAGE,
          Manifest.permission.WRITE_EXTERNAL_STORAGE,
        ),
      )
    }
  }

  val openExternal: (FileItem) -> Unit = { item ->
    val intent = viewModel.buildOpenIntent(item)
    if (intent != null) {
      runCatching {
        context.startActivity(Intent.createChooser(intent, "Open ${item.name}"))
      }.onFailure {
        viewModel.showStatus("No installed app can open ${item.extension.ifEmpty { "this" }} files.")
      }
    }
  }

  val shareFile: (FileItem) -> Unit = { item ->
    val intent = viewModel.buildShareIntent(item)
    if (intent != null) {
      runCatching {
        context.startActivity(Intent.createChooser(intent, "Share ${item.name}"))
      }.onFailure {
        viewModel.showStatus("Unable to share this file.")
      }
    }
  }

  LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
    viewModel.refreshStorageAndPermissions()
  }

  BackHandler(enabled = uiState.canNavigateBack) {
    viewModel.navigateBack()
  }

  LaunchedEffect(uiState.statusMessage) {
    val msg = uiState.statusMessage ?: return@LaunchedEffect
    snackbarHostState.showSnackbar(msg)
    viewModel.consumeStatusMessage()
  }

  val visibleItems = if (uiState.isSearchActive) uiState.searchResults else uiState.currentFiles
  val selectedItems = remember(uiState.selectedPaths, visibleItems) {
    visibleItems.filter { it.path in uiState.selectedPaths }
  }

  Scaffold(
    contentWindowInsets = WindowInsets.safeDrawing,
    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    topBar = {
      when {
        uiState.isSelectionMode -> {
          TopAppBar(
            navigationIcon = {
              IconButton(onClick = { viewModel.clearSelection() }) {
                Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cd_close))
              }
            },
            title = {
              Text(
                "${uiState.selectedPaths.size} selected",
                style = MaterialTheme.typography.titleLarge,
              )
            },
            actions = {
              IconButton(onClick = { viewModel.selectAllVisible() }) {
                Icon(Icons.Rounded.SelectAll, contentDescription = "Select all")
              }
              IconButton(
                onClick = { viewModel.stageClipboard(selectedItems, ClipboardOperation.COPY) },
                modifier = Modifier.testTag("selection_copy_button"),
              ) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy selected")
              }
              IconButton(
                onClick = { viewModel.stageClipboard(selectedItems, ClipboardOperation.MOVE) },
                modifier = Modifier.testTag("selection_move_button"),
              ) {
                Icon(Icons.AutoMirrored.Rounded.DriveFileMove, contentDescription = "Move selected")
              }
              IconButton(
                onClick = { deleteTargets = selectedItems },
                modifier = Modifier.testTag("selection_delete_button"),
              ) {
                Icon(
                  Icons.Rounded.DeleteOutline,
                  contentDescription = "Delete selected",
                  tint = MaterialTheme.colorScheme.error,
                )
              }
            },
            colors = TopAppBarDefaults.topAppBarColors(
              containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            ),
          )
        }
        uiState.isSearchActive -> {
          TopAppBar(
            navigationIcon = {
              IconButton(onClick = { viewModel.setSearchActive(false) }) {
                Icon(
                  Icons.AutoMirrored.Rounded.ArrowBack,
                  contentDescription = stringResource(R.string.cd_navigate_up),
                )
              }
            },
            title = {
              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .background(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(14.dp),
                  )
                  .padding(horizontal = 14.dp, vertical = 10.dp),
              ) {
                if (uiState.searchQuery.isEmpty()) {
                  Text(
                    text = if (uiState.browseMode is BrowseMode.Directory) {
                      "Search in folder…"
                    } else {
                      "Search all device files…"
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                BasicTextField(
                  value = uiState.searchQuery,
                  onValueChange = { viewModel.updateSearchQuery(it) },
                  singleLine = true,
                  textStyle = MaterialTheme.typography.bodyLarge.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                  ),
                  cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                  modifier = Modifier
                    .fillMaxWidth()
                    .testTag("search_input"),
                )
              }
            },
            actions = {
              if (uiState.searchQuery.isNotEmpty()) {
                IconButton(onClick = { viewModel.updateSearchQuery("") }) {
                  Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cd_clear_search))
                }
              }
            },
          )
        }
        else -> {
          val mode = uiState.browseMode
          TopAppBar(
            navigationIcon = {
              if (mode != BrowseMode.Home) {
                IconButton(
                  onClick = { viewModel.navigateBack() },
                  modifier = Modifier.testTag("top_back_button"),
                ) {
                  Icon(
                    Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.cd_navigate_up),
                  )
                }
              }
            },
            title = {
              when (mode) {
                BrowseMode.Home -> {
                  Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                      text = stringResource(R.string.app_name),
                      style = MaterialTheme.typography.titleLarge,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.WifiOff,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(12.dp),
                      )
                      Text(
                        text = "100% Offline • Device Storage",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                      )
                    }
                  }
                }
                is BrowseMode.Directory -> {
                  val folderTitle = if (mode.path == uiState.primaryStoragePath) {
                    "Internal Storage"
                  } else {
                    File(mode.path).name.ifEmpty { mode.path }
                  }
                  Text(
                    text = folderTitle,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                is BrowseMode.Category -> {
                  Text(
                    text = mode.category.label,
                    style = MaterialTheme.typography.titleLarge,
                  )
                }
                BrowseMode.Recent -> {
                  Text(
                    text = "Recent Files",
                    style = MaterialTheme.typography.titleLarge,
                  )
                }
              }
            },
            actions = {
              if (uiState.accessState == StorageAccessState.GRANTED) {
                IconButton(
                  onClick = { viewModel.setSearchActive(true) },
                  modifier = Modifier.testTag("search_button"),
                ) {
                  Icon(
                    Icons.Rounded.Search,
                    contentDescription = stringResource(R.string.cd_search_files),
                  )
                }
              }
              IconButton(
                onClick = { viewModel.refreshStorageAndPermissions() },
                modifier = Modifier.testTag("refresh_button"),
              ) {
                Icon(
                  Icons.Rounded.Refresh,
                  contentDescription = stringResource(R.string.cd_refresh),
                )
              }
            },
          )
        }
      }
    },
    floatingActionButton = {
      val inWritableDirectory = !uiState.isSearchActive &&
        !uiState.isSelectionMode &&
        uiState.browseMode is BrowseMode.Directory &&
        uiState.accessState == StorageAccessState.GRANTED &&
        uiState.clipboard == null
      AnimatedVisibility(visible = inWritableDirectory) {
        FloatingActionButton(
          onClick = { showCreateFolderDialog = true },
          containerColor = MaterialTheme.colorScheme.primary,
          contentColor = MaterialTheme.colorScheme.onPrimary,
          modifier = Modifier.testTag("new_folder_fab"),
        ) {
          Icon(
            imageVector = Icons.Rounded.CreateNewFolder,
            contentDescription = stringResource(R.string.cd_new_folder),
          )
        }
      }
    },
    bottomBar = {
      val clipboard = uiState.clipboard
      if (clipboard != null && uiState.browseMode is BrowseMode.Directory && !uiState.isSearchActive) {
        Surface(
          color = MaterialTheme.colorScheme.surfaceContainerHigh,
          tonalElevation = 6.dp,
          modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding(),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = if (clipboard.operation == ClipboardOperation.COPY) {
                  "Copy ${clipboard.items.size} item(s)"
                } else {
                  "Move ${clipboard.items.size} item(s)"
                },
                style = MaterialTheme.typography.titleSmall,
              )
              Text(
                text = "Navigate to destination and paste",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              TextButton(onClick = { viewModel.clearClipboard() }) {
                Text("Cancel")
              }
              Button(
                onClick = { viewModel.pasteClipboardHere() },
                modifier = Modifier.testTag("paste_here_button"),
              ) {
                Icon(Icons.Rounded.ContentPaste, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Paste")
              }
            }
          }
        }
      }
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
    ) {
      if (uiState.browseMode == BrowseMode.Home && !uiState.isSearchActive) {
        HomeDashboard(
          accessState = uiState.accessState,
          storageSummary = uiState.storageSummary,
          primaryStoragePath = uiState.primaryStoragePath,
          pinnedPaths = uiState.preferences.pinnedPaths,
          onRequestStorageAccess = requestStorageAccess,
          onOpenDirectory = { path ->
            if (uiState.accessState == StorageAccessState.GRANTED) {
              viewModel.openDirectory(path)
            } else {
              requestStorageAccess()
            }
          },
          onOpenCategory = { category ->
            if (uiState.accessState == StorageAccessState.GRANTED) {
              viewModel.openCategory(category)
            } else {
              requestStorageAccess()
            }
          },
          onOpenRecent = {
            if (uiState.accessState == StorageAccessState.GRANTED) {
              viewModel.openRecent()
            } else {
              requestStorageAccess()
            }
          },
        )
      } else {
        FileBrowserView(
          browseMode = uiState.browseMode,
          isSearchActive = uiState.isSearchActive,
          searchQuery = uiState.searchQuery,
          items = visibleItems,
          isLoading = if (uiState.isSearchActive) uiState.isSearching else uiState.isLoadingFiles,
          volumes = uiState.storageSummary.volumes,
          selectedPaths = uiState.selectedPaths,
          isSelectionMode = uiState.isSelectionMode,
          viewMode = uiState.preferences.viewMode,
          sortOption = uiState.preferences.sortOption,
          showHidden = uiState.preferences.showHiddenFiles,
          pinnedPaths = uiState.preferences.pinnedPaths,
          onBreadcrumbClick = { viewModel.openBreadcrumb(it) },
          onGoHome = { viewModel.goHome() },
          onToggleViewMode = { viewModel.toggleViewMode() },
          onSelectSort = { viewModel.setSortOption(it) },
          onToggleHidden = { viewModel.toggleShowHidden() },
          onItemClick = { item ->
            if (uiState.isSelectionMode) {
              viewModel.toggleItemSelection(item.path)
            } else if (item.isDirectory) {
              viewModel.openDirectory(item.path)
            } else {
              viewModel.openPreview(item)
            }
          },
          onItemLongClick = { item -> viewModel.toggleItemSelection(item.path) },
          onOpenExternal = openExternal,
          onShare = shareFile,
          onCopy = { viewModel.stageClipboard(listOf(it), ClipboardOperation.COPY) },
          onMove = { viewModel.stageClipboard(listOf(it), ClipboardOperation.MOVE) },
          onRename = { renameTarget = it },
          onDelete = { deleteTargets = listOf(it) },
          onInspect = { viewModel.inspectFile(it) },
          onTogglePin = { viewModel.togglePinFolder(it.path) },
        )
      }
    }
  }

  if (showCreateFolderDialog) {
    CreateFolderDialog(
      onDismiss = { showCreateFolderDialog = false },
      onCreate = { name ->
        showCreateFolderDialog = false
        viewModel.createFolder(name)
      },
    )
  }

  renameTarget?.let { target ->
    RenameFileDialog(
      item = target,
      onDismiss = { renameTarget = null },
      onRename = { newName ->
        renameTarget = null
        viewModel.renameItem(target, newName)
      },
    )
  }

  if (deleteTargets.isNotEmpty()) {
    DeleteConfirmDialog(
      items = deleteTargets,
      onDismiss = { deleteTargets = emptyList() },
      onConfirmDelete = {
        val toDelete = deleteTargets
        deleteTargets = emptyList()
        viewModel.deleteItems(toDelete)
      },
    )
  }

  uiState.previewContent?.let { preview ->
    FilePreviewDialog(
      preview = preview,
      onDismiss = { viewModel.dismissPreview() },
      onOpenExternal = openExternal,
      onShare = shareFile,
      onInspect = { item ->
        viewModel.dismissPreview()
        viewModel.inspectFile(item)
      },
    )
  }

  uiState.inspectItem?.let { item ->
    FilePropertiesSheet(
      item = item,
      folderStats = uiState.inspectFolderStats,
      isLoadingStats = uiState.isLoadingFolderStats,
      onDismiss = { viewModel.dismissInspect() },
      onOpenExternal = openExternal,
      onShare = shareFile,
    )
  }
}
