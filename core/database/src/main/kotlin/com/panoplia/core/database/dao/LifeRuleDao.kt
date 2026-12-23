package com.panoplia.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.panoplia.core.database.entity.LifeRuleEntity
import com.panoplia.core.database.entity.RuleCheckEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface LifeRuleDao {
    @Query("SELECT * FROM life_rules WHERE active = 1 ORDER BY position, id")
    fun observeActive(): Flow<List<LifeRuleEntity>>

    @Query("SELECT * FROM life_rules WHERE id = :id")
    suspend fun get(id: Long): LifeRuleEntity?

    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM life_rules WHERE active = 1")
    suspend fun nextPosition(): Int

    @Upsert
    suspend fun upsert(rule: LifeRuleEntity): Long

    @Query("UPDATE life_rules SET active = 0 WHERE id = :id")
    suspend fun deactivate(id: Long)

    @Query("SELECT * FROM rule_checks WHERE date = :epochDay")
    fun observeChecks(epochDay: Long): Flow<List<RuleCheckEntity>>

    @Upsert
    suspend fun upsertChecks(checks: List<RuleCheckEntity>)
}
