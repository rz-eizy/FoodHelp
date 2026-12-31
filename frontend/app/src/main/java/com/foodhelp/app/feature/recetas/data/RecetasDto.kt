package com.foodhelp.app.feature.recetas.data

import com.foodhelp.app.feature.recetas.domain.Ingrediente
import com.foodhelp.app.feature.recetas.domain.PasoReceta
import com.foodhelp.app.feature.recetas.domain.RecetaDetalle
import com.foodhelp.app.feature.recetas.domain.RecetaSugerida
import kotlinx.serialization.Serializable

@Serializable
data class RecetaSugeridaDto(
    val id: Int,
    val title: String,
    val image: String? = null,
    val missedIngredientCount: Int = 0
)

@Serializable
data class RecetaDetalleDto(
    val id: Int,
    val title: String,
    val image: String? = null,
    val readyInMinutes: Int? = null,
    val servings: Int? = null,
    val ingredients: List<IngredienteDto> = emptyList(),
    val steps: List<PasoDto> = emptyList()
)

@Serializable
data class IngredienteDto(
    val name: String = "",
    val amount: Double? = null,
    val unit: String? = null,
    val original: String? = null
)

@Serializable
data class PasoDto(val number: Int = 0, val step: String = "")

fun RecetaSugeridaDto.aDominio(): RecetaSugerida = RecetaSugerida(
    id = id,
    titulo = title,
    imagen = image?.takeIf { it.isNotBlank() },
    faltanIngredientes = missedIngredientCount
)

fun RecetaDetalleDto.aDominio(): RecetaDetalle = RecetaDetalle(
    id = id,
    titulo = title,
    imagen = image?.takeIf { it.isNotBlank() },
    minutos = readyInMinutes,
    porciones = servings,
    ingredientes = ingredients.map { it.aDominio() },
    pasos = steps.map { PasoReceta(numero = it.number, texto = it.step) }
)

fun IngredienteDto.aDominio(): Ingrediente = Ingrediente(
    nombre = name,
    cantidad = amount,
    unidad = unit,
    original = original
)
