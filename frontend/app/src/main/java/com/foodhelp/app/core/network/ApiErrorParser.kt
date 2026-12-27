package com.foodhelp.app.core.network

import kotlinx.serialization.json.Json

class ApiErrorParser(private val json: Json) {
    fun parse(statusCode: Int, body: String?): ApiError {
        val dto = body?.takeIf { it.isNotBlank() }?.let {
            runCatching { json.decodeFromString(ErrorResponseDto.serializer(), it) }.getOrNull()
        }
        val codigo = dto?.codigo
            ?.let { runCatching { CodigoError.valueOf(it) }.getOrNull() }
            ?: CodigoError.DESCONOCIDO
        return ApiError(
            statusCode = statusCode,
            codigo = codigo,
            mensaje = dto?.error.orEmpty(),
            campos = dto?.campos.orEmpty()
        )
    }
}
