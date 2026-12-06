package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.SdStorage
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.FileFormatters
import com.example.model.FileCategory
import com.example.model.StorageAccessState
import com.example.model.StorageSummary
import com.example.model.StorageVolumeInfo
import com.example.ui.theme.CategoryFolderColor
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeDashboard(
  accessState: StorageAccessState,
  storageSummary: StorageSummary,
  primaryStoragePath: String,
  pinnedPaths: Set<String>,
  onRequestStorageAccess: () -> Unit,
  onOpenDirectory: (String) -> Unit,
  onOpenCategory: (FileCategory) -> Unit,
  onOpenRecent: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val existingQuickFolders = remember(primaryStoragePath, accessState) {
    if (primaryStoragePath.isBlank()) {
      emptyList()
    } else {
      listOf("Download", "DCIM", "Documents", "Pictures", "Music", "Movies")
        .map { File(primaryStoragePath, it) }
        .filter { it.exists() && it.isDirectory }
    }
  }

  val validPinnedFolders = remember(pinnedPaths) {
    pinnedPaths.map { File(it) }.filter { it.exists() && it.isDirectory }
  }

  BoxWithConstraints(modifier = modifier.fillMaxSize()) {
    val isWide = maxWidth >= 600.dp
    val categoryColumns = if (maxWidth >= 840.dp) 4 else if (isWide) 3 else 2

    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 960.dp)
        .align(Alignment.TopCenter),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
      verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
      if (accessState != StorageAccessState.GRANTED) {
        item {
          StoragePermissionCard(
            onRequestAccess = onRequestStorageAccess,
          )
        }
      }

      item {
        StorageOverviewSection(
          storageSummary = storageSummary,
          accessState = accessState,
          onOpenVolume = { volume -> onOpenDirectory(volume.path) },
        )
      }

      if (validPinnedFolders.isNotEmpty()) {
        item {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionTitle(title = "Pinned Folders", subtitle = "Your bookmarked directories")
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              validPinnedFolders.forEach { dir ->
                Surface(
                  color = MaterialTheme.colorScheme.surfaceContainer,
                  shape = RoundedCornerShape(14.dp),
                  modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onOpenDirectory(dir.absolutePath) },
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.PushPin,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.primary,
                      modifier = Modifier.size(16.dp),
                    )
                    Text(
                      text = dir.name,
                      style = MaterialTheme.typography.titleSmall,
                    )
                  }
                }
              }
            }
          }
        }
      }

      if (accessState == StorageAccessState.GRANTED && existingQuickFolders.isNotEmpty()) {
        item {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionTitle(title = "Device Folders", subtitle = "Direct directories on storage")
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              existingQuickFolders.forEach { folder ->
                Surface(
                  color = MaterialTheme.colorScheme.surface,
                  shape = RoundedCornerShape(14.dp),
                  tonalElevation = 1.dp,
                  modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .border(
                      width = 1.dp,
                      color = MaterialTheme.colorScheme.outlineVariant,
                      shape = RoundedCornerShape(14.dp),
                    )
                    .clickable { onOpenDirectory(folder.absolutePath) }
                    .testTag("quick_folder_${folder.name.lowercase()}"),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.Folder,
                      contentDescription = null,
                      tint = CategoryFolderColor,
                      modifier = Modifier.size(18.dp),
                    )
                    Text(
                      text = folder.name,
                      style = MaterialTheme.typography.titleSmall,
                    )
                  }
                }
              }
            }
          }
        }
      }

      item {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            SectionTitle(
              title = "File Categories",
              subtitle = if (storageSummary.isScanning) {
                "Scanning device storage…"
              } else if (accessState == StorageAccessState.GRANTED) {
                "${storageSummary.totalScannedFiles} files • ${storageSummary.totalScannedFolders} folders"
              } else {
                "Grant storage access to index your files"
              },
            )
            Surface(
              color = MaterialTheme.colorScheme.secondaryContainer,
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .clickable { onOpenRecent() }
                .testTag("recent_files_button"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.AccessTime,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onSecondaryContainer,
                  modifier = Modifier.size(16.dp),
                )
                Text(
                  text = "Recent",
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
              }
            }
          }

          val categories = listOf(
            FileCategory.IMAGES,
            FileCategory.VIDEOS,
            FileCategory.AUDIO,
            FileCategory.DOCUMENTS,
            FileCategory.ARCHIVES,
            FileCategory.APKS,
            FileCategory.DOWNLOADS,
            FileCategory.ALL,
          )

          val rows = categories.chunked(categoryColumns)
          Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            rows.forEach { rowCategories ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                rowCategories.forEach { category ->
                  val count = if (category == FileCategory.ALL) {
                    storageSummary.totalScannedFiles
                  } else {
                    storageSummary.categoryCounts[category] ?: 0
                  }
                  val bytes = storageSummary.categoryBytes[category] ?: 0L
                  CategoryCard(
                    category = category,
                    count = count,
                    bytes = bytes,
                    hasAccess = accessState == StorageAccessState.GRANTED,
                    onClick = { onOpenCategory(category) },
                    modifier = Modifier.weight(1f),
                  )
                }
                repeat(categoryColumns - rowCategories.size) {
                  Spacer(modifier = Modifier.weight(1f))
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun StoragePermissionCard(onRequestAccess: () -> Unit) {
  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    shape = RoundedCornerShape(22.dp),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(20.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Box(
          modifier = Modifier
            .size(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.LockOpen,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
          )
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Allow All Files Access",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
          )
          Text(
            text = "100% offline • No mobile data used",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
          )
        }
      }
      Text(
        text = "Priyansh File Manager shows your real device folders and files without any sample data. Grant file access so Android lets the app read your local storage.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onPrimaryContainer,
      )
      Button(
        onClick = onRequestAccess,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("grant_storage_access_button"),
      ) {
        Text("Grant File Access")
      }
    }
  }
}

@Composable
private fun StorageOverviewSection(
  storageSummary: StorageSummary,
  accessState: StorageAccessState,
  onOpenVolume: (StorageVolumeInfo) -> Unit,
) {
  val primary = storageSummary.volumes.firstOrNull()
  val gradientBrush = Brush.linearGradient(
    colors = listOf(
      MaterialTheme.colorScheme.surfaceContainer,
      MaterialTheme.colorScheme.surfaceContainerHigh,
    ),
  )

  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(24.dp))
        .background(gradientBrush)
        .border(
          width = 1.dp,
          color = MaterialTheme.colorScheme.outlineVariant,
          shape = RoundedCornerShape(24.dp),
        )
        .clickable(enabled = primary != null && accessState == StorageAccessState.GRANTED) {
          primary?.let(onOpenVolume)
        }
        .padding(20.dp)
        .testTag("primary_storage_card"),
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Box(
              modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.Smartphone,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp),
              )
            }
            Column {
              Text(
                text = primary?.label ?: "Device Storage",
                style = MaterialTheme.typography.titleLarge,
              )
              Text(
                text = primary?.path ?: "/storage/emulated/0",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = "Open storage",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        if (primary != null) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
          ) {
            Column {
              Text(
                text = FileFormatters.formatFileSize(primary.usedBytes),
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = "used of ${FileFormatters.formatFileSize(primary.totalBytes)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Surface(
              color = MaterialTheme.colorScheme.secondaryContainer,
              shape = RoundedCornerShape(10.dp),
            ) {
              Text(
                text = "${FileFormatters.formatFileSize(primary.freeBytes)} free",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              )
            }
          }

          SegmentedStorageBar(
            totalBytes = primary.totalBytes,
            usedBytes = primary.usedBytes,
            categoryBytes = storageSummary.categoryBytes,
          )
        }

        if (storageSummary.isScanning) {
          LinearProgressIndicator(
            modifier = Modifier
              .fillMaxWidth()
              .height(3.dp)
              .clip(CircleShape),
          )
        }
      }
    }

    // Additional removable volumes (SD Card / USB OTG) if present
    storageSummary.volumes.drop(1).forEach { volume ->
      Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(18.dp))
          .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
          .clickable { onOpenVolume(volume) },
      ) {
        Row(
          modifier = Modifier.padding(16.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          Icon(
            imageVector = if (volume.isRemovable) Icons.Rounded.SdStorage else Icons.Rounded.Storage,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.secondary,
          )
          Column(modifier = Modifier.weight(1f)) {
            Text(text = volume.label, style = MaterialTheme.typography.titleMedium)
            Text(
              text = "${FileFormatters.formatFileSize(volume.usedBytes)} / ${FileFormatters.formatFileSize(volume.totalBytes)} • ${FileFormatters.formatFileSize(volume.freeBytes)} free",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}

@Composable
private fun SegmentedStorageBar(
  totalBytes: Long,
  usedBytes: Long,
  categoryBytes: Map<FileCategory, Long>,
) {
  val trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)
  val otherUsedColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
  val segments = remember(totalBytes, usedBytes, categoryBytes) {
    if (totalBytes <= 0L) return@remember emptyList<Pair<Float, Color>>()
    val ordered = listOf(
      FileCategory.IMAGES,
      FileCategory.VIDEOS,
      FileCategory.AUDIO,
      FileCategory.DOCUMENTS,
      FileCategory.ARCHIVES,
      FileCategory.APKS,
    )
    val result = mutableListOf<Pair<Float, Color>>()
    var categorizedSum = 0L
    ordered.forEach { cat ->
      val b = categoryBytes[cat] ?: 0L
      if (b > 0L) {
        categorizedSum += b
        result.add((b.toFloat() / totalBytes.toFloat()) to categoryColor(cat))
      }
    }
    val remainingUsed = (usedBytes - categorizedSum).coerceAtLeast(0L)
    if (remainingUsed > 0L) {
      result.add((remainingUsed.toFloat() / totalBytes.toFloat()) to otherUsedColor)
    }
    result
  }

  Canvas(
    modifier = Modifier
      .fillMaxWidth()
      .height(10.dp)
      .clip(CircleShape),
  ) {
    drawRoundRect(
      color = trackColor,
      size = size,
      cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
    )
    var xOffset = 0f
    segments.forEach { (fraction, color) ->
      val segmentWidth = (size.width * fraction).coerceAtLeast(if (fraction > 0.005f) 4f else 0f)
      if (segmentWidth > 0f && xOffset < size.width) {
        val clampedWidth = segmentWidth.coerceAtMost(size.width - xOffset)
        drawRect(
          color = color,
          topLeft = Offset(xOffset, 0f),
          size = Size(clampedWidth, size.height),
        )
        xOffset += clampedWidth
      }
    }
  }
}

@Composable
private fun CategoryCard(
  category: FileCategory,
  count: Int,
  bytes: Long,
  hasAccess: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val accent = categoryColor(category)
  val icon = if (category == FileCategory.ALL) Icons.Rounded.FolderOpen else categoryIcon(category)
  Surface(
    color = MaterialTheme.colorScheme.surface,
    shape = RoundedCornerShape(18.dp),
    modifier = modifier
      .clip(RoundedCornerShape(18.dp))
      .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
      .clickable(onClick = onClick)
      .testTag("category_card_${category.name.lowercase()}"),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier = Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(accent.copy(alpha = 0.14f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(22.dp),
          )
        }
        if (hasAccess) {
          Text(
            text = count.toString(),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
      }
      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = category.label,
          style = MaterialTheme.typography.titleMedium,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = when {
            !hasAccess -> "Permission needed"
            category == FileCategory.ALL -> "Browse root folders"
            else -> FileFormatters.formatFileSize(bytes)
          },
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
private fun SectionTitle(title: String, subtitle: String) {
  Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
    Text(
      text = title,
      style = MaterialTheme.typography.titleLarge,
    )
    Text(
      text = subtitle,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}
