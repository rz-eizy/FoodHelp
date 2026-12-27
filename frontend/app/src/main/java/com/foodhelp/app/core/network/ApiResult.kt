package com.foodhelp.app.core.network

sealed interface ApiResult<out T> {
    data class Exito<T>(val datos: T) : ApiResult<T>

    data class Error(val error: ApiError) : ApiResult<Nothing>
}
