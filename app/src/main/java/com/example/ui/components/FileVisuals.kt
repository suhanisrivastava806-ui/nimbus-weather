package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.FileFormatters
import com.example.model.FileCategory
import com.example.model.FileItem
import com.example.ui.theme.CategoryApksColor
import com.example.ui.theme.CategoryArchivesColor
import com.example.ui.theme.CategoryAudioColor
import com.example.ui.theme.CategoryDocsColor
import com.example.ui.theme.CategoryDownloadsColor
import com.example.ui.theme.CategoryFolderColor
import com.example.ui.theme.CategoryImagesColor
import com.example.ui.theme.CategoryVideosColor
import java.io.File

fun categoryColor(category: FileCategory): Color = when (category) {
  FileCategory.IMAGES -> CategoryImagesColor
  FileCategory.VIDEOS -> CategoryVideosColor
  FileCategory.AUDIO -> CategoryAudioColor
  FileCategory.DOCUMENTS -> CategoryDocsColor
  FileCategory.ARCHIVES -> CategoryArchivesColor
  FileCategory.APKS -> CategoryApksColor
  FileCategory.DOWNLOADS -> CategoryDownloadsColor
  FileCategory.ALL -> CategoryFolderColor
}

fun categoryIcon(category: FileCategory): ImageVector = when (category) {
  FileCategory.IMAGES -> Icons.Rounded.Image
  FileCategory.VIDEOS -> Icons.Rounded.VideoFile
  FileCategory.AUDIO -> Icons.Rounded.AudioFile
  FileCategory.DOCUMENTS -> Icons.Rounded.Description
  FileCategory.ARCHIVES -> Icons.Rounded.FolderZip
  FileCategory.APKS -> Icons.Rounded.Android
  FileCategory.DOWNLOADS -> Icons.Rounded.Download
  FileCategory.ALL -> Icons.Rounded.Folder
}

fun fileItemVisuals(item: FileItem): Pair<ImageVector, Color> {
  if (item.isDirectory) {
    return Icons.Rounded.Folder to CategoryFolderColor
  }
  return when {
    item.extension == "pdf" -> Icons.Rounded.PictureAsPdf to Color(0xFFEF4444)
    item.extension in setOf("kt", "kts", "java", "py", "js", "ts", "json", "xml", "html", "css", "sh", "yaml", "yml") ->
      Icons.Rounded.Code to CategoryDocsColor
    item.category == FileCategory.IMAGES -> Icons.Rounded.Image to CategoryImagesColor
    item.category == FileCategory.VIDEOS -> Icons.Rounded.VideoFile to CategoryVideosColor
    item.category == FileCategory.AUDIO -> Icons.Rounded.AudioFile to CategoryAudioColor
    item.category == FileCategory.DOCUMENTS -> Icons.Rounded.Description to CategoryDocsColor
    item.category == FileCategory.ARCHIVES -> Icons.Rounded.FolderZip to CategoryArchivesColor
    item.category == FileCategory.APKS -> Icons.Rounded.Android to CategoryApksColor
    else -> Icons.AutoMirrored.Rounded.InsertDriveFile to Color(0xFF64748B)
  }
}

@Composable
fun FileThumbnailBadge(
  item: FileItem,
  size: Dp = 44.dp,
  cornerRadius: Dp = 12.dp,
) {
  val (icon, tint) = fileItemVisuals(item)
  val isPreviewableImage = !item.isDirectory && FileFormatters.isImagePreviewable(item.extension)

  if (isPreviewableImage) {
    val context = LocalContext.current
    AsyncImage(
      model = ImageRequest.Builder(context)
        .data(File(item.path))
        .crossfade(true)
        .size(160)
        .build(),
      contentDescription = item.name,
      contentScale = ContentScale.Crop,
      modifier = Modifier
        .size(size)
        .clip(RoundedCornerShape(cornerRadius))
        .background(tint.copy(alpha = 0.14f)),
    )
  } else {
    Box(
      modifier = Modifier
        .size(size)
        .clip(RoundedCornerShape(cornerRadius))
        .background(tint.copy(alpha = 0.14f)),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = stringResource(
          if (item.isDirectory) R.string.cd_folder_icon else R.string.cd_file_icon,
        ),
        tint = tint,
        modifier = Modifier.size(size * 0.56f),
      )
    }
  }
}
