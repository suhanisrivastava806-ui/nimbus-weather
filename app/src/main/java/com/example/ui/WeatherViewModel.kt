package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.WeatherRepository
import com.example.data.local.AppPreferencesState
import com.example.data.local.SavedCityEntity
import com.example.data.local.WeatherDatabase
import com.example.data.local.WeatherPreferences
import com.example.data.location.LocationProvider
import com.example.model.DailyForecast
import com.example.model.PressureUnit
import com.example.model.TemperatureUnit
import com.example.model.WeatherLocation
import com.example.model.WeatherReport
import com.example.model.WindUnit
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface WeatherContentState {
  data object Loading : WeatherContentState

  data class Ready(val report: WeatherReport) : WeatherContentState

  data class Error(val message: String) : WeatherContentState
}

data class WeatherUiState(
  val contentState: WeatherContentState = WeatherContentState.Loading,
  val isRefreshing: Boolean = false,
  val isDetectingLocation: Boolean = false,
  val hasLocationPermission: Boolean = false,
  val showLocationBanner: Boolean = false,
  val searchQuery: String = "",
  val searchResults: List<WeatherLocation> = emptyList(),
  val isSearching: Boolean = false,
  val searchError: String? = null,
  val selectedForecastDay: DailyForecast? = null,
)

class WeatherViewModel(application: Application) : AndroidViewModel(application) {

  private val database = WeatherDatabase.getInstance(application)
  private val preferences = WeatherPreferences(application)
  private val locationProvider = LocationProvider(application)
  private val repository = WeatherRepository(database.weatherDao(), preferences)

  val appPreferences: StateFlow<AppPreferencesState> =
    preferences.preferencesFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = AppPreferencesState(),
    )

  val savedCities: StateFlow<List<SavedCityEntity>> =
    repository
      .observeSavedCities()
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
      )

  private val _uiState = MutableStateFlow(WeatherUiState())
  val uiState: StateFlow<WeatherUiState> = _uiState.asStateFlow()

  private var currentLocation: WeatherLocation? = null
  private var searchJob: Job? = null

  init {
    initializeWeather()
  }

  private fun initializeWeather() {
    viewModelScope.launch {
      val hasPermission = locationProvider.hasCoarseLocationPermission()
      val prefs = preferences.preferencesFlow.first()
      _uiState.update {
        it.copy(
          hasLocationPermission = hasPermission,
          showLocationBanner = !hasPermission,
        )
      }

      val lastCachedLoc = repository.getLastKnownLocationFromDb(prefs.activeLocationKey)
      if (lastCachedLoc != null) {
        currentLocation = lastCachedLoc
        loadForLocation(lastCachedLoc, forceRefresh = false)
      } else if (hasPermission) {
        detectAndLoadCurrentLocation()
      } else {
        val fallback = WeatherRepository.DEFAULT_FALLBACK_LOCATION
        currentLocation = fallback
        loadForLocation(fallback, forceRefresh = false)
      }
    }
  }

  fun onLocationPermissionResult(granted: Boolean) {
    _uiState.update {
      it.copy(hasLocationPermission = granted, showLocationBanner = !granted)
    }
    if (granted) {
      detectAndLoadCurrentLocation()
    }
  }

  fun dismissLocationBanner() {
    _uiState.update { it.copy(showLocationBanner = false) }
  }

  fun detectAndLoadCurrentLocation() {
    viewModelScope.launch {
      _uiState.update { it.copy(isDetectingLocation = true) }
      val detected = locationProvider.getCurrentWeatherLocation()
      _uiState.update { it.copy(isDetectingLocation = false) }
      if (detected != null) {
        currentLocation = detected
        loadForLocation(detected, forceRefresh = false)
      } else if (currentLocation == null) {
        val fallback = WeatherRepository.DEFAULT_FALLBACK_LOCATION
        currentLocation = fallback
        loadForLocation(fallback, forceRefresh = false)
      }
    }
  }

  fun refreshWeather(force: Boolean = true) {
    val target = currentLocation ?: WeatherRepository.DEFAULT_FALLBACK_LOCATION
    viewModelScope.launch { loadForLocation(target, forceRefresh = force) }
  }

  fun selectLocation(location: WeatherLocation) {
    currentLocation = location
    _uiState.update { it.copy(searchQuery = "", searchResults = emptyList(), searchError = null) }
    viewModelScope.launch { loadForLocation(location, forceRefresh = false) }
  }

  fun selectSavedCity(city: SavedCityEntity) {
    selectLocation(
      WeatherLocation(
        id = city.locationKey,
        name = city.cityName,
        region = city.region,
        country = city.country,
        latitude = city.latitude,
        longitude = city.longitude,
        isCurrentLocation = city.isCurrentLocation,
      )
    )
  }

  fun removeSavedCity(locationKey: String) {
    viewModelScope.launch { repository.removeSavedCity(locationKey) }
  }

  fun onSearchQueryChanged(query: String) {
    _uiState.update { it.copy(searchQuery = query, searchError = null) }
    searchJob?.cancel()
    if (query.trim().length < 2) {
      _uiState.update { it.copy(searchResults = emptyList(), isSearching = false) }
      return
    }
    searchJob =
      viewModelScope.launch {
        delay(320L)
        _uiState.update { it.copy(isSearching = true) }
        repository
          .searchCities(query)
          .onSuccess { results ->
            _uiState.update {
              it.copy(searchResults = results, isSearching = false, searchError = null)
            }
          }
          .onFailure {
            _uiState.update {
              it.copy(
                isSearching = false,
                searchError = "Could not search cities. Check connection.",
              )
            }
          }
      }
  }

  fun selectForecastDay(day: DailyForecast?) {
    _uiState.update { it.copy(selectedForecastDay = day) }
  }

  fun setTemperatureUnit(unit: TemperatureUnit) {
    viewModelScope.launch { preferences.setTemperatureUnit(unit) }
  }

  fun setWindUnit(unit: WindUnit) {
    viewModelScope.launch { preferences.setWindUnit(unit) }
  }

  fun setPressureUnit(unit: PressureUnit) {
    viewModelScope.launch { preferences.setPressureUnit(unit) }
  }

  fun setDataSaverEnabled(enabled: Boolean) {
    viewModelScope.launch {
      preferences.setDataSaverEnabled(enabled)
      currentLocation?.let { loc ->
        if (!enabled) {
          loadForLocation(loc, forceRefresh = false)
        }
      }
    }
  }

  fun setCacheTtlMinutes(minutes: Int) {
    viewModelScope.launch { preferences.setCacheTtlMinutes(minutes) }
  }

  fun setFetchHourlyInLowData(fetchHourly: Boolean) {
    viewModelScope.launch {
      preferences.setFetchHourlyInLowData(fetchHourly)
      if (fetchHourly) {
        currentLocation?.let { loc -> loadForLocation(loc, forceRefresh = true) }
      }
    }
  }

  fun clearWeatherCache() {
    viewModelScope.launch {
      repository.clearCache()
      refreshWeather(force = true)
    }
  }

  private suspend fun loadForLocation(location: WeatherLocation, forceRefresh: Boolean) {
    val existingReady = _uiState.value.contentState is WeatherContentState.Ready
    _uiState.update {
      if (existingReady) it.copy(isRefreshing = true)
      else it.copy(contentState = WeatherContentState.Loading, isRefreshing = true)
    }

    val config = preferences.preferencesFlow.first().dataSaver
    repository
      .loadWeather(location = location, dataSaver = config, forceRefresh = forceRefresh)
      .onSuccess { report ->
        _uiState.update {
          it.copy(
            contentState = WeatherContentState.Ready(report),
            isRefreshing = false,
          )
        }
      }
      .onFailure { err ->
        _uiState.update {
          it.copy(
            contentState =
              if (it.contentState is WeatherContentState.Ready) it.contentState
              else
                WeatherContentState.Error(
                  err.localizedMessage ?: "Unable to fetch live weather. Check network."
                ),
            isRefreshing = false,
          )
        }
      }
  }
}
