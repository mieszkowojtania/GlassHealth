package com.glasshealth.app

import android.os.Bundle
import android.view.GestureDetector
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.glasshealth.app.R
import com.glasshealth.app.data.UserProfileConfig
import kotlin.math.abs

class EditProfileActivity : AppCompatActivity() {

    private lateinit var repository: ProfileRepository
    private lateinit var gestureDetector: GestureDetector

    private lateinit var etTitle: EditText
    private lateinit var etHeight: EditText
    private lateinit var etAge: EditText
    private lateinit var etBadgeId: EditText

    private lateinit var etHeartRate: EditText
    private lateinit var etBloodPressure: EditText
    private lateinit var etBodyTemperature: EditText
    private lateinit var etRespiratoryRate: EditText
    private lateinit var etBloodVolume: EditText
    private lateinit var etHydration: EditText
    private lateinit var etGlassBattery: EditText
    private lateinit var etPhoneBattery: EditText
    private lateinit var etBrainActivity: EditText
    private lateinit var etStomach: EditText
    private lateinit var etWeight: EditText
    private lateinit var etSleep: EditText
    private lateinit var etRadiation: EditText
    private lateinit var etOxygen: EditText

    private lateinit var btnSave: Button
    private lateinit var btnCancel: Button

    private var lastTapTime = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_edit_profile)

        repository = ProfileRepository(this)

        initViews()
        populateData()

        gestureDetector = GestureDetector(this, GlassGestureListener())

        btnSave.setOnClickListener {
            saveData()
        }

        btnCancel.setOnClickListener {
            finish()
        }
    }

    private fun initViews() {
        etTitle = findViewById(R.id.etTitle)
        etHeight = findViewById(R.id.etHeight)
        etAge = findViewById(R.id.etAge)
        etBadgeId = findViewById(R.id.etBadgeId)

        etHeartRate = findViewById(R.id.etHeartRate)
        etBloodPressure = findViewById(R.id.etBloodPressure)
        etBodyTemperature = findViewById(R.id.etBodyTemperature)
        etRespiratoryRate = findViewById(R.id.etRespiratoryRate)
        etBloodVolume = findViewById(R.id.etBloodVolume)
        etHydration = findViewById(R.id.etHydration)
        etGlassBattery = findViewById(R.id.etGlassBattery)
        etPhoneBattery = findViewById(R.id.etPhoneBattery)
        etBrainActivity = findViewById(R.id.etBrainActivity)
        etStomach = findViewById(R.id.etStomach)
        etWeight = findViewById(R.id.etWeight)
        etSleep = findViewById(R.id.etSleep)
        etRadiation = findViewById(R.id.etRadiation)
        etOxygen = findViewById(R.id.etOxygen)

        btnSave = findViewById(R.id.btnSave)
        btnCancel = findViewById(R.id.btnCancel)
    }

    private fun populateData() {
        val profile = repository.loadProfile()
        etTitle.setText(profile.title)
        etHeight.setText(profile.height)
        etAge.setText(profile.age)
        etBadgeId.setText(profile.badgeId)

        val telemetry = profile.telemetry
        etHeartRate.setText(telemetry.heartRate)
        etBloodPressure.setText(telemetry.bloodPressure)
        etBodyTemperature.setText(telemetry.bodyTemperature)
        etRespiratoryRate.setText(telemetry.respiratoryRate)
        etBloodVolume.setText(telemetry.bloodVolume)
        etHydration.setText(telemetry.hydration)
        etGlassBattery.setText(telemetry.glassBattery.toString())
        etPhoneBattery.setText(telemetry.phoneBattery.toString())
        etBrainActivity.setText(telemetry.brainActivity)
        etStomach.setText(telemetry.stomach)
        etWeight.setText(telemetry.weight)
        etSleep.setText(telemetry.sleep)
        etRadiation.setText(telemetry.radiation)
        etOxygen.setText(telemetry.oxygen)
    }

    private fun saveData() {
        val telemetry = BiometricTelemetry(
            heartRate = etHeartRate.text.toString(),
            bloodPressure = etBloodPressure.text.toString(),
            bodyTemperature = etBodyTemperature.text.toString(),
            respiratoryRate = etRespiratoryRate.text.toString(),
            bloodVolume = etBloodVolume.text.toString(),
            hydration = etHydration.text.toString(),
            glassBattery = etGlassBattery.text.toString().toIntOrNull() ?: 100,
            phoneBattery = etPhoneBattery.text.toString().toIntOrNull() ?: 100,
            brainActivity = etBrainActivity.text.toString(),
            stomach = etStomach.text.toString(),
            weight = etWeight.text.toString(),
            sleep = etSleep.text.toString(),
            radiation = etRadiation.text.toString(),
            oxygen = etOxygen.text.toString(),
        )

        val profile = SubjectProfile(
            title = etTitle.text.toString(),
            height = etHeight.text.toString(),
            age = etAge.text.toString(),
            badgeId = etBadgeId.text.toString(),
            telemetry = telemetry,
        )

        repository.saveProfile(profile)
        Toast.makeText(this, "Profile Saved", Toast.LENGTH_SHORT).show()
        finish()
    }

    private fun handleTap() {
        val now = System.currentTimeMillis()
        if ((now - lastTapTime) < 300) return
        lastTapTime = now

        val focusedView = currentFocus
        if (focusedView != null) {
            when (focusedView.id) {
                R.id.btnSave -> saveData()
                R.id.btnCancel -> finish()
                else -> {
                    focusedView.performClick()
                }
            }
        } else {
            etTitle.requestFocus()
        }
    }

    private fun focusNextView() {
        val current = currentFocus ?: etTitle
        val next = current.focusSearch(View.FOCUS_RIGHT)
            ?: current.focusSearch(View.FOCUS_DOWN)
            ?: current
        if (next != current) {
            next.requestFocus()
        }
    }

    private fun focusPrevView() {
        val current = currentFocus ?: etTitle
        val prev = current.focusSearch(View.FOCUS_LEFT)
            ?: current.focusSearch(View.FOCUS_UP)
            ?: current
        if (prev != current) {
            prev.requestFocus()
        }
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        if (gestureDetector.onTouchEvent(ev)) {
            return true
        }
        return super.dispatchTouchEvent(ev)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (gestureDetector.onTouchEvent(event)) {
            return true
        }
        return super.onTouchEvent(event)
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        return when (keyCode) {
            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> {
                handleTap()
                true
            }
            KeyEvent.KEYCODE_DPAD_RIGHT -> {
                val current = currentFocus ?: etTitle
                val next = current.focusSearch(View.FOCUS_RIGHT)
                    ?: current.focusSearch(View.FOCUS_DOWN)
                if ((next != null) && (next != current)) {
                    next.requestFocus()
                }
                true
            }
            KeyEvent.KEYCODE_DPAD_DOWN -> {
                val current = currentFocus ?: etTitle
                val next = current.focusSearch(View.FOCUS_DOWN)
                    ?: current.focusSearch(View.FOCUS_RIGHT)
                if ((next != null) && (next != current)) {
                    next.requestFocus()
                }
                true
            }
            KeyEvent.KEYCODE_DPAD_LEFT -> {
                val current = currentFocus ?: etTitle
                val prev = current.focusSearch(View.FOCUS_LEFT)
                    ?: current.focusSearch(View.FOCUS_UP)
                if ((prev != null) && (prev != current)) {
                    prev.requestFocus()
                }
                true
            }
            KeyEvent.KEYCODE_DPAD_UP -> {
                val current = currentFocus ?: etTitle
                val prev = current.focusSearch(View.FOCUS_UP)
                    ?: current.focusSearch(View.FOCUS_LEFT)
                if ((prev != null) && (prev != current)) {
                    prev.requestFocus()
                }
                true
            }
            else -> super.onKeyDown(keyCode, event)
        }
    }

    private inner class GlassGestureListener : GestureDetector.SimpleOnGestureListener() {
        private val swipeMinDistance = 80
        private val swipeThresholdVelocity = 100

        override fun onSingleTapUp(e: MotionEvent): Boolean {
            handleTap()
            return true
        }

        override fun onSingleTapConfirmed(e: MotionEvent): Boolean {
            handleTap()
            return true
        }

        override fun onFling(
            e1: MotionEvent?,
            e2: MotionEvent,
            velocityX: Float,
            velocityY: Float,
        ): Boolean {
            if (e1 == null) return false
            val diffX = e2.x - e1.x
            val diffY = e2.y - e1.y

            return if (abs(diffX) > abs(diffY)) {
                if ((abs(diffX) > swipeMinDistance) && (abs(velocityX) > swipeThresholdVelocity)) {
                    if (diffX > 0) {
                        focusNextView()
                    } else {
                        focusPrevView()
                    }
                    true
                } else {
                    false
                }
            } else {
                if ((abs(diffY) > swipeMinDistance) && (abs(velocityY) > swipeThresholdVelocity)) {
                    if (diffY > 0) {
                        finish()
                    }
                    true
                } else {
                    false
                }
            }
        }
    }

    companion object {
        val TITLE_PRESETS = listOf(
            UserProfileConfig.DEFAULT_SUBJECT_TITLE,
            "SUBJECT-A",
            "SUBJECT-B",
            "PATIENT-01",
            "VAULT-HUD",
            "CYBORG-01",
        )

        val HEIGHT_PRESETS = listOf(
            "140cm",
            "150cm",
            UserProfileConfig.DEFAULT_HEIGHT,
            "160cm",
            "170cm",
            "175cm",
            "180cm",
            "185cm",
        )

        val AGE_PRESETS = listOf(
            "10y",
            UserProfileConfig.DEFAULT_AGE,
            "18y",
            "21y",
            "25y",
            "30y",
            "40y",
            "50y",
        )

        val BADGE_ID_PRESETS = listOf(
            UserProfileConfig.DEFAULT_BADGE_ID,
            "#62001",
            "#62002",
            "#77001",
            "#99999",
        )

        val HEART_RATE_PRESETS = listOf("70 bpm", "80 bpm", "90 bpm", "100 bpm", "120 bpm", "145 bpm", "52 bpm")
        val BLOOD_PRESSURE_PRESETS = listOf("115/76", "120/80", "130/85", "140/90", "155/98", "102/64")
        val BODY_TEMP_PRESETS = listOf("36.8°C", "37.0°C", "37.5°C", "38.5°C", "36.2°C")
        val RESPIRATORY_RATE_PRESETS = listOf("25/m", "18/m", "20/m", "30/m", "42/m", "14/m")
        val BLOOD_VOLUME_PRESETS = listOf("5.00L", "4.85L", "5.05L", "5.20L")
        val HYDRATION_PRESETS = listOf("137%", "100%", "82%", "140%")
        val GLASS_BATTERY_PRESETS = listOf("100", "85", "50", "25", "10")
        val PHONE_BATTERY_PRESETS = listOf("100", "90", "75", "50", "25")
        val BRAIN_ACTIVITY_PRESETS = listOf("88%", "95%", "32%", "50%", "100%")
        val STOMACH_PRESETS = listOf("0%", "10%", "25%", "50%", "75%")
        val WEIGHT_PRESETS = listOf("46.7kg", "46.5kg", "50.0kg", "60.0kg", "70.0kg")
        val SLEEP_PRESETS = listOf("88% Z2", "0% AWAKE", "96% DEEP", "100% REM")
        val RADIATION_PRESETS = listOf("0.0Gy", "0.1Gy", "0.4Gy", "1.0Gy")
        val OXYGEN_PRESETS = listOf("100% O2", "99% O2", "95% O2", "94% O2")

        fun cyclePreset(current: String, presets: List<String>): String {
            val clean = current.trim()
            val index = presets.indexOfFirst { it.equals(clean, ignoreCase = true) }
            return if (index >= 0) {
                presets[(index + 1) % presets.size]
            } else {
                presets[0]
            }
        }

        fun adjustHeight(current: String, deltaCm: Int): String {
            val digits = current.filter { it.isDigit() }
            val currentVal = digits.toIntOrNull() ?: 170
            val newVal = (currentVal + deltaCm).coerceAtLeast(0)
            return "${newVal}cm"
        }

        fun adjustAge(current: String, deltaYears: Int): String {
            val digits = current.filter { it.isDigit() }
            val currentVal = digits.toIntOrNull() ?: 25
            val newVal = (currentVal + deltaYears).coerceAtLeast(0)
            return "${newVal}y"
        }

        fun adjustBadgeId(current: String, delta: Int): String {
            val digits = current.filter { it.isDigit() }
            val currentVal = digits.toIntOrNull() ?: 62000
            val newVal = (currentVal + delta).coerceAtLeast(0)
            return "#$newVal"
        }
    }
}
