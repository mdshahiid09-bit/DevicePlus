package com.deviceplus.android

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.deviceplus.android.data.local.DevicePlusDatabase
import com.deviceplus.android.data.local.entity.OptimizationLogEntity
import com.deviceplus.android.data.local.entity.ThermalLogEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DevicePlusDatabaseTest {
    private lateinit var db: DevicePlusDatabase

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, DevicePlusDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun insertAndReadThermalAndOptimizationLogs() = runTest {
        db.thermalLogDao().insert(
            ThermalLogEntity(
                timestampMillis = 1000L,
                batteryTempC = 37.5f,
                thermalStatusLabel = "Normal",
                thermalStatusRank = 0,
                isCharging = false
            )
        )
        db.optimizationLogDao().insert(
            OptimizationLogEntity(
                timestampMillis = 2000L,
                actionTitle = "Battery Saver",
                modeLabel = "Standard",
                succeeded = true,
                resultSummary = "Opened settings"
            )
        )

        val thermalLogs = db.thermalLogDao().observeRecent(10).first()
        val optLogs = db.optimizationLogDao().observeRecent(10).first()

        assertEquals(1, thermalLogs.size)
        assertEquals(37.5f, thermalLogs.first().batteryTempC)
        assertEquals(1, optLogs.size)
        assertEquals("Battery Saver", optLogs.first().actionTitle)
    }
}
