package com.panoplia.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.panoplia.core.common.TimeProvider
import com.panoplia.core.common.weekStart
import com.panoplia.core.model.AppSettings
import com.panoplia.core.model.ReadingPlanConfig
import com.panoplia.core.model.ReadingPlanType
import com.panoplia.core.model.repository.BackupRepository
import com.panoplia.core.model.repository.InvalidBackupException
import com.panoplia.core.model.repository.SettingsRepository
import com.panoplia.core.model.repository.WeeklyGoalRepository
import com.panoplia.domain.srs.NewVersePolicy
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import javax.inject.Inject

enum class BackupMessage { EXPORTED, EXPORT_FAILED, IMPORTED, IMPORT_INVALID, IMPORT_FAILED }

data class SettingsUiState(
    val loading: Boolean = true,
    val settings: AppSettings = AppSettings(),
    /** Meta efectiva de esta semana. */
    val weeklyGoal: Int = AppSettings().weeklyGoalDefault,
    /** Contenido leído de un respaldo, a la espera de que el usuario confirme. */
    val pendingImport: String? = null,
    val busy: Boolean = false,
    val message: BackupMessage? = null,
)

/** Cambios de plan y meta compartidos por Ajustes y el flujo de primera vez. */
internal object PlanRules {
    /** Libro por defecto al elegir "por libro": Juan. */
    const val DEFAULT_BOOK_ID = 43

    /** Cambiar el tipo o el libro reinicia el plan desde hoy. */
    fun withType(plan: ReadingPlanConfig, type: ReadingPlanType, today: LocalDate): ReadingPlanConfig =
        if (plan.type == type) plan
        else ReadingPlanConfig(type = type, bookId = if (type == ReadingPlanType.BOOK) plan.bookId ?: DEFAULT_BOOK_ID else null, startDate = today)

    fun withBook(plan: ReadingPlanConfig, bookId: Int, today: LocalDate): ReadingPlanConfig =
        if (plan.bookId == bookId) plan else plan.copy(type = ReadingPlanType.BOOK, bookId = bookId, startDate = today)
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val weeklyGoalRepository: WeeklyGoalRepository,
    private val backupRepository: BackupRepository,
    private val policy: NewVersePolicy,
    private val timeProvider: TimeProvider,
) : ViewModel() {

    private val today get() = timeProvider.today()
    private val _state = MutableStateFlow(SettingsUiState())
    val state: StateFlow<SettingsUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val weekTarget = timeProvider.observeToday().flatMapLatest { weeklyGoalRepository.observeTarget(it.weekStart()) }
            combine(settingsRepository.observe(), weekTarget) { settings, target ->
                settings to policy.clampGoal(target ?: settings.weeklyGoalDefault)
            }.collect { (settings, goal) ->
                _state.update { it.copy(loading = false, settings = settings, weeklyGoal = goal) }
            }
        }
    }

    fun selectPlanType(type: ReadingPlanType) = updateSettings { it.copy(readingPlan = PlanRules.withType(it.readingPlan, type, today)) }

    fun selectBook(bookId: Int) = updateSettings { it.copy(readingPlan = PlanRules.withBook(it.readingPlan, bookId, today)) }

    fun restartPlan() = updateSettings { it.copy(readingPlan = it.readingPlan.copy(startDate = today)) }

    fun onBibleVersionChange(value: String) = updateSettings { it.copy(bibleVersion = value.take(BIBLE_VERSION_MAX_LENGTH)) }

    // El cambio se guarda en los ajustes; :app los observa y programa o cancela la alarma.
    fun setReminderEnabled(enabled: Boolean) = updateSettings { it.copy(reminder = it.reminder.copy(enabled = enabled)) }

    fun setReminderTime(time: LocalTime) = updateSettings { it.copy(reminder = it.reminder.copy(time = time)) }

    fun setEveningReminderEnabled(enabled: Boolean) = updateSettings { it.copy(eveningReminder = it.eveningReminder.copy(enabled = enabled)) }

    fun setEveningReminderTime(time: LocalTime) = updateSettings { it.copy(eveningReminder = it.eveningReminder.copy(time = time)) }

    fun setReminderHabit(value: String) =
        updateSettings { it.copy(reminder = it.reminder.copy(habit = value.replace('\n', ' ').take(REMINDER_HABIT_MAX_LENGTH))) }

    /** Fija la meta de esta semana y la usa como meta por defecto de las próximas. */
    fun setWeeklyGoal(goal: Int) {
        val clamped = policy.clampGoal(goal)
        viewModelScope.launch {
            settingsRepository.update { it.copy(weeklyGoalDefault = clamped) }
            weeklyGoalRepository.setTarget(today.weekStart(), clamped)
        }
    }

    private fun updateSettings(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch { settingsRepository.update(transform) }
    }

    // --- Respaldo ---

    suspend fun buildExport(): String = backupRepository.exportJson()

    fun onExportResult(success: Boolean) =
        _state.update { it.copy(message = if (success) BackupMessage.EXPORTED else BackupMessage.EXPORT_FAILED) }

    fun requestImport(content: String?) {
        if (content == null) {
            _state.update { it.copy(message = BackupMessage.IMPORT_FAILED) }
        } else {
            _state.update { it.copy(pendingImport = content) }
        }
    }

    fun cancelImport() = _state.update { it.copy(pendingImport = null) }

    fun confirmImport() {
        val content = _state.value.pendingImport ?: return
        _state.update { it.copy(pendingImport = null, busy = true) }
        viewModelScope.launch {
            val message = try {
                backupRepository.importJson(content)
                BackupMessage.IMPORTED
            } catch (e: InvalidBackupException) {
                BackupMessage.IMPORT_INVALID
            }
            _state.update { it.copy(busy = false, message = message) }
        }
    }

    fun onMessageShown() = _state.update { it.copy(message = null) }

    companion object {
        const val BIBLE_VERSION_MAX_LENGTH = 40
        const val REMINDER_HABIT_MAX_LENGTH = 60
    }
}
