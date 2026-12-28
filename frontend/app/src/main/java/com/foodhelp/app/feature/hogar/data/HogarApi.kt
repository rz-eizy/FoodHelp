package com.foodhelp.app.feature.hogar.data

import retrofit2.http.Body
import retrofit2.http.POST

interface HogarApi {
    @POST("api/hogares")
    suspend fun crearHogar(@Body request: CrearHogarRequestDto): HogarDto

    @POST("api/hogares/unirse")
    suspend fun unirseAHogar(@Body request: UnirseHogarRequestDto): HogarDto
}
