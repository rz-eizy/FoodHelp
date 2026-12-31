package com.foodhelp.app.feature.auth.presentation

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.foodhelp.app.R
import com.foodhelp.app.core.network.ApiError
import com.foodhelp.app.core.network.ApiResult
import com.foodhelp.app.core.session.SessionManager
import com.foodhelp.app.core.ui.error.AccionError
import com.foodhelp.app.core.ui.error.ErrorMapeado
import com.foodhelp.app.core.ui.error.MensajeError
import com.foodhelp.app.core.ui.error.mapearError
import com.foodhelp.app.feature.auth.data.AuthRepositorio
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

data class LoginUiState(
    val correo: String = "",
    val contrasena: String = "",
    val errorCorreo: MensajeError? = null,
    val errorContrasena: MensajeError? = null,
    val errorGeneral: MensajeError? = null,
    val cargando: Boolean = false,
    val bloqueado: Boolean = false
)

sealed interface LoginEvento {
    data class MostrarSnackbar(@StringRes val mensaje: Int) : LoginEvento

    data object Autenticado : LoginEvento
}

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val authRepositorio: AuthRepositorio,
    private val sessionManager: SessionManager
) : ViewModel() {
    private val _estado = MutableStateFlow(LoginUiState())
    val estado: StateFlow<LoginUiState> = _estado.asStateFlow()

    private val _eventos = Channel<LoginEvento>(Channel.BUFFERED)
    val eventos: Flow<LoginEvento> = _eventos.receiveAsFlow()

    fun onCorreoChange(correo: String) {
        _estado.value = _estado.value.copy(correo = correo, errorCorreo = null)
    }

    fun onContrasenaChange(contrasena: String) {
        _estado.value = _estado.value.copy(contrasena = contrasena, errorContrasena = null)
    }

    fun iniciarSesion() {
        val actual = _estado.value
        if (actual.cargando || actual.bloqueado) return
        val errorCorreo = ValidacionAuth.validarCorreoLogin(actual.correo)
            ?.let(MensajeError::Recurso)
        val errorContrasena = ValidacionAuth.validarContrasenaLogin(actual.contrasena)
            ?.let(MensajeError::Recurso)
        if (errorCorreo != null || errorContrasena != null) {
            _estado.value = actual.copy(
                errorCorreo = errorCorreo,
                errorContrasena = errorContrasena,
                errorGeneral = null
            )
            return
        }
        _estado.value = actual.copy(
            cargando = true,
            errorCorreo = null,
            errorContrasena = null,
            errorGeneral = null
        )
        viewModelScope.launch {
            when (val resultado = authRepositorio.iniciarSesion(actual.correo, actual.contrasena)) {
                is ApiResult.Exito -> {
                    sessionManager.iniciar(resultado.datos.token)
                    _estado.value = _estado.value.copy(cargando = false)
                    _eventos.send(LoginEvento.Autenticado)
                }

                is ApiResult.Error -> {
                    _estado.value = _estado.value.copy(cargando = false)
                    manejarError(resultado.error)
                }
            }
        }
    }

    private fun manejarError(error: ApiError) {
        val mapeado = mapearError(error)
        when (mapeado.accion) {
            AccionError.CAMPOS -> aplicarCampos(error, mapeado)

            AccionError.BLOQUEAR_ENVIO -> {
                _estado.value = _estado.value.copy(
                    errorGeneral = mapeado.mensaje?.let(MensajeError::Recurso),
                    bloqueado = true
                )
                bloquearTemporalmente()
            }

            AccionError.SNACKBAR -> enviarSnackbar(mapeado.mensaje ?: R.string.error_generico)

            AccionError.ERROR_FORMULARIO, AccionError.REINTENTAR ->
                _estado.value = _estado.value.copy(
                    errorGeneral = mapeado.mensaje?.let(MensajeError::Recurso)
                )

            AccionError.IR_A_LOGIN, AccionError.IR_A_BIENVENIDA_HOGAR,
            AccionError.RECARGAR_PERFIL_E_IR_A_INVENTARIO, AccionError.IR_A_INVENTARIO,
            AccionError.RECARGAR_ARTICULO, AccionError.RECARGAR_ALERTAS,
            AccionError.RECARGAR_HOGAR, AccionError.ESTADO_INVENTARIO_VACIO,
            AccionError.VOLVER ->
                _estado.value = _estado.value.copy(
                    errorGeneral = MensajeError.Recurso(R.string.error_generico)
                )
        }
    }

    private fun aplicarCampos(error: ApiError, mapeado: ErrorMapeado) {
        if (mapeado.campo != null) {
            val mensaje = mapeado.mensaje?.let(MensajeError::Recurso)
            when (mapeado.campo) {
                "correo" -> _estado.value = _estado.value.copy(errorCorreo = mensaje)
                "contrasena" -> _estado.value = _estado.value.copy(errorContrasena = mensaje)
                else -> enviarSnackbar(R.string.error_generico)
            }
            return
        }
        var errorCorreo: MensajeError? = null
        var errorContrasena: MensajeError? = null
        var desconocido = false
        error.campos.forEach { (campo, texto) ->
            when (campo) {
                "correo" -> errorCorreo = MensajeError.Texto(texto)
                "contrasena" -> errorContrasena = MensajeError.Texto(texto)
                else -> desconocido = true
            }
        }
        _estado.value = _estado.value.copy(
            errorCorreo = errorCorreo,
            errorContrasena = errorContrasena
        )
        if (desconocido || error.campos.isEmpty()) {
            enviarSnackbar(R.string.error_generico)
        }
    }

    private fun bloquearTemporalmente() {
        viewModelScope.launch {
            delay(BLOQUEO_MS)
            _estado.value = _estado.value.copy(bloqueado = false)
        }
    }

    private fun enviarSnackbar(@StringRes mensaje: Int) {
        viewModelScope.launch { _eventos.send(LoginEvento.MostrarSnackbar(mensaje)) }
    }

    companion object {
        const val BLOQUEO_MS = 30_000L
    }
}
