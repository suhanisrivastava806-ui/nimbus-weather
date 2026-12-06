package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.FileFormatters
import com.example.model.FileItem
import com.example.model.FilePreviewContent
import com.example.model.FolderStats
import com.example.ui.theme.JetBrainsMonoFamily
import java.io.File

@Composable
fun CreateFolderDialog(
  onDismiss: () -> Unit,
  onCreate: (String) -> Unit,
) {
  var folderName by remember { mutableStateOf("") }
  val isValid = FileFormatters.isValidFileName(folderName)

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("New Folder", style = MaterialTheme.typography.titleLarge) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          "Create a real folder directly inside the current directory.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
          value = folderName,
          onValueChange = { folderName = it },
          label = { Text("Folder name") },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("new_folder_input"),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = { onCreate(folderName.trim()) },
        enabled = isValid,
        modifier = Modifier.testTag("confirm_create_folder_button"),
      ) {
        Text("Create")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Cancel")
      }
    },
  )
}

@Composable
fun RenameFileDialog(
  item: FileItem,
  onDismiss: () -> Unit,
  onRename: (String) -> Unit,
) {
  var newName by remember(item.path) { mutableStateOf(item.name) }
  val isValid = FileFormatters.isValidFileName(newName) && newName.trim() != item.name

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Rename", style = MaterialTheme.typography.titleLarge) },
    text = {
      OutlinedTextField(
        value = newName,
        onValueChange = { newName = it },
        label = { Text(if (item.isDirectory) "Folder name" else "File name") },
        singleLine = true,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("rename_input"),
      )
    },
    confirmButton = {
      Button(
        onClick = { onRename(newName.trim()) },
        enabled = isValid,
        modifier = Modifier.testTag("confirm_rename_button"),
      ) {
        Text("Rename")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Cancel")
      }
    },
  )
}

@Composable
fun DeleteConfirmDialog(
  items: List<FileItem>,
  onDismiss: () -> Unit,
  onConfirmDelete: () -> Unit,
) {
  val label = if (items.size == 1) {
    "\"${items.first().name}\""
  } else {
    "${items.size} selected items"
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    icon = {
      Icon(
        imageVector = Icons.Rounded.DeleteOutline,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.error,
      )
    },
    title = { Text("Delete Permanently?") },
    text = {
      Text(
        "This will permanently remove $label from your device storage. This action cannot be undone.",
        style = MaterialTheme.typography.bodyMedium,
      )
    },
    confirmButton = {
      Button(
        onClick = onConfirmDelete,
        colors = ButtonDefaults.buttonColors(
          containerColor = MaterialTheme.colorScheme.error,
          contentColor = MaterialTheme.colorScheme.onError,
        ),
        modifier = Modifier.testTag("confirm_delete_button"),
      ) {
        Text("Delete")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Cancel")
      }
    },
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilePropertiesSheet(
  item: FileItem,
  folderStats: FolderStats?,
  isLoadingStats: Boolean,
  onDismiss: () -> Unit,
  onOpenExternal: (FileItem) -> Unit,
  onShare: (FileItem) -> Unit,
) {
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 24.dp)
        .padding(bottom = 28.dp)
        .navigationBarsPadding(),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        FileThumbnailBadge(item = item, size = 52.dp, cornerRadius = 14.dp)
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = item.name,
            style = MaterialTheme.typography.titleLarge,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = if (item.isDirectory) "Directory" else item.mimeType,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

      PropertyRow(label = "Full Path", value = item.path, monospace = true)
      if (item.isDirectory) {
        if (isLoadingStats) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
            Text(
              "Calculating folder contents…",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        } else if (folderStats != null) {
          PropertyRow(
            label = "Contents",
            value = "${folderStats.fileCount} files, ${folderStats.folderCount} folders",
          )
          PropertyRow(
            label = "Total Size",
            value = "${FileFormatters.formatFileSize(folderStats.totalSizeBytes)} (${folderStats.totalSizeBytes} bytes)",
            monospace = true,
          )
        }
      } else {
        PropertyRow(
          label = "Size",
          value = "${FileFormatters.formatFileSize(item.sizeBytes)} (${item.sizeBytes} bytes)",
          monospace = true,
        )
      }
      PropertyRow(
        label = "Modified",
        value = FileFormatters.formatTimestamp(item.lastModifiedMillis),
        monospace = true,
      )
      PropertyRow(
        label = "Permissions",
        value = buildString {
          append(if (item.canRead) "Readable" else "Not readable")
          append(" • ")
          append(if (item.canWrite) "Writable" else "Read-only")
          if (item.isHidden) append(" • Hidden")
        },
      )

      if (!item.isDirectory) {
        Spacer(modifier = Modifier.height(4.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          FilledTonalButton(
            onClick = { onShare(item) },
            modifier = Modifier
              .weight(1f)
              .testTag("sheet_share_button"),
          ) {
            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Share")
          }
          Button(
            onClick = { onOpenExternal(item) },
            modifier = Modifier
              .weight(1f)
              .testTag("sheet_open_external_button"),
          ) {
            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Open With")
          }
        }
      }
    }
  }
}

@Composable
private fun PropertyRow(
  label: String,
  value: String,
  monospace: Boolean = false,
) {
  Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
      text = value,
      style = if (monospace) {
        MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily)
      } else {
        MaterialTheme.typography.bodyMedium
      },
      color = MaterialTheme.colorScheme.onSurface,
    )
  }
}

@Composable
fun FilePreviewDialog(
  preview: FilePreviewContent,
  onDismiss: () -> Unit,
  onOpenExternal: (FileItem) -> Unit,
  onShare: (FileItem) -> Unit,
  onInspect: (FileItem) -> Unit,
) {
  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier = Modifier.fillMaxSize(),
      color = MaterialTheme.colorScheme.background,
    ) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .statusBarsPadding()
          .navigationBarsPadding(),
      ) {
        // Header bar
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          IconButton(
            onClick = onDismiss,
            modifier = Modifier.testTag("close_preview_button"),
          ) {
            Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cd_close))
          }
          Column(modifier = Modifier.weight(1f).padding(horizontal = 8.dp)) {
            Text(
              text = preview.file.name,
              style = MaterialTheme.typography.titleMedium,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = "${FileFormatters.formatFileSize(preview.file.sizeBytes)} • ${preview.file.mimeType}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          IconButton(onClick = { onInspect(preview.file) }) {
            Icon(Icons.Rounded.Info, contentDescription = stringResource(R.string.cd_file_info))
          }
          IconButton(onClick = { onShare(preview.file) }) {
            Icon(Icons.Rounded.Share, contentDescription = stringResource(R.string.cd_share_file))
          }
          IconButton(onClick = { onOpenExternal(preview.file) }) {
            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = stringResource(R.string.cd_open_external))
          }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        // Content area
        Box(
          modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .padding(16.dp),
          contentAlignment = Alignment.Center,
        ) {
          when {
            preview.errorMessage != null -> {
              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Text(
                  text = preview.errorMessage,
                  style = MaterialTheme.typography.bodyLarge,
                  color = MaterialTheme.colorScheme.error,
                )
                Button(onClick = { onOpenExternal(preview.file) }) {
                  Text("Open With Another App")
                }
              }
            }
            preview.isImage -> {
              val context = LocalContext.current
              AsyncImage(
                model = ImageRequest.Builder(context)
                  .data(File(preview.file.path))
                  .crossfade(true)
                  .build(),
                contentDescription = preview.file.name,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                  .fillMaxSize()
                  .clip(RoundedCornerShape(16.dp))
                  .background(MaterialTheme.colorScheme.surface),
              )
            }
            preview.textContent != null -> {
              Column(modifier = Modifier.fillMaxSize()) {
                if (preview.isTruncated) {
                  Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(bottom = 10.dp),
                  ) {
                    Text(
                      text = "Showing first 256 KB offline. Open in an external editor to view the full file.",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onPrimaryContainer,
                      modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                  }
                }
                Surface(
                  color = MaterialTheme.colorScheme.surface,
                  shape = RoundedCornerShape(16.dp),
                  modifier = Modifier.fillMaxSize(),
                ) {
                  Box(
                    modifier = Modifier
                      .fillMaxSize()
                      .verticalScroll(rememberScrollState())
                      .horizontalScroll(rememberScrollState())
                      .padding(16.dp),
                  ) {
                    Text(
                      text = preview.textContent.ifEmpty { "(Empty file — 0 bytes)" },
                      style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Normal,
                      ),
                      color = MaterialTheme.colorScheme.onSurface,
                    )
                  }
                }
              }
            }
            else -> {
              Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Column(
                  modifier = Modifier.padding(28.dp),
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                  FileThumbnailBadge(item = preview.file, size = 76.dp, cornerRadius = 20.dp)
                  Text(
                    text = preview.file.name,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = "${FileFormatters.formatFileSize(preview.file.sizeBytes)} • Modified ${FileFormatters.formatTimestamp(preview.file.lastModifiedMillis)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(top = 6.dp),
                  ) {
                    FilledTonalButton(onClick = { onShare(preview.file) }) {
                      Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                      Spacer(modifier = Modifier.width(8.dp))
                      Text("Share")
                    }
                    Button(onClick = { onOpenExternal(preview.file) }) {
                      Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                      Spacer(modifier = Modifier.width(8.dp))
                      Text("Open With")
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}
