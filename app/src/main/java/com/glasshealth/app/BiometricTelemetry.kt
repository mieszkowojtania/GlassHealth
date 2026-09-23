package com.glasshealth.app

data class BiometricTelemetry(
    val heartRate: String = "70 bpm",
    val bloodPressure: String = "115/76",
    val bodyTemperature: String = "36.8°C",
    val respiratoryRate: String = "25/m",
    val bloodVolume: String = "5.00L",
    val hydration: String = "137%",
    val glassBattery: Int = 100,
    val phoneBattery: Int = 100,
    val brainActivity: String = "88%",
    val stomach: String = "0%",
    val weight: String = "46.7kg",
    val sleep: String = "88% Z2",
    val radiation: String = "0.0Gy",
    val oxygen: String = "100% O2"
)
