package com.foodhelp.app.feature.alertas.data

import com.foodhelp.app.feature.alertas.domain.Alerta
import java.time.LocalDate
import kotlinx.serialization.Contextual
import kotlinx.serialization.Serializable

@Serializable
data class AlertaDto(
    val id: String,
    val articuloId: String,
    val nombreProducto: String,
    val diasRestantes: Int,
    val leida: Boolean = false,
    @Contextual val fechaCreacion: LocalDate,
    val vencido: Boolean = false
)

@Serializable
data class ContadorAlertasDto(val noLeidas: Int = 0)

@Serializable
data class MarcarTodasLeidasDto(val actualizadas: Int = 0)

fun AlertaDto.aDominio(): Alerta = Alerta(
    id = id,
    articuloId = articuloId,
    nombreProducto = nombreProducto,
    diasRestantes = diasRestantes,
    leida = leida,
    fechaCreacion = fechaCreacion,
    vencido = vencido
)
