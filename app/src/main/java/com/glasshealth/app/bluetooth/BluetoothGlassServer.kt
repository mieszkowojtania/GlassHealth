package com.glasshealth.app.bluetooth

import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothServerSocket
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.glasshealth.app.ProfileRepository
import com.glasshealth.app.SubjectProfile
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.Locale
import java.util.UUID

class BluetoothGlassServer(
    context: Context,
    private val onProfileUpdated: (SubjectProfile) -> Unit
) {

    private val repository = ProfileRepository(context)
    private var acceptThread: AcceptThread? = null
    @Volatile
    private var isRunning = false

    @Synchronized
    fun start() {
        if (isRunning) return
        isRunning = true
        acceptThread = AcceptThread().apply { start() }
        Log.d(TAG, "BluetoothGlassServer started.")
    }

    @Synchronized
    fun stop() {
        isRunning = false
        acceptThread?.cancel()
        acceptThread = null
        Log.d(TAG, "BluetoothGlassServer stopped.")
    }

    private inner class AcceptThread : Thread() {
        private var serverSocket: BluetoothServerSocket? = null

        init {
            val adapter = try {
                @Suppress("DEPRECATION")
                BluetoothAdapter.getDefaultAdapter()
            } catch (e: Exception) {
                Log.e(TAG, "Failed to get BluetoothAdapter", e)
                null
            }

            if (adapter != null && adapter.isEnabled) {
                try {
                    serverSocket = adapter.listenUsingRfcommWithServiceRecord(SERVICE_NAME, SPP_UUID)
                } catch (e: Exception) {
                    Log.e(TAG, "Error creating secure BluetoothServerSocket", e)
                    try {
                        serverSocket = adapter.listenUsingInsecureRfcommWithServiceRecord(SERVICE_NAME, SPP_UUID)
                    } catch (e2: Exception) {
                        Log.e(TAG, "Fallback listenUsingInsecureRfcommWithServiceRecord failed", e2)
                    }
                }
            } else {
                Log.w(TAG, "Bluetooth adapter not available or disabled")
            }
        }

        override fun run() {
            name = "BluetoothGlassAcceptThread"
            while (isRunning) {
                val socket: BluetoothSocket = try {
                    serverSocket?.accept() ?: break
                } catch (e: Exception) {
                    if (isRunning) {
                        Log.e(TAG, "Accept failed or interrupted", e)
                    }
                    break
                }

                handleConnectedSocket(socket)
            }
        }

        fun cancel() {
            try {
                serverSocket?.close()
            } catch (e: Exception) {
                Log.e(TAG, "Error closing serverSocket", e)
            }
        }
    }

    private fun handleConnectedSocket(socket: BluetoothSocket) {
        val deviceName = try {
            socket.remoteDevice?.name ?: socket.remoteDevice?.address ?: "Unknown"
        } catch (_: SecurityException) {
            "Unknown"
        }
        Log.d(TAG, "Client connected: $deviceName")

        try {
            val reader = BufferedReader(InputStreamReader(socket.inputStream, Charsets.UTF_8))
            while (isRunning) {
                val line = reader.readLine() ?: break
                if (line.trim().isEmpty()) continue

                processIncomingJsonPacket(line.trim())
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error reading from client socket", e)
        } finally {
            try {
                socket.close()
            } catch (e: Exception) {
                Log.e(TAG, "Error closing client socket", e)
            }
            Log.d(TAG, "Client socket closed.")
        }
    }

    private fun processIncomingJsonPacket(jsonStr: String) {
        try {
            Log.d(TAG, "Received packet: $jsonStr")
            val currentProfile = repository.loadProfile()
            val updatedProfile = parseJsonPacket(jsonStr, currentProfile)

            repository.saveProfile(updatedProfile)

            Handler(Looper.getMainLooper()).post {
                onProfileUpdated(updatedProfile)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to parse JSON packet: $jsonStr", e)
        }
    }

    companion object {
        private const val TAG = "BluetoothGlassServer"
        private const val SERVICE_NAME = "GlassBluetoothSPP"
        val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

        fun parseJsonPacket(jsonStr: String, currentProfile: SubjectProfile): SubjectProfile {
            val json = JSONObject(jsonStr)
            val currentTelemetry = currentProfile.telemetry

            val title = when {
                json.has("title") -> json.getString("title")
                json.has("subjectTitle") -> json.getString("subjectTitle")
                json.has("subject_title") -> json.getString("subject_title")
                else -> currentProfile.title
            }

            val height = when {
                json.has("height") -> json.getString("height")
                else -> currentProfile.height
            }

            val age = when {
                json.has("age") -> json.getString("age")
                else -> currentProfile.age
            }

            val badgeId = when {
                json.has("badgeId") -> json.getString("badgeId")
                json.has("badge_id") -> json.getString("badge_id")
                else -> currentProfile.badgeId
            }

            val hrStr = when {
                json.has("heartRate") -> formatHeartRate(json.opt("heartRate") ?: "")
                json.has("heart_rate") -> formatHeartRate(json.opt("heart_rate") ?: "")
                else -> currentTelemetry.heartRate
            }

            val tempStr = when {
                json.has("temp") -> formatTemp(json.opt("temp") ?: "")
                json.has("bodyTemperature") -> formatTemp(json.opt("bodyTemperature") ?: "")
                json.has("body_temperature") -> formatTemp(json.opt("body_temperature") ?: "")
                else -> currentTelemetry.bodyTemperature
            }

            val bpStr = when {
                json.has("bloodPressure") -> json.getString("bloodPressure")
                json.has("blood_pressure") -> json.getString("blood_pressure")
                json.has("bp") -> json.getString("bp")
                else -> currentTelemetry.bloodPressure
            }

            val oxyStr = when {
                json.has("oxygen") -> formatOxygen(json.opt("oxygen") ?: "")
                json.has("spO2") -> formatOxygen(json.opt("spO2") ?: "")
                json.has("spo2") -> formatOxygen(json.opt("spo2") ?: "")
                else -> currentTelemetry.oxygen
            }

            val rrStr = when {
                json.has("respiratoryRate") -> formatRespiratory(json.opt("respiratoryRate") ?: "")
                json.has("respiratory_rate") -> formatRespiratory(json.opt("respiratory_rate") ?: "")
                json.has("rr") -> formatRespiratory(json.opt("rr") ?: "")
                else -> currentTelemetry.respiratoryRate
            }

            val weightStr = when {
                json.has("weight") -> formatWeight(json.opt("weight") ?: "")
                json.has("weightKg") -> formatWeight(json.opt("weightKg") ?: "")
                json.has("weight_kg") -> formatWeight(json.opt("weight_kg") ?: "")
                else -> currentTelemetry.weight
            }

            val phoneBatteryVal = when {
                json.has("phoneBattery") -> json.optInt("phoneBattery", currentTelemetry.phoneBattery)
                json.has("phone_battery") -> json.optInt("phone_battery", currentTelemetry.phoneBattery)
                else -> currentTelemetry.phoneBattery
            }

            val updatedTelemetry = currentTelemetry.copy(
                heartRate = hrStr,
                bodyTemperature = tempStr,
                bloodPressure = bpStr,
                oxygen = oxyStr,
                respiratoryRate = rrStr,
                bloodVolume = if (json.has("bloodVolume")) json.getString("bloodVolume") else currentTelemetry.bloodVolume,
                hydration = if (json.has("hydration")) json.getString("hydration") else currentTelemetry.hydration,
                phoneBattery = phoneBatteryVal,
                brainActivity = if (json.has("brainActivity")) json.getString("brainActivity") else currentTelemetry.brainActivity,
                stomach = if (json.has("stomach")) json.getString("stomach") else currentTelemetry.stomach,
                weight = weightStr,
                sleep = if (json.has("sleep")) json.getString("sleep") else currentTelemetry.sleep,
                radiation = if (json.has("radiation")) json.getString("radiation") else currentTelemetry.radiation
            )

            return SubjectProfile(
                title = title,
                height = height,
                age = age,
                badgeId = badgeId,
                telemetry = updatedTelemetry
            )
        }

        fun formatHeartRate(valObj: Any): String {
            return when (valObj) {
                is Number -> "${valObj.toInt()} bpm"
                is String -> if (valObj.lowercase().contains("bpm")) valObj else "$valObj bpm"
                else -> valObj.toString()
            }
        }

        fun formatTemp(valObj: Any): String {
            return when (valObj) {
                is Number -> String.format(Locale.US, "%.1f°C", valObj.toDouble())
                is String -> if (valObj.contains("°C") || valObj.lowercase().contains("c")) valObj else "$valObj°C"
                else -> valObj.toString()
            }
        }

        fun formatWeight(valObj: Any): String {
            return when (valObj) {
                is Number -> String.format(Locale.US, "%.1fkg", valObj.toDouble())
                is String -> if (valObj.lowercase().contains("kg")) valObj else "${valObj}kg"
                else -> valObj.toString()
            }
        }

        fun formatOxygen(valObj: Any): String {
            return when (valObj) {
                is Number -> "${valObj.toInt()}% O2"
                is String -> if (valObj.contains("O2") || valObj.contains("%")) valObj else "$valObj% O2"
                else -> valObj.toString()
            }
        }

        fun formatRespiratory(valObj: Any): String {
            return when (valObj) {
                is Number -> "${valObj.toInt()}/m"
                is String -> if (valObj.contains("/m")) valObj else "$valObj/m"
                else -> valObj.toString()
            }
        }
    }
}
