package com.firetv.btremote.service

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothHidDevice
import android.bluetooth.BluetoothHidDeviceAppSdpSettings
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Binder
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.firetv.btremote.MainActivity
import com.firetv.btremote.R
import com.firetv.btremote.hid.ConnectionStatus
import com.firetv.btremote.hid.HidDescriptors
import com.firetv.btremote.hid.HidStateHolder
import java.util.concurrent.Executors

class HidRemoteService : Service() {

    companion object {
        private const val CHANNEL_ID = "firetv_hid_channel"
        private const val NOTIFICATION_ID = 1001
        private const val AUTO_RECONNECT_INTERVAL_MS = 6000L
    }

    inner class LocalBinder : Binder() {
        fun getService(): HidRemoteService = this@HidRemoteService
    }

    private val binder = LocalBinder()
    private val mainHandler = Handler(Looper.getMainLooper())
    private val btExecutor = Executors.newSingleThreadExecutor()

    private lateinit var prefs: PrefsManager
    private var bluetoothAdapter: BluetoothAdapter? = null
    private var hidDevice: BluetoothHidDevice? = null
    private var connectedHost: BluetoothDevice? = null
    private var isHidRegistered = false

    private val autoReconnectRunnable = object : Runnable {
        override fun run() {
            attemptAutoConnect()
            mainHandler.postDelayed(this, AUTO_RECONNECT_INTERVAL_MS)
        }
    }

    private val btStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                BluetoothAdapter.ACTION_STATE_CHANGED -> {
                    val state = intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.ERROR)
                    if (state == BluetoothAdapter.STATE_ON) {
                        initHidProfile()
                    } else if (state == BluetoothAdapter.STATE_OFF) {
                        connectedHost = null
                        isHidRegistered = false
                        HidStateHolder.update {
                            it.copy(
                                status = ConnectionStatus.BLUETOOTH_OFF,
                                connectedDeviceName = "",
                                hidRegistered = false
                            )
                        }
                        updateNotification("Bluetooth বন্ধ আছে")
                    }
                }
                BluetoothDevice.ACTION_ACL_CONNECTED -> {
                    if (prefs.autoConnectEnabled && connectedHost == null) {
                        mainHandler.postDelayed({ attemptAutoConnect() }, 1000L)
                    }
                }
            }
        }
    }

    private val profileListener = object : BluetoothProfile.ServiceListener {
        @SuppressLint("MissingPermission")
        override fun onServiceConnected(profile: Int, proxy: BluetoothProfile) {
            if (profile == BluetoothProfile.HID_DEVICE) {
                hidDevice = proxy as BluetoothHidDevice
                registerHidApp()
            }
        }

        override fun onServiceDisconnected(profile: Int) {
            if (profile == BluetoothProfile.HID_DEVICE) {
                hidDevice = null
                connectedHost = null
                isHidRegistered = false
                HidStateHolder.update {
                    it.copy(
                        status = ConnectionStatus.DISCONNECTED,
                        connectedDeviceName = "",
                        hidRegistered = false
                    )
                }
            }
        }
    }

    private val hidCallback = object : BluetoothHidDevice.Callback() {
        @SuppressLint("MissingPermission")
        override fun onAppStatusChanged(pluggedDevice: BluetoothDevice?, registered: Boolean) {
            isHidRegistered = registered
            HidStateHolder.update { it.copy(hidRegistered = registered) }
            if (registered) {
                if (pluggedDevice != null) {
                    hidDevice?.connect(pluggedDevice)
                } else {
                    mainHandler.post { attemptAutoConnect() }
                }
            }
        }

        @SuppressLint("MissingPermission")
        override fun onConnectionStateChanged(device: BluetoothDevice, state: Int) {
            when (state) {
                BluetoothProfile.STATE_CONNECTED -> {
                    connectedHost = device
                    val name = safeDeviceName(device)
                    prefs.savedTvAddress = device.address
                    prefs.savedTvName = name
                    HidStateHolder.update {
                        it.copy(
                            status = ConnectionStatus.CONNECTED,
                            connectedDeviceName = name,
                            savedTvName = name,
                            savedTvAddress = device.address
                        )
                    }
                    updateNotification("কানেক্টেড: $name")
                }
                BluetoothProfile.STATE_CONNECTING -> {
                    HidStateHolder.update { it.copy(status = ConnectionStatus.CONNECTING) }
                    updateNotification("টিভির সাথে কানেক্ট হচ্ছে...")
                }
                BluetoothProfile.STATE_DISCONNECTED -> {
                    if (connectedHost?.address == device.address) {
                        connectedHost = null
                    }
                    HidStateHolder.update {
                        it.copy(
                            status = ConnectionStatus.DISCONNECTED,
                            connectedDeviceName = ""
                        )
                    }
                    updateNotification(
                        if (prefs.autoConnectEnabled) "টিভি অন হওয়ার অপেক্ষায় (Auto-Connect)"
                        else "ডিসকানেক্টেড"
                    )
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        prefs = PrefsManager(this)
        val btManager = getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        bluetoothAdapter = btManager?.adapter

        HidStateHolder.update {
            it.copy(
                savedTvName = prefs.savedTvName,
                savedTvAddress = prefs.savedTvAddress,
                autoConnectEnabled = prefs.autoConnectEnabled
            )
        }

        createNotificationChannel()
        startForegroundSafely("Fire TV Remote চালু আছে")

        val filter = IntentFilter().apply {
            addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
            addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
        }
        ContextCompat.registerReceiver(
            this,
            btStateReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )

        initHidProfile()
        mainHandler.postDelayed(autoReconnectRunnable, 2000L)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!isHidRegistered) {
            initHidProfile()
        } else if (connectedHost == null && prefs.autoConnectEnabled) {
            attemptAutoConnect()
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder = binder

    override fun onDestroy() {
        mainHandler.removeCallbacks(autoReconnectRunnable)
        try {
            unregisterReceiver(btStateReceiver)
        } catch (_: Exception) {
        }
        unregisterHidApp()
        btExecutor.shutdownNow()
        super.onDestroy()
    }

    fun hasBluetoothConnectPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    @SuppressLint("MissingPermission")
    fun initHidProfile() {
        if (!hasBluetoothConnectPermission()) {
            HidStateHolder.update { it.copy(status = ConnectionStatus.PERMISSION_NEEDED) }
            return
        }
        val adapter = bluetoothAdapter
        if (adapter == null || !adapter.isEnabled) {
            HidStateHolder.update { it.copy(status = ConnectionStatus.BLUETOOTH_OFF) }
            return
        }
        if (hidDevice != null) {
            if (!isHidRegistered) registerHidApp()
            return
        }
        val ok = adapter.getProfileProxy(this, profileListener, BluetoothProfile.HID_DEVICE)
        if (!ok) {
            HidStateHolder.update { it.copy(status = ConnectionStatus.HID_UNSUPPORTED) }
        }
    }

    @SuppressLint("MissingPermission")
    private fun registerHidApp() {
        val hid = hidDevice ?: return
        if (!hasBluetoothConnectPermission()) return

        val sdp = BluetoothHidDeviceAppSdpSettings(
            "FireTV BT Remote",
            "Offline Bluetooth Remote, Keyboard & Touchpad",
            "FireTVRemote",
            BluetoothHidDevice.SUBCLASS1_COMBO,
            HidDescriptors.COMPOSITE_DESCRIPTOR
        )

        val registered = hid.registerApp(sdp, null, null, btExecutor, hidCallback)
        if (!registered) {
            HidStateHolder.update { it.copy(status = ConnectionStatus.HID_UNSUPPORTED) }
        }
    }

    @SuppressLint("MissingPermission")
    private fun unregisterHidApp() {
        try {
            if (hasBluetoothConnectPermission()) {
                hidDevice?.unregisterApp()
                bluetoothAdapter?.closeProfileProxy(BluetoothProfile.HID_DEVICE, hidDevice)
            }
        } catch (_: Exception) {
        }
        hidDevice = null
        isHidRegistered = false
    }

    @SuppressLint("MissingPermission")
    fun connectToDevice(device: BluetoothDevice) {
        if (!hasBluetoothConnectPermission()) return
        prefs.savedTvAddress = device.address
        val name = safeDeviceName(device)
        prefs.savedTvName = name
        HidStateHolder.update {
            it.copy(
                savedTvAddress = device.address,
                savedTvName = name,
                status = ConnectionStatus.CONNECTING
            )
        }
        if (!isHidRegistered) {
            initHidProfile()
            return
        }
        hidDevice?.connect(device)
    }

    @SuppressLint("MissingPermission")
    fun disconnect() {
        if (!hasBluetoothConnectPermission()) return
        connectedHost?.let { hidDevice?.disconnect(it) }
    }

    fun setAutoConnect(enabled: Boolean) {
        prefs.autoConnectEnabled = enabled
        HidStateHolder.update { it.copy(autoConnectEnabled = enabled) }
        if (enabled && connectedHost == null) {
            attemptAutoConnect()
        }
    }

    @SuppressLint("MissingPermission")
    private fun attemptAutoConnect() {
        if (!prefs.autoConnectEnabled) return
        if (!hasBluetoothConnectPermission()) return
        val adapter = bluetoothAdapter ?: return
        if (!adapter.isEnabled) return
        if (connectedHost != null) return
        if (!isHidRegistered) {
            initHidProfile()
            return
        }
        val address = prefs.savedTvAddress
        if (address.isBlank()) return

        try {
            val device = adapter.getRemoteDevice(address)
            if (device.bondState == BluetoothDevice.BOND_BONDED) {
                hidDevice?.connect(device)
            }
        } catch (_: Exception) {
        }
    }

    @SuppressLint("MissingPermission")
    fun getPairedDevices(): List<BluetoothDevice> {
        if (!hasBluetoothConnectPermission()) return emptyList()
        return bluetoothAdapter?.bondedDevices?.toList().orEmpty()
    }

    // ================= HID REPORT SENDERS =================

    @SuppressLint("MissingPermission")
    fun sendKeyboardKey(keyCode: Byte, modifier: Byte = 0x00) {
        val hid = hidDevice ?: return
        val host = connectedHost ?: return
        if (!hasBluetoothConnectPermission()) return

        btExecutor.execute {
            val press = byteArrayOf(modifier, 0x00, keyCode, 0x00, 0x00, 0x00, 0x00, 0x00)
            val release = ByteArray(8)
            hid.sendReport(host, HidDescriptors.REPORT_ID_KEYBOARD, press)
            Thread.sleep(25)
            hid.sendReport(host, HidDescriptors.REPORT_ID_KEYBOARD, release)
        }
    }

    @SuppressLint("MissingPermission")
    fun sendText(text: String) {
        val hid = hidDevice ?: return
        val host = connectedHost ?: return
        if (!hasBluetoothConnectPermission()) return

        btExecutor.execute {
            val release = ByteArray(8)
            for (ch in text) {
                val mapped = HidDescriptors.charToHidKey(ch) ?: continue
                val press = byteArrayOf(mapped.first, 0x00, mapped.second, 0x00, 0x00, 0x00, 0x00, 0x00)
                hid.sendReport(host, HidDescriptors.REPORT_ID_KEYBOARD, press)
                Thread.sleep(25)
                hid.sendReport(host, HidDescriptors.REPORT_ID_KEYBOARD, release)
                Thread.sleep(20)
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun sendConsumerKey(usageCode: Int) {
        val hid = hidDevice ?: return
        val host = connectedHost ?: return
        if (!hasBluetoothConnectPermission()) return

        btExecutor.execute {
            val low = (usageCode and 0xFF).toByte()
            val high = ((usageCode shr 8) and 0xFF).toByte()
            val press = byteArrayOf(low, high)
            val release = byteArrayOf(0x00, 0x00)
            hid.sendReport(host, HidDescriptors.REPORT_ID_CONSUMER, press)
            Thread.sleep(30)
            hid.sendReport(host, HidDescriptors.REPORT_ID_CONSUMER, release)
        }
    }

    @SuppressLint("MissingPermission")
    fun sendMouseMove(dx: Int, dy: Int, wheel: Int = 0, buttons: Int = 0) {
        val hid = hidDevice ?: return
        val host = connectedHost ?: return
        if (!hasBluetoothConnectPermission()) return

        val clampedX = dx.coerceIn(-127, 127).toByte()
        val clampedY = dy.coerceIn(-127, 127).toByte()
        val clampedW = wheel.coerceIn(-127, 127).toByte()
        val report = byteArrayOf(buttons.toByte(), clampedX, clampedY, clampedW)

        btExecutor.execute {
            hid.sendReport(host, HidDescriptors.REPORT_ID_MOUSE, report)
        }
    }

    @SuppressLint("MissingPermission")
    fun sendMouseClick(buttonMask: Int) {
        val hid = hidDevice ?: return
        val host = connectedHost ?: return
        if (!hasBluetoothConnectPermission()) return

        btExecutor.execute {
            hid.sendReport(host, HidDescriptors.REPORT_ID_MOUSE, byteArrayOf(buttonMask.toByte(), 0, 0, 0))
            Thread.sleep(30)
            hid.sendReport(host, HidDescriptors.REPORT_ID_MOUSE, byteArrayOf(0, 0, 0, 0))
        }
    }

    @SuppressLint("MissingPermission")
    private fun safeDeviceName(device: BluetoothDevice): String {
        return try {
            device.name ?: device.address
        } catch (_: Exception) {
            device.address
        }
    }

    // ================= NOTIFICATION =================

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Fire TV Remote Service",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Keeps Bluetooth auto-connect active for Redmi Fire TV"
        }
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(channel)
    }

    private fun buildNotification(text: String): Notification {
        val openIntent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_remote_launcher)
            .setContentTitle("Fire TV Bluetooth Remote")
            .setContentText(text)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()
    }

    private fun startForegroundSafely(text: String) {
        val notification = buildNotification(text)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun updateNotification(text: String) {
        val manager = getSystemService(NotificationManager::class.java)
        manager.notify(NOTIFICATION_ID, buildNotification(text))
    }
}
