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

private const val MAXIMO_DIGITOS_CANTIDAD = 9

data class DetalleProductoUiState(
    val cargando: Boolean = true,
    val articulo: Articulo? = null,
    val hoy: LocalDate = LocalDate.of(2026, 1, 1),
    val cantidadARestar: String = "1",
    val errorCantidad: MensajeError? = null,
    val errorCarga: MensajeError? = null,
    val restarEnCurso: Boolean = false,
    val dialogoRestarTodo: Boolean = false,
    val dialogoEliminar: Boolean = false,
    val eliminando: Boolean = false
) {
    val dias: Int?
        get() = articulo?.let { diasHasta(it.fechaVencimiento, hoy) }

    val cantidadRestar: Int?
        get() = cantidadARestar.toIntOrNull()
}

sealed interface DetalleProductoEvento {
    data class MostrarSnackbar(@StringRes val mensaje: Int) : DetalleProductoEvento

    data object IrALogin : DetalleProductoEvento

    data object IrABienvenidaHogar : DetalleProductoEvento

    data object VolverAInventario : DetalleProductoEvento
}

@HiltViewModel
class DetalleProductoViewModel @Inject constructor(
    private val repositorio: InventarioRepositorio,
    private val sessionManager: SessionManager,
    private val clock: Clock
) : ViewModel() {
    private val _estado = MutableStateFlow(DetalleProductoUiState())
    val estado: StateFlow<DetalleProductoUiState> = _estado.asStateFlow()

    private val _eventos = Channel<DetalleProductoEvento>(Channel.BUFFERED)
    val eventos: Flow<DetalleProductoEvento> = _eventos.receiveAsFlow()

    private var articuloId: String? = null
    private var cargaEnCurso = false

    fun alEntrar(articuloId: String) {
        this.articuloId = articuloId
        if (cargaEnCurso) return
        cargar()
    }

    fun reintentar() {
        if (cargaEnCurso) return
        cargar()
    }

    fun onCantidadARestarChange(valor: String) {
        val soloDigitos = valor.filter { it.isDigit() }.take(MAXIMO_DIGITOS_CANTIDAD)
        _estado.value = _estado.value.copy(
            cantidadARestar = soloDigitos,
            errorCantidad = null
        )
    }

    fun onRestar() {
        val actual = _estado.value
        val articulo = actual.articulo ?: return
        if (actual.restarEnCurso) return
        val cantidad = actual.cantidadRestar
        if (cantidad == null || cantidad < 1 || cantidad > articulo.cantidad) {
            _estado.value = actual.copy(
                errorCantidad = MensajeError.Recurso(R.string.detalle_error_cantidad)
            )
            return
        }
        if (cantidad == articulo.cantidad) {
            _estado.value = actual.copy(dialogoRestarTodo = true)
            return
        }
        restar(articulo.id, cantidad)
    }

    fun confirmarRestarTodo() {
        val actual = _estado.value
        val articulo = actual.articulo ?: return
        val cantidad = actual.cantidadRestar ?: return
        _estado.value = actual.copy(dialogoRestarTodo = false)
        restar(articulo.id, cantidad)
    }

    fun cancelarRestarTodo() {
        _estado.value = _estado.value.copy(dialogoRestarTodo = false)
    }

    fun onEliminarClick() {
        val actual = _estado.value
        if (actual.eliminando || actual.restarEnCurso || actual.articulo == null) return
        _estado.value = actual.copy(dialogoEliminar = true)
    }

    fun cancelarEliminar() {
        if (_estado.value.eliminando) return
        _estado.value = _estado.value.copy(dialogoEliminar = false)
    }

    fun confirmarEliminar() {
        val actual = _estado.value
        val articulo = actual.articulo ?: return
        if (actual.eliminando) return
        _estado.value = actual.copy(eliminando = true)
        viewModelScope.launch {
            try {
                when (val resultado = repositorio.eliminarArticulo(articulo.id)) {
                    is ApiResult.Exito -> {
                        _estado.value = _estado.value.copy(
                            articulo = null,
                            dialogoEliminar = false
                        )
                        enviarEvento(DetalleProductoEvento.VolverAInventario)
                    }

                    is ApiResult.Error -> {
                        _estado.value = _estado.value.copy(dialogoEliminar = false)
                        manejarErrorAccion(resultado.error)
                    }
                }
            } finally {
                _estado.value = _estado.value.copy(eliminando = false)
            }
        }
    }

    private fun restar(articuloId: String, cantidad: Int) {
        if (_estado.value.restarEnCurso) return
        _estado.value = _estado.value.copy(
            restarEnCurso = true,
            errorCantidad = null
        )
        viewModelScope.launch {
            try {
                when (val resultado = repositorio.restarCantidad(articuloId, cantidad)) {
                    is ApiResult.Exito -> {
                        val actualizado = resultado.datos
                        if (actualizado.cantidad <= 0) {
                            _estado.value = _estado.value.copy(articulo = null)
                            enviarEvento(DetalleProductoEvento.VolverAInventario)
                        } else {
                            _estado.value = _estado.value.copy(
                                articulo = actualizado,
                                cantidadARestar = "1"
                            )
                        }
                    }

                    is ApiResult.Error -> manejarErrorAccion(resultado.error)
                }
            } finally {
                _estado.value = _estado.value.copy(restarEnCurso = false)
            }
        }
    }

    private fun cargar() {
        val id = articuloId ?: return
        cargaEnCurso = true
        val hoy = LocalDate.now(clock)
        _estado.value = _estado.value.copy(
            hoy = hoy,
            cargando = _estado.value.articulo == null,
            errorCarga = null
        )
        viewModelScope.launch {
            try {
                when (val resultado = repositorio.obtenerArticulo(id)) {
                    is ApiResult.Exito -> {
                        _estado.value = _estado.value.copy(
                            articulo = resultado.datos,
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
                enviarEvento(DetalleProductoEvento.IrALogin)
            }

            AccionError.IR_A_BIENVENIDA_HOGAR ->
                enviarEvento(DetalleProductoEvento.IrABienvenidaHogar)

            AccionError.IR_A_INVENTARIO -> {
                enviarSnackbar(mapeado.mensaje ?: R.string.error_generico)
                enviarEvento(DetalleProductoEvento.VolverAInventario)
            }

            else -> {
                val mensaje = mapeado.mensaje ?: R.string.error_generico
                if (_estado.value.articulo != null) {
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
                enviarEvento(DetalleProductoEvento.IrALogin)
            }

            AccionError.IR_A_BIENVENIDA_HOGAR ->
                enviarEvento(DetalleProductoEvento.IrABienvenidaHogar)

            AccionError.IR_A_INVENTARIO -> {
                enviarSnackbar(mapeado.mensaje ?: R.string.error_generico)
                enviarEvento(DetalleProductoEvento.VolverAInventario)
            }

            AccionError.RECARGAR_ARTICULO -> {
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

    private fun enviarSnackbar(@StringRes mensaje: Int) {
        enviarEvento(DetalleProductoEvento.MostrarSnackbar(mensaje))
    }

    private fun enviarEvento(evento: DetalleProductoEvento) {
        viewModelScope.launch { _eventos.send(evento) }
    }
}
