package com.carlink.app.ui

import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.carlink.app.data.SpeedRepo
import com.carlink.app.nav.NavRepo
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun darkFilter(): ColorMatrixColorFilter {
    val invert = ColorMatrix(
        floatArrayOf(
            -1f, 0f, 0f, 0f, 255f,
            0f, -1f, 0f, 0f, 255f,
            0f, 0f, -1f, 0f, 255f,
            0f, 0f, 0f, 1f, 0f
        )
    )
    val tint = ColorMatrix().apply { setScale(0.70f, 0.82f, 1.10f, 1f) }
    invert.postConcat(tint)
    return ColorMatrixColorFilter(invert)
}

@Composable
fun NavScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle

    val map = remember {
        Configuration.getInstance().apply {
            load(ctx, ctx.getSharedPreferences("osmdroid", 0))
            userAgentValue = ctx.packageName
            osmdroidBasePath = File(ctx.filesDir, "osmdroid")
            osmdroidTileCache = File(ctx.cacheDir, "osm-tiles")
        }
        MapView(ctx).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            overlayManager.tilesOverlay.setColorFilter(darkFilter())
            minZoomLevel = 4.0
            controller.setZoom(16.0)
            SpeedRepo.lastLocation?.let { controller.setCenter(GeoPoint(it.latitude, it.longitude)) }
                ?: controller.setCenter(GeoPoint(39.0, 35.0))
        }
    }
    val myLoc = remember {
        MyLocationNewOverlay(GpsMyLocationProvider(ctx), map).apply {
            enableMyLocation()
            enableFollowLocation()
        }
    }
    val routeLine = remember {
        Polyline().apply {
            outlinePaint.color = 0xFF3D8BFF.toInt()
            outlinePaint.strokeWidth = 16f
            outlinePaint.strokeCap = Paint.Cap.ROUND
            outlinePaint.isAntiAlias = true
        }
    }
    val destMarker = remember {
        Marker(map).apply { setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM) }
    }

    DisposableEffect(lifecycle) {
        if (!map.overlays.contains(routeLine)) map.overlays.add(routeLine)
        if (!map.overlays.contains(myLoc)) map.overlays.add(myLoc)
        val obs = LifecycleEventObserver { _, e ->
            when (e) {
                Lifecycle.Event.ON_RESUME -> { map.onResume(); myLoc.enableMyLocation() }
                Lifecycle.Event.ON_PAUSE -> { map.onPause(); myLoc.disableMyLocation() }
                else -> {}
            }
        }
        lifecycle.addObserver(obs)
        map.onResume()
        onDispose {
            lifecycle.removeObserver(obs)
            myLoc.disableMyLocation()
            map.onPause()
            map.onDetach()
        }
    }

    var query by remember { mutableStateOf("") }

    Box(Modifier.fillMaxSize().background(Color(0xFF0B0F18))) {
        AndroidView(
            factory = { map },
            modifier = Modifier.fillMaxSize(),
            update = { m ->
                routeLine.setPoints(NavRepo.route)
                val d = NavRepo.destination
                if (d != null) {
                    destMarker.position = GeoPoint(d.lat, d.lon)
                    destMarker.title = d.name
                    if (!m.overlays.contains(destMarker)) m.overlays.add(destMarker)
                } else {
                    m.overlays.remove(destMarker)
                }
                m.invalidate()
            }
        )

        // Sol üst: geri + arama veya yönlendirme kartı
        Column(Modifier.padding(16.dp).width(470.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MapButton(Icons.Filled.ArrowBack, "Geri") { onBack() }
                if (!NavRepo.navigating) {
                    TextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text("Nereye gidiyoruz?", color = C.Sub) },
                        leadingIcon = { Ic(Icons.Filled.Search, 24, tint = C.Sub) },
                        trailingIcon = {
                            if (query.isNotEmpty()) Box(Modifier.clickable { query = ""; NavRepo.clearResults() }.padding(8.dp)) {
                                Ic(Icons.Filled.Close, 22, tint = C.Sub)
                            }
                        },
                        singleLine = true,
                        textStyle = TextStyle(color = C.Text, fontSize = 19.sp),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { NavRepo.search(query, SpeedRepo.lastLocation) }),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color(0xF00B1638),
                            unfocusedContainerColor = Color(0xF00B1638),
                            focusedIndicatorColor = C.Accent,
                            unfocusedIndicatorColor = Color.Transparent,
                            cursorColor = C.Accent
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f).border(1.5.dp, C.Border, RoundedCornerShape(16.dp))
                    )
                }
            }

            if (!NavRepo.navigating) {
                val msg = when {
                    NavRepo.searching -> "Aranıyor…"
                    NavRepo.routing -> "Rota hesaplanıyor…"
                    else -> NavRepo.error
                }
                if (msg != null) {
                    Spacer(Modifier.height(10.dp))
                    T(msg, 17, color = C.Text,
                        modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(Color(0xF00B1638)).padding(14.dp))
                }
                if (NavRepo.results.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Column(
                        Modifier.fillMaxWidth().neonCard(radius = 16.dp, top = Color(0xF20B1638), bottom = Color(0xF2060B1C))
                            .verticalScroll(rememberScrollState())
                    ) {
                        NavRepo.results.forEach { p ->
                            Row(
                                Modifier.fillMaxWidth().clickable { NavRepo.startTo(p, SpeedRepo.lastLocation) }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Ic(Icons.Filled.Place, 26, tint = C.Accent)
                                Column(Modifier.weight(1f)) {
                                    T(p.name, 19, weight = FontWeight.SemiBold)
                                    T(p.detail, 14, color = C.Sub)
                                }
                            }
                        }
                    }
                }
            } else {
                Spacer(Modifier.height(12.dp))
                NavRepo.nextStep?.let { st ->
                    Row(
                        Modifier.fillMaxWidth().neonCard(radius = 18.dp, glow = 0.3f, top = Color(0xFF163A8C), bottom = Color(0xFF0B1A48))
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        Box(Modifier.rotate(if (st.isArrive) 0f else st.angle)) {
                            Ic(if (st.isArrive) Icons.Filled.Place else Icons.Filled.Navigation, 64, tint = Color.White)
                        }
                        Column(Modifier.weight(1f)) {
                            T(NavRepo.formatDistance(NavRepo.distToNextM), 36, weight = FontWeight.Bold)
                            T(st.text, 19, maxLines = 2)
                        }
                    }
                }
            }
        }

        // Sağ: harita düğmeleri
        Column(
            Modifier.align(Alignment.CenterEnd).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MapButton(Icons.Filled.Add, "Yakınlaştır") { map.controller.zoomIn() }
            MapButton(Icons.Filled.Remove, "Uzaklaştır") { map.controller.zoomOut() }
            MapButton(Icons.Filled.MyLocation, "Konumuma git") {
                myLoc.enableFollowLocation()
                map.controller.setZoom(17.0)
            }
        }

        // Alt: kalan süre / mesafe / varış
        if (NavRepo.navigating) {
            val eta = SimpleDateFormat("HH:mm", Locale("tr")).format(Date(System.currentTimeMillis() + (NavRepo.remainingS * 1000).toLong()))
            Row(
                Modifier.align(Alignment.BottomCenter).padding(16.dp).fillMaxWidth()
                    .neonCard(radius = 18.dp, top = Color(0xF20B1638), bottom = Color(0xF2060B1C))
                    .padding(horizontal = 24.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(32.dp)
            ) {
                Column {
                    T("${(NavRepo.remainingS / 60).toInt().coerceAtLeast(1)} dk", 28, weight = FontWeight.Bold, color = C.GreenLight)
                    T("kalan süre", 14, color = C.Sub)
                }
                Column {
                    T(NavRepo.formatDistance(NavRepo.remainingM), 28, weight = FontWeight.Bold)
                    T("kalan yol", 14, color = C.Sub)
                }
                Column {
                    T(eta, 28, weight = FontWeight.Bold)
                    T("varış", 14, color = C.Sub)
                }
                Column(Modifier.weight(1f)) {
                    T(NavRepo.destination?.name ?: "", 18, weight = FontWeight.SemiBold)
                }
                Box(
                    Modifier.clip(RoundedCornerShape(14.dp)).background(Color(0xFF7F1D1D)).clickable { NavRepo.stop() }
                        .padding(horizontal = 28.dp, vertical = 14.dp)
                ) { T("Bitir", 19, weight = FontWeight.Bold) }
            }
        }

        // Sağ alt köşe: OSM telif notu (zorunlu)
        if (!NavRepo.navigating) {
            T("© OpenStreetMap katkıcıları", 12, color = Color(0xFF8FA3CC),
                modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp))
        }
    }
}

@Composable
private fun MapButton(icon: androidx.compose.ui.graphics.vector.ImageVector, desc: String, onClick: () -> Unit) {
    Box(
        Modifier.size(60.dp).clip(RoundedCornerShape(16.dp))
            .background(Brush.linearGradient(listOf(Color(0xF00D1E4A), Color(0xF0060B1C))))
            .border(1.5.dp, C.Border, RoundedCornerShape(16.dp))
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) { Ic(icon, 30, desc = desc) }
}
