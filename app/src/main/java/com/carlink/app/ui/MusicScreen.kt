package com.carlink.app.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.carlink.app.music.LocalPlayer
import com.carlink.app.music.MusicLibrary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private fun audioPermission() =
    if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO
    else Manifest.permission.READ_EXTERNAL_STORAGE

fun fmtTime(ms: Long): String {
    val s = (ms / 1000).coerceAtLeast(0)
    return "%d:%02d".format(s / 60, s % 60)
}

@Composable
fun MusicScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var granted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(ctx, audioPermission()) == PackageManager.PERMISSION_GRANTED)
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        granted = ok
        if (ok) scope.launch { MusicLibrary.scan(ctx) }
    }
    LaunchedEffect(granted) {
        LocalPlayer.connect(ctx)
        if (granted && !MusicLibrary.scanned) MusicLibrary.scan(ctx)
    }

    var query by remember { mutableStateOf("") }
    val all = MusicLibrary.songs
    val shown = remember(all, query) {
        if (query.isBlank()) all
        else all.filter { it.title.contains(query, true) || it.artist.contains(query, true) || it.album.contains(query, true) }
    }

    Column(Modifier.fillMaxSize().background(C.Bg)) {
        Row(
            Modifier.fillMaxWidth().height(64.dp).background(C.Bar).padding(horizontal = 28.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(Modifier.clip(RoundedCornerShape(10.dp)).clickable { onBack() }.padding(6.dp)) {
                Ic(Icons.Filled.ArrowBack, 30, desc = "Geri")
            }
            T("Müzik", 26, weight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            T(if (MusicLibrary.scanning) "Taranıyor…" else "${all.size} şarkı", 17, color = C.Sub)
            Box(Modifier.clip(RoundedCornerShape(10.dp)).clickable { scope.launch { MusicLibrary.scan(ctx) } }.padding(6.dp)) {
                Ic(Icons.Filled.Refresh, 28, desc = "Yeniden tara")
            }
        }
        Box(Modifier.fillMaxWidth().height(1.5.dp).background(C.Border))

        Row(
            Modifier.weight(1f).fillMaxWidth().padding(20.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            NowPlayingPanel()

            Column(Modifier.weight(1f).fillMaxHeight().neonCard(glow = 0.1f).padding(16.dp)) {
                if (!granted) {
                    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                        T("Şarkılarını görmek için izin ver", 22, weight = FontWeight.SemiBold)
                        Spacer(Modifier.height(16.dp))
                        PrimaryButton("İzin ver") { launcher.launch(audioPermission()) }
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        TextField(
                            value = query,
                            onValueChange = { query = it },
                            placeholder = { Text("Şarkı, sanatçı veya albüm ara", color = C.Sub) },
                            leadingIcon = { Ic(Icons.Filled.Search, 24, tint = C.Sub) },
                            singleLine = true,
                            textStyle = androidx.compose.ui.text.TextStyle(color = C.Text, fontSize = 18.sp),
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color(0xFF0B1638),
                                unfocusedContainerColor = Color(0xFF0B1638),
                                focusedIndicatorColor = C.Accent,
                                unfocusedIndicatorColor = Color.Transparent,
                                cursorColor = C.Accent
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        )
                        PrimaryButton("Karıştır") {
                            if (shown.isNotEmpty()) LocalPlayer.play(shown, (shown.indices).random(), shuffled = true)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    if (all.isEmpty() && MusicLibrary.scanned) {
                        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                            Ic(Icons.Filled.MusicNote, 56, tint = C.Sub)
                            Spacer(Modifier.height(12.dp))
                            T("Şarkı bulunamadı", 22, weight = FontWeight.SemiBold)
                            T("MP3'leri USB belleğe at, teybe tak ve yenile tuşuna bas", 16, color = C.Sub)
                        }
                    } else {
                        LazyColumn(Modifier.fillMaxSize()) {
                            itemsIndexed(shown, key = { _, s -> s.uri.toString() }) { i, song ->
                                val current = LocalPlayer.currentUri == song.uri
                                Row(
                                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                                        .background(if (current) Color(0xFF12306A) else Color.Transparent)
                                        .clickable { LocalPlayer.play(shown, i) }
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Ic(if (current && LocalPlayer.isPlaying) Icons.Filled.PlayArrow else Icons.Filled.MusicNote, 26,
                                        tint = if (current) C.Accent else C.Sub)
                                    Column(Modifier.weight(1f)) {
                                        T(song.title, 19, weight = FontWeight.SemiBold, color = if (current) C.AccentSoft else C.Text)
                                        T(song.artist, 15, color = C.Sub)
                                    }
                                    T(fmtTime(song.durationMs), 15, color = C.Sub)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NowPlayingPanel() {
    val ctx = LocalContext.current
    var pos by remember { mutableStateOf(0L) }
    var dragging by remember { mutableStateOf<Float?>(null) }
    var art by remember { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(Unit) {
        while (true) { pos = LocalPlayer.positionMs(); delay(500) }
    }
    LaunchedEffect(LocalPlayer.currentUri) { art = MusicLibrary.art(ctx, LocalPlayer.currentUri) }
    val dur = LocalPlayer.durationMs

    Column(
        Modifier.width(420.dp).fillMaxHeight().neonCard().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier.size(230.dp).clip(RoundedCornerShape(20.dp))
                .background(Brush.radialGradient(listOf(Color(0xFF7C3AED), Color(0xFF2E1065)))),
            contentAlignment = Alignment.Center
        ) {
            val a = art
            if (a != null) Image(a, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            else Ic(Icons.Filled.MusicNote, 90, tint = Color(0xFFE9D5FF))
        }
        Spacer(Modifier.height(18.dp))
        T(if (LocalPlayer.hasMedia) LocalPlayer.title else "Bir şarkı seç", 24, weight = FontWeight.Bold)
        T(LocalPlayer.artist, 17, color = C.Sub)
        Spacer(Modifier.weight(1f))
        Slider(
            value = dragging ?: if (dur > 0) (pos.toFloat() / dur).coerceIn(0f, 1f) else 0f,
            onValueChange = { dragging = it },
            onValueChangeFinished = {
                dragging?.let { LocalPlayer.seekTo((it * dur).toLong()) }
                dragging = null
            },
            enabled = dur > 0,
            colors = SliderDefaults.colors(thumbColor = C.Accent, activeTrackColor = C.Accent, inactiveTrackColor = C.Track)
        )
        Row(Modifier.fillMaxWidth()) {
            T(fmtTime(pos), 14, color = C.Sub, modifier = Modifier.weight(1f))
            T(fmtTime(dur), 14, color = C.Sub)
        }
        Spacer(Modifier.height(10.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            RoundIcon(Icons.Filled.Shuffle, "Karıştır", 30, if (LocalPlayer.shuffle) C.Accent else C.Sub) { LocalPlayer.toggleShuffle() }
            RoundIcon(Icons.Filled.SkipPrevious, "Önceki", 40) { LocalPlayer.previous() }
            Box(
                Modifier.size(76.dp).clip(CircleShape)
                    .background(Brush.linearGradient(listOf(C.BlueLight, C.BlueDeep)))
                    .clickable { LocalPlayer.toggle() },
                contentAlignment = Alignment.Center
            ) { Ic(if (LocalPlayer.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow, 44, tint = Color.White) }
            RoundIcon(Icons.Filled.SkipNext, "Sonraki", 40) { LocalPlayer.next() }
            RoundIcon(if (LocalPlayer.repeatAll) Icons.Filled.Repeat else Icons.Filled.RepeatOne, "Tekrar", 30, C.Accent) {
                LocalPlayer.toggleRepeat()
            }
        }
    }
}

@Composable
fun RoundIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    desc: String,
    size: Int,
    tint: Color = C.Text,
    onClick: () -> Unit
) {
    Box(
        Modifier.size((size + 24).dp).clip(CircleShape).clickable { onClick() },
        contentAlignment = Alignment.Center
    ) { Ic(icon, size, tint = tint, desc = desc) }
}

@Composable
fun PrimaryButton(label: String, onClick: () -> Unit) {
    Box(
        Modifier.clip(RoundedCornerShape(14.dp))
            .background(Brush.linearGradient(listOf(C.BlueLight, C.BlueDeep)))
            .border(1.dp, C.Border, RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(horizontal = 24.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) { T(label, 18, weight = FontWeight.Bold, color = Color.White) }
}
