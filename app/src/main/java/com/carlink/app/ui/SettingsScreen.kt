package com.carlink.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.carlink.app.BuildConfig
import com.carlink.app.MainActivity
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.widget.Toast
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.carlink.app.data.MediaRepo
import com.carlink.app.data.ObdRepo
import com.carlink.app.openBluetoothSettings
import com.carlink.app.data.Prefs
import com.carlink.app.data.SpeedRepo
import com.carlink.app.openHomeAppSettings
import com.carlink.app.openLocationSettings
import com.carlink.app.openNotificationAccess
import com.carlink.app.openSystemSettings

@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    var keepOn by remember { mutableStateOf(Prefs.keepScreenOn) }
    var useObd by remember { mutableStateOf(Prefs.useObd) }
    var obdName by remember { mutableStateOf(Prefs.obdName) }
    var engine by remember { mutableStateOf(Prefs.engineLiters) }
    var pickList by remember { mutableStateOf<List<Pair<String, String>>?>(null) }

    Column(Modifier.fillMaxSize().background(C.Bg).padding(horizontal = 40.dp, vertical = 24.dp)) {
        Row(
            Modifier.clip(RoundedCornerShape(12.dp)).clickable { onBack() }.padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Ic(Icons.Filled.ArrowBack, 30)
            T("Ayarlar", 30, weight = FontWeight.Bold)
        }
        Spacer(Modifier.height(16.dp))
        Column(
            Modifier.fillMaxWidth().weight(1f).neonCard(radius = 24.dp, glow = 0.1f)
                .verticalScroll(rememberScrollState()).padding(horizontal = 32.dp, vertical = 12.dp)
        ) {
            ToggleRow("Ekranı açık tut", "Uygulama açıkken teyp ekranı kararmaz", keepOn) {
                keepOn = it; Prefs.keepScreenOn = it
                (ctx as? MainActivity)?.applyKeepScreenOn(it)
            }
            LinkRow("GPS durumu", SpeedRepo.gpsStatusText(ctx)) { ctx.openLocationSettings() }
            ToggleRow("OBD2 kullan", "Arabada OBD2 adaptörü yoksa kapalı kalsın, hız GPS'ten gelir", useObd) {
                useObd = it; Prefs.useObd = it
                ObdRepo.restart(ctx)
            }
            if (useObd) {
                LinkRow(
                    "OBD2 adaptörü",
                    if (obdName.isEmpty()) "Seçilmedi. Önce adaptörü telefon gibi Bluetooth'tan eşleştir (PIN genelde 1234)"
                    else "$obdName · ${ObdRepo.statusText}"
                ) {
                    val list = bondedDevices()
                    if (list == null) {
                        Toast.makeText(ctx, "Bluetooth izni ver veya Bluetooth'u aç", Toast.LENGTH_LONG).show()
                    } else {
                        pickList = list
                    }
                }
                LinkRow("Motor hacmi", "%.1f L · yakıt tüketimi hesabı için (dokunarak değiştir)".format(engine)) {
                    val opts = listOf(1.2, 1.4, 1.6, 1.8, 2.0)
                    engine = opts[(opts.indexOfFirst { kotlin.math.abs(it - engine) < 0.05 } + 1) % opts.size]
                    Prefs.engineLiters = engine
                }
            }
            LinkRow(
                "Şarkı bilgisi izni",
                if (MediaRepo.hasAccess) "Verildi ✓" else "Çalan şarkının adını ve kapağını göstermek için gerekli"
            ) { ctx.openNotificationAccess() }
            LinkRow("CarLink'i ana ekran yap", "Teyp açıldığında doğrudan CarLink gelsin") { ctx.openHomeAppSettings() }
            LinkRow("Yolculuğu sıfırla", "Mesafe, süre ve ortalama hız sıfırlanır") { SpeedRepo.resetTrip() }
            LinkRow("Sistem ayarları", "Teybin kendi ayarlarını açar") { ctx.openSystemSettings() }
            InfoRow("Sürüm", "CarLink ${BuildConfig.VERSION_NAME}")
        }
    }

    pickList?.let { list ->
        AlertDialog(
            onDismissRequest = { pickList = null },
            title = { Text("OBD2 adaptörünü seç") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    if (list.isEmpty()) {
                        Text("Eşleşmiş cihaz yok. Önce Bluetooth ayarlarından adaptörü eşleştir (adı genelde OBDII, V-LINK veya Vgate olur, PIN 1234 ya da 0000).")
                    }
                    list.forEach { (name, addr) ->
                        Text(
                            name,
                            fontSize = 20.sp,
                            modifier = Modifier.fillMaxWidth().clickable {
                                Prefs.obdAddress = addr
                                Prefs.obdName = name
                                obdName = name
                                pickList = null
                                ObdRepo.restart(ctx)
                            }.padding(vertical = 12.dp)
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { pickList = null; ctx.openBluetoothSettings() }) { Text("Bluetooth ayarları") }
            },
            dismissButton = { TextButton(onClick = { pickList = null }) { Text("Kapat") } }
        )
    }
}

/** Eşleşmiş Bluetooth cihazları (ad, adres). OBD adaptörlerine benzeyenler üstte. İzin yoksa null. */
@SuppressLint("MissingPermission")
private fun bondedDevices(): List<Pair<String, String>>? = try {
    @Suppress("DEPRECATION")
    val adapter = BluetoothAdapter.getDefaultAdapter()
    if (adapter == null || !adapter.isEnabled) null
    else adapter.bondedDevices.orEmpty()
        .map { (it.name ?: it.address) to it.address }
        .sortedByDescending { (n, _) ->
            val u = n.uppercase()
            listOf("OBD", "ELM", "VLINK", "V-LINK", "VGATE", "ICAR").any { u.contains(it) }
        }
} catch (e: SecurityException) {
    null
}

@Composable
private fun ToggleRow(title: String, hint: String, value: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable { onChange(!value) }.padding(vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            T(title, 21, weight = FontWeight.SemiBold)
            T(hint, 15, color = C.Sub, maxLines = 2)
        }
        Switch(
            checked = value,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = C.Accent,
                uncheckedThumbColor = C.Sub,
                uncheckedTrackColor = C.Track
            )
        )
    }
    Divider()
}

@Composable
private fun LinkRow(title: String, hint: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable { onClick() }.padding(vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            T(title, 21, weight = FontWeight.SemiBold)
            T(hint, 15, color = C.Sub, maxLines = 2)
        }
        Ic(Icons.Filled.ChevronRight, 30, tint = C.Sub)
    }
    Divider()
}

@Composable
private fun InfoRow(title: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        T(title, 21, weight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        T(value, 18, color = C.Sub)
    }
}

@Composable
private fun Divider() {
    Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFF243560)))
}
