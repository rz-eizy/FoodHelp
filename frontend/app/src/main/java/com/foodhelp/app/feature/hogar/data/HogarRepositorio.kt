package com.foodhelp.app.feature.hogar.data

import com.foodhelp.app.core.network.ApiErrorParser
import com.foodhelp.app.core.network.ApiResult
import com.foodhelp.app.core.network.safeApiCall
import com.foodhelp.app.feature.hogar.domain.Hogar
import javax.inject.Inject

interface HogarRepositorio {
    suspend fun crearHogar(nombre: String): ApiResult<Hogar>

    suspend fun unirseAHogar(codigoHogar: String): ApiResult<Hogar>

    suspend fun obtenerHogar(codigoHogar: String): ApiResult<Hogar>

    suspend fun expulsarMiembro(usuarioId: String): ApiResult<Unit>

    suspend fun salirDelHogar(): ApiResult<Unit>
}

class HogarRepositorioImpl @Inject constructor(
    private val api: HogarApi,
    private val errorParser: ApiErrorParser
) : HogarRepositorio {
    override suspend fun crearHogar(nombre: String): ApiResult<Hogar> = when (
        val resultado = safeApiCall(errorParser) {
            api.crearHogar(CrearHogarRequestDto(nombre))
        }
    ) {
        is ApiResult.Exito -> ApiResult.Exito(resultado.datos.aDominio())
        is ApiResult.Error -> resultado
    }

    override suspend fun unirseAHogar(codigoHogar: String): ApiResult<Hogar> = when (
        val resultado = safeApiCall(errorParser) {
            api.unirseAHogar(UnirseHogarRequestDto(codigoHogar))
        }
    ) {
        is ApiResult.Exito -> ApiResult.Exito(resultado.datos.aDominio())
        is ApiResult.Error -> resultado
    }

    override suspend fun obtenerHogar(codigoHogar: String): ApiResult<Hogar> = when (
        val resultado = safeApiCall(errorParser) {
            api.obtenerHogar(codigoHogar)
        }
    ) {
        is ApiResult.Exito -> ApiResult.Exito(resultado.datos.aDominio())
        is ApiResult.Error -> resultado
    }

    override suspend fun expulsarMiembro(usuarioId: String): ApiResult<Unit> =
        safeApiCall(errorParser) { api.expulsarMiembro(usuarioId) }

    override suspend fun salirDelHogar(): ApiResult<Unit> =
        safeApiCall(errorParser) { api.salirDelHogar() }
}
