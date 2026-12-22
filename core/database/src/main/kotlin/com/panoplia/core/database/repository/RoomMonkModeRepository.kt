package com.panoplia.core.database.repository

import androidx.room.withTransaction
import com.panoplia.core.database.PanopliaDatabase
import com.panoplia.core.database.entity.EmergencyExitEntity
import com.panoplia.core.database.toEntity
import com.panoplia.core.database.toModel
import com.panoplia.core.model.BlockRule
import com.panoplia.core.model.MonkModeConfig
import com.panoplia.core.model.repository.MonkModeRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import javax.inject.Inject

class RoomMonkModeRepository @Inject constructor(
    private val db: PanopliaDatabase,
) : MonkModeRepository {
    private val dao get() = db.monkModeDao()

    override fun observeConfig(): Flow<MonkModeConfig> =
        dao.observeConfig().map { it?.toModel() ?: MonkModeConfig() }.distinctUntilChanged()

    override suspend fun updateConfig(transform: (MonkModeConfig) -> MonkModeConfig) {
        db.withTransaction {
            val current = dao.getConfig()?.toModel() ?: MonkModeConfig()
            dao.upsertConfig(transform(current).toEntity())
        }
    }

    override fun observeRules(): Flow<List<BlockRule>> = dao.observeRules().map { rules -> rules.map { it.toModel() } }.distinctUntilChanged()

    override suspend fun saveRule(rule: BlockRule) = dao.upsertRule(rule.toEntity())

    override suspend fun deleteRule(id: Long) = dao.deleteRule(id)

    override fun observeEmergencyExit(date: LocalDate): Flow<Boolean> =
        dao.observeEmergencyExit(date.toEpochDay()).distinctUntilChanged()

    override suspend fun registerEmergencyExit(date: LocalDate, atEpochMillis: Long) =
        dao.insertEmergencyExit(EmergencyExitEntity(date.toEpochDay(), atEpochMillis))
}
