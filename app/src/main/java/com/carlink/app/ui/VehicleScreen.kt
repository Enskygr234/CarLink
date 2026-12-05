package com.carlink.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.carlink.app.data.DtcInfo
import com.carlink.app.data.ObdRepo
import java.util.Locale

private val Amber = Color(0xFFFBBF24)
private val Red = Color(0xFFF87171)

@Composable
fun VehicleScreen(onBack: () -> Unit, onOpenSettings: () -> Unit) {
    val ctx = LocalContext.current
    val on = ObdRepo.isConnected
    var confirmClear by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().background(C.Bg)) {
        // Üst çubuk
        Row(
            Modifier.fillMaxWidth().height(64.dp).background(C.Bar).padding(horizontal = 28.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(Modifier.clip(RoundedCornerShape(10.dp)).clickable { onBack() }.padding(6.dp)) {
                Ic(Icons.Filled.ArrowBack, 30, desc = "Geri")
            }
            T("Araç Verileri", 26, weight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            val pillColor = when (ObdRepo.status) {
                ObdRepo.Status.CONNECTED -> C.Green
                ObdRepo.Status.CONNECTING -> C.Accent
                else -> Amber
            }
            Row(
                Modifier.clip(RoundedCornerShape(50)).background(Color(0xFF0D2150))
                    .border(1.dp, pillColor, RoundedCornerShape(50))
                    .clickable { if (on) ObdRepo.restart(ctx) else onOpenSettings() }
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(Modifier.size(10.dp).clip(CircleShape).background(pillColor))
                T(ObdRepo.statusText, 15, weight = FontWeight.SemiBold, color = C.Sub)
            }
        }
        Box(Modifier.fillMaxWidth().height(1.5.dp).background(C.Border))

        Column(
            Modifier.weight(1f).fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Gauge("HIZ", ObdRepo.speed?.toString(), "km/h", (ObdRepo.speed ?: 0) / 240f, C.Accent)
                val rpm = ObdRepo.rpm
                Gauge(
                    "DEVİR", rpm?.let { String.format(Locale.US, "%.1f", it / 1000f) }, "x1000 rpm",
                    (rpm ?: 0) / 7000f, if ((rpm ?: 0) > 5500) Red else Color(0xFF22D3EE)
                )
                Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Tile("Motor sıcaklığı", ObdRepo.coolant?.toString(), "°C", (ObdRepo.coolant ?: 0) / 130f,
                            warn = (ObdRepo.coolant ?: 0) >= 110)
                        Tile("Anlık tüketim", ObdRepo.litersPer100?.let { fmt1(it) }
                            ?: ObdRepo.litersPerHour?.let { fmt1(it) },
                            if (ObdRepo.litersPer100 != null) "L/100km" else "L/saat",
                            ((ObdRepo.litersPer100 ?: 0f) / 20f))
                    }
                    Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        val v = ObdRepo.voltage
                        Tile("Akü voltajı", v?.let { fmt1(it) }, "V", ((v ?: 11f) - 11f) / 4f,
                            warn = v != null && (v < 12.0f || v > 14.9f))
                        Tile("Motor yükü", ObdRepo.load?.toString(), "%", (ObdRepo.load ?: 0) / 100f)
                    }
                    Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Tile("Gaz pedalı", ObdRepo.throttle?.toString(), "%", (ObdRepo.throttle ?: 0) / 100f)
                        Tile("Emme havası", ObdRepo.intakeTemp?.toString(), "°C", (ObdRepo.intakeTemp ?: 0) / 80f,
                            warn = (ObdRepo.intakeTemp ?: 0) >= 60)
                    }
                }
            }

            Row(Modifier.height(150.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                DtcCard(Modifier.weight(2f).fillMaxHeight(), onClear = { confirmClear = true })
                Column(
                    Modifier.weight(1f).fillMaxHeight().neonCard(glow = 0.08f, borderColor = Color(0xFF23407F))
                        .padding(horizontal = 22.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        T("Bu yolculuk", 15, color = C.Sub, modifier = Modifier.weight(1f))
                        T("Sıfırla", 14, color = C.AccentSoft,
                            modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { ObdRepo.resetTrip() }.padding(4.dp))
                    }
                    TripRow("Ortalama tüketim", ObdRepo.tripAvgL100?.let { fmt1(it) + " L/100km" } ?: "–")
                    TripRow("Harcanan yakıt", String.format(Locale.US, "%.2f L", ObdRepo.tripFuelL))
                    TripRow("Mesafe", String.format(Locale.US, "%.1f km", ObdRepo.tripKm))
                }
            }
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Arıza kodları silinsin mi?") },
            text = {
                Text(
                    "Motor arıza lambası söner ve kayıtlı kodlar silinir. Arızanın kendisi giderilmez; " +
                        "sorun sürüyorsa kod tekrar gelir. Silmeden önce kodları not almanı öneririz.\n\n" +
                        "Motor kapalı, kontak açık olmalı."
                )
            },
            confirmButton = {
                TextButton(onClick = { confirmClear = false; ObdRepo.requestClear() }) { Text("Sil") }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text("Vazgeç") }
            }
        )
    }
}

private fun fmt1(f: Float) = String.format(Locale.US, "%.1f", f)

@Composable
private fun RowScope.Gauge(label: String, value: String?, unit: String, fraction: Float, color: Color) {
    Box(
        Modifier.width(330.dp).fillMaxHeight().neonCard(),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.size(270.dp)) {
            val stroke = 14.dp.toPx()
            val inset = stroke / 2 + 4.dp.toPx()
            val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
            val tl = Offset(inset, inset)
            drawArc(Color(0xFF162A58), 135f, 270f, false, tl, arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
            val f = fraction.coerceIn(0f, 1f)
            if (f > 0f) {
                drawArc(color.copy(alpha = 0.25f), 135f, 270f * f, false, tl, arcSize, style = Stroke(stroke * 2f, cap = StrokeCap.Round))
                drawArc(color, 135f, 270f * f, false, tl, arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            T(value ?: "–", 72, weight = FontWeight.Bold)
            T(unit, 18, color = C.Sub)
        }
        T(label, 17, weight = FontWeight.SemiBold, color = C.AccentSoft,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 20.dp))
    }
}

@Composable
private fun RowScope.Tile(label: String, value: String?, unit: String, fraction: Float, warn: Boolean = false) {
    Column(
        Modifier.weight(1f).fillMaxHeight().neonCard(radius = 16.dp, glow = 0.06f, borderColor = Color(0xFF23407F))
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.Center
    ) {
        T(label, 14, color = C.Sub)
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            T(value ?: "–", 30, weight = FontWeight.Bold, color = if (warn) Amber else C.Text)
            T(unit, 15, color = C.Sub, modifier = Modifier.padding(bottom = 4.dp))
        }
        Spacer(Modifier.height(8.dp))
        Box(Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)).background(Color(0xFF162A58))) {
            val f = if (value == null) 0f else fraction.coerceIn(0f, 1f)
            Box(Modifier.fillMaxWidth(f).fillMaxHeight().background(if (warn) Amber else C.Accent))
        }
    }
}

@Composable
private fun TripRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth()) {
        T(label, 17, modifier = Modifier.weight(1f))
        T(value, 17, weight = FontWeight.Bold)
    }
}

@Composable
private fun DtcCard(modifier: Modifier, onClear: () -> Unit) {
    val codes = ObdRepo.dtcs
    val has = !codes.isNullOrEmpty()
    val serious = codes?.any { DtcInfo.isSerious(it) } == true
    Row(
        modifier.neonCard().padding(horizontal = 22.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Box(
            Modifier.size(64.dp).clip(RoundedCornerShape(18.dp)).background(
                when {
                    codes == null -> Brush.linearGradient(listOf(C.BlueLight, C.BlueDeep))
                    has && serious -> Brush.linearGradient(listOf(Red, Color(0xFFB91C1C)))
                    has -> Brush.linearGradient(listOf(Amber, Color(0xFFB45309)))
                    else -> Brush.linearGradient(listOf(C.GreenLight, C.Green))
                }
            ),
            contentAlignment = Alignment.Center
        ) {
            Ic(if (has) Icons.Filled.Warning else Icons.Filled.CheckCircle, 34, tint = Color.White)
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            when {
                ObdRepo.dtcBusy -> {
                    T("Taranıyor…", 22, weight = FontWeight.Bold)
                    T("Araçtan arıza kodları okunuyor", 15, color = C.Sub)
                }
                codes == null -> {
                    T("Arıza taraması yapılmadı", 22, weight = FontWeight.Bold)
                    T(ObdRepo.dtcMessage.ifEmpty { "Motor arıza lambası yandıysa \"Arıza tara\"ya dokun" }, 15, color = C.Sub)
                }
                codes.orEmpty().isEmpty() -> {
                    T("Arıza kodu yok", 22, weight = FontWeight.Bold)
                    T(ObdRepo.dtcMessage, 15, color = C.Sub)
                }
                else -> codes.orEmpty().forEach { code ->
                    Text(
                        "$code · ${DtcInfo.describe(code)}",
                        color = if (DtcInfo.isSerious(code)) Red else C.Text,
                        fontSize = 18.sp, fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ActionButton("Arıza tara", primary = true) { ObdRepo.requestScan() }
            if (has) ActionButton("Kodları sil", primary = false) { onClear() }
        }
    }
}

@Composable
private fun ActionButton(label: String, primary: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.clip(RoundedCornerShape(14.dp))
            .then(
                if (primary) Modifier.background(Brush.linearGradient(listOf(C.BlueLight, C.BlueDeep)))
                else Modifier.border(2.dp, C.Accent, RoundedCornerShape(14.dp))
            )
            .clickable { onClick() }
            .padding(horizontal = 24.dp, vertical = if (primary) 14.dp else 10.dp),
        contentAlignment = Alignment.Center
    ) { T(label, 17, weight = FontWeight.Bold, color = if (primary) Color.White else C.AccentSoft) }
}
