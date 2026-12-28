package com.foodhelp.app.feature.cuenta.data

import kotlinx.serialization.Serializable

@Serializable
data class EliminarCuentaRequestDto(val contrasena: String)
