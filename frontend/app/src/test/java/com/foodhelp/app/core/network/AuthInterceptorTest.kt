package com.foodhelp.app.core.network

import com.foodhelp.app.core.session.SesionExpiradaHandler
import com.foodhelp.app.core.session.TokenProvider
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class AuthInterceptorTest {
    private lateinit var server: MockWebServer

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun agregaAuthorizationEnRutaProtegida() {
        server.enqueue(MockResponse().setResponseCode(200))
        val client = cliente(token = "jwt-token", handler = SesionExpiradaHandler { })

        client.newCall(Request.Builder().url(server.url("/api/inventario")).build()).execute()

        val request = server.takeRequest()
        assertEquals("Bearer jwt-token", request.getHeader("Authorization"))
    }

    @Test
    fun noAgregaAuthorizationEnRutaDeAuth() {
        server.enqueue(
            MockResponse().setResponseCode(
                401
            ).setBody("""{"error":"x","codigo":"CREDENCIALES_INVALIDAS"}""")
        )
        var llamadas = 0
        val client = cliente(token = "jwt-token", handler = SesionExpiradaHandler { llamadas++ })

        client.newCall(Request.Builder().url(server.url("/api/auth/login")).build()).execute()

        val request = server.takeRequest()
        assertNull(request.getHeader("Authorization"))
        assertEquals(0, llamadas)
    }

    @Test
    fun un401EnRutaProtegidaInvocaHandler() {
        server.enqueue(
            MockResponse().setResponseCode(
                401
            ).setBody("""{"error":"No autenticado","codigo":"NO_AUTENTICADO"}""")
        )
        var llamadas = 0
        val client = cliente(token = "jwt-token", handler = SesionExpiradaHandler { llamadas++ })

        client.newCall(Request.Builder().url(server.url("/api/alertas")).build()).execute()

        assertEquals(1, llamadas)
    }

    @Test
    fun un403NoInvocaHandler() {
        server.enqueue(
            MockResponse().setResponseCode(
                403
            ).setBody("""{"error":"Sin hogar","codigo":"SIN_HOGAR"}""")
        )
        var llamadas = 0
        val client = cliente(token = "jwt-token", handler = SesionExpiradaHandler { llamadas++ })

        client.newCall(Request.Builder().url(server.url("/api/inventario")).build()).execute()

        assertEquals(0, llamadas)
    }

    @Test
    fun sinTokenNoAgregaCabecera() {
        server.enqueue(MockResponse().setResponseCode(200))
        val client = cliente(token = null, handler = SesionExpiradaHandler { })

        client.newCall(Request.Builder().url(server.url("/api/inventario")).build()).execute()

        val request = server.takeRequest()
        assertNull(request.getHeader("Authorization"))
    }

    private fun cliente(token: String?, handler: SesionExpiradaHandler): OkHttpClient =
        OkHttpClient.Builder()
            .addInterceptor(AuthInterceptor(TokenProvider { token }, handler))
            .build()
}
