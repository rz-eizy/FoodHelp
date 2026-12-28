package com.foodhelp.app.feature.cuenta.data

import retrofit2.http.GET

interface PerfilApi {
    @GET("api/usuarios/me")
    suspend fun obtenerPerfil(): PerfilDto
}
