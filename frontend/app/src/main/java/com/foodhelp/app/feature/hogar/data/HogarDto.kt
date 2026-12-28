package com.foodhelp.app.feature.hogar.data

import com.foodhelp.app.feature.hogar.domain.Hogar
import com.foodhelp.app.feature.hogar.domain.MiembroHogar
import kotlinx.serialization.Serializable

@Serializable
data class CrearHogarRequestDto(val nombre: String)

@Serializable
data class UnirseHogarRequestDto(val codigoHogar: String)

@Serializable
data class HogarDto(
    val id: String,
    val nombre: String,
    val codigoHogar: String,
    val esPropietario: Boolean = false,
    val usuarios: List<MiembroHogarDto> = emptyList()
)

@Serializable
data class MiembroHogarDto(val id: String, val nombre: String, val esPropietario: Boolean = false)

fun HogarDto.aDominio(): Hogar = Hogar(
    id = id,
    nombre = nombre,
    codigoHogar = codigoHogar,
    esPropietario = esPropietario,
    usuarios = usuarios.map { it.aDominio() }
)

fun MiembroHogarDto.aDominio(): MiembroHogar = MiembroHogar(
    id = id,
    nombre = nombre,
    esPropietario = esPropietario
)
