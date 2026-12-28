package com.foodhelp.app.navigation

import kotlinx.serialization.Serializable

sealed interface Ruta {
    @Serializable
    data object Apertura : Ruta

    @Serializable
    data object Login : Ruta

    @Serializable
    data object Registro : Ruta

    @Serializable
    data object BienvenidaHogar : Ruta

    @Serializable
    data object CrearHogar : Ruta

    @Serializable
    data object UnirseHogar : Ruta

    @Serializable
    data class CodigoCreado(val codigoHogar: String) : Ruta

    @Serializable
    data object Inventario : Ruta

    @Serializable
    data class DetalleProducto(val articuloId: String) : Ruta

    @Serializable
    data class EditarProducto(val articuloId: String) : Ruta

    @Serializable
    data object Alertas : Ruta

    @Serializable
    data object MiHogar : Ruta

    @Serializable
    data object Recetas : Ruta

    @Serializable
    data class DetalleReceta(val recetaId: Int) : Ruta

    @Serializable
    data object Cuenta : Ruta
}
