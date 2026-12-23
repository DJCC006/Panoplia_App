package com.panoplia.core.database.repository

import androidx.room.withTransaction
import com.panoplia.core.database.PanopliaDatabase
import com.panoplia.core.database.entity.LifeRuleEntity
import com.panoplia.core.database.entity.RuleCheckEntity
import com.panoplia.core.model.LifeRule
import com.panoplia.core.model.repository.LifeRuleRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import javax.inject.Inject

class RoomLifeRuleRepository @Inject constructor(
    private val db: PanopliaDatabase,
) : LifeRuleRepository {
    private val dao get() = db.lifeRuleDao()

    override fun observeActiveRules(): Flow<List<LifeRule>> =
        dao.observeActive().map { list -> list.map { LifeRule(it.id, it.text, it.active, it.position) } }.distinctUntilChanged()

    override suspend fun saveRule(rule: LifeRule): Long = db.withTransaction {
        val existing = if (rule.id == 0L) null else dao.get(rule.id)
        val entity = LifeRuleEntity(
            id = rule.id,
            text = rule.text.trim(),
            active = rule.active,
            position = existing?.position ?: dao.nextPosition(),
            createdAtEpochMillis = existing?.createdAtEpochMillis ?: System.currentTimeMillis(),
        )
        val id = dao.upsert(entity)
        if (rule.id == 0L) id else rule.id
    }

    override suspend fun deactivateRule(id: Long) = dao.deactivate(id)

    override fun observeChecks(date: LocalDate): Flow<Map<Long, Boolean>> =
        dao.observeChecks(date.toEpochDay()).map { list -> list.associate { it.ruleId to it.kept } }.distinctUntilChanged()

    override suspend fun saveChecks(date: LocalDate, checks: Map<Long, Boolean>) =
        dao.upsertChecks(checks.map { (ruleId, kept) -> RuleCheckEntity(date.toEpochDay(), ruleId, kept) })
}
