package com.foodhelp.app.feature.auth.data

import com.foodhelp.app.feature.auth.domain.SesionAutenticada
import kotlinx.serialization.Serializable

@Serializable
data class LoginRequestDto(val correo: String, val contrasena: String)

@Serializable
data class RegistroRequestDto(val nombre: String, val correo: String, val contrasena: String)

@Serializable
data class AuthResponseDto(val token: String, val tipo: String = "Bearer")

fun AuthResponseDto.aDominio(): SesionAutenticada = SesionAutenticada(token = token)
