package com.foodhelp.app.feature.recetas.data

import retrofit2.http.GET
import retrofit2.http.Path

interface RecetasApi {
    @GET("api/recetas/sugerencias")
    suspend fun obtenerSugerencias(): List<RecetaSugeridaDto>

    @GET("api/recetas/{id}")
    suspend fun obtenerReceta(@Path("id") id: Int): RecetaDetalleDto
}
