package com.panoplia.platform.blocker

import android.accessibilityservice.AccessibilityService
import android.app.KeyguardManager
import android.os.PowerManager
import android.view.accessibility.AccessibilityEvent
import androidx.core.content.getSystemService
import com.panoplia.core.common.TimeProvider
import com.panoplia.core.common.localNow
import com.panoplia.core.model.BlockAttempt
import com.panoplia.core.model.BlockRule
import com.panoplia.core.model.BlockTargetKind
import com.panoplia.core.model.FocusSession
import com.panoplia.core.model.SiteRule
import com.panoplia.core.model.repository.MonkModeRepository
import com.panoplia.domain.monkmode.BlockPolicy
import com.panoplia.domain.monkmode.BlockReason
import com.panoplia.domain.monkmode.LockStatus
import com.panoplia.domain.monkmode.ObserveFocusSession
import com.panoplia.domain.monkmode.ObserveLockStatus
import com.panoplia.domain.monkmode.SiteMatcher
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.LocalTime
import javax.inject.Inject

/**
 * Detecta qué app pasa al frente y, si está bloqueada, muestra Panoplia encima (sección 8.4).
 * En los navegadores conocidos lee además la barra de direcciones para bloquear sitios (D-058).
 * También revisa lo abierto cada minuto y con cada cambio de datos, para que el bloqueo
 * empiece aunque el usuario ya estuviera dentro. Las decisiones están en [BlockPolicy].
 */
@AndroidEntryPoint
class BlockerAccessibilityService : AccessibilityService() {
    @Inject lateinit var observeLockStatus: ObserveLockStatus
    @Inject lateinit var observeFocusSession: ObserveFocusSession
    @Inject lateinit var repository: MonkModeRepository
    @Inject lateinit var timeProvider: TimeProvider
    @Inject lateinit var essentialPackages: EssentialPackages

    private var scope: CoroutineScope? = null
    private var status: LockStatus? = null
    private var rules: List<BlockRule> = emptyList()
    private var siteRules: List<SiteRule> = emptyList()
    private var focus: FocusSession? = null
    private var essentials: Set<String> = emptySet()
    private var overlays: Set<String> = emptySet()
    private var foreground: String? = null
    private var addressCheck: Job? = null
    /** Último intento registrado por objetivo, para no contar dos veces el mismo en un minuto. */
    private val lastAttempt = mutableMapOf<String, Long>()

    override fun onServiceConnected() {
        scope?.cancel()
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate).also {
            it.launch {
                combine(
                    observeLockStatus(),
                    repository.observeRules(),
                    repository.observeSiteRules(),
                    observeFocusSession(),
                    timeProvider.observeMinute(),
                ) { status, rules, sites, focus, _ -> Snapshot(status, rules, sites, focus) }
                    .collect { snapshot ->
                        status = snapshot.status
                        rules = snapshot.rules
                        siteRules = snapshot.sites
                        focus = snapshot.focus
                        // El usuario puede cambiar de teclado, marcador o pantalla de inicio.
                        essentials = essentialPackages.load()
                        overlays = essentialPackages.overlays()
                        blockIfNeeded()
                    }
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        val packageName = event.packageName?.toString() ?: return
        when (event.eventType) {
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED -> {
                if (packageName in overlays) return
                foreground = packageName
                blockIfNeeded()
            }
            // Cambió algo dentro del navegador en pantalla (quizá la dirección): se revisa poco después,
            // una sola vez por ráfaga de eventos.
            AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED -> {
                if (packageName != foreground || !BrowserAddressBar.isBrowser(packageName) || addressCheck?.isActive == true) return
                addressCheck = scope?.launch {
                    delay(ADDRESS_CHECK_DELAY_MS)
                    blockIfNeeded()
                }
            }
        }
    }

    private fun blockIfNeeded() {
        val packageName = foreground ?: return
        val current = status ?: return
        if (!isScreenInUse()) return
        val now = timeProvider.localNow()
        // La hora se vuelve a comprobar aquí: tras dormir, el último estado puede tener unos segundos de retraso.
        val state = BlockPolicy.lockState(current.config, now.toLocalTime(), current.steps.all { it.done }, current.emergencyExit)
        val focusUntil = focusUntil()
        BlockPolicy.reasonToBlock(packageName, essentials, state, current.config, rules, now, focusUntil)?.let { reason ->
            block(packageName, BlockTargetKind.APP, reason)
            return
        }
        if (!BrowserAddressBar.isBrowser(packageName) || packageName in essentials) return
        val host = BrowserAddressBar.read(rootInActiveWindow, packageName)?.let(SiteMatcher::hostFromAddress) ?: return
        val (domain, reason) = BlockPolicy.reasonToBlockSite(host, siteRules, now, focusUntil) ?: return
        block(domain, BlockTargetKind.SITE, reason)
    }

    private fun block(target: String, kind: BlockTargetKind, reason: BlockReason) {
        recordAttempt(target, kind)
        BlockedApp.intent(this, target, reason)?.let(::startActivity)
    }

    private fun recordAttempt(target: String, kind: BlockTargetKind) {
        val nowMillis = timeProvider.now().toEpochMilli()
        val last = lastAttempt[target]
        if (last != null && nowMillis - last < ATTEMPT_DEDUP_MS) return
        lastAttempt[target] = nowMillis
        val date = timeProvider.today()
        scope?.launch { repository.recordAttempt(BlockAttempt(date = date, atEpochMillis = nowMillis, target = target, kind = kind)) }
    }

    /** Hora a la que termina la sesión de enfoque en curso, o null si no hay. */
    private fun focusUntil(): LocalTime? {
        val session = focus?.takeIf { it.isActive(timeProvider.now()) } ?: return null
        return LocalDateTime.ofInstant(session.endsAt, timeProvider.zone()).toLocalTime()
    }

    private fun isScreenInUse(): Boolean =
        getSystemService<PowerManager>()?.isInteractive != false && getSystemService<KeyguardManager>()?.isKeyguardLocked != true

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        scope?.cancel()
        super.onDestroy()
    }

    private data class Snapshot(val status: LockStatus, val rules: List<BlockRule>, val sites: List<SiteRule>, val focus: FocusSession?)

    private companion object {
        const val ADDRESS_CHECK_DELAY_MS = 700L
        const val ATTEMPT_DEDUP_MS = 60_000L
    }
}
