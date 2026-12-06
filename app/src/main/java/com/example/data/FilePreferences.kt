package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.SortOption
import com.example.model.ViewMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.folioDataStore by preferencesDataStore(name = "folio_preferences")

data class UserPreferences(
  val showHiddenFiles: Boolean = false,
  val viewMode: ViewMode = ViewMode.LIST,
  val sortOption: SortOption = SortOption.NAME_ASC,
  val pinnedPaths: Set<String> = emptySet(),
)

class FilePreferences(private val context: Context) {

  private object Keys {
    val SHOW_HIDDEN = booleanPreferencesKey("show_hidden")
    val VIEW_MODE = stringPreferencesKey("view_mode")
    val SORT_OPTION = stringPreferencesKey("sort_option")
    val PINNED_PATHS = stringSetPreferencesKey("pinned_paths")
  }

  val preferencesFlow: Flow<UserPreferences> = context.folioDataStore.data.map { prefs ->
    UserPreferences(
      showHiddenFiles = prefs[Keys.SHOW_HIDDEN] ?: false,
      viewMode = prefs[Keys.VIEW_MODE]?.let { runCatching { ViewMode.valueOf(it) }.getOrNull() } ?: ViewMode.LIST,
      sortOption = prefs[Keys.SORT_OPTION]?.let { runCatching { SortOption.valueOf(it) }.getOrNull() } ?: SortOption.NAME_ASC,
      pinnedPaths = prefs[Keys.PINNED_PATHS] ?: emptySet(),
    )
  }

  suspend fun setShowHiddenFiles(show: Boolean) {
    context.folioDataStore.edit { it[Keys.SHOW_HIDDEN] = show }
  }

  suspend fun setViewMode(mode: ViewMode) {
    context.folioDataStore.edit { it[Keys.VIEW_MODE] = mode.name }
  }

  suspend fun setSortOption(option: SortOption) {
    context.folioDataStore.edit { it[Keys.SORT_OPTION] = option.name }
  }

  suspend fun togglePinnedPath(path: String) {
    context.folioDataStore.edit { prefs ->
      val current = prefs[Keys.PINNED_PATHS] ?: emptySet()
      prefs[Keys.PINNED_PATHS] = if (path in current) current - path else current + path
    }
  }
}
