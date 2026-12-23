package com.panoplia.domain.progression

/**
 * Reglas de XP (sección 4). Son datos: el XP se recalcula siempre desde el registro de
 * eventos, así que cambiar un valor aquí reajusta todo el historial (D-043).
 */
data class XpRules(
    /** Primera lectura de cada día, al Cinturón de la verdad. */
    val readingXp: Int = 20,
    /** Extra si alguna lectura del día lleva nota. */
    val readingNoteBonusXp: Int = 5,
    /** Cada vez que la racha de lectura alcanza un múltiplo de estos días… */
    val streakMilestoneDays: Int = 7,
    /** …se suma este bonus al Cinturón. */
    val streakMilestoneXp: Int = 30,
    /** Repaso correcto (Difícil, Bien o Fácil), a la Espada. */
    val correctReviewXp: Int = 5,
    /** Versículo nuevo aprendido, a la Espada. */
    val verseLearnedXp: Int = 30,
    /** Versículo dominado: a la Espada y a la pieza de su categoría. */
    val verseMasteredXp: Int = 100,
    /** Oración: XP por minuto registrado (10 minutos = 20 XP). */
    val prayerXpPerMinute: Int = 2,
    /** Tope diario de XP de oración, para que una sesión larga no desequilibre la armadura. */
    val prayerMaxXpPerDay: Int = 60,
    /** Check-in de reglas de vida: XP a la Coraza por cada regla cumplida… */
    val lifeRuleKeptXp: Int = 10,
    /** …hasta este tope diario (3 reglas). */
    val lifeRulesMaxXpPerDay: Int = 30,
    /** Bonus por completar las tres misiones del día, para cada pieza que entrenan (Cinturón, Espada, Oración). */
    val dailyMissionsBonusXpPerPiece: Int = 10,
    /** Circuito del Modo Monje antes de la hora límite: al Cinturón y a la Oración (sección 8.5). */
    val monkModeOnTimeXpPerPiece: Int = 15,
    /** Petición respondida, al Escudo de la fe. */
    val prayerAnsweredXp: Int = 20,
    /** Entrada de gratitud, al Escudo… */
    val gratitudeXp: Int = 5,
    /** …hasta este número de entradas por día. */
    val gratitudeMaxEntriesPerDay: Int = 3,
    /** Acción de servicio de la semana, al Calzado del evangelio de la paz (una por semana). */
    val serviceActionXp: Int = 40,
    /** Reflexión semanal, al Yelmo de la salvación (una por semana). */
    val weeklyReflectionXp: Int = 40,
    /** Día sin intentos de abrir lo bloqueado, a la Coraza (sección 8.5). */
    val blockFreeDayXp: Int = 15,
) {
    init {
        require(streakMilestoneDays > 0) { "streakMilestoneDays debe ser positivo" }
        require(
            listOf(
                readingXp, readingNoteBonusXp, streakMilestoneXp, correctReviewXp, verseLearnedXp, verseMasteredXp, prayerXpPerMinute,
                prayerMaxXpPerDay, lifeRuleKeptXp, lifeRulesMaxXpPerDay, dailyMissionsBonusXpPerPiece, monkModeOnTimeXpPerPiece,
                prayerAnsweredXp, gratitudeXp, gratitudeMaxEntriesPerDay, serviceActionXp, weeklyReflectionXp, blockFreeDayXp,
            )
                .all { it >= 0 },
        ) { "Los valores de XP no pueden ser negativos" }
    }
}
