package com.foodhelp.app.core.util

import java.time.LocalDate
import java.time.temporal.ChronoUnit

enum class NivelUrgencia {
    VENCIDO,
    PRONTO,
    PROXIMO,
    HOLGADO
}

fun nivelDeUrgencia(dias: Int): NivelUrgencia = when {
    dias < 0 -> NivelUrgencia.VENCIDO
    dias <= 3 -> NivelUrgencia.PRONTO
    dias <= 10 -> NivelUrgencia.PROXIMO
    else -> NivelUrgencia.HOLGADO
}

fun diasHasta(fechaVencimiento: LocalDate, hoy: LocalDate): Int =
    ChronoUnit.DAYS.between(hoy, fechaVencimiento).toInt()
