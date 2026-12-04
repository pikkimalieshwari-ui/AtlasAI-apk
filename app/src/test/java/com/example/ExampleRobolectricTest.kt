package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.Esp32Client
import com.example.model.RobotTelemetry
import com.example.model.SensorZoneStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name matches ATLAS`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("ATLAS", appName)
    }

    @Test
    fun `esp32 ip validation accepts valid ipv4 and rejects invalid strings`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val client = Esp32Client(context)
        assertTrue(client.isValidIpOrHost("192.168.43.100"))
        assertTrue(client.isValidIpOrHost("atlas-bot.local"))
        assertFalse(client.isValidIpOrHost(""))
        assertFalse(client.isValidIpOrHost("999.999.1.1"))
    }

    @Test
    fun `sensor zone status classifies clear, caution, and critical distances`() {
        val telemetry = RobotTelemetry(frontCm = 18, leftCm = 35, rightCm = 90)
        assertEquals(SensorZoneStatus.CRITICAL, telemetry.zoneStatus(telemetry.frontCm, 25))
        assertEquals(SensorZoneStatus.CAUTION, telemetry.zoneStatus(telemetry.leftCm, 25))
        assertEquals(SensorZoneStatus.CLEAR, telemetry.zoneStatus(telemetry.rightCm, 25))
    }
}
