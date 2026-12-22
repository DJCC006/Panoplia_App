package com.panoplia.core.ui.component

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.panoplia.core.ui.R
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/** Locale de los textos de la app (no el del sistema). */
@Composable
fun rememberAppLocale(): Locale {
    val tag = stringResource(R.string.core_ui_locale_tag)
    return remember(tag) { Locale.forLanguageTag(tag) }
}

/** Fecha en el idioma de la app, por ejemplo "domingo, 20 de diciembre de 2026" con [FormatStyle.FULL]. */
@Composable
fun formatDate(date: LocalDate, style: FormatStyle = FormatStyle.LONG): String {
    val locale = rememberAppLocale()
    val formatter = remember(locale, style) { DateTimeFormatter.ofLocalizedDate(style).withLocale(locale) }
    return date.format(formatter).replaceFirstChar { it.titlecase(locale) }
}

/** Hora en el idioma de la app y con el formato de 12 o 24 horas del teléfono. */
@Composable
fun formatTime(time: LocalTime): String {
    val locale = rememberAppLocale()
    val pattern = if (DateFormat.is24HourFormat(LocalContext.current)) "HH:mm" else "h:mm a"
    return time.format(DateTimeFormatter.ofPattern(pattern, locale))
}
