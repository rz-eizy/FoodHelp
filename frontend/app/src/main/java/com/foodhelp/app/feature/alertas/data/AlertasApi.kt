package com.foodhelp.app.feature.alertas.data

import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface AlertasApi {
    @GET("api/alertas")
    suspend fun obtenerAlertas(
        @Query("page") page: Int,
        @Query("size") size: Int,
        @Query("leida") leida: Boolean?
    ): List<AlertaDto>

    @PATCH("api/alertas/{alertaId}/leida")
    suspend fun marcarLeida(@Path("alertaId") alertaId: String): AlertaDto

    @POST("api/alertas/marcar-todas-leidas")
    suspend fun marcarTodasLeidas(): MarcarTodasLeidasDto

    @GET("api/alertas/no-leidas/contador")
    suspend fun obtenerContador(): ContadorAlertasDto
}
