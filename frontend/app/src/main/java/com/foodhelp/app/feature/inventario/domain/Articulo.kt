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

data class CambiosArticulo(
    val nombre: String? = null,
    val fechaVencimiento: LocalDate? = null,
    val cantidad: Int? = null,
    val categoria: Categoria? = null,
    val nombreIngles: String? = null
) {
    val hayCambios: Boolean
        get() = nombre != null || fechaVencimiento != null || cantidad != null ||
            categoria != null || nombreIngles != null
}
