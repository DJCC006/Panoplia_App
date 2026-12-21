package com.panoplia.core.common

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/** Lunes de la semana de esta fecha. Las semanas de Panoplia van de lunes a domingo. */
fun LocalDate.weekStart(): LocalDate = with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

/** Domingo de la semana de esta fecha. */
fun LocalDate.weekEnd(): LocalDate = weekStart().plusDays(6)
