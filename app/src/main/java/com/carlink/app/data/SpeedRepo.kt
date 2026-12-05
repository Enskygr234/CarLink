package com.carlink.app.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import kotlin.math.roundToInt

/**
 * GPS ile hız ve yolculuk takibi.
 * Hız: Location.speed (m/s) -> km/h
 * Yolculuk: art arda gelen konumlar arası mesafe toplanır.
 */
object SpeedRepo {
    var speedKmh by mutableStateOf(0)
        private set
    var avgKmh by mutableStateOf(0)
        private set
    var tripKm by mutableStateOf(0.0)
        private set
    var tripMinutes by mutableStateOf(0)
        private set
    var hasFix by mutableStateOf(false)
        private set
    var lastLocation by mutableStateOf<Location?>(null)
        private set

    private var started = false
    private var last: Location? = null
    private var distanceM = 0.0
    private var movingMs = 0L
    private var tripStart = 0L
    private var lastFixTime = 0L

    private val listener = object : LocationListener {
        override fun onLocationChanged(loc: Location) = onLocation(loc)
        @Deprecated("Eski Android sürümleri için gerekli")
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
        override fun onProviderEnabled(provider: String) {}
        override fun onProviderDisabled(provider: String) { hasFix = false }
    }

    @SuppressLint("MissingPermission")
    fun start(context: Context) {
        if (started) return
        val granted = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) return
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return
        try {
            if (lm.allProviders.contains(LocationManager.GPS_PROVIDER)) {
                lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000L, 0f, listener, Looper.getMainLooper())
            }
            // GPS yoksa ağ konumu ile en azından hava durumu için konum alınır
            if (lm.allProviders.contains(LocationManager.NETWORK_PROVIDER)) {
                lm.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 60_000L, 100f, listener, Looper.getMainLooper())
            }
            tripStart = SystemClock.elapsedRealtime()
            started = true
        } catch (e: Exception) {
            // Konum servisi yoksa sessizce geç
        }
    }

    private fun onLocation(loc: Location) {
        lastLocation = loc
        if (loc.provider != LocationManager.GPS_PROVIDER) return
        com.carlink.app.nav.NavRepo.onLocation(loc)

        val now = SystemClock.elapsedRealtime()
        hasFix = true
        val kmh = if (loc.hasSpeed()) loc.speed * 3.6f else 0f
        speedKmh = if (kmh < 2f) 0 else kmh.roundToInt()

        val prev = last
        if (prev != null && loc.accuracy < 30f) {
            val d = prev.distanceTo(loc)
            // Dururken GPS titremesini sayma
            if (kmh >= 3f && d < 200f) {
                distanceM += d
                movingMs += now - lastFixTime
            }
        }
        if (loc.accuracy < 30f) last = loc
        lastFixTime = now

        tripKm = distanceM / 1000.0
        tripMinutes = ((now - tripStart) / 60_000L).toInt()
        avgKmh = if (movingMs > 10_000L) ((distanceM / 1000.0) / (movingMs / 3_600_000.0)).roundToInt() else 0
    }

    fun resetTrip() {
        distanceM = 0.0
        movingMs = 0L
        tripStart = SystemClock.elapsedRealtime()
        tripKm = 0.0
        tripMinutes = 0
        avgKmh = 0
    }
}
