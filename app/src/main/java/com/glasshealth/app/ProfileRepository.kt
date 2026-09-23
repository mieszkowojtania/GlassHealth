package com.glasshealth.app

import android.content.Context
import android.content.SharedPreferences
import com.glasshealth.app.data.UserProfileConfig

class ProfileRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun saveProfile(profile: SubjectProfile) {
        prefs.edit().apply {
            putString(KEY_TITLE, profile.title)
            putString(KEY_HEIGHT, profile.height)
            putString(KEY_AGE, profile.age)
            putString(KEY_BADGE_ID, profile.badgeId)

            putString(KEY_HEART_RATE, profile.telemetry.heartRate)
            putString(KEY_BLOOD_PRESSURE, profile.telemetry.bloodPressure)
            putString(KEY_BODY_TEMPERATURE, profile.telemetry.bodyTemperature)
            putString(KEY_RESPIRATORY_RATE, profile.telemetry.respiratoryRate)
            putString(KEY_BLOOD_VOLUME, profile.telemetry.bloodVolume)
            putString(KEY_HYDRATION, profile.telemetry.hydration)
            putInt(KEY_GLASS_BATTERY, profile.telemetry.glassBattery)
            putInt(KEY_PHONE_BATTERY, profile.telemetry.phoneBattery)
            putString(KEY_BRAIN_ACTIVITY, profile.telemetry.brainActivity)
            putString(KEY_STOMACH, profile.telemetry.stomach)
            putString(KEY_WEIGHT, profile.telemetry.weight)
            putString(KEY_SLEEP, profile.telemetry.sleep)
            putString(KEY_RADIATION, profile.telemetry.radiation)
            putString(KEY_OXYGEN, profile.telemetry.oxygen)
            apply()
        }
    }

    fun loadProfile(): SubjectProfile {
        val title = prefs.getString(KEY_TITLE, UserProfileConfig.DEFAULT_SUBJECT_TITLE)
            ?: UserProfileConfig.DEFAULT_SUBJECT_TITLE
        val height = prefs.getString(KEY_HEIGHT, UserProfileConfig.DEFAULT_HEIGHT)
            ?: UserProfileConfig.DEFAULT_HEIGHT
        val age = prefs.getString(KEY_AGE, UserProfileConfig.DEFAULT_AGE)
            ?: UserProfileConfig.DEFAULT_AGE
        val badgeId = prefs.getString(KEY_BADGE_ID, UserProfileConfig.DEFAULT_BADGE_ID)
            ?: UserProfileConfig.DEFAULT_BADGE_ID

        val telemetry = BiometricTelemetry(
            heartRate = prefs.getString(KEY_HEART_RATE, "70 bpm") ?: "70 bpm",
            bloodPressure = prefs.getString(KEY_BLOOD_PRESSURE, "115/76") ?: "115/76",
            bodyTemperature = prefs.getString(KEY_BODY_TEMPERATURE, "36.8°C") ?: "36.8°C",
            respiratoryRate = prefs.getString(KEY_RESPIRATORY_RATE, "25/m") ?: "25/m",
            bloodVolume = prefs.getString(KEY_BLOOD_VOLUME, "5.00L") ?: "5.00L",
            hydration = prefs.getString(KEY_HYDRATION, "137%") ?: "137%",
            glassBattery = prefs.getInt(KEY_GLASS_BATTERY, 100),
            phoneBattery = prefs.getInt(KEY_PHONE_BATTERY, 100),
            brainActivity = prefs.getString(KEY_BRAIN_ACTIVITY, "88%") ?: "88%",
            stomach = prefs.getString(KEY_STOMACH, "0%") ?: "0%",
            weight = prefs.getString(KEY_WEIGHT, "46.7kg") ?: "46.7kg",
            sleep = prefs.getString(KEY_SLEEP, "88% Z2") ?: "88% Z2",
            radiation = prefs.getString(KEY_RADIATION, "0.0Gy") ?: "0.0Gy",
            oxygen = prefs.getString(KEY_OXYGEN, "100% O2") ?: "100% O2"
        )

        return SubjectProfile(
            title = title,
            height = height,
            age = age,
            badgeId = badgeId,
            telemetry = telemetry
        )
    }

    fun getProfile(): SubjectProfile = loadProfile()

    companion object {
        private const val PREFS_NAME = "subject_profile_prefs"
        private const val KEY_TITLE = "title"
        private const val KEY_HEIGHT = "height"
        private const val KEY_AGE = "age"
        private const val KEY_BADGE_ID = "badge_id"

        private const val KEY_HEART_RATE = "heart_rate"
        private const val KEY_BLOOD_PRESSURE = "blood_pressure"
        private const val KEY_BODY_TEMPERATURE = "body_temperature"
        private const val KEY_RESPIRATORY_RATE = "respiratory_rate"
        private const val KEY_BLOOD_VOLUME = "blood_volume"
        private const val KEY_HYDRATION = "hydration"
        private const val KEY_GLASS_BATTERY = "glass_battery"
        private const val KEY_PHONE_BATTERY = "phone_battery"
        private const val KEY_BRAIN_ACTIVITY = "brain_activity"
        private const val KEY_STOMACH = "stomach"
        private const val KEY_WEIGHT = "weight"
        private const val KEY_SLEEP = "sleep"
        private const val KEY_RADIATION = "radiation"
        private const val KEY_OXYGEN = "oxygen"
    }
}
