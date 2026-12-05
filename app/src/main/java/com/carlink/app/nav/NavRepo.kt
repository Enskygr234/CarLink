package com.carlink.app.nav

import android.content.Context
import android.location.Location
import android.os.SystemClock
import android.speech.tts.TextToSpeech
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.osmdroid.util.GeoPoint
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import kotlin.math.roundToInt

data class Place(val name: String, val detail: String, val lat: Double, val lon: Double)

data class Step(
    val lat: Double,
    val lon: Double,
    val text: String,
    /** Ok yönü (derece): 0 düz, -90 sol, 90 sağ, 180 U dönüşü */
    val angle: Float,
    /** Bu manevradan sonraki manevraya kadar olan mesafe (m) */
    val distance: Double,
    val isArrive: Boolean
)

/**
 * Navigasyon: OpenStreetMap verisi.
 * Adres arama: Nominatim. Rota ve dönüş adımları: OSRM.
 * Sesli yönlendirme: Android'in Türkçe metin okuma motoru.
 */
object NavRepo {
    private const val UA = "CarLink/0.3 (Android teyp uygulamasi)"

    var results by mutableStateOf<List<Place>>(emptyList())
        private set
    var searching by mutableStateOf(false)
        private set
    var routing by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)

    var destination by mutableStateOf<Place?>(null)
        private set
    var route by mutableStateOf<List<GeoPoint>>(emptyList())
        private set
    var navigating by mutableStateOf(false)
        private set
    var stepIdx by mutableStateOf(0)
        private set
    var distToNextM by mutableStateOf(0.0)
        private set
    var remainingM by mutableStateOf(0.0)
        private set
    var remainingS by mutableStateOf(0.0)
        private set

    private var steps: List<Step> = emptyList()
    val nextStep: Step? get() = steps.getOrNull(stepIdx)

    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private val announced = mutableSetOf<String>()
    private var lastReroute = 0L
    private var speedMps = 13.0
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    fun init(context: Context) {
        if (tts != null) return
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale("tr", "TR")
                ttsReady = true
            }
        }
    }

    fun speak(text: String) {
        if (ttsReady) tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "carlink-nav")
    }

    // ---------------- Arama ----------------

    fun search(query: String, near: Location?) {
        if (query.isBlank()) return
        scope.launch {
            searching = true; error = null
            try {
                results = withContext(Dispatchers.IO) { nominatim(query, near) }
                if (results.isEmpty()) error = "Sonuç bulunamadı"
            } catch (e: Exception) {
                error = "Arama yapılamadı. İnternet bağlantısını kontrol et."
            } finally {
                searching = false
            }
        }
    }

    fun clearResults() { results = emptyList() }

    private fun nominatim(q: String, near: Location?): List<Place> {
        var url = "https://nominatim.openstreetmap.org/search?format=jsonv2&limit=6&accept-language=tr&countrycodes=tr&q=" +
            URLEncoder.encode(q, "UTF-8")
        if (near != null) {
            url += String.format(
                Locale.US, "&viewbox=%.4f,%.4f,%.4f,%.4f",
                near.longitude - 0.6, near.latitude + 0.6, near.longitude + 0.6, near.latitude - 0.6
            )
        }
        val arr = JSONArray(httpGet(url))
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            val display = o.optString("display_name")
            Place(
                name = o.optString("name").ifBlank { display.substringBefore(",") },
                detail = display,
                lat = o.getString("lat").toDouble(),
                lon = o.getString("lon").toDouble()
            )
        }
    }

    // ---------------- Rota ----------------

    fun startTo(place: Place, from: Location?) {
        if (from == null) {
            error = "Konum bekleniyor. GPS sinyali gelince tekrar dene."
            return
        }
        destination = place
        results = emptyList()
        scope.launch { computeRoute(from, announceStart = true) }
    }

    fun stop() {
        navigating = false
        destination = null
        route = emptyList()
        steps = emptyList()
        stepIdx = 0
        announced.clear()
    }

    private suspend fun computeRoute(from: Location, announceStart: Boolean) {
        val dest = destination ?: return
        routing = true; error = null
        try {
            val url = String.format(
                Locale.US,
                "https://router.project-osrm.org/route/v1/driving/%.6f,%.6f;%.6f,%.6f?overview=full&geometries=geojson&steps=true",
                from.longitude, from.latitude, dest.lon, dest.lat
            )
            val json = withContext(Dispatchers.IO) { JSONObject(httpGet(url)) }
            val r = json.getJSONArray("routes").getJSONObject(0)
            val coords = r.getJSONObject("geometry").getJSONArray("coordinates")
            route = (0 until coords.length()).map {
                val c = coords.getJSONArray(it)
                GeoPoint(c.getDouble(1), c.getDouble(0))
            }
            val total = r.getDouble("distance")
            val dur = r.getDouble("duration")
            if (total > 0 && dur > 0) speedMps = total / dur
            val js = r.getJSONArray("legs").getJSONObject(0).getJSONArray("steps")
            steps = (0 until js.length()).map { parseStep(js.getJSONObject(it)) }
            stepIdx = if (steps.size > 1) 1 else 0
            announced.clear()
            navigating = true
            remainingM = total; remainingS = dur
            if (announceStart) {
                speak("Rota hazır. ${formatDistanceSpoken(total)}, yaklaşık ${(dur / 60).roundToInt()} dakika.")
            }
            onLocation(from)
        } catch (e: Exception) {
            error = "Rota bulunamadı. İnternet bağlantısını kontrol et."
        } finally {
            routing = false
        }
    }

    private fun parseStep(o: JSONObject): Step {
        val m = o.getJSONObject("maneuver")
        val loc = m.getJSONArray("location")
        val type = m.optString("type")
        val mod = m.optString("modifier")
        val exit = m.optInt("exit", 0)
        val name = o.optString("name")
        val angle = when (mod) {
            "left" -> -90f; "right" -> 90f
            "slight left" -> -45f; "slight right" -> 45f
            "sharp left" -> -135f; "sharp right" -> 135f
            "uturn" -> 180f
            else -> 0f
        }
        val dir = when (mod) {
            "left" -> "sola dön"; "right" -> "sağa dön"
            "slight left" -> "hafif sola dön"; "slight right" -> "hafif sağa dön"
            "sharp left" -> "keskin sola dön"; "sharp right" -> "keskin sağa dön"
            "uturn" -> "U dönüşü yap"
            else -> "düz devam et"
        }
        val text = when (type) {
            "arrive" -> "Varış noktası"
            "depart" -> "Yola çık"
            "roundabout", "rotary", "roundabout turn" ->
                if (exit > 0) "Dönel kavşaktan $exit. çıkışı kullan" else "Dönel kavşağa gir"
            "fork" -> if (mod.contains("left")) "Yol ayrımında soldan devam et" else "Yol ayrımında sağdan devam et"
            "merge" -> "Yola katıl"
            "on ramp" -> "Bağlantı yoluna gir"
            "off ramp" -> if (mod.contains("left")) "Soldaki çıkışı kullan" else "Sağdaki çıkışı kullan"
            "end of road" -> "Yolun sonunda " + dir
            else -> dir.replaceFirstChar { it.uppercase() }
        }.replaceFirstChar { it.uppercase() }
        val full = if (name.isNotBlank() && type != "arrive") "$text · $name" else text
        return Step(loc.getDouble(1), loc.getDouble(0), full, angle, o.optDouble("distance", 0.0), type == "arrive")
    }

    // ---------------- Canlı takip ----------------

    fun onLocation(loc: Location) {
        if (!navigating) return
        val st = steps.getOrNull(stepIdx) ?: return
        val d = dist(loc.latitude, loc.longitude, st.lat, st.lon)

        if (st.isArrive && d < 35) {
            speak("Varış noktasına ulaştınız.")
            navigating = false
            return
        }
        if (d < 25 && stepIdx < steps.size - 1) {
            stepIdx++
            onLocation(loc)
            return
        }

        distToNextM = d
        var rest = 0.0
        for (i in stepIdx until steps.size) rest += steps[i].distance
        remainingM = d + rest
        remainingS = remainingM / speedMps

        // Sesli yönlendirme
        val spoken = st.text.substringBefore(" · ")
        if (d in 150.0..450.0 && announced.add("$stepIdx-far")) {
            speak("${formatDistanceSpoken(d)} sonra, $spoken")
        } else if (d < 60 && announced.add("$stepIdx-near")) {
            speak(spoken)
        }

        // Rotadan çıktıysa yeniden hesapla
        val off = route.minOfOrNull { dist(loc.latitude, loc.longitude, it.latitude, it.longitude) } ?: 0.0
        val now = SystemClock.elapsedRealtime()
        if (off > 70 && now - lastReroute > 15_000 && !routing) {
            lastReroute = now
            speak("Rota yeniden hesaplanıyor")
            scope.launch { computeRoute(loc, announceStart = false) }
        }
    }

    // ---------------- Yardımcılar ----------------

    private fun dist(la1: Double, lo1: Double, la2: Double, lo2: Double): Double {
        val r = FloatArray(1)
        Location.distanceBetween(la1, lo1, la2, lo2, r)
        return r[0].toDouble()
    }

    fun formatDistance(m: Double): String =
        if (m < 1000) "${((m / 10).roundToInt() * 10)} m"
        else String.format(Locale("tr"), "%.1f km", m / 1000)

    private fun formatDistanceSpoken(m: Double): String =
        if (m < 1000) "${((m / 50).roundToInt() * 50).coerceAtLeast(50)} metre"
        else String.format(Locale("tr"), "%.1f kilometre", m / 1000)

    private fun httpGet(url: String): String {
        val c = (URL(url).openConnection() as HttpURLConnection).apply {
            setRequestProperty("User-Agent", UA)
            connectTimeout = 10_000
            readTimeout = 15_000
        }
        try {
            return c.inputStream.bufferedReader().use { it.readText() }
        } finally {
            c.disconnect()
        }
    }
}
