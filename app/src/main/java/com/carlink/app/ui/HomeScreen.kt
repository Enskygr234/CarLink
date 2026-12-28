package com.carlink.app.ui

import android.content.Context
import android.hardware.usb.UsbManager
import android.media.AudioManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BrightnessMedium
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Grain
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PhoneIphone
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.carlink.app.MainActivity
import com.carlink.app.R
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.draw.rotate
import com.carlink.app.data.MediaRepo
import com.carlink.app.nav.NavRepo
import com.carlink.app.music.LocalPlayer
import com.carlink.app.music.MusicLibrary
import com.carlink.app.data.ObdRepo
import com.carlink.app.data.Prefs
import com.carlink.app.data.SpeedRepo
import com.carlink.app.data.Weather
import com.carlink.app.data.WeatherRepo
import com.carlink.app.findPhoneLinkApps
import com.carlink.app.launchPackage
import com.carlink.app.openBluetoothSettings
import com.carlink.app.openDialer
import com.carlink.app.openMaps
import com.carlink.app.openMusic
import com.carlink.app.openNotificationAccess
import com.carlink.app.openSystemSettings
import com.carlink.app.openWifiSettings
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private val TR = Locale("tr", "TR")

@Composable
fun T(
    text: String,
    size: Int,
    modifier: Modifier = Modifier,
    color: Color = C.Text,
    weight: FontWeight = FontWeight.Normal,
    italic: Boolean = false,
    maxLines: Int = 1
) = Text(
    text = text,
    modifier = modifier,
    color = color,
    fontSize = size.sp,
    fontWeight = weight,
    fontStyle = if (italic) FontStyle.Italic else FontStyle.Normal,
    maxLines = maxLines,
    overflow = TextOverflow.Ellipsis
)

@Composable
fun Ic(v: ImageVector, size: Int, tint: Color = C.Text, desc: String? = null) =
    Icon(v, contentDescription = desc, tint = tint, modifier = Modifier.size(size.dp))

@Composable
fun HomeScreen(onNavigate: (Screen) -> Unit, onScreenOff: () -> Unit) {
    val ctx = LocalContext.current
    var now by remember { mutableStateOf(Date()) }
    var usbConnected by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        val usb = ctx.getSystemService(Context.USB_SERVICE) as? UsbManager
        while (true) {
            now = Date()
            usbConnected = try { usb?.deviceList?.isNotEmpty() == true } catch (e: Exception) { false }
            delay(1000)
        }
    }
    val time = SimpleDateFormat("HH:mm", TR).format(now)
    // Teypte ZLINK gibi bir uygulama varsa doğrudan onu aç, yoksa yardım ekranını göster
    fun openPhoneLink(android: Boolean) {
        val app = ctx.findPhoneLinkApps(android).firstOrNull()
        if (app == null || !ctx.launchPackage(app.pkg)) {
            onNavigate(if (android) Screen.CONNECT_ANDROID else Screen.CONNECT_IPHONE)
        }
    }

    Column(Modifier.fillMaxSize().background(C.Bg)) {
        TopBar(time, onScreenOff)
        Row(
            Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            SideMenu(onNavigate)
            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(Modifier.weight(288f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    PhoneCard(
                        title = "Android Auto",
                        icon = Icons.Filled.PhoneAndroid,
                        tile = Brush.linearGradient(listOf(C.BlueLight, C.BlueDeep)),
                        highlighted = true
                    ) { openPhoneLink(android = true) }
                    PhoneCard(
                        title = "Apple CarPlay",
                        icon = Icons.Filled.PhoneIphone,
                        tile = Brush.linearGradient(listOf(C.GreenLight, C.Green)),
                        highlighted = false
                    ) { openPhoneLink(android = false) }
                    HeroCard(now, Modifier.weight(1f).fillMaxHeight())
                }
                Row(Modifier.weight(252f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    MusicCard { onNavigate(Screen.MUSIC) }
                    NavCard { onNavigate(Screen.NAV) }
                    DriveCard { onNavigate(if (Prefs.useObd) Screen.VEHICLE else Screen.SETTINGS) }
                }
            }
        }
        BottomBar(usbConnected)
    }
}

@Composable
private fun TopBar(time: String, onScreenOff: () -> Unit) {
    val ctx = LocalContext.current
    Row(
        Modifier
            .fillMaxWidth()
            .height(64.dp)
            .background(C.Bar)
            .padding(horizontal = 28.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        Ic(Icons.Filled.Home, 32, desc = "Ana sayfa")
        Box(Modifier.width(1.dp).height(32.dp).background(C.Border))
        Text(
            buildAnnotatedString {
                append("Car")
                withStyle(SpanStyle(color = C.Accent)) { append("Link") }
            },
            color = C.Text, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, fontStyle = FontStyle.Italic
        )
        Spacer(Modifier.weight(1f))
        Box(Modifier.clickable { ctx.openBluetoothSettings() }.padding(6.dp)) { Ic(Icons.Filled.Bluetooth, 26, desc = "Bluetooth") }
        Box(Modifier.clickable { ctx.openWifiSettings() }.padding(6.dp)) { Ic(Icons.Filled.Wifi, 28, desc = "Wi-Fi") }
        T(time, 28, weight = FontWeight.Medium)
        Box(Modifier.width(1.dp).height(32.dp).background(C.Border))
        Box(Modifier.clickable { onScreenOff() }.padding(6.dp)) { Ic(Icons.Filled.PowerSettingsNew, 30, desc = "Ekranı kapat") }
    }
}

@Composable
private fun SideMenu(onNavigate: (Screen) -> Unit) {
    val ctx = LocalContext.current
    data class Item(val label: String, val icon: ImageVector, val active: Boolean, val action: () -> Unit)
    val items = listOfNotNull(
        Item("Ana Menü", Icons.Filled.Dashboard, true) {},
        Item("Navigasyon", Icons.Filled.Navigation, false) { onNavigate(Screen.NAV) },
        Item("Müzik", Icons.Filled.MusicNote, false) { onNavigate(Screen.MUSIC) },
        Item("Telefon", Icons.Filled.Phone, false) { ctx.openDialer() },
        if (Prefs.useObd) Item("Araç Bilgisi", Icons.Filled.DirectionsCar, false) { onNavigate(Screen.VEHICLE) } else null,
        Item("Uygulamalar", Icons.Filled.Apps, false) { onNavigate(Screen.APPS) },
        Item("Ayarlar", Icons.Filled.Settings, false) { onNavigate(Screen.SETTINGS) }
    )
    Column(
        Modifier.width(128.dp).fillMaxHeight().neonCard(glow = 0.14f, top = Color(0xFF070C18), bottom = Color(0xFF070C18))
    ) {
        items.forEach { item ->
            Row(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .then(
                        if (item.active) Modifier.background(
                            Brush.horizontalGradient(listOf(C.Accent.copy(alpha = 0.32f), C.Accent.copy(alpha = 0.04f)))
                        ) else Modifier
                    )
                    .clickable { item.action() }
            ) {
                Box(Modifier.width(4.dp).fillMaxHeight().background(if (item.active) C.Accent else Color.Transparent))
                Column(
                    Modifier.weight(1f).fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Ic(item.icon, 34, tint = if (item.active) C.Accent else C.Text)
                    Spacer(Modifier.height(6.dp))
                    T(item.label, 15, color = if (item.active) C.Accent else C.Text, weight = FontWeight.Medium)
                }
            }
        }
    }
}

@Composable
private fun PhoneCard(title: String, icon: ImageVector, tile: Brush, highlighted: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .width(232.dp)
            .fillMaxHeight()
            .neonCard(
                glow = if (highlighted) 0.30f else 0.16f,
                top = if (highlighted) Color(0xFF163A8C) else Color(0xFF0F2456),
                bottom = Color(0xFF070D22)
            )
            .clickable { onClick() }
            .padding(20.dp)
    ) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Box(
                Modifier.size(96.dp).clip(RoundedCornerShape(24.dp)).background(tile),
                contentAlignment = Alignment.Center
            ) { Ic(icon, 54, tint = Color.White) }
            Spacer(Modifier.height(18.dp))
            T(title, 24, weight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            T("Bağlanmak için dokunun", 16, color = C.Sub)
        }
        Box(
            Modifier
                .align(Alignment.BottomEnd)
                .size(40.dp)
                .border(1.5.dp, C.Accent, CircleShape),
            contentAlignment = Alignment.Center
        ) { Ic(Icons.Filled.ChevronRight, 24) }
    }
}

@Composable
private fun HeroCard(now: Date, modifier: Modifier) {
    val ctx = LocalContext.current
    var weather by remember { mutableStateOf<Weather?>(null) }
    val loc = SpeedRepo.lastLocation
    LaunchedEffect(loc != null) {
        if (loc != null) {
            while (true) {
                WeatherRepo.load(ctx, loc.latitude, loc.longitude)?.let { weather = it }
                delay(30 * 60_000L)
            }
        }
    }
    Box(modifier.neonCard(top = Color(0xFF050B26), bottom = Color(0xFF050B26))) {
        Image(
            painter = painterResource(R.drawable.car),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight().width(420.dp)
        )
        Box(
            Modifier.fillMaxSize().background(
                Brush.horizontalGradient(
                    0f to Color(0xFF050B26), 0.34f to Color(0xFF050B26), 0.55f to Color(0x00050B26)
                )
            )
        )
        Column(Modifier.fillMaxSize().padding(horizontal = 32.dp, vertical = 26.dp)) {
            T(SimpleDateFormat("HH:mm", TR).format(now), 76, weight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            T(SimpleDateFormat("d MMMM yyyy", TR).format(now), 22)
            T(SimpleDateFormat("EEEE", TR).format(now), 22, color = C.Sub)
            Spacer(Modifier.height(14.dp))
            Box(
                Modifier.width(200.dp).height(2.dp)
                    .background(Brush.horizontalGradient(listOf(C.Text, Color.Transparent)))
            )
            Spacer(Modifier.weight(1f))
            val w = weather
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                if (w != null) {
                    Ic(weatherIcon(w), 44, tint = if (w.isDay && w.code <= 2) Color(0xFFFBBF24) else Color(0xFFDCE6FA))
                    Column {
                        T("${w.tempC}°C", 24, weight = FontWeight.SemiBold)
                        if (w.city.isNotEmpty()) T(w.city, 15, color = C.Sub)
                    }
                } else {
                    Ic(Icons.Filled.Cloud, 40, tint = C.Sub)
                    T("Hava durumu yükleniyor…", 16, color = C.Sub)
                }
            }
        }
    }
}

private fun weatherIcon(w: Weather): ImageVector = when (w.code) {
    0, 1 -> if (w.isDay) Icons.Filled.WbSunny else Icons.Filled.NightsStay
    in 71..77, 85, 86 -> Icons.Filled.AcUnit
    in 51..67, in 80..82, in 95..99 -> Icons.Filled.Grain
    else -> Icons.Filled.Cloud
}

private fun fmt(ms: Long): String {
    val s = (ms / 1000).coerceAtLeast(0)
    return "%02d:%02d".format(s / 60, s % 60)
}

@Composable
private fun RowScope.MusicCard(onOpen: () -> Unit) {
    val ctx = LocalContext.current
    val local = LocalPlayer.hasMedia
    var pos by remember { mutableStateOf(0L) }
    var localArt by remember { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(Unit) {
        LocalPlayer.connect(ctx)
        while (true) {
            pos = if (LocalPlayer.hasMedia) LocalPlayer.positionMs() else MediaRepo.positionMs()
            delay(1000)
        }
    }
    LaunchedEffect(LocalPlayer.currentUri) { localArt = MusicLibrary.art(ctx, LocalPlayer.currentUri) }
    val dur = if (local) LocalPlayer.durationMs else MediaRepo.durationMs
    val title = if (local) LocalPlayer.title else MediaRepo.title
    val artist = if (local) LocalPlayer.artist else MediaRepo.artist
    val playing = if (local) LocalPlayer.isPlaying else MediaRepo.playing
    val art = if (local) localArt else MediaRepo.art
    Column(
        Modifier.weight(1f).fillMaxHeight().neonCard().padding(18.dp)
    ) {
        Row(Modifier.clickable { onOpen() }, verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(104.dp).clip(RoundedCornerShape(14.dp))
                    .background(Brush.radialGradient(listOf(Color(0xFF7C3AED), Color(0xFF2E1065)))),
                contentAlignment = Alignment.Center
            ) {
                if (art != null) Image(art, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                else Ic(Icons.Filled.MusicNote, 44, tint = Color(0xFFE9D5FF))
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                T(title, 21, weight = FontWeight.SemiBold)
                if (artist.isNotEmpty()) T(artist, 16, color = C.Sub)
                Spacer(Modifier.height(10.dp))
                if (dur > 0) {
                    Text(
                        buildAnnotatedString {
                            withStyle(SpanStyle(color = C.Accent)) { append(fmt(pos)) }
                            append(" / ${fmt(dur)}")
                        },
                        color = C.Text, fontSize = 14.sp
                    )
                } else if (!local) {
                    T("Şarkılarını açmak için dokun ›", 14, color = C.AccentSoft)
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Box(Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)).background(C.Track)) {
            val f = if (dur > 0) (pos.toFloat() / dur).coerceIn(0f, 1f) else 0f
            Box(Modifier.fillMaxWidth(f).fillMaxHeight().background(C.Accent))
        }
        Spacer(Modifier.weight(1f))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround, verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(56.dp).clip(CircleShape).clickable { if (local) LocalPlayer.previous() else MediaRepo.previous(ctx) }, contentAlignment = Alignment.Center) {
                Ic(Icons.Filled.SkipPrevious, 36, desc = "Önceki")
            }
            Box(
                Modifier.size(64.dp).clip(CircleShape).border(2.dp, C.Accent, CircleShape)
                    .clickable { if (local) LocalPlayer.toggle() else MediaRepo.playPause(ctx) },
                contentAlignment = Alignment.Center
            ) {
                Ic(if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow, 36,
                    desc = if (playing) "Duraklat" else "Oynat")
            }
            Box(Modifier.size(56.dp).clip(CircleShape).clickable { if (local) LocalPlayer.next() else MediaRepo.next(ctx) }, contentAlignment = Alignment.Center) {
                Ic(Icons.Filled.SkipNext, 36, desc = "Sonraki")
            }
        }
    }
}

@Composable
private fun RowScope.NavCard(onOpen: () -> Unit) {
    val ctx = LocalContext.current
    Box(Modifier.weight(1f).fillMaxHeight().neonCard(top = Color(0xFF070C18), bottom = Color(0xFF070C18)).clickable { onOpen() }) {
        Canvas(Modifier.fillMaxSize()) {
            val street = Color(0xFF1F3A7A)
            val w = size.width; val h = size.height
            val sw = 7.dp.toPx()
            drawLine(street, Offset(0f, h * 0.24f), Offset(w, h * 0.12f), sw)
            drawLine(street, Offset(0f, h * 0.56f), Offset(w, h * 0.48f), sw)
            drawLine(street, Offset(0f, h * 0.88f), Offset(w, h * 0.80f), sw)
            drawLine(street, Offset(w * 0.18f, 0f), Offset(w * 0.12f, h), sw)
            drawLine(street, Offset(w * 0.45f, 0f), Offset(w * 0.42f, h), sw)
            drawLine(street, Offset(w * 0.78f, 0f), Offset(w * 0.84f, h), sw)
            val route = Path().apply {
                moveTo(w * 0.60f, h)
                cubicTo(w * 0.60f, h * 0.78f, w * 0.48f, h * 0.70f, w * 0.62f, h * 0.58f)
                cubicTo(w * 0.80f, h * 0.42f, w * 0.92f, h * 0.30f, w * 0.74f, 0f)
            }
            drawPath(route, C.Accent, style = Stroke(width = 9.dp.toPx(), cap = StrokeCap.Round))
            drawPath(route, Color(0xFF93C5FD), style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
            drawCircle(C.Accent.copy(alpha = 0.35f), radius = 18.dp.toPx(), center = Offset(w * 0.59f, h * 0.80f))
            drawCircle(Color.White, radius = 7.dp.toPx(), center = Offset(w * 0.59f, h * 0.80f))
        }
        Row(
            Modifier.padding(12.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xE6050914))
                .border(1.dp, C.Border, RoundedCornerShape(12.dp)).padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val st = NavRepo.nextStep
            if (NavRepo.navigating && st != null) {
                Box(Modifier.rotate(if (st.isArrive) 0f else st.angle)) { Ic(Icons.Filled.Navigation, 30) }
                Column {
                    T(NavRepo.formatDistance(NavRepo.distToNextM), 22, weight = FontWeight.Bold)
                    T(st.text, 13, color = C.Sub)
                }
            } else {
                Ic(Icons.Filled.Navigation, 28)
                Column {
                    T("Navigasyon", 20, weight = FontWeight.SemiBold)
                    T("Nereye gitmek istersin?", 13, color = C.Sub)
                }
            }
        }
        Box(
            Modifier.align(Alignment.BottomEnd).padding(12.dp).size(48.dp).clip(RoundedCornerShape(12.dp))
                .background(Color(0xE6050914)).border(1.dp, C.Border, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) { Ic(Icons.Filled.Map, 24, desc = "Harita") }
    }
}

@Composable
private fun RowScope.DriveCard(onClick: () -> Unit) {
    val obd = ObdRepo.isConnected
    val shownSpeed = if (obd) (ObdRepo.speed ?: 0) else SpeedRepo.speedKmh
    Column(Modifier.weight(1f).fillMaxHeight().neonCard().clickable { onClick() }.padding(horizontal = 20.dp, vertical = 18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Ic(Icons.Filled.DirectionsCar, 24)
            T("Sürüş Bilgileri", 19, weight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            T(
                if (obd) "OBD2" else if (SpeedRepo.hasFix) "GPS" else "GPS aranıyor", 12, weight = FontWeight.SemiBold,
                color = if (obd || SpeedRepo.hasFix) C.AccentSoft else Color(0xFFFBBF24),
                modifier = Modifier.clip(RoundedCornerShape(50)).background(Color(0xFF12306A)).padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
        Row(Modifier.weight(1f).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                T("$shownSpeed", 64, weight = FontWeight.Bold)
                T("km/h", 16, color = C.Sub)
            }
            Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f)) {
                Stat("Ortalama hız", "${SpeedRepo.avgKmh} km/h")
                Stat("Yolculuk", "%.1f km".format(TR, SpeedRepo.tripKm))
                Stat("Süre", "${SpeedRepo.tripMinutes} dk")
            }
        }
    }
}

@Composable
private fun Stat(label: String, value: String) {
    Column {
        T(label, 13, color = C.Sub)
        T(value, 17, weight = FontWeight.SemiBold)
    }
}

@Composable
private fun BottomBar(usbConnected: Boolean) {
    val ctx = LocalContext.current
    val am = remember { ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val maxVol = remember { am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
    var vol by remember { mutableStateOf(am.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat()) }
    val levels = listOf(-1f, 0.6f, 0.3f, 0.1f)
    var brightIdx by remember { mutableStateOf(0) }

    Box(Modifier.fillMaxWidth().height(2.dp).background(C.Accent))
    Row(
        Modifier
            .fillMaxWidth()
            .height(74.dp)
            .background(Brush.verticalGradient(listOf(Color(0xFF0B1A40), C.Bar)))
            .padding(horizontal = 40.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Ic(Icons.Filled.VolumeUp, 30, desc = "Ses")
        Slider(
            value = vol,
            onValueChange = {
                vol = it
                am.setStreamVolume(AudioManager.STREAM_MUSIC, it.roundToInt(), 0)
            },
            valueRange = 0f..maxVol.toFloat(),
            colors = SliderDefaults.colors(
                thumbColor = C.Accent,
                activeTrackColor = C.Accent,
                inactiveTrackColor = C.Track
            ),
            modifier = Modifier.width(300.dp)
        )
        T("${vol.roundToInt()}", 22, modifier = Modifier.width(36.dp))
        Spacer(Modifier.weight(1f))
        BarButton(Icons.Filled.Apps, "Sistem ayarları") { ctx.openSystemSettings() }
        BarButton(Icons.Filled.BrightnessMedium, "Parlaklık") {
            brightIdx = (brightIdx + 1) % levels.size
            (ctx as? MainActivity)?.setBrightness(levels[brightIdx])
        }
        Spacer(Modifier.weight(1f))
        Box(Modifier.width(1.dp).height(32.dp).background(C.Border))
        BarButton(Icons.Filled.Bluetooth, "Bluetooth") { ctx.openBluetoothSettings() }
        Ic(Icons.Filled.Usb, 30, tint = if (usbConnected) C.Accent else C.Sub.copy(alpha = 0.5f),
            desc = if (usbConnected) "USB cihaz bağlı" else "USB cihaz yok")
    }
}

@Composable
private fun BarButton(icon: ImageVector, desc: String, onClick: () -> Unit) {
    Box(
        Modifier.size(52.dp).clip(RoundedCornerShape(12.dp)).clickable { onClick() },
        contentAlignment = Alignment.Center
    ) { Ic(icon, 32, desc = desc) }
}
