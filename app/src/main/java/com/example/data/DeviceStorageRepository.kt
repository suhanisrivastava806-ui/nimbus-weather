package com.example.data

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.os.storage.StorageManager
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.model.FileCategory
import com.example.model.FileItem
import com.example.model.FilePreviewContent
import com.example.model.FolderStats
import com.example.model.SortOption
import com.example.model.StorageAccessState
import com.example.model.StorageSummary
import com.example.model.StorageVolumeInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

class DeviceStorageRepository(private val context: Context) {

  fun getStorageAccessState(): StorageAccessState {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      if (Environment.isExternalStorageManager()) {
        StorageAccessState.GRANTED
      } else {
        StorageAccessState.NEEDS_ALL_FILES_ACCESS
      }
    } else {
      val granted = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.READ_EXTERNAL_STORAGE,
      ) == PackageManager.PERMISSION_GRANTED
      if (granted) StorageAccessState.GRANTED else StorageAccessState.NEEDS_LEGACY_PERMISSION
    }
  }

  fun getPrimaryStoragePath(): String {
    return Environment.getExternalStorageDirectory().absolutePath
  }

  suspend fun getStorageVolumes(): List<StorageVolumeInfo> = withContext(Dispatchers.IO) {
    val volumes = mutableListOf<StorageVolumeInfo>()
    val seenPaths = mutableSetOf<String>()

    val primaryRoot = Environment.getExternalStorageDirectory()
    if (primaryRoot != null && primaryRoot.exists()) {
      val stats = readStatFs(primaryRoot)
      seenPaths.add(primaryRoot.absolutePath)
      volumes.add(
        StorageVolumeInfo(
          path = primaryRoot.absolutePath,
          label = "Internal Storage",
          totalBytes = stats.first,
          freeBytes = stats.second,
          isRemovable = false,
        ),
      )
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      val storageManager = context.getSystemService(Context.STORAGE_SERVICE) as? StorageManager
      storageManager?.storageVolumes?.forEach { volume ->
        val dir = volume.directory
        if (dir != null && dir.exists() && seenPaths.add(dir.absolutePath)) {
          val stats = readStatFs(dir)
          volumes.add(
            StorageVolumeInfo(
              path = dir.absolutePath,
              label = volume.getDescription(context) ?: if (volume.isRemovable) "SD Card / USB" else "Storage",
              totalBytes = stats.first,
              freeBytes = stats.second,
              isRemovable = volume.isRemovable,
            ),
          )
        }
      }
    } else {
      context.getExternalFilesDirs(null).filterNotNull().forEach { appDir ->
        val rootPath = appDir.absolutePath.substringBefore("/Android/data")
        val rootFile = File(rootPath)
        if (rootPath.isNotBlank() && rootFile.exists() && seenPaths.add(rootFile.absolutePath)) {
          val stats = readStatFs(rootFile)
          volumes.add(
            StorageVolumeInfo(
              path = rootFile.absolutePath,
              label = "External Storage",
              totalBytes = stats.first,
              freeBytes = stats.second,
              isRemovable = true,
            ),
          )
        }
      }
    }

    volumes
  }

  suspend fun listDirectory(
    path: String,
    showHidden: Boolean,
    sortOption: SortOption,
  ): List<FileItem> = withContext(Dispatchers.IO) {
    val dir = File(path)
    if (!dir.exists() || !dir.isDirectory) return@withContext emptyList()
    val rawFiles = dir.listFiles() ?: return@withContext emptyList()

    val mapped = rawFiles.mapNotNull { file ->
      if (!showHidden && file.isHidden) return@mapNotNull null
      file.toFileItem(showHidden)
    }
    FileFormatters.sortFileItems(mapped, sortOption)
  }

  suspend fun scanStorageSummary(showHidden: Boolean): StorageSummary = withContext(Dispatchers.IO) {
    val volumes = getStorageVolumes()
    val counts = mutableMapOf<FileCategory, Int>()
    val bytes = mutableMapOf<FileCategory, Long>()
    var fileTotal = 0
    var folderTotal = 0

    for (volume in volumes) {
      val root = File(volume.path)
      if (!root.exists() || !root.canRead()) continue

      val stack = ArrayDeque<File>()
      stack.add(root)

      while (stack.isNotEmpty()) {
        currentCoroutineContext().ensureActive()
        val current = stack.removeLast()
        val children = current.listFiles() ?: continue
        for (child in children) {
          if (!showHidden && child.isHidden) continue
          if (child.isDirectory) {
            folderTotal++
            if (shouldDescend(child)) {
              stack.add(child)
            }
          } else {
            fileTotal++
            val ext = child.extension.lowercase()
            val length = child.length().coerceAtLeast(0L)
            val cat = FileFormatters.classifyFileCategory(ext, false, child.absolutePath)
            if (cat != FileCategory.ALL) {
              counts[cat] = (counts[cat] ?: 0) + 1
              bytes[cat] = (bytes[cat] ?: 0L) + length
            }
            if (
              cat != FileCategory.DOWNLOADS &&
              (child.absolutePath.contains("/Download/", ignoreCase = true) ||
                child.absolutePath.contains("/Downloads/", ignoreCase = true))
            ) {
              counts[FileCategory.DOWNLOADS] = (counts[FileCategory.DOWNLOADS] ?: 0) + 1
              bytes[FileCategory.DOWNLOADS] = (bytes[FileCategory.DOWNLOADS] ?: 0L) + length
            }
          }
        }
      }
    }

    StorageSummary(
      volumes = volumes,
      categoryCounts = counts,
      categoryBytes = bytes,
      totalScannedFiles = fileTotal,
      totalScannedFolders = folderTotal,
      isScanning = false,
    )
  }

  suspend fun getFilesForCategory(
    category: FileCategory,
    showHidden: Boolean,
    sortOption: SortOption,
  ): List<FileItem> = withContext(Dispatchers.IO) {
    val volumes = getStorageVolumes()
    val results = mutableListOf<FileItem>()

    for (volume in volumes) {
      val root = File(volume.path)
      if (!root.exists() || !root.canRead()) continue

      val stack = ArrayDeque<File>()
      stack.add(root)
      while (stack.isNotEmpty()) {
        currentCoroutineContext().ensureActive()
        val current = stack.removeLast()
        val children = current.listFiles() ?: continue
        for (child in children) {
          if (!showHidden && child.isHidden) continue
          if (child.isDirectory) {
            if (shouldDescend(child)) {
              stack.add(child)
            }
          } else {
            val item = child.toFileItem(showHidden)
            val matches = when (category) {
              FileCategory.ALL -> true
              FileCategory.DOWNLOADS ->
                child.absolutePath.contains("/Download/", ignoreCase = true) ||
                  child.absolutePath.contains("/Downloads/", ignoreCase = true)
              else -> item.category == category
            }
            if (matches) {
              results.add(item)
            }
          }
        }
      }
    }

    FileFormatters.sortFileItems(results, sortOption)
  }

  suspend fun getRecentFiles(
    showHidden: Boolean,
    limit: Int = 120,
  ): List<FileItem> = withContext(Dispatchers.IO) {
    val volumes = getStorageVolumes()
    val allFiles = mutableListOf<File>()

    for (volume in volumes) {
      val root = File(volume.path)
      if (!root.exists() || !root.canRead()) continue

      val stack = ArrayDeque<File>()
      stack.add(root)
      while (stack.isNotEmpty()) {
        currentCoroutineContext().ensureActive()
        val current = stack.removeLast()
        val children = current.listFiles() ?: continue
        for (child in children) {
          if (!showHidden && child.isHidden) continue
          if (child.isDirectory) {
            if (shouldDescend(child)) {
              stack.add(child)
            }
          } else {
            allFiles.add(child)
          }
        }
      }
    }

    allFiles
      .sortedByDescending { it.lastModified() }
      .take(limit)
      .map { it.toFileItem(showHidden) }
  }

  suspend fun searchFiles(
    query: String,
    rootPath: String?,
    showHidden: Boolean,
    sortOption: SortOption,
  ): List<FileItem> = withContext(Dispatchers.IO) {
    val trimmed = query.trim()
    if (trimmed.isEmpty()) return@withContext emptyList()

    val roots = if (rootPath != null) {
      listOf(File(rootPath))
    } else {
      getStorageVolumes().map { File(it.path) }
    }

    val matches = mutableListOf<FileItem>()
    for (root in roots) {
      if (!root.exists() || !root.canRead()) continue
      val stack = ArrayDeque<File>()
      stack.add(root)
      while (stack.isNotEmpty() && matches.size < 500) {
        currentCoroutineContext().ensureActive()
        val current = stack.removeLast()
        val children = current.listFiles() ?: continue
        for (child in children) {
          if (!showHidden && child.isHidden) continue
          if (child.name.contains(trimmed, ignoreCase = true)) {
            matches.add(child.toFileItem(showHidden))
            if (matches.size >= 500) break
          }
          if (child.isDirectory && shouldDescend(child)) {
            stack.add(child)
          }
        }
      }
    }

    FileFormatters.sortFileItems(matches, sortOption)
  }

  suspend fun computeFolderStats(path: String): FolderStats = withContext(Dispatchers.IO) {
    val root = File(path)
    if (!root.exists() || !root.isDirectory) return@withContext FolderStats(0, 0, 0L)
    var files = 0
    var folders = 0
    var bytes = 0L
    val stack = ArrayDeque<File>()
    stack.add(root)
    while (stack.isNotEmpty()) {
      currentCoroutineContext().ensureActive()
      val dir = stack.removeLast()
      val children = dir.listFiles() ?: continue
      for (child in children) {
        if (child.isDirectory) {
          folders++
          stack.add(child)
        } else {
          files++
          bytes += child.length().coerceAtLeast(0L)
        }
      }
    }
    FolderStats(files, folders, bytes)
  }

  suspend fun readPreview(fileItem: FileItem): FilePreviewContent = withContext(Dispatchers.IO) {
    val file = File(fileItem.path)
    if (!file.exists() || !file.canRead()) {
      return@withContext FilePreviewContent(
        file = fileItem,
        errorMessage = "This file cannot be read on device storage.",
      )
    }

    if (FileFormatters.isImagePreviewable(fileItem.extension)) {
      return@withContext FilePreviewContent(
        file = fileItem,
        isImage = true,
      )
    }

    if (FileFormatters.isTextPreviewable(fileItem.extension, fileItem.name)) {
      val maxBytes = 256 * 1024
      return@withContext runCatching {
        val length = file.length()
        val bufferSize = length.coerceAtMost(maxBytes.toLong()).toInt()
        val bytes = ByteArray(bufferSize)
        FileInputStream(file).use { input ->
          var read = 0
          while (read < bufferSize) {
            val count = input.read(bytes, read, bufferSize - read)
            if (count <= 0) break
            read += count
          }
          val text = String(bytes, 0, read, Charsets.UTF_8)
          FilePreviewContent(
            file = fileItem,
            textContent = text,
            isTruncated = length > maxBytes,
          )
        }
      }.getOrElse { error ->
        FilePreviewContent(
          file = fileItem,
          errorMessage = error.localizedMessage ?: "Failed to read file preview.",
        )
      }
    }

    FilePreviewContent(file = fileItem)
  }

  suspend fun createFolder(parentPath: String, folderName: String): Result<File> = withContext(Dispatchers.IO) {
    runCatching {
      require(FileFormatters.isValidFileName(folderName)) { "Invalid folder name" }
      val target = File(parentPath, folderName.trim())
      require(!target.exists()) { "A file or folder named \"${folderName.trim()}\" already exists" }
      check(target.mkdirs()) { "Could not create folder here. Check storage permissions." }
      target
    }
  }

  suspend fun renameFile(sourcePath: String, newName: String): Result<File> = withContext(Dispatchers.IO) {
    runCatching {
      require(FileFormatters.isValidFileName(newName)) { "Invalid name" }
      val source = File(sourcePath)
      require(source.exists()) { "Original item no longer exists" }
      val target = File(source.parentFile, newName.trim())
      require(!target.exists()) { "An item named \"${newName.trim()}\" already exists" }
      check(source.renameTo(target)) { "Rename failed. Check permissions or destination." }
      target
    }
  }

  suspend fun deleteFiles(paths: List<String>): Result<Int> = withContext(Dispatchers.IO) {
    runCatching {
      var deletedCount = 0
      for (path in paths) {
        val target = File(path)
        if (target.exists() && target.deleteRecursively()) {
          deletedCount++
        }
      }
      check(deletedCount > 0 || paths.isEmpty()) { "Unable to delete selected item(s)." }
      deletedCount
    }
  }

  suspend fun copyOrMoveFiles(
    sourcePaths: List<String>,
    destinationDirPath: String,
    move: Boolean,
  ): Result<Int> = withContext(Dispatchers.IO) {
    runCatching {
      val destDir = File(destinationDirPath)
      require(destDir.exists() && destDir.isDirectory && destDir.canWrite()) {
        "Destination folder is not writable"
      }
      var processed = 0
      for (srcPath in sourcePaths) {
        val src = File(srcPath)
        if (!src.exists()) continue
        if (src.isDirectory && destDir.canonicalPath.startsWith(src.canonicalPath + File.separator)) {
          throw IllegalArgumentException("Cannot copy or move a folder into itself")
        }
        val target = resolveUniqueDestination(destDir, src.name)
        if (move && src.renameTo(target)) {
          processed++
        } else {
          copyRecursively(src, target)
          if (move) {
            src.deleteRecursively()
          }
          processed++
        }
      }
      processed
    }
  }

  fun buildOpenFileIntent(fileItem: FileItem): Intent? {
    val file = File(fileItem.path)
    if (!file.exists()) return null
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    return Intent(Intent.ACTION_VIEW).apply {
      setDataAndType(uri, fileItem.mimeType)
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
  }

  fun buildShareFileIntent(fileItem: FileItem): Intent? {
    val file = File(fileItem.path)
    if (!file.exists() || file.isDirectory) return null
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    return Intent(Intent.ACTION_SEND).apply {
      type = fileItem.mimeType
      putExtra(Intent.EXTRA_STREAM, uri)
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
  }

  private fun resolveUniqueDestination(destDir: File, originalName: String): File {
    val candidate = File(destDir, originalName)
    if (!candidate.exists()) return candidate
    val dotIndex = originalName.lastIndexOf('.')
    val base = if (dotIndex > 0) originalName.substring(0, dotIndex) else originalName
    val ext = if (dotIndex > 0) originalName.substring(dotIndex) else ""
    var counter = 1
    while (true) {
      val next = File(destDir, "$base ($counter)$ext")
      if (!next.exists()) return next
      counter++
    }
  }

  private fun copyRecursively(src: File, dst: File) {
    if (src.isDirectory) {
      if (!dst.exists() && !dst.mkdirs()) {
        throw IllegalStateException("Failed to create folder ${dst.name}")
      }
      src.listFiles()?.forEach { child ->
        copyRecursively(child, File(dst, child.name))
      }
    } else {
      FileInputStream(src).use { input ->
        FileOutputStream(dst).use { output ->
          input.copyTo(output, bufferSize = 32 * 1024)
        }
      }
    }
  }

  private fun shouldDescend(dir: File): Boolean {
    val name = dir.name
    if (name == "." || name == "..") return false
    // Avoid Android/data and Android/obb protected restricted paths on Android 11+
    val path = dir.absolutePath
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
      (path.endsWith("/Android/data") || path.endsWith("/Android/obb"))
    ) {
      return false
    }
    return true
  }

  private fun readStatFs(dir: File): Pair<Long, Long> {
    return runCatching {
      val stat = StatFs(dir.absolutePath)
      val total = stat.totalBytes
      val available = stat.availableBytes
      total to available
    }.getOrDefault(0L to 0L)
  }

  private fun File.toFileItem(showHidden: Boolean): FileItem {
    val ext = if (isDirectory) "" else extension.lowercase()
    val childrenCount = if (isDirectory) {
      listFiles()?.count { showHidden || !it.isHidden } ?: 0
    } else {
      0
    }
    return FileItem(
      name = name,
      path = absolutePath,
      isDirectory = isDirectory,
      sizeBytes = if (isDirectory) 0L else length().coerceAtLeast(0L),
      lastModifiedMillis = lastModified(),
      extension = ext,
      mimeType = FileFormatters.detectMimeType(ext, isDirectory),
      childCount = childrenCount,
      isHidden = isHidden || name.startsWith("."),
      category = FileFormatters.classifyFileCategory(ext, isDirectory, absolutePath),
      canRead = canRead(),
      canWrite = canWrite(),
    )
  }
}
