package com.foodhelp.app.core.di

import java.time.Clock
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test

class ClockModuleTest {
    @Test
    fun `el reloj usa la zona horaria de Santiago`() {
        val clock: Clock = ClockModule.provideClock()

        assertEquals(ZoneId.of("America/Santiago"), clock.zone)
    }
}
