package com.foodhelp.app.feature.apertura.presentation

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.foodhelp.app.R
import com.foodhelp.app.core.network.ApiResult
import com.foodhelp.app.core.session.SessionManager
import com.foodhelp.app.core.ui.error.AccionError
import com.foodhelp.app.core.ui.error.mapearError
import com.foodhelp.app.feature.cuenta.data.PerfilRepositorio
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

sealed interface AperturaUiState {
    data object Cargando : AperturaUiState

    data class Error(@StringRes val mensaje: Int) : AperturaUiState
}

sealed interface AperturaEvento {
    data class IrALogin(val sesionExpirada: Boolean) : AperturaEvento

    data object IrABienvenidaHogar : AperturaEvento

    data object IrAInventario : AperturaEvento
}

@HiltViewModel
class AperturaViewModel @Inject constructor(
    private val sessionManager: SessionManager,
    private val perfilRepositorio: PerfilRepositorio
) : ViewModel() {
    private val _estado = MutableStateFlow<AperturaUiState>(AperturaUiState.Cargando)
    val estado: StateFlow<AperturaUiState> = _estado.asStateFlow()

    private val _eventos = Channel<AperturaEvento>(Channel.BUFFERED)
    val eventos: Flow<AperturaEvento> = _eventos.receiveAsFlow()

    private var cargandoPerfil = false

    init {
        viewModelScope.launch {
            when (sessionManager.estado.first { it != SessionManager.Estado.Cargando }) {
                SessionManager.Estado.SinSesion ->
                    _eventos.send(AperturaEvento.IrALogin(sesionExpirada = false))

                SessionManager.Estado.ConSesion -> cargarPerfil()

                SessionManager.Estado.Cargando -> Unit
            }
        }
    }

    fun reintentar() {
        if (cargandoPerfil) return
        viewModelScope.launch {
            when (sessionManager.estado.value) {
                SessionManager.Estado.ConSesion -> cargarPerfil()

                SessionManager.Estado.SinSesion ->
                    _eventos.send(AperturaEvento.IrALogin(sesionExpirada = false))

                SessionManager.Estado.Cargando -> Unit
            }
        }
    }

    private suspend fun cargarPerfil() {
        cargandoPerfil = true
        _estado.value = AperturaUiState.Cargando
        try {
            when (val resultado = perfilRepositorio.obtenerPerfil()) {
                is ApiResult.Exito -> {
                    if (resultado.datos.hogar == null) {
                        _eventos.send(AperturaEvento.IrABienvenidaHogar)
                    } else {
                        _eventos.send(AperturaEvento.IrAInventario)
                    }
                }

                is ApiResult.Error -> {
                    val error = mapearError(resultado.error)
                    when (error.accion) {
                        AccionError.IR_A_LOGIN -> {
                            sessionManager.cerrar()
                            _eventos.send(AperturaEvento.IrALogin(sesionExpirada = true))
                        }

                        AccionError.IR_A_BIENVENIDA_HOGAR ->
                            _eventos.send(AperturaEvento.IrABienvenidaHogar)

                        else -> _estado.value = AperturaUiState.Error(
                            error.mensaje ?: R.string.error_generico
                        )
                    }
                }
            }
        } finally {
            cargandoPerfil = false
        }
    }
}
