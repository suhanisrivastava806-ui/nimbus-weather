package com.example.data

import com.example.data.local.CachedWeatherEntity
import com.example.data.local.SavedCityEntity
import com.example.data.local.WeatherDao
import com.example.data.local.WeatherPreferences
import com.example.data.remote.OpenMeteoClient
import com.example.data.remote.OpenMeteoForecastResponse
import com.example.data.remote.OpenMeteoForecastService
import com.example.data.remote.OpenMeteoGeocodingService
import com.example.data.remote.PayloadMeasuringInterceptor
import com.example.model.CurrentWeather
import com.example.model.DailyForecast
import com.example.model.DataSaverConfig
import com.example.model.HourlyPoint
import com.example.model.WeatherLocation
import com.example.model.WeatherReport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class WeatherRepository(
  private val weatherDao: WeatherDao,
  private val preferences: WeatherPreferences,
  private val forecastService: OpenMeteoForecastService = OpenMeteoClient.forecastService,
  private val geocodingService: OpenMeteoGeocodingService = OpenMeteoClient.geocodingService,
  private val payloadInterceptor: PayloadMeasuringInterceptor = OpenMeteoClient.payloadInterceptor,
) {
  companion object {
    // Baseline full 14-day + 336-hour uncompressed payload size (~19 KB) used to compute savings.
    private const val STANDARD_FULL_PAYLOAD_ESTIMATE_BYTES = 19_200

    val DEFAULT_FALLBACK_LOCATION =
      WeatherLocation(
        id = WeatherLocation.keyFor(51.5072, -0.1276),
        name = "London",
        region = "Greater London",
        country = "United Kingdom",
        latitude = 51.5072,
        longitude = -0.1276,
        isCurrentLocation = false,
      )
  }

  private val forecastAdapter = OpenMeteoClient.moshi.adapter(OpenMeteoForecastResponse::class.java)

  fun observeSavedCities(): Flow<List<SavedCityEntity>> = weatherDao.observeSavedCities()

  suspend fun getLastKnownLocationFromDb(activeKey: String?): WeatherLocation? =
    withContext(Dispatchers.IO) {
      if (!activeKey.isNullOrBlank()) {
        weatherDao.getCachedWeather(activeKey)?.let { cached ->
          return@withContext WeatherLocation(
            id = cached.locationKey,
            name = cached.cityName,
            region = cached.region,
            country = cached.country,
            latitude = cached.latitude,
            longitude = cached.longitude,
            isCurrentLocation = cached.isCurrentLocation,
          )
        }
      }
      null
    }

  suspend fun loadWeather(
    location: WeatherLocation,
    dataSaver: DataSaverConfig,
    forceRefresh: Boolean = false,
  ): Result<WeatherReport> =
    withContext(Dispatchers.IO) {
      val now = System.currentTimeMillis()
      val ttlMillis = dataSaver.cacheTtlMinutes * 60_000L
      val wantsHourly = !dataSaver.enabled || dataSaver.fetchHourlyForecast
      val cached = weatherDao.getCachedWeather(location.id)

      val cacheIsFresh =
        cached != null &&
          (now - cached.fetchedAtMillis) < ttlMillis &&
          (!wantsHourly || cached.hasHourly)

      if (!forceRefresh && cacheIsFresh && cached != null) {
        val parsed = runCatching { forecastAdapter.fromJson(cached.forecastJson) }.getOrNull()
        if (parsed != null) {
          preferences.recordTransferMetrics(
            networkBytes = 0,
            estimatedBytesSaved =
              if (dataSaver.enabled) STANDARD_FULL_PAYLOAD_ESTIMATE_BYTES else cached.payloadBytes,
          )
          val report =
            mapToReport(
              response = parsed,
              location = location,
              fetchedAtMillis = cached.fetchedAtMillis,
              payloadBytes = cached.payloadBytes,
              fromCache = true,
              isStaleFallback = false,
              dataSaverActive = dataSaver.enabled,
            )
          persistCityMetadata(location, report.current)
          return@withContext Result.success(report)
        }
      }

      return@withContext try {
        val hourlyQuery =
          if (wantsHourly) "temperature_2m,weather_code,precipitation_probability,is_day" else null
        val forecastHours = if (wantsHourly) 24 else null

        payloadInterceptor.consumeLastPayloadBytes()
        val response =
          forecastService.getForecast(
            latitude = location.latitude,
            longitude = location.longitude,
            hourly = hourlyQuery,
            forecastDays = 14,
            forecastHours = forecastHours,
          )
        val rawBytes = payloadInterceptor.consumeLastPayloadBytes().coerceAtLeast(512)
        val json = forecastAdapter.toJson(response)

        weatherDao.upsertCachedWeather(
          CachedWeatherEntity(
            locationKey = location.id,
            cityName = location.name,
            region = location.region,
            country = location.country,
            latitude = location.latitude,
            longitude = location.longitude,
            isCurrentLocation = location.isCurrentLocation,
            forecastJson = json,
            payloadBytes = rawBytes,
            fetchedAtMillis = now,
            hasHourly = wantsHourly,
          )
        )

        val savedEstimate =
          (STANDARD_FULL_PAYLOAD_ESTIMATE_BYTES - rawBytes).coerceAtLeast(0)
        preferences.recordTransferMetrics(
          networkBytes = rawBytes,
          estimatedBytesSaved = savedEstimate,
        )
        preferences.setActiveLocationKey(location.id)

        val report =
          mapToReport(
            response = response,
            location = location,
            fetchedAtMillis = now,
            payloadBytes = rawBytes,
            fromCache = false,
            isStaleFallback = false,
            dataSaverActive = dataSaver.enabled,
          )
        persistCityMetadata(location, report.current)
        Result.success(report)
      } catch (e: Exception) {
        if (cached != null) {
          val parsed = runCatching { forecastAdapter.fromJson(cached.forecastJson) }.getOrNull()
          if (parsed != null) {
            val report =
              mapToReport(
                response = parsed,
                location = location,
                fetchedAtMillis = cached.fetchedAtMillis,
                payloadBytes = cached.payloadBytes,
                fromCache = true,
                isStaleFallback = true,
                dataSaverActive = dataSaver.enabled,
              )
            return@withContext Result.success(report)
          }
        }
        Result.failure(e)
      }
    }

  suspend fun searchCities(query: String): Result<List<WeatherLocation>> =
    withContext(Dispatchers.IO) {
      val trimmed = query.trim()
      if (trimmed.length < 2) return@withContext Result.success(emptyList())
      return@withContext try {
        val response = geocodingService.searchLocations(query = trimmed, count = 8)
        val locations =
          (response.results ?: emptyList()).map { dto ->
            WeatherLocation(
              id = WeatherLocation.keyFor(dto.latitude, dto.longitude),
              name = dto.name,
              region = dto.admin1.orEmpty(),
              country = dto.country.orEmpty(),
              latitude = dto.latitude,
              longitude = dto.longitude,
              isCurrentLocation = false,
            )
          }
        Result.success(locations)
      } catch (e: Exception) {
        Result.failure(e)
      }
    }

  suspend fun removeSavedCity(locationKey: String) {
    withContext(Dispatchers.IO) { weatherDao.deleteSavedCity(locationKey) }
  }

  suspend fun clearCache() {
    withContext(Dispatchers.IO) { weatherDao.clearAllCache() }
  }

  private suspend fun persistCityMetadata(location: WeatherLocation, current: CurrentWeather) {
    if (location.isCurrentLocation) {
      weatherDao.clearCurrentLocationEntry()
    }
    weatherDao.upsertSavedCity(
      SavedCityEntity(
        locationKey = location.id,
        cityName = location.name,
        region = location.region,
        country = location.country,
        latitude = location.latitude,
        longitude = location.longitude,
        isCurrentLocation = location.isCurrentLocation,
        addedAtMillis = System.currentTimeMillis(),
        lastTempC = current.temperatureC,
        lastWeatherCode = current.weatherCode,
      )
    )
  }

  private fun mapToReport(
    response: OpenMeteoForecastResponse,
    location: WeatherLocation,
    fetchedAtMillis: Long,
    payloadBytes: Int,
    fromCache: Boolean,
    isStaleFallback: Boolean,
    dataSaverActive: Boolean,
  ): WeatherReport {
    val c = response.current
    val current =
      CurrentWeather(
        temperatureC = c?.temperature2m ?: 0.0,
        feelsLikeC = c?.apparentTemperature ?: c?.temperature2m ?: 0.0,
        humidityPercent = c?.relativeHumidity2m ?: 0,
        windSpeedKmh = c?.windSpeed10m ?: 0.0,
        windDirectionDeg = c?.windDirection10m ?: 0,
        uvIndex = c?.uvIndex ?: 0.0,
        pressureHpa = c?.pressureMsl ?: 1013.0,
        weatherCode = c?.weatherCode ?: 0,
        isDay = (c?.isDay ?: 1) == 1,
        observedTimeIso = c?.time.orEmpty(),
      )

    val hourlyDto = response.hourly
    val hourlyList =
      if (hourlyDto != null) {
        hourlyDto.time.indices.map { i ->
          HourlyPoint(
            timeIso = hourlyDto.time.getOrElse(i) { "" },
            temperatureC = hourlyDto.temperature2m.getOrElse(i) { 0.0 },
            weatherCode = hourlyDto.weatherCode.getOrElse(i) { 0 },
            precipitationProbability = hourlyDto.precipitationProbability.getOrNull(i) ?: 0,
            isDay = (hourlyDto.isDay.getOrElse(i) { 1 }) == 1,
          )
        }
      } else {
        emptyList()
      }

    val d = response.daily
    val dailyList =
      if (d != null) {
        d.time.indices.map { i ->
          DailyForecast(
            dateIso = d.time.getOrElse(i) { "" },
            weatherCode = d.weatherCode.getOrElse(i) { 0 },
            tempMaxC = d.temperature2mMax.getOrElse(i) { 0.0 },
            tempMinC = d.temperature2mMin.getOrElse(i) { 0.0 },
            uvIndexMax = d.uvIndexMax.getOrElse(i) { 0.0 },
            precipitationProbabilityMax = d.precipitationProbabilityMax.getOrNull(i) ?: 0,
            windSpeedMaxKmh = d.windSpeed10mMax.getOrElse(i) { 0.0 },
            sunriseIso = d.sunrise.getOrElse(i) { "" },
            sunsetIso = d.sunset.getOrElse(i) { "" },
            humidityMeanPercent = d.relativeHumidity2mMean.getOrNull(i) ?: current.humidityPercent,
            pressureMeanHpa = d.pressureMslMean.getOrNull(i) ?: current.pressureHpa,
          )
        }
      } else {
        emptyList()
      }

    return WeatherReport(
      location = location,
      current = current,
      hourly = hourlyList,
      daily14 = dailyList,
      fetchedAtMillis = fetchedAtMillis,
      payloadBytes = payloadBytes,
      fromCache = fromCache,
      isStaleFallback = isStaleFallback,
      dataSaverActive = dataSaverActive,
    )
  }
}
