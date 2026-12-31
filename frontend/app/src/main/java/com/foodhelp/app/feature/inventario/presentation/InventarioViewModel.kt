package com.foodhelp.app.feature.inventario.presentation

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
import com.foodhelp.app.core.util.diasHasta
import com.foodhelp.app.feature.inventario.data.InventarioRepositorio
import com.foodhelp.app.feature.inventario.domain.Articulo
import com.foodhelp.app.feature.inventario.domain.Categoria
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

data class ArticuloConDias(val articulo: Articulo, val dias: Int)

data class SeccionInventarioContenido(
    val seccion: SeccionInventario,
    val articulos: List<ArticuloConDias>
)

const val DIAS_PROXIMOS = 10
private const val LONGITUD_MAXIMA_NOMBRE = 120
private const val LONGITUD_MAXIMA_NOMBRE_INGLES = 120
private const val MAXIMO_DIGITOS_CANTIDAD = 9

private val ORDEN_ARTICULOS = compareBy<Articulo>({ it.fechaVencimiento }, { it.id })

data class AgregarProductoUiState(
    val visible: Boolean = false,
    val nombre: String = "",
    val cantidad: String = "1",
    val fechaVencimiento: LocalDate = LocalDate.of(2026, 1, 1),
    val categoria: Categoria = Categoria.OTROS,
    val nombreIngles: String = "",
    val masOpciones: Boolean = false,
    val errorNombre: MensajeError? = null,
    val errorCantidad: MensajeError? = null,
    val errorFecha: MensajeError? = null,
    val errorCategoria: MensajeError? = null,
    val errorNombreIngles: MensajeError? = null,
    val errorGeneral: MensajeError? = null,
    val guardando: Boolean = false
)

data class InventarioUiState(
    val cargandoInicial: Boolean = true,
    val articulos: List<Articulo> = emptyList(),
    val hoy: LocalDate = LocalDate.of(2026, 1, 1),
    val filtro: FiltroInventario = FiltroInventario.TODOS,
    val errorCarga: MensajeError? = null,
    val restaurando: Set<String> = emptySet(),
    val dialogoUltimaUnidad: Articulo? = null,
    val agregar: AgregarProductoUiState = AgregarProductoUiState()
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

    fun abrirAgregar() {
        val hoy = LocalDate.now(clock)
        _estado.value = _estado.value.copy(
            hoy = hoy,
            agregar = AgregarProductoUiState(
                visible = true,
                fechaVencimiento = hoy
            )
        )
    }

    fun cerrarAgregar() {
        if (_estado.value.agregar.guardando) return
        _estado.value = _estado.value.copy(agregar = AgregarProductoUiState())
    }

    fun onAgregarNombreChange(valor: String) {
        actualizarAgregar {
            copy(
                nombre = valor.take(LONGITUD_MAXIMA_NOMBRE),
                errorNombre = null
            )
        }
    }

    fun onAgregarCantidadChange(valor: String) {
        val soloDigitos = valor.filter { it.isDigit() }.take(MAXIMO_DIGITOS_CANTIDAD)
        actualizarAgregar {
            copy(
                cantidad = soloDigitos,
                errorCantidad = null
            )
        }
    }

    fun onAgregarFechaSeleccionada(fecha: LocalDate) {
        actualizarAgregar {
            copy(
                fechaVencimiento = fecha,
                errorFecha = null
            )
        }
    }

    fun onAgregarCategoriaChange(categoria: Categoria) {
        actualizarAgregar {
            copy(
                categoria = categoria,
                errorCategoria = null
            )
        }
    }

    fun onAgregarNombreInglesChange(valor: String) {
        actualizarAgregar {
            copy(
                nombreIngles = valor.take(LONGITUD_MAXIMA_NOMBRE_INGLES),
                errorNombreIngles = null
            )
        }
    }

    fun alternarMasOpcionesAgregar() {
        actualizarAgregar { copy(masOpciones = !masOpciones) }
    }

    fun guardarProducto(agregarOtro: Boolean) {
        val actual = _estado.value.agregar
        if (actual.guardando) return
        val hoy = LocalDate.now(clock)
        val nombre = actual.nombre.trim()
        val cantidad = actual.cantidad.toIntOrNull()
        val nombreIngles = actual.nombreIngles.trim()
        val errorNombre = when {
            nombre.isEmpty() -> R.string.agregar_error_nombre_obligatorio
            nombre.length > LONGITUD_MAXIMA_NOMBRE -> R.string.agregar_error_nombre_max
            else -> null
        }
        val errorCantidad = if (cantidad == null || cantidad < 1) {
            R.string.agregar_error_cantidad_invalida
        } else {
            null
        }
        val errorFecha = if (actual.fechaVencimiento.isBefore(hoy)) {
            R.string.error_fecha_vencimiento_pasada
        } else {
            null
        }
        val errorNombreIngles = if (nombreIngles.length > LONGITUD_MAXIMA_NOMBRE_INGLES) {
            R.string.agregar_error_nombre_ingles_max
        } else {
            null
        }
        if (
            errorNombre != null || errorCantidad != null ||
            errorFecha != null || errorNombreIngles != null
        ) {
            _estado.value = _estado.value.copy(
                hoy = hoy,
                agregar = actual.copy(
                    errorNombre = errorNombre?.let(MensajeError::Recurso),
                    errorCantidad = errorCantidad?.let(MensajeError::Recurso),
                    errorFecha = errorFecha?.let(MensajeError::Recurso),
                    errorNombreIngles = errorNombreIngles?.let(MensajeError::Recurso),
                    errorGeneral = null
                )
            )
            return
        }
        val cantidadValida = checkNotNull(cantidad)
        _estado.value = _estado.value.copy(
            hoy = hoy,
            agregar = actual.copy(
                guardando = true,
                errorNombre = null,
                errorCantidad = null,
                errorFecha = null,
                errorCategoria = null,
                errorNombreIngles = null,
                errorGeneral = null
            )
        )
        viewModelScope.launch {
            val resultado = repositorio.crearArticulo(
                nombre = nombre,
                fechaVencimiento = actual.fechaVencimiento,
                cantidad = cantidadValida,
                categoria = actual.categoria,
                nombreIngles = nombreIngles.takeIf { it.isNotEmpty() }
            )
            when (resultado) {
                is ApiResult.Exito -> {
                    val nuevos = (_estado.value.articulos + resultado.datos)
                        .sortedWith(ORDEN_ARTICULOS)
                    val agregar = if (agregarOtro) {
                        AgregarProductoUiState(
                            visible = true,
                            cantidad = "1",
                            fechaVencimiento = actual.fechaVencimiento,
                            categoria = actual.categoria,
                            masOpciones = actual.masOpciones
                        )
                    } else {
                        AgregarProductoUiState()
                    }
                    _estado.value = _estado.value.copy(
                        articulos = nuevos,
                        agregar = agregar
                    )
                }

                is ApiResult.Error -> {
                    actualizarAgregar { copy(guardando = false) }
                    manejarErrorAgregar(resultado.error)
                }
            }
        }
    }

    private fun actualizarAgregar(
        transformacion: AgregarProductoUiState.() -> AgregarProductoUiState
    ) {
        val estadoActual = _estado.value
        _estado.value = estadoActual.copy(
            agregar = estadoActual.agregar.transformacion()
        )
    }

    private fun manejarErrorAgregar(error: ApiError) {
        val mapeado = mapearError(error)
        when (mapeado.accion) {
            AccionError.CAMPOS -> aplicarCamposAgregar(error, mapeado)

            AccionError.IR_A_LOGIN -> {
                sessionManager.cerrar()
                enviarEvento(InventarioEvento.IrALogin)
            }

            AccionError.IR_A_BIENVENIDA_HOGAR ->
                enviarEvento(InventarioEvento.IrABienvenidaHogar)

            AccionError.SNACKBAR -> enviarSnackbar(mapeado.mensaje ?: R.string.error_generico)

            AccionError.ERROR_FORMULARIO, AccionError.REINTENTAR,
            AccionError.RECARGAR_PERFIL_E_IR_A_INVENTARIO, AccionError.IR_A_INVENTARIO,
            AccionError.RECARGAR_ARTICULO, AccionError.RECARGAR_ALERTAS,
            AccionError.RECARGAR_HOGAR, AccionError.ESTADO_INVENTARIO_VACIO,
            AccionError.VOLVER, AccionError.BLOQUEAR_ENVIO ->
                actualizarAgregar {
                    copy(
                        errorGeneral = MensajeError.Recurso(
                            mapeado.mensaje ?: R.string.error_generico
                        )
                    )
                }
        }
    }

    private fun aplicarCamposAgregar(error: ApiError, mapeado: ErrorMapeado) {
        if (mapeado.campo != null) {
            aplicarCampoAgregar(mapeado.campo, mapeado.mensaje?.let(MensajeError::Recurso))
            if (mapeado.campo == "fechaVencimiento") {
                _estado.value = _estado.value.copy(hoy = LocalDate.now(clock))
            }
            return
        }
        var desconocido = false
        var fecha = false
        val errores = mutableListOf<Pair<String, MensajeError>>()
        error.campos.forEach { (campo, texto) ->
            when (campo) {
                "nombre", "cantidad", "fechaVencimiento", "categoria", "nombreIngles" -> {
                    errores += campo to MensajeError.Texto(texto)
                    if (campo == "fechaVencimiento") fecha = true
                }

                else -> desconocido = true
            }
        }
        errores.forEach { (campo, mensaje) -> aplicarCampoAgregar(campo, mensaje) }
        if (fecha) {
            _estado.value = _estado.value.copy(hoy = LocalDate.now(clock))
        }
        if (desconocido || error.campos.isEmpty()) {
            enviarSnackbar(R.string.error_generico)
        }
    }

    private fun aplicarCampoAgregar(campo: String, mensaje: MensajeError?) {
        val valido = when (campo) {
            "nombre" -> {
                actualizarAgregar { copy(errorNombre = mensaje) }
                true
            }

            "cantidad" -> {
                actualizarAgregar { copy(errorCantidad = mensaje) }
                true
            }

            "fechaVencimiento" -> {
                actualizarAgregar { copy(errorFecha = mensaje) }
                true
            }

            "categoria" -> {
                actualizarAgregar { copy(errorCategoria = mensaje) }
                true
            }

            "nombreIngles" -> {
                actualizarAgregar { copy(errorNombreIngles = mensaje) }
                true
            }

            else -> false
        }
        if (!valido) {
            enviarSnackbar(R.string.error_generico)
        }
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
