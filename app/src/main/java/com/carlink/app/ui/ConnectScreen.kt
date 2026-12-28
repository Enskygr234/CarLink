package com.carlink.app.ui

import android.content.Context
import android.hardware.usb.UsbManager
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PhoneIphone
import androidx.compose.material.icons.filled.Usb
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.carlink.app.findPhoneLinkApps
import kotlinx.coroutines.delay

/**
 * Bağlantı ekranı.
 * Teypte ZLINK gibi bir bağlantı uygulaması bulunamazsa açılır, ne yapılacağını anlatır.
 * Android Auto ve CarPlay görüntüsü CarLink'te değil, o uygulamada açılır.
 */
@Composable
fun ConnectScreen(android: Boolean, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val links = remember { ctx.findPhoneLinkApps(android) }
    var devices by remember { mutableStateOf(listOf<String>()) }
    LaunchedEffect(Unit) {
        val usb = ctx.getSystemService(Context.USB_SERVICE) as? UsbManager
        while (true) {
            devices = try {
                usb?.deviceList?.values?.map { d ->
                    val name = if (Build.VERSION.SDK_INT >= 21) {
                        listOfNotNull(d.manufacturerName, d.productName).joinToString(" ")
                    } else ""
                    name.ifBlank { "USB cihaz (%04X:%04X)".format(d.vendorId, d.productId) }
                } ?: emptyList()
            } catch (e: Exception) { emptyList() }
            delay(1500)
        }
    }

    val steps = if (android) listOf(
        "Teybe bir bağlantı uygulaması kur (ücretsiz: GitHub'daki Open Headunit)",
        "Telefonu teybin USB girişine kabloyla tak, telefonda Android Auto iznini onayla",
        "Ana menüde Android Auto'ya dokun, CarLink o uygulamayı kendisi açar"
    ) else listOf(
        "Teybe CarPlay destekli bir bağlantı uygulaması kur (ZLINK, TLink gibi)",
        "iPhone'u teybe kabloyla bağla, telefonda CarPlay iznini onayla",
        "Ana menüde Apple CarPlay'e dokun, CarLink o uygulamayı kendisi açar"
    )

    Row(
        Modifier.fillMaxSize().background(C.Bg).padding(40.dp),
        horizontalArrangement = Arrangement.spacedBy(48.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(300.dp).clip(CircleShape)
                .background(Brush.radialGradient(listOf(Color(0xFF163A8C), C.Bg)))
                .border(3.dp, C.Accent, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Ic(if (android) Icons.Filled.PhoneAndroid else Icons.Filled.PhoneIphone, 120, tint = Color.White)
        }

        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.Center) {
            T(if (android) "ANDROID AUTO" else "APPLE CARPLAY", 16, color = C.AccentSoft, weight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            T(if (android) "Android telefonunu bağla" else "iPhone'unu bağla", 40, weight = FontWeight.Bold)
            Spacer(Modifier.height(24.dp))
            steps.forEachIndexed { i, s ->
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 5.dp).neonCard(radius = 14.dp, glow = 0.08f)
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        Modifier.size(32.dp).clip(CircleShape).border(2.dp, C.Accent, CircleShape),
                        contentAlignment = Alignment.Center
                    ) { T("${i + 1}", 15, weight = FontWeight.Bold, color = C.AccentSoft) }
                    T(s, 18, maxLines = 2)
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (devices.isEmpty()) {
                    Ic(Icons.Filled.Usb, 26, tint = C.Sub)
                    T("USB'de cihaz yok", 18, color = C.Sub)
                } else {
                    Ic(Icons.Filled.CheckCircle, 26, tint = C.Green)
                    T("Bulundu: " + devices.joinToString(", "), 18, weight = FontWeight.SemiBold)
                }
            }
            Spacer(Modifier.height(16.dp))
            if (links.isEmpty()) {
                T("Teypte bağlantı uygulaması bulunamadı", 18, color = Color(0xFFFBBF24), weight = FontWeight.SemiBold)
            } else {
                T("${links.first().label} yüklü ama açılamadı. Uygulamayı yeniden kurmayı dene", 18, color = Color(0xFFFBBF24), maxLines = 2)
            }
            Spacer(Modifier.height(20.dp))
            Row(
                Modifier.clip(RoundedCornerShape(16.dp)).background(Color(0xFF151B2E)).clickable { onBack() }
                    .padding(horizontal = 28.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Ic(Icons.Filled.ArrowBack, 24)
                T("Ana menüye dön", 19, weight = FontWeight.SemiBold)
            }
        }
        Spacer(Modifier.width(0.dp))
    }
}
