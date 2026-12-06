package com.example.data

import android.webkit.MimeTypeMap
import com.example.model.FileCategory
import com.example.model.FileItem
import com.example.model.SortOption
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object FileFormatters {

  private val imageExtensions = setOf("jpg", "jpeg", "png", "webp", "gif", "bmp", "heic", "heif", "svg", "raw", "dng")
  private val videoExtensions = setOf("mp4", "mkv", "mov", "avi", "webm", "flv", "3gp", "m4v", "ts")
  private val audioExtensions = setOf("mp3", "wav", "flac", "aac", "ogg", "m4a", "opus", "wma", "mid")
  private val documentExtensions = setOf(
    "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "md", "csv",
    "json", "xml", "html", "htm", "rtf", "odt", "ods", "odp", "epub", "log",
    "kt", "java", "py", "js", "ts", "c", "cpp", "h", "sh", "yaml", "yml", "toml", "ini", "conf",
  )
  private val archiveExtensions = setOf("zip", "rar", "7z", "tar", "gz", "bz2", "xz", "tgz", "iso")
  private val textPreviewExtensions = setOf(
    "txt", "md", "markdown", "json", "xml", "html", "htm", "css", "js", "ts",
    "kt", "kts", "java", "py", "c", "cpp", "h", "hpp", "sh", "bash", "zsh",
    "yaml", "yml", "toml", "ini", "conf", "cfg", "properties", "gradle", "csv",
    "tsv", "log", "sql", "env", "gitignore", "rtf",
  )

  fun formatFileSize(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val units = arrayOf("B", "KB", "MB", "GB", "TB")
    val digitGroups = (Math.log10(bytes.toDouble()) / Math.log10(1024.0)).toInt()
      .coerceIn(0, units.lastIndex)
    val value = bytes / Math.pow(1024.0, digitGroups.toDouble())
    val pattern = if (digitGroups == 0) "#,##0" else "#,##0.##"
    return "${DecimalFormat(pattern).format(value)} ${units[digitGroups]}"
  }

  fun formatTimestamp(millis: Long): String {
    if (millis <= 0L) return "Unknown date"
    val formatter = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault())
    return formatter.format(Date(millis))
  }

  fun formatShortDate(millis: Long): String {
    if (millis <= 0L) return "—"
    val formatter = SimpleDateFormat("dd MMM yy", Locale.getDefault())
    return formatter.format(Date(millis))
  }

  fun detectMimeType(extension: String, isDirectory: Boolean): String {
    if (isDirectory) return "inode/directory"
    val ext = extension.lowercase(Locale.ROOT)
    if (ext.isBlank()) return "application/octet-stream"
    return MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
      ?: when (ext) {
        "md", "markdown" -> "text/markdown"
        "json" -> "application/json"
        "kt", "kts", "java", "py", "log", "toml", "yaml", "yml", "ini", "conf" -> "text/plain"
        "apk" -> "application/vnd.android.package-archive"
        "7z" -> "application/x-7z-compressed"
        "rar" -> "application/vnd.rar"
        else -> "application/octet-stream"
      }
  }

  fun classifyFileCategory(extension: String, isDirectory: Boolean, fullPath: String): FileCategory {
    if (isDirectory) return FileCategory.ALL
    val ext = extension.lowercase(Locale.ROOT)
    return when {
      ext in imageExtensions -> FileCategory.IMAGES
      ext in videoExtensions -> FileCategory.VIDEOS
      ext in audioExtensions -> FileCategory.AUDIO
      ext in documentExtensions -> FileCategory.DOCUMENTS
      ext in archiveExtensions -> FileCategory.ARCHIVES
      ext == "apk" || ext == "xapk" || ext == "apks" -> FileCategory.APKS
      fullPath.contains("/Download/", ignoreCase = true) ||
        fullPath.contains("/Downloads/", ignoreCase = true) -> FileCategory.DOWNLOADS
      else -> FileCategory.ALL
    }
  }

  fun isImagePreviewable(extension: String): Boolean =
    extension.lowercase(Locale.ROOT) in imageExtensions

  fun isTextPreviewable(extension: String, name: String): Boolean {
    val ext = extension.lowercase(Locale.ROOT)
    if (ext in textPreviewExtensions) return true
    val lowerName = name.lowercase(Locale.ROOT)
    return lowerName == "readme" || lowerName == "license" || lowerName == "makefile" || lowerName.startsWith(".")
  }

  fun sortFileItems(items: List<FileItem>, sortOption: SortOption): List<FileItem> {
    val comparator = when (sortOption) {
      SortOption.NAME_ASC -> compareBy<FileItem> { !it.isDirectory }.thenBy(String.CASE_INSENSITIVE_ORDER) { it.name }
      SortOption.NAME_DESC -> compareBy<FileItem> { !it.isDirectory }.thenByDescending(String.CASE_INSENSITIVE_ORDER) { it.name }
      SortOption.DATE_NEWEST -> compareBy<FileItem> { !it.isDirectory }.thenByDescending { it.lastModifiedMillis }.thenBy(String.CASE_INSENSITIVE_ORDER) { it.name }
      SortOption.DATE_OLDEST -> compareBy<FileItem> { !it.isDirectory }.thenBy { it.lastModifiedMillis }.thenBy(String.CASE_INSENSITIVE_ORDER) { it.name }
      SortOption.SIZE_LARGEST -> compareBy<FileItem> { !it.isDirectory }.thenByDescending { if (it.isDirectory) it.childCount.toLong() else it.sizeBytes }.thenBy(String.CASE_INSENSITIVE_ORDER) { it.name }
      SortOption.SIZE_SMALLEST -> compareBy<FileItem> { !it.isDirectory }.thenBy { if (it.isDirectory) it.childCount.toLong() else it.sizeBytes }.thenBy(String.CASE_INSENSITIVE_ORDER) { it.name }
      SortOption.TYPE -> compareBy<FileItem> { !it.isDirectory }.thenBy(String.CASE_INSENSITIVE_ORDER) { it.extension }.thenBy(String.CASE_INSENSITIVE_ORDER) { it.name }
    }
    return items.sortedWith(comparator)
  }

  fun isValidFileName(name: String): Boolean {
    val trimmed = name.trim()
    if (trimmed.isEmpty() || trimmed == "." || trimmed == "..") return false
    return !trimmed.contains('/') && !trimmed.contains('\u0000')
  }
}
