package com.example.ui

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DataSaverOn
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.AppPreferencesState
import com.example.model.AtmosphereMood
import com.example.model.WeatherFormatter
import com.example.model.WeatherReport
import com.example.model.WeatherUnits
import com.example.ui.components.AtmosphericBackdrop
import com.example.ui.components.CitySearchSheet
import com.example.ui.components.DataSaverSettingsSheet
import com.example.ui.components.DayDetailSheet
import com.example.ui.components.FourteenDayForecastCard
import com.example.ui.components.HourlyForecastSection
import com.example.ui.components.TelemetryBentoGrid
import com.example.ui.components.WeatherGlyph
import com.example.ui.theme.DataSaverEmerald
import com.example.ui.theme.SkyHorizon
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun WeatherScreen(viewModel: WeatherViewModel) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val prefs by viewModel.appPreferences.collectAsStateWithLifecycle()
  val savedCities by viewModel.savedCities.collectAsStateWithLifecycle()

  var showCitySheet by remember { mutableStateOf(false) }
  var showSettingsSheet by remember { mutableStateOf(false) }

  val locationPermissionLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
      viewModel.onLocationPermissionResult(granted)
    }

  val mood =
    when (val state = uiState.contentState) {
      is WeatherContentState.Ready ->
        WeatherFormatter.moodFor(
          state.report.current.weatherCode,
          state.report.current.isDay,
        )
      else -> AtmosphereMood.CLEAR_NIGHT
    }

  AtmosphericBackdrop(mood = mood) {
    Scaffold(
      containerColor = Color.Transparent,
      contentWindowInsets = WindowInsets.safeDrawing,
      topBar = {
        WeatherTopBar(
          report = (uiState.contentState as? WeatherContentState.Ready)?.report,
          prefs = prefs,
          isRefreshing = uiState.isRefreshing || uiState.isDetectingLocation,
          onOpenCitySearch = { showCitySheet = true },
          onOpenSettings = { showSettingsSheet = true },
          onUseGps = {
            if (uiState.hasLocationPermission) {
              viewModel.detectAndLoadCurrentLocation()
            } else {
              locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
            }
          },
          onRefresh = { viewModel.refreshWeather(force = true) },
        )
      },
    ) { innerPadding ->
      Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
        when (val content = uiState.contentState) {
          is WeatherContentState.Loading -> {
            LoadingWeatherView(modifier = Modifier.align(Alignment.Center))
          }

          is WeatherContentState.Error -> {
            ErrorWeatherView(
              message = content.message,
              onRetry = { viewModel.refreshWeather(force = true) },
              onSearchCity = { showCitySheet = true },
              modifier = Modifier.align(Alignment.Center),
            )
          }

          is WeatherContentState.Ready -> {
            ReadyWeatherDashboard(
              report = content.report,
              units = prefs.units,
              showLocationBanner = uiState.showLocationBanner,
              isRefreshing = uiState.isRefreshing,
              onAllowLocation = {
                locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
              },
              onDismissLocationBanner = viewModel::dismissLocationBanner,
              onOpenSettings = { showSettingsSheet = true },
              onEnableHourly = { viewModel.setFetchHourlyInLowData(true) },
              onSelectDay = viewModel::selectForecastDay,
            )
          }
        }
      }
    }

    if (showCitySheet) {
      CitySearchSheet(
        query = uiState.searchQuery,
        searchResults = uiState.searchResults,
        savedCities = savedCities,
        isSearching = uiState.isSearching,
        searchError = uiState.searchError,
        units = prefs.units,
        onQueryChange = viewModel::onSearchQueryChanged,
        onSelectLocation = viewModel::selectLocation,
        onSelectSavedCity = viewModel::selectSavedCity,
        onRemoveSavedCity = viewModel::removeSavedCity,
        onUseCurrentLocation = {
          if (uiState.hasLocationPermission) {
            viewModel.detectAndLoadCurrentLocation()
          } else {
            locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
          }
        },
        onDismiss = { showCitySheet = false },
      )
    }

    uiState.selectedForecastDay?.let { selectedDay ->
      DayDetailSheet(
        day = selectedDay,
        units = prefs.units,
        onDismiss = { viewModel.selectForecastDay(null) },
      )
    }

    if (showSettingsSheet) {
      DataSaverSettingsSheet(
        prefs = prefs,
        onToggleDataSaver = viewModel::setDataSaverEnabled,
        onSelectCacheTtl = viewModel::setCacheTtlMinutes,
        onToggleHourlyInLowData = viewModel::setFetchHourlyInLowData,
        onSelectTempUnit = viewModel::setTemperatureUnit,
        onSelectWindUnit = viewModel::setWindUnit,
        onSelectPressureUnit = viewModel::setPressureUnit,
        onClearCache = viewModel::clearWeatherCache,
        onDismiss = { showSettingsSheet = false },
      )
    }
  }
}

@Composable
private fun WeatherTopBar(
  report: WeatherReport?,
  prefs: AppPreferencesState,
  isRefreshing: Boolean,
  onOpenCitySearch: () -> Unit,
  onOpenSettings: () -> Unit,
  onUseGps: () -> Unit,
  onRefresh: () -> Unit,
) {
  Column(modifier = Modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Surface(
        modifier =
          Modifier
            .weight(1f, fill = false)
            .minimumInteractiveComponentSize()
            .clickable(onClick = onOpenCitySearch)
            .testTag("city_selector_button"),
        shape = RoundedCornerShape(99.dp),
        color = Color.White.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            imageVector =
              if (report?.location?.isCurrentLocation == true) Icons.Rounded.MyLocation
              else Icons.Rounded.LocationOn,
            contentDescription = stringResource(R.string.cd_search_city),
            tint = if (report?.location?.isCurrentLocation == true) DataSaverEmerald else Color.White,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = report?.location?.name ?: "Select City",
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Icon(
            imageVector = Icons.Rounded.KeyboardArrowDown,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.8f),
            modifier = Modifier.size(18.dp),
          )
        }
      }

      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Surface(
          modifier =
            Modifier
              .minimumInteractiveComponentSize()
              .clickable(onClick = onOpenSettings)
              .testTag("data_saver_chip"),
          shape = RoundedCornerShape(99.dp),
          color =
            if (prefs.dataSaver.enabled) DataSaverEmerald.copy(alpha = 0.22f)
            else Color.White.copy(alpha = 0.12f),
          border =
            BorderStroke(
              1.dp,
              if (prefs.dataSaver.enabled) DataSaverEmerald.copy(alpha = 0.55f)
              else Color.White.copy(alpha = 0.18f),
            ),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              imageVector = if (prefs.dataSaver.enabled) Icons.Rounded.DataSaverOn else Icons.Rounded.Tune,
              contentDescription = stringResource(R.string.cd_settings),
              tint = if (prefs.dataSaver.enabled) DataSaverEmerald else Color.White,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text =
                if (report != null) {
                  if (report.fromCache) "0 B" else WeatherFormatter.formatBytesCompact(report.payloadBytes)
                } else if (prefs.dataSaver.enabled) "Low" else "Units",
              style = MaterialTheme.typography.labelMedium,
              color = Color.White,
            )
          }
        }

        IconButton(
          onClick = onUseGps,
          modifier = Modifier.testTag("gps_location_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.MyLocation,
            contentDescription = stringResource(R.string.cd_use_current_location),
            tint = Color.White,
          )
        }

        IconButton(
          onClick = onRefresh,
          modifier = Modifier.testTag("refresh_weather_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Refresh,
            contentDescription = stringResource(R.string.cd_refresh_weather),
            tint = Color.White,
          )
        }
      }
    }

    AnimatedVisibility(visible = isRefreshing, enter = fadeIn(), exit = fadeOut()) {
      LinearProgressIndicator(
        modifier = Modifier.fillMaxWidth().height(2.dp),
        color = SkyHorizon,
        trackColor = Color.Transparent,
      )
    }
  }
}

@Composable
private fun ReadyWeatherDashboard(
  report: WeatherReport,
  units: WeatherUnits,
  showLocationBanner: Boolean,
  isRefreshing: Boolean,
  onAllowLocation: () -> Unit,
  onDismissLocationBanner: () -> Unit,
  onOpenSettings: () -> Unit,
  onEnableHourly: () -> Unit,
  onSelectDay: (com.example.model.DailyForecast) -> Unit,
) {
  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val isExpanded = maxWidth >= 840.dp

    if (isExpanded) {
      Row(
        modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(24.dp),
      ) {
        LazyColumn(
          modifier = Modifier.weight(1f),
          contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp),
          verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
          if (showLocationBanner) {
            item { LocationPromptBanner(onAllowLocation, onDismissLocationBanner) }
          }
          item { HeroWeatherSection(report = report, units = units, onOpenSettings = onOpenSettings) }
          item {
            TelemetryBentoGrid(
              current = report.current,
              todayForecast = report.daily14.firstOrNull(),
              units = units,
            )
          }
          item {
            HourlyForecastSection(
              hourly = report.hourly,
              dataSaverEnabled = report.dataSaverActive,
              units = units,
              onEnableHourly = onEnableHourly,
            )
          }
        }

        LazyColumn(
          modifier = Modifier.weight(1f),
          contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp),
          verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
          item {
            FourteenDayForecastCard(
              daily14 = report.daily14,
              units = units,
              onSelectDay = onSelectDay,
            )
          }
        }
      }
    } else {
      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        if (showLocationBanner) {
          item {
            LocationPromptBanner(
              onAllow = onAllowLocation,
              onDismiss = onDismissLocationBanner,
              modifier = Modifier.widthIn(max = 600.dp),
            )
          }
        }

        item {
          HeroWeatherSection(
            report = report,
            units = units,
            onOpenSettings = onOpenSettings,
            modifier = Modifier.widthIn(max = 600.dp),
          )
        }

        item {
          TelemetryBentoGrid(
            current = report.current,
            todayForecast = report.daily14.firstOrNull(),
            units = units,
            modifier = Modifier.widthIn(max = 600.dp),
          )
        }

        item {
          HourlyForecastSection(
            hourly = report.hourly,
            dataSaverEnabled = report.dataSaverActive,
            units = units,
            onEnableHourly = onEnableHourly,
            modifier = Modifier.widthIn(max = 600.dp),
          )
        }

        item {
          FourteenDayForecastCard(
            daily14 = report.daily14,
            units = units,
            onSelectDay = onSelectDay,
            modifier = Modifier.widthIn(max = 600.dp),
          )
        }

        if (isRefreshing) {
          item { Spacer(modifier = Modifier.height(4.dp)) }
        }
      }
    }
  }
}

@Composable
private fun HeroWeatherSection(
  report: WeatherReport,
  units: WeatherUnits,
  onOpenSettings: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val today = report.daily14.firstOrNull()
  val updatedLabel = remember(report.fetchedAtMillis) { formatUpdatedTime(report.fetchedAtMillis) }

  Column(
    modifier = modifier.fillMaxWidth().padding(vertical = 8.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    if (report.location.displaySubtitle.isNotBlank()) {
      Text(
        text = report.location.displaySubtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = Color.White.copy(alpha = 0.78f),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }

    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      WeatherGlyph(
        code = report.current.weatherCode,
        isDay = report.current.isDay,
        size = 56.dp,
        contentDescription = WeatherFormatter.wmoDescription(report.current.weatherCode),
      )
      Text(
        text = WeatherFormatter.formatTemp(report.current.temperatureC, units.temperatureUnit),
        style = MaterialTheme.typography.displayLarge,
        color = Color.White,
        modifier = Modifier.testTag("hero_temperature_text"),
      )
    }

    Text(
      text = WeatherFormatter.wmoDescription(report.current.weatherCode),
      style = MaterialTheme.typography.titleLarge,
      color = Color.White,
    )

    Row(
      horizontalArrangement = Arrangement.spacedBy(14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = "Feels like ${WeatherFormatter.formatTemp(report.current.feelsLikeC, units.temperatureUnit)}",
        style = MaterialTheme.typography.bodyMedium,
        color = Color.White.copy(alpha = 0.82f),
      )
      if (today != null) {
        Text(
          text =
            "H: ${WeatherFormatter.formatTemp(today.tempMaxC, units.temperatureUnit)}  L: ${WeatherFormatter.formatTemp(today.tempMinC, units.temperatureUnit)}",
          style = MaterialTheme.typography.bodyMedium,
          color = Color.White.copy(alpha = 0.92f),
        )
      }
    }

    Spacer(modifier = Modifier.height(2.dp))

    Surface(
      modifier = Modifier.clickable(onClick = onOpenSettings),
      shape = CircleShape,
      color = Color.Black.copy(alpha = 0.22f),
      border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
    ) {
      val statusText =
        when {
          report.isStaleFallback -> "Offline cache · $updatedLabel"
          report.fromCache -> "Cached · $updatedLabel · 0 B used"
          else -> "Live $updatedLabel · ${WeatherFormatter.formatBytesCompact(report.payloadBytes)} used"
        }
      Text(
        text = statusText,
        style = MaterialTheme.typography.labelMedium,
        color = if (report.fromCache) DataSaverEmerald else Color.White.copy(alpha = 0.85f),
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
      )
    }
  }
}

@Composable
private fun LocationPromptBanner(
  onAllow: () -> Unit,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier.fillMaxWidth().testTag("location_permission_banner"),
    shape = RoundedCornerShape(18.dp),
    color = Color(0x380A162B),
    border = BorderStroke(1.dp, SkyHorizon.copy(alpha = 0.4f)),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Icon(Icons.Rounded.MyLocation, contentDescription = null, tint = SkyHorizon, modifier = Modifier.size(20.dp))
      Text(
        text = "Enable coarse location for local weather",
        style = MaterialTheme.typography.bodyMedium,
        color = Color.White,
        modifier = Modifier.weight(1f),
      )
      TextButton(onClick = onAllow, modifier = Modifier.testTag("allow_location_button")) {
        Text("Allow", color = SkyHorizon)
      }
      IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
        Icon(
          Icons.Rounded.Close,
          contentDescription = stringResource(R.string.cd_close),
          tint = Color.White.copy(alpha = 0.65f),
          modifier = Modifier.size(16.dp),
        )
      }
    }
  }
}

@Composable
private fun LoadingWeatherView(modifier: Modifier = Modifier) {
  Column(
    modifier = modifier.padding(24.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    CircularProgressIndicator(color = SkyHorizon)
    Text(
      text = "Fetching live atmospheric telemetry…",
      style = MaterialTheme.typography.bodyLarge,
      color = Color.White.copy(alpha = 0.85f),
    )
  }
}

@Composable
private fun ErrorWeatherView(
  message: String,
  onRetry: () -> Unit,
  onSearchCity: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier.widthIn(max = 360.dp).padding(24.dp).navigationBarsPadding(),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    Icon(
      imageVector = Icons.Rounded.CloudOff,
      contentDescription = null,
      tint = Color.White.copy(alpha = 0.8f),
      modifier = Modifier.size(48.dp),
    )
    Text(
      text = "Couldn't reach live weather",
      style = MaterialTheme.typography.titleLarge,
      color = Color.White,
    )
    Text(
      text = message,
      style = MaterialTheme.typography.bodyMedium,
      color = Color.White.copy(alpha = 0.75f),
    )
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
      Button(
        onClick = onRetry,
        colors = ButtonDefaults.buttonColors(containerColor = SkyHorizon, contentColor = Color(0xFF041E3A)),
      ) {
        Text("Retry")
      }
      TextButton(onClick = onSearchCity) {
        Text("Choose City", color = Color.White)
      }
    }
  }
}

private fun formatUpdatedTime(millis: Long): String {
  return runCatching {
    SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(millis))
  }.getOrDefault("")
}
