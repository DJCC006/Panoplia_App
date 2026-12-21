package com.panoplia.core.model.repository

import com.panoplia.core.model.AppSettings
import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    /** Emite los ajustes guardados o los valores por defecto si aún no hay ninguno. */
    fun observe(): Flow<AppSettings>
    suspend fun update(transform: (AppSettings) -> AppSettings)
}
