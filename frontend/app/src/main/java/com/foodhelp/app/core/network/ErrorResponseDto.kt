package com.foodhelp.app.core.network

import kotlinx.serialization.Serializable

@Serializable
data class ErrorResponseDto(
    val error: String? = null,
    val codigo: String? = null,
    val campos: Map<String, String>? = null
)
