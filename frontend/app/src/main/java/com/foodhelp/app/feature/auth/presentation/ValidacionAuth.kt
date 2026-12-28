package com.foodhelp.app.feature.auth.presentation

import com.foodhelp.app.R

internal object ValidacionAuth {
    const val NOMBRE_MAX = 100
    const val CORREO_MAX = 254
    const val CONTRASENA_MIN = 8
    const val CONTRASENA_MAX = 72

    private val REGEX_CORREO = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")

    fun validarNombre(nombre: String): Int? = when {
        nombre.isBlank() -> R.string.auth_error_nombre_obligatorio
        nombre.length > NOMBRE_MAX -> R.string.auth_error_nombre_max
        else -> null
    }

    fun validarCorreo(correo: String): Int? = when {
        correo.isBlank() -> R.string.auth_error_correo_obligatorio
        correo.length > CORREO_MAX -> R.string.auth_error_correo_max
        !REGEX_CORREO.matches(correo.trim()) -> R.string.auth_error_correo_invalido
        else -> null
    }

    fun validarCorreoLogin(correo: String): Int? = when {
        correo.isBlank() -> R.string.auth_error_correo_obligatorio
        !REGEX_CORREO.matches(correo.trim()) -> R.string.auth_error_correo_invalido
        else -> null
    }

    fun validarContrasenaRegistro(contrasena: String): Int? = when {
        contrasena.isBlank() -> R.string.auth_error_contrasena_obligatoria

        contrasena.length !in CONTRASENA_MIN..CONTRASENA_MAX ->
            R.string.auth_error_contrasena_rango

        else -> null
    }

    fun validarContrasenaLogin(contrasena: String): Int? = when {
        contrasena.isBlank() -> R.string.auth_error_contrasena_obligatoria
        contrasena.length > CONTRASENA_MAX -> R.string.auth_error_contrasena_max
        else -> null
    }
}
