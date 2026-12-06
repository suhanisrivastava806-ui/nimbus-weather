package com.example

import com.example.data.FileFormatters
import com.example.model.FileCategory
import com.example.model.FileItem
import com.example.model.SortOption
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FileFormattersTest {

  @Test
  fun formatFileSize_formatsBytesKbMbGbAccurately() {
    assertEquals("0 B", FileFormatters.formatFileSize(0L))
    assertEquals("512 B", FileFormatters.formatFileSize(512L))
    assertEquals("1 KB", FileFormatters.formatFileSize(1024L))
    assertEquals("1.5 MB", FileFormatters.formatFileSize(1572864L))
  }

  @Test
  fun classifyFileCategory_mapsCommonExtensions() {
    assertEquals(
      FileCategory.IMAGES,
      FileFormatters.classifyFileCategory("jpg", false, "/storage/emulated/0/DCIM/photo.jpg"),
    )
    assertEquals(
      FileCategory.VIDEOS,
      FileFormatters.classifyFileCategory("mp4", false, "/storage/emulated/0/Movies/clip.mp4"),
    )
    assertEquals(
      FileCategory.AUDIO,
      FileFormatters.classifyFileCategory("mp3", false, "/storage/emulated/0/Music/song.mp3"),
    )
    assertEquals(
      FileCategory.DOCUMENTS,
      FileFormatters.classifyFileCategory("pdf", false, "/storage/emulated/0/Documents/bill.pdf"),
    )
    assertEquals(
      FileCategory.ARCHIVES,
      FileFormatters.classifyFileCategory("zip", false, "/storage/emulated/0/Download/bundle.zip"),
    )
    assertEquals(
      FileCategory.APKS,
      FileFormatters.classifyFileCategory("apk", false, "/storage/emulated/0/Download/app.apk"),
    )
  }

  @Test
  fun sortFileItems_placesDirectoriesBeforeFiles() {
    val items = listOf(
      sampleItem("zeta.txt", isDir = false, size = 100L),
      sampleItem("Alpha", isDir = true, size = 0L),
      sampleItem("beta.jpg", isDir = false, size = 500L),
      sampleItem("Docs", isDir = true, size = 0L),
    )

    val sortedByName = FileFormatters.sortFileItems(items, SortOption.NAME_ASC)
    assertEquals(listOf("Alpha", "Docs", "beta.jpg", "zeta.txt"), sortedByName.map { it.name })

    val sortedBySize = FileFormatters.sortFileItems(items, SortOption.SIZE_LARGEST)
    assertTrue(sortedBySize[0].isDirectory && sortedBySize[1].isDirectory)
    assertEquals("beta.jpg", sortedBySize[2].name)
  }

  @Test
  fun isValidFileName_rejectsInvalidCharacters() {
    assertTrue(FileFormatters.isValidFileName("Invoices 2026"))
    assertFalse(FileFormatters.isValidFileName(""))
    assertFalse(FileFormatters.isValidFileName("   "))
    assertFalse(FileFormatters.isValidFileName("."))
    assertFalse(FileFormatters.isValidFileName(".."))
    assertFalse(FileFormatters.isValidFileName("foo/bar"))
  }

  private fun sampleItem(name: String, isDir: Boolean, size: Long): FileItem = FileItem(
    name = name,
    path = "/storage/emulated/0/$name",
    isDirectory = isDir,
    sizeBytes = size,
    lastModifiedMillis = 1_700_000_000_000L,
    extension = if (isDir) "" else name.substringAfterLast('.', ""),
    mimeType = "application/octet-stream",
    childCount = 0,
    isHidden = name.startsWith("."),
    category = FileCategory.ALL,
    canRead = true,
    canWrite = true,
  )
}
