package com.example.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.FolderOff
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.FileFormatters
import com.example.model.BrowseMode
import com.example.model.ClipboardOperation
import com.example.model.FileItem
import com.example.model.SortOption
import com.example.model.StorageVolumeInfo
import com.example.model.ViewMode

@Composable
fun FileBrowserView(
  browseMode: BrowseMode,
  isSearchActive: Boolean,
  searchQuery: String,
  items: List<FileItem>,
  isLoading: Boolean,
  volumes: List<StorageVolumeInfo>,
  selectedPaths: Set<String>,
  isSelectionMode: Boolean,
  viewMode: ViewMode,
  sortOption: SortOption,
  showHidden: Boolean,
  pinnedPaths: Set<String>,
  onBreadcrumbClick: (String) -> Unit,
  onGoHome: () -> Unit,
  onToggleViewMode: () -> Unit,
  onSelectSort: (SortOption) -> Unit,
  onToggleHidden: () -> Unit,
  onItemClick: (FileItem) -> Unit,
  onItemLongClick: (FileItem) -> Unit,
  onOpenExternal: (FileItem) -> Unit,
  onShare: (FileItem) -> Unit,
  onCopy: (FileItem) -> Unit,
  onMove: (FileItem) -> Unit,
  onRename: (FileItem) -> Unit,
  onDelete: (FileItem) -> Unit,
  onInspect: (FileItem) -> Unit,
  onTogglePin: (FileItem) -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(modifier = modifier.fillMaxSize()) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 960.dp)
        .align(Alignment.TopCenter),
    ) {
      if (!isSearchActive && browseMode is BrowseMode.Directory) {
        BreadcrumbBar(
          path = browseMode.path,
          volumes = volumes,
          onHomeClick = onGoHome,
          onCrumbClick = onBreadcrumbClick,
        )
      }

      BrowserToolbar(
        itemCount = items.size,
        viewMode = viewMode,
        sortOption = sortOption,
        showHidden = showHidden,
        showSortControls = browseMode !is BrowseMode.Recent,
        onToggleViewMode = onToggleViewMode,
        onSelectSort = onSelectSort,
        onToggleHidden = onToggleHidden,
      )

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

      when {
        isLoading -> {
          Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
          ) {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              CircularProgressIndicator()
              Text(
                text = if (isSearchActive) "Searching device files…" else "Loading files…",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
        items.isEmpty() -> {
          EmptyFilesView(
            isSearchActive = isSearchActive,
            searchQuery = searchQuery,
            showHidden = showHidden,
            browseMode = browseMode,
          )
        }
        viewMode == ViewMode.LIST -> {
          LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            items(items, key = { it.path }) { item ->
              val isSelected = item.path in selectedPaths
              FileListRow(
                item = item,
                isSelected = isSelected,
                isSelectionMode = isSelectionMode,
                isPinned = item.path in pinnedPaths,
                showFullPath = isSearchActive || browseMode !is BrowseMode.Directory,
                onClick = { onItemClick(item) },
                onLongClick = { onItemLongClick(item) },
                onOpenExternal = { onOpenExternal(item) },
                onShare = { onShare(item) },
                onCopy = { onCopy(item) },
                onMove = { onMove(item) },
                onRename = { onRename(item) },
                onDelete = { onDelete(item) },
                onInspect = { onInspect(item) },
                onTogglePin = { onTogglePin(item) },
              )
            }
          }
        }
        else -> {
          LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 152.dp),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 104.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            items(items, key = { it.path }) { item ->
              val isSelected = item.path in selectedPaths
              FileGridCard(
                item = item,
                isSelected = isSelected,
                isSelectionMode = isSelectionMode,
                isPinned = item.path in pinnedPaths,
                onClick = { onItemClick(item) },
                onLongClick = { onItemLongClick(item) },
                onOpenExternal = { onOpenExternal(item) },
                onShare = { onShare(item) },
                onCopy = { onCopy(item) },
                onMove = { onMove(item) },
                onRename = { onRename(item) },
                onDelete = { onDelete(item) },
                onInspect = { onInspect(item) },
                onTogglePin = { onTogglePin(item) },
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun BreadcrumbBar(
  path: String,
  volumes: List<StorageVolumeInfo>,
  onHomeClick: () -> Unit,
  onCrumbClick: (String) -> Unit,
) {
  val matchedVolume = remember(path, volumes) {
    volumes.filter { path.startsWith(it.path) }.maxByOrNull { it.path.length }
  }
  val crumbs = remember(path, matchedVolume) {
    if (matchedVolume != null) {
      val rootPath = matchedVolume.path
      val relative = path.removePrefix(rootPath).trim('/')
      val list = mutableListOf(matchedVolume.label to rootPath)
      if (relative.isNotEmpty()) {
        var current = rootPath
        relative.split('/').filter { it.isNotEmpty() }.forEach { part ->
          current = "$current/$part"
          list.add(part to current)
        }
      }
      list
    } else {
      val parts = path.split('/').filter { it.isNotEmpty() }
      var current = ""
      parts.map { part ->
        current = "$current/$part"
        part to current
      }
    }
  }

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .horizontalScroll(rememberScrollState())
      .padding(horizontal = 12.dp, vertical = 6.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    Surface(
      color = MaterialTheme.colorScheme.surfaceContainer,
      shape = RoundedCornerShape(10.dp),
      modifier = Modifier
        .clip(RoundedCornerShape(10.dp))
        .clickable(onClick = onHomeClick)
        .testTag("breadcrumb_home"),
    ) {
      Icon(
        imageVector = Icons.Rounded.Home,
        contentDescription = "Home",
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier
          .padding(horizontal = 10.dp, vertical = 6.dp)
          .size(18.dp),
      )
    }

    crumbs.forEachIndexed { index, (label, crumbPath) ->
      Icon(
        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(16.dp),
      )
      val isLast = index == crumbs.lastIndex
      Surface(
        color = if (isLast) {
          MaterialTheme.colorScheme.primaryContainer
        } else {
          MaterialTheme.colorScheme.surfaceContainer
        },
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
          .clip(RoundedCornerShape(10.dp))
          .clickable(enabled = !isLast) { onCrumbClick(crumbPath) },
      ) {
        Text(
          text = label,
          style = MaterialTheme.typography.labelLarge,
          color = if (isLast) {
            MaterialTheme.colorScheme.onPrimaryContainer
          } else {
            MaterialTheme.colorScheme.onSurface
          },
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        )
      }
    }
  }
}

@Composable
private fun BrowserToolbar(
  itemCount: Int,
  viewMode: ViewMode,
  sortOption: SortOption,
  showHidden: Boolean,
  showSortControls: Boolean,
  onToggleViewMode: () -> Unit,
  onSelectSort: (SortOption) -> Unit,
  onToggleHidden: () -> Unit,
) {
  var sortMenuExpanded by remember { mutableStateOf(false) }

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 14.dp, vertical = 6.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Text(
      text = "$itemCount item${if (itemCount == 1) "" else "s"}",
      style = MaterialTheme.typography.labelMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      FilterChip(
        selected = showHidden,
        onClick = onToggleHidden,
        label = { Text("Hidden", style = MaterialTheme.typography.labelSmall) },
        leadingIcon = {
          Icon(
            imageVector = if (showHidden) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
        },
        modifier = Modifier.testTag("toggle_hidden_chip"),
      )

      if (showSortControls) {
        Box {
          FilterChip(
            selected = false,
            onClick = { sortMenuExpanded = true },
            label = {
              Text(
                sortOption.label.substringBefore(" ("),
                style = MaterialTheme.typography.labelSmall,
              )
            },
            leadingIcon = {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.Sort,
                contentDescription = stringResource(R.string.cd_sort_options),
                modifier = Modifier.size(16.dp),
              )
            },
            modifier = Modifier.testTag("sort_button"),
          )
          DropdownMenu(
            expanded = sortMenuExpanded,
            onDismissRequest = { sortMenuExpanded = false },
          ) {
            SortOption.entries.forEach { option ->
              DropdownMenuItem(
                text = { Text(option.label) },
                onClick = {
                  sortMenuExpanded = false
                  onSelectSort(option)
                },
              )
            }
          }
        }
      }

      IconButton(
        onClick = onToggleViewMode,
        modifier = Modifier.testTag("toggle_view_mode_button"),
      ) {
        Icon(
          imageVector = if (viewMode == ViewMode.LIST) {
            Icons.Rounded.GridView
          } else {
            Icons.AutoMirrored.Rounded.ViewList
          },
          contentDescription = stringResource(R.string.cd_toggle_view),
        )
      }
    }
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FileListRow(
  item: FileItem,
  isSelected: Boolean,
  isSelectionMode: Boolean,
  isPinned: Boolean,
  showFullPath: Boolean,
  onClick: () -> Unit,
  onLongClick: () -> Unit,
  onOpenExternal: () -> Unit,
  onShare: () -> Unit,
  onCopy: () -> Unit,
  onMove: () -> Unit,
  onRename: () -> Unit,
  onDelete: () -> Unit,
  onInspect: () -> Unit,
  onTogglePin: () -> Unit,
) {
  var menuExpanded by remember { mutableStateOf(false) }

  Surface(
    color = if (isSelected) {
      MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
    } else {
      MaterialTheme.colorScheme.surface
    },
    shape = RoundedCornerShape(16.dp),
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(16.dp))
      .border(
        width = 1.dp,
        color = if (isSelected) {
          MaterialTheme.colorScheme.primary
        } else {
          MaterialTheme.colorScheme.outlineVariant
        },
        shape = RoundedCornerShape(16.dp),
      )
      .combinedClickable(
        onClick = onClick,
        onLongClick = onLongClick,
      )
      .testTag("file_row_${item.name}"),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      if (isSelectionMode) {
        Icon(
          imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
          contentDescription = if (isSelected) "Selected" else "Not selected",
          tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(24.dp),
        )
      }

      FileThumbnailBadge(item = item, size = 44.dp, cornerRadius = 12.dp)

      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = item.name,
          style = MaterialTheme.typography.titleMedium,
          color = if (item.isHidden) {
            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f)
          } else {
            MaterialTheme.colorScheme.onSurface
          },
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        val meta = buildString {
          if (item.isDirectory) {
            append("${item.childCount} item${if (item.childCount == 1) "" else "s"}")
          } else {
            append(FileFormatters.formatFileSize(item.sizeBytes))
          }
          append(" • ")
          append(FileFormatters.formatShortDate(item.lastModifiedMillis))
          if (showFullPath) {
            append(" • ")
            append(File(item.path).parent ?: "")
          }
        }
        Text(
          text = meta,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      if (!isSelectionMode) {
        Box {
          IconButton(
            onClick = { menuExpanded = true },
            modifier = Modifier.testTag("more_button_${item.name}"),
          ) {
            Icon(
              imageVector = Icons.Rounded.MoreVert,
              contentDescription = stringResource(R.string.cd_more_options),
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          FileActionsMenu(
            expanded = menuExpanded,
            item = item,
            isPinned = isPinned,
            onDismiss = { menuExpanded = false },
            onOpenExternal = onOpenExternal,
            onShare = onShare,
            onCopy = onCopy,
            onMove = onMove,
            onRename = onRename,
            onDelete = onDelete,
            onInspect = onInspect,
            onTogglePin = onTogglePin,
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FileGridCard(
  item: FileItem,
  isSelected: Boolean,
  isSelectionMode: Boolean,
  isPinned: Boolean,
  onClick: () -> Unit,
  onLongClick: () -> Unit,
  onOpenExternal: () -> Unit,
  onShare: () -> Unit,
  onCopy: () -> Unit,
  onMove: () -> Unit,
  onRename: () -> Unit,
  onDelete: () -> Unit,
  onInspect: () -> Unit,
  onTogglePin: () -> Unit,
) {
  var menuExpanded by remember { mutableStateOf(false) }

  Surface(
    color = if (isSelected) {
      MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
    } else {
      MaterialTheme.colorScheme.surface
    },
    shape = RoundedCornerShape(18.dp),
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(18.dp))
      .border(
        width = 1.dp,
        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        shape = RoundedCornerShape(18.dp),
      )
      .combinedClickable(
        onClick = onClick,
        onLongClick = onLongClick,
      ),
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
      ) {
        FileThumbnailBadge(item = item, size = 54.dp, cornerRadius = 14.dp)
        if (isSelectionMode) {
          Icon(
            imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
          )
        } else {
          Box {
            IconButton(
              onClick = { menuExpanded = true },
              modifier = Modifier.size(36.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = stringResource(R.string.cd_more_options),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
              )
            }
            FileActionsMenu(
              expanded = menuExpanded,
              item = item,
              isPinned = isPinned,
              onDismiss = { menuExpanded = false },
              onOpenExternal = onOpenExternal,
              onShare = onShare,
              onCopy = onCopy,
              onMove = onMove,
              onRename = onRename,
              onDelete = onDelete,
              onInspect = onInspect,
              onTogglePin = onTogglePin,
            )
          }
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = item.name,
          style = MaterialTheme.typography.titleSmall,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = if (item.isDirectory) {
            "${item.childCount} item${if (item.childCount == 1) "" else "s"}"
          } else {
            FileFormatters.formatFileSize(item.sizeBytes)
          },
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
private fun FileActionsMenu(
  expanded: Boolean,
  item: FileItem,
  isPinned: Boolean,
  onDismiss: () -> Unit,
  onOpenExternal: () -> Unit,
  onShare: () -> Unit,
  onCopy: () -> Unit,
  onMove: () -> Unit,
  onRename: () -> Unit,
  onDelete: () -> Unit,
  onInspect: () -> Unit,
  onTogglePin: () -> Unit,
) {
  DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
    if (!item.isDirectory) {
      DropdownMenuItem(
        text = { Text("Open With") },
        leadingIcon = { Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null) },
        onClick = { onDismiss(); onOpenExternal() },
      )
      DropdownMenuItem(
        text = { Text("Share") },
        leadingIcon = { Icon(Icons.Rounded.Share, contentDescription = null) },
        onClick = { onDismiss(); onShare() },
      )
    } else {
      DropdownMenuItem(
        text = { Text(if (isPinned) "Unpin from Home" else "Pin to Home") },
        leadingIcon = { Icon(Icons.Rounded.PushPin, contentDescription = null) },
        onClick = { onDismiss(); onTogglePin() },
      )
    }
    DropdownMenuItem(
      text = { Text("Copy") },
      leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null) },
      onClick = { onDismiss(); onCopy() },
    )
    DropdownMenuItem(
      text = { Text("Move") },
      leadingIcon = { Icon(Icons.AutoMirrored.Rounded.DriveFileMove, contentDescription = null) },
      onClick = { onDismiss(); onMove() },
    )
    DropdownMenuItem(
      text = { Text("Rename") },
      leadingIcon = { Icon(Icons.Rounded.DriveFileRenameOutline, contentDescription = null) },
      onClick = { onDismiss(); onRename() },
    )
    DropdownMenuItem(
      text = { Text("Properties") },
      leadingIcon = { Icon(Icons.Rounded.Info, contentDescription = null) },
      onClick = { onDismiss(); onInspect() },
    )
    HorizontalDivider()
    DropdownMenuItem(
      text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
      leadingIcon = {
        Icon(
          Icons.Rounded.DeleteOutline,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.error,
        )
      },
      onClick = { onDismiss(); onDelete() },
    )
  }
}

@Composable
private fun EmptyFilesView(
  isSearchActive: Boolean,
  searchQuery: String,
  showHidden: Boolean,
  browseMode: BrowseMode,
) {
  Box(
    modifier = Modifier
      .fillMaxSize()
      .padding(32.dp),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Box(
        modifier = Modifier
          .size(68.dp)
          .clip(RoundedCornerShape(20.dp))
          .background(MaterialTheme.colorScheme.surfaceContainer),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.FolderOff,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(34.dp),
        )
      }
      Text(
        text = when {
          isSearchActive && searchQuery.isBlank() -> "Type to search files"
          isSearchActive -> "No matches for \"$searchQuery\""
          browseMode is BrowseMode.Category -> "No ${browseMode.category.label.lowercase()} found"
          else -> "This folder is empty"
        },
        style = MaterialTheme.typography.titleLarge,
      )
      Text(
        text = if (!showHidden && !isSearchActive) {
          "No visible files here. Toggle Hidden if you're looking for dotfiles."
        } else {
          "Priyansh File Manager only displays real files present on your device storage."
        },
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

private typealias File = java.io.File
