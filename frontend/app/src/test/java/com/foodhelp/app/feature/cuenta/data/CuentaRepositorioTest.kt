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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

class CuentaRepositorioTest {
    private lateinit var server: MockWebServer
    private lateinit var repositorio: CuentaRepositorio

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
            CuentaRepositorioImpl(retrofit.create(CuentaApi::class.java), ApiErrorParser(json))
    }

    @After
    fun limpiar() {
        server.shutdown()
    }

    @Test
    fun cierraSesionCon204() = runTest {
        server.enqueue(MockResponse().setResponseCode(204))

        val resultado = repositorio.cerrarSesion()

        assertTrue(resultado is ApiResult.Exito)
        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/api/usuarios/me/logout", request.path)
    }

    @Test
    fun eliminaCuentaConContrasena() = runTest {
        server.enqueue(MockResponse().setResponseCode(204))

        val resultado = repositorio.eliminarCuenta("Password123")

        assertTrue(resultado is ApiResult.Exito)
        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/api/usuarios/me/eliminar", request.path)
        assertEquals("""{"contrasena":"Password123"}""", request.body.readUtf8())
    }

    @Test
    fun propagaContrasenaIncorrecta() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(403)
                .setBody("""{"error":"Contraseña incorrecta","codigo":"CONTRASENA_INCORRECTA"}""")
        )

        val resultado = repositorio.eliminarCuenta("incorrecta")

        val error = (resultado as ApiResult.Error).error
        assertEquals(403, error.statusCode)
        assertEquals(CodigoError.CONTRASENA_INCORRECTA, error.codigo)
    }
}
