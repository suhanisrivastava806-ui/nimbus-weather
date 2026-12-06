package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class OpenMeteoForecastResponse(
  val latitude: Double,
  val longitude: Double,
  val timezone: String? = null,
  val current: CurrentDto? = null,
  val hourly: HourlyDto? = null,
  val daily: DailyDto? = null,
)

@JsonClass(generateAdapter = true)
data class CurrentDto(
  val time: String = "",
  @param:Json(name = "temperature_2m") val temperature2m: Double = 0.0,
  @param:Json(name = "relative_humidity_2m") val relativeHumidity2m: Int = 0,
  @param:Json(name = "apparent_temperature") val apparentTemperature: Double = 0.0,
  @param:Json(name = "is_day") val isDay: Int = 1,
  @param:Json(name = "weather_code") val weatherCode: Int = 0,
  @param:Json(name = "pressure_msl") val pressureMsl: Double = 1013.0,
  @param:Json(name = "wind_speed_10m") val windSpeed10m: Double = 0.0,
  @param:Json(name = "wind_direction_10m") val windDirection10m: Int = 0,
  @param:Json(name = "uv_index") val uvIndex: Double = 0.0,
)

@JsonClass(generateAdapter = true)
data class HourlyDto(
  val time: List<String> = emptyList(),
  @param:Json(name = "temperature_2m") val temperature2m: List<Double> = emptyList(),
  @param:Json(name = "weather_code") val weatherCode: List<Int> = emptyList(),
  @param:Json(name = "precipitation_probability") val precipitationProbability: List<Int?> = emptyList(),
  @param:Json(name = "is_day") val isDay: List<Int> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class DailyDto(
  val time: List<String> = emptyList(),
  @param:Json(name = "weather_code") val weatherCode: List<Int> = emptyList(),
  @param:Json(name = "temperature_2m_max") val temperature2mMax: List<Double> = emptyList(),
  @param:Json(name = "temperature_2m_min") val temperature2mMin: List<Double> = emptyList(),
  @param:Json(name = "uv_index_max") val uvIndexMax: List<Double> = emptyList(),
  @param:Json(name = "precipitation_probability_max")
  val precipitationProbabilityMax: List<Int?> = emptyList(),
  @param:Json(name = "wind_speed_10m_max") val windSpeed10mMax: List<Double> = emptyList(),
  val sunrise: List<String> = emptyList(),
  val sunset: List<String> = emptyList(),
  @param:Json(name = "relative_humidity_2m_mean") val relativeHumidity2mMean: List<Int?> = emptyList(),
  @param:Json(name = "pressure_msl_mean") val pressureMslMean: List<Double?> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class GeocodingSearchResponse(
  val results: List<GeocodingResultDto>? = null,
)

@JsonClass(generateAdapter = true)
data class GeocodingResultDto(
  val id: Long = 0L,
  val name: String = "",
  val latitude: Double = 0.0,
  val longitude: Double = 0.0,
  val country: String? = null,
  val admin1: String? = null,
)
