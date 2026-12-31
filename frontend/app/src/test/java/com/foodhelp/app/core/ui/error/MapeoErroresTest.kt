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
    fun `fecha pasada marca el campo fecha de vencimiento`() {
        val mapeado = mapearError(error(CodigoError.FECHA_VENCIMIENTO_PASADA))

        assertEquals(R.string.error_fecha_vencimiento_pasada, mapeado.mensaje)
        assertEquals(AccionError.CAMPOS, mapeado.accion)
        assertEquals("fechaVencimiento", mapeado.campo)
    }

    @Test
    fun `cantidad insuficiente pide recargar el articulo`() {
        val mapeado = mapearError(error(CodigoError.CANTIDAD_INSUFICIENTE))

        assertEquals(R.string.error_cantidad_insuficiente, mapeado.mensaje)
        assertEquals(AccionError.RECARGAR_ARTICULO, mapeado.accion)
    }

    @Test
    fun `articulo no encontrado vuelve a inventario`() {
        val mapeado = mapearError(error(CodigoError.ARTICULO_NO_ENCONTRADO))

        assertEquals(R.string.error_articulo_no_encontrado, mapeado.mensaje)
        assertEquals(AccionError.IR_A_INVENTARIO, mapeado.accion)
    }

    @Test
    fun `alerta no encontrada pide recargar alertas`() {
        val mapeado = mapearError(error(CodigoError.ALERTA_NO_ENCONTRADA, statusCode = 404))

        assertEquals(R.string.error_alerta_no_encontrada, mapeado.mensaje)
        assertEquals(AccionError.RECARGAR_ALERTAS, mapeado.accion)
    }

    @Test
    fun `inventario vacio muestra estado vacio de recetas`() {
        val mapeado = mapearError(error(CodigoError.INVENTARIO_VACIO, statusCode = 400))

        assertEquals(R.string.recetas_vacio_inventario, mapeado.mensaje)
        assertEquals(AccionError.ESTADO_INVENTARIO_VACIO, mapeado.accion)
    }

    @Test
    fun `receta no encontrada avisa y vuelve`() {
        val mapeado = mapearError(error(CodigoError.RECETA_NO_ENCONTRADA, statusCode = 404))

        assertEquals(R.string.error_receta_no_encontrada, mapeado.mensaje)
        assertEquals(AccionError.VOLVER, mapeado.accion)
    }

    @Test
    fun `servicio externo no disponible pide reintentar con mensaje de recetas`() {
        val mapeado =
            mapearError(error(CodigoError.SERVICIO_EXTERNO_NO_DISPONIBLE, statusCode = 502))

        assertEquals(R.string.error_recetas_no_disponible, mapeado.mensaje)
        assertEquals(AccionError.REINTENTAR, mapeado.accion)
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

    @Test
    fun `credenciales invalidas se muestran en el formulario`() {
        val mapeado = mapearError(error(CodigoError.CREDENCIALES_INVALIDAS, statusCode = 401))

        assertEquals(R.string.error_credenciales_invalidas, mapeado.mensaje)
        assertEquals(AccionError.ERROR_FORMULARIO, mapeado.accion)
    }

    @Test
    fun `correo registrado se asocia al campo correo`() {
        val mapeado = mapearError(error(CodigoError.CORREO_YA_REGISTRADO, statusCode = 409))

        assertEquals(R.string.error_correo_ya_registrado, mapeado.mensaje)
        assertEquals(AccionError.CAMPOS, mapeado.accion)
        assertEquals("correo", mapeado.campo)
    }

    @Test
    fun `contrasena incorrecta se asocia al campo contrasena`() {
        val mapeado = mapearError(error(CodigoError.CONTRASENA_INCORRECTA, statusCode = 403))

        assertEquals(R.string.error_contrasena_incorrecta, mapeado.mensaje)
        assertEquals(AccionError.CAMPOS, mapeado.accion)
        assertEquals("contrasena", mapeado.campo)
    }

    @Test
    fun `validacion se resuelve por campos`() {
        val mapeado = mapearError(error(CodigoError.VALIDACION, statusCode = 400))

        assertEquals(AccionError.CAMPOS, mapeado.accion)
    }

    @Test
    fun `usuario ya en hogar recarga el perfil y va al inventario`() {
        val mapeado = mapearError(error(CodigoError.USUARIO_YA_EN_HOGAR, statusCode = 409))

        assertEquals(null, mapeado.mensaje)
        assertEquals(AccionError.RECARGAR_PERFIL_E_IR_A_INVENTARIO, mapeado.accion)
    }

    @Test
    fun `expulsado del hogar se asocia al campo codigo`() {
        val mapeado = mapearError(error(CodigoError.EXPULSADO_DEL_HOGAR, statusCode = 403))

        assertEquals(R.string.error_expulsado_del_hogar, mapeado.mensaje)
        assertEquals(AccionError.CAMPOS, mapeado.accion)
        assertEquals("codigoHogar", mapeado.campo)
    }

    @Test
    fun `hogar no encontrado se asocia al campo codigo`() {
        val mapeado = mapearError(error(CodigoError.HOGAR_NO_ENCONTRADO, statusCode = 404))

        assertEquals(R.string.error_hogar_no_encontrado, mapeado.mensaje)
        assertEquals(AccionError.CAMPOS, mapeado.accion)
        assertEquals("codigoHogar", mapeado.campo)
    }

    @Test
    fun `demasiados intentos bloquea el envio`() {
        val mapeado = mapearError(error(CodigoError.DEMASIADOS_INTENTOS, statusCode = 429))

        assertEquals(R.string.error_demasiados_intentos, mapeado.mensaje)
        assertEquals(AccionError.BLOQUEAR_ENVIO, mapeado.accion)
    }

    @Test
    fun `no propietario pide recargar el hogar`() {
        val mapeado = mapearError(error(CodigoError.NO_PROPIETARIO, statusCode = 403))

        assertEquals(R.string.error_no_propietario, mapeado.mensaje)
        assertEquals(AccionError.RECARGAR_HOGAR, mapeado.accion)
    }

    @Test
    fun `miembro no encontrado pide recargar el hogar`() {
        val mapeado = mapearError(error(CodigoError.MIEMBRO_NO_ENCONTRADO, statusCode = 404))

        assertEquals(R.string.error_miembro_no_encontrado, mapeado.mensaje)
        assertEquals(AccionError.RECARGAR_HOGAR, mapeado.accion)
    }

    private fun error(codigo: CodigoError, statusCode: Int = 400): ApiError =
        ApiError(statusCode = statusCode, codigo = codigo, mensaje = "error")
}
