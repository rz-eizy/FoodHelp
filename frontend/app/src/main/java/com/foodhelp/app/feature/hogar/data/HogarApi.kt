package com.foodhelp.app.feature.hogar.data

import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

interface HogarApi {
    @POST("api/hogares")
    suspend fun crearHogar(@Body request: CrearHogarRequestDto): HogarDto

    @POST("api/hogares/unirse")
    suspend fun unirseAHogar(@Body request: UnirseHogarRequestDto): HogarDto

    @GET("api/hogares/{codigoHogar}")
    suspend fun obtenerHogar(@Path("codigoHogar") codigoHogar: String): HogarDto

    @DELETE("api/hogares/miembros/{usuarioId}")
    suspend fun expulsarMiembro(@Path("usuarioId") usuarioId: String)

    @POST("api/hogares/salir")
    suspend fun salirDelHogar()
}
