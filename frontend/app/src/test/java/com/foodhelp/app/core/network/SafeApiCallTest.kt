package com.foodhelp.app.core.network

import java.io.IOException
import java.net.SocketTimeoutException
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

class SafeApiCallTest {
    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        coerceInputValues = true
    }
    private val parser = ApiErrorParser(json)

    @Test
    fun devuelveExitoCuandoLaLlamadaFunciona() = runTest {
        val resultado = safeApiCall(parser) { "ok" }

        assertTrue(resultado is ApiResult.Exito)
        assertEquals("ok", (resultado as ApiResult.Exito).datos)
    }

    @Test
    fun traduceHttpExceptionConCodigoDelBackend() = runTest {
        val body = """{"error":"Demasiados intentos","codigo":"DEMASIADOS_INTENTOS"}"""
            .toResponseBody("application/json".toMediaType())
        val response = Response.error<String>(429, body)

        val resultado = safeApiCall(parser) { throw HttpException(response) }

        val error = (resultado as ApiResult.Error).error
        assertEquals(429, error.statusCode)
        assertEquals(CodigoError.DEMASIADOS_INTENTOS, error.codigo)
    }

    @Test
    fun traduceTimeout() = runTest {
        val resultado = safeApiCall(parser) { throw SocketTimeoutException("timeout") }

        val error = (resultado as ApiResult.Error).error
        assertEquals(CodigoError.TIEMPO_AGOTADO, error.codigo)
    }

    @Test
    fun traduceIOExceptionComoSinConexion() = runTest {
        val resultado = safeApiCall(parser) { throw IOException("sin red") }

        val error = (resultado as ApiResult.Error).error
        assertEquals(CodigoError.SIN_CONEXION, error.codigo)
    }
}
