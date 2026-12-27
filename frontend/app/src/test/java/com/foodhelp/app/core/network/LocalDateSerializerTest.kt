package com.foodhelp.app.core.network

import java.time.LocalDate
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class LocalDateSerializerTest {
    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        coerceInputValues = true
    }

    @Serializable
    private data class FechaDto(
        @Serializable(with = LocalDateSerializer::class)
        val fecha: LocalDate
    )

    @Test
    fun serializaYDeserializaIsoLocalDate() {
        val dto = FechaDto(LocalDate.of(2026, 12, 31))

        val texto = json.encodeToString(FechaDto.serializer(), dto)
        val decodificado = json.decodeFromString(FechaDto.serializer(), texto)

        assertEquals("""{"fecha":"2026-12-31"}""", texto)
        assertEquals(dto, decodificado)
    }
}
