package com.example

import com.example.model.AtmosphereMood
import com.example.model.PressureUnit
import com.example.model.TemperatureUnit
import com.example.model.WeatherFormatter
import com.example.model.WindUnit
import org.junit.Assert.assertEquals
import org.junit.Test

class WeatherFormatterTest {

  @Test
  fun `temperature formatting converts celsius and fahrenheit accurately`() {
    assertEquals("25°", WeatherFormatter.formatTemp(25.0, TemperatureUnit.CELSIUS))
    assertEquals("77°", WeatherFormatter.formatTemp(25.0, TemperatureUnit.FAHRENHEIT))
    assertEquals("32°F", WeatherFormatter.formatTempWithUnit(0.0, TemperatureUnit.FAHRENHEIT))
  }

  @Test
  fun `wind speed and cardinal directions format correctly`() {
    assertEquals("36 km/h", WeatherFormatter.formatWind(36.0, WindUnit.KMH))
    assertEquals("22 mph", WeatherFormatter.formatWind(36.0, WindUnit.MPH))
    assertEquals("10.0 m/s", WeatherFormatter.formatWind(36.0, WindUnit.MS))
    assertEquals("N", WeatherFormatter.windCardinal(0))
    assertEquals("NW", WeatherFormatter.windCardinal(315))
  }

  @Test
  fun `pressure and uv and humidity labels match thresholds`() {
    assertEquals("1013 hPa", WeatherFormatter.formatPressure(1013.2, PressureUnit.HPA))
    assertEquals("29.92 inHg", WeatherFormatter.formatPressure(1013.2, PressureUnit.INHG))
    assertEquals("Low", WeatherFormatter.uvCategory(2.0))
    assertEquals("High", WeatherFormatter.uvCategory(6.5))
    assertEquals("Extreme", WeatherFormatter.uvCategory(11.5))
    assertEquals("Comfortable", WeatherFormatter.humidityComfort(48))
    assertEquals("1.8 KB", WeatherFormatter.formatBytesCompact(1843))
    assertEquals(AtmosphereMood.THUNDER, WeatherFormatter.moodFor(95, isDay = true))
  }
}
