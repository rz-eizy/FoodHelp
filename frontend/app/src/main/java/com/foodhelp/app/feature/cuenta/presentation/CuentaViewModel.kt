package com.foodhelp.app.feature.cuenta.presentation

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.foodhelp.app.R
import com.foodhelp.app.core.network.ApiError
import com.foodhelp.app.core.network.ApiResult
import com.foodhelp.app.core.network.CodigoError
import com.foodhelp.app.core.session.SessionManager
import com.foodhelp.app.core.ui.error.AccionError
import com.foodhelp.app.core.ui.error.MensajeError
import com.foodhelp.app.core.ui.error.mapearError
import com.foodhelp.app.feature.cuenta.data.CuentaRepositorio
import com.foodhelp.app.feature.cuenta.data.PerfilRepositorio
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

data class CuentaUiState(
    val cargandoPerfil: Boolean = true,
    val nombre: String = "",
    val correo: String = "",
    val errorPerfil: MensajeError? = null,
    val dialogoCerrarSesion: Boolean = false,
    val cerrando: Boolean = false,
    val errorCerrarSesion: MensajeError? = null,
    val salirSoloDisponible: Boolean = false
)

sealed interface CuentaEvento {
    data class MostrarSnackbar(@StringRes val mensaje: Int) : CuentaEvento

    data object IrALogin : CuentaEvento
}

@HiltViewModel
class CuentaViewModel @Inject constructor(
    private val perfilRepositorio: PerfilRepositorio,
    private val cuentaRepositorio: CuentaRepositorio,
    private val sessionManager: SessionManager
) : ViewModel() {
    private val _estado = MutableStateFlow(CuentaUiState())
    val estado: StateFlow<CuentaUiState> = _estado.asStateFlow()

    private val _eventos = Channel<CuentaEvento>(Channel.BUFFERED)
    val eventos: Flow<CuentaEvento> = _eventos.receiveAsFlow()

    private var solicitandoPerfil = false

    init {
        cargarPerfil()
    }

    fun reintentarCargaPerfil() {
        cargarPerfil()
    }

    fun onCerrarSesionClick() {
        if (_estado.value.cerrando) return
        _estado.value = _estado.value.copy(
            dialogoCerrarSesion = true,
            errorCerrarSesion = null,
            salirSoloDisponible = false
        )
    }

    fun confirmarCerrarSesion() {
        val actual = _estado.value
        if (actual.cerrando) return
        _estado.value = actual.copy(
            cerrando = true,
            errorCerrarSesion = null,
            salirSoloDisponible = false
        )
        viewModelScope.launch {
            when (val resultado = cuentaRepositorio.cerrarSesion()) {
                is ApiResult.Exito -> finalizarSesion()

                is ApiResult.Error -> manejarErrorCerrarSesion(resultado.error)
            }
        }
    }

    fun salirSoloEsteDispositivo() {
        finalizarSesion()
    }

    fun cancelarCerrarSesion() {
        if (_estado.value.cerrando) return
        _estado.value = _estado.value.copy(
            dialogoCerrarSesion = false,
            errorCerrarSesion = null,
            salirSoloDisponible = false
        )
    }

    private fun cargarPerfil() {
        if (solicitandoPerfil) return
        solicitandoPerfil = true
        _estado.value = _estado.value.copy(cargandoPerfil = true, errorPerfil = null)
        viewModelScope.launch {
            try {
                when (val resultado = perfilRepositorio.obtenerPerfil()) {
                    is ApiResult.Exito -> {
                        _estado.value = _estado.value.copy(
                            cargandoPerfil = false,
                            nombre = resultado.datos.nombre,
                            correo = resultado.datos.correo,
                            errorPerfil = null
                        )
                    }

                    is ApiResult.Error -> manejarErrorPerfil(resultado.error)
                }
            } finally {
                solicitandoPerfil = false
            }
        }
    }

    private fun manejarErrorPerfil(error: ApiError) {
        val mapeado = mapearError(error)
        if (mapeado.accion == AccionError.IR_A_LOGIN) {
            sessionManager.cerrar()
            _estado.value = _estado.value.copy(cargandoPerfil = false)
            viewModelScope.launch { _eventos.send(CuentaEvento.IrALogin) }
            return
        }
        _estado.value = _estado.value.copy(
            cargandoPerfil = false,
            errorPerfil = MensajeError.Recurso(mapeado.mensaje ?: R.string.error_generico)
        )
    }

    private fun manejarErrorCerrarSesion(error: ApiError) {
        val mapeado = mapearError(error)
        when (mapeado.accion) {
            AccionError.IR_A_LOGIN -> {
                sessionManager.cerrar()
                _estado.value = _estado.value.copy(cerrando = false)
                viewModelScope.launch { _eventos.send(CuentaEvento.IrALogin) }
            }

            AccionError.IR_A_BIENVENIDA_HOGAR -> {
                _estado.value = _estado.value.copy(
                    cerrando = false,
                    errorCerrarSesion = MensajeError.Recurso(R.string.error_generico)
                )
            }

            else -> {
                val sinRed = error.codigo == CodigoError.SIN_CONEXION ||
                    error.codigo == CodigoError.TIEMPO_AGOTADO
                _estado.value = _estado.value.copy(
                    cerrando = false,
                    errorCerrarSesion = mapeado.mensaje?.let(MensajeError::Recurso)
                        ?: MensajeError.Recurso(R.string.error_generico),
                    salirSoloDisponible = sinRed
                )
            }
        }
    }

    private fun finalizarSesion() {
        sessionManager.cerrar()
        _estado.value = _estado.value.copy(
            cerrando = false,
            dialogoCerrarSesion = false,
            errorCerrarSesion = null,
            salirSoloDisponible = false
        )
        viewModelScope.launch { _eventos.send(CuentaEvento.IrALogin) }
    }
}
