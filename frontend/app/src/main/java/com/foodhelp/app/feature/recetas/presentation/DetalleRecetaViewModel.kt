package com.foodhelp.app.feature.recetas.presentation

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.foodhelp.app.R
import com.foodhelp.app.core.network.ApiError
import com.foodhelp.app.core.network.ApiResult
import com.foodhelp.app.core.session.SessionManager
import com.foodhelp.app.core.ui.error.AccionError
import com.foodhelp.app.core.ui.error.MensajeError
import com.foodhelp.app.core.ui.error.mapearError
import com.foodhelp.app.feature.recetas.data.RecetasRepositorio
import com.foodhelp.app.feature.recetas.domain.RecetaDetalle
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

data class DetalleRecetaUiState(
    val cargando: Boolean = true,
    val receta: RecetaDetalle? = null,
    val errorCarga: MensajeError? = null
)

sealed interface DetalleRecetaEvento {
    data class MostrarSnackbar(@StringRes val mensaje: Int) : DetalleRecetaEvento

    data object IrALogin : DetalleRecetaEvento

    data object IrABienvenidaHogar : DetalleRecetaEvento

    data object Volver : DetalleRecetaEvento
}

@HiltViewModel
class DetalleRecetaViewModel @Inject constructor(
    private val repositorio: RecetasRepositorio,
    private val sessionManager: SessionManager
) : ViewModel() {
    private val _estado = MutableStateFlow(DetalleRecetaUiState())
    val estado: StateFlow<DetalleRecetaUiState> = _estado.asStateFlow()

    private val _eventos = Channel<DetalleRecetaEvento>(Channel.BUFFERED)
    val eventos: Flow<DetalleRecetaEvento> = _eventos.receiveAsFlow()

    private var recetaId: Int? = null
    private var cargaEnCurso = false

    fun alEntrar(recetaId: Int) {
        this.recetaId = recetaId
        if (cargaEnCurso) return
        cargar()
    }

    fun reintentar() {
        if (cargaEnCurso) return
        cargar()
    }

    private fun cargar() {
        val id = recetaId ?: return
        cargaEnCurso = true
        _estado.value = _estado.value.copy(
            cargando = _estado.value.receta == null,
            errorCarga = null
        )
        viewModelScope.launch {
            try {
                when (val resultado = repositorio.obtenerReceta(id)) {
                    is ApiResult.Exito -> {
                        _estado.value = _estado.value.copy(
                            receta = resultado.datos,
                            cargando = false,
                            errorCarga = null
                        )
                    }

                    is ApiResult.Error -> {
                        _estado.value = _estado.value.copy(cargando = false)
                        manejarErrorCarga(resultado.error)
                    }
                }
            } finally {
                cargaEnCurso = false
            }
        }
    }

    private fun manejarErrorCarga(error: ApiError) {
        val mapeado = mapearError(error)
        when (mapeado.accion) {
            AccionError.IR_A_LOGIN -> {
                sessionManager.cerrar()
                enviarEvento(DetalleRecetaEvento.IrALogin)
            }

            AccionError.IR_A_BIENVENIDA_HOGAR ->
                enviarEvento(DetalleRecetaEvento.IrABienvenidaHogar)

            AccionError.VOLVER -> {
                enviarSnackbar(mapeado.mensaje ?: R.string.error_receta_no_encontrada)
                enviarEvento(DetalleRecetaEvento.Volver)
            }

            else -> {
                val mensaje = mapeado.mensaje ?: R.string.error_generico
                if (_estado.value.receta != null) {
                    enviarSnackbar(mensaje)
                } else {
                    _estado.value = _estado.value.copy(
                        errorCarga = MensajeError.Recurso(mensaje)
                    )
                }
            }
        }
    }

    private fun enviarSnackbar(@StringRes mensaje: Int) {
        enviarEvento(DetalleRecetaEvento.MostrarSnackbar(mensaje))
    }

    private fun enviarEvento(evento: DetalleRecetaEvento) {
        viewModelScope.launch { _eventos.send(evento) }
    }
}
