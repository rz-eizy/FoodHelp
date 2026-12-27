package com.foodhelp.app.core.network

import java.io.IOException
import java.net.SocketTimeoutException
import retrofit2.HttpException

suspend fun <T> safeApiCall(errorParser: ApiErrorParser, call: suspend () -> T): ApiResult<T> =
    try {
        ApiResult.Exito(call())
    } catch (e: HttpException) {
        val body = runCatching { e.response()?.errorBody()?.string() }.getOrNull()
        ApiResult.Error(errorParser.parse(e.code(), body))
    } catch (e: SocketTimeoutException) {
        ApiResult.Error(
            ApiError(
                statusCode = 0,
                codigo = CodigoError.TIEMPO_AGOTADO,
                mensaje = e.message.orEmpty()
            )
        )
    } catch (e: IOException) {
        ApiResult.Error(
            ApiError(
                statusCode = 0,
                codigo = CodigoError.SIN_CONEXION,
                mensaje = e.message.orEmpty()
            )
        )
    }
