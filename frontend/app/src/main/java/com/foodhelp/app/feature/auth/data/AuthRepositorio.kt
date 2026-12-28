package com.foodhelp.app.feature.auth.data

import com.foodhelp.app.core.network.ApiErrorParser
import com.foodhelp.app.core.network.ApiResult
import com.foodhelp.app.core.network.safeApiCall
import com.foodhelp.app.feature.auth.domain.SesionAutenticada
import javax.inject.Inject

interface AuthRepositorio {
    suspend fun iniciarSesion(correo: String, contrasena: String): ApiResult<SesionAutenticada>

    suspend fun registrarse(
        nombre: String,
        correo: String,
        contrasena: String
    ): ApiResult<SesionAutenticada>
}

class AuthRepositorioImpl @Inject constructor(
    private val api: AuthApi,
    private val errorParser: ApiErrorParser
) : AuthRepositorio {
    override suspend fun iniciarSesion(
        correo: String,
        contrasena: String
    ): ApiResult<SesionAutenticada> = when (
        val resultado = safeApiCall(errorParser) {
            api.login(LoginRequestDto(correo = correo, contrasena = contrasena))
        }
    ) {
        is ApiResult.Exito -> ApiResult.Exito(resultado.datos.aDominio())
        is ApiResult.Error -> resultado
    }

    override suspend fun registrarse(
        nombre: String,
        correo: String,
        contrasena: String
    ): ApiResult<SesionAutenticada> = when (
        val resultado = safeApiCall(errorParser) {
            api.registro(
                RegistroRequestDto(
                    nombre = nombre,
                    correo = correo,
                    contrasena = contrasena
                )
            )
        }
    ) {
        is ApiResult.Exito -> ApiResult.Exito(resultado.datos.aDominio())
        is ApiResult.Error -> resultado
    }
}
