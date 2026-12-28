package com.foodhelp.app.feature.cuenta.data

import retrofit2.http.Body
import retrofit2.http.POST

interface CuentaApi {
    @POST("api/usuarios/me/logout")
    suspend fun cerrarSesion()

    @POST("api/usuarios/me/eliminar")
    suspend fun eliminarCuenta(@Body request: EliminarCuentaRequestDto)
}
