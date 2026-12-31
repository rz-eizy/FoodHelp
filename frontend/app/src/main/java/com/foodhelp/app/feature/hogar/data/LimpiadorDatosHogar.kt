package com.foodhelp.app.feature.hogar.data

import com.foodhelp.app.feature.alertas.data.AlertasRepositorio
import com.foodhelp.app.feature.inventario.data.InventarioRepositorio
import com.foodhelp.app.feature.recetas.data.RecetasRepositorio

interface LimpiadorDatosHogar {
    fun limpiar()
}

class LimpiadorDatosHogarImpl(
    private val inventarioRepositorio: InventarioRepositorio,
    private val alertasRepositorio: AlertasRepositorio,
    private val recetasRepositorio: RecetasRepositorio
) : LimpiadorDatosHogar {
    override fun limpiar() {
        inventarioRepositorio.limpiarDatosHogar()
        alertasRepositorio.limpiarDatosHogar()
        recetasRepositorio.limpiarDatosHogar()
    }
}
