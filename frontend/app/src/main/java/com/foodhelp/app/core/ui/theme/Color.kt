package com.foodhelp.app.core.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

@Immutable
data class ParColoresUrgencia(val fondo: Color, val texto: Color)

@Immutable
data class ColoresUrgencia(
    val vencido: ParColoresUrgencia,
    val pronto: ParColoresUrgencia,
    val proximo: ParColoresUrgencia
)

val ColoresUrgenciaClaro = ColoresUrgencia(
    vencido = ParColoresUrgencia(fondo = Color(0xFFFFDAD6), texto = Color(0xFF410002)),
    pronto = ParColoresUrgencia(fondo = Color(0xFFFFDDB3), texto = Color(0xFF2A1800)),
    proximo = ParColoresUrgencia(fondo = Color(0xFFF6E587), texto = Color(0xFF201C00))
)

val ColoresUrgenciaOscuro = ColoresUrgencia(
    vencido = ParColoresUrgencia(fondo = Color(0xFF93000A), texto = Color(0xFFFFDAD6)),
    pronto = ParColoresUrgencia(fondo = Color(0xFF653E00), texto = Color(0xFFFFDDB3)),
    proximo = ParColoresUrgencia(fondo = Color(0xFF514700), texto = Color(0xFFF6E587))
)
