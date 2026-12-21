package com.panoplia.core.ui.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import com.panoplia.core.ui.R
import java.time.LocalDate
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
