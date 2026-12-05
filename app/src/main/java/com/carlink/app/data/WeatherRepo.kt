package com.carlink.app.data

import android.content.Context
import android.location.Geocoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.math.roundToInt

data class Weather(val tempC: Int, val code: Int, val isDay: Boolean, val city: String)

/** Ücretsiz, anahtarsız Open-Meteo servisi ile hava durumu. */
object WeatherRepo {

    suspend fun load(context: Context, lat: Double, lon: Double): Weather? = withContext(Dispatchers.IO) {
        try {
            val url = URL(
                "https://api.open-meteo.com/v1/forecast?latitude=%.4f&longitude=%.4f&current=temperature_2m,weather_code,is_day"
                    .format(Locale.US, lat, lon)
            )
            val conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000
                readTimeout = 8000
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()
            val cur = JSONObject(body).getJSONObject("current")
            Weather(
                tempC = cur.getDouble("temperature_2m").roundToInt(),
                code = cur.getInt("weather_code"),
                isDay = cur.optInt("is_day", 1) == 1,
                city = cityName(context, lat, lon)
            )
        } catch (e: Exception) {
            null
        }
    }

    @Suppress("DEPRECATION")
    private fun cityName(context: Context, lat: Double, lon: Double): String = try {
        if (!Geocoder.isPresent()) "" else {
            val a = Geocoder(context, Locale("tr")).getFromLocation(lat, lon, 1)?.firstOrNull()
            a?.adminArea ?: a?.locality ?: a?.subAdminArea ?: ""
        }
    } catch (e: Exception) {
        ""
    }
}
