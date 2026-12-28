package com.foodhelp.app.feature.auth.data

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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

class AuthRepositorioTest {
    private lateinit var server: MockWebServer
    private lateinit var repositorio: AuthRepositorio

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
            AuthRepositorioImpl(retrofit.create(AuthApi::class.java), ApiErrorParser(json))
    }

    @After
    fun limpiar() {
        server.shutdown()
    }

    @Test
    fun iniciaSesionConCorreoYContrasena() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"token":"jwt-login","tipo":"Bearer"}"""
            )
        )

        val resultado = repositorio.iniciarSesion("ana@ejemplo.com", "MiPassword123")

        val sesion = (resultado as ApiResult.Exito).datos
        assertEquals("jwt-login", sesion.token)
        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/api/auth/login", request.path)
        val cuerpo = json.parseToJsonElement(request.body.readUtf8()).jsonObject
        assertEquals("ana@ejemplo.com", cuerpo["correo"]?.jsonPrimitive?.content)
        assertEquals("MiPassword123", cuerpo["contrasena"]?.jsonPrimitive?.content)
    }

    @Test
    fun registraCuentaConNombreCorreoYContrasena() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(201).setBody(
                """{"token":"jwt-registro","tipo":"Bearer"}"""
            )
        )

        val resultado = repositorio.registrarse("Ana Gómez", "ana@ejemplo.com", "MiPassword123")

        val sesion = (resultado as ApiResult.Exito).datos
        assertEquals("jwt-registro", sesion.token)
        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/api/auth/registro", request.path)
        val cuerpo = json.parseToJsonElement(request.body.readUtf8()).jsonObject
        assertEquals("Ana Gómez", cuerpo["nombre"]?.jsonPrimitive?.content)
        assertEquals("ana@ejemplo.com", cuerpo["correo"]?.jsonPrimitive?.content)
        assertEquals("MiPassword123", cuerpo["contrasena"]?.jsonPrimitive?.content)
    }

    @Test
    fun propagaCredencialesInvalidas() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(401)
                .setBody("""{"error":"Credenciales inválidas","codigo":"CREDENCIALES_INVALIDAS"}""")
        )

        val resultado = repositorio.iniciarSesion("ana@ejemplo.com", "incorrecta")

        val error = (resultado as ApiResult.Error).error
        assertEquals(401, error.statusCode)
        assertEquals(CodigoError.CREDENCIALES_INVALIDAS, error.codigo)
    }

    @Test
    fun propagaCorreoYaRegistrado() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(409)
                .setBody("""{"error":"Correo registrado","codigo":"CORREO_YA_REGISTRADO"}""")
        )

        val resultado = repositorio.registrarse("Ana Gómez", "ana@ejemplo.com", "MiPassword123")

        val error = (resultado as ApiResult.Error).error
        assertEquals(409, error.statusCode)
        assertEquals(CodigoError.CORREO_YA_REGISTRADO, error.codigo)
    }

    @Test
    fun propagaCamposDeValidacion() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(400).setBody(
                """
                {
                  "error": "Datos de entrada inválidos",
                  "codigo": "VALIDACION",
                  "campos": {"contrasena": "La contraseña debe tener entre 8 y 72 caracteres"}
                }
                """.trimIndent()
            )
        )

        val resultado = repositorio.registrarse("Ana Gómez", "ana@ejemplo.com", "corta")

        val error = (resultado as ApiResult.Error).error
        assertEquals(CodigoError.VALIDACION, error.codigo)
        assertTrue(error.campos.containsKey("contrasena"))
    }
}
