package com.example.data.remote

import com.squareup.moshi.Moshi
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query

interface OpenMeteoForecastService {
  @GET("v1/forecast")
  suspend fun getForecast(
    @Query("latitude") latitude: Double,
    @Query("longitude") longitude: Double,
    @Query("current")
    current: String =
      "temperature_2m,relative_humidity_2m,apparent_temperature,is_day,weather_code,pressure_msl,wind_speed_10m,wind_direction_10m,uv_index",
    @Query("daily")
    daily: String =
      "weather_code,temperature_2m_max,temperature_2m_min,uv_index_max,precipitation_probability_max,wind_speed_10m_max,sunrise,sunset,relative_humidity_2m_mean,pressure_msl_mean",
    @Query("hourly") hourly: String? = null,
    @Query("forecast_days") forecastDays: Int = 14,
    @Query("forecast_hours") forecastHours: Int? = null,
    @Query("timezone") timezone: String = "auto",
  ): OpenMeteoForecastResponse
}

interface OpenMeteoGeocodingService {
  @GET("v1/search")
  suspend fun searchLocations(
    @Query("name") query: String,
    @Query("count") count: Int = 8,
    @Query("language") language: String = "en",
    @Query("format") format: String = "json",
  ): GeocodingSearchResponse
}

class PayloadMeasuringInterceptor : Interceptor {
  private val lastBytes = AtomicInteger(0)

  fun consumeLastPayloadBytes(): Int = lastBytes.getAndSet(0)

  override fun intercept(chain: Interceptor.Chain): Response {
    val response = chain.proceed(chain.request())
    val body = response.peekBody(Long.MAX_VALUE)
    val bytesCount = body.bytes().size
    lastBytes.set(bytesCount)
    return response
  }
}

object OpenMeteoClient {
  val moshi: Moshi = Moshi.Builder().build()
  val payloadInterceptor = PayloadMeasuringInterceptor()

  private val okHttpClient: OkHttpClient =
    OkHttpClient.Builder()
      .connectTimeout(12, TimeUnit.SECONDS)
      .readTimeout(12, TimeUnit.SECONDS)
      .addInterceptor(payloadInterceptor)
      .build()

  val forecastService: OpenMeteoForecastService =
    Retrofit.Builder()
      .baseUrl("https://api.open-meteo.com/")
      .client(okHttpClient)
      .addConverterFactory(MoshiConverterFactory.create(moshi))
      .build()
      .create(OpenMeteoForecastService::class.java)

  val geocodingService: OpenMeteoGeocodingService =
    Retrofit.Builder()
      .baseUrl("https://geocoding-api.open-meteo.com/")
      .client(okHttpClient)
      .addConverterFactory(MoshiConverterFactory.create(moshi))
      .build()
      .create(OpenMeteoGeocodingService::class.java)
}
