package com.foodhelp.app.feature.recetas.data

import com.foodhelp.app.core.network.ApiErrorParser
import com.foodhelp.app.core.network.ApiResult
import com.foodhelp.app.core.network.safeApiCall
import com.foodhelp.app.feature.recetas.domain.RecetaDetalle
import com.foodhelp.app.feature.recetas.domain.RecetaSugerida
import javax.inject.Inject

interface RecetasRepositorio {
    fun limpiarDatosHogar() = Unit

    suspend fun obtenerSugerencias(
        revisionInventario: Int,
        forzar: Boolean = false
    ): ApiResult<List<RecetaSugerida>>

    suspend fun obtenerReceta(recetaId: Int): ApiResult<RecetaDetalle>
}

class RecetasRepositorioImpl @Inject constructor(
    private val api: RecetasApi,
    private val errorParser: ApiErrorParser
) : RecetasRepositorio {
    private var cache: CacheSugerencias? = null

    override fun limpiarDatosHogar() {
        cache = null
    }

    override suspend fun obtenerSugerencias(
        revisionInventario: Int,
        forzar: Boolean
    ): ApiResult<List<RecetaSugerida>> {
        val actual = cache
        if (!forzar && actual != null && actual.revision == revisionInventario) {
            return ApiResult.Exito(actual.sugerencias)
        }
        return when (
            val resultado = safeApiCall(errorParser) {
                api.obtenerSugerencias()
            }
        ) {
            is ApiResult.Exito -> {
                val sugerencias = resultado.datos.map { it.aDominio() }
                cache = CacheSugerencias(revisionInventario, sugerencias)
                ApiResult.Exito(sugerencias)
            }

            is ApiResult.Error -> resultado
        }
    }

    override suspend fun obtenerReceta(recetaId: Int): ApiResult<RecetaDetalle> = when (
        val resultado = safeApiCall(errorParser) {
            api.obtenerReceta(recetaId)
        }
    ) {
        is ApiResult.Exito -> ApiResult.Exito(resultado.datos.aDominio())
        is ApiResult.Error -> resultado
    }

    private data class CacheSugerencias(val revision: Int, val sugerencias: List<RecetaSugerida>)
}
