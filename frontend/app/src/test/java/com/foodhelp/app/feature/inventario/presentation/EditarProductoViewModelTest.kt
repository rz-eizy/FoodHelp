package com.foodhelp.app.feature.inventario.presentation

import com.foodhelp.app.R
import com.foodhelp.app.core.network.ApiError
import com.foodhelp.app.core.network.ApiResult
import com.foodhelp.app.core.network.CodigoError
import com.foodhelp.app.core.session.SessionManager
import com.foodhelp.app.core.session.TokenStore
import com.foodhelp.app.core.ui.error.MensajeError
import com.foodhelp.app.feature.inventario.data.InventarioRepositorio
import com.foodhelp.app.feature.inventario.domain.Articulo
import com.foodhelp.app.feature.inventario.domain.CambiosArticulo
import com.foodhelp.app.feature.inventario.domain.Categoria
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class EditarProductoViewModelTest {
    private val reloj = Clock.fixed(
        Instant.parse("2026-12-20T12:00:00Z"),
        ZoneId.of("America/Santiago")
    )

    @After
    fun limpiar() {
        Dispatchers.resetMain()
    }

    @Test
    fun `al entrar precarga los campos del articulo`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val original = articulo(
            dias = 3,
            cantidad = 4,
            categoria = Categoria.LACTEOS,
            nombreIngles = "milk"
        )
        val repositorio = RepositorioFalso(resultadoObtener = ApiResult.Exito(original))
        val viewModel = crearViewModel(repositorio)

        viewModel.alEntrar("a1")
        runCurrent()

        val estado = viewModel.estado.value
        assertFalse(estado.cargando)
        assertEquals(original, estado.articuloOriginal)
        assertEquals("Producto a1", estado.nombre)
        assertEquals("4", estado.cantidad)
        assertEquals(LocalDate.of(2026, 12, 23), estado.fechaVencimiento)
        assertEquals(Categoria.LACTEOS, estado.categoria)
        assertEquals("milk", estado.nombreIngles)
        assertEquals(LocalDate.of(2026, 12, 20), estado.hoy)
        assertFalse(estado.hayCambios)
    }

    @Test
    fun `producto vencido se puede editar sin reenviar la fecha`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val original = articulo(dias = -2, nombre = "Leche", nombreIngles = null)
        val repositorio = RepositorioFalso(
            resultadoObtener = ApiResult.Exito(original),
            resultadoActualizar = ApiResult.Exito(original.copy(nombre = "Leche Entera"))
        )
        val viewModel = crearViewModel(repositorio)
        viewModel.alEntrar("a1")
        runCurrent()

        viewModel.onNombreChange("Leche Entera")
        viewModel.guardar()
        runCurrent()

        assertEquals(1, repositorio.llamadasActualizar)
        assertEquals(CambiosArticulo(nombre = "Leche Entera"), repositorio.ultimosCambios)
        assertNull(repositorio.ultimosCambios?.fechaVencimiento)
        assertEquals(EditarProductoEvento.Salir, viewModel.eventos.first())
    }

    @Test
    fun `fecha solo se envia cuando el usuario la cambia`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val original = articulo(dias = 3, nombre = "Leche")
        val repositorio = RepositorioFalso(
            resultadoObtener = ApiResult.Exito(original),
            resultadoActualizar = ApiResult.Exito(
                original.copy(fechaVencimiento = LocalDate.of(2026, 12, 25))
            )
        )
        val viewModel = crearViewModel(repositorio)
        viewModel.alEntrar("a1")
        runCurrent()

        viewModel.onFechaSeleccionada(LocalDate.of(2026, 12, 25))
        viewModel.guardar()
        runCurrent()

        assertEquals(
            CambiosArticulo(fechaVencimiento = LocalDate.of(2026, 12, 25)),
            repositorio.ultimosCambios
        )
    }

    @Test
    fun `fecha cambiada a pasada se valida en local`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val original = articulo(dias = 5, nombre = "Leche")
        val repositorio = RepositorioFalso(resultadoObtener = ApiResult.Exito(original))
        val viewModel = crearViewModel(repositorio)
        viewModel.alEntrar("a1")
        runCurrent()

        viewModel.onFechaSeleccionada(LocalDate.of(2026, 12, 19))
        viewModel.guardar()
        runCurrent()

        assertEquals(0, repositorio.llamadasActualizar)
        assertEquals(
            MensajeError.Recurso(R.string.error_fecha_vencimiento_pasada),
            viewModel.estado.value.errorFecha
        )
    }

    @Test
    fun `borrar nombre en ingles envia cadena vacia y sin cambios sale sin llamar`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val original = articulo(
            dias = 3,
            nombre = "Leche",
            nombreIngles = "milk"
        )
        val repositorio = RepositorioFalso(
            resultadoObtener = ApiResult.Exito(original),
            resultadoActualizar = ApiResult.Exito(original)
        )
        val viewModel = crearViewModel(repositorio)
        viewModel.alEntrar("a1")
        runCurrent()

        viewModel.onNombreInglesChange("")
        viewModel.guardar()
        runCurrent()

        assertEquals(1, repositorio.llamadasActualizar)
        assertEquals(CambiosArticulo(nombreIngles = ""), repositorio.ultimosCambios)

        val repositorio2 = RepositorioFalso(resultadoObtener = ApiResult.Exito(original))
        val viewModel2 = crearViewModel(repositorio2)
        viewModel2.alEntrar("a1")
        runCurrent()
        viewModel2.guardar()
        runCurrent()
        assertEquals(0, repositorio2.llamadasActualizar)
        assertEquals(EditarProductoEvento.Salir, viewModel2.eventos.first())
    }

    @Test
    fun `cantidad minima uno se valida en local`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val original = articulo(dias = 3, nombre = "Leche", cantidad = 2)
        val repositorio = RepositorioFalso(resultadoObtener = ApiResult.Exito(original))
        val viewModel = crearViewModel(repositorio)
        viewModel.alEntrar("a1")
        runCurrent()

        viewModel.onCantidadChange("0")
        viewModel.guardar()
        runCurrent()

        assertEquals(0, repositorio.llamadasActualizar)
        assertEquals(
            MensajeError.Recurso(R.string.agregar_error_cantidad_invalida),
            viewModel.estado.value.errorCantidad
        )
    }

    @Test
    fun `fecha pasada del servidor marca el campo y recalcula hoy`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val relojMutable = RelojMutableEditar(Instant.parse("2026-12-20T12:00:00Z"))
        val original = articulo(dias = 3, nombre = "Leche")
        val repositorio = RepositorioFalso(resultadoObtener = ApiResult.Exito(original))
        repositorio.resultadoActualizar = error(
            CodigoError.FECHA_VENCIMIENTO_PASADA,
            statusCode = 400
        )
        val viewModel = EditarProductoViewModel(repositorio, crearSesion(), relojMutable)
        viewModel.alEntrar("a1")
        runCurrent()

        viewModel.onFechaSeleccionada(LocalDate.of(2026, 12, 21))
        repositorio.alActualizar = {
            relojMutable.instante = Instant.parse("2026-12-22T12:00:00Z")
        }
        viewModel.guardar()
        runCurrent()

        assertEquals(LocalDate.of(2026, 12, 22), viewModel.estado.value.hoy)
        assertEquals(
            MensajeError.Recurso(R.string.error_fecha_vencimiento_pasada),
            viewModel.estado.value.errorFecha
        )
        assertFalse(viewModel.estado.value.guardando)
        assertEquals("Leche", viewModel.estado.value.nombre)
    }

    @Test
    fun `fallo de red al guardar conserva los cambios`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val original = articulo(dias = 3, nombre = "Leche")
        val repositorio = RepositorioFalso(
            resultadoObtener = ApiResult.Exito(original),
            resultadoActualizar = error(CodigoError.SIN_CONEXION)
        )
        val viewModel = crearViewModel(repositorio)
        viewModel.alEntrar("a1")
        runCurrent()

        viewModel.onNombreChange("Leche Entera")
        viewModel.onCantidadChange("3")
        viewModel.guardar()
        runCurrent()

        val estado = viewModel.estado.value
        assertEquals("Leche Entera", estado.nombre)
        assertEquals("3", estado.cantidad)
        assertEquals(
            MensajeError.Recurso(R.string.error_sin_conexion),
            estado.errorGeneral
        )
        assertFalse(estado.guardando)
    }

    @Test
    fun `doble envio bloquea el guardado`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val original = articulo(dias = 3, nombre = "Leche")
        val compuerta = CompletableDeferred<Unit>()
        val repositorio = RepositorioFalso(
            resultadoObtener = ApiResult.Exito(original),
            resultadoActualizar = ApiResult.Exito(original.copy(nombre = "Nueva")),
            compuertaActualizar = compuerta
        )
        val viewModel = crearViewModel(repositorio)
        viewModel.alEntrar("a1")
        runCurrent()
        viewModel.onNombreChange("Nueva")

        viewModel.guardar()
        runCurrent()
        assertTrue(viewModel.estado.value.guardando)

        viewModel.guardar()
        runCurrent()
        assertEquals(1, repositorio.llamadasActualizar)

        compuerta.complete(Unit)
        runCurrent()
        assertFalse(viewModel.estado.value.guardando)
    }

    @Test
    fun `aviso de cambios sin guardar al intentar salir`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val original = articulo(dias = 3, nombre = "Leche")
        val repositorio = RepositorioFalso(resultadoObtener = ApiResult.Exito(original))
        val viewModel = crearViewModel(repositorio)
        viewModel.alEntrar("a1")
        runCurrent()

        viewModel.intentarVolver()
        assertEquals(EditarProductoEvento.Salir, viewModel.eventos.first())

        viewModel.onNombreChange("Leche Entera")
        assertTrue(viewModel.estado.value.hayCambios)
        viewModel.intentarVolver()
        assertTrue(viewModel.estado.value.dialogoDescartar)

        viewModel.cancelarDescartar()
        assertFalse(viewModel.estado.value.dialogoDescartar)

        viewModel.intentarVolver()
        viewModel.confirmarDescartar()
        assertEquals(EditarProductoEvento.Salir, viewModel.eventos.first())
        assertFalse(viewModel.estado.value.dialogoDescartar)
    }

    @Test
    fun `producto ya eliminado avisa y vuelve a inventario`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val repositorio = RepositorioFalso(
            resultadoObtener = error(CodigoError.ARTICULO_NO_ENCONTRADO, statusCode = 404)
        )
        val viewModel = crearViewModel(repositorio)
        viewModel.alEntrar("a1")
        runCurrent()

        assertEquals(
            EditarProductoEvento.MostrarSnackbar(R.string.error_articulo_no_encontrado),
            viewModel.eventos.first()
        )
        assertEquals(EditarProductoEvento.IrAInventario, viewModel.eventos.first())

        val original = articulo(dias = 3, nombre = "Leche")
        val repositorio2 = RepositorioFalso(
            resultadoObtener = ApiResult.Exito(original),
            resultadoActualizar = error(CodigoError.ARTICULO_NO_ENCONTRADO, statusCode = 404)
        )
        val viewModel2 = crearViewModel(repositorio2)
        viewModel2.alEntrar("a1")
        runCurrent()
        viewModel2.onNombreChange("Nueva")
        viewModel2.guardar()
        runCurrent()

        assertEquals(
            EditarProductoEvento.MostrarSnackbar(R.string.error_articulo_no_encontrado),
            viewModel2.eventos.first()
        )
        assertEquals(EditarProductoEvento.IrAInventario, viewModel2.eventos.first())
    }

    private suspend fun crearSesion(): SessionManager {
        val scope = CoroutineScope(UnconfinedTestDispatcher())
        val store = object : TokenStore {
            private var valor: String? = "jwt"

            override suspend fun leer(): String? = valor

            override suspend fun guardar(token: String) {
                valor = token
            }

            override suspend fun borrar() {
                valor = null
            }
        }
        return SessionManager(store, scope).also { it.restaurar() }
    }

    private suspend fun crearViewModel(
        repositorio: InventarioRepositorio,
        sesion: SessionManager? = null
    ): EditarProductoViewModel = EditarProductoViewModel(
        repositorio = repositorio,
        sessionManager = sesion ?: crearSesion(),
        clock = reloj
    )

    private fun articulo(
        dias: Int,
        nombre: String = "Producto a1",
        cantidad: Int = 1,
        categoria: Categoria = Categoria.OTROS,
        nombreIngles: String? = null
    ): Articulo = Articulo(
        id = "a1",
        nombre = nombre,
        fechaVencimiento = LocalDate.of(2026, 12, 20).plusDays(dias.toLong()),
        cantidad = cantidad,
        categoria = categoria,
        hogarId = "h1",
        nombreIngles = nombreIngles
    )

    private class RepositorioFalso(
        var resultadoObtener: ApiResult<Articulo> = error(CodigoError.ERROR_INTERNO),
        var resultadoActualizar: ApiResult<Articulo>? = null,
        private val compuertaActualizar: CompletableDeferred<Unit>? = null
    ) : InventarioRepositorio {
        override val revision: StateFlow<Int> = MutableStateFlow(0)
        var llamadasActualizar = 0
            private set
        var ultimosCambios: CambiosArticulo? = null
            private set
        var alActualizar: (() -> Unit)? = null

        override suspend fun obtenerInventario(): ApiResult<List<Articulo>> =
            ApiResult.Exito(emptyList())

        override suspend fun obtenerArticulo(articuloId: String): ApiResult<Articulo> =
            resultadoObtener

        override suspend fun crearArticulo(
            nombre: String,
            fechaVencimiento: LocalDate,
            cantidad: Int,
            categoria: Categoria,
            nombreIngles: String?
        ): ApiResult<Articulo> = error(CodigoError.ERROR_INTERNO)

        override suspend fun restarCantidad(
            articuloId: String,
            cantidad: Int
        ): ApiResult<Articulo> = error(CodigoError.ERROR_INTERNO)

        override suspend fun actualizarArticulo(
            articuloId: String,
            cambios: CambiosArticulo
        ): ApiResult<Articulo> {
            llamadasActualizar++
            ultimosCambios = cambios
            alActualizar?.invoke()
            compuertaActualizar?.await()
            return resultadoActualizar ?: error(CodigoError.ERROR_INTERNO)
        }

        override suspend fun eliminarArticulo(articuloId: String): ApiResult<Unit> =
            error(CodigoError.ERROR_INTERNO)
    }
}

private class RelojMutableEditar(
    var instante: Instant,
    private val zona: ZoneId = ZoneId.of("America/Santiago")
) : Clock() {
    override fun getZone(): ZoneId = zona

    override fun withZone(zone: ZoneId): Clock = RelojMutableEditar(instante, zone)

    override fun instant(): Instant = instante
}

private fun error(
    codigo: CodigoError,
    statusCode: Int = 0,
    campos: Map<String, String> = emptyMap()
): ApiResult.Error = ApiResult.Error(
    ApiError(statusCode = statusCode, codigo = codigo, mensaje = "error", campos = campos)
)
