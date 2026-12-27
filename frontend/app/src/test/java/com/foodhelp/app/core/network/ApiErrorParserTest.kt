package com.foodhelp.app.core.network

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ApiErrorParserTest {
    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        coerceInputValues = true
    }
    private val parser = ApiErrorParser(json)

    @Test
    fun parseaErrorGeneralPorCodigo() {
        val body = """{"error":"No autenticado","codigo":"NO_AUTENTICADO"}"""

        val error = parser.parse(401, body)

        assertEquals(401, error.statusCode)
        assertEquals(CodigoError.NO_AUTENTICADO, error.codigo)
        assertEquals("No autenticado", error.mensaje)
        assertTrue(error.campos.isEmpty())
    }

    @Test
    fun parseaErrorDeValidacionConCampos() {
        val body = """
            {
              "error":"Datos de entrada inválidos",
              "codigo":"VALIDACION",
              "campos":{"correo":"El correo no es válido","contrasena":"obligatoria"}
            }
        """.trimIndent()

        val error = parser.parse(400, body)

        assertEquals(CodigoError.VALIDACION, error.codigo)
        assertEquals("El correo no es válido", error.campos["correo"])
        assertEquals("obligatoria", error.campos["contrasena"])
    }

    @Test
    fun usaDesconocidoCuandoCodigoNoExiste() {
        val body = """{"error":"algo","codigo":"CODIGO_NUEVO"}"""

        val error = parser.parse(418, body)

        assertEquals(CodigoError.DESCONOCIDO, error.codigo)
        assertEquals("algo", error.mensaje)
    }

    @Test
    fun toleraCamposDesconocidosYBodyInvalido() {
        val body = """{"error":"x","codigo":"SIN_HOGAR","extra":true}"""

        val error = parser.parse(403, body)
        val invalido = parser.parse(500, "no-json")

        assertEquals(CodigoError.SIN_HOGAR, error.codigo)
        assertEquals(CodigoError.DESCONOCIDO, invalido.codigo)
        assertEquals("", invalido.mensaje)
    }
}
