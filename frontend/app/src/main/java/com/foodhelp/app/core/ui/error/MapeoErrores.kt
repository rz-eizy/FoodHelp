package com.foodhelp.app.core.ui.error

import androidx.annotation.StringRes
import com.foodhelp.app.R
import com.foodhelp.app.core.network.ApiError
import com.foodhelp.app.core.network.CodigoError

enum class AccionError {
    REINTENTAR,
    IR_A_LOGIN,
    IR_A_BIENVENIDA_HOGAR,
    RECARGAR_PERFIL_E_IR_A_INVENTARIO,
    IR_A_INVENTARIO,
    RECARGAR_ARTICULO,
    RECARGAR_ALERTAS,
    RECARGAR_HOGAR,
    ESTADO_INVENTARIO_VACIO,
    VOLVER,
    SNACKBAR,
    ERROR_FORMULARIO,
    CAMPOS,
    BLOQUEAR_ENVIO
}

data class ErrorMapeado(
    @StringRes val mensaje: Int?,
    val accion: AccionError,
    val campo: String? = null
)

fun mapearError(error: ApiError): ErrorMapeado = when (error.codigo) {
    CodigoError.NO_AUTENTICADO -> ErrorMapeado(
        mensaje = R.string.sesion_expirada,
        accion = AccionError.IR_A_LOGIN
    )

    CodigoError.CREDENCIALES_INVALIDAS -> ErrorMapeado(
        mensaje = R.string.error_credenciales_invalidas,
        accion = AccionError.ERROR_FORMULARIO
    )

    CodigoError.CORREO_YA_REGISTRADO -> ErrorMapeado(
        mensaje = R.string.error_correo_ya_registrado,
        accion = AccionError.CAMPOS,
        campo = "correo"
    )

    CodigoError.CONTRASENA_INCORRECTA -> ErrorMapeado(
        mensaje = R.string.error_contrasena_incorrecta,
        accion = AccionError.CAMPOS,
        campo = "contrasena"
    )

    CodigoError.VALIDACION -> ErrorMapeado(
        mensaje = R.string.error_generico,
        accion = AccionError.CAMPOS
    )

    CodigoError.FECHA_VENCIMIENTO_PASADA -> ErrorMapeado(
        mensaje = R.string.error_fecha_vencimiento_pasada,
        accion = AccionError.CAMPOS,
        campo = "fechaVencimiento"
    )

    CodigoError.CANTIDAD_INSUFICIENTE -> ErrorMapeado(
        mensaje = R.string.error_cantidad_insuficiente,
        accion = AccionError.RECARGAR_ARTICULO
    )

    CodigoError.ARTICULO_NO_ENCONTRADO -> ErrorMapeado(
        mensaje = R.string.error_articulo_no_encontrado,
        accion = AccionError.IR_A_INVENTARIO
    )

    CodigoError.ALERTA_NO_ENCONTRADA -> ErrorMapeado(
        mensaje = R.string.error_alerta_no_encontrada,
        accion = AccionError.RECARGAR_ALERTAS
    )

    CodigoError.INVENTARIO_VACIO -> ErrorMapeado(
        mensaje = R.string.recetas_vacio_inventario,
        accion = AccionError.ESTADO_INVENTARIO_VACIO
    )

    CodigoError.RECETA_NO_ENCONTRADA -> ErrorMapeado(
        mensaje = R.string.error_receta_no_encontrada,
        accion = AccionError.VOLVER
    )

    CodigoError.SERVICIO_EXTERNO_NO_DISPONIBLE -> ErrorMapeado(
        mensaje = R.string.error_recetas_no_disponible,
        accion = AccionError.REINTENTAR
    )

    CodigoError.DEMASIADOS_INTENTOS -> ErrorMapeado(
        mensaje = R.string.error_demasiados_intentos,
        accion = AccionError.BLOQUEAR_ENVIO
    )

    CodigoError.SIN_HOGAR -> ErrorMapeado(
        mensaje = null,
        accion = AccionError.IR_A_BIENVENIDA_HOGAR
    )

    CodigoError.USUARIO_YA_EN_HOGAR -> ErrorMapeado(
        mensaje = null,
        accion = AccionError.RECARGAR_PERFIL_E_IR_A_INVENTARIO
    )

    CodigoError.EXPULSADO_DEL_HOGAR -> ErrorMapeado(
        mensaje = R.string.error_expulsado_del_hogar,
        accion = AccionError.CAMPOS,
        campo = "codigoHogar"
    )

    CodigoError.HOGAR_NO_ENCONTRADO -> ErrorMapeado(
        mensaje = R.string.error_hogar_no_encontrado,
        accion = AccionError.CAMPOS,
        campo = "codigoHogar"
    )

    CodigoError.NO_PROPIETARIO -> ErrorMapeado(
        mensaje = R.string.error_no_propietario,
        accion = AccionError.RECARGAR_HOGAR
    )

    CodigoError.MIEMBRO_NO_ENCONTRADO -> ErrorMapeado(
        mensaje = R.string.error_miembro_no_encontrado,
        accion = AccionError.RECARGAR_HOGAR
    )

    CodigoError.ACCESO_DENEGADO, CodigoError.HOGAR_AJENO -> ErrorMapeado(
        mensaje = R.string.error_sin_acceso,
        accion = AccionError.SNACKBAR
    )

    CodigoError.SIN_CONEXION, CodigoError.TIEMPO_AGOTADO -> ErrorMapeado(
        mensaje = R.string.error_sin_conexion,
        accion = AccionError.REINTENTAR
    )

    CodigoError.CONFLICTO -> ErrorMapeado(
        mensaje = R.string.error_conflicto,
        accion = AccionError.REINTENTAR
    )

    else -> ErrorMapeado(
        mensaje = R.string.error_generico,
        accion = AccionError.REINTENTAR
    )
}
