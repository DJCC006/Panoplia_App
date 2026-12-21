package com.panoplia.core.model

import java.time.LocalDate

/** Registro de lectura diaria. La nota de una línea es opcional (sección 6). */
data class ReadingLog(
    val id: Long = 0,
    val date: LocalDate,
    val passage: String,
    val minutes: Int,
    val note: String? = null,
)
