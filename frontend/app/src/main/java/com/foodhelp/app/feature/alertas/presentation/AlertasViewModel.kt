package com.foodhelp.app.feature.alertas.presentation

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
import com.foodhelp.app.feature.alertas.data.AlertasRepositorio
import com.foodhelp.app.feature.alertas.data.TAMANO_PAGINA_ALERTAS
import com.foodhelp.app.feature.alertas.domain.Alerta
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

enum class FiltroAlertas(val parametroLeida: Boolean?) {
    TODAS(null),
    NO_LEIDAS(false),
    LEIDAS(true)
}

data class AlertasUiState(
    val cargandoInicial: Boolean = true,
    val alertas: List<Alerta> = emptyList(),
    val filtro: FiltroAlertas = FiltroAlertas.TODAS,
    val noLeidas: Int = 0,
    val hayMas: Boolean = false,
    val cargandoMas: Boolean = false,
    val errorCarga: MensajeError? = null,
    val marcandoLeidas: Set<String> = emptySet(),
    val marcandoTodas: Boolean = false
)

sealed interface AlertasEvento {
    data class MostrarSnackbar(@StringRes val mensaje: Int) : AlertasEvento

    data class IrADetalle(val articuloId: String) : AlertasEvento

    data object IrALogin : AlertasEvento

    data object IrABienvenidaHogar : AlertasEvento
}

@HiltViewModel
class AlertasViewModel @Inject constructor(
    private val repositorio: AlertasRepositorio,
    private val sessionManager: SessionManager
) : ViewModel() {
    private val _estado = MutableStateFlow(AlertasUiState())
    val estado: StateFlow<AlertasUiState> = _estado.asStateFlow()

    private val _eventos = Channel<AlertasEvento>(Channel.BUFFERED)
    val eventos: Flow<AlertasEvento> = _eventos.receiveAsFlow()

    private var cargaEnCurso = false
    private var yaCargado = false
    private var paginaActual = 0
    private var generacion = 0

    init {
        viewModelScope.launch {
            repositorio.noLeidas.collect { noLeidas ->
                _estado.value = _estado.value.copy(noLeidas = noLeidas)
            }
        }
    }

    fun alVolver() {
        if (cargaEnCurso) return
        cargar(mostrarEsqueleto = !yaCargado)
    }

    fun reintentar() {
        if (cargaEnCurso) return
        cargar(mostrarEsqueleto = _estado.value.alertas.isEmpty())
    }

    fun seleccionarFiltro(filtro: FiltroAlertas) {
        if (filtro == _estado.value.filtro) return
        paginaActual = 0
        _estado.value = _estado.value.copy(
            filtro = filtro,
            alertas = emptyList(),
            hayMas = false,
            cargandoMas = false,
            cargandoInicial = true,
            errorCarga = null
        )
        cargar(mostrarEsqueleto = true)
    }

    fun cargarMas() {
        val actual = _estado.value
        if (!actual.hayMas || actual.cargandoMas || cargaEnCurso) return
        val filtro = actual.filtro
        val gen = generacion
        val siguientePagina = paginaActual + 1
        _estado.value = actual.copy(cargandoMas = true)
        viewModelScope.launch {
            val resultado = repositorio.obtenerAlertas(
                leida = filtro.parametroLeida,
                pagina = siguientePagina
            )
            if (gen != generacion) return@launch
            when (resultado) {
                is ApiResult.Exito -> {
                    paginaActual = siguientePagina
                    _estado.value = _estado.value.copy(
                        alertas = _estado.value.alertas + resultado.datos,
                        hayMas = resultado.datos.size == TAMANO_PAGINA_ALERTAS,
                        cargandoMas = false
                    )
                }

                is ApiResult.Error -> {
                    _estado.value = _estado.value.copy(cargandoMas = false)
                    manejarErrorCarga(resultado.error)
                }
            }
        }
    }

    fun onAlertaClick(alerta: Alerta) {
        enviarEvento(AlertasEvento.IrADetalle(alerta.articuloId))
    }

    fun marcarLeida(alerta: Alerta) {
        val actual = _estado.value
        if (alerta.leida || alerta.id in actual.marcandoLeidas || actual.marcandoTodas) return
        _estado.value = actual.copy(
            marcandoLeidas = actual.marcandoLeidas + alerta.id
        )
        viewModelScope.launch {
            try {
                when (val resultado = repositorio.marcarLeida(alerta.id)) {
                    is ApiResult.Exito -> {
                        val actualizada = resultado.datos
                        val estadoActual = _estado.value
                        val nuevas = when (estadoActual.filtro) {
                            FiltroAlertas.NO_LEIDAS ->
                                estadoActual.alertas.filterNot { it.id == alerta.id }

                            FiltroAlertas.TODAS, FiltroAlertas.LEIDAS ->
                                estadoActual.alertas.map {
                                    if (it.id == alerta.id) actualizada else it
                                }
                        }
                        _estado.value = estadoActual.copy(alertas = nuevas)
                    }

                    is ApiResult.Error -> manejarErrorAccion(resultado.error)
                }
            } finally {
                _estado.value = _estado.value.copy(
                    marcandoLeidas = _estado.value.marcandoLeidas - alerta.id
                )
            }
        }
    }

    fun marcarTodas() {
        val actual = _estado.value
        if (actual.marcandoTodas || actual.marcandoLeidas.isNotEmpty()) return
        _estado.value = actual.copy(marcandoTodas = true)
        viewModelScope.launch {
            try {
                when (val resultado = repositorio.marcarTodasLeidas()) {
                    is ApiResult.Exito -> {
                        val estadoActual = _estado.value
                        val nuevas = when (estadoActual.filtro) {
                            FiltroAlertas.NO_LEIDAS -> emptyList()

                            FiltroAlertas.TODAS ->
                                estadoActual.alertas.map { it.copy(leida = true) }

                            FiltroAlertas.LEIDAS -> estadoActual.alertas
                        }
                        _estado.value = estadoActual.copy(
                            alertas = nuevas,
                            hayMas = if (estadoActual.filtro == FiltroAlertas.NO_LEIDAS) {
                                false
                            } else {
                                estadoActual.hayMas
                            },
                            errorCarga = null
                        )
                    }

                    is ApiResult.Error -> manejarErrorAccion(resultado.error)
                }
            } finally {
                _estado.value = _estado.value.copy(marcandoTodas = false)
            }
        }
    }

    private fun cargar(mostrarEsqueleto: Boolean) {
        val filtro = _estado.value.filtro
        val gen = ++generacion
        cargaEnCurso = true
        _estado.value = if (mostrarEsqueleto) {
            _estado.value.copy(cargandoInicial = true, errorCarga = null)
        } else {
            _estado.value.copy(errorCarga = null)
        }
        viewModelScope.launch {
            try {
                val resultado = repositorio.obtenerAlertas(
                    leida = filtro.parametroLeida,
                    pagina = 0
                )
                if (gen != generacion) return@launch
                when (resultado) {
                    is ApiResult.Exito -> {
                        yaCargado = true
                        paginaActual = 0
                        _estado.value = _estado.value.copy(
                            alertas = resultado.datos,
                            hayMas = resultado.datos.size == TAMANO_PAGINA_ALERTAS,
                            cargandoInicial = false,
                            cargandoMas = false,
                            errorCarga = null
                        )
                    }

                    is ApiResult.Error -> {
                        _estado.value = _estado.value.copy(cargandoInicial = false)
                        manejarErrorCarga(resultado.error)
                    }
                }
            } finally {
                if (gen == generacion) cargaEnCurso = false
            }
        }
    }

    private fun manejarErrorCarga(error: ApiError) {
        val mapeado = mapearError(error)
        when (mapeado.accion) {
            AccionError.IR_A_LOGIN -> {
                sessionManager.cerrar()
                enviarEvento(AlertasEvento.IrALogin)
            }

            AccionError.IR_A_BIENVENIDA_HOGAR ->
                enviarEvento(AlertasEvento.IrABienvenidaHogar)

            AccionError.RECARGAR_ALERTAS -> {
                enviarSnackbar(mapeado.mensaje ?: R.string.error_generico)
                recargarEnSegundoPlano()
            }

            else -> {
                val mensaje = mapeado.mensaje ?: R.string.error_generico
                if (_estado.value.alertas.isNotEmpty()) {
                    enviarSnackbar(mensaje)
                } else {
                    _estado.value = _estado.value.copy(
                        errorCarga = MensajeError.Recurso(mensaje)
                    )
                }
            }
        }
    }

    private fun manejarErrorAccion(error: ApiError) {
        val mapeado = mapearError(error)
        when (mapeado.accion) {
            AccionError.IR_A_LOGIN -> {
                sessionManager.cerrar()
                enviarEvento(AlertasEvento.IrALogin)
            }

            AccionError.IR_A_BIENVENIDA_HOGAR ->
                enviarEvento(AlertasEvento.IrABienvenidaHogar)

            AccionError.RECARGAR_ALERTAS -> {
                enviarSnackbar(mapeado.mensaje ?: R.string.error_generico)
                recargarEnSegundoPlano()
            }

            else -> enviarSnackbar(mapeado.mensaje ?: R.string.error_generico)
        }
    }

    private fun recargarEnSegundoPlano() {
        if (cargaEnCurso) return
        cargar(mostrarEsqueleto = _estado.value.alertas.isEmpty())
    }

    private fun enviarSnackbar(@StringRes mensaje: Int) {
        enviarEvento(AlertasEvento.MostrarSnackbar(mensaje))
    }

    private fun enviarEvento(evento: AlertasEvento) {
        viewModelScope.launch { _eventos.send(evento) }
    }
}
