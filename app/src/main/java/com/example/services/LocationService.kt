package com.example.services

import android.annotation.SuppressLint
import android.content.Context
import android.location.Geocoder
import android.location.Location
import com.example.data.local.TogoData
import com.example.data.model.TogoCity
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.tasks.await
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class LocationDetectionResult(
    val ville: String,
    val zone: String,
    val distanceKm: Double,
    val lat: Double,
    val lon: Double,
    val isExactGeocoder: Boolean,
    val isOutsideTogo: Boolean,
    val message: String
)

class LocationService(private val context: Context) {

    private val fusedLocationClient: FusedLocationProviderClient by lazy {
        LocationServices.getFusedLocationProviderClient(context)
    }

    @SuppressLint("MissingPermission")
    suspend fun getCurrentTogoLocation(): LocationDetectionResult? {
        return try {
            val cancellationTokenSource = CancellationTokenSource()
            val location: Location? = fusedLocationClient.getCurrentLocation(
                Priority.PRIORITY_BALANCED_POWER_ACCURACY,
                cancellationTokenSource.token
            ).await() ?: fusedLocationClient.lastLocation.await()

            if (location != null) {
                mapCoordinatesToTogoZone(location.latitude, location.longitude)
            } else {
                null
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun mapCoordinatesToTogoZone(lat: Double, lon: Double): LocationDetectionResult {
        // Check Togo bounding box approx: Lat 6.0 to 11.2, Lon -0.2 to 1.8
        val isOutsideTogo = lat < 5.8 || lat > 11.3 || lon < -0.3 || lon > 2.0

        var geocoderCityName: String? = null
        try {
            if (Geocoder.isPresent()) {
                val geocoder = Geocoder(context, Locale.FRENCH)
                @Suppress("DEPRECATION")
                val addresses = geocoder.getFromLocation(lat, lon, 1)
                if (!addresses.isNullOrEmpty()) {
                    val addr = addresses[0]
                    geocoderCityName = addr.locality ?: addr.subAdminArea ?: addr.adminArea
                }
            }
        } catch (e: Exception) {
            // Fallback to nearest city distance calculation
        }

        // Find closest city in Togo database
        var closestCity: TogoCity = TogoData.TOGO_CITIES.first()
        var minDistance = Double.MAX_VALUE

        for (city in TogoData.TOGO_CITIES) {
            val dist = haversineDistanceKm(lat, lon, city.lat, city.lon)
            if (dist < minDistance) {
                minDistance = dist
                closestCity = city
            }
        }

        val displayCity = geocoderCityName ?: closestCity.ville
        val msg = if (isOutsideTogo) {
            "Alerte : Position hors des frontières du Togo. Zone la plus proche : ${closestCity.zone} (${closestCity.ville}, ${minDistance.toInt()} km)"
        } else {
            "Position détectée : $displayCity (Zone ${closestCity.zone})"
        }

        return LocationDetectionResult(
            ville = displayCity,
            zone = closestCity.zone,
            distanceKm = minDistance,
            lat = lat,
            lon = lon,
            isExactGeocoder = geocoderCityName != null,
            isOutsideTogo = isOutsideTogo,
            message = msg
        )
    }

    private fun haversineDistanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val earthRadiusKm = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
                sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return earthRadiusKm * c
    }
}
