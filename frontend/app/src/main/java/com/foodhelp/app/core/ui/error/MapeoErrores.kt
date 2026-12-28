package com.foodhelp.app.core.ui.error

import androidx.annotation.StringRes
import com.foodhelp.app.R
import com.foodhelp.app.core.network.ApiError
import com.foodhelp.app.core.network.CodigoError

enum class AccionError {
    REINTENTAR,
    IR_A_LOGIN,
    IR_A_BIENVENIDA_HOGAR,
    SNACKBAR
}

data class ErrorMapeado(@StringRes val mensaje: Int?, val accion: AccionError)

fun mapearError(error: ApiError): ErrorMapeado = when (error.codigo) {
    CodigoError.NO_AUTENTICADO -> ErrorMapeado(
        mensaje = R.string.sesion_expirada,
        accion = AccionError.IR_A_LOGIN
    )

    CodigoError.SIN_HOGAR -> ErrorMapeado(
        mensaje = null,
        accion = AccionError.IR_A_BIENVENIDA_HOGAR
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
