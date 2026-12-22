package com.panoplia.platform.blocker

import android.accessibilityservice.AccessibilityService
import android.app.KeyguardManager
import android.os.PowerManager
import android.view.accessibility.AccessibilityEvent
import androidx.core.content.getSystemService
import com.panoplia.core.common.TimeProvider
import com.panoplia.core.common.localNow
import com.panoplia.core.model.BlockRule
import com.panoplia.core.model.repository.MonkModeRepository
import com.panoplia.domain.monkmode.BlockPolicy
import com.panoplia.domain.monkmode.LockStatus
import com.panoplia.domain.monkmode.ObserveLockStatus
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Detecta qué app pasa al frente y, si está bloqueada, muestra Panoplia encima (sección 8.4).
 * También revisa la app abierta cada minuto y con cada cambio de datos, para que el bloqueo
 * empiece aunque el usuario ya estuviera dentro. Las decisiones están en [BlockPolicy].
 */
@AndroidEntryPoint
class BlockerAccessibilityService : AccessibilityService() {
    @Inject lateinit var observeLockStatus: ObserveLockStatus
    @Inject lateinit var repository: MonkModeRepository
    @Inject lateinit var timeProvider: TimeProvider
    @Inject lateinit var essentialPackages: EssentialPackages

    private var scope: CoroutineScope? = null
    private var status: LockStatus? = null
    private var rules: List<BlockRule> = emptyList()
    private var essentials: Set<String> = emptySet()
    private var overlays: Set<String> = emptySet()
    private var foreground: String? = null

    override fun onServiceConnected() {
        scope?.cancel()
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate).also {
            it.launch {
                combine(observeLockStatus(), repository.observeRules(), timeProvider.observeMinute()) { status, rules, _ -> status to rules }
                    .collect { (newStatus, newRules) ->
                        status = newStatus
                        rules = newRules
                        // El usuario puede cambiar de teclado, marcador o pantalla de inicio.
                        essentials = essentialPackages.load()
                        overlays = essentialPackages.overlays()
                        blockIfNeeded()
                    }
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val packageName = event.packageName?.toString() ?: return
        if (packageName in overlays) return
        foreground = packageName
        blockIfNeeded()
    }

    private fun blockIfNeeded() {
        val packageName = foreground ?: return
        val current = status ?: return
        if (!isScreenInUse()) return
        val now = timeProvider.localNow()
        // La hora se vuelve a comprobar aquí: tras dormir, el último estado puede tener unos segundos de retraso.
        val state = BlockPolicy.lockState(current.config, now.toLocalTime(), current.steps.all { it.done }, current.emergencyExit)
        val reason = BlockPolicy.reasonToBlock(packageName, essentials, state, current.config, rules, now) ?: return
        BlockedApp.intent(this, packageName, reason)?.let(::startActivity)
    }

    private fun isScreenInUse(): Boolean =
        getSystemService<PowerManager>()?.isInteractive != false && getSystemService<KeyguardManager>()?.isKeyguardLocked != true

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        scope?.cancel()
        super.onDestroy()
    }
}
