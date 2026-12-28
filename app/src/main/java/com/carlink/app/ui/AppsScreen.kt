package com.carlink.app.ui

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.carlink.app.AppInfo
import com.carlink.app.launchPackage
import com.carlink.app.listApps
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Teypteki tüm uygulamalar.
 * CarLink ana ekran yapılınca teybin kendi menüsü görünmez; uygulamalara buradan ulaşılır.
 */
@Composable
fun AppsScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    var apps by remember { mutableStateOf<List<AppInfo>?>(null) }
    LaunchedEffect(Unit) { apps = withContext(Dispatchers.IO) { ctx.listApps() } }

    Column(Modifier.fillMaxSize().background(C.Bg).padding(horizontal = 40.dp, vertical = 24.dp)) {
        Row(
            Modifier.clip(RoundedCornerShape(12.dp)).clickable { onBack() }.padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Ic(Icons.Filled.ArrowBack, 30, desc = "Geri")
            T("Uygulamalar", 30, weight = FontWeight.Bold)
        }
        Spacer(Modifier.height(8.dp))
        val list = apps
        when {
            list == null -> T("Yükleniyor…", 20, color = C.Sub)
            list.isEmpty() -> T("Uygulama bulunamadı", 20, color = C.Sub)
            else -> LazyVerticalGrid(
                columns = GridCells.Adaptive(160.dp),
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentPadding = PaddingValues(12.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                items(list, key = { it.pkg }) { AppTile(it) }
            }
        }
    }
}

@Composable
private fun AppTile(app: AppInfo) {
    val ctx = LocalContext.current
    var icon by remember(app.pkg) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(app.pkg) {
        icon = withContext(Dispatchers.IO) {
            try {
                ctx.packageManager.getApplicationIcon(app.pkg).toBitmap(128, 128).asImageBitmap()
            } catch (e: Exception) {
                null
            }
        }
    }
    Column(
        Modifier.fillMaxWidth().height(156.dp).neonCard(glow = 0.08f)
            .clickable {
                if (!ctx.launchPackage(app.pkg)) {
                    Toast.makeText(ctx, "${app.label} açılamadı", Toast.LENGTH_SHORT).show()
                }
            }
            .padding(horizontal = 10.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)
    ) {
        Box(Modifier.size(72.dp), contentAlignment = Alignment.Center) {
            val bmp = icon
            if (bmp != null) Image(bmp, contentDescription = null, modifier = Modifier.fillMaxSize())
            else Ic(Icons.Filled.Apps, 48, tint = C.AccentSoft)
        }
        T(app.label, 17, weight = FontWeight.Medium)
    }
}
