package com.panoplia.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import com.panoplia.core.database.entity.BlockAttemptEntity
import com.panoplia.core.database.entity.BlockRuleEntity
import com.panoplia.core.database.entity.FocusSessionEntity
import com.panoplia.core.database.entity.SiteRuleEntity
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

    @Query("SELECT * FROM site_rules ORDER BY domain, start_minute")
    fun observeSiteRules(): Flow<List<SiteRuleEntity>>

    @Upsert
    suspend fun upsertSiteRule(rule: SiteRuleEntity)

    @Query("DELETE FROM site_rules WHERE id = :id")
    suspend fun deleteSiteRule(id: Long)

    @Query("SELECT * FROM focus_sessions ORDER BY ends_at DESC LIMIT 1")
    fun observeLatestFocusSession(): Flow<FocusSessionEntity?>

    @Insert
    suspend fun insertFocusSession(session: FocusSessionEntity)

    @Insert
    suspend fun insertAttempt(attempt: BlockAttemptEntity)

    @Query("SELECT * FROM block_attempts WHERE date BETWEEN :from AND :to ORDER BY at DESC")
    fun observeAttempts(from: Long, to: Long): Flow<List<BlockAttemptEntity>>
}
