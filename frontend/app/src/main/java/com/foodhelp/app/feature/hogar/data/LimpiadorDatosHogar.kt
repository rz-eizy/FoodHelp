package com.foodhelp.app.feature.hogar.data

import com.foodhelp.app.feature.alertas.data.AlertasRepositorio
import com.foodhelp.app.feature.inventario.data.InventarioRepositorio

interface LimpiadorDatosHogar {
    fun limpiar()
}

class LimpiadorDatosHogarImpl(
    private val inventarioRepositorio: InventarioRepositorio,
    private val alertasRepositorio: AlertasRepositorio
) : LimpiadorDatosHogar {
    override fun limpiar() {
        inventarioRepositorio.limpiarDatosHogar()
        alertasRepositorio.limpiarDatosHogar()
    }
}
