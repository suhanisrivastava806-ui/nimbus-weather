package com.example.model

enum class FileCategory(val label: String) {
  ALL("All Files"),
  IMAGES("Images"),
  VIDEOS("Videos"),
  AUDIO("Audio"),
  DOCUMENTS("Documents"),
  ARCHIVES("Archives"),
  APKS("APKs"),
  DOWNLOADS("Downloads"),
}

enum class SortOption(val label: String) {
  NAME_ASC("Name (A–Z)"),
  NAME_DESC("Name (Z–A)"),
  DATE_NEWEST("Newest First"),
  DATE_OLDEST("Oldest First"),
  SIZE_LARGEST("Largest First"),
  SIZE_SMALLEST("Smallest First"),
  TYPE("File Type"),
}

enum class ViewMode {
  LIST,
  GRID,
}

enum class ClipboardOperation {
  COPY,
  MOVE,
}

enum class StorageAccessState {
  GRANTED,
  NEEDS_ALL_FILES_ACCESS,
  NEEDS_LEGACY_PERMISSION,
}

data class FileItem(
  val name: String,
  val path: String,
  val isDirectory: Boolean,
  val sizeBytes: Long,
  val lastModifiedMillis: Long,
  val extension: String,
  val mimeType: String,
  val childCount: Int,
  val isHidden: Boolean,
  val category: FileCategory,
  val canRead: Boolean,
  val canWrite: Boolean,
)

data class StorageVolumeInfo(
  val path: String,
  val label: String,
  val totalBytes: Long,
  val freeBytes: Long,
  val isRemovable: Boolean,
) {
  val usedBytes: Long get() = (totalBytes - freeBytes).coerceAtLeast(0L)
  val usedFraction: Float
    get() = if (totalBytes > 0L) (usedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
}

data class StorageSummary(
  val volumes: List<StorageVolumeInfo>,
  val categoryCounts: Map<FileCategory, Int>,
  val categoryBytes: Map<FileCategory, Long>,
  val totalScannedFiles: Int,
  val totalScannedFolders: Int,
  val isScanning: Boolean,
)

data class ClipboardState(
  val items: List<FileItem>,
  val operation: ClipboardOperation,
)

data class FilePreviewContent(
  val file: FileItem,
  val textContent: String? = null,
  val isTruncated: Boolean = false,
  val isImage: Boolean = false,
  val errorMessage: String? = null,
)

data class FolderStats(
  val fileCount: Int,
  val folderCount: Int,
  val totalSizeBytes: Long,
)

sealed interface BrowseMode {
  data object Home : BrowseMode
  data class Directory(val path: String) : BrowseMode
  data class Category(val category: FileCategory) : BrowseMode
  data object Recent : BrowseMode
}
