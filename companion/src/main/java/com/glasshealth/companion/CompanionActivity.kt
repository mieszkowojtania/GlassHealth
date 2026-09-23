package com.glasshealth.companion

import android.Manifest
import android.R as AndroidR
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SwitchCompat
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.google.android.material.slider.Slider
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.concurrent.thread
import kotlin.math.abs

class CompanionActivity : AppCompatActivity() {

    private lateinit var spPairedDevices: Spinner
    private lateinit var btnRefreshDevices: Button
    private lateinit var btnConnectDevice: Button
    private lateinit var tvConnectionStatus: TextView

    private lateinit var etSubjectTitle: EditText
    private lateinit var etHeight: EditText
    private lateinit var etAge: EditText
    private lateinit var etBadgeId: EditText

    private lateinit var tvHeartRateLabel: TextView
    private lateinit var sliderHeartRate: Slider

    private lateinit var tvBodyTempLabel: TextView
    private lateinit var sliderBodyTemp: Slider
    private lateinit var btnFetchLiveTemp: Button
    private lateinit var tvWeatherStatus: TextView

    private lateinit var tvWeightLabel: TextView
    private lateinit var sliderWeight: Slider
    private lateinit var etWeight: EditText
    private var isUpdatingWeight = false

    private lateinit var etBloodPressure: EditText

    private lateinit var tvOxygenLabel: TextView
    private lateinit var sliderOxygen: Slider

    private lateinit var tvRespiratoryLabel: TextView
    private lateinit var sliderRespiratory: Slider

    private lateinit var switchAutoSync: SwitchCompat
    private lateinit var btnSyncToGlass: Button
    private lateinit var tvLastSyncStatus: TextView

    private var pairedDevicesList = mutableListOf<BluetoothDevice>()
    private var clientThread: BluetoothClientThread? = null

    private val autoUpdateHandler = Handler(Looper.getMainLooper())
    private val autoUpdateRunnable = object : Runnable {
        override fun run() {
            fetchLiveWeatherTemp()
            autoUpdateHandler.postDelayed(this, 10 * 60 * 1000L)
        }
    }

    fun fetchLiveWeatherTemp() {
        fetchLiveTemperature()
    }

    override fun onResume() {
        super.onResume()
        autoUpdateHandler.postDelayed(autoUpdateRunnable, 10 * 60 * 1000L)
    }

    override fun onPause() {
        super.onPause()
        autoUpdateHandler.removeCallbacks(autoUpdateRunnable)
    }

    companion object {
        private const val TAG = "CompanionActivity"
        private const val REQUEST_CODE_PERMISSIONS = 1001
        private const val REQUEST_CODE_LOCATION_PERMISSIONS = 1002
        val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            setContentView(R.layout.activity_companion)
            initViews()
            setupListeners()
            loadPairedDevices()
        } catch (e: Exception) {
            Log.e(TAG, "Fatal startup crash prevented in onCreate", e)
            Toast.makeText(this, "Startup error: ${e.localizedMessage ?: "Unknown error"}", Toast.LENGTH_LONG).show()
        }
    }

    private fun initViews() {
        try {
            spPairedDevices = findViewById(R.id.spPairedDevices) ?: return
            btnRefreshDevices = findViewById(R.id.btnRefreshDevices) ?: return
            btnConnectDevice = findViewById(R.id.btnConnectDevice) ?: return
            tvConnectionStatus = findViewById(R.id.tvConnectionStatus) ?: return

            etSubjectTitle = findViewById(R.id.etSubjectTitle) ?: return
            etHeight = findViewById(R.id.etHeight) ?: return
            etAge = findViewById(R.id.etAge) ?: return
            etBadgeId = findViewById(R.id.etBadgeId) ?: return

            tvHeartRateLabel = findViewById(R.id.tvHeartRateLabel) ?: return
            sliderHeartRate = findViewById(R.id.sliderHeartRate) ?: return

            tvBodyTempLabel = findViewById(R.id.tvBodyTempLabel) ?: return
            sliderBodyTemp = findViewById(R.id.sliderBodyTemp) ?: return
            btnFetchLiveTemp = findViewById(R.id.btnFetchLiveTemp) ?: return
            tvWeatherStatus = findViewById(R.id.tvWeatherStatus) ?: return

            tvWeightLabel = findViewById(R.id.tvWeightLabel) ?: return
            sliderWeight = findViewById(R.id.sliderWeight) ?: return
            etWeight = findViewById(R.id.etWeight) ?: return

            etBloodPressure = findViewById(R.id.etBloodPressure) ?: return

            tvOxygenLabel = findViewById(R.id.tvOxygenLabel) ?: return
            sliderOxygen = findViewById(R.id.sliderOxygen) ?: return

            tvRespiratoryLabel = findViewById(R.id.tvRespiratoryLabel) ?: return
            sliderRespiratory = findViewById(R.id.sliderRespiratory) ?: return

            switchAutoSync = findViewById(R.id.switchAutoSync) ?: return
            btnSyncToGlass = findViewById(R.id.btnSyncToGlass) ?: return
            tvLastSyncStatus = findViewById(R.id.tvLastSyncStatus) ?: return
        } catch (e: Exception) {
            Log.e(TAG, "Error binding views in initViews", e)
        }
    }

    private fun setupListeners() {
        try {
            btnRefreshDevices.setOnClickListener {
                checkAndRequestPermissions {
                    loadPairedDevices()
                }
            }

            btnConnectDevice.setOnClickListener {
                checkAndRequestPermissions {
                    toggleConnection()
                }
            }

            if (::sliderHeartRate.isInitialized) {
                sliderHeartRate.addOnChangeListener { _, value, fromUser ->
                    if (::tvHeartRateLabel.isInitialized) {
                        tvHeartRateLabel.text = "Heart Rate: ${value.toInt()} BPM"
                    }
                    if (fromUser && ::switchAutoSync.isInitialized && switchAutoSync.isChecked) {
                        syncDataToGlass()
                    }
                }
            }

            if (::sliderBodyTemp.isInitialized) {
                sliderBodyTemp.addOnChangeListener { _, value, fromUser ->
                    if (::tvBodyTempLabel.isInitialized) {
                        tvBodyTempLabel.text = String.format(Locale.US, "Body Temp: %.1f°C", value)
                    }
                    if (fromUser && ::switchAutoSync.isInitialized && switchAutoSync.isChecked) {
                        syncDataToGlass()
                    }
                }
            }

            if (::btnFetchLiveTemp.isInitialized) {
                btnFetchLiveTemp.setOnClickListener {
                    fetchLiveTemperature()
                }
            }

            if (::sliderWeight.isInitialized && ::etWeight.isInitialized && ::tvWeightLabel.isInitialized) {
                sliderWeight.addOnChangeListener { _, value, fromUser ->
                    if (isUpdatingWeight) return@addOnChangeListener
                    isUpdatingWeight = true
                    val weightStr = String.format(Locale.US, "%.1fkg", value)
                    tvWeightLabel.text = String.format(Locale.US, "Weight: %.1f kg", value)
                    if (etWeight.text.toString() != weightStr) {
                        etWeight.setText(weightStr)
                    }
                    isUpdatingWeight = false
                    if (fromUser && ::switchAutoSync.isInitialized && switchAutoSync.isChecked) {
                        syncDataToGlass()
                    }
                }

                etWeight.addTextChangedListener(object : TextWatcher {
                    override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                    override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
                    override fun afterTextChanged(s: Editable?) {
                        if (isUpdatingWeight) return
                        val text = s?.toString() ?: ""
                        val cleaned = text.lowercase().replace("kg", "").trim()
                        val weightVal = cleaned.toDoubleOrNull()
                        if (weightVal != null) {
                            val floatVal = weightVal.toFloat()
                            if (floatVal in sliderWeight.valueFrom..sliderWeight.valueTo && abs(sliderWeight.value - floatVal) > 0.01f) {
                                isUpdatingWeight = true
                                sliderWeight.value = floatVal
                                tvWeightLabel.text = String.format(Locale.US, "Weight: %.1f kg", floatVal)
                                isUpdatingWeight = false
                            }
                        }
                        if (::switchAutoSync.isInitialized && switchAutoSync.isChecked) {
                            syncDataToGlass()
                        }
                    }
                })
            }

            if (::sliderOxygen.isInitialized && ::tvOxygenLabel.isInitialized) {
                sliderOxygen.addOnChangeListener { _, value, fromUser ->
                    tvOxygenLabel.text = "Oxygen (SpO2): ${value.toInt()}%"
                    if (fromUser && ::switchAutoSync.isInitialized && switchAutoSync.isChecked) {
                        syncDataToGlass()
                    }
                }
            }

            if (::sliderRespiratory.isInitialized && ::tvRespiratoryLabel.isInitialized) {
                sliderRespiratory.addOnChangeListener { _, value, fromUser ->
                    tvRespiratoryLabel.text = "Respiratory Rate: ${value.toInt()}/m"
                    if (fromUser && ::switchAutoSync.isInitialized && switchAutoSync.isChecked) {
                        syncDataToGlass()
                    }
                }
            }

            val autoSyncTextWatcher = object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
                override fun afterTextChanged(s: Editable?) {
                    if (::switchAutoSync.isInitialized && switchAutoSync.isChecked) {
                        syncDataToGlass()
                    }
                }
            }

            if (::etSubjectTitle.isInitialized) etSubjectTitle.addTextChangedListener(autoSyncTextWatcher)
            if (::etHeight.isInitialized) etHeight.addTextChangedListener(autoSyncTextWatcher)
            if (::etAge.isInitialized) etAge.addTextChangedListener(autoSyncTextWatcher)
            if (::etBadgeId.isInitialized) etBadgeId.addTextChangedListener(autoSyncTextWatcher)
            if (::etBloodPressure.isInitialized) etBloodPressure.addTextChangedListener(autoSyncTextWatcher)

            if (::btnSyncToGlass.isInitialized) {
                btnSyncToGlass.setOnClickListener {
                    syncDataToGlass()
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error setting up listeners", e)
        }
    }

    private fun checkAndRequestPermissions(onGranted: () -> Unit) {
        val permissions = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
                permissions.add(Manifest.permission.BLUETOOTH_CONNECT)
            }
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_SCAN) != PackageManager.PERMISSION_GRANTED) {
                permissions.add(Manifest.permission.BLUETOOTH_SCAN)
            }
        } else {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                permissions.add(Manifest.permission.ACCESS_FINE_LOCATION)
            }
        }

        if (permissions.isNotEmpty()) {
            try {
                ActivityCompat.requestPermissions(this, permissions.toTypedArray(), REQUEST_CODE_PERMISSIONS)
            } catch (e: Exception) {
                Log.e(TAG, "Error requesting permissions", e)
            }
        } else {
            onGranted()
        }
    }

    private fun fetchLiveTemperature() {
        val fineGranted = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarseGranted = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

        if (!fineGranted && !coarseGranted) {
            try {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION),
                    REQUEST_CODE_LOCATION_PERMISSIONS
                )
            } catch (e: Exception) {
                Log.e(TAG, "Error requesting location permissions", e)
            }
            return
        }

        if (::tvWeatherStatus.isInitialized) {
            tvWeatherStatus.text = "Acquiring GPS location..."
        }

        var location: Location? = null
        try {
            val locationManager = getSystemService(LOCATION_SERVICE) as? LocationManager
            if (locationManager != null) {
                if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                    location = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                }
                if (location == null && locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                    location = locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
                }
                if (location == null && locationManager.isProviderEnabled(LocationManager.PASSIVE_PROVIDER)) {
                    location = locationManager.getLastKnownLocation(LocationManager.PASSIVE_PROVIDER)
                }
            }
        } catch (e: SecurityException) {
            Log.e(TAG, "Location permission missing", e)
        } catch (e: Exception) {
            Log.e(TAG, "Error getting location", e)
        }

        if (location != null) {
            fetchOpenMeteoTemperature(location.latitude, location.longitude)
        } else {
            if (::tvWeatherStatus.isInitialized) {
                tvWeatherStatus.text = "GPS fix unavailable. Using default coordinates (51.5, -0.1)..."
            }
            fetchOpenMeteoTemperature(51.5, -0.1)
        }
    }

    private fun fetchOpenMeteoTemperature(lat: Double, lon: Double) {
        if (::tvWeatherStatus.isInitialized) {
            tvWeatherStatus.text = String.format(Locale.US, "Fetching temp for %.4f, %.4f...", lat, lon)
        }

        thread {
            try {
                val urlString = "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current=temperature_2m"
                val url = URL(urlString)
                val connection = url.openConnection() as HttpURLConnection
                connection.requestMethod = "GET"
                connection.connectTimeout = 8000
                connection.readTimeout = 8000

                val responseCode = connection.responseCode
                if (responseCode == HttpURLConnection.HTTP_OK) {
                    val stream = connection.inputStream
                    val reader = BufferedReader(InputStreamReader(stream, Charsets.UTF_8))
                    val responseStr = reader.use { it.readText() }

                    val json = JSONObject(responseStr)
                    if (json.has("current")) {
                        val currentObj = json.getJSONObject("current")
                        val tempC = currentObj.getDouble("temperature_2m")

                        runOnUiThread {
                            try {
                                val tempFormatted = String.format(Locale.US, "%.1f", tempC)
                                val floatVal = tempC.toFloat()

                                if (::sliderBodyTemp.isInitialized) {
                                    if (floatVal < sliderBodyTemp.valueFrom) {
                                        sliderBodyTemp.valueFrom = floatVal
                                    }
                                    if (floatVal > sliderBodyTemp.valueTo) {
                                        sliderBodyTemp.valueTo = floatVal
                                    }
                                    sliderBodyTemp.value = floatVal
                                }
                                if (::tvBodyTempLabel.isInitialized) {
                                    tvBodyTempLabel.text = "Body Temp: ${tempFormatted}°C"
                                }
                                if (::tvWeatherStatus.isInitialized) {
                                    tvWeatherStatus.text = String.format(Locale.US, "Live Temp: %.1f°C (Lat: %.2f, Lon: %.2f)", tempC, lat, lon)
                                }

                                syncDataToGlass()
                            } catch (e: Exception) {
                                Log.e(TAG, "Error updating temperature UI", e)
                            }
                        }
                    } else {
                        runOnUiThread {
                            if (::tvWeatherStatus.isInitialized) {
                                tvWeatherStatus.text = "Invalid weather data received"
                            }
                        }
                    }
                } else {
                    runOnUiThread {
                        if (::tvWeatherStatus.isInitialized) {
                            tvWeatherStatus.text = "HTTP error $responseCode fetching temp"
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error fetching temperature from Open-Meteo", e)
                runOnUiThread {
                    if (::tvWeatherStatus.isInitialized) {
                        tvWeatherStatus.text = "Error: ${e.localizedMessage ?: "Failed to fetch weather"}"
                    }
                }
            }
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        try {
            if (requestCode == REQUEST_CODE_PERMISSIONS) {
                if (grantResults.isNotEmpty() && grantResults.all { it == PackageManager.PERMISSION_GRANTED }) {
                    loadPairedDevices()
                } else {
                    Toast.makeText(this, "Bluetooth permissions required for companion app", Toast.LENGTH_SHORT).show()
                }
            } else if (requestCode == REQUEST_CODE_LOCATION_PERMISSIONS) {
                if (grantResults.isNotEmpty() && grantResults.any { it == PackageManager.PERMISSION_GRANTED }) {
                    fetchLiveTemperature()
                } else {
                    Toast.makeText(this, "Location permission required to fetch local weather", Toast.LENGTH_SHORT).show()
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error in onRequestPermissionsResult", e)
        }
    }

    private fun loadPairedDevices() {
        pairedDevicesList.clear()
        val displayNames = mutableListOf<String>()

        val adapter = try {
            @Suppress("DEPRECATION")
            BluetoothAdapter.getDefaultAdapter()
        } catch (e: Exception) {
            Log.e(TAG, "Error getting BluetoothAdapter", e)
            null
        }

        if (adapter != null) {
            try {
                if (adapter.isEnabled) {
                    val bonded = adapter.bondedDevices
                    if (!bonded.isNullOrEmpty()) {
                        for (device in bonded) {
                            pairedDevicesList.add(device)
                            val name = try { device.name ?: device.address } catch (_: SecurityException) { device.address }
                            displayNames.add("$name (${device.address})")
                        }
                    }
                }
            } catch (e: SecurityException) {
                Log.w(TAG, "Bluetooth permission not granted for bondedDevices", e)
                displayNames.add("Bluetooth permission required (Tap Connect)")
            } catch (e: Exception) {
                Log.e(TAG, "Error loading bonded devices", e)
            }
        }

        if (displayNames.isEmpty()) {
            displayNames.add("No Paired Devices Found")
        }

        try {
            if (::spPairedDevices.isInitialized) {
                val spinnerAdapter = ArrayAdapter(this, AndroidR.layout.simple_spinner_item, displayNames)
                spinnerAdapter.setDropDownViewResource(AndroidR.layout.simple_spinner_dropdown_item)
                spPairedDevices.adapter = spinnerAdapter
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error setting spinner adapter", e)
        }
    }

    private fun toggleConnection() {
        if (clientThread != null) {
            // Disconnect
            clientThread?.disconnect()
            clientThread = null
            if (::btnConnectDevice.isInitialized) btnConnectDevice.text = "Connect"
            if (::tvConnectionStatus.isInitialized) {
                tvConnectionStatus.text = "Status: Disconnected"
                tvConnectionStatus.setTextColor(ContextCompat.getColor(this, AndroidR.color.holo_red_light))
            }
            return
        }

        if (pairedDevicesList.isEmpty() || !::spPairedDevices.isInitialized || spPairedDevices.selectedItemPosition >= pairedDevicesList.size) {
            Toast.makeText(this, "Please select a valid paired device", Toast.LENGTH_SHORT).show()
            return
        }

        val selectedDevice = pairedDevicesList[spPairedDevices.selectedItemPosition]

        clientThread = BluetoothClientThread(selectedDevice, SPP_UUID, object : BluetoothClientThread.ConnectionListener {
            override fun onConnecting() {
                runOnUiThread {
                    if (::btnConnectDevice.isInitialized) btnConnectDevice.text = "Connecting..."
                    if (::tvConnectionStatus.isInitialized) {
                        tvConnectionStatus.text = "Status: Connecting to ${selectedDevice.address}..."
                        tvConnectionStatus.setTextColor(ContextCompat.getColor(this@CompanionActivity, AndroidR.color.holo_orange_light))
                    }
                }
            }

            override fun onConnected(deviceName: String) {
                runOnUiThread {
                    if (::btnConnectDevice.isInitialized) btnConnectDevice.text = "Disconnect"
                    if (::tvConnectionStatus.isInitialized) {
                        tvConnectionStatus.text = "Status: Connected to $deviceName"
                        tvConnectionStatus.setTextColor(ContextCompat.getColor(this@CompanionActivity, AndroidR.color.holo_green_light))
                    }
                    Toast.makeText(this@CompanionActivity, "Connected to $deviceName", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onDisconnected(reason: String) {
                runOnUiThread {
                    if (::btnConnectDevice.isInitialized) btnConnectDevice.text = "Connect"
                    if (::tvConnectionStatus.isInitialized) {
                        tvConnectionStatus.text = "Status: Disconnected ($reason)"
                        tvConnectionStatus.setTextColor(ContextCompat.getColor(this@CompanionActivity, AndroidR.color.holo_red_light))
                    }
                    clientThread = null
                }
            }
        })

        clientThread?.start()
    }

    private fun getPhoneBatteryPercent(): Int {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                val bm = getSystemService(BATTERY_SERVICE) as? BatteryManager
                val capacity = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
                if (capacity != null && capacity >= 0) {
                    return capacity
                }
            }
            val batteryIntent = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
            if (level >= 0 && scale > 0) {
                (level * 100) / scale
            } else {
                100
            }
        } catch (e: Exception) {
            100
        }
    }

    private fun syncDataToGlass() {
        try {
            val weightStr = if (::etWeight.isInitialized) etWeight.text.toString().ifEmpty { String.format(Locale.US, "%.1fkg", if (::sliderWeight.isInitialized) sliderWeight.value else 70f) } else "70kg"
            val cleanedWeight = weightStr.lowercase().replace("kg", "").trim()
            val weightKgVal = cleanedWeight.toDoubleOrNull() ?: (if (::sliderWeight.isInitialized) sliderWeight.value.toDouble() else 70.0)
            val tempVal = String.format(Locale.US, "%.1f", if (::sliderBodyTemp.isInitialized) sliderBodyTemp.value else 36.9).toDoubleOrNull() ?: 36.9
            val tempStr = String.format(Locale.US, "%.1f°C", if (::sliderBodyTemp.isInitialized) sliderBodyTemp.value else 36.9)
            val phoneBatteryVal = getPhoneBatteryPercent()

            val json = JSONObject().apply {
                put("title", if (::etSubjectTitle.isInitialized) etSubjectTitle.text.toString().ifEmpty { "Mango" } else "Mango")
                put("height", if (::etHeight.isInitialized) etHeight.text.toString().ifEmpty { "165cm" } else "165cm")
                put("age", if (::etAge.isInitialized) etAge.text.toString().ifEmpty { "22y" } else "22y")
                put("badgeId", if (::etBadgeId.isInitialized) etBadgeId.text.toString().ifEmpty { "#62100" } else "#62100")
                put("heartRate", if (::sliderHeartRate.isInitialized) sliderHeartRate.value.toInt() else 75)
                put("temp", tempVal)
                put("bodyTemperature", tempStr)
                put("bloodPressure", if (::etBloodPressure.isInitialized) etBloodPressure.text.toString().ifEmpty { "115/76" } else "115/76")
                put("oxygen", "${if (::sliderOxygen.isInitialized) sliderOxygen.value.toInt() else 98}% O2")
                put("respiratoryRate", "${if (::sliderRespiratory.isInitialized) sliderRespiratory.value.toInt() else 16}/m")
                put("weight", weightStr)
                put("weightKg", weightKgVal)
                put("phoneBattery", phoneBatteryVal)
            }

            val jsonStr = json.toString()
            val success = clientThread?.sendData(jsonStr) ?: false

            val timeStr = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
            if (::tvLastSyncStatus.isInitialized) {
                if (success) {
                    tvLastSyncStatus.text = "Last Synced: $timeStr (Success)"
                    tvLastSyncStatus.setTextColor(ContextCompat.getColor(this, AndroidR.color.holo_green_light))
                } else {
                    tvLastSyncStatus.text = "Last Synced: $timeStr (Not Connected)"
                    tvLastSyncStatus.setTextColor(ContextCompat.getColor(this, AndroidR.color.holo_red_light))
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error in syncDataToGlass", e)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        try {
            clientThread?.disconnect()
            clientThread = null
        } catch (e: Exception) {
            Log.e(TAG, "Error in onDestroy", e)
        }
    }
}
