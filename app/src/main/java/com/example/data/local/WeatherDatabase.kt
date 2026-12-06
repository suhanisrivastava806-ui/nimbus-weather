package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "cached_weather")
data class CachedWeatherEntity(
  @PrimaryKey val locationKey: String,
  val cityName: String,
  val region: String,
  val country: String,
  val latitude: Double,
  val longitude: Double,
  val isCurrentLocation: Boolean,
  val forecastJson: String,
  val payloadBytes: Int,
  val fetchedAtMillis: Long,
  val hasHourly: Boolean,
)

@Entity(tableName = "saved_cities")
data class SavedCityEntity(
  @PrimaryKey val locationKey: String,
  val cityName: String,
  val region: String,
  val country: String,
  val latitude: Double,
  val longitude: Double,
  val isCurrentLocation: Boolean,
  val addedAtMillis: Long,
  val lastTempC: Double? = null,
  val lastWeatherCode: Int? = null,
)

@Dao
interface WeatherDao {
  @Query("SELECT * FROM cached_weather WHERE locationKey = :locationKey LIMIT 1")
  suspend fun getCachedWeather(locationKey: String): CachedWeatherEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertCachedWeather(entity: CachedWeatherEntity)

  @Query("SELECT * FROM saved_cities ORDER BY isCurrentLocation DESC, addedAtMillis DESC")
  fun observeSavedCities(): Flow<List<SavedCityEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertSavedCity(city: SavedCityEntity)

  @Query("DELETE FROM saved_cities WHERE locationKey = :locationKey")
  suspend fun deleteSavedCity(locationKey: String)

  @Query("DELETE FROM saved_cities WHERE isCurrentLocation = 1")
  suspend fun clearCurrentLocationEntry()

  @Query("DELETE FROM cached_weather")
  suspend fun clearAllCache()
}

@Database(
  entities = [CachedWeatherEntity::class, SavedCityEntity::class],
  version = 1,
  exportSchema = false,
)
abstract class WeatherDatabase : RoomDatabase() {
  abstract fun weatherDao(): WeatherDao

  companion object {
    @Volatile private var instance: WeatherDatabase? = null

    fun getInstance(context: Context): WeatherDatabase =
      instance
        ?: synchronized(this) {
          instance
            ?: Room.databaseBuilder(
                context.applicationContext,
                WeatherDatabase::class.java,
                "nimbus_weather.db",
              )
              .build()
              .also { instance = it }
        }
  }
}
