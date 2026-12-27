package com.foodhelp.app.core.network

data class ApiError(
    val statusCode: Int,
    val codigo: CodigoError,
    val mensaje: String,
    val campos: Map<String, String> = emptyMap()
)
