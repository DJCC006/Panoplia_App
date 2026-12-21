package com.panoplia.core.model.repository

/** Respaldo y restauración en un JSON versionado (sección 10). */
interface BackupRepository {
    suspend fun exportJson(): String

    /**
     * Reemplaza todos los datos por los del respaldo. Lanza [InvalidBackupException] si el
     * archivo no es un respaldo válido o es de una versión más nueva; en ese caso no cambia nada.
     */
    suspend fun importJson(json: String)
}

class InvalidBackupException(message: String, cause: Throwable? = null) : Exception(message, cause)
