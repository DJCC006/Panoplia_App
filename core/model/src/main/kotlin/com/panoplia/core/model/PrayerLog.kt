package com.panoplia.core.model

import java.time.LocalDate

/** Sesión de oración. Puede haber varias al día. */
data class PrayerLog(
    val id: Long = 0,
    val date: LocalDate,
    val minutes: Int,
    val note: String? = null,
)
