package com.foodhelp.app.core.util

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class UrgenciaTest {
    @Test
    fun vencidoEsDiasNegativos() {
        assertEquals(NivelUrgencia.VENCIDO, nivelDeUrgencia(-1))
        assertEquals(NivelUrgencia.VENCIDO, nivelDeUrgencia(-30))
    }

    @Test
    fun prontoVaDeCeroATres() {
        assertEquals(NivelUrgencia.PRONTO, nivelDeUrgencia(0))
        assertEquals(NivelUrgencia.PRONTO, nivelDeUrgencia(3))
    }

    @Test
    fun proximoVaDeCuatroADiez() {
        assertEquals(NivelUrgencia.PROXIMO, nivelDeUrgencia(4))
        assertEquals(NivelUrgencia.PROXIMO, nivelDeUrgencia(10))
    }

    @Test
    fun holgadoEsMayorADiez() {
        assertEquals(NivelUrgencia.HOLGADO, nivelDeUrgencia(11))
        assertEquals(NivelUrgencia.HOLGADO, nivelDeUrgencia(365))
    }

    @Test
    fun diasHastaEntreMeses() {
        assertEquals(31, diasHasta(LocalDate.of(2026, 3, 31), LocalDate.of(2026, 2, 28)))
        assertEquals(-31, diasHasta(LocalDate.of(2026, 2, 28), LocalDate.of(2026, 3, 31)))
    }

    @Test
    fun diasHastaEntreAnios() {
        assertEquals(365, diasHasta(LocalDate.of(2027, 1, 1), LocalDate.of(2026, 1, 1)))
    }

    @Test
    fun diasHastaEnAnioBisiesto() {
        assertEquals(366, diasHasta(LocalDate.of(2025, 1, 1), LocalDate.of(2024, 1, 1)))
        assertEquals(1, diasHasta(LocalDate.of(2024, 3, 1), LocalDate.of(2024, 2, 29)))
    }
}
