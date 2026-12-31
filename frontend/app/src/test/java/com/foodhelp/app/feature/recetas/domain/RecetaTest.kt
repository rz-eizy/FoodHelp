package com.foodhelp.app.feature.recetas.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class RecetaTest {
    @Test
    fun `ingrediente usa el texto original cuando viene informado`() {
        val ingrediente = Ingrediente(
            nombre = "pasta",
            cantidad = 200.0,
            unidad = "g",
            original = "200 g de pasta"
        )

        assertEquals("200 g de pasta", textoIngrediente(ingrediente))
    }

    @Test
    fun `ingrediente sin original arma cantidad unidad nombre`() {
        val ingrediente = Ingrediente(
            nombre = "pasta",
            cantidad = 200.0,
            unidad = "g",
            original = "   "
        )

        assertEquals("200 g pasta", textoIngrediente(ingrediente))
    }

    @Test
    fun `ingrediente omite cantidad y unidad ausentes`() {
        val sinCantidad = Ingrediente(
            nombre = "cebolla",
            cantidad = null,
            unidad = null,
            original = null
        )
        val conDecimal = Ingrediente(
            nombre = "cebolla",
            cantidad = 0.5,
            unidad = "",
            original = ""
        )

        assertEquals("cebolla", textoIngrediente(sinCantidad))
        assertEquals("0.5 cebolla", textoIngrediente(conDecimal))
    }

    @Test
    fun `ingrediente con solo nombre devuelve el nombre`() {
        val ingrediente = Ingrediente(
            nombre = "sal",
            cantidad = 0.0,
            unidad = null,
            original = null
        )

        assertEquals("sal", textoIngrediente(ingrediente))
    }
}
