package com.foodhelp.app.feature.cuenta.data

import com.foodhelp.app.feature.cuenta.domain.HogarResumen
import com.foodhelp.app.feature.cuenta.domain.Perfil
import kotlinx.serialization.Serializable

@Serializable
data class PerfilDto(
    val id: String,
    val nombre: String,
    val correo: String,
    val hogar: HogarResumenDto? = null
)

@Serializable
data class HogarResumenDto(
    val id: String,
    val nombre: String,
    val codigoHogar: String,
    val esPropietario: Boolean = false
)

fun PerfilDto.aDominio(): Perfil = Perfil(
    id = id,
    nombre = nombre,
    correo = correo,
    hogar = hogar?.aDominio()
)

fun HogarResumenDto.aDominio(): HogarResumen = HogarResumen(
    id = id,
    nombre = nombre,
    codigoHogar = codigoHogar,
    esPropietario = esPropietario
)
