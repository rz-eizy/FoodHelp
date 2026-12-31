package com.foodhelp.app.feature.hogar.data

import com.foodhelp.app.core.network.ApiErrorParser
import com.foodhelp.app.core.network.ApiResult
import com.foodhelp.app.core.network.CodigoError
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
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

class HogarRepositorioTest {
    private lateinit var server: MockWebServer
    private lateinit var repositorio: HogarRepositorio

    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        coerceInputValues = true
    }

    @Before
    fun preparar() {
        server = MockWebServer()
        server.start()
        val retrofit = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
        repositorio =
            HogarRepositorioImpl(retrofit.create(HogarApi::class.java), ApiErrorParser(json))
    }

    @After
    fun limpiar() {
        server.shutdown()
    }

    @Test
    fun crearHogarMapeaRespuestaYEnviaNombre() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(201).setBody(
                """
                {
                  "id": "e4b9d032-124b-4a5f-9562-b9e7bdfa1832",
                  "nombre": "Casa de Campo",
                  "codigoHogar": "K7W9MNP2QR",
                  "esPropietario": true,
                  "usuarios": [
                    {
                      "id": "c1f7b82e-9d21-4f76-88a1-5f053e1ad944",
                      "nombre": "Ana Gómez",
                      "esPropietario": true
                    }
                  ]
                }
                """.trimIndent()
            )
        )

        val resultado = repositorio.crearHogar("Casa de Campo")

        val hogar = (resultado as ApiResult.Exito).datos
        assertEquals("Casa de Campo", hogar.nombre)
        assertEquals("K7W9MNP2QR", hogar.codigoHogar)
        assertTrue(hogar.esPropietario)
        assertEquals(1, hogar.usuarios.size)
        assertEquals("Ana Gómez", hogar.usuarios.first().nombre)
        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/api/hogares", request.path)
        val cuerpo = json.parseToJsonElement(request.body.readUtf8()).jsonObject
        assertEquals("Casa de Campo", cuerpo.getValue("nombre").jsonPrimitive.content)
    }

    @Test
    fun unirseAHogarMapeaRespuestaYEnviaCodigo() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                {
                  "id": "e4b9d032-124b-4a5f-9562-b9e7bdfa1832",
                  "nombre": "Casa de Campo",
                  "codigoHogar": "K7W9MNP2QR",
                  "esPropietario": false,
                  "usuarios": [
                    {
                      "id": "c1f7b82e-9d21-4f76-88a1-5f053e1ad944",
                      "nombre": "Ana Gómez",
                      "esPropietario": true
                    },
                    {
                      "id": "9f8432a1-55bb-4770-bc10-1845bbcd4123",
                      "nombre": "Carlos López",
                      "esPropietario": false
                    }
                  ]
                }
                """.trimIndent()
            )
        )

        val resultado = repositorio.unirseAHogar("K7W9MNP2QR")

        val hogar = (resultado as ApiResult.Exito).datos
        assertEquals("K7W9MNP2QR", hogar.codigoHogar)
        assertFalse(hogar.esPropietario)
        assertEquals(2, hogar.usuarios.size)
        assertTrue(hogar.usuarios.first().esPropietario)
        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/api/hogares/unirse", request.path)
        val cuerpo = json.parseToJsonElement(request.body.readUtf8()).jsonObject
        assertEquals("K7W9MNP2QR", cuerpo.getValue("codigoHogar").jsonPrimitive.content)
    }

    @Test
    fun obtenerHogarPidePorCodigoYMapeaIntegrantes() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                {
                  "id": "e4b9d032-124b-4a5f-9562-b9e7bdfa1832",
                  "nombre": "Casa de Campo",
                  "codigoHogar": "K7W9MNP2QR",
                  "esPropietario": true,
                  "usuarios": [
                    {
                      "id": "c1f7b82e-9d21-4f76-88a1-5f053e1ad944",
                      "nombre": "Ana Gómez",
                      "esPropietario": true
                    },
                    {
                      "id": "9f8432a1-55bb-4770-bc10-1845bbcd4123",
                      "nombre": "Carlos López",
                      "esPropietario": false
                    }
                  ]
                }
                """.trimIndent()
            )
        )

        val resultado = repositorio.obtenerHogar("K7W9MNP2QR")

        val hogar = (resultado as ApiResult.Exito).datos
        assertEquals("Casa de Campo", hogar.nombre)
        assertEquals(2, hogar.usuarios.size)
        assertEquals("Ana Gómez", hogar.usuarios.first().nombre)
        assertTrue(hogar.usuarios.first().esPropietario)
        val request = server.takeRequest()
        assertEquals("GET", request.method)
        assertEquals("/api/hogares/K7W9MNP2QR", request.path)
    }

    @Test
    fun expulsarMiembroEnviaDeleteYExitoCon204() = runTest {
        server.enqueue(MockResponse().setResponseCode(204))

        val resultado = repositorio.expulsarMiembro("9f8432a1-55bb-4770-bc10-1845bbcd4123")

        assertTrue(resultado is ApiResult.Exito)
        val request = server.takeRequest()
        assertEquals("DELETE", request.method)
        assertEquals("/api/hogares/miembros/9f8432a1-55bb-4770-bc10-1845bbcd4123", request.path)
    }

    @Test
    fun salirDelHogarEnviaPostYExitoCon204() = runTest {
        server.enqueue(MockResponse().setResponseCode(204))

        val resultado = repositorio.salirDelHogar()

        assertTrue(resultado is ApiResult.Exito)
        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/api/hogares/salir", request.path)
    }

    @Test
    fun propagaElErrorDelServidor() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(409)
                .setBody("""{"error":"Ya perteneces a un hogar","codigo":"USUARIO_YA_EN_HOGAR"}""")
        )

        val resultado = repositorio.unirseAHogar("K7W9MNP2QR")

        val error = (resultado as ApiResult.Error).error
        assertEquals(409, error.statusCode)
        assertEquals(CodigoError.USUARIO_YA_EN_HOGAR, error.codigo)
    }
}
