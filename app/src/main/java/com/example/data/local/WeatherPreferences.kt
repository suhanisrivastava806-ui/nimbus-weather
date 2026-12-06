package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.DataSaverConfig
import com.example.model.PressureUnit
import com.example.model.TemperatureUnit
import com.example.model.WeatherUnits
import com.example.model.WindUnit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.weatherDataStore: DataStore<Preferences> by
  preferencesDataStore(name = "nimbus_preferences")

data class AppPreferencesState(
  val units: WeatherUnits = WeatherUnits(),
  val dataSaver: DataSaverConfig = DataSaverConfig(),
  val activeLocationKey: String? = null,
  val totalBytesSaved: Long = 0L,
  val totalNetworkBytes: Long = 0L,
)

class WeatherPreferences(private val context: Context) {

  private object Keys {
    val TEMPERATURE_UNIT = stringPreferencesKey("temperature_unit")
    val WIND_UNIT = stringPreferencesKey("wind_unit")
    val PRESSURE_UNIT = stringPreferencesKey("pressure_unit")
    val DATA_SAVER_ENABLED = booleanPreferencesKey("data_saver_enabled")
    val CACHE_TTL_MINUTES = intPreferencesKey("cache_ttl_minutes")
    val FETCH_HOURLY_LOW_DATA = booleanPreferencesKey("fetch_hourly_low_data")
    val ACTIVE_LOCATION_KEY = stringPreferencesKey("active_location_key")
    val TOTAL_BYTES_SAVED = longPreferencesKey("total_bytes_saved")
    val TOTAL_NETWORK_BYTES = longPreferencesKey("total_network_bytes")
  }

  val preferencesFlow: Flow<AppPreferencesState> =
    context.weatherDataStore.data.map { prefs ->
      val tempUnit =
        runCatching {
            TemperatureUnit.valueOf(
              prefs[Keys.TEMPERATURE_UNIT] ?: TemperatureUnit.CELSIUS.name
            )
          }
          .getOrDefault(TemperatureUnit.CELSIUS)
      val windUnit =
        runCatching { WindUnit.valueOf(prefs[Keys.WIND_UNIT] ?: WindUnit.KMH.name) }
          .getOrDefault(WindUnit.KMH)
      val pressureUnit =
        runCatching {
            PressureUnit.valueOf(prefs[Keys.PRESSURE_UNIT] ?: PressureUnit.HPA.name)
          }
          .getOrDefault(PressureUnit.HPA)

      val dataSaverEnabled = prefs[Keys.DATA_SAVER_ENABLED] ?: true
      val cacheTtl = prefs[Keys.CACHE_TTL_MINUTES] ?: 30
      val fetchHourly = prefs[Keys.FETCH_HOURLY_LOW_DATA] ?: false

      AppPreferencesState(
        units = WeatherUnits(tempUnit, windUnit, pressureUnit),
        dataSaver =
          DataSaverConfig(
            enabled = dataSaverEnabled,
            cacheTtlMinutes = cacheTtl,
            fetchHourlyForecast = fetchHourly,
          ),
        activeLocationKey = prefs[Keys.ACTIVE_LOCATION_KEY],
        totalBytesSaved = prefs[Keys.TOTAL_BYTES_SAVED] ?: 0L,
        totalNetworkBytes = prefs[Keys.TOTAL_NETWORK_BYTES] ?: 0L,
      )
    }

  suspend fun setTemperatureUnit(unit: TemperatureUnit) {
    context.weatherDataStore.edit { it[Keys.TEMPERATURE_UNIT] = unit.name }
  }

  suspend fun setWindUnit(unit: WindUnit) {
    context.weatherDataStore.edit { it[Keys.WIND_UNIT] = unit.name }
  }

  suspend fun setPressureUnit(unit: PressureUnit) {
    context.weatherDataStore.edit { it[Keys.PRESSURE_UNIT] = unit.name }
  }

  suspend fun setDataSaverEnabled(enabled: Boolean) {
    context.weatherDataStore.edit { prefs ->
      prefs[Keys.DATA_SAVER_ENABLED] = enabled
      if (enabled) {
        prefs[Keys.CACHE_TTL_MINUTES] = 30
        prefs[Keys.FETCH_HOURLY_LOW_DATA] = false
      } else {
        prefs[Keys.CACHE_TTL_MINUTES] = 10
        prefs[Keys.FETCH_HOURLY_LOW_DATA] = true
      }
    }
  }

  suspend fun setCacheTtlMinutes(minutes: Int) {
    context.weatherDataStore.edit { it[Keys.CACHE_TTL_MINUTES] = minutes }
  }

  suspend fun setFetchHourlyInLowData(fetchHourly: Boolean) {
    context.weatherDataStore.edit { it[Keys.FETCH_HOURLY_LOW_DATA] = fetchHourly }
  }

  suspend fun setActiveLocationKey(key: String) {
    context.weatherDataStore.edit { it[Keys.ACTIVE_LOCATION_KEY] = key }
  }

  suspend fun recordTransferMetrics(networkBytes: Int, estimatedBytesSaved: Int) {
    context.weatherDataStore.edit { prefs ->
      val currentNet = prefs[Keys.TOTAL_NETWORK_BYTES] ?: 0L
      val currentSaved = prefs[Keys.TOTAL_BYTES_SAVED] ?: 0L
      prefs[Keys.TOTAL_NETWORK_BYTES] = currentNet + networkBytes
      prefs[Keys.TOTAL_BYTES_SAVED] = currentSaved + estimatedBytesSaved
    }
  }
}
