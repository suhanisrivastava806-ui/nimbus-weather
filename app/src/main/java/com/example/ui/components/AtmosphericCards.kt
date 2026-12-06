package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.DataSaverOn
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.CurrentWeather
import com.example.model.DailyForecast
import com.example.model.HourlyPoint
import com.example.model.WeatherFormatter
import com.example.model.WeatherUnits
import com.example.ui.theme.DataSaverEmerald
import com.example.ui.theme.HumidityCyan
import com.example.ui.theme.PressureViolet
import com.example.ui.theme.UvAmber
import com.example.ui.theme.WindMint
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun GlassCard(
  modifier: Modifier = Modifier,
  onClick: (() -> Unit)? = null,
  content: @Composable () -> Unit,
) {
  Surface(
    modifier = modifier.then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
    shape = RoundedCornerShape(22.dp),
    color = Color(0x2E0A162B),
    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
  ) {
    content()
  }
}

@Composable
fun TelemetryBentoGrid(
  current: CurrentWeather,
  todayForecast: DailyForecast?,
  units: WeatherUnits,
  modifier: Modifier = Modifier,
) {
  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      HumidityCard(
        humidity = current.humidityPercent,
        modifier = Modifier.weight(1f).testTag("telemetry_humidity_card"),
      )
      WindSpeedCard(
        windSpeedKmh = current.windSpeedKmh,
        windDirectionDeg = current.windDirectionDeg,
        maxGustKmh = todayForecast?.windSpeedMaxKmh,
        units = units,
        modifier = Modifier.weight(1f).testTag("telemetry_wind_card"),
      )
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      UvIndexCard(
        uvIndex = current.uvIndex,
        uvMax = todayForecast?.uvIndexMax,
        modifier = Modifier.weight(1f).testTag("telemetry_uv_card"),
      )
      PressureCard(
        pressureHpa = current.pressureHpa,
        units = units,
        modifier = Modifier.weight(1f).testTag("telemetry_pressure_card"),
      )
    }
  }
}

@Composable
private fun TelemetryHeader(icon: ImageVector, tint: Color, label: String) {
  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
    Icon(
      imageVector = icon,
      contentDescription = label,
      tint = tint,
      modifier = Modifier.size(16.dp),
    )
    Text(
      text = label.uppercase(Locale.US),
      style = MaterialTheme.typography.labelMedium,
      color = Color.White.copy(alpha = 0.72f),
    )
  }
}

@Composable
private fun HumidityCard(humidity: Int, modifier: Modifier = Modifier) {
  GlassCard(modifier = modifier) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      TelemetryHeader(icon = Icons.Rounded.WaterDrop, tint = HumidityCyan, label = "Humidity")
      Text(
        text = "$humidity%",
        style = MaterialTheme.typography.headlineMedium,
        color = Color.White,
      )
      HumidityProgressBar(humidityPercent = humidity)
      Text(
        text = WeatherFormatter.humidityComfort(humidity),
        style = MaterialTheme.typography.bodyMedium,
        color = Color.White.copy(alpha = 0.78f),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun WindSpeedCard(
  windSpeedKmh: Double,
  windDirectionDeg: Int,
  maxGustKmh: Double?,
  units: WeatherUnits,
  modifier: Modifier = Modifier,
) {
  val cardinal = WeatherFormatter.windCardinal(windDirectionDeg)
  GlassCard(modifier = modifier) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      TelemetryHeader(icon = Icons.Rounded.Air, tint = WindMint, label = "Wind")
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = WeatherFormatter.formatWind(windSpeedKmh, units.windUnit),
            style = MaterialTheme.typography.headlineMedium,
            color = Color.White,
            maxLines = 1,
          )
          Text(
            text = "$cardinal · ${windDirectionDeg}°",
            style = MaterialTheme.typography.bodyMedium,
            color = WindMint,
          )
        }
        WindCompassGauge(degrees = windDirectionDeg)
      }
      if (maxGustKmh != null) {
        Text(
          text = "Peak ${WeatherFormatter.formatWind(maxGustKmh, units.windUnit)}",
          style = MaterialTheme.typography.labelMedium,
          color = Color.White.copy(alpha = 0.68f),
        )
      }
    }
  }
}

@Composable
private fun UvIndexCard(uvIndex: Double, uvMax: Double?, modifier: Modifier = Modifier) {
  val formatted = String.format(Locale.US, "%.1f", uvIndex)
  val category = WeatherFormatter.uvCategory(uvIndex)
  GlassCard(modifier = modifier) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      TelemetryHeader(icon = Icons.Rounded.WbSunny, tint = UvAmber, label = "UV Index")
      Row(
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = formatted,
          style = MaterialTheme.typography.headlineMedium,
          color = Color.White,
        )
        Text(
          text = category,
          style = MaterialTheme.typography.labelLarge,
          color = UvAmber,
          modifier = Modifier.padding(bottom = 3.dp),
        )
      }
      UvSpectrumBar(uvIndex = uvIndex)
      Text(
        text =
          if (uvMax != null && uvMax > uvIndex) {
            "Peak ${uvMax.roundToInt()} · ${WeatherFormatter.uvAdvice(uvIndex)}"
          } else {
            WeatherFormatter.uvAdvice(uvIndex)
          },
        style = MaterialTheme.typography.bodyMedium,
        color = Color.White.copy(alpha = 0.78f),
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun PressureCard(pressureHpa: Double, units: WeatherUnits, modifier: Modifier = Modifier) {
  GlassCard(modifier = modifier) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      TelemetryHeader(icon = Icons.Rounded.Compress, tint = PressureViolet, label = "Pressure")
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = WeatherFormatter.formatPressure(pressureHpa, units.pressureUnit),
          style = MaterialTheme.typography.headlineMedium,
          color = Color.White,
          modifier = Modifier.weight(1f),
        )
        BarometerArcGauge(pressureHpa = pressureHpa)
      }
      Text(
        text = WeatherFormatter.pressureTrendLabel(pressureHpa),
        style = MaterialTheme.typography.bodyMedium,
        color = Color.White.copy(alpha = 0.78f),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
fun HourlyForecastSection(
  hourly: List<HourlyPoint>,
  dataSaverEnabled: Boolean,
  units: WeatherUnits,
  onEnableHourly: () -> Unit,
  modifier: Modifier = Modifier,
) {
  if (hourly.isEmpty()) {
    Surface(
      modifier =
        modifier
          .fillMaxWidth()
          .testTag("hourly_low_data_banner")
          .clickable(onClick = onEnableHourly),
      shape = RoundedCornerShape(18.dp),
      color = DataSaverEmerald.copy(alpha = 0.14f),
      border = BorderStroke(1.dp, DataSaverEmerald.copy(alpha = 0.35f)),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.DataSaverOn,
          contentDescription = null,
          tint = DataSaverEmerald,
          modifier = Modifier.size(20.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text =
              if (dataSaverEnabled) "Low Data Mode active"
              else "Hourly trend paused",
            style = MaterialTheme.typography.labelLarge,
            color = Color.White,
          )
          Text(
            text = "24-hour curve skipped to save bandwidth. Tap to load.",
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.74f),
          )
        }
      }
    }
  } else {
    GlassCard(modifier = modifier.fillMaxWidth()) {
      Column(modifier = Modifier.padding(vertical = 14.dp)) {
        Text(
          text = "NEXT 24 HOURS",
          style = MaterialTheme.typography.labelMedium,
          color = Color.White.copy(alpha = 0.72f),
          modifier = Modifier.padding(horizontal = 16.dp),
        )
        Spacer(modifier = Modifier.height(10.dp))
        LazyRow(
          contentPadding = PaddingValues(horizontal = 16.dp),
          horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          items(hourly.take(24), key = { it.timeIso }) { point ->
            val hourLabel = remember(point.timeIso) { formatHourLabel(point.timeIso) }
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(6.dp),
              modifier = Modifier.width(52.dp),
            ) {
              Text(
                text = hourLabel,
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.78f),
              )
              WeatherGlyph(
                code = point.weatherCode,
                isDay = point.isDay,
                size = 24.dp,
              )
              Text(
                text = WeatherFormatter.formatTemp(point.temperatureC, units.temperatureUnit),
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
              )
              if (point.precipitationProbability > 0) {
                Text(
                  text = "${point.precipitationProbability}%",
                  style = MaterialTheme.typography.labelSmall,
                  color = HumidityCyan,
                )
              } else {
                Spacer(modifier = Modifier.height(14.dp))
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun FourteenDayForecastCard(
  daily14: List<DailyForecast>,
  units: WeatherUnits,
  onSelectDay: (DailyForecast) -> Unit,
  modifier: Modifier = Modifier,
) {
  val globalMinC = remember(daily14) { daily14.minOfOrNull { it.tempMinC } ?: 0.0 }
  val globalMaxC = remember(daily14) { daily14.maxOfOrNull { it.tempMaxC } ?: 30.0 }

  GlassCard(modifier = modifier.fillMaxWidth().testTag("forecast_14_day_card")) {
    Column(modifier = Modifier.padding(vertical = 16.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "14-DAY FORECAST",
          style = MaterialTheme.typography.labelMedium,
          color = Color.White.copy(alpha = 0.76f),
        )
        Text(
          text = "Tap a day for details",
          style = MaterialTheme.typography.labelSmall,
          color = Color.White.copy(alpha = 0.56f),
        )
      }
      Spacer(modifier = Modifier.height(10.dp))

      daily14.forEachIndexed { index, day ->
        val dayLabel = remember(day.dateIso, index) { formatDayLabel(day.dateIso, index) }
        Row(
          modifier =
            Modifier
              .fillMaxWidth()
              .clickable { onSelectDay(day) }
              .testTag("forecast_day_row_$index")
              .padding(horizontal = 16.dp, vertical = 11.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = dayLabel,
            style = MaterialTheme.typography.bodyLarge.copy(
              fontWeight = if (index == 0) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = Color.White,
            modifier = Modifier.width(88.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )

          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.width(64.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            WeatherGlyph(
              code = day.weatherCode,
              isDay = true,
              size = 22.dp,
            )
            if (day.precipitationProbabilityMax >= 10) {
              Text(
                text = "${day.precipitationProbabilityMax}%",
                style = MaterialTheme.typography.labelSmall,
                color = HumidityCyan,
              )
            }
          }

          Text(
            text = WeatherFormatter.formatTemp(day.tempMinC, units.temperatureUnit),
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.68f),
            modifier = Modifier.width(38.dp),
          )

          TemperatureRangeBar(
            dayMinC = day.tempMinC,
            dayMaxC = day.tempMaxC,
            globalMinC = globalMinC,
            globalMaxC = globalMaxC,
            modifier = Modifier.weight(1f).padding(horizontal = 6.dp),
          )

          Text(
            text = WeatherFormatter.formatTemp(day.tempMaxC, units.temperatureUnit),
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
            modifier = Modifier.width(40.dp),
          )
        }

        if (index < daily14.lastIndex) {
          HorizontalDivider(
            modifier = Modifier.padding(horizontal = 16.dp),
            color = Color.White.copy(alpha = 0.08f),
          )
        }
      }
    }
  }
}

private fun formatHourLabel(iso: String): String {
  val timePart = iso.substringAfter('T', "")
  return if (timePart.length >= 5) timePart.substring(0, 5) else iso
}

fun formatDayLabel(dateIso: String, index: Int): String {
  if (index == 0) return "Today"
  if (index == 1) return "Tomorrow"
  return runCatching {
    val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val formatter = SimpleDateFormat("EEE, d", Locale.getDefault())
    val date = parser.parse(dateIso)
    if (date != null) formatter.format(date) else dateIso
  }.getOrDefault(dateIso)
}

fun formatFullDayHeading(dateIso: String): String {
  return runCatching {
    val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val formatter = SimpleDateFormat("EEEE, MMM d", Locale.getDefault())
    val date = parser.parse(dateIso)
    if (date != null) formatter.format(date) else dateIso
  }.getOrDefault(dateIso)
}
