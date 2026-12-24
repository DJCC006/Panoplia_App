package com.panoplia.core.testing

import com.panoplia.core.model.AppSettings
import com.panoplia.core.model.BlockRule
import com.panoplia.core.model.BlockAttempt
import com.panoplia.core.model.Card
import com.panoplia.core.model.FocusSession
import com.panoplia.core.model.SiteRule
import com.panoplia.core.model.ServiceKind
import com.panoplia.core.model.WeeklyEntry
import com.panoplia.core.model.GratitudeEntry
import com.panoplia.core.model.PrayerRequest
import com.panoplia.core.model.LifeRule
import com.panoplia.core.model.MonkModeConfig
import com.panoplia.core.model.PrayerLog
import com.panoplia.core.model.ReadingLog
import com.panoplia.core.model.ReviewLog
import com.panoplia.core.model.Verse
import com.panoplia.core.model.VerseWithCard
import com.panoplia.core.model.event.ProgressEvent
import com.panoplia.core.model.event.ProgressEventSink
import com.panoplia.core.model.extension.BlockerController
import com.panoplia.core.model.extension.CircuitStep
import com.panoplia.core.model.extension.InstalledApp
import com.panoplia.core.model.repository.BackupRepository
import com.panoplia.core.model.repository.LifeRuleRepository
import com.panoplia.core.model.repository.MonkModeRepository
import com.panoplia.core.model.repository.PrayerJournalRepository
import com.panoplia.core.model.repository.PrayerRepository
import com.panoplia.core.model.repository.ProgressEventRepository
import com.panoplia.core.model.repository.ReadingRepository
import com.panoplia.core.model.repository.ReviewLogRepository
import com.panoplia.core.model.repository.SettingsRepository
import com.panoplia.core.model.repository.VerseRepository
import com.panoplia.core.model.repository.WeeklyEntryRepository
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
    val planned = MutableStateFlow<Map<java.time.LocalDate, List<Long>>>(emptyMap())
    override fun observePlannedVerses(weekStart: java.time.LocalDate): Flow<List<Long>> = planned.map { it[weekStart].orEmpty() }
    override suspend fun planWeek(weekStart: java.time.LocalDate, target: Int, verseIds: List<Long>) {
        setTarget(weekStart, target)
        planned.value = planned.value + (weekStart to verseIds.distinct())
    }
}

class FakeProgressEventSink : ProgressEventSink {
    val events = mutableListOf<ProgressEvent>()
    override suspend fun emit(event: ProgressEvent) { events += event }
}

class FakeProgressEventRepository : ProgressEventRepository {
    val events = MutableStateFlow<List<ProgressEvent>>(emptyList())
    override fun observeAll(): Flow<List<ProgressEvent>> = events
}

class FakeReviewLogRepository : ReviewLogRepository {
    val state = MutableStateFlow<List<ReviewLog>>(emptyList())
    val logs: List<ReviewLog> get() = state.value
    override suspend fun log(entry: ReviewLog): Long { state.value = state.value + entry; return state.value.size.toLong() }
    override suspend fun logsForCard(cardId: Long): List<ReviewLog> = logs.filter { it.cardId == cardId }
    override fun observeBetween(fromEpochMillis: Long, toEpochMillis: Long): Flow<List<ReviewLog>> =
        state.map { list -> list.filter { it.reviewedAtEpochMillis in fromEpochMillis until toEpochMillis } }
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

class FakePrayerRepository : PrayerRepository {
    val logs = MutableStateFlow<List<PrayerLog>>(emptyList())
    override suspend fun log(entry: PrayerLog): Long {
        val id = logs.value.size + 1L
        logs.value = logs.value + entry.copy(id = id)
        return id
    }
    override fun observeLogs(date: java.time.LocalDate): Flow<List<PrayerLog>> = logs.map { list -> list.filter { it.date == date } }
    override fun observeRecentLogs(limit: Int): Flow<List<PrayerLog>> =
        logs.map { list -> list.sortedWith(compareByDescending<PrayerLog> { it.date }.thenByDescending { it.id }).take(limit) }
}

class FakePrayerJournalRepository : PrayerJournalRepository {
    val requests = MutableStateFlow<List<PrayerRequest>>(emptyList())
    val gratitude = MutableStateFlow<List<GratitudeEntry>>(emptyList())
    private var nextId = 1L

    override fun observeRequests(): Flow<List<PrayerRequest>> = requests.map { list ->
        list.filter { !it.archived }.sortedWith(compareBy<PrayerRequest> { it.answered }.thenByDescending { it.answeredOn ?: it.createdOn }.thenByDescending { it.id })
    }
    override suspend fun addRequest(request: PrayerRequest): Long {
        val id = nextId++
        requests.value += request.copy(id = id, text = request.text.trim())
        return id
    }
    override suspend fun markAnswered(id: Long, date: java.time.LocalDate, note: String?): Boolean {
        val target = requests.value.firstOrNull { it.id == id && !it.answered } ?: return false
        requests.value = requests.value.map { if (it.id == target.id) it.copy(answeredOn = date, answerNote = note?.trim()?.ifEmpty { null }) else it }
        return true
    }
    override suspend fun archiveRequest(id: Long) {
        requests.value = requests.value.map { if (it.id == id) it.copy(archived = true) else it }
    }
    override fun observeGratitude(limit: Int): Flow<List<GratitudeEntry>> =
        gratitude.map { list -> list.sortedWith(compareByDescending<GratitudeEntry> { it.date }.thenByDescending { it.id }).take(limit) }
    override suspend fun addGratitude(entry: GratitudeEntry): Long {
        val id = nextId++
        gratitude.value += entry.copy(id = id, text = entry.text.trim())
        return id
    }
    override suspend fun deleteGratitude(id: Long) {
        gratitude.value = gratitude.value.filter { it.id != id }
    }
}

class FakeMonkModeRepository(initial: MonkModeConfig = MonkModeConfig()) : MonkModeRepository {
    val config = MutableStateFlow(initial)
    val rules = MutableStateFlow<List<BlockRule>>(emptyList())
    val emergencyExits = MutableStateFlow<Set<java.time.LocalDate>>(emptySet())
    override fun observeConfig(): Flow<MonkModeConfig> = config
    override suspend fun updateConfig(transform: (MonkModeConfig) -> MonkModeConfig) { config.value = transform(config.value) }
    override fun observeRules(): Flow<List<BlockRule>> = rules
    override suspend fun saveRule(rule: BlockRule) {
        rules.value = if (rule.id == 0L) {
            rules.value + rule.copy(id = (rules.value.maxOfOrNull { it.id } ?: 0) + 1)
        } else {
            rules.value.map { if (it.id == rule.id) rule else it }
        }
    }
    override suspend fun deleteRule(id: Long) { rules.value = rules.value.filterNot { it.id == id } }
    override fun observeEmergencyExit(date: java.time.LocalDate): Flow<Boolean> = emergencyExits.map { date in it }
    override suspend fun registerEmergencyExit(date: java.time.LocalDate, atEpochMillis: Long) { emergencyExits.value += date }

    val siteRules = MutableStateFlow<List<SiteRule>>(emptyList())
    val focusSession = MutableStateFlow<FocusSession?>(null)
    val attempts = MutableStateFlow<List<BlockAttempt>>(emptyList())
    override fun observeSiteRules(): Flow<List<SiteRule>> = siteRules
    override suspend fun saveSiteRule(rule: SiteRule) {
        siteRules.value = if (rule.id == 0L) {
            siteRules.value + rule.copy(id = (siteRules.value.maxOfOrNull { it.id } ?: 0) + 1)
        } else {
            siteRules.value.map { if (it.id == rule.id) rule else it }
        }
    }
    override suspend fun deleteSiteRule(id: Long) { siteRules.value = siteRules.value.filterNot { it.id == id } }
    override fun observeFocusSession(): Flow<FocusSession?> = focusSession
    override suspend fun startFocusSession(session: FocusSession) { focusSession.value = session.copy(id = (focusSession.value?.id ?: 0) + 1) }
    override suspend fun recordAttempt(attempt: BlockAttempt) { attempts.value += attempt.copy(id = attempts.value.size + 1L) }
    override fun observeAttempts(from: java.time.LocalDate, to: java.time.LocalDate): Flow<List<BlockAttempt>> =
        attempts.map { list -> list.filter { it.date in from..to }.sortedByDescending { it.atEpochMillis } }
}

class FakeCircuitStep(override val id: String, done: Boolean = false, override val order: Int = 0) : CircuitStep {
    val done = MutableStateFlow(done)
    override fun isCompleted(): Flow<Boolean> = done
}

class FakeBlockerController(var enabled: Boolean = true, private val apps: List<InstalledApp> = emptyList()) : BlockerController {
    override fun isServiceEnabled(): Boolean = enabled
    override suspend fun installedApps(): List<InstalledApp> = apps
}

class FakeLifeRuleRepository : LifeRuleRepository {
    val rules = MutableStateFlow<List<LifeRule>>(emptyList())
    val checks = MutableStateFlow<Map<java.time.LocalDate, Map<Long, Boolean>>>(emptyMap())
    private var nextId = 1L

    override fun observeActiveRules(): Flow<List<LifeRule>> = rules.map { list -> list.filter { it.active }.sortedBy { it.position } }

    override suspend fun saveRule(rule: LifeRule): Long {
        if (rule.id == 0L) {
            val id = nextId++
            rules.value += rule.copy(id = id, text = rule.text.trim(), position = rules.value.size)
            return id
        }
        rules.value = rules.value.map { if (it.id == rule.id) rule.copy(text = rule.text.trim(), position = it.position) else it }
        return rule.id
    }

    override suspend fun deactivateRule(id: Long) {
        rules.value = rules.value.map { if (it.id == id) it.copy(active = false) else it }
    }

    override fun observeChecks(date: java.time.LocalDate): Flow<Map<Long, Boolean>> = checks.map { it[date].orEmpty() }

    override suspend fun saveChecks(date: java.time.LocalDate, checks: Map<Long, Boolean>) {
        this.checks.value += date to (this.checks.value[date].orEmpty() + checks)
    }
}

class FakeWeeklyEntryRepository : WeeklyEntryRepository {
    val entries = MutableStateFlow<Map<java.time.LocalDate, WeeklyEntry>>(emptyMap())

    override fun observe(weekStart: java.time.LocalDate): Flow<WeeklyEntry> = entries.map { it[weekStart] ?: WeeklyEntry(weekStart) }

    override suspend fun saveServiceAction(weekStart: java.time.LocalDate, kind: ServiceKind, note: String?, date: java.time.LocalDate) {
        val current = entries.value[weekStart] ?: WeeklyEntry(weekStart)
        entries.value += weekStart to current.copy(serviceKind = kind, serviceNote = note?.trim()?.ifEmpty { null }, serviceDoneOn = current.serviceDoneOn ?: date)
    }

    override suspend fun saveReflection(weekStart: java.time.LocalDate, text: String, date: java.time.LocalDate) {
        val current = entries.value[weekStart] ?: WeeklyEntry(weekStart)
        entries.value += weekStart to current.copy(reflection = text.trim().ifEmpty { null }, reflectionOn = date)
    }
}
