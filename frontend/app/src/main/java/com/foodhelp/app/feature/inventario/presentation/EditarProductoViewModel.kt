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
import com.foodhelp.app.feature.inventario.data.InventarioRepositorio
import com.foodhelp.app.feature.inventario.domain.Articulo
import com.foodhelp.app.feature.inventario.domain.CambiosArticulo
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

private const val LONGITUD_MAXIMA_NOMBRE = 120
private const val LONGITUD_MAXIMA_NOMBRE_INGLES = 120
private const val MAXIMO_DIGITOS_CANTIDAD = 9

data class EditarProductoUiState(
    val cargando: Boolean = true,
    val articuloOriginal: Articulo? = null,
    val hoy: LocalDate = LocalDate.of(2026, 1, 1),
    val nombre: String = "",
    val cantidad: String = "",
    val fechaVencimiento: LocalDate = LocalDate.of(2026, 1, 1),
    val categoria: Categoria = Categoria.OTROS,
    val nombreIngles: String = "",
    val errorNombre: MensajeError? = null,
    val errorCantidad: MensajeError? = null,
    val errorFecha: MensajeError? = null,
    val errorCategoria: MensajeError? = null,
    val errorNombreIngles: MensajeError? = null,
    val errorGeneral: MensajeError? = null,
    val errorCarga: MensajeError? = null,
    val guardando: Boolean = false,
    val dialogoDescartar: Boolean = false
) {
    val hayCambios: Boolean
        get() {
            val original = articuloOriginal ?: return false
            return nombre != original.nombre ||
                cantidad != original.cantidad.toString() ||
                fechaVencimiento != original.fechaVencimiento ||
                categoria != original.categoria ||
                nombreIngles != (original.nombreIngles ?: "")
        }
}

sealed interface EditarProductoEvento {
    data class MostrarSnackbar(@StringRes val mensaje: Int) : EditarProductoEvento

    data object IrALogin : EditarProductoEvento

    data object IrABienvenidaHogar : EditarProductoEvento

    data object IrAInventario : EditarProductoEvento

    data object Salir : EditarProductoEvento
}

@HiltViewModel
class EditarProductoViewModel @Inject constructor(
    private val repositorio: InventarioRepositorio,
    private val sessionManager: SessionManager,
    private val clock: Clock
) : ViewModel() {
    private val _estado = MutableStateFlow(EditarProductoUiState())
    val estado: StateFlow<EditarProductoUiState> = _estado.asStateFlow()

    private val _eventos = Channel<EditarProductoEvento>(Channel.BUFFERED)
    val eventos: Flow<EditarProductoEvento> = _eventos.receiveAsFlow()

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

    fun onNombreChange(valor: String) {
        _estado.value = _estado.value.copy(
            nombre = valor.take(LONGITUD_MAXIMA_NOMBRE),
            errorNombre = null,
            errorGeneral = null
        )
    }

    fun onCantidadChange(valor: String) {
        val soloDigitos = valor.filter { it.isDigit() }.take(MAXIMO_DIGITOS_CANTIDAD)
        _estado.value = _estado.value.copy(
            cantidad = soloDigitos,
            errorCantidad = null,
            errorGeneral = null
        )
    }

    fun onFechaSeleccionada(fecha: LocalDate) {
        _estado.value = _estado.value.copy(
            fechaVencimiento = fecha,
            errorFecha = null,
            errorGeneral = null
        )
    }

    fun onCategoriaChange(categoria: Categoria) {
        _estado.value = _estado.value.copy(
            categoria = categoria,
            errorCategoria = null,
            errorGeneral = null
        )
    }

    fun onNombreInglesChange(valor: String) {
        _estado.value = _estado.value.copy(
            nombreIngles = valor.take(LONGITUD_MAXIMA_NOMBRE_INGLES),
            errorNombreIngles = null,
            errorGeneral = null
        )
    }

    fun intentarVolver() {
        val actual = _estado.value
        if (actual.guardando) return
        if (actual.hayCambios) {
            _estado.value = actual.copy(dialogoDescartar = true)
        } else {
            enviarEvento(EditarProductoEvento.Salir)
        }
    }

    fun confirmarDescartar() {
        _estado.value = _estado.value.copy(dialogoDescartar = false)
        enviarEvento(EditarProductoEvento.Salir)
    }

    fun cancelarDescartar() {
        _estado.value = _estado.value.copy(dialogoDescartar = false)
    }

    fun guardar() {
        val actual = _estado.value
        val original = actual.articuloOriginal ?: return
        if (actual.guardando) return
        val hoy = LocalDate.now(clock)
        val nombreLimpio = actual.nombre.trim()
        val cantidad = actual.cantidad.toIntOrNull()
        val inglesLimpio = actual.nombreIngles.trim()
        val fechaCambiada = actual.fechaVencimiento != original.fechaVencimiento
        val errorNombre = when {
            nombreLimpio.isEmpty() -> R.string.agregar_error_nombre_obligatorio
            nombreLimpio.length > LONGITUD_MAXIMA_NOMBRE -> R.string.agregar_error_nombre_max
            else -> null
        }
        val errorCantidad = if (cantidad == null || cantidad < 1) {
            R.string.agregar_error_cantidad_invalida
        } else {
            null
        }
        val errorFecha = if (fechaCambiada && actual.fechaVencimiento.isBefore(hoy)) {
            R.string.error_fecha_vencimiento_pasada
        } else {
            null
        }
        val errorNombreIngles = if (inglesLimpio.length > LONGITUD_MAXIMA_NOMBRE_INGLES) {
            R.string.agregar_error_nombre_ingles_max
        } else {
            null
        }
        if (
            errorNombre != null || errorCantidad != null ||
            errorFecha != null || errorNombreIngles != null
        ) {
            _estado.value = actual.copy(
                hoy = hoy,
                errorNombre = errorNombre?.let(MensajeError::Recurso),
                errorCantidad = errorCantidad?.let(MensajeError::Recurso),
                errorFecha = errorFecha?.let(MensajeError::Recurso),
                errorNombreIngles = errorNombreIngles?.let(MensajeError::Recurso),
                errorGeneral = null
            )
            return
        }
        val cambios = construirCambios(
            original = original,
            nombre = actual.nombre,
            cantidad = actual.cantidad,
            fechaVencimiento = actual.fechaVencimiento,
            categoria = actual.categoria,
            nombreIngles = actual.nombreIngles
        )
        if (!cambios.hayCambios) {
            enviarEvento(EditarProductoEvento.Salir)
            return
        }
        val id = articuloId ?: return
        _estado.value = actual.copy(
            hoy = hoy,
            guardando = true,
            errorNombre = null,
            errorCantidad = null,
            errorFecha = null,
            errorCategoria = null,
            errorNombreIngles = null,
            errorGeneral = null
        )
        viewModelScope.launch {
            when (val resultado = repositorio.actualizarArticulo(id, cambios)) {
                is ApiResult.Exito -> {
                    _estado.value = _estado.value.copy(guardando = false)
                    enviarEvento(EditarProductoEvento.Salir)
                }

                is ApiResult.Error -> {
                    _estado.value = _estado.value.copy(guardando = false)
                    manejarErrorGuardar(resultado.error)
                }
            }
        }
    }

    private fun cargar() {
        val id = articuloId ?: return
        cargaEnCurso = true
        val hoy = LocalDate.now(clock)
        _estado.value = _estado.value.copy(
            hoy = hoy,
            cargando = _estado.value.articuloOriginal == null,
            errorCarga = null
        )
        viewModelScope.launch {
            try {
                when (val resultado = repositorio.obtenerArticulo(id)) {
                    is ApiResult.Exito -> {
                        val articulo = resultado.datos
                        _estado.value = _estado.value.copy(
                            cargando = false,
                            articuloOriginal = articulo,
                            nombre = articulo.nombre,
                            cantidad = articulo.cantidad.toString(),
                            fechaVencimiento = articulo.fechaVencimiento,
                            categoria = articulo.categoria,
                            nombreIngles = articulo.nombreIngles ?: "",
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
                enviarEvento(EditarProductoEvento.IrALogin)
            }

            AccionError.IR_A_BIENVENIDA_HOGAR ->
                enviarEvento(EditarProductoEvento.IrABienvenidaHogar)

            AccionError.IR_A_INVENTARIO -> {
                enviarSnackbar(mapeado.mensaje ?: R.string.error_generico)
                enviarEvento(EditarProductoEvento.IrAInventario)
            }

            else -> {
                val mensaje = mapeado.mensaje ?: R.string.error_generico
                if (_estado.value.articuloOriginal != null) {
                    enviarSnackbar(mensaje)
                } else {
                    _estado.value = _estado.value.copy(
                        errorCarga = MensajeError.Recurso(mensaje)
                    )
                }
            }
        }
    }

    private fun manejarErrorGuardar(error: ApiError) {
        val mapeado = mapearError(error)
        when (mapeado.accion) {
            AccionError.CAMPOS -> aplicarCampos(error, mapeado)

            AccionError.IR_A_LOGIN -> {
                sessionManager.cerrar()
                enviarEvento(EditarProductoEvento.IrALogin)
            }

            AccionError.IR_A_BIENVENIDA_HOGAR ->
                enviarEvento(EditarProductoEvento.IrABienvenidaHogar)

            AccionError.IR_A_INVENTARIO -> {
                enviarSnackbar(mapeado.mensaje ?: R.string.error_generico)
                enviarEvento(EditarProductoEvento.IrAInventario)
            }

            AccionError.SNACKBAR -> enviarSnackbar(mapeado.mensaje ?: R.string.error_generico)

            AccionError.ERROR_FORMULARIO, AccionError.REINTENTAR,
            AccionError.RECARGAR_PERFIL_E_IR_A_INVENTARIO, AccionError.RECARGAR_ARTICULO,
            AccionError.RECARGAR_ALERTAS, AccionError.RECARGAR_HOGAR,
            AccionError.ESTADO_INVENTARIO_VACIO, AccionError.VOLVER,
            AccionError.BLOQUEAR_ENVIO ->
                _estado.value = _estado.value.copy(
                    errorGeneral = MensajeError.Recurso(
                        mapeado.mensaje ?: R.string.error_generico
                    )
                )
        }
    }

    private fun aplicarCampos(error: ApiError, mapeado: ErrorMapeado) {
        if (mapeado.campo != null) {
            aplicarCampo(mapeado.campo, mapeado.mensaje?.let(MensajeError::Recurso))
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
        errores.forEach { (campo, mensaje) -> aplicarCampo(campo, mensaje) }
        if (fecha) {
            _estado.value = _estado.value.copy(hoy = LocalDate.now(clock))
        }
        if (desconocido || error.campos.isEmpty()) {
            enviarSnackbar(R.string.error_generico)
        }
    }

    private fun aplicarCampo(campo: String, mensaje: MensajeError?) {
        val estado = _estado.value
        val actualizado = when (campo) {
            "nombre" -> estado.copy(errorNombre = mensaje)
            "cantidad" -> estado.copy(errorCantidad = mensaje)
            "fechaVencimiento" -> estado.copy(errorFecha = mensaje)
            "categoria" -> estado.copy(errorCategoria = mensaje)
            "nombreIngles" -> estado.copy(errorNombreIngles = mensaje)
            else -> null
        }
        if (actualizado == null) {
            enviarSnackbar(R.string.error_generico)
        } else {
            _estado.value = actualizado
        }
    }

    private fun enviarSnackbar(@StringRes mensaje: Int) {
        enviarEvento(EditarProductoEvento.MostrarSnackbar(mensaje))
    }

    private fun enviarEvento(evento: EditarProductoEvento) {
        viewModelScope.launch { _eventos.send(evento) }
    }
}

fun construirCambios(
    original: Articulo,
    nombre: String,
    cantidad: String,
    fechaVencimiento: LocalDate,
    categoria: Categoria,
    nombreIngles: String
): CambiosArticulo {
    val nombreLimpio = nombre.trim()
    val cantidadInt = cantidad.toIntOrNull()
    val inglesLimpio = nombreIngles.trim()
    return CambiosArticulo(
        nombre = nombreLimpio.takeIf { it != original.nombre },
        fechaVencimiento = fechaVencimiento.takeIf { it != original.fechaVencimiento },
        cantidad = cantidadInt?.takeIf { it != original.cantidad },
        categoria = categoria.takeIf { it != original.categoria },
        nombreIngles = when {
            inglesLimpio.isEmpty() && original.nombreIngles == null -> null
            inglesLimpio.isEmpty() -> ""
            inglesLimpio == original.nombreIngles -> null
            else -> inglesLimpio
        }
    )
}
