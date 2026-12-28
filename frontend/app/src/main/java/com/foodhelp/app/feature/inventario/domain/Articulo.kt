package com.foodhelp.app.feature.inventario.domain

import java.time.LocalDate

data class Articulo(
    val id: String,
    val nombre: String,
    val fechaVencimiento: LocalDate,
    val cantidad: Int,
    val categoria: Categoria,
    val hogarId: String,
    val nombreIngles: String?
)
