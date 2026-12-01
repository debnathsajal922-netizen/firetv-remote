package com.firetv.btremote.service

import android.bluetooth.BluetoothAdapter
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val prefs = PrefsManager(context)
        if (!prefs.autoConnectEnabled || prefs.savedTvAddress.isBlank()) return

        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED -> {
                startHidService(context)
            }
            BluetoothAdapter.ACTION_STATE_CHANGED -> {
                val state = intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.ERROR)
                if (state == BluetoothAdapter.STATE_ON) {
                    startHidService(context)
                }
            }
        }
    }

    private fun startHidService(context: Context) {
        try {
            val serviceIntent = Intent(context, HidRemoteService::class.java)
            ContextCompat.startForegroundService(context, serviceIntent)
        } catch (_: Exception) {
            // Android 12+ may restrict background foreground-service launch in some OEM ROMs
        }
    }
}
