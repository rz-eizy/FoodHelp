package com.foodhelp.app.core.session

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class EventosGlobalesTest {
    @Test
    fun `emite sesion expirada`() = runTest {
        val eventos = EventosGlobales()

        eventos.sesionExpirada()

        assertEquals(EventosGlobales.Evento.SesionExpirada, eventos.eventos.first())
    }

    @Test
    fun `emite sin hogar`() = runTest {
        val eventos = EventosGlobales()

        eventos.sinHogar()

        assertEquals(EventosGlobales.Evento.SinHogar, eventos.eventos.first())
    }
}
