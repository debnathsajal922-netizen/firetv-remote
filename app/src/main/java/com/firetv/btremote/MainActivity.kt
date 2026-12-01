package com.firetv.btremote

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.firetv.btremote.hid.ConnectionStatus
import com.firetv.btremote.hid.HidDescriptors
import com.firetv.btremote.hid.HidStateHolder
import com.firetv.btremote.service.HidRemoteService
import com.firetv.btremote.service.PrefsManager
import com.firetv.btremote.ui.TouchpadView
import com.google.android.material.switchmaterial.SwitchMaterial
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private var remoteService: HidRemoteService? = null
    private var isBound = false
    private lateinit var prefs: PrefsManager

    private lateinit var tvStatus: TextView
    private lateinit var tvSavedDevice: TextView
    private lateinit var switchAutoConnect: SwitchMaterial

    private lateinit var panelRemote: LinearLayout
    private lateinit var panelTouchpad: LinearLayout
    private lateinit var panelKeyboard: LinearLayout

    private lateinit var tabRemote: Button
    private lateinit var tabTouchpad: Button
    private lateinit var tabKeyboard: Button

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            val localBinder = binder as HidRemoteService.LocalBinder
            remoteService = localBinder.getService()
            isBound = true
            remoteService?.initHidProfile()
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            remoteService = null
            isBound = false
        }
    }

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val allGranted = results.values.all { it }
        if (allGranted) {
            startAndBindService()
            remoteService?.initHidProfile()
        } else {
            Toast.makeText(
                this,
                "Bluetooth পারমিশন ছাড়া টিভি কানেক্ট করা যাবে না।",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        prefs = PrefsManager(this)

        bindViews()
        setupTabs()
        setupRemoteButtons()
        setupTouchpad()
        setupKeyboard()
        observeState()
        requestNeededPermissions()
    }

    override fun onStart() {
        super.onStart()
        if (hasRequiredPermissions()) {
            startAndBindService()
        }
    }

    override fun onStop() {
        super.onStop()
        if (isBound) {
            unbindService(serviceConnection)
            isBound = false
        }
    }

    private fun bindViews() {
        tvStatus = findViewById(R.id.tvStatus)
        tvSavedDevice = findViewById(R.id.tvSavedDevice)
        switchAutoConnect = findViewById(R.id.switchAutoConnect)

        panelRemote = findViewById(R.id.panelRemote)
        panelTouchpad = findViewById(R.id.panelTouchpad)
        panelKeyboard = findViewById(R.id.panelKeyboard)

        tabRemote = findViewById(R.id.tabRemote)
        tabTouchpad = findViewById(R.id.tabTouchpad)
        tabKeyboard = findViewById(R.id.tabKeyboard)

        switchAutoConnect.isChecked = prefs.autoConnectEnabled
        switchAutoConnect.setOnCheckedChangeListener { _, isChecked ->
            remoteService?.setAutoConnect(isChecked)
        }

        findViewById<Button>(R.id.btnSelectTv).setOnClickListener {
            showPairedTvDialog()
        }
    }

    private fun setupTabs() {
        fun selectTab(index: Int) {
            panelRemote.visibility = if (index == 0) View.VISIBLE else View.GONE
            panelTouchpad.visibility = if (index == 1) View.VISIBLE else View.GONE
            panelKeyboard.visibility = if (index == 2) View.VISIBLE else View.GONE

            val activeBg = ContextCompat.getColor(this, R.color.accent_blue)
            val inactiveBg = ContextCompat.getColor(this, R.color.card_bg)
            tabRemote.setBackgroundColor(if (index == 0) activeBg else inactiveBg)
            tabTouchpad.setBackgroundColor(if (index == 1) activeBg else inactiveBg)
            tabKeyboard.setBackgroundColor(if (index == 2) activeBg else inactiveBg)
        }

        tabRemote.setOnClickListener { selectTab(0) }
        tabTouchpad.setOnClickListener { selectTab(1) }
        tabKeyboard.setOnClickListener { selectTab(2) }
        selectTab(0)
    }

    private fun setupRemoteButtons() {
        fun bindKey(id: Int, action: () -> Unit) {
            findViewById<View>(id).setOnClickListener { v ->
                v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                action()
            }
        }

        bindKey(R.id.btnUp) { remoteService?.sendKeyboardKey(HidDescriptors.KEY_UP) }
        bindKey(R.id.btnDown) { remoteService?.sendKeyboardKey(HidDescriptors.KEY_DOWN) }
        bindKey(R.id.btnLeft) { remoteService?.sendKeyboardKey(HidDescriptors.KEY_LEFT) }
        bindKey(R.id.btnRight) { remoteService?.sendKeyboardKey(HidDescriptors.KEY_RIGHT) }
        bindKey(R.id.btnOk) { remoteService?.sendKeyboardKey(HidDescriptors.KEY_ENTER) }

        bindKey(R.id.btnBack) { remoteService?.sendConsumerKey(HidDescriptors.CONSUMER_BACK) }
        bindKey(R.id.btnHome) { remoteService?.sendConsumerKey(HidDescriptors.CONSUMER_HOME) }
        bindKey(R.id.btnPlayPause) { remoteService?.sendConsumerKey(HidDescriptors.CONSUMER_PLAY_PAUSE) }
        bindKey(R.id.btnVolUp) { remoteService?.sendConsumerKey(HidDescriptors.CONSUMER_VOLUME_UP) }
        bindKey(R.id.btnVolDown) { remoteService?.sendConsumerKey(HidDescriptors.CONSUMER_VOLUME_DOWN) }
        bindKey(R.id.btnMute) { remoteService?.sendConsumerKey(HidDescriptors.CONSUMER_MUTE) }
        bindKey(R.id.btnPower) { remoteService?.sendConsumerKey(HidDescriptors.CONSUMER_POWER) }
    }

    private fun setupTouchpad() {
        val touchpad = findViewById<TouchpadView>(R.id.touchpadView)
        val seekSpeed = findViewById<SeekBar>(R.id.seekMouseSpeed)

        touchpad.sensitivity = prefs.touchpadSensitivity
        seekSpeed.progress = ((prefs.touchpadSensitivity - 0.5f) * 10).toInt().coerceIn(0, 30)

        seekSpeed.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                val speed = 0.5f + (progress / 10f)
                touchpad.sensitivity = speed
                prefs.touchpadSensitivity = speed
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        touchpad.onMove = { dx, dy -> remoteService?.sendMouseMove(dx, dy) }
        touchpad.onScroll = { wheel -> remoteService?.sendMouseMove(0, 0, wheel = wheel) }
        touchpad.onTapClick = { remoteService?.sendMouseClick(1) }

        findViewById<Button>(R.id.btnLeftClick).setOnClickListener {
            it.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            remoteService?.sendMouseClick(1)
        }
        findViewById<Button>(R.id.btnRightClick).setOnClickListener {
            it.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            remoteService?.sendMouseClick(2)
        }
    }

    private fun setupKeyboard() {
        val editInput = findViewById<EditText>(R.id.editKeyboardInput)

        findViewById<Button>(R.id.btnSendText).setOnClickListener {
            val text = editInput.text.toString()
            if (text.isNotEmpty()) {
                remoteService?.sendText(text)
                editInput.text.clear()
            }
        }
        findViewById<Button>(R.id.btnKeyBackspace).setOnClickListener {
            remoteService?.sendKeyboardKey(HidDescriptors.KEY_BACKSPACE)
        }
        findViewById<Button>(R.id.btnKeyEnter).setOnClickListener {
            remoteService?.sendKeyboardKey(HidDescriptors.KEY_ENTER)
        }
        findViewById<Button>(R.id.btnKeySpace).setOnClickListener {
            remoteService?.sendKeyboardKey(HidDescriptors.KEY_SPACE)
        }
        findViewById<Button>(R.id.btnKeyEsc).setOnClickListener {
            remoteService?.sendKeyboardKey(HidDescriptors.KEY_ESC)
        }
    }

    private fun observeState() {
        lifecycleScope.launch {
            HidStateHolder.state.collect { state ->
                val statusText = when (state.status) {
                    ConnectionStatus.CONNECTED -> "কানেক্টেড: ${state.connectedDeviceName}"
                    ConnectionStatus.CONNECTING -> "টিভির সাথে কানেক্ট হচ্ছে..."
                    ConnectionStatus.DISCONNECTED -> "ডিসকানেক্টেড (টিভি অন হলে অটো-কানেক্ট হবে)"
                    ConnectionStatus.BLUETOOTH_OFF -> "ফোনের Bluetooth অন করুন"
                    ConnectionStatus.PERMISSION_NEEDED -> "Bluetooth পারমিশন দিন"
                    ConnectionStatus.HID_UNSUPPORTED -> "এই ফোনে Bluetooth HID সাপোর্ট পাওয়া যায়নি"
                }
                tvStatus.text = statusText
                tvStatus.setTextColor(
                    ContextCompat.getColor(
                        this@MainActivity,
                        if (state.status == ConnectionStatus.CONNECTED) R.color.status_green
                        else R.color.status_amber
                    )
                )

                tvSavedDevice.text = if (state.savedTvName.isNotBlank()) {
                    "সেভ করা টিভি: ${state.savedTvName}"
                } else {
                    "কোনো টিভি সিলেক্ট করা হয়নি — 'Select TV' চাপুন"
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun showPairedTvDialog() {
        if (!hasRequiredPermissions()) {
            requestNeededPermissions()
            return
        }
        val paired: List<BluetoothDevice> = remoteService?.getPairedDevices().orEmpty()
        if (paired.isEmpty()) {
            AlertDialog.Builder(this)
                .setTitle("কোনো পেয়ার করা টিভি পাওয়া যায়নি")
                .setMessage("প্রথমে Redmi Fire TV এর Settings > Controllers & Bluetooth Devices > Other Bluetooth Devices এ গিয়ে আপনার ফোনটি পেয়ার করুন।")
                .setPositiveButton("Bluetooth Settings খুলুন") { _, _ ->
                    startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
                }
                .setNegativeButton("বাতিল", null)
                .show()
            return
        }

        val names = paired.map { "${it.name ?: "Unknown"} (${it.address})" }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("আপনার Redmi Fire TV সিলেক্ট করুন")
            .setItems(names) { _, which ->
                remoteService?.connectToDevice(paired[which])
            }
            .setNeutralButton("Bluetooth Settings") { _, _ ->
                startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
            }
            .setNegativeButton("বাতিল", null)
            .show()
    }

    private fun requiredPermissions(): Array<String> {
        val list = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            list.add(Manifest.permission.BLUETOOTH_CONNECT)
            list.add(Manifest.permission.BLUETOOTH_SCAN)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            list.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        return list.toTypedArray()
    }

    private fun hasRequiredPermissions(): Boolean {
        return requiredPermissions().all {
            ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
        }
    }

    private fun requestNeededPermissions() {
        val missing = requiredPermissions().filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isNotEmpty()) {
            permissionLauncher.launch(missing.toTypedArray())
        } else {
            startAndBindService()
        }
    }

    private fun startAndBindService() {
        val intent = Intent(this, HidRemoteService::class.java)
        ContextCompat.startForegroundService(this, intent)
        if (!isBound) {
            bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE)
        }
    }
}
