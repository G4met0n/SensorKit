package com.meatproxy.sensorkit.data.location

import android.annotation.SuppressLint
import android.content.Context
import android.location.GnssStatus
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import com.meatproxy.sensorkit.domain.model.GnssConstellation
import com.meatproxy.sensorkit.domain.model.GnssSnapshot
import com.meatproxy.sensorkit.domain.model.SatelliteSummary
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

interface GnssDataSource {
    fun observeGnss(): Flow<GnssSnapshot>
}

/**
 * 100% offline GNSS / GPS hardware receiver using LocationManager.GPS_PROVIDER and GnssStatus.
 * Never touches NETWORK_PROVIDER or cellular/Wi-Fi location services.
 * Must ONLY be collected after ACCESS_FINE_LOCATION / ACCESS_COARSE_LOCATION permission is granted.
 */
class AndroidGnssDataSource(
    private val context: Context
) : GnssDataSource {

    @SuppressLint("MissingPermission")
    override fun observeGnss(): Flow<GnssSnapshot> = callbackFlow {
        val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val mainHandler = Handler(Looper.getMainLooper())

        var current = GnssSnapshot(
            isProviderEnabled = runCatching {
                locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)
            }.getOrDefault(false)
        )
        trySend(current)

        val locationListener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                current = current.copy(
                    isProviderEnabled = true,
                    hasFix = true,
                    latitude = location.latitude,
                    longitude = location.longitude,
                    altitudeMeters = if (location.hasAltitude()) location.altitude else null,
                    speedMps = if (location.hasSpeed()) location.speed else null,
                    bearingDegrees = if (location.hasBearing()) location.bearing else null,
                    accuracyMeters = if (location.hasAccuracy()) location.accuracy else null,
                    fixTimestampMs = location.time
                )
                trySend(current)
            }

            override fun onProviderEnabled(provider: String) {
                if (provider == LocationManager.GPS_PROVIDER) {
                    current = current.copy(isProviderEnabled = true)
                    trySend(current)
                }
            }

            override fun onProviderDisabled(provider: String) {
                if (provider == LocationManager.GPS_PROVIDER) {
                    current = current.copy(isProviderEnabled = false)
                    trySend(current)
                }
            }

            @Deprecated("Deprecated in Android API")
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
        }

        val gnssCallback = object : GnssStatus.Callback() {
            override fun onSatelliteStatusChanged(status: GnssStatus) {
                val count = status.satelliteCount
                var usedCount = 0
                var cn0Sum = 0f
                var cn0Count = 0
                val grouped = mutableMapOf<GnssConstellation, Pair<Int, Int>>()

                for (i in 0 until count) {
                    val constellation = mapConstellation(status.getConstellationType(i))
                    val used = status.usedInFix(i)
                    if (used) usedCount++
                    val cn0 = status.getCn0DbHz(i)
                    if (cn0 > 0f) {
                        cn0Sum += cn0
                        cn0Count++
                    }
                    val prev = grouped[constellation] ?: (0 to 0)
                    grouped[constellation] = (prev.first + 1) to (prev.second + if (used) 1 else 0)
                }

                current = current.copy(
                    satellites = SatelliteSummary(
                        totalInView = count,
                        totalUsedInFix = usedCount,
                        byConstellation = grouped.toMap(),
                        averageCn0DbHz = if (cn0Count > 0) cn0Sum / cn0Count else 0f
                    )
                )
                trySend(current)
            }
        }

        try {
            if (locationManager.allProviders.contains(LocationManager.GPS_PROVIDER)) {
                locationManager.requestLocationUpdates(
                    LocationManager.GPS_PROVIDER,
                    1000L,
                    0f,
                    locationListener,
                    Looper.getMainLooper()
                )
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                locationManager.registerGnssStatusCallback(context.mainExecutor, gnssCallback)
            } else {
                @Suppress("DEPRECATION")
                locationManager.registerGnssStatusCallback(gnssCallback, mainHandler)
            }
        } catch (e: SecurityException) {
            close(e)
            return@callbackFlow
        } catch (e: IllegalArgumentException) {
            current = current.copy(isProviderEnabled = false)
            trySend(current)
        }

        awaitClose {
            runCatching { locationManager.removeUpdates(locationListener) }
            runCatching { locationManager.unregisterGnssStatusCallback(gnssCallback) }
        }
    }

    private fun mapConstellation(type: Int): GnssConstellation = when (type) {
        GnssStatus.CONSTELLATION_GPS -> GnssConstellation.GPS
        GnssStatus.CONSTELLATION_GLONASS -> GnssConstellation.GLONASS
        GnssStatus.CONSTELLATION_GALILEO -> GnssConstellation.GALILEO
        GnssStatus.CONSTELLATION_BEIDOU -> GnssConstellation.BEIDOU
        GnssStatus.CONSTELLATION_QZSS -> GnssConstellation.QZSS
        GnssStatus.CONSTELLATION_IRNSS -> GnssConstellation.IRNSS
        GnssStatus.CONSTELLATION_SBAS -> GnssConstellation.SBAS
        else -> GnssConstellation.OTHER
    }
}
