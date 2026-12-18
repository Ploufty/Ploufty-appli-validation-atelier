package io.github.ploufty.foteli.data

import java.util.Calendar

/**
 * Périodes scolaires P1 à P5. Les dates de vacances changent selon la zone (A, B, C) :
 * la période est estimée d'après le mois, et l'enseignant peut la forcer dans Réglages.
 */
object Periods {
    val ALL = 1..5

    /** Sept-oct : P1 ; nov-déc : P2 ; janv-févr : P3 ; mars-avr : P4 ; mai-août : P5. */
    fun ofMonth(month: Int): Int = when (month) {
        9, 10 -> 1
        11, 12 -> 2
        1, 2 -> 3
        3, 4 -> 4
        else -> 5
    }

    fun of(millis: Long): Int = ofMonth(Calendar.getInstance().apply { timeInMillis = millis }.get(Calendar.MONTH) + 1)

    /** [override] : 0 = automatique, 1 à 5 = période choisie par l'enseignant. */
    fun current(override: Int, now: Long = System.currentTimeMillis()): Int = if (override in ALL) override else of(now)

    /** Même règle en SQL, pour la migration des photos déjà prises. */
    const val SQL_FROM_TAKEN_AT =
        "CASE CAST(strftime('%m', takenAt / 1000, 'unixepoch', 'localtime') AS INTEGER) " +
            "WHEN 9 THEN 1 WHEN 10 THEN 1 WHEN 11 THEN 2 WHEN 12 THEN 2 WHEN 1 THEN 3 WHEN 2 THEN 3 WHEN 3 THEN 4 WHEN 4 THEN 4 ELSE 5 END"
}
