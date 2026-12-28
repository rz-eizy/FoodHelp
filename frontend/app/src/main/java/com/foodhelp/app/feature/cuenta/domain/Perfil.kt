package com.foodhelp.app.feature.cuenta.domain

data class Perfil(val id: String, val nombre: String, val correo: String, val hogar: HogarResumen?)

data class HogarResumen(
    val id: String,
    val nombre: String,
    val codigoHogar: String,
    val esPropietario: Boolean = false
)
