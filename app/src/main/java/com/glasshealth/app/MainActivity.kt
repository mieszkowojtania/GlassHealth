package com.glasshealth.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Bundle
import android.view.GestureDetector
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.WindowManager
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.glasshealth.app.R
import com.glasshealth.app.bluetooth.BluetoothGlassServer
import com.glasshealth.app.ui.widget.EcgWaveformView
import kotlin.math.abs

class MainActivity : AppCompatActivity() {

    private lateinit var repository: ProfileRepository
    private lateinit var gestureDetector: GestureDetector
    private lateinit var bluetoothServer: BluetoothGlassServer

    private lateinit var hudScrollView: ScrollView

    private lateinit var tvHeaderTitle: TextView
    private lateinit var tvTitle: TextView
    private lateinit var tvHeight: TextView
    private lateinit var tvAge: TextView
    private lateinit var tvBadgeId: TextView

    private lateinit var tvHeartRate: TextView
    private lateinit var tvBloodPressure: TextView
    private lateinit var tvBodyTemperature: TextView
    private lateinit var tvRespiratoryRate: TextView
    private lateinit var tvBloodVolume: TextView
    private lateinit var tvHydration: TextView
    private lateinit var tvGlassBattery: TextView
    private lateinit var tvPhoneBattery: TextView
    private lateinit var pbGlassBattery: ProgressBar
    private lateinit var pbPhoneBattery: ProgressBar
    private lateinit var tvBrainActivity: TextView
    private lateinit var tvStomach: TextView
    private lateinit var tvWeight: TextView
    private lateinit var tvStomachWeight: TextView
    private lateinit var tvSleep: TextView
    private lateinit var tvRadiation: TextView
    private lateinit var tvOxygen: TextView

    private lateinit var pbBrainActivity: ProgressBar
    private lateinit var ecgWaveformView: EcgWaveformView

    private var currentTelemetryModeIndex = 0
    private var glassBatteryLevel = 100

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_BATTERY_CHANGED) {
                val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
                if (level >= 0 && scale > 0) {
                    glassBatteryLevel = (level * 100) / scale
                    val profile = repository.loadProfile()
                    val updatedTelemetry = profile.telemetry.copy(glassBattery = glassBatteryLevel)
                    repository.saveProfile(profile.copy(telemetry = updatedTelemetry))
                    updateProfileDisplay()
                }
            }
        }
    }

    private data class TelemetryMode(
        val name: String,
        val telemetry: BiometricTelemetry,
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        repository = ProfileRepository(this)

        initViews()

        bluetoothServer = BluetoothGlassServer(this) { _ ->
            currentTelemetryModeIndex = 0
            updateProfileDisplay()
        }

        gestureDetector = GestureDetector(this, GlassGestureListener())
        hudScrollView.setOnTouchListener { _, event -> gestureDetector.onTouchEvent(event) }

        hudScrollView.post {
            hudScrollView.scrollTo(0, 0)
        }
    }

    override fun onResume() {
        super.onResume()
        bluetoothServer.start()
        val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        val batteryStatus = registerReceiver(batteryReceiver, filter)
        if (batteryStatus != null) {
            val level = batteryStatus.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = batteryStatus.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
            if (level >= 0 && scale > 0) {
                glassBatteryLevel = (level * 100) / scale
            }
        }
        updateProfileDisplay()
    }

    override fun onPause() {
        super.onPause()
        bluetoothServer.stop()
        try {
            unregisterReceiver(batteryReceiver)
        } catch (_: Exception) {}
    }

    private fun initViews() {
        hudScrollView = findViewById(R.id.hudScrollView)

        tvHeaderTitle = findViewById(R.id.tvHeaderTitle)
        tvTitle = findViewById(R.id.tvTitle)
        tvHeight = findViewById(R.id.tvHeight)
        tvAge = findViewById(R.id.tvAge)
        tvBadgeId = findViewById(R.id.tvBadgeId)

        tvHeartRate = findViewById(R.id.tvHeartRate)
        tvBloodPressure = findViewById(R.id.tvBloodPressure)
        tvBodyTemperature = findViewById(R.id.tvBodyTemperature)
        tvRespiratoryRate = findViewById(R.id.tvRespiratoryRate)
        tvBloodVolume = findViewById(R.id.tvBloodVolume)
        tvHydration = findViewById(R.id.tvHydration)
        tvGlassBattery = findViewById(R.id.tvGlassBattery)
        tvPhoneBattery = findViewById(R.id.tvPhoneBattery)
        pbGlassBattery = findViewById(R.id.pbGlassBattery)
        pbPhoneBattery = findViewById(R.id.pbPhoneBattery)
        tvBrainActivity = findViewById(R.id.tvBrainActivity)
        tvStomach = findViewById(R.id.tvStomach)
        tvStomachWeight = findViewById(R.id.tvStomachWeight)
        tvWeight = tvStomachWeight
        tvSleep = findViewById(R.id.tvSleep)
        tvRadiation = findViewById(R.id.tvRadiation)
        tvOxygen = findViewById(R.id.tvOxygen)

        pbBrainActivity = findViewById(R.id.pbBrainActivity)
        ecgWaveformView = findViewById(R.id.ecgWaveformView)
    }

    private fun getTelemetryModes(): List<TelemetryMode> {
        val savedProfile = repository.loadProfile()
        val normalTelemetry = savedProfile.telemetry.copy(glassBattery = glassBatteryLevel)

        val alertTelemetry = BiometricTelemetry(
            heartRate = "145 bpm",
            bloodPressure = "155/98",
            bodyTemperature = "38.5°C",
            respiratoryRate = "42/m",
            bloodVolume = "4.85L",
            hydration = "82%",
            glassBattery = glassBatteryLevel,
            phoneBattery = normalTelemetry.phoneBattery,
            brainActivity = "95%",
            stomach = "10%",
            weight = "46.5kg",
            sleep = "0% AWAKE",
            radiation = "0.4Gy",
            oxygen = "94% O2",
        )

        val sleepTelemetry = BiometricTelemetry(
            heartRate = "52 bpm",
            bloodPressure = "102/64",
            bodyTemperature = "36.2°C",
            respiratoryRate = "14/m",
            bloodVolume = "5.05L",
            hydration = "140%",
            glassBattery = glassBatteryLevel,
            phoneBattery = normalTelemetry.phoneBattery,
            brainActivity = "32%",
            stomach = "0%",
            weight = "46.7kg",
            sleep = "96% DEEP",
            radiation = "0.0Gy",
            oxygen = "99% O2",
        )

        return listOf(
            TelemetryMode("NORMAL", normalTelemetry),
            TelemetryMode("ALERT/STRESS", alertTelemetry),
            TelemetryMode("SLEEP MODE", sleepTelemetry),
        )
    }

    private fun updateProfileDisplay() {
        val profile = repository.loadProfile()
        tvTitle.text = "SUBJ: ${profile.title}"
        tvHeight.text = "HT: ${profile.height}"
        tvAge.text = "AGE: ${profile.age}"
        tvBadgeId.text = "ID: ${profile.badgeId}"

        applyTelemetryMode(showToast = false)
    }

    private fun cycleTelemetryModeNext() {
        val modes = getTelemetryModes()
        currentTelemetryModeIndex = (currentTelemetryModeIndex + 1) % modes.size
        applyTelemetryMode(showToast = true)
    }

    private fun applyTelemetryMode(showToast: Boolean = true) {
        val modes = getTelemetryModes()
        if (currentTelemetryModeIndex !in modes.indices) {
            currentTelemetryModeIndex = 0
        }
        val mode = modes[currentTelemetryModeIndex]

        tvHeaderTitle.text = "UNI-HEALTH v2.07 [${mode.name}]"

        val telemetry = mode.telemetry
        tvHeartRate.text = telemetry.heartRate
        tvBloodPressure.text = telemetry.bloodPressure
        tvBodyTemperature.text = telemetry.bodyTemperature
        tvRespiratoryRate.text = telemetry.respiratoryRate
        tvBloodVolume.text = telemetry.bloodVolume
        tvHydration.text = telemetry.hydration
        tvGlassBattery.text = "GLS: ${telemetry.glassBattery}%"
        pbGlassBattery.progress = telemetry.glassBattery
        tvPhoneBattery.text = "PHN: ${telemetry.phoneBattery}%"
        pbPhoneBattery.progress = telemetry.phoneBattery
        tvBrainActivity.text = telemetry.brainActivity
        tvStomach.text = telemetry.stomach
        tvStomachWeight.text = telemetry.weight
        tvWeight.text = telemetry.weight
        tvSleep.text = telemetry.sleep
        tvRadiation.text = telemetry.radiation
        tvOxygen.text = telemetry.oxygen

        val brainValue = telemetry.brainActivity.replace("%", "").trim().toIntOrNull() ?: 88
        pbBrainActivity.progress = brainValue.coerceIn(0, 100)

        val hrValue = telemetry.heartRate.replace("bpm", "").replace("BPM", "").trim().toIntOrNull() ?: 70
        ecgWaveformView.setHeartRate(hrValue)

        if (showToast) {
            Toast.makeText(this, "Telemetry Mode: ${mode.name}", Toast.LENGTH_SHORT).show()
        }
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        gestureDetector.onTouchEvent(ev)
        return super.dispatchTouchEvent(ev)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (gestureDetector.onTouchEvent(event)) {
            return true
        }
        return super.onTouchEvent(event)
    }

    override fun onGenericMotionEvent(ev: MotionEvent): Boolean {
        val vScroll = ev.getAxisValue(MotionEvent.AXIS_VSCROLL)
        val hScroll = ev.getAxisValue(MotionEvent.AXIS_HSCROLL)
        val gestureX = ev.getAxisValue(MotionEvent.AXIS_GESTURE_SCROLL_X_DISTANCE)
        val gestureY = ev.getAxisValue(MotionEvent.AXIS_GESTURE_SCROLL_Y_DISTANCE)

        if (hScroll != 0f) {
            hudScrollView.smoothScrollBy(0, if (hScroll > 0) 140 else -140)
            return true
        }
        if (gestureX != 0f) {
            hudScrollView.smoothScrollBy(0, if (gestureX > 0) 140 else -140)
            return true
        }
        if (vScroll != 0f) {
            hudScrollView.smoothScrollBy(0, if (vScroll < 0) 140 else -140)
            return true
        }
        if (gestureY != 0f) {
            hudScrollView.smoothScrollBy(0, if (gestureY > 0) 140 else -140)
            return true
        }

        return super.onGenericMotionEvent(ev)
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        return when (keyCode) {
            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_MENU -> {
                true
            }
            KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_DPAD_DOWN -> {
                hudScrollView.smoothScrollBy(0, 140)
                true
            }
            KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_UP -> {
                hudScrollView.smoothScrollBy(0, -140)
                true
            }
            else -> super.onKeyDown(keyCode, event)
        }
    }

    private inner class GlassGestureListener : GestureDetector.SimpleOnGestureListener() {
        override fun onSingleTapUp(e: MotionEvent): Boolean {
            return true
        }

        override fun onSingleTapConfirmed(e: MotionEvent): Boolean {
            return true
        }

        override fun onDoubleTap(e: MotionEvent): Boolean {
            return true
        }

        override fun onLongPress(e: MotionEvent) {
            cycleTelemetryModeNext()
        }

        override fun onScroll(
            e1: MotionEvent?,
            e2: MotionEvent,
            distanceX: Float,
            distanceY: Float,
        ): Boolean {
            if (abs(distanceX) > abs(distanceY)) {
                if (distanceX > 0) {
                    hudScrollView.smoothScrollBy(0, 140)
                } else if (distanceX < 0) {
                    hudScrollView.smoothScrollBy(0, -140)
                }
                return true
            } else if (abs(distanceY) > abs(distanceX)) {
                hudScrollView.smoothScrollBy(0, distanceY.toInt())
                return true
            }
            return false
        }

        override fun onFling(
            e1: MotionEvent?,
            e2: MotionEvent,
            velocityX: Float,
            velocityY: Float,
        ): Boolean {
            if (abs(velocityX) > abs(velocityY)) {
                val isForward = (velocityX < 0) || ((e1 != null) && (e2.x < e1.x))
                val isBackward = (velocityX > 0) || ((e1 != null) && (e2.x > e1.x))
                if (isForward) {
                    hudScrollView.smoothScrollBy(0, 140)
                } else if (isBackward) {
                    hudScrollView.smoothScrollBy(0, -140)
                }
                return true
            } else if (abs(velocityY) > abs(velocityX)) {
                if (velocityY < 0) {
                    hudScrollView.smoothScrollBy(0, 140)
                } else if (velocityY > 0) {
                    hudScrollView.smoothScrollBy(0, -140)
                }
                return true
            }
            return false
        }
    }
}
