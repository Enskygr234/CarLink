package com.carlink.app.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.GnssStatus
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.annotation.RequiresApi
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

    /** Sinyali alınan uydu sayısı. Bilinmiyorsa null (Android 7'den eski teypler). */
    var satellites by mutableStateOf<Int?>(null)
        private set

    private const val FIX_TIMEOUT_MS = 6_000L
    private val handler = Handler(Looper.getMainLooper())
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
        override fun onProviderDisabled(provider: String) {
            if (provider == LocationManager.GPS_PROVIDER) loseFix()
        }
    }

    /** Tünel gibi yerlerde sinyal kesilince eski hız ekranda takılı kalmasın. */
    private val watchdog = object : Runnable {
        override fun run() {
            if (hasFix && SystemClock.elapsedRealtime() - lastFixTime > FIX_TIMEOUT_MS) loseFix()
            handler.postDelayed(this, 1000L)
        }
    }

    private fun loseFix() {
        hasFix = false
        speedKmh = 0
        // Sinyal dönünce aradaki boşluk yolculuk süresine sayılmasın
        last = null
    }

    @RequiresApi(24)
    @SuppressLint("MissingPermission")
    private fun watchSatellites(lm: LocationManager) {
        try {
            lm.registerGnssStatusCallback(object : GnssStatus.Callback() {
                override fun onSatelliteStatusChanged(status: GnssStatus) {
                    satellites = (0 until status.satelliteCount).count { status.getCn0DbHz(it) > 0f }
                }
                override fun onStopped() { satellites = 0 }
            }, handler)
        } catch (e: Exception) {
            // Bazı teypler uydu bilgisini vermez
        }
    }

    /** Ayarlar ekranı için GPS durumunun açıklaması. */
    fun gpsStatusText(context: Context): String {
        val granted = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) return "Konum izni verilmemiş. Uygulama ayarlarından izin ver"
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        val on = try {
            lm != null && lm.isProviderEnabled(LocationManager.GPS_PROVIDER)
        } catch (e: Exception) { false }
        if (!on) return "Konum kapalı ya da teypte GPS yok. Açmak için dokun"
        val n = satellites
        return when {
            hasFix -> "Çalışıyor ✓" + if (n != null) " · $n uydu" else ""
            n == null -> "Konum aranıyor. Açık havada birkaç dakika bekle"
            n == 0 -> "Uydu sinyali yok. Açık havada da böyleyse GPS antenini kontrol et"
            else -> "$n uydudan sinyal var, konum hesaplanıyor. Açık havada bekle"
        }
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
            handler.post(watchdog)
            if (Build.VERSION.SDK_INT >= 24) watchSatellites(lm)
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
