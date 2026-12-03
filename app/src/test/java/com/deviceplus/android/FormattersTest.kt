package com.deviceplus.android

import com.deviceplus.android.domain.model.TempUnit
import com.deviceplus.android.util.Formatters
import org.junit.Assert.assertEquals
import org.junit.Test

class FormattersTest {
    @Test
    fun formatTemp_celsiusAndFahrenheit_isAccurate() {
        assertEquals("36.5°C", Formatters.formatTemp(36.5f, TempUnit.CELSIUS))
        assertEquals("97.7°F", Formatters.formatTemp(36.5f, TempUnit.FAHRENHEIT))
        assertEquals("Unavailable", Formatters.formatTemp(null, TempUnit.CELSIUS))
    }

    @Test
    fun formatBytes_scalesUnitsCorrectly() {
        assertEquals("512 B", Formatters.formatBytes(512L))
        assertEquals("2 KB", Formatters.formatBytes(2048L))
        assertEquals("1.0 MB", Formatters.formatBytes(1024L * 1024L))
    }

    @Test
    fun percent_handlesZeroTotalAndClamps() {
        assertEquals(0, Formatters.percent(100L, 0L))
        assertEquals(50, Formatters.percent(50L, 100L))
        assertEquals(100, Formatters.percent(150L, 100L))
    }
}
