package com.foodhelp.app.core.ui.error

import com.foodhelp.app.R
import com.foodhelp.app.core.network.ApiError
import com.foodhelp.app.core.network.CodigoError
import org.junit.Assert.assertEquals
import org.junit.Test

class MapeoErroresTest {
    @Test
    fun `no autenticado lleva a login con aviso`() {
        val mapeado = mapearError(error(CodigoError.NO_AUTENTICADO))

        assertEquals(R.string.sesion_expirada, mapeado.mensaje)
        assertEquals(AccionError.IR_A_LOGIN, mapeado.accion)
    }

    @Test
    fun `sin hogar lleva a bienvenida de hogar`() {
        val mapeado = mapearError(error(CodigoError.SIN_HOGAR))

        assertEquals(null, mapeado.mensaje)
        assertEquals(AccionError.IR_A_BIENVENIDA_HOGAR, mapeado.accion)
    }

    @Test
    fun `sin conexion o timeout pide reintentar`() {
        val sinConexion = mapearError(error(CodigoError.SIN_CONEXION))
        val timeout = mapearError(error(CodigoError.TIEMPO_AGOTADO))

        assertEquals(R.string.error_sin_conexion, sinConexion.mensaje)
        assertEquals(AccionError.REINTENTAR, sinConexion.accion)
        assertEquals(R.string.error_sin_conexion, timeout.mensaje)
        assertEquals(AccionError.REINTENTAR, timeout.accion)
    }

    @Test
    fun `error interno usa mensaje generico`() {
        val mapeado = mapearError(error(CodigoError.ERROR_INTERNO))

        assertEquals(R.string.error_generico, mapeado.mensaje)
        assertEquals(AccionError.REINTENTAR, mapeado.accion)
    }

    private fun error(codigo: CodigoError): ApiError =
        ApiError(statusCode = 400, codigo = codigo, mensaje = "error")
}
