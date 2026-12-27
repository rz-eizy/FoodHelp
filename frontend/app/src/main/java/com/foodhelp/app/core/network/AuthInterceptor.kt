package com.foodhelp.app.core.network

import com.foodhelp.app.core.session.SesionExpiradaHandler
import com.foodhelp.app.core.session.TokenProvider
import okhttp3.Interceptor
import okhttp3.Response

class AuthInterceptor(
    private val tokenProvider: TokenProvider,
    private val sesionExpiradaHandler: SesionExpiradaHandler
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val path = request.url.encodedPath
        val esRutaAuth = path.startsWith("/api/auth/")
        val token = tokenProvider.getToken()
        val solicitud = if (!esRutaAuth && !token.isNullOrBlank()) {
            request.newBuilder()
                .header("Authorization", "Bearer $token")
                .build()
        } else {
            request
        }
        val response = chain.proceed(solicitud)
        if (response.code == 401 && !esRutaAuth) {
            sesionExpiradaHandler.onSesionExpirada()
        }
        return response
    }
}
