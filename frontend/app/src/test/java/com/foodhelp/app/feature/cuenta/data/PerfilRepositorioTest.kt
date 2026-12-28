package com.foodhelp.app.feature.cuenta.data

import com.foodhelp.app.core.network.ApiErrorParser
import com.foodhelp.app.core.network.ApiResult
import com.foodhelp.app.core.network.CodigoError
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

class PerfilRepositorioTest {
    private lateinit var server: MockWebServer
    private lateinit var repositorio: PerfilRepositorio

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
            PerfilRepositorioImpl(retrofit.create(PerfilApi::class.java), ApiErrorParser(json))
    }

    @After
    fun limpiar() {
        server.shutdown()
    }

    @Test
    fun obtienePerfilConHogar() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                {
                  "id": "c1f7b82e-9d21-4f76-88a1-5f053e1ad944",
                  "nombre": "Ana Gómez",
                  "correo": "ana@ejemplo.com",
                  "hogar": {
                    "id": "e4b9d032-124b-4a5f-9562-b9e7bdfa1832",
                    "nombre": "Familia Gómez",
                    "codigoHogar": "ABCDEF2345"
                  }
                }
                """.trimIndent()
            )
        )

        val resultado = repositorio.obtenerPerfil()

        val perfil = (resultado as ApiResult.Exito).datos
        assertEquals("Ana Gómez", perfil.nombre)
        assertEquals("Familia Gómez", perfil.hogar?.nombre)
        assertEquals("ABCDEF2345", perfil.hogar?.codigoHogar)
        val request = server.takeRequest()
        assertEquals("GET", request.method)
        assertEquals("/api/usuarios/me", request.path)
    }

    @Test
    fun obtienePerfilSinHogar() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                {
                  "id": "c1f7b82e-9d21-4f76-88a1-5f053e1ad944",
                  "nombre": "Ana Gómez",
                  "correo": "ana@ejemplo.com",
                  "hogar": null
                }
                """.trimIndent()
            )
        )

        val resultado = repositorio.obtenerPerfil()

        val perfil = (resultado as ApiResult.Exito).datos
        assertNull(perfil.hogar)
    }

    @Test
    fun propagaElErrorDelServidor() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(401)
                .setBody("""{"error":"No autenticado","codigo":"NO_AUTENTICADO"}""")
        )

        val resultado = repositorio.obtenerPerfil()

        val error = (resultado as ApiResult.Error).error
        assertEquals(401, error.statusCode)
        assertEquals(CodigoError.NO_AUTENTICADO, error.codigo)
    }
}
