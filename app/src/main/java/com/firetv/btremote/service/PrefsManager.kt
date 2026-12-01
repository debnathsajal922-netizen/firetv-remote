package com.firetv.btremote.service

import android.content.Context

class PrefsManager(context: Context) {
    private val prefs = context.getSharedPreferences("firetv_remote_prefs", Context.MODE_PRIVATE)

    var savedTvAddress: String
        get() = prefs.getString("tv_address", "") ?: ""
        set(value) = prefs.edit().putString("tv_address", value).apply()

    var savedTvName: String
        get() = prefs.getString("tv_name", "") ?: ""
        set(value) = prefs.edit().putString("tv_name", value).apply()

    var autoConnectEnabled: Boolean
        get() = prefs.getBoolean("auto_connect", true)
        set(value) = prefs.edit().putBoolean("auto_connect", value).apply()

    var touchpadSensitivity: Float
        get() = prefs.getFloat("touchpad_sensitivity", 1.5f)
        set(value) = prefs.edit().putFloat("touchpad_sensitivity", value).apply()
}
