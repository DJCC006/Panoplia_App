package com.panoplia.core.database.repository

import androidx.room.withTransaction
import com.panoplia.core.database.PanopliaDatabase
import com.panoplia.core.database.toEntity
import com.panoplia.core.database.toModel
import com.panoplia.core.model.AppSettings
import com.panoplia.core.model.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class RoomSettingsRepository @Inject constructor(
    private val db: PanopliaDatabase,
) : SettingsRepository {
    private val dao get() = db.settingsDao()

    override fun observe(): Flow<AppSettings> =
        dao.observe().map { it?.toModel() ?: AppSettings() }.distinctUntilChanged()

    override suspend fun update(transform: (AppSettings) -> AppSettings) {
        db.withTransaction {
            val current = dao.get()?.toModel() ?: AppSettings()
            dao.upsert(transform(current).toEntity())
        }
    }
}
