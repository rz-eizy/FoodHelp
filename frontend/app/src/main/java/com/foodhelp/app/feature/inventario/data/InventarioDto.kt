package com.foodhelp.app.feature.inventario.data

import com.foodhelp.app.feature.inventario.domain.Articulo
import com.foodhelp.app.feature.inventario.domain.Categoria
import java.time.LocalDate
import kotlinx.serialization.Contextual
import kotlinx.serialization.Serializable

@Serializable
data class ArticuloDto(
    val id: String,
    val nombre: String,
    @Contextual val fechaVencimiento: LocalDate,
    val cantidad: Int,
    val categoria: String = Categoria.OTROS.name,
    val hogarId: String = "",
    val nombreIngles: String? = null
)

@Serializable
data class CrearArticuloRequestDto(
    val nombre: String,
    @Contextual val fechaVencimiento: LocalDate,
    val cantidad: Int,
    val categoria: String = Categoria.OTROS.name,
    val nombreIngles: String? = null
)

@Serializable
data class RestarCantidadRequestDto(val cantidad: Int)

fun ArticuloDto.aDominio(): Articulo = Articulo(
    id = id,
    nombre = nombre,
    fechaVencimiento = fechaVencimiento,
    cantidad = cantidad,
    categoria = Categoria.desdeServidor(categoria),
    hogarId = hogarId,
    nombreIngles = nombreIngles
)
