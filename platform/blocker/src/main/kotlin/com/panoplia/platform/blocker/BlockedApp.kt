package com.panoplia.platform.blocker

import android.content.Context
import android.content.Intent
import com.panoplia.domain.monkmode.BlockReason
import java.time.LocalTime

/** Aviso del servicio a :app: se intentó abrir una app o un sitio bloqueado. */
data class BlockedApp(
    /** Paquete de la app, o dominio del sitio. */
    val packageName: String,
    /** Hora a la que termina el horario o la sesión de enfoque, o null si es el bloqueo matutino. */
    val until: LocalTime?,
) {
    companion object {
        private const val EXTRA_PACKAGE = "com.panoplia.blocked.PACKAGE"
        private const val EXTRA_UNTIL_MINUTE = "com.panoplia.blocked.UNTIL_MINUTE"
        private const val NO_MINUTE = -1

        /** Intent que trae Panoplia al frente, por encima de la app bloqueada. */
        internal fun intent(context: Context, packageName: String, reason: BlockReason): Intent? =
            context.packageManager.getLaunchIntentForPackage(context.packageName)
                ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                ?.putExtra(EXTRA_PACKAGE, packageName)
                ?.putExtra(EXTRA_UNTIL_MINUTE, reason.until()?.let { it.hour * 60 + it.minute } ?: NO_MINUTE)

        /** Lee el aviso, o null si la app se abrió de otra forma (también desde Recientes, que repite el intent). */
        fun from(intent: Intent?): BlockedApp? {
            if (intent == null || intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) return null
            val packageName = intent.getStringExtra(EXTRA_PACKAGE) ?: return null
            val minute = intent.getIntExtra(EXTRA_UNTIL_MINUTE, NO_MINUTE)
            return BlockedApp(packageName, if (minute in 0 until 24 * 60) LocalTime.of(minute / 60, minute % 60) else null)
        }
    }
}

private fun BlockReason.until(): LocalTime? = when (this) {
    BlockReason.MorningLock -> null
    is BlockReason.Schedule -> until
    is BlockReason.Focus -> until
}
