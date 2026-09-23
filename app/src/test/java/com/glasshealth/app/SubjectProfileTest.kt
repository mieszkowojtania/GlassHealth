package com.glasshealth.app

import com.glasshealth.app.data.UserProfileConfig
import org.junit.Assert.assertEquals
import org.junit.Test

class SubjectProfileTest {

    @Test
    fun defaultSubjectProfileValuesAreCorrect() {
        val profile = SubjectProfile()
        assertEquals(UserProfileConfig.DEFAULT_SUBJECT_TITLE, profile.title)
        assertEquals(UserProfileConfig.DEFAULT_HEIGHT, profile.height)
        assertEquals(UserProfileConfig.DEFAULT_AGE, profile.age)
        assertEquals(UserProfileConfig.DEFAULT_BADGE_ID, profile.badgeId)
    }

    @Test
    fun defaultBiometricTelemetryValuesAreCorrect() {
        val telemetry = BiometricTelemetry()
        assertEquals("70 bpm", telemetry.heartRate)
        assertEquals("115/76", telemetry.bloodPressure)
        assertEquals("36.8°C", telemetry.bodyTemperature)
        assertEquals("25/m", telemetry.respiratoryRate)
        assertEquals("5.00L", telemetry.bloodVolume)
        assertEquals("137%", telemetry.hydration)
        assertEquals(100, telemetry.glassBattery)
        assertEquals(100, telemetry.phoneBattery)
        assertEquals("88%", telemetry.brainActivity)
        assertEquals("0%", telemetry.stomach)
        assertEquals("46.7kg", telemetry.weight)
        assertEquals("88% Z2", telemetry.sleep)
        assertEquals("0.0Gy", telemetry.radiation)
        assertEquals("100% O2", telemetry.oxygen)
    }
}
