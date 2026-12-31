package com.foodhelp.app.feature.inventario.data

import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface InventarioApi {
    @GET("api/inventario")
    suspend fun obtenerInventario(
        @Query("page") page: Int,
        @Query("size") size: Int
    ): List<ArticuloDto>

    @GET("api/inventario/{articuloId}")
    suspend fun obtenerArticulo(@Path("articuloId") articuloId: String): ArticuloDto

    @POST("api/inventario")
    suspend fun crearArticulo(@Body request: CrearArticuloRequestDto): ArticuloDto

    @PATCH("api/inventario/{articuloId}")
    suspend fun actualizarArticulo(
        @Path("articuloId") articuloId: String,
        @Body request: ActualizarArticuloRequestDto
    ): ArticuloDto

    @DELETE("api/inventario/{articuloId}")
    suspend fun eliminarArticulo(@Path("articuloId") articuloId: String)

    @PATCH("api/inventario/{articuloId}/restar")
    suspend fun restarCantidad(
        @Path("articuloId") articuloId: String,
        @Body request: RestarCantidadRequestDto
    ): ArticuloDto
}
