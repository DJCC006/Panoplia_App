package com.panoplia.core.model.repository

import com.panoplia.core.model.event.ProgressEvent
import kotlinx.coroutines.flow.Flow

/** Lectura del registro de eventos de progreso (solo se agrega; se escribe con ProgressEventSink). */
interface ProgressEventRepository {
    /** Todos los eventos, del más antiguo al más reciente. */
    fun observeAll(): Flow<List<ProgressEvent>>
}
