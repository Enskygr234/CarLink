package com.carlink.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast

/** Bir uygulamayı güvenle açar, bulunamazsa uyarı gösterir. */
fun Context.launch(intent: Intent) {
    try {
        startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (e: Exception) {
        Toast.makeText(this, "Uygun uygulama bulunamadı", Toast.LENGTH_SHORT).show()
    }
}

fun Context.openMaps() = launch(Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=")))

fun Context.openMusic() =
    launch(Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MUSIC))

fun Context.openDialer() = launch(Intent(Intent.ACTION_DIAL))

fun Context.openBluetoothSettings() = launch(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))

fun Context.openWifiSettings() = launch(Intent(Settings.ACTION_WIFI_SETTINGS))

fun Context.openLocationSettings() = launch(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))

fun Context.openSystemSettings() = launch(Intent(Settings.ACTION_SETTINGS))

fun Context.openNotificationAccess() =
    launch(Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"))

fun Context.openHomeAppSettings() = launch(Intent(Settings.ACTION_HOME_SETTINGS))
