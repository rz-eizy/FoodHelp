package com.foodhelp.app.feature.inventario.presentation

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
import com.foodhelp.app.core.util.diasHasta
import com.foodhelp.app.feature.inventario.data.InventarioRepositorio
import com.foodhelp.app.feature.inventario.domain.Articulo
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

enum class FiltroInventario {
    TODOS,
    VENCIDOS,
    PROXIMOS,
    MAS_ADELANTE
}

enum class SeccionInventario {
    VENCIDOS,
    PROXIMOS,
    MAS_ADELANTE
}

data class ArticuloConDias(
    val articulo: Articulo,
    val dias: Int
)

data class SeccionInventarioContenido(
    val seccion: SeccionInventario,
    val articulos: List<ArticuloConDias>
)

const val DIAS_PROXIMOS = 10

data class InventarioUiState(
    val cargandoInicial: Boolean = true,
    val articulos: List<Articulo> = emptyList(),
    val hoy: LocalDate = LocalDate.of(2026, 1, 1),
    val filtro: FiltroInventario = FiltroInventario.TODOS,
    val errorCarga: MensajeError? = null,
    val restaurando: Set<String> = emptySet(),
    val dialogoUltimaUnidad: Articulo? = null
) {
    val articulosConDias: List<ArticuloConDias>
        get() = articulos.map { ArticuloConDias(it, diasHasta(it.fechaVencimiento, hoy)) }

    val conteoVencidos: Int
        get() = articulosConDias.count { it.dias < 0 }

    val conteoProximos: Int
        get() = articulosConDias.count { it.dias in 0..DIAS_PROXIMOS }

    val conteoMasAdelante: Int
        get() = articulosConDias.count { it.dias > DIAS_PROXIMOS }

    val seccionesTodos: List<SeccionInventarioContenido>
        get() {
            val conDias = articulosConDias
            return listOf(
                SeccionInventario.VENCIDOS to conDias.filter { it.dias < 0 },
                SeccionInventario.PROXIMOS to conDias.filter { it.dias in 0..DIAS_PROXIMOS },
                SeccionInventario.MAS_ADELANTE to conDias.filter { it.dias > DIAS_PROXIMOS }
            ).mapNotNull { (seccion, articulos) ->
                if (articulos.isEmpty()) null else SeccionInventarioContenido(seccion, articulos)
            }
        }

    val articulosFiltrados: List<ArticuloConDias>
        get() = when (filtro) {
            FiltroInventario.TODOS -> articulosConDias
            FiltroInventario.VENCIDOS -> articulosConDias.filter { it.dias < 0 }
            FiltroInventario.PROXIMOS -> articulosConDias.filter { it.dias in 0..DIAS_PROXIMOS }
            FiltroInventario.MAS_ADELANTE -> articulosConDias.filter { it.dias > DIAS_PROXIMOS }
        }
}

sealed interface InventarioEvento {
    data class MostrarSnackbar(@StringRes val mensaje: Int) : InventarioEvento

    data object IrALogin : InventarioEvento

    data object IrABienvenidaHogar : InventarioEvento
}

@HiltViewModel
class InventarioViewModel @Inject constructor(
    private val repositorio: InventarioRepositorio,
    private val sessionManager: SessionManager,
    private val clock: Clock
) : ViewModel() {
    private val _estado = MutableStateFlow(InventarioUiState())
    val estado: StateFlow<InventarioUiState> = _estado.asStateFlow()

    private val _eventos = Channel<InventarioEvento>(Channel.BUFFERED)
    val eventos: Flow<InventarioEvento> = _eventos.receiveAsFlow()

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

    fun seleccionarFiltro(filtro: FiltroInventario) {
        _estado.value = _estado.value.copy(filtro = filtro)
    }

    fun onRestar(articulo: Articulo) {
        if (articulo.id in _estado.value.restaurando) return
        if (articulo.cantidad <= 1) {
            _estado.value = _estado.value.copy(dialogoUltimaUnidad = articulo)
        } else {
            restar(articulo.id)
        }
    }

    fun confirmarRestarUltima() {
        val articulo = _estado.value.dialogoUltimaUnidad ?: return
        _estado.value = _estado.value.copy(dialogoUltimaUnidad = null)
        restar(articulo.id)
    }

    fun cancelarRestarUltima() {
        _estado.value = _estado.value.copy(dialogoUltimaUnidad = null)
    }

    private fun restar(articuloId: String) {
        if (articuloId in _estado.value.restaurando) return
        _estado.value = _estado.value.copy(
            restaurando = _estado.value.restaurando + articuloId
        )
        viewModelScope.launch {
            try {
                when (val resultado = repositorio.restarCantidad(articuloId)) {
                    is ApiResult.Exito -> {
                        val actualizado = resultado.datos
                        val actuales = _estado.value.articulos
                        val nuevos = if (actualizado.cantidad <= 0) {
                            actuales.filterNot { it.id == articuloId }
                        } else {
                            actuales.map { if (it.id == articuloId) actualizado else it }
                        }
                        _estado.value = _estado.value.copy(articulos = nuevos)
                    }

                    is ApiResult.Error -> manejarErrorRestar(resultado.error)
                }
            } finally {
                _estado.value = _estado.value.copy(
                    restaurando = _estado.value.restaurando - articuloId
                )
            }
        }
    }

    private fun manejarErrorRestar(error: ApiError) {
        val mapeado = mapearError(error)
        when (mapeado.accion) {
            AccionError.IR_A_LOGIN -> {
                sessionManager.cerrar()
                enviarEvento(InventarioEvento.IrALogin)
            }

            AccionError.IR_A_BIENVENIDA_HOGAR ->
                enviarEvento(InventarioEvento.IrABienvenidaHogar)

            AccionError.RECARGAR_ARTICULO, AccionError.IR_A_INVENTARIO -> {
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

    private fun cargar() {
        cargaEnCurso = true
        val hoy = LocalDate.now(clock)
        _estado.value = _estado.value.copy(
            hoy = hoy,
            cargandoInicial = !yaCargado,
            errorCarga = null
        )
        viewModelScope.launch {
            try {
                when (val resultado = repositorio.obtenerInventario()) {
                    is ApiResult.Exito -> {
                        yaCargado = true
                        _estado.value = _estado.value.copy(
                            articulos = resultado.datos,
                            cargandoInicial = false,
                            errorCarga = null
                        )
                    }

                    is ApiResult.Error -> {
                        _estado.value = _estado.value.copy(cargandoInicial = false)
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
                enviarEvento(InventarioEvento.IrALogin)
            }

            AccionError.IR_A_BIENVENIDA_HOGAR ->
                enviarEvento(InventarioEvento.IrABienvenidaHogar)

            else -> {
                val mensaje = mapeado.mensaje ?: R.string.error_generico
                if (yaCargado) {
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
        enviarEvento(InventarioEvento.MostrarSnackbar(mensaje))
    }

    private fun enviarEvento(evento: InventarioEvento) {
        viewModelScope.launch { _eventos.send(evento) }
    }
}
