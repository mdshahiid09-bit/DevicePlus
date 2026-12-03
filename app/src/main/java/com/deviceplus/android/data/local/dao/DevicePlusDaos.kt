package com.deviceplus.android.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.deviceplus.android.data.local.entity.BatteryLogEntity
import com.deviceplus.android.data.local.entity.GameProfileEntity
import com.deviceplus.android.data.local.entity.GamingSessionEntity
import com.deviceplus.android.data.local.entity.MemoryLogEntity
import com.deviceplus.android.data.local.entity.OptimizationLogEntity
import com.deviceplus.android.data.local.entity.ThermalLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ThermalLogDao {
    @Insert
    suspend fun insert(log: ThermalLogEntity)

    @Query("SELECT * FROM thermal_logs ORDER BY timestampMillis DESC LIMIT :limit")
    fun observeRecent(limit: Int = 100): Flow<List<ThermalLogEntity>>

    @Query("SELECT * FROM thermal_logs WHERE timestampMillis >= :sinceMillis ORDER BY timestampMillis DESC")
    suspend fun getSince(sinceMillis: Long): List<ThermalLogEntity>

    @Query("DELETE FROM thermal_logs")
    suspend fun clearAll()
}

@Dao
interface BatteryLogDao {
    @Insert
    suspend fun insert(log: BatteryLogEntity)

    @Query("SELECT * FROM battery_logs ORDER BY timestampMillis DESC LIMIT :limit")
    fun observeRecent(limit: Int = 100): Flow<List<BatteryLogEntity>>

    @Query("SELECT * FROM battery_logs WHERE timestampMillis >= :sinceMillis ORDER BY timestampMillis DESC")
    suspend fun getSince(sinceMillis: Long): List<BatteryLogEntity>

    @Query("DELETE FROM battery_logs")
    suspend fun clearAll()
}

@Dao
interface MemoryLogDao {
    @Insert
    suspend fun insert(log: MemoryLogEntity)

    @Query("SELECT * FROM memory_logs ORDER BY timestampMillis DESC LIMIT :limit")
    fun observeRecent(limit: Int = 60): Flow<List<MemoryLogEntity>>

    @Query("DELETE FROM memory_logs")
    suspend fun clearAll()
}

@Dao
interface GamingSessionDao {
    @Insert
    suspend fun insert(session: GamingSessionEntity)

    @Query("SELECT * FROM gaming_sessions ORDER BY startTimeMillis DESC LIMIT :limit")
    fun observeRecent(limit: Int = 50): Flow<List<GamingSessionEntity>>

    @Query("SELECT * FROM gaming_sessions WHERE startTimeMillis >= :sinceMillis ORDER BY startTimeMillis DESC")
    suspend fun getSince(sinceMillis: Long): List<GamingSessionEntity>

    @Query("DELETE FROM gaming_sessions")
    suspend fun clearAll()
}

@Dao
interface GameProfileDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(profile: GameProfileEntity)

    @Query("SELECT * FROM game_profiles ORDER BY gameName ASC")
    fun observeAll(): Flow<List<GameProfileEntity>>

    @Query("SELECT * FROM game_profiles WHERE packageName = :pkg LIMIT 1")
    suspend fun getByPackage(pkg: String): GameProfileEntity?
}

@Dao
interface OptimizationLogDao {
    @Insert
    suspend fun insert(log: OptimizationLogEntity)

    @Query("SELECT * FROM optimization_logs ORDER BY timestampMillis DESC LIMIT :limit")
    fun observeRecent(limit: Int = 100): Flow<List<OptimizationLogEntity>>

    @Query("SELECT * FROM optimization_logs WHERE timestampMillis >= :sinceMillis ORDER BY timestampMillis DESC")
    suspend fun getSince(sinceMillis: Long): List<OptimizationLogEntity>

    @Query("DELETE FROM optimization_logs")
    suspend fun clearAll()
}
