package com.deviceplus.android.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.deviceplus.android.data.local.dao.BatteryLogDao
import com.deviceplus.android.data.local.dao.GameProfileDao
import com.deviceplus.android.data.local.dao.GamingSessionDao
import com.deviceplus.android.data.local.dao.MemoryLogDao
import com.deviceplus.android.data.local.dao.OptimizationLogDao
import com.deviceplus.android.data.local.dao.ThermalLogDao
import com.deviceplus.android.data.local.entity.BatteryLogEntity
import com.deviceplus.android.data.local.entity.GameProfileEntity
import com.deviceplus.android.data.local.entity.GamingSessionEntity
import com.deviceplus.android.data.local.entity.MemoryLogEntity
import com.deviceplus.android.data.local.entity.OptimizationLogEntity
import com.deviceplus.android.data.local.entity.ThermalLogEntity

@Database(
    entities = [
        ThermalLogEntity::class,
        BatteryLogEntity::class,
        MemoryLogEntity::class,
        GamingSessionEntity::class,
        GameProfileEntity::class,
        OptimizationLogEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class DevicePlusDatabase : RoomDatabase() {
    abstract fun thermalLogDao(): ThermalLogDao
    abstract fun batteryLogDao(): BatteryLogDao
    abstract fun memoryLogDao(): MemoryLogDao
    abstract fun gamingSessionDao(): GamingSessionDao
    abstract fun gameProfileDao(): GameProfileDao
    abstract fun optimizationLogDao(): OptimizationLogDao

    companion object {
        @Volatile
        private var INSTANCE: DevicePlusDatabase? = null

        fun getInstance(context: Context): DevicePlusDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    DevicePlusDatabase::class.java,
                    "device_plus.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
