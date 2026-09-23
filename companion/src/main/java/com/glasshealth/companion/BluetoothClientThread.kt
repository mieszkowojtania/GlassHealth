package com.glasshealth.companion

import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket
import android.os.Handler
import android.os.Looper
import android.util.Log
import java.io.OutputStream
import java.util.UUID

class BluetoothClientThread(
    private val device: BluetoothDevice,
    private val sppUuid: UUID,
    private val listener: ConnectionListener
) : Thread() {

    interface ConnectionListener {
        fun onConnecting()
        fun onConnected(deviceName: String)
        fun onDisconnected(reason: String)
    }

    private var socket: BluetoothSocket? = null
    private var outputStream: OutputStream? = null
    @Volatile
    private var isConnected = false

    private val mainHandler = Handler(Looper.getMainLooper())

    override fun run() {
        name = "BluetoothClientThread"
        postOnConnecting()

        try {
            val devName = try { device.name ?: device.address } catch (_: SecurityException) { device.address }
            Log.d(TAG, "Attempting connection to $devName (${device.address})")

            var tmpSocket: BluetoothSocket? = null
            try {
                tmpSocket = device.createRfcommSocketToServiceRecord(sppUuid)
            } catch (e: Exception) {
                Log.w(TAG, "createRfcommSocketToServiceRecord failed, trying fallback method", e)
                try {
                    val m = device.javaClass.getMethod("createRfcommSocket", Int::class.javaPrimitiveType)
                    tmpSocket = m.invoke(device, 1) as BluetoothSocket
                } catch (e2: Exception) {
                    Log.e(TAG, "Fallback RFCOMM creation failed", e2)
                }
            }

            socket = tmpSocket
            socket?.connect()
            outputStream = socket?.outputStream
            isConnected = true

            postOnConnected(devName)

            while (isConnected) {
                try {
                    sleep(1000)
                } catch (_: InterruptedException) {
                    break
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Connection failed", e)
            closeSocket()
            postOnDisconnected("Connection failed: ${e.localizedMessage}")
        }
    }

    fun sendData(jsonString: String): Boolean {
        if (!isConnected || outputStream == null) {
            Log.w(TAG, "Cannot send data: socket not connected")
            return false
        }
        return try {
            val packet = if (jsonString.endsWith("\n")) jsonString else "$jsonString\n"
            outputStream?.write(packet.toByteArray(Charsets.UTF_8))
            outputStream?.flush()
            Log.d(TAG, "Sent data: $packet")
            true
        } catch (e: Exception) {
            Log.e(TAG, "Error sending data", e)
            closeSocket()
            postOnDisconnected("Send failed: ${e.localizedMessage}")
            false
        }
    }

    fun disconnect() {
        isConnected = false
        interrupt()
        closeSocket()
        postOnDisconnected("Disconnected by user")
    }

    private fun closeSocket() {
        isConnected = false
        try {
            outputStream?.close()
        } catch (e: Exception) {
            Log.e(TAG, "Error closing output stream", e)
        }
        try {
            socket?.close()
        } catch (e: Exception) {
            Log.e(TAG, "Error closing socket", e)
        }
        outputStream = null
        socket = null
    }

    private fun postOnConnecting() {
        mainHandler.post { listener.onConnecting() }
    }

    private fun postOnConnected(deviceName: String) {
        mainHandler.post { listener.onConnected(deviceName) }
    }

    private fun postOnDisconnected(reason: String) {
        mainHandler.post { listener.onDisconnected(reason) }
    }

    companion object {
        private const val TAG = "BluetoothClientThread"
    }
}
