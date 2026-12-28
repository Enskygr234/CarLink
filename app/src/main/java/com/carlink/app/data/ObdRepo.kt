package com.carlink.app.data

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.UUID
import kotlin.coroutines.coroutineContext
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * ELM327 (Bluetooth) üzerinden OBD2 okuma.
 *
 * Akış: adaptöre RFCOMM ile bağlan -> AT komutlarıyla ayarla ->
 * protokolü otomatik bul (ATSP0; eski VAG araçlarda K-line, yenilerde CAN) ->
 * desteklenen PID'leri öğren -> döngüde oku.
 *
 * Yakıt tüketimi: MAF sensörü varsa doğrudan, yoksa MAP + devir + emme
 * havası sıcaklığından (speed-density) hesaplanır. Benzin için 14.7 hava/yakıt
 * oranı ve 745 g/L yoğunluk kullanılır.
 */
object ObdRepo {
    enum class Status { OFF, CONNECTING, CONNECTED, ERROR }

    private val SPP: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
    private const val AFR_PETROL = 14.7
    private const val PETROL_G_PER_L = 745.0
    private const val VOL_EFF = 0.85

    // ---- Arayüzün okuduğu durumlar ----
    var status by mutableStateOf(Status.OFF)
        private set
    var statusText by mutableStateOf("OBD2 adaptörü seçilmedi")
        private set
    var protocol by mutableStateOf("")
        private set

    var speed by mutableStateOf<Int?>(null)
        private set
    var rpm by mutableStateOf<Int?>(null)
        private set
    var coolant by mutableStateOf<Int?>(null)
        private set
    var load by mutableStateOf<Int?>(null)
        private set
    var throttle by mutableStateOf<Int?>(null)
        private set
    var intakeTemp by mutableStateOf<Int?>(null)
        private set
    var voltage by mutableStateOf<Float?>(null)
        private set
    var litersPer100 by mutableStateOf<Float?>(null)
        private set
    var litersPerHour by mutableStateOf<Float?>(null)
        private set

    var tripFuelL by mutableStateOf(0.0)
        private set
    var tripKm by mutableStateOf(0.0)
        private set
    val tripAvgL100: Float?
        get() = if (tripKm > 0.5) (tripFuelL / tripKm * 100).toFloat() else null

    /** null = henüz taranmadı */
    var dtcs by mutableStateOf<List<String>?>(null)
        private set
    var dtcBusy by mutableStateOf(false)
        private set
    var dtcMessage by mutableStateOf("")
        private set

    // ---- İç durum ----
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var job: Job? = null
    private var socket: BluetoothSocket? = null
    private var input: InputStream? = null
    private var output: OutputStream? = null
    private var supported = emptySet<Int>()
    private var isCan = false
    @Volatile private var wantScan = false
    @Volatile private var wantClear = false

    val isConnected get() = status == Status.CONNECTED

    fun start(context: Context) {
        Prefs.init(context)
        if (!Prefs.useObd) {
            status = Status.OFF; statusText = "OBD2 kapalı"
            return
        }
        val addr = Prefs.obdAddress
        if (addr.isNullOrEmpty()) {
            status = Status.OFF; statusText = "OBD2 adaptörü seçilmedi"
            return
        }
        if (job?.isActive == true) return
        job = scope.launch { runLoop(addr) }
    }

    fun restart(context: Context) {
        stop()
        start(context)
    }

    fun stop() {
        job?.cancel()
        job = null
        closeSocket()
        clearValues()
        status = Status.OFF
        statusText = "Bağlı değil"
    }

    fun requestScan() {
        if (!isConnected) { dtcMessage = "Önce OBD2 adaptörüne bağlan"; return }
        dtcBusy = true; wantScan = true
    }

    fun requestClear() {
        if (!isConnected) { dtcMessage = "Önce OBD2 adaptörüne bağlan"; return }
        dtcBusy = true; wantClear = true
    }

    fun resetTrip() {
        tripFuelL = 0.0; tripKm = 0.0
    }

    // ------------------------------------------------------------------

    private suspend fun runLoop(addr: String) {
        var backoff = 3_000L
        while (coroutineContext.isActive) {
            try {
                connect(addr)
                initElm()
                backoff = 3_000L
                pollLoop()
            } catch (e: CancellationException) {
                closeSocket()
                throw e
            } catch (e: Exception) {
                closeSocket()
                clearValues()
                status = Status.ERROR
                statusText = e.message ?: "Bağlantı hatası"
            }
            delay(backoff)
            backoff = min(backoff * 2, 30_000L)
        }
    }

    @SuppressLint("MissingPermission")
    private fun connect(addr: String) {
        status = Status.CONNECTING
        statusText = "Adaptöre bağlanıyor…"
        @Suppress("DEPRECATION")
        val adapter = BluetoothAdapter.getDefaultAdapter() ?: throw IOException("Bu cihazda Bluetooth yok")
        if (!adapter.isEnabled) throw IOException("Bluetooth kapalı")
        try { adapter.cancelDiscovery() } catch (_: Exception) {}
        val device = try {
            adapter.getRemoteDevice(addr)
        } catch (e: SecurityException) {
            throw IOException("Bluetooth izni verilmedi")
        }
        val s: BluetoothSocket = try {
            device.createRfcommSocketToServiceRecord(SPP).also { it.connect() }
        } catch (e: SecurityException) {
            throw IOException("Bluetooth izni verilmedi")
        } catch (e: IOException) {
            // Bazı ucuz kopyalar standart yolla bağlanmaz: kanal 1'i dene
            try {
                val m = device.javaClass.getMethod("createRfcommSocket", Int::class.javaPrimitiveType)
                (m.invoke(device, 1) as BluetoothSocket).also { it.connect() }
            } catch (e2: Exception) {
                throw IOException("Adaptöre bağlanılamadı (takılı ve açık mı?)")
            }
        }
        socket = s
        input = s.inputStream
        output = s.outputStream
    }

    private fun initElm() {
        statusText = "Adaptör hazırlanıyor…"
        send("ATZ", 3000)
        Thread.sleep(600)
        for (c in listOf("ATE0", "ATL0", "ATS0", "ATH0", "ATAT1", "ATSP0")) send(c)

        statusText = "Araçla iletişim kuruluyor… (kontak açık olmalı)"
        // Eski K-line araçlarda ilk el sıkışma 5-10 sn sürebilir
        val r = send("0100", 15_000)
        if (!clean(r).contains("4100")) {
            throw IOException("Araç yanıt vermedi. Kontak açık mı?")
        }

        val sup = mutableSetOf<Int>()
        parseSupported(0x00, r, sup)
        if (0x20 in sup) parseSupported(0x20, send("0120", 4000), sup)
        if (0x40 in sup) parseSupported(0x40, send("0140", 4000), sup)
        supported = sup

        val dpn = send("ATDPN").trim().removePrefix("A")
        isCan = dpn.firstOrNull()?.let { it in '6'..'9' || it == 'A' || it == 'B' || it == 'C' } ?: false
        protocol = protocolName(dpn)

        status = Status.CONNECTED
        statusText = "OBD2 bağlı · $protocol"
    }

    private suspend fun pollLoop() {
        var tick = 0
        var lastT = SystemClock.elapsedRealtime()
        while (coroutineContext.isActive) {
            if (0x0D in supported) query(0x0D)?.let { speed = it[0] }
            if (0x0C in supported) query(0x0C)?.let { if (it.size >= 2) rpm = (it[0] * 256 + it[1]) / 4 }

            when (tick % 4) {
                0 -> if (0x05 in supported) query(0x05)?.let { coolant = it[0] - 40 }
                1 -> {
                    if (0x04 in supported) query(0x04)?.let { load = (it[0] * 100 / 255.0).roundToInt() }
                    if (0x11 in supported) query(0x11)?.let { throttle = (it[0] * 100 / 255.0).roundToInt() }
                }
                2 -> if (0x0F in supported) query(0x0F)?.let { intakeTemp = it[0] - 40 }
                3 -> readVoltage()
            }

            updateFuel()

            val now = SystemClock.elapsedRealtime()
            val dtH = (now - lastT) / 3_600_000.0
            lastT = now
            litersPerHour?.let { tripFuelL += it * dtH }
            speed?.let { tripKm += it * dtH }

            if (wantScan) { wantScan = false; doScan() }
            if (wantClear) { wantClear = false; doClear() }

            tick++
        }
    }

    private fun updateFuel() {
        val gPerS: Double? = if (0x10 in supported) {
            query(0x10)?.takeIf { it.size >= 2 }?.let { (it[0] * 256 + it[1]) / 100.0 }
        } else if (0x0B in supported) {
            // MAF yok: MAP (kPa), devir ve emme havası sıcaklığından hesapla
            val map = query(0x0B)?.get(0)
            val r = rpm
            val iat = intakeTemp ?: 25
            if (map != null && r != null && r > 0) {
                val imap = r * map / (iat + 273.15)
                imap / 120.0 * VOL_EFF * Prefs.engineLiters * 28.97 / 8.314
            } else null
        } else null

        if (gPerS == null) {
            litersPerHour = null; litersPer100 = null
            return
        }
        val lph = gPerS * 3600.0 / (AFR_PETROL * PETROL_G_PER_L)
        litersPerHour = lph.toFloat()
        val sp = speed ?: 0
        litersPer100 = if (sp >= 5) (lph / sp * 100).toFloat() else null
    }

    private fun readVoltage() {
        val r = send("ATRV").trim().removeSuffix("V").replace(",", ".")
        voltage = r.toFloatOrNull()
    }

    private fun doScan() {
        try {
            val raw = clean(send("03", 6000))
            val codes = mutableListOf<String>()
            val frames = raw.lines().map { it.trim() }.filter { it.startsWith("43") }
            frames.forEachIndexed { idx, f ->
                var hex = f.substring(2)
                if (isCan && idx == 0 && hex.length >= 2) hex = hex.substring(2) // CAN: ilk bayt kod sayısı
                var i = 0
                while (i + 4 <= hex.length) {
                    val b1 = hex.substring(i, i + 2).toIntOrNull(16)
                    val b2 = hex.substring(i + 2, i + 4).toIntOrNull(16)
                    if (b1 != null && b2 != null && (b1 != 0 || b2 != 0)) codes += decodeDtc(b1, b2)
                    i += 4
                }
            }
            dtcs = codes.distinct()
            dtcMessage = if (codes.isEmpty()) "Arıza kodu yok" else "${codes.size} arıza kodu bulundu"
        } catch (e: Exception) {
            dtcMessage = "Tarama başarısız"
        } finally {
            dtcBusy = false
        }
    }

    private fun doClear() {
        try {
            val r = clean(send("04", 6000))
            if (r.contains("44")) {
                dtcs = emptyList(); dtcMessage = "Arıza kodları silindi"
            } else {
                dtcMessage = "Silinemedi (motor kapalı, kontak açık olmalı)"
            }
        } catch (e: Exception) {
            dtcMessage = "Silinemedi"
        } finally {
            dtcBusy = false
        }
    }

    // ---- Yardımcılar ----

    private fun query(pid: Int): IntArray? = try {
        val hdr = "41%02X".format(pid)
        val line = clean(send("01%02X".format(pid))).lines().map { it.trim() }.firstOrNull { it.startsWith(hdr) }
        if (line == null) null else {
            val hex = line.substring(4)
            IntArray(hex.length / 2) { hex.substring(it * 2, it * 2 + 2).toInt(16) }.takeIf { it.isNotEmpty() }
        }
    } catch (e: IOException) {
        throw e
    } catch (e: Exception) {
        null
    }

    private fun parseSupported(base: Int, response: String, into: MutableSet<Int>) {
        val hdr = "41%02X".format(base)
        val line = clean(response).lines().map { it.trim() }.firstOrNull { it.startsWith(hdr) } ?: return
        val hex = line.substring(4).take(8)
        val bits = hex.toLongOrNull(16) ?: return
        for (i in 0 until 32) {
            if ((bits shr (31 - i)) and 1L == 1L) into += base + i + 1
        }
    }

    private fun clean(s: String) = s.replace("SEARCHING...", "").replace(" ", "")
        .lines().joinToString("\n") { it.substringAfter(':') }

    @Synchronized
    private fun send(cmd: String, timeoutMs: Long = 2500): String {
        val out = output ?: throw IOException("Bağlantı yok")
        val inp = input ?: throw IOException("Bağlantı yok")
        while (inp.available() > 0) inp.read()
        out.write((cmd + "\r").toByteArray())
        out.flush()
        val sb = StringBuilder()
        val end = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < end) {
            if (inp.available() > 0) {
                val c = inp.read()
                if (c < 0) throw IOException("Adaptör bağlantısı koptu")
                if (c == '>'.code) break
                sb.append(c.toChar())
            } else {
                Thread.sleep(5)
            }
        }
        val r = sb.toString().replace("\r", "\n").trim()
        if (r.contains("UNABLE TO CONNECT") || r.contains("CAN ERROR")) {
            throw IOException("Araçla bağlantı kurulamadı. Kontak açık mı?")
        }
        return r
    }

    private fun decodeDtc(b1: Int, b2: Int): String {
        val type = "PCBU"[b1 shr 6]
        val d1 = (b1 shr 4) and 0x3
        return "%c%d%X%02X".format(type, d1, b1 and 0xF, b2)
    }

    private fun protocolName(n: String): String = when (n.firstOrNull()) {
        '1', '2' -> "SAE J1850"
        '3' -> "ISO 9141-2 (K-line)"
        '4', '5' -> "ISO 14230 KWP (K-line)"
        '6', '7', '8', '9' -> "CAN (ISO 15765)"
        else -> "OBD2"
    }

    private fun clearValues() {
        speed = null; rpm = null; coolant = null; load = null; throttle = null
        intakeTemp = null; voltage = null; litersPer100 = null; litersPerHour = null
        dtcBusy = false
    }

    private fun closeSocket() {
        try { socket?.close() } catch (_: Exception) {}
        socket = null; input = null; output = null
    }
}
