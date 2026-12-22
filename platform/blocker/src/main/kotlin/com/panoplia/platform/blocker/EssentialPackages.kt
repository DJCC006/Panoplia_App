package com.panoplia.platform.blocker

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.AlarmClock
import android.provider.Settings
import android.telecom.TelecomManager
import android.view.inputmethod.InputMethodManager
import androidx.core.content.getSystemService
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/**
 * Apps que nunca se bloquean (sección 8.3): llamadas, alarma, linterna (ajustes rápidos), pantalla
 * de inicio, teclado y Ajustes, para que el usuario siempre pueda pedir ayuda o quitar el permiso.
 */
class EssentialPackages @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    fun load(): Set<String> = buildSet {
        add(context.packageName)
        addAll(FIXED)
        context.getSystemService<TelecomManager>()?.defaultDialerPackage?.let(::add)
        context.packageManager.resolveActivity(Intent(Intent.ACTION_DIAL), PackageManager.MATCH_DEFAULT_ONLY)?.let { add(it.activityInfo.packageName) }
        addAll(handlers(Intent(AlarmClock.ACTION_SHOW_ALARMS)))
        addAll(handlers(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)))
        context.packageManager.resolveActivity(Intent(Settings.ACTION_SETTINGS), 0)?.let { add(it.activityInfo.packageName) }
        addAll(keyboards())
    }

    /** Ventanas que aparecen encima de otra app sin sustituirla: barra de estado y teclado. */
    fun overlays(): Set<String> = keyboards() + SYSTEM_UI

    private fun keyboards(): Set<String> =
        context.getSystemService<InputMethodManager>()?.enabledInputMethodList.orEmpty().map { it.packageName }.toSet()

    private fun handlers(intent: Intent): List<String> =
        context.packageManager.queryIntentActivities(intent, 0).map { it.activityInfo.packageName }

    private companion object {
        const val SYSTEM_UI = "com.android.systemui"
        val FIXED = setOf(
            "android",
            SYSTEM_UI,
            "com.android.settings",
            "com.android.phone",
            "com.android.emergency",
            "com.android.incallui",
            "com.android.server.telecom",
            "com.android.permissioncontroller",
            "com.google.android.permissioncontroller",
        )
    }
}
