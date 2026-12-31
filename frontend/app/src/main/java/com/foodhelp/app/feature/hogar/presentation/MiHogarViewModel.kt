package com.foodhelp.app.feature.hogar.presentation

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
import com.foodhelp.app.feature.cuenta.data.PerfilRepositorio
import com.foodhelp.app.feature.hogar.data.HogarRepositorio
import com.foodhelp.app.feature.hogar.data.LimpiadorDatosHogar
import com.foodhelp.app.feature.hogar.domain.Hogar
import com.foodhelp.app.feature.hogar.domain.MiembroHogar
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

enum class TipoSalidaHogar {
    INTEGRANTE,
    PROPIETARIO,
    ULTIMO
}

data class MiHogarUiState(
    val cargandoInicial: Boolean = true,
    val hogar: Hogar? = null,
    val errorCarga: MensajeError? = null,
    val expulsandoId: String? = null,
    val dialogoSalida: TipoSalidaHogar? = null,
    val saliendo: Boolean = false
)

sealed interface MiHogarEvento {
    data class MostrarSnackbar(@StringRes val mensaje: Int) : MiHogarEvento

    data object IrALogin : MiHogarEvento

    data object IrABienvenidaHogar : MiHogarEvento
}

@HiltViewModel
class MiHogarViewModel @Inject constructor(
    private val perfilRepositorio: PerfilRepositorio,
    private val hogarRepositorio: HogarRepositorio,
    private val limpiadorDatosHogar: LimpiadorDatosHogar,
    private val sessionManager: SessionManager
) : ViewModel() {
    private val _estado = MutableStateFlow(MiHogarUiState())
    val estado: StateFlow<MiHogarUiState> = _estado.asStateFlow()

    private val _eventos = Channel<MiHogarEvento>(Channel.BUFFERED)
    val eventos: Flow<MiHogarEvento> = _eventos.receiveAsFlow()

    private var cargaEnCurso = false
    private var yaCargado = false

    fun alVolver() {
        if (cargaEnCurso) return
        cargar()
    }

    fun reintentar() {
        if (cargaEnCurso) return
        cargar()
    }

    fun expulsar(miembro: MiembroHogar) {
        val actual = _estado.value
        val hogar = actual.hogar ?: return
        if (!hogar.esPropietario || miembro.esPropietario) return
        if (actual.expulsandoId != null) return
        _estado.value = actual.copy(expulsandoId = miembro.id)
        viewModelScope.launch {
            try {
                when (val resultado = hogarRepositorio.expulsarMiembro(miembro.id)) {
                    is ApiResult.Exito -> {
                        val hogarActual = _estado.value.hogar
                        if (hogarActual != null) {
                            _estado.value = _estado.value.copy(
                                hogar = hogarActual.copy(
                                    usuarios = hogarActual.usuarios.filterNot {
                                        it.id == miembro.id
                                    }
                                )
                            )
                        }
                    }

                    is ApiResult.Error -> manejarErrorAccion(resultado.error)
                }
            } finally {
                _estado.value = _estado.value.copy(expulsandoId = null)
            }
        }
    }

    fun pedirSalir() {
        val actual = _estado.value
        val hogar = actual.hogar ?: return
        if (actual.saliendo) return
        val tipo = when {
            hogar.usuarios.size <= 1 -> TipoSalidaHogar.ULTIMO
            hogar.esPropietario -> TipoSalidaHogar.PROPIETARIO
            else -> TipoSalidaHogar.INTEGRANTE
        }
        _estado.value = actual.copy(dialogoSalida = tipo)
    }

    fun cerrarDialogoSalida() {
        val actual = _estado.value
        if (actual.saliendo) return
        _estado.value = actual.copy(dialogoSalida = null)
    }

    fun confirmarSalir() {
        val actual = _estado.value
        if (actual.saliendo || actual.hogar == null) return
        _estado.value = actual.copy(saliendo = true, dialogoSalida = null)
        viewModelScope.launch {
            try {
                when (val resultado = hogarRepositorio.salirDelHogar()) {
                    is ApiResult.Exito -> irABienvenidaHogar()
                    is ApiResult.Error -> manejarErrorAccion(resultado.error)
                }
            } finally {
                _estado.value = _estado.value.copy(saliendo = false)
            }
        }
    }

    private fun cargar() {
        cargaEnCurso = true
        val mostrarEsqueleto = !yaCargado
        _estado.value = _estado.value.copy(
            cargandoInicial = mostrarEsqueleto,
            errorCarga = null
        )
        viewModelScope.launch {
            try {
                when (val perfil = perfilRepositorio.obtenerPerfil()) {
                    is ApiResult.Exito -> {
                        val hogarResumen = perfil.datos.hogar
                        if (hogarResumen == null) {
                            irABienvenidaHogar()
                            return@launch
                        }
                        when (
                            val resultado = hogarRepositorio.obtenerHogar(
                                hogarResumen.codigoHogar
                            )
                        ) {
                            is ApiResult.Exito -> {
                                yaCargado = true
                                _estado.value = _estado.value.copy(
                                    hogar = resultado.datos,
                                    cargandoInicial = false,
                                    errorCarga = null
                                )
                            }

                            is ApiResult.Error -> {
                                _estado.value = _estado.value.copy(cargandoInicial = false)
                                manejarErrorCarga(resultado.error)
                            }
                        }
                    }

                    is ApiResult.Error -> {
                        _estado.value = _estado.value.copy(cargandoInicial = false)
                        manejarErrorCarga(perfil.error)
                    }
                }
            } finally {
                cargaEnCurso = false
            }
        }
    }

    private fun manejarErrorAccion(error: ApiError) {
        if (error.codigo == CodigoError.HOGAR_NO_ENCONTRADO) {
            irABienvenidaHogar()
            return
        }
        val mapeado = mapearError(error)
        when (mapeado.accion) {
            AccionError.IR_A_LOGIN -> {
                sessionManager.cerrar()
                enviarEvento(MiHogarEvento.IrALogin)
            }

            AccionError.IR_A_BIENVENIDA_HOGAR -> irABienvenidaHogar()

            AccionError.RECARGAR_HOGAR -> {
                enviarSnackbar(mapeado.mensaje ?: R.string.error_generico)
                recargarEnSegundoPlano()
            }

            else -> enviarSnackbar(mapeado.mensaje ?: R.string.error_generico)
        }
    }

    private fun recargarEnSegundoPlano() {
        if (cargaEnCurso) return
        cargar()
    }

    private fun manejarErrorCarga(error: ApiError) {
        if (error.codigo == CodigoError.HOGAR_NO_ENCONTRADO) {
            irABienvenidaHogar()
            return
        }
        val mapeado = mapearError(error)
        when (mapeado.accion) {
            AccionError.IR_A_LOGIN -> {
                sessionManager.cerrar()
                enviarEvento(MiHogarEvento.IrALogin)
            }

            AccionError.IR_A_BIENVENIDA_HOGAR -> irABienvenidaHogar()

            else -> {
                val mensaje = mapeado.mensaje ?: R.string.error_generico
                if (_estado.value.hogar != null) {
                    enviarSnackbar(mensaje)
                } else {
                    _estado.value = _estado.value.copy(
                        errorCarga = MensajeError.Recurso(mensaje)
                    )
                }
            }
        }
    }

    private fun irABienvenidaHogar() {
        limpiadorDatosHogar.limpiar()
        enviarEvento(MiHogarEvento.IrABienvenidaHogar)
    }

    private fun enviarSnackbar(@StringRes mensaje: Int) {
        enviarEvento(MiHogarEvento.MostrarSnackbar(mensaje))
    }

    private fun enviarEvento(evento: MiHogarEvento) {
        viewModelScope.launch { _eventos.send(evento) }
    }
}
