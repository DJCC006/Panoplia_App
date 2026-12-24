package com.panoplia.core.database.backup

import androidx.room.withTransaction
import com.panoplia.core.database.PanopliaDatabase
import com.panoplia.core.model.repository.BackupRepository
import com.panoplia.core.model.repository.InvalidBackupException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import javax.inject.Inject

class RoomBackupRepository @Inject constructor(
    private val db: PanopliaDatabase,
) : BackupRepository {

    private val dao get() = db.backupDao()

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    override suspend fun exportJson(): String {
        val file = db.withTransaction {
            BackupFile(
                exportedAtEpochMillis = System.currentTimeMillis(),
                settings = dao.settings().firstOrNull()?.toDto(),
                verses = dao.verses().map { it.toDto() },
                cards = dao.cards().map { it.toDto() },
                reviewLogs = dao.reviewLogs().map { it.toDto() },
                readingLogs = dao.readingLogs().map { it.toDto() },
                weeklyGoals = dao.weeklyGoals().map { it.toDto() },
                progressEvents = dao.progressEvents().map { it.toDto() },
                prayerLogs = dao.prayerLogs().map { it.toDto() },
                monkMode = dao.monkMode().firstOrNull()?.toDto(),
                blockRules = dao.blockRules().map { it.toDto() },
                emergencyExits = dao.emergencyExits().map { it.toDto() },
                lifeRules = dao.lifeRules().map { it.toDto() },
                ruleChecks = dao.ruleChecks().map { it.toDto() },
                prayerRequests = dao.prayerRequests().map { it.toDto() },
                gratitudeEntries = dao.gratitudeEntries().map { it.toDto() },
                weeklyEntries = dao.weeklyEntries().map { it.toDto() },
                plannedVerses = dao.plannedVerses().map { it.toDto() },
                siteRules = dao.siteRules().map { it.toDto() },
                focusSessions = dao.focusSessions().map { it.toDto() },
                blockAttempts = dao.blockAttempts().map { it.toDto() },
            )
        }
        return json.encodeToString(BackupFile.serializer(), file)
    }

    override suspend fun importJson(json: String) {
        val file = parse(json)
        validateReferences(file)
        db.withTransaction {
            dao.clearPlannedVerses()
            dao.clearReviewLogs()
            dao.clearCards()
            dao.clearVerses()
            dao.clearReadingLogs()
            dao.clearSettings()
            dao.clearWeeklyGoals()
            dao.clearProgressEvents()
            dao.clearPrayerLogs()
            dao.clearMonkMode()
            dao.clearBlockRules()
            dao.clearEmergencyExits()
            dao.clearRuleChecks()
            dao.clearLifeRules()
            dao.clearPrayerRequests()
            dao.clearGratitudeEntries()
            dao.clearWeeklyEntries()
            dao.clearSiteRules()
            dao.clearFocusSessions()
            dao.clearBlockAttempts()

            dao.insertVerses(file.verses.map { it.toEntity() })
            dao.insertCards(file.cards.map { it.toEntity() })
            dao.insertReviewLogs(file.reviewLogs.map { it.toEntity() })
            dao.insertReadingLogs(file.readingLogs.map { it.toEntity() })
            file.settings?.let { dao.insertSettings(listOf(it.toEntity())) }
            dao.insertWeeklyGoals(file.weeklyGoals.map { it.toEntity() })
            dao.insertProgressEvents(file.progressEvents.map { it.toEntity() })
            dao.insertPrayerLogs(file.prayerLogs.map { it.toEntity() })
            file.monkMode?.let { dao.insertMonkMode(listOf(it.toEntity())) }
            dao.insertBlockRules(file.blockRules.map { it.toEntity() })
            dao.insertEmergencyExits(file.emergencyExits.map { it.toEntity() })
            dao.insertLifeRules(file.lifeRules.map { it.toEntity() })
            dao.insertRuleChecks(file.ruleChecks.map { it.toEntity() })
            dao.insertPrayerRequests(file.prayerRequests.map { it.toEntity() })
            dao.insertGratitudeEntries(file.gratitudeEntries.map { it.toEntity() })
            dao.insertWeeklyEntries(file.weeklyEntries.map { it.toEntity() })
            dao.insertSiteRules(file.siteRules.map { it.toEntity() })
            dao.insertFocusSessions(file.focusSessions.map { it.toEntity() })
            dao.insertBlockAttempts(file.blockAttempts.map { it.toEntity() })
            dao.insertPlannedVerses(file.plannedVerses.map { it.toEntity() })
        }
    }

    private fun parse(text: String): BackupFile {
        val file = try {
            json.decodeFromString(BackupFile.serializer(), text)
        } catch (e: SerializationException) {
            throw InvalidBackupException("El archivo no es un respaldo de Panoplia válido", e)
        } catch (e: IllegalArgumentException) {
            throw InvalidBackupException("El archivo no es un respaldo de Panoplia válido", e)
        }
        if (file.format != BackupFile.FORMAT_ID) throw InvalidBackupException("Formato desconocido: ${file.format}")
        if (file.version > BackupFile.CURRENT_VERSION) {
            throw InvalidBackupException("El respaldo es de una versión más nueva de Panoplia (${file.version})")
        }
        return file
    }

    /** Comprueba las claves foráneas antes de tocar la base de datos. */
    private fun validateReferences(file: BackupFile) {
        val verseIds = file.verses.map { it.id }.toSet()
        val cardIds = file.cards.map { it.id }.toSet()
        if (file.cards.any { it.verseId !in verseIds }) throw InvalidBackupException("Hay tarjetas sin versículo")
        if (file.reviewLogs.any { it.cardId !in cardIds }) throw InvalidBackupException("Hay repasos sin tarjeta")
        if (file.plannedVerses.any { it.verseId !in verseIds }) throw InvalidBackupException("Hay versículos planificados que no existen")
        val ruleIds = file.lifeRules.map { it.id }.toSet()
        if (file.ruleChecks.any { it.ruleId !in ruleIds }) throw InvalidBackupException("Hay check-ins sin regla de vida")
    }
}
