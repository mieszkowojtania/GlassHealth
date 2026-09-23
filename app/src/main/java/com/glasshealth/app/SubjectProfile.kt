package com.glasshealth.app

import com.glasshealth.app.data.UserProfileConfig

data class SubjectProfile(
    val title: String = UserProfileConfig.DEFAULT_SUBJECT_TITLE,
    val height: String = UserProfileConfig.DEFAULT_HEIGHT,
    val age: String = UserProfileConfig.DEFAULT_AGE,
    val badgeId: String = UserProfileConfig.DEFAULT_BADGE_ID,
    val telemetry: BiometricTelemetry = BiometricTelemetry()
)
