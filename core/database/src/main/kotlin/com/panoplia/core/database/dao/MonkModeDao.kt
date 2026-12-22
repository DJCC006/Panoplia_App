package com.panoplia.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import com.panoplia.core.database.entity.BlockRuleEntity
import com.panoplia.core.database.entity.EmergencyExitEntity
import com.panoplia.core.database.entity.MonkModeEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MonkModeDao {
    @Query("SELECT * FROM monk_mode WHERE id = 1")
    fun observeConfig(): Flow<MonkModeEntity?>

    @Query("SELECT * FROM monk_mode WHERE id = 1")
    suspend fun getConfig(): MonkModeEntity?

    @Upsert
    suspend fun upsertConfig(config: MonkModeEntity)

    @Query("SELECT * FROM block_rules ORDER BY app_name, start_minute")
    fun observeRules(): Flow<List<BlockRuleEntity>>

    @Upsert
    suspend fun upsertRule(rule: BlockRuleEntity)

    @Query("DELETE FROM block_rules WHERE id = :id")
    suspend fun deleteRule(id: Long)

    @Query("SELECT EXISTS(SELECT 1 FROM emergency_exits WHERE date = :epochDay)")
    fun observeEmergencyExit(epochDay: Long): Flow<Boolean>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertEmergencyExit(exit: EmergencyExitEntity)
}
