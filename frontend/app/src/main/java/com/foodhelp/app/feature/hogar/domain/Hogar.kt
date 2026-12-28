package com.foodhelp.app.feature.hogar.domain

data class Hogar(
    val id: String,
    val nombre: String,
    val codigoHogar: String,
    val esPropietario: Boolean,
    val usuarios: List<MiembroHogar>
)

data class MiembroHogar(val id: String, val nombre: String, val esPropietario: Boolean)
