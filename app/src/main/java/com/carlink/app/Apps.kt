package com.carlink.app

import android.content.Context
import android.content.Intent
import java.util.Locale

/** Teypte yüklü, açılabilen bir uygulama. */
data class AppInfo(val label: String, val pkg: String)

/** Menüde simgesi olan tüm uygulamalar (CarLink hariç), ada göre sıralı. */
fun Context.listApps(): List<AppInfo> = try {
    val main = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    packageManager.queryIntentActivities(main, 0)
        .map { AppInfo(it.loadLabel(packageManager).toString(), it.activityInfo.packageName) }
        .filter { it.pkg != packageName }
        .distinctBy { it.pkg }
        .sortedBy { it.label.lowercase(Locale("tr")) }
} catch (e: Exception) {
    emptyList()
}

/** Hem Android Auto hem CarPlay açabilen teyp uygulamaları. */
private val LINK_KEYS = listOf(
    "zlink", "zjinnova", "tlink", "carbit", "autokit", "carlinkit",
    "phonelink", "easyconn"
)
private val ANDROID_KEYS = listOf("headunit", "gb.xxy.hr", "android auto", "androidauto")
private val IPHONE_KEYS = listOf("carplay")

/** Teypteki telefon bağlantı uygulamaları. ZLINK varsa en başta gelir. */
fun Context.findPhoneLinkApps(android: Boolean): List<AppInfo> {
    val keys = LINK_KEYS + if (android) ANDROID_KEYS else IPHONE_KEYS
    return listApps()
        // Google'ın telefon uygulaması teybi alıcıya çevirmez
        .filter { it.pkg != "com.google.android.projection.gearhead" }
        .filter { app ->
            val text = (app.pkg + " " + app.label).lowercase(Locale.ROOT)
            keys.any { text.contains(it) }
        }
        .sortedByDescending {
            val text = (it.pkg + " " + it.label).lowercase(Locale.ROOT)
            text.contains("zlink") || text.contains("zjinnova")
        }
}

/** Paket adıyla bir uygulamayı açar. Açabildiyse true döner. */
fun Context.launchPackage(pkg: String): Boolean {
    val intent = packageManager.getLaunchIntentForPackage(pkg) ?: return false
    return try {
        startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (e: Exception) {
        false
    }
}
