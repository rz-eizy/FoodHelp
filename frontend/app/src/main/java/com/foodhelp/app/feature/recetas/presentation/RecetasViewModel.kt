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
import com.foodhelp.app.feature.inventario.data.InventarioRepositorio
import com.foodhelp.app.feature.recetas.data.RecetasRepositorio
import com.foodhelp.app.feature.recetas.domain.RecetaSugerida
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

data class RecetasUiState(
    val cargandoInicial: Boolean = true,
    val sugerencias: List<RecetaSugerida> = emptyList(),
    val inventarioVacio: Boolean = false,
    val refrescando: Boolean = false,
    val errorCarga: MensajeError? = null
)

sealed interface RecetasEvento {
    data class MostrarSnackbar(@StringRes val mensaje: Int) : RecetasEvento

    data class IrADetalle(val recetaId: Int) : RecetasEvento

    data object IrALogin : RecetasEvento

    data object IrABienvenidaHogar : RecetasEvento
}

@HiltViewModel
class RecetasViewModel @Inject constructor(
    private val repositorio: RecetasRepositorio,
    private val inventarioRepositorio: InventarioRepositorio,
    private val sessionManager: SessionManager
) : ViewModel() {
    private val _estado = MutableStateFlow(RecetasUiState())
    val estado: StateFlow<RecetasUiState> = _estado.asStateFlow()

    private val _eventos = Channel<RecetasEvento>(Channel.BUFFERED)
    val eventos: Flow<RecetasEvento> = _eventos.receiveAsFlow()

    private var cargaEnCurso = false
    private var yaCargado = false
    private var revisionCargada: Int? = null

    fun alVolver() {
        if (cargaEnCurso) return
        val revision = inventarioRepositorio.revision.value
        val cambioRevision = yaCargado && revision != revisionCargada
        if (!yaCargado || cambioRevision) {
            cargar(forzar = cambioRevision, refresco = false)
        }
    }

    fun refrescar() {
        if (cargaEnCurso) return
        cargar(forzar = true, refresco = yaCargado)
    }

    fun reintentar() {
        if (cargaEnCurso) return
        cargar(forzar = true, refresco = yaCargado)
    }

    fun onRecetaClick(receta: RecetaSugerida) {
        enviarEvento(RecetasEvento.IrADetalle(receta.id))
    }

    private fun cargar(forzar: Boolean, refresco: Boolean) {
        val revision = inventarioRepositorio.revision.value
        cargaEnCurso = true
        _estado.value = if (refresco) {
            _estado.value.copy(refrescando = true, errorCarga = null)
        } else {
            _estado.value.copy(
                cargandoInicial = !yaCargado,
                refrescando = false,
                errorCarga = null
            )
        }
        viewModelScope.launch {
            try {
                when (val resultado = repositorio.obtenerSugerencias(revision, forzar)) {
                    is ApiResult.Exito -> {
                        yaCargado = true
                        revisionCargada = revision
                        _estado.value = _estado.value.copy(
                            cargandoInicial = false,
                            refrescando = false,
                            inventarioVacio = false,
                            sugerencias = resultado.datos,
                            errorCarga = null
                        )
                    }

                    is ApiResult.Error -> {
                        _estado.value = _estado.value.copy(
                            cargandoInicial = false,
                            refrescando = false
                        )
                        manejarErrorCarga(resultado.error, revision)
                    }
                }
            } finally {
                cargaEnCurso = false
            }
        }
    }

    private fun manejarErrorCarga(error: ApiError, revision: Int) {
        val mapeado = mapearError(error)
        when (mapeado.accion) {
            AccionError.IR_A_LOGIN -> {
                sessionManager.cerrar()
                enviarEvento(RecetasEvento.IrALogin)
            }

            AccionError.IR_A_BIENVENIDA_HOGAR ->
                enviarEvento(RecetasEvento.IrABienvenidaHogar)

            AccionError.ESTADO_INVENTARIO_VACIO -> {
                yaCargado = true
                revisionCargada = revision
                _estado.value = _estado.value.copy(
                    inventarioVacio = true,
                    sugerencias = emptyList(),
                    errorCarga = null
                )
            }

            else -> {
                val mensaje = mapeado.mensaje ?: R.string.error_generico
                if (_estado.value.sugerencias.isNotEmpty()) {
                    enviarSnackbar(mensaje)
                } else {
                    _estado.value = _estado.value.copy(
                        inventarioVacio = false,
                        errorCarga = MensajeError.Recurso(mensaje)
                    )
                }
            }
        }
    }

    private fun enviarSnackbar(@StringRes mensaje: Int) {
        enviarEvento(RecetasEvento.MostrarSnackbar(mensaje))
    }

    private fun enviarEvento(evento: RecetasEvento) {
        viewModelScope.launch { _eventos.send(evento) }
    }
}
