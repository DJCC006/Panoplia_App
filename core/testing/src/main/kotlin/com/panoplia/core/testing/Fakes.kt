package com.panoplia.core.testing

import com.panoplia.core.model.AppSettings
import com.panoplia.core.model.Card
import com.panoplia.core.model.ReadingLog
import com.panoplia.core.model.ReviewLog
import com.panoplia.core.model.Verse
import com.panoplia.core.model.VerseWithCard
import com.panoplia.core.model.event.ProgressEvent
import com.panoplia.core.model.event.ProgressEventSink
import com.panoplia.core.model.repository.BackupRepository
import com.panoplia.core.model.repository.ReadingRepository
import com.panoplia.core.model.repository.ReviewLogRepository
import com.panoplia.core.model.repository.SettingsRepository
import com.panoplia.core.model.repository.VerseRepository
import com.panoplia.core.model.repository.WeeklyGoalRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class FakeReadingRepository : ReadingRepository {
    val logs = MutableStateFlow<List<ReadingLog>>(emptyList())
    override suspend fun log(entry: ReadingLog): Long {
        val id = logs.value.size + 1L
        logs.value = logs.value + entry.copy(id = id)
        return id
    }
    override fun observeLog(date: java.time.LocalDate): Flow<ReadingLog?> = logs.map { list -> list.lastOrNull { it.date == date } }
    override fun observeReadingDates(): Flow<Set<java.time.LocalDate>> = logs.map { list -> list.map { it.date }.toSet() }
}

class FakeSettingsRepository(initial: AppSettings = AppSettings()) : SettingsRepository {
    val state = MutableStateFlow(initial)
    override fun observe(): Flow<AppSettings> = state
    override suspend fun update(transform: (AppSettings) -> AppSettings) { state.value = transform(state.value) }
}

class FakeWeeklyGoalRepository : WeeklyGoalRepository {
    val targets = MutableStateFlow<Map<java.time.LocalDate, Int>>(emptyMap())
    override fun observeTarget(weekStart: java.time.LocalDate): Flow<Int?> = targets.map { it[weekStart] }
    override suspend fun setTarget(weekStart: java.time.LocalDate, target: Int) { targets.value = targets.value + (weekStart to target) }
}

class FakeProgressEventSink : ProgressEventSink {
    val events = mutableListOf<ProgressEvent>()
    override suspend fun emit(event: ProgressEvent) { events += event }
}

class FakeReviewLogRepository : ReviewLogRepository {
    val logs = mutableListOf<ReviewLog>()
    override suspend fun log(entry: ReviewLog): Long { logs += entry; return logs.size.toLong() }
    override suspend fun logsForCard(cardId: Long): List<ReviewLog> = logs.filter { it.cardId == cardId }
}

class FakeBackupRepository : BackupRepository {
    var exported = "{}"
    var imported: String? = null
    var importError: Exception? = null
    override suspend fun exportJson(): String = exported
    override suspend fun importJson(json: String) {
        importError?.let { throw it }
        imported = json
    }
}

/** Repositorio de versículos en memoria con la misma semántica que el de Room. */
class FakeVerseRepository : VerseRepository {
    private val data = MutableStateFlow<List<VerseWithCard>>(emptyList())
    private var nextId = 1L

    val all: List<VerseWithCard> get() = data.value

    override fun observeVerses(): Flow<List<Verse>> = data.map { list -> list.map { it.verse } }
    override fun observeVersesWithCards(): Flow<List<VerseWithCard>> = data
    override suspend fun getVerse(id: Long): Verse? = data.value.firstOrNull { it.verse.id == id }?.verse
    override suspend fun getVerseWithCard(verseId: Long): VerseWithCard? = data.value.firstOrNull { it.verse.id == verseId }

    override suspend fun addVerse(verse: Verse): Long {
        val id = nextId++
        data.value = data.value + VerseWithCard(verse.copy(id = id), Card(id = id, verseId = id))
        return id
    }

    override suspend fun updateVerse(verse: Verse) {
        data.value = data.value.map { if (it.verse.id == verse.id) it.copy(verse = verse) else it }
    }

    override suspend fun deleteVerse(id: Long) { data.value = data.value.filterNot { it.verse.id == id } }

    override fun observeCard(verseId: Long): Flow<Card?> = data.map { list -> list.firstOrNull { it.verse.id == verseId }?.card }

    override suspend fun updateCard(card: Card) {
        data.value = data.value.map { if (it.card.id == card.id) it.copy(card = card) else it }
    }

    private fun isDue(card: Card, today: java.time.LocalDate) = card.dueDate?.let { !it.isAfter(today) } ?: false

    override fun observeDueCards(today: java.time.LocalDate): Flow<List<Card>> =
        data.map { list -> list.map { it.card }.filter { isDue(it, today) }.sortedBy { it.dueDate } }

    override fun observeDueCount(today: java.time.LocalDate): Flow<Int> = data.map { list -> list.count { isDue(it.card, today) } }

    override suspend fun getDueVersesWithCards(today: java.time.LocalDate): List<VerseWithCard> =
        data.value.filter { isDue(it.card, today) }.sortedWith(compareBy({ it.card.dueDate }, { it.verse.id }))

    override fun observeLearnedCount(from: java.time.LocalDate, to: java.time.LocalDate): Flow<Int> =
        data.map { list -> list.count { it.card.learnedAt?.let { d -> !d.isBefore(from) && !d.isAfter(to) } ?: false } }
}
