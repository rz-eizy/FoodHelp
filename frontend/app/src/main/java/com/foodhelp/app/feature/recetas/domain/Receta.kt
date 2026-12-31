package com.foodhelp.app.feature.recetas.domain

data class RecetaSugerida(
    val id: Int,
    val titulo: String,
    val imagen: String?,
    val faltanIngredientes: Int
)

data class Ingrediente(
    val nombre: String,
    val cantidad: Double?,
    val unidad: String?,
    val original: String?
)

data class PasoReceta(val numero: Int, val texto: String)

data class RecetaDetalle(
    val id: Int,
    val titulo: String,
    val imagen: String?,
    val minutos: Int?,
    val porciones: Int?,
    val ingredientes: List<Ingrediente>,
    val pasos: List<PasoReceta>
)

fun textoIngrediente(ingrediente: Ingrediente): String {
    val original = ingrediente.original?.trim().orEmpty()
    if (original.isNotEmpty()) return original
    val partes = buildList {
        ingrediente.cantidad?.takeIf { it > 0.0 }?.let { add(formatearCantidad(it)) }
        ingrediente.unidad?.trim()?.takeIf { it.isNotEmpty() }?.let { add(it) }
        ingrediente.nombre.trim().takeIf { it.isNotEmpty() }?.let { add(it) }
    }
    return partes.joinToString(" ")
}

private fun formatearCantidad(cantidad: Double): String =
    if (cantidad % 1.0 == 0.0) cantidad.toLong().toString() else cantidad.toString()
