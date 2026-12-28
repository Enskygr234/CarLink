package com.carlink.app.data

import android.content.Context
import android.content.SharedPreferences

/** Basit ayar deposu. */
object Prefs {
    private lateinit var sp: SharedPreferences

    fun init(context: Context) {
        if (!::sp.isInitialized) {
            sp = context.applicationContext.getSharedPreferences("carlink", Context.MODE_PRIVATE)
        }
    }

    var keepScreenOn: Boolean
        get() = sp.getBoolean("keep_screen_on", true)
        set(v) = sp.edit().putBoolean("keep_screen_on", v).apply()

    /** Seçilen OBD2 (ELM327) adaptörünün Bluetooth adresi. */
    var obdAddress: String?
        get() = sp.getString("obd_address", null)
        set(v) = sp.edit().putString("obd_address", v).apply()

    var obdName: String
        get() = sp.getString("obd_name", "") ?: ""
        set(v) = sp.edit().putString("obd_name", v).apply()

    /** Motor hacmi (litre). Skoda Octavia 1.6 için 1.6. */
    var engineLiters: Double
        get() = sp.getFloat("engine_l", 1.6f).toDouble()
        set(v) = sp.edit().putFloat("engine_l", v.toFloat()).apply()

    /** OBD2 ekranları gösterilsin mi? Seçim yapılmadıysa yalnızca adaptör seçiliyse açık. */
    var useObd: Boolean
        get() = sp.getBoolean("use_obd", !obdAddress.isNullOrEmpty())
        set(v) = sp.edit().putBoolean("use_obd", v).apply()
}
