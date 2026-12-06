package com.example.data.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.example.model.WeatherLocation
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import java.util.Locale
import kotlin.coroutines.resume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

class LocationProvider(private val context: Context) {

  fun hasCoarseLocationPermission(): Boolean {
    return ContextCompat.checkSelfPermission(
      context,
      Manifest.permission.ACCESS_COARSE_LOCATION,
    ) == PackageManager.PERMISSION_GRANTED
  }

  @SuppressLint("MissingPermission")
  suspend fun getCurrentWeatherLocation(): WeatherLocation? {
    if (!hasCoarseLocationPermission()) return null

    val location =
      withTimeoutOrNull(7000L) { fetchFusedLocation() } ?: fetchSystemLastKnownLocation()
        ?: return null

    return resolveLocationDetails(location.latitude, location.longitude)
  }

  @SuppressLint("MissingPermission")
  private suspend fun fetchFusedLocation(): Location? =
    suspendCancellableCoroutine { cont ->
      runCatching {
          val fusedClient = LocationServices.getFusedLocationProviderClient(context)
          val cts = CancellationTokenSource()
          cont.invokeOnCancellation { cts.cancel() }

          fusedClient
            .getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, cts.token)
            .addOnSuccessListener { loc ->
              if (loc != null) {
                if (cont.isActive) cont.resume(loc)
              } else {
                fusedClient.lastLocation
                  .addOnSuccessListener { lastLoc ->
                    if (cont.isActive) cont.resume(lastLoc)
                  }
                  .addOnFailureListener { if (cont.isActive) cont.resume(null) }
              }
            }
            .addOnFailureListener {
              fusedClient.lastLocation
                .addOnSuccessListener { lastLoc ->
                  if (cont.isActive) cont.resume(lastLoc)
                }
                .addOnFailureListener { if (cont.isActive) cont.resume(null) }
            }
        }
        .onFailure { if (cont.isActive) cont.resume(null) }
    }

  @SuppressLint("MissingPermission")
  private fun fetchSystemLastKnownLocation(): Location? {
    val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
    val providers = lm.getProviders(true)
    var best: Location? = null
    for (provider in providers) {
      val loc = runCatching { lm.getLastKnownLocation(provider) }.getOrNull() ?: continue
      if (best == null || loc.time > best.time) {
        best = loc
      }
    }
    return best
  }

  private suspend fun resolveLocationDetails(lat: Double, lon: Double): WeatherLocation =
    withContext(Dispatchers.IO) {
      var cityName = "Current Location"
      var region = ""
      var country = ""

      runCatching {
        if (Geocoder.isPresent()) {
          val geocoder = Geocoder(context, Locale.getDefault())
          val addresses =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
              suspendCancellableCoroutine { cont ->
                geocoder.getFromLocation(lat, lon, 1) { list ->
                  if (cont.isActive) cont.resume(list)
                }
              }
            } else {
              @Suppress("DEPRECATION") geocoder.getFromLocation(lat, lon, 1)
            }
          val first = addresses?.firstOrNull()
          if (first != null) {
            cityName =
              first.locality
                ?: first.subAdminArea
                ?: first.adminArea
                ?: "Current Location"
            region = first.adminArea.orEmpty()
            country = first.countryName.orEmpty()
          }
        }
      }

      WeatherLocation(
        id = WeatherLocation.keyFor(lat, lon),
        name = cityName,
        region = region,
        country = country,
        latitude = lat,
        longitude = lon,
        isCurrentLocation = true,
      )
    }
}
