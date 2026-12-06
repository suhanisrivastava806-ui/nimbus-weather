package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.DataSaverOn
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.AppPreferencesState
import com.example.data.local.SavedCityEntity
import com.example.model.DailyForecast
import com.example.model.PressureUnit
import com.example.model.TemperatureUnit
import com.example.model.WeatherFormatter
import com.example.model.WeatherLocation
import com.example.model.WeatherUnits
import com.example.model.WindUnit
import com.example.ui.theme.DataSaverEmerald
import com.example.ui.theme.HumidityCyan
import com.example.ui.theme.PressureViolet
import com.example.ui.theme.SkyHorizon
import com.example.ui.theme.TwilightCard
import com.example.ui.theme.TwilightSurface
import com.example.ui.theme.UvAmber
import com.example.ui.theme.WindMint
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CitySearchSheet(
  query: String,
  searchResults: List<WeatherLocation>,
  savedCities: List<SavedCityEntity>,
  isSearching: Boolean,
  searchError: String?,
  units: WeatherUnits,
  onQueryChange: (String) -> Unit,
  onSelectLocation: (WeatherLocation) -> Unit,
  onSelectSavedCity: (SavedCityEntity) -> Unit,
  onRemoveSavedCity: (String) -> Unit,
  onUseCurrentLocation: () -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = TwilightSurface,
    contentColor = Color.White,
  ) {
    Column(
      modifier =
        Modifier
          .fillMaxWidth()
          .navigationBarsPadding()
          .padding(horizontal = 20.dp)
          .padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("Locations", style = MaterialTheme.typography.titleLarge, color = Color.White)
        IconButton(onClick = onDismiss) {
          Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = stringResource(R.string.cd_close),
            tint = Color.White.copy(alpha = 0.78f),
          )
        }
      }

      OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = Modifier.fillMaxWidth().testTag("city_search_input"),
        placeholder = { Text("Search city or region...") },
        leadingIcon = {
          Icon(imageVector = Icons.Rounded.Search, contentDescription = null, tint = SkyHorizon)
        },
        trailingIcon = {
          if (query.isNotEmpty()) {
            IconButton(onClick = { onQueryChange("") }) {
              Icon(imageVector = Icons.Rounded.Close, contentDescription = "Clear")
            }
          }
        },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        colors =
          OutlinedTextFieldDefaults.colors(
            focusedBorderColor = SkyHorizon,
            unfocusedBorderColor = Color.White.copy(alpha = 0.22f),
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White,
            focusedContainerColor = TwilightCard,
            unfocusedContainerColor = TwilightCard,
          ),
      )

      Button(
        onClick = {
          onUseCurrentLocation()
          onDismiss()
        },
        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("sheet_use_gps_button"),
        shape = RoundedCornerShape(14.dp),
        colors =
          ButtonDefaults.buttonColors(
            containerColor = SkyHorizon.copy(alpha = 0.2f),
            contentColor = SkyHorizon,
          ),
      ) {
        Icon(imageVector = Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.size(8.dp))
        Text("Use Current Location", style = MaterialTheme.typography.labelLarge)
      }

      if (isSearching) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
          horizontalArrangement = Arrangement.Center,
        ) {
          CircularProgressIndicator(modifier = Modifier.size(24.dp), color = SkyHorizon, strokeWidth = 2.5.dp)
        }
      } else if (searchError != null) {
        Text(
          text = searchError,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.error,
        )
      }

      LazyColumn(
        modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        if (query.trim().length >= 2) {
          items(searchResults, key = { "${it.id}_${it.name}" }) { loc ->
            Surface(
              modifier =
                Modifier
                  .fillMaxWidth()
                  .clickable {
                    onSelectLocation(loc)
                    onDismiss()
                  }
                  .testTag("search_result_${loc.name}"),
              shape = RoundedCornerShape(16.dp),
              color = TwilightCard,
              border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f)),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Icon(imageVector = Icons.Rounded.LocationOn, contentDescription = null, tint = SkyHorizon)
                Column(modifier = Modifier.weight(1f)) {
                  Text(loc.name, style = MaterialTheme.typography.titleMedium, color = Color.White)
                  if (loc.displaySubtitle.isNotBlank()) {
                    Text(
                      loc.displaySubtitle,
                      style = MaterialTheme.typography.bodyMedium,
                      color = Color.White.copy(alpha = 0.7f),
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                }
              }
            }
          }
          if (!isSearching && searchResults.isEmpty() && searchError == null) {
            item {
              Text(
                text = "No matching cities found for \"$query\"",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.65f),
                modifier = Modifier.padding(vertical = 12.dp),
              )
            }
          }
        } else if (savedCities.isNotEmpty()) {
          item {
            Text(
              text = "RECENT & SAVED CITIES",
              style = MaterialTheme.typography.labelMedium,
              color = Color.White.copy(alpha = 0.65f),
            )
          }
          items(savedCities, key = { it.locationKey }) { city ->
            Surface(
              modifier =
                Modifier
                  .fillMaxWidth()
                  .clickable {
                    onSelectSavedCity(city)
                    onDismiss()
                  }
                  .testTag("saved_city_${city.cityName}"),
              shape = RoundedCornerShape(16.dp),
              color = TwilightCard,
              border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f)),
            ) {
              Row(
                modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Icon(
                  imageVector =
                    if (city.isCurrentLocation) Icons.Rounded.MyLocation else Icons.Rounded.LocationOn,
                  contentDescription = null,
                  tint = if (city.isCurrentLocation) DataSaverEmerald else SkyHorizon,
                  modifier = Modifier.size(20.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                  Text(city.cityName, style = MaterialTheme.typography.titleMedium, color = Color.White)
                  val subtitle =
                    listOf(city.region, city.country).filter { it.isNotBlank() }.joinToString(", ")
                  if (subtitle.isNotBlank()) {
                    Text(
                      subtitle,
                      style = MaterialTheme.typography.bodyMedium,
                      color = Color.White.copy(alpha = 0.68f),
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                }
                if (city.lastTempC != null) {
                  Text(
                    text = WeatherFormatter.formatTemp(city.lastTempC, units.temperatureUnit),
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                  )
                }
                if (!city.isCurrentLocation) {
                  IconButton(onClick = { onRemoveSavedCity(city.locationKey) }) {
                    Icon(
                      imageVector = Icons.Rounded.DeleteOutline,
                      contentDescription = stringResource(R.string.cd_delete_city),
                      tint = Color.White.copy(alpha = 0.6f),
                    )
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DayDetailSheet(
  day: DailyForecast,
  units: WeatherUnits,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = TwilightSurface,
    contentColor = Color.White,
  ) {
    Column(
      modifier =
        Modifier
          .fillMaxWidth()
          .navigationBarsPadding()
          .padding(horizontal = 20.dp)
          .padding(bottom = 26.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(
            text = formatFullDayHeading(day.dateIso),
            style = MaterialTheme.typography.titleLarge,
            color = Color.White,
          )
          Text(
            text = WeatherFormatter.wmoDescription(day.weatherCode),
            style = MaterialTheme.typography.bodyLarge,
            color = Color.White.copy(alpha = 0.76f),
          )
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          WeatherGlyph(code = day.weatherCode, isDay = true, size = 34.dp)
          IconButton(onClick = onDismiss) {
            Icon(
              imageVector = Icons.Rounded.Close,
              contentDescription = stringResource(R.string.cd_close),
              tint = Color.White.copy(alpha = 0.78f),
            )
          }
        }
      }

      Surface(
        shape = RoundedCornerShape(18.dp),
        color = TwilightCard,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f)),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column {
            Text("HIGH / LOW", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.65f))
            Text(
              text =
                "${WeatherFormatter.formatTempWithUnit(day.tempMaxC, units.temperatureUnit)} / ${WeatherFormatter.formatTempWithUnit(day.tempMinC, units.temperatureUnit)}",
              style = MaterialTheme.typography.headlineMedium,
              color = Color.White,
            )
          }
          Column(horizontalAlignment = Alignment.End) {
            Text("PRECIPITATION", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.65f))
            Text(
              text = "${day.precipitationProbabilityMax}% chance",
              style = MaterialTheme.typography.titleMedium,
              color = HumidityCyan,
            )
          }
        }
      }

      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        DayMetricBox(
          icon = Icons.Rounded.WaterDrop,
          tint = HumidityCyan,
          label = "Mean Humidity",
          value = "${day.humidityMeanPercent}%",
          modifier = Modifier.weight(1f),
        )
        DayMetricBox(
          icon = Icons.Rounded.Air,
          tint = WindMint,
          label = "Max Wind",
          value = WeatherFormatter.formatWind(day.windSpeedMaxKmh, units.windUnit),
          modifier = Modifier.weight(1f),
        )
      }

      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        DayMetricBox(
          icon = Icons.Rounded.WbSunny,
          tint = UvAmber,
          label = "Peak UV Index",
          value = "${String.format(Locale.US, "%.1f", day.uvIndexMax)} · ${WeatherFormatter.uvCategory(day.uvIndexMax)}",
          modifier = Modifier.weight(1f),
        )
        DayMetricBox(
          icon = Icons.Rounded.Compress,
          tint = PressureViolet,
          label = "Mean Pressure",
          value = WeatherFormatter.formatPressure(day.pressureMeanHpa, units.pressureUnit),
          modifier = Modifier.weight(1f),
        )
      }

      Surface(
        shape = RoundedCornerShape(16.dp),
        color = TwilightCard,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f)),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Rounded.WbTwilight, contentDescription = null, tint = UvAmber, modifier = Modifier.size(18.dp))
            Text("Sunrise ${day.sunriseIso.substringAfter('T', day.sunriseIso)}", style = MaterialTheme.typography.bodyLarge, color = Color.White)
          }
          Text("Sunset ${day.sunsetIso.substringAfter('T', day.sunsetIso)}", style = MaterialTheme.typography.bodyLarge, color = Color.White.copy(alpha = 0.85f))
        }
      }
    }
  }
}

@Composable
private fun DayMetricBox(
  icon: ImageVector,
  tint: Color,
  label: String,
  value: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(16.dp),
    color = TwilightCard,
    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f)),
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.7f))
      }
      Text(value, style = MaterialTheme.typography.titleMedium, color = Color.White)
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DataSaverSettingsSheet(
  prefs: AppPreferencesState,
  onToggleDataSaver: (Boolean) -> Unit,
  onSelectCacheTtl: (Int) -> Unit,
  onToggleHourlyInLowData: (Boolean) -> Unit,
  onSelectTempUnit: (TemperatureUnit) -> Unit,
  onSelectWindUnit: (WindUnit) -> Unit,
  onSelectPressureUnit: (PressureUnit) -> Unit,
  onClearCache: () -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = TwilightSurface,
    contentColor = Color.White,
  ) {
    Column(
      modifier =
        Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .navigationBarsPadding()
          .padding(horizontal = 20.dp)
          .padding(bottom = 26.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("Data Saver & Units", style = MaterialTheme.typography.titleLarge, color = Color.White)
        IconButton(onClick = onDismiss) {
          Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = stringResource(R.string.cd_close),
            tint = Color.White.copy(alpha = 0.78f),
          )
        }
      }

      Surface(
        shape = RoundedCornerShape(18.dp),
        color = DataSaverEmerald.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, DataSaverEmerald.copy(alpha = 0.35f)),
      ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              modifier = Modifier.weight(1f),
            ) {
              Icon(Icons.Rounded.DataSaverOn, contentDescription = null, tint = DataSaverEmerald)
              Column {
                Text("Low Data Mode", style = MaterialTheme.typography.titleMedium, color = Color.White)
                Text(
                  "Compact 14-day JSON & smart Room caching",
                  style = MaterialTheme.typography.bodyMedium,
                  color = Color.White.copy(alpha = 0.72f),
                )
              }
            }
            Switch(
              checked = prefs.dataSaver.enabled,
              onCheckedChange = onToggleDataSaver,
              modifier = Modifier.testTag("data_saver_switch"),
              colors =
                SwitchDefaults.colors(
                  checkedThumbColor = Color.White,
                  checkedTrackColor = DataSaverEmerald,
                ),
            )
          }

          HorizontalDivider(color = Color.White.copy(alpha = 0.12f))

          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column {
              Text("DATA USED", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.65f))
              Text(
                WeatherFormatter.formatBytesCompact(prefs.totalNetworkBytes.toInt()),
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
              )
            }
            Column(horizontalAlignment = Alignment.End) {
              Text("EST. DATA SAVED", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.65f))
              Text(
                WeatherFormatter.formatBytesCompact(prefs.totalBytesSaved.toInt()),
                style = MaterialTheme.typography.titleMedium,
                color = DataSaverEmerald,
              )
            }
          }
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Cache Refresh Interval", style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.8f))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          listOf(15, 30, 60).forEach { mins ->
            FilterChip(
              selected = prefs.dataSaver.cacheTtlMinutes == mins,
              onClick = { onSelectCacheTtl(mins) },
              label = { Text("${mins}m cache") },
              colors =
                FilterChipDefaults.filterChipColors(
                  selectedContainerColor = DataSaverEmerald.copy(alpha = 0.25f),
                  selectedLabelColor = Color.White,
                  labelColor = Color.White.copy(alpha = 0.78f),
                ),
            )
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text("Include 24h Hourly Curve", style = MaterialTheme.typography.bodyLarge, color = Color.White)
          Text(
            "Uses ~1.2 KB extra per refresh when enabled",
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.68f),
          )
        }
        Switch(
          checked = !prefs.dataSaver.enabled || prefs.dataSaver.fetchHourlyForecast,
          onCheckedChange = onToggleHourlyInLowData,
          enabled = prefs.dataSaver.enabled,
        )
      }

      HorizontalDivider(color = Color.White.copy(alpha = 0.12f))

      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Temperature", style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.8f))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          TemperatureUnit.entries.forEach { unit ->
            FilterChip(
              selected = prefs.units.temperatureUnit == unit,
              onClick = { onSelectTempUnit(unit) },
              label = { Text(unit.label) },
              modifier = Modifier.testTag("unit_temp_${unit.name}"),
              colors =
                FilterChipDefaults.filterChipColors(
                  selectedContainerColor = SkyHorizon.copy(alpha = 0.28f),
                  selectedLabelColor = Color.White,
                  labelColor = Color.White.copy(alpha = 0.78f),
                ),
            )
          }
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Wind Speed", style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.8f))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          WindUnit.entries.forEach { unit ->
            FilterChip(
              selected = prefs.units.windUnit == unit,
              onClick = { onSelectWindUnit(unit) },
              label = { Text(unit.label) },
              colors =
                FilterChipDefaults.filterChipColors(
                  selectedContainerColor = WindMint.copy(alpha = 0.25f),
                  selectedLabelColor = Color.White,
                  labelColor = Color.White.copy(alpha = 0.78f),
                ),
            )
          }
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Atmospheric Pressure", style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.8f))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          PressureUnit.entries.forEach { unit ->
            FilterChip(
              selected = prefs.units.pressureUnit == unit,
              onClick = { onSelectPressureUnit(unit) },
              label = { Text(unit.label) },
              colors =
                FilterChipDefaults.filterChipColors(
                  selectedContainerColor = PressureViolet.copy(alpha = 0.25f),
                  selectedLabelColor = Color.White,
                  labelColor = Color.White.copy(alpha = 0.78f),
                ),
            )
          }
        }
      }

      OutlinedButton(
        onClick = {
          onClearCache()
          onDismiss()
        },
        modifier = Modifier.fillMaxWidth().height(48.dp),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
      ) {
        Text("Clear Local Cache & Force Sync", color = Color.White)
      }
    }
  }
}
