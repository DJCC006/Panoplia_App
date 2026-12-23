package com.panoplia.feature.monkmode

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.panoplia.core.model.BlockRule
import com.panoplia.core.model.FocusSession
import com.panoplia.core.model.MonkModeConfig
import com.panoplia.core.model.SiteRule
import com.panoplia.core.model.extension.BlockerController
import com.panoplia.core.model.extension.InstalledApp
import com.panoplia.core.model.repository.MonkModeRepository
import com.panoplia.domain.monkmode.LockStatus
import com.panoplia.domain.monkmode.ObserveFocusSession
import com.panoplia.domain.monkmode.ObserveLockStatus
import com.panoplia.domain.monkmode.SiteMatcher
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalTime
import javax.inject.Inject

data class MonkModeUiState(
    val status: LockStatus? = null,
    val rules: List<BlockRule> = emptyList(),
    val serviceEnabled: Boolean = true,
    /** Apps que se pueden elegir; null mientras se cargan. */
    val apps: List<InstalledApp>? = null,
    /** Regla que se está creando (id 0) o editando. */
    val draft: BlockRule? = null,
    /** Se intentó fijar un inicio que no es anterior a la hora límite. */
    val invalidWindow: Boolean = false,
    val siteRules: List<SiteRule> = emptyList(),
    /** Sitio que se está creando (id 0) o editando. */
    val siteDraft: SiteRule? = null,
    /** Texto del dominio en el diálogo de un sitio nuevo. */
    val siteInput: String = "",
    val invalidSite: Boolean = false,
    /** Sesión de enfoque en curso, o null. */
    val focus: FocusSession? = null,
    /** Duración elegida para la próxima sesión. */
    val focusMinutes: Int = ObserveFocusSession.DURATIONS_MINUTES.first(),
    val confirmFocus: Boolean = false,
) {
    val config: MonkModeConfig get() = status?.config ?: MonkModeConfig()

    /** Con el teléfono bloqueado no se cambia nada: para salir está la salida de emergencia. */
    val editable: Boolean get() = status?.isLocked == false
}

@HiltViewModel
class MonkModeViewModel @Inject constructor(
    private val repository: MonkModeRepository,
    private val observeLockStatus: ObserveLockStatus,
    private val blockerController: BlockerController,
    private val observeFocusSession: ObserveFocusSession,
) : ViewModel() {

    private val _state = MutableStateFlow(MonkModeUiState())
    val state: StateFlow<MonkModeUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            combine(observeLockStatus(), repository.observeRules(), ::Pair).collect { (status, rules) ->
                _state.update { it.copy(status = status, rules = rules, draft = it.draft.takeUnless { status.isLocked }, siteDraft = it.siteDraft.takeUnless { status.isLocked }) }
            }
        }
        viewModelScope.launch {
            combine(repository.observeSiteRules(), observeFocusSession(), ::Pair).collect { (sites, focus) ->
                _state.update { it.copy(siteRules = sites, focus = focus) }
            }
        }
        viewModelScope.launch {
            val apps = blockerController.installedApps()
            _state.update { it.copy(apps = apps) }
        }
    }

    /** El permiso se activa fuera de la app: se comprueba al volver a la pantalla. */
    fun refreshService() = _state.update { it.copy(serviceEnabled = blockerController.isServiceEnabled()) }

    fun setEnabled(enabled: Boolean) = updateConfig { it.copy(enabled = enabled) }
    fun setStart(time: LocalTime) = updateWindow { it.copy(start = time) }
    fun setDeadline(time: LocalTime) = updateWindow { it.copy(deadline = time) }
    fun setMinReading(minutes: Int) = updateConfig { it.copy(minReadingMinutes = minutes.coerceIn(MINUTES_RANGE)) }
    fun setMinPrayer(minutes: Int) = updateConfig { it.copy(minPrayerMinutes = minutes.coerceIn(MINUTES_RANGE)) }
    fun setAllowed(packages: Set<String>) = updateConfig { it.copy(allowedPackages = packages) }

    private fun updateWindow(transform: (MonkModeConfig) -> MonkModeConfig) {
        val next = transform(_state.value.config)
        val valid = next.start < next.deadline
        _state.update { it.copy(invalidWindow = !valid) }
        if (valid) updateConfig(transform)
    }

    private fun updateConfig(transform: (MonkModeConfig) -> MonkModeConfig) = ifEditable { repository.updateConfig(transform) }

    fun newRule(app: InstalledApp) = _state.update { it.copy(draft = BlockRule(packageName = app.packageName, appName = app.name)) }
    fun editRule(rule: BlockRule) = _state.update { it.copy(draft = rule) }
    fun closeDraft() = _state.update { it.copy(draft = null) }
    fun setDraftStart(time: LocalTime) = updateDraft { it.copy(start = time) }
    fun setDraftEnd(time: LocalTime) = updateDraft { it.copy(end = time) }
    fun toggleDraftDay(day: DayOfWeek) = updateDraft { it.copy(days = if (day in it.days) it.days - day else it.days + day) }

    fun saveDraft() {
        val draft = _state.value.draft ?: return
        if (draft.days.isEmpty()) return
        ifEditable { repository.saveRule(draft) }
        closeDraft()
    }

    fun deleteDraft() {
        val id = _state.value.draft?.id ?: return
        ifEditable { repository.deleteRule(id) }
        closeDraft()
    }

    fun setRuleEnabled(rule: BlockRule, enabled: Boolean) = ifEditable { repository.saveRule(rule.copy(enabled = enabled)) }

    fun newSite() = _state.update { it.copy(siteDraft = SiteRule(domain = ""), siteInput = "", invalidSite = false) }
    fun editSite(rule: SiteRule) = _state.update { it.copy(siteDraft = rule, siteInput = rule.domain, invalidSite = false) }
    fun closeSiteDraft() = _state.update { it.copy(siteDraft = null, siteInput = "", invalidSite = false) }
    fun onSiteInputChange(text: String) = _state.update { it.copy(siteInput = text.take(SITE_MAX_LENGTH), invalidSite = false) }
    fun setSiteStart(time: LocalTime) = updateSiteDraft { it.copy(start = time) }
    fun setSiteEnd(time: LocalTime) = updateSiteDraft { it.copy(end = time) }
    fun toggleSiteDay(day: DayOfWeek) = updateSiteDraft { it.copy(days = if (day in it.days) it.days - day else it.days + day) }
    fun setSiteEnabled(rule: SiteRule, enabled: Boolean) = ifEditable { repository.saveSiteRule(rule.copy(enabled = enabled)) }

    fun saveSite() {
        val current = _state.value
        val draft = current.siteDraft ?: return
        val domain = SiteMatcher.normalizeDomain(current.siteInput)
        if (domain == null) {
            _state.update { it.copy(invalidSite = true) }
            return
        }
        if (draft.days.isEmpty()) return
        ifEditable { repository.saveSiteRule(draft.copy(domain = domain)) }
        closeSiteDraft()
    }

    fun deleteSite() {
        val id = _state.value.siteDraft?.id ?: return
        ifEditable { repository.deleteSiteRule(id) }
        closeSiteDraft()
    }

    private fun updateSiteDraft(transform: (SiteRule) -> SiteRule) = _state.update { it.copy(siteDraft = it.siteDraft?.let(transform)) }

    fun selectFocusMinutes(minutes: Int) = _state.update { it.copy(focusMinutes = minutes) }
    fun askStartFocus() = _state.update { it.copy(confirmFocus = true) }
    fun cancelStartFocus() = _state.update { it.copy(confirmFocus = false) }

    /** Empezar una sesión siempre se permite (también con el bloqueo matutino): solo añade fricción. */
    fun startFocus() {
        val minutes = _state.value.focusMinutes
        _state.update { it.copy(confirmFocus = false) }
        viewModelScope.launch { observeFocusSession.start(minutes) }
    }

    private fun updateDraft(transform: (BlockRule) -> BlockRule) = _state.update { it.copy(draft = it.draft?.let(transform)) }

    /** Comprueba el estado en el momento de guardar, por si el bloqueo empezó con la pantalla abierta. */
    private fun ifEditable(block: suspend () -> Unit) {
        viewModelScope.launch { if (!observeLockStatus().first().isLocked) block() }
    }

    companion object {
        val MINUTES_RANGE = 1..60
        const val SITE_MAX_LENGTH = 200
    }
}
