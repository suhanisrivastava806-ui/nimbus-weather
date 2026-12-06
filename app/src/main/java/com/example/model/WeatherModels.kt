package com.example.model

import kotlin.math.roundToInt

enum class TemperatureUnit(val symbol: String, val label: String) {
  CELSIUS("°C", "Celsius (°C)"),
  FAHRENHEIT("°F", "Fahrenheit (°F)"),
}

enum class WindUnit(val symbol: String, val label: String) {
  KMH("km/h", "km/h"),
  MPH("mph", "mph"),
  MS("m/s", "m/s"),
}

enum class PressureUnit(val symbol: String, val label: String) {
  HPA("hPa", "hPa"),
  INHG("inHg", "inHg"),
}

data class WeatherUnits(
  val temperatureUnit: TemperatureUnit = TemperatureUnit.CELSIUS,
  val windUnit: WindUnit = WindUnit.KMH,
  val pressureUnit: PressureUnit = PressureUnit.HPA,
)

data class DataSaverConfig(
  val enabled: Boolean = true,
  val cacheTtlMinutes: Int = 30,
  val fetchHourlyForecast: Boolean = false,
)

data class WeatherLocation(
  val id: String,
  val name: String,
  val region: String,
  val country: String,
  val latitude: Double,
  val longitude: Double,
  val isCurrentLocation: Boolean = false,
) {
  val displaySubtitle: String
    get() = listOf(region, country).filter { it.isNotBlank() }.joinToString(", ")

  companion object {
    fun keyFor(lat: Double, lon: Double): String {
      val roundedLat = (lat * 100.0).roundToInt() / 100.0
      val roundedLon = (lon * 100.0).roundToInt() / 100.0
      return "${roundedLat}_${roundedLon}"
    }
  }
}

data class CurrentWeather(
  val temperatureC: Double,
  val feelsLikeC: Double,
  val humidityPercent: Int,
  val windSpeedKmh: Double,
  val windDirectionDeg: Int,
  val uvIndex: Double,
  val pressureHpa: Double,
  val weatherCode: Int,
  val isDay: Boolean,
  val observedTimeIso: String,
)

data class HourlyPoint(
  val timeIso: String,
  val temperatureC: Double,
  val weatherCode: Int,
  val precipitationProbability: Int,
  val isDay: Boolean,
)

data class DailyForecast(
  val dateIso: String,
  val weatherCode: Int,
  val tempMaxC: Double,
  val tempMinC: Double,
  val uvIndexMax: Double,
  val precipitationProbabilityMax: Int,
  val windSpeedMaxKmh: Double,
  val sunriseIso: String,
  val sunsetIso: String,
  val humidityMeanPercent: Int,
  val pressureMeanHpa: Double,
)

data class WeatherReport(
  val location: WeatherLocation,
  val current: CurrentWeather,
  val hourly: List<HourlyPoint>,
  val daily14: List<DailyForecast>,
  val fetchedAtMillis: Long,
  val payloadBytes: Int,
  val fromCache: Boolean,
  val isStaleFallback: Boolean = false,
  val dataSaverActive: Boolean = true,
)

enum class AtmosphereMood {
  CLEAR_DAY,
  CLEAR_NIGHT,
  PARTLY_CLOUDY_DAY,
  PARTLY_CLOUDY_NIGHT,
  OVERCAST,
  FOG,
  RAIN,
  SNOW,
  THUNDER,
}

object WeatherFormatter {

  fun convertTemperature(celsius: Double, unit: TemperatureUnit): Double =
    when (unit) {
      TemperatureUnit.CELSIUS -> celsius
      TemperatureUnit.FAHRENHEIT -> (celsius * 9.0 / 5.0) + 32.0
    }

  fun formatTemp(celsius: Double, unit: TemperatureUnit): String =
    "${convertTemperature(celsius, unit).roundToInt()}°"

  fun formatTempWithUnit(celsius: Double, unit: TemperatureUnit): String =
    "${convertTemperature(celsius, unit).roundToInt()}${unit.symbol}"

  fun formatWind(kmh: Double, unit: WindUnit): String =
    when (unit) {
      WindUnit.KMH -> "${kmh.roundToInt()} km/h"
      WindUnit.MPH -> "${(kmh * 0.621371).roundToInt()} mph"
      WindUnit.MS -> "${String.format(java.util.Locale.US, "%.1f", kmh / 3.6)} m/s"
    }

  fun formatPressure(hpa: Double, unit: PressureUnit): String =
    when (unit) {
      PressureUnit.HPA -> "${hpa.roundToInt()} hPa"
      PressureUnit.INHG -> "${String.format(java.util.Locale.US, "%.2f", hpa * 0.02953)} inHg"
    }

  fun windCardinal(degrees: Int): String {
    val dirs = listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
    val normalized = ((degrees % 360) + 360) % 360
    val index = ((normalized + 22.5) / 45.0).toInt() % 8
    return dirs[index]
  }

  fun uvCategory(uv: Double): String =
    when {
      uv < 3.0 -> "Low"
      uv < 6.0 -> "Moderate"
      uv < 8.0 -> "High"
      uv < 11.0 -> "Very High"
      else -> "Extreme"
    }

  fun uvAdvice(uv: Double): String =
    when {
      uv < 3.0 -> "Minimal sun protection needed"
      uv < 6.0 -> "Wear sunglasses and SPF 30+ midday"
      uv < 8.0 -> "Seek shade between 10 AM and 4 PM"
      uv < 11.0 -> "Extra sun protection strongly advised"
      else -> "Avoid direct sun exposure midday"
    }

  fun humidityComfort(humidity: Int): String =
    when {
      humidity < 30 -> "Dry air"
      humidity <= 60 -> "Comfortable"
      humidity <= 75 -> "Slightly humid"
      else -> "Very humid"
    }

  fun pressureTrendLabel(hpa: Double): String =
    when {
      hpa < 1005.0 -> "Low · Unsettled"
      hpa <= 1020.0 -> "Normal · Steady"
      else -> "High · Fair sky"
    }

  fun formatBytesCompact(bytes: Int): String =
    when {
      bytes <= 0 -> "0 B"
      bytes < 1024 -> "$bytes B"
      else -> "${String.format(java.util.Locale.US, "%.1f", bytes / 1024.0)} KB"
    }

  fun wmoDescription(code: Int): String =
    when (code) {
      0 -> "Clear Sky"
      1 -> "Mainly Clear"
      2 -> "Partly Cloudy"
      3 -> "Overcast"
      45, 48 -> "Foggy"
      51, 53, 55 -> "Drizzle"
      56, 57 -> "Freezing Drizzle"
      61 -> "Light Rain"
      63 -> "Moderate Rain"
      65 -> "Heavy Rain"
      66, 67 -> "Freezing Rain"
      71 -> "Light Snow"
      73 -> "Moderate Snow"
      75 -> "Heavy Snow"
      77 -> "Snow Grains"
      80, 81, 82 -> "Rain Showers"
      85, 86 -> "Snow Showers"
      95 -> "Thunderstorm"
      96, 99 -> "Severe Storm"
      else -> "Cloudy"
    }

  fun moodFor(code: Int, isDay: Boolean): AtmosphereMood =
    when (code) {
      0, 1 -> if (isDay) AtmosphereMood.CLEAR_DAY else AtmosphereMood.CLEAR_NIGHT
      2 -> if (isDay) AtmosphereMood.PARTLY_CLOUDY_DAY else AtmosphereMood.PARTLY_CLOUDY_NIGHT
      3 -> AtmosphereMood.OVERCAST
      45, 48 -> AtmosphereMood.FOG
      51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82 -> AtmosphereMood.RAIN
      71, 73, 75, 77, 85, 86 -> AtmosphereMood.SNOW
      95, 96, 99 -> AtmosphereMood.THUNDER
      else -> if (isDay) AtmosphereMood.PARTLY_CLOUDY_DAY else AtmosphereMood.PARTLY_CLOUDY_NIGHT
    }
}
