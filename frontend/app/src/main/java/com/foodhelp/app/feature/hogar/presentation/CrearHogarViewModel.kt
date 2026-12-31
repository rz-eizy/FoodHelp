package com.foodhelp.app.feature.hogar.presentation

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
import com.foodhelp.app.feature.cuenta.data.PerfilRepositorio
import com.foodhelp.app.feature.hogar.data.HogarRepositorio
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

data class CrearHogarUiState(
    val nombre: String = "",
    val errorNombre: MensajeError? = null,
    val errorGeneral: MensajeError? = null,
    val cargando: Boolean = false,
    val bloqueado: Boolean = false
)

sealed interface CrearHogarEvento {
    data class MostrarSnackbar(@StringRes val mensaje: Int) : CrearHogarEvento

    data class IrACodigoCreado(val codigoHogar: String) : CrearHogarEvento

    data object IrAInventario : CrearHogarEvento

    data object IrALogin : CrearHogarEvento
}

@HiltViewModel
class CrearHogarViewModel @Inject constructor(
    private val hogarRepositorio: HogarRepositorio,
    private val perfilRepositorio: PerfilRepositorio,
    private val sessionManager: SessionManager
) : ViewModel() {
    private val _estado = MutableStateFlow(CrearHogarUiState())
    val estado: StateFlow<CrearHogarUiState> = _estado.asStateFlow()

    private val _eventos = Channel<CrearHogarEvento>(Channel.BUFFERED)
    val eventos: Flow<CrearHogarEvento> = _eventos.receiveAsFlow()

    fun onNombreChange(nombre: String) {
        _estado.value = _estado.value.copy(nombre = nombre, errorNombre = null)
    }

    fun crear() {
        val actual = _estado.value
        if (actual.cargando || actual.bloqueado) return
        val errorLocal = when {
            actual.nombre.isBlank() -> R.string.hogar_error_nombre_obligatorio
            actual.nombre.length > NOMBRE_MAX -> R.string.hogar_error_nombre_max
            else -> null
        }
        if (errorLocal != null) {
            _estado.value = actual.copy(
                errorNombre = MensajeError.Recurso(errorLocal),
                errorGeneral = null
            )
            return
        }
        _estado.value = actual.copy(
            cargando = true,
            errorNombre = null,
            errorGeneral = null
        )
        viewModelScope.launch {
            when (val resultado = hogarRepositorio.crearHogar(actual.nombre.trim())) {
                is ApiResult.Exito -> {
                    _estado.value = _estado.value.copy(cargando = false)
                    _eventos.send(CrearHogarEvento.IrACodigoCreado(resultado.datos.codigoHogar))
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

            AccionError.IR_A_LOGIN -> {
                sessionManager.cerrar()
                viewModelScope.launch { _eventos.send(CrearHogarEvento.IrALogin) }
            }

            AccionError.RECARGAR_PERFIL_E_IR_A_INVENTARIO -> recargarPerfilYIrAInventario()

            AccionError.ERROR_FORMULARIO, AccionError.REINTENTAR,
            AccionError.IR_A_BIENVENIDA_HOGAR, AccionError.IR_A_INVENTARIO,
            AccionError.RECARGAR_ARTICULO, AccionError.RECARGAR_ALERTAS,
            AccionError.RECARGAR_HOGAR, AccionError.ESTADO_INVENTARIO_VACIO,
            AccionError.VOLVER ->
                _estado.value = _estado.value.copy(
                    errorGeneral = mapeado.mensaje?.let(MensajeError::Recurso)
                        ?: MensajeError.Recurso(R.string.error_generico)
                )
        }
    }

    private fun aplicarCampos(error: ApiError, mapeado: ErrorMapeado) {
        if (mapeado.campo != null) {
            if (mapeado.campo == "nombre") {
                _estado.value = _estado.value.copy(
                    errorNombre = mapeado.mensaje?.let(MensajeError::Recurso)
                )
            } else {
                enviarSnackbar(R.string.error_generico)
            }
            return
        }
        var errorNombre: MensajeError? = null
        var desconocido = false
        error.campos.forEach { (campo, texto) ->
            if (campo == "nombre") {
                errorNombre = MensajeError.Texto(texto)
            } else {
                desconocido = true
            }
        }
        _estado.value = _estado.value.copy(errorNombre = errorNombre)
        if (desconocido || error.campos.isEmpty()) {
            enviarSnackbar(R.string.error_generico)
        }
    }

    private fun recargarPerfilYIrAInventario() {
        viewModelScope.launch {
            when (val resultado = perfilRepositorio.obtenerPerfil()) {
                is ApiResult.Exito -> {
                    _estado.value = _estado.value.copy(cargando = false)
                    _eventos.send(CrearHogarEvento.IrAInventario)
                }

                is ApiResult.Error -> {
                    _estado.value = _estado.value.copy(cargando = false)
                    manejarError(resultado.error)
                }
            }
        }
    }

    private fun bloquearTemporalmente() {
        viewModelScope.launch {
            delay(BLOQUEO_MS)
            _estado.value = _estado.value.copy(bloqueado = false)
        }
    }

    private fun enviarSnackbar(@StringRes mensaje: Int) {
        viewModelScope.launch { _eventos.send(CrearHogarEvento.MostrarSnackbar(mensaje)) }
    }

    companion object {
        const val BLOQUEO_MS = 30_000L
        const val NOMBRE_MAX = 100
    }
}
