package com.foodhelp.app.feature.alertas.data

import com.foodhelp.app.core.network.ApiErrorParser
import com.foodhelp.app.core.network.ApiResult
import com.foodhelp.app.core.network.CodigoError
import com.foodhelp.app.core.network.LocalDateSerializer
import com.foodhelp.app.feature.alertas.domain.Alerta
import java.time.LocalDate
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.contextual
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

class AlertasRepositorioTest {
    private lateinit var server: MockWebServer
    private lateinit var repositorio: AlertasRepositorio

    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        coerceInputValues = true
        serializersModule = SerializersModule {
            contextual(LocalDate::class, LocalDateSerializer)
        }
    }

    @Before
    fun preparar() {
        server = MockWebServer()
        server.start()
        val retrofit = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
        repositorio = AlertasRepositorioImpl(
            retrofit.create(AlertasApi::class.java),
            ApiErrorParser(json)
        )
    }

    @After
    fun limpiar() {
        server.shutdown()
    }

    @Test
    fun `obtenerAlertas envia pagina tamano y filtro y mapea los campos`() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                [
                  {
                    "id": "al1",
                    "articuloId": "a1",
                    "nombreProducto": "Yogurt Natural",
                    "diasRestantes": 2,
                    "leida": false,
                    "fechaCreacion": "2026-11-15",
                    "vencido": false
                  },
                  {
                    "id": "al2",
                    "articuloId": "a2",
                    "nombreProducto": "Pan",
                    "diasRestantes": -1,
                    "leida": true,
                    "fechaCreacion": "2026-11-14",
                    "vencido": true
                  }
                ]
                """.trimIndent()
            )
        )

        val resultado = repositorio.obtenerAlertas(leida = false, pagina = 1)

        val alertas = (resultado as ApiResult.Exito).datos
        assertEquals(2, alertas.size)
        assertEquals("al1", alertas[0].id)
        assertEquals("a1", alertas[0].articuloId)
        assertEquals("Yogurt Natural", alertas[0].nombreProducto)
        assertEquals(2, alertas[0].diasRestantes)
        assertFalse(alertas[0].leida)
        assertEquals(LocalDate.of(2026, 11, 15), alertas[0].fechaCreacion)
        assertFalse(alertas[0].vencido)
        assertTrue(alertas[1].vencido)
        assertTrue(alertas[1].leida)
        val request = server.takeRequest()
        assertEquals("GET", request.method)
        assertEquals("/api/alertas", request.requestUrl?.encodedPath)
        assertEquals("1", request.requestUrl?.queryParameter("page"))
        assertEquals("50", request.requestUrl?.queryParameter("size"))
        assertEquals("false", request.requestUrl?.queryParameter("leida"))
    }

    @Test
    fun `obtenerAlertas omite leida cuando no hay filtro`() = runTest {
        server.enqueue(MockResponse().setResponseCode(200).setBody("[]"))

        val resultado = repositorio.obtenerAlertas(leida = null, pagina = 0)

        assertEquals(ApiResult.Exito(emptyList<Alerta>()), resultado)
        val request = server.takeRequest()
        assertEquals("0", request.requestUrl?.queryParameter("page"))
        assertEquals("50", request.requestUrl?.queryParameter("size"))
        assertEquals(null, request.requestUrl?.queryParameter("leida"))
    }

    @Test
    fun `obtenerAlertas propaga el error`() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(500)
                .setBody("""{"error":"Algo salió mal","codigo":"ERROR_INTERNO"}""")
        )

        val resultado = repositorio.obtenerAlertas(leida = true, pagina = 0)

        assertEquals(
            CodigoError.ERROR_INTERNO,
            (resultado as ApiResult.Error).error.codigo
        )
    }

    @Test
    fun `actualizarContador consulta el endpoint y actualiza las no leidas`() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(200).setBody("""{"noLeidas": 4}""")
        )

        val resultado = repositorio.actualizarContador()

        assertEquals(ApiResult.Exito(4), resultado)
        assertEquals(4, repositorio.noLeidas.value)
        val request = server.takeRequest()
        assertEquals("GET", request.method)
        assertEquals("/api/alertas/no-leidas/contador", request.path)
    }

    @Test
    fun `actualizarContador propaga el error y conserva el valor previo`() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(200).setBody("""{"noLeidas": 2}""")
        )
        server.enqueue(
            MockResponse().setResponseCode(500)
                .setBody("""{"error":"Algo salió mal","codigo":"ERROR_INTERNO"}""")
        )

        repositorio.actualizarContador()
        val resultado = repositorio.actualizarContador()

        assertEquals(
            CodigoError.ERROR_INTERNO,
            (resultado as ApiResult.Error).error.codigo
        )
        assertEquals(2, repositorio.noLeidas.value)
    }

    @Test
    fun `marcarLeida hace PATCH y baja el contador`() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(200).setBody("""{"noLeidas": 2}""")
        )
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                {
                  "id": "al1",
                  "articuloId": "a1",
                  "nombreProducto": "Yogurt Natural",
                  "diasRestantes": 2,
                  "leida": true,
                  "fechaCreacion": "2026-11-15",
                  "vencido": false
                }
                """.trimIndent()
            )
        )

        repositorio.actualizarContador()
        val resultado = repositorio.marcarLeida("al1")

        val alerta = (resultado as ApiResult.Exito).datos
        assertTrue(alerta.leida)
        assertEquals(1, repositorio.noLeidas.value)
        server.takeRequest()
        val request = server.takeRequest()
        assertEquals("PATCH", request.method)
        assertEquals("/api/alertas/al1/leida", request.path)
    }

    @Test
    fun `marcarLeida propaga el 404 sin bajar el contador`() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(200).setBody("""{"noLeidas": 2}""")
        )
        server.enqueue(
            MockResponse().setResponseCode(404)
                .setBody("""{"error":"No existe","codigo":"ALERTA_NO_ENCONTRADA"}""")
        )

        repositorio.actualizarContador()
        val resultado = repositorio.marcarLeida("al1")

        assertEquals(
            CodigoError.ALERTA_NO_ENCONTRADA,
            (resultado as ApiResult.Error).error.codigo
        )
        assertEquals(2, repositorio.noLeidas.value)
    }

    @Test
    fun `marcarTodasLeidas hace POST deja el contador en cero y devuelve actualizadas`() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(200).setBody("""{"noLeidas": 3}""")
        )
        server.enqueue(
            MockResponse().setResponseCode(200).setBody("""{"actualizadas": 3}""")
        )

        repositorio.actualizarContador()
        val resultado = repositorio.marcarTodasLeidas()

        assertEquals(ApiResult.Exito(3), resultado)
        assertEquals(0, repositorio.noLeidas.value)
        server.takeRequest()
        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/api/alertas/marcar-todas-leidas", request.path)
    }

    @Test
    fun `limpiarDatosHogar deja el contador en cero`() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(200).setBody("""{"noLeidas": 3}""")
        )
        repositorio.actualizarContador()
        assertEquals(3, repositorio.noLeidas.value)

        repositorio.limpiarDatosHogar()

        assertEquals(0, repositorio.noLeidas.value)
    }

    @Test
    fun `marcarTodasLeidas propaga el error y conserva el contador`() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(200).setBody("""{"noLeidas": 3}""")
        )
        server.enqueue(
            MockResponse().setResponseCode(500)
                .setBody("""{"error":"Algo salió mal","codigo":"ERROR_INTERNO"}""")
        )

        repositorio.actualizarContador()
        val resultado = repositorio.marcarTodasLeidas()

        assertEquals(
            CodigoError.ERROR_INTERNO,
            (resultado as ApiResult.Error).error.codigo
        )
        assertEquals(3, repositorio.noLeidas.value)
    }
}
