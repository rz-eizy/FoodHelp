package com.foodhelp.app.feature.alertas.domain

import java.time.LocalDate

data class Alerta(
    val id: String,
    val articuloId: String,
    val nombreProducto: String,
    val diasRestantes: Int,
    val leida: Boolean,
    val fechaCreacion: LocalDate,
    val vencido: Boolean
)
