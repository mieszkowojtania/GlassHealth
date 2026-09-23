package com.glasshealth.app

import com.glasshealth.app.bluetooth.BluetoothGlassServer
import org.junit.Assert.assertEquals
import org.junit.Test

class BluetoothGlassServerTest {

    @Test
    fun formatWeightHelperFormating() {
        assertEquals("46.7kg", BluetoothGlassServer.formatWeight(46.7))
        assertEquals("50.0kg", BluetoothGlassServer.formatWeight(50))
        assertEquals("46.7kg", BluetoothGlassServer.formatWeight("46.7kg"))
        assertEquals("60.0kg", BluetoothGlassServer.formatWeight("60.0"))
    }

    @Test
    fun formatTempHelperFormatting() {
        assertEquals("36.8°C", BluetoothGlassServer.formatTemp(36.8))
        assertEquals("21.5°C", BluetoothGlassServer.formatTemp(21.5))
        assertEquals("36.8°C", BluetoothGlassServer.formatTemp("36.8°C"))
        assertEquals("22.0°C", BluetoothGlassServer.formatTemp("22.0"))
    }
}
