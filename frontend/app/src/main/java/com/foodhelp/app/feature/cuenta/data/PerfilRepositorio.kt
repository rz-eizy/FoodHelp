package com.foodhelp.app.feature.cuenta.data

import com.foodhelp.app.core.network.ApiErrorParser
import com.foodhelp.app.core.network.ApiResult
import com.foodhelp.app.core.network.safeApiCall
import com.foodhelp.app.feature.cuenta.domain.Perfil
import javax.inject.Inject

interface PerfilRepositorio {
    suspend fun obtenerPerfil(): ApiResult<Perfil>
}

class PerfilRepositorioImpl @Inject constructor(
    private val api: PerfilApi,
    private val errorParser: ApiErrorParser
) : PerfilRepositorio {
    override suspend fun obtenerPerfil(): ApiResult<Perfil> =
        when (val resultado = safeApiCall(errorParser) { api.obtenerPerfil() }) {
            is ApiResult.Exito -> ApiResult.Exito(resultado.datos.aDominio())
            is ApiResult.Error -> resultado
        }
}
