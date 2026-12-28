package com.foodhelp.app.feature.cuenta.data

import com.foodhelp.app.core.network.ApiErrorParser
import com.foodhelp.app.core.network.ApiResult
import com.foodhelp.app.core.network.safeApiCall
import javax.inject.Inject

interface CuentaRepositorio {
    suspend fun cerrarSesion(): ApiResult<Unit>

    suspend fun eliminarCuenta(contrasena: String): ApiResult<Unit>
}

class CuentaRepositorioImpl @Inject constructor(
    private val api: CuentaApi,
    private val errorParser: ApiErrorParser
) : CuentaRepositorio {
    override suspend fun cerrarSesion(): ApiResult<Unit> =
        safeApiCall(errorParser) { api.cerrarSesion() }

    override suspend fun eliminarCuenta(contrasena: String): ApiResult<Unit> =
        safeApiCall(errorParser) {
            api.eliminarCuenta(EliminarCuentaRequestDto(contrasena = contrasena))
        }
}
