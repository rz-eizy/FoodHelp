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
class DetalleProductoViewModelTest {
    private val reloj = Clock.fixed(
        Instant.parse("2026-12-20T12:00:00Z"),
        ZoneId.of("America/Santiago")
    )

    @After
    fun limpiar() {
        Dispatchers.resetMain()
    }

    @Test
    fun `al entrar carga el articulo y calcula los dias`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val articulo = articulo("a1", dias = 3, cantidad = 4)
        val repositorio = RepositorioFalso(resultadoObtener = ApiResult.Exito(articulo))
        val viewModel = crearViewModel(repositorio)

        viewModel.alEntrar("a1")
        runCurrent()

        val estado = viewModel.estado.value
        assertFalse(estado.cargando)
        assertEquals(articulo, estado.articulo)
        assertEquals(LocalDate.of(2026, 12, 20), estado.hoy)
        assertEquals(3, estado.dias)
        assertEquals("a1", repositorio.ultimoIdConsultado)
    }

    @Test
    fun `error inicial sin conexion muestra error y reintentar recarga`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val repositorio = RepositorioFalso(
            resultadoObtener = error(CodigoError.SIN_CONEXION)
        )
        val viewModel = crearViewModel(repositorio)

        viewModel.alEntrar("a1")
        runCurrent()

        assertFalse(viewModel.estado.value.cargando)
        assertEquals(
            MensajeError.Recurso(R.string.error_sin_conexion),
            viewModel.estado.value.errorCarga
        )

        repositorio.resultadoObtener = ApiResult.Exito(articulo("a1", dias = 2))
        viewModel.reintentar()
        runCurrent()

        assertNull(viewModel.estado.value.errorCarga)
        assertEquals("a1", viewModel.estado.value.articulo?.id)
    }

    @Test
    fun `restar N valida rango y actualiza el articulo`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val original = articulo("a1", dias = 2, cantidad = 5)
        val repositorio = RepositorioFalso(resultadoObtener = ApiResult.Exito(original))
        repositorio.resultadoRestar = ApiResult.Exito(original.copy(cantidad = 2))
        val viewModel = crearViewModel(repositorio)
        viewModel.alEntrar("a1")
        runCurrent()

        viewModel.onCantidadARestarChange("0")
        viewModel.onRestar()
        runCurrent()
        assertEquals(
            MensajeError.Recurso(R.string.detalle_error_cantidad),
            viewModel.estado.value.errorCantidad
        )
        assertEquals(0, repositorio.llamadasRestar)

        viewModel.onCantidadARestarChange("9")
        viewModel.onRestar()
        runCurrent()
        assertEquals(
            MensajeError.Recurso(R.string.detalle_error_cantidad),
            viewModel.estado.value.errorCantidad
        )
        assertEquals(0, repositorio.llamadasRestar)

        viewModel.onCantidadARestarChange("3")
        viewModel.onRestar()
        runCurrent()

        assertEquals(1, repositorio.llamadasRestar)
        assertEquals(3, repositorio.ultimaCantidadRestada)
        assertEquals(2, viewModel.estado.value.articulo?.cantidad)
        assertEquals("1", viewModel.estado.value.cantidadARestar)
        assertFalse(viewModel.estado.value.restarEnCurso)
    }

    @Test
    fun `restar todo pide confirmacion y con cantidad cero vuelve a inventario`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val original = articulo("a1", dias = 2, cantidad = 2)
        val repositorio = RepositorioFalso(resultadoObtener = ApiResult.Exito(original))
        repositorio.resultadoRestar = ApiResult.Exito(original.copy(cantidad = 0))
        val viewModel = crearViewModel(repositorio)
        viewModel.alEntrar("a1")
        runCurrent()

        viewModel.onCantidadARestarChange("2")
        viewModel.onRestar()
        runCurrent()
        assertTrue(viewModel.estado.value.dialogoRestarTodo)
        assertEquals(0, repositorio.llamadasRestar)

        viewModel.cancelarRestarTodo()
        assertFalse(viewModel.estado.value.dialogoRestarTodo)
        assertEquals(0, repositorio.llamadasRestar)

        viewModel.onRestar()
        viewModel.confirmarRestarTodo()
        runCurrent()

        assertEquals(1, repositorio.llamadasRestar)
        assertEquals(2, repositorio.ultimaCantidadRestada)
        assertEquals(
            DetalleProductoEvento.VolverAInventario,
            viewModel.eventos.first()
        )
        assertFalse(viewModel.estado.value.restarEnCurso)
    }

    @Test
    fun `cantidad insuficiente avisa y recarga el producto`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val original = articulo("a1", dias = 2, cantidad = 3)
        val repositorio = RepositorioFalso(resultadoObtener = ApiResult.Exito(original))
        repositorio.resultadoRestar = error(CodigoError.CANTIDAD_INSUFICIENTE, statusCode = 400)
        val viewModel = crearViewModel(repositorio)
        viewModel.alEntrar("a1")
        runCurrent()

        repositorio.resultadoObtener = ApiResult.Exito(original.copy(cantidad = 2))
        viewModel.onRestar()
        runCurrent()

        assertEquals(
            DetalleProductoEvento.MostrarSnackbar(R.string.error_cantidad_insuficiente),
            viewModel.eventos.first()
        )
        assertEquals(2, repositorio.llamadasObtener)
        assertEquals(2, viewModel.estado.value.articulo?.cantidad)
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
            DetalleProductoEvento.MostrarSnackbar(R.string.error_articulo_no_encontrado),
            viewModel.eventos.first()
        )
        assertEquals(
            DetalleProductoEvento.VolverAInventario,
            viewModel.eventos.first()
        )
    }

    @Test
    fun `eliminar pide confirmacion y al confirmar vuelve a inventario`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val original = articulo("a1", dias = 2, cantidad = 2)
        val repositorio = RepositorioFalso(
            resultadoObtener = ApiResult.Exito(original),
            resultadoEliminar = ApiResult.Exito(Unit)
        )
        val viewModel = crearViewModel(repositorio)
        viewModel.alEntrar("a1")
        runCurrent()

        viewModel.onEliminarClick()
        assertTrue(viewModel.estado.value.dialogoEliminar)
        assertEquals(0, repositorio.llamadasEliminar)

        viewModel.cancelarEliminar()
        assertFalse(viewModel.estado.value.dialogoEliminar)
        assertEquals(0, repositorio.llamadasEliminar)

        viewModel.onEliminarClick()
        viewModel.confirmarEliminar()
        runCurrent()

        assertEquals(1, repositorio.llamadasEliminar)
        assertFalse(viewModel.estado.value.dialogoEliminar)
        assertFalse(viewModel.estado.value.eliminando)
        assertNull(viewModel.estado.value.articulo)
        assertEquals(
            DetalleProductoEvento.VolverAInventario,
            viewModel.eventos.first()
        )
    }

    @Test
    fun `eliminar un producto ya eliminado avisa y vuelve a inventario`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val original = articulo("a1", dias = 2, cantidad = 2)
        val repositorio = RepositorioFalso(
            resultadoObtener = ApiResult.Exito(original),
            resultadoEliminar = error(CodigoError.ARTICULO_NO_ENCONTRADO, statusCode = 404)
        )
        val viewModel = crearViewModel(repositorio)
        viewModel.alEntrar("a1")
        runCurrent()

        viewModel.onEliminarClick()
        viewModel.confirmarEliminar()
        runCurrent()

        assertEquals(
            DetalleProductoEvento.MostrarSnackbar(R.string.error_articulo_no_encontrado),
            viewModel.eventos.first()
        )
        assertEquals(
            DetalleProductoEvento.VolverAInventario,
            viewModel.eventos.first()
        )
        assertFalse(viewModel.estado.value.eliminando)
    }

    @Test
    fun `sin hogar lleva a bienvenida y no autenticado a login`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val repositorioSinHogar = RepositorioFalso(
            resultadoObtener = error(CodigoError.SIN_HOGAR, statusCode = 403)
        )
        val viewModelSinHogar = crearViewModel(repositorioSinHogar)
        viewModelSinHogar.alEntrar("a1")
        runCurrent()
        assertEquals(
            DetalleProductoEvento.IrABienvenidaHogar,
            viewModelSinHogar.eventos.first()
        )

        val repositorioNoAuth = RepositorioFalso(
            resultadoObtener = error(CodigoError.NO_AUTENTICADO, statusCode = 401)
        )
        val sesion = crearSesion()
        val viewModelNoAuth = crearViewModel(repositorioNoAuth, sesion)
        viewModelNoAuth.alEntrar("a1")
        runCurrent()
        assertEquals(DetalleProductoEvento.IrALogin, viewModelNoAuth.eventos.first())
        assertEquals(SessionManager.Estado.SinSesion, sesion.estado.value)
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
    ): DetalleProductoViewModel = DetalleProductoViewModel(
        repositorio = repositorio,
        sessionManager = sesion ?: crearSesion(),
        clock = reloj
    )

    private fun articulo(id: String, dias: Int, cantidad: Int = 1): Articulo = Articulo(
        id = id,
        nombre = "Producto $id",
        fechaVencimiento = LocalDate.of(2026, 12, 20).plusDays(dias.toLong()),
        cantidad = cantidad,
        categoria = Categoria.OTROS,
        hogarId = "h1",
        nombreIngles = null
    )

    private class RepositorioFalso(
        var resultadoObtener: ApiResult<Articulo> = error(CodigoError.ERROR_INTERNO),
        var resultadoRestar: ApiResult<Articulo>? = null,
        var resultadoEliminar: ApiResult<Unit>? = null
    ) : InventarioRepositorio {
        override val revision: StateFlow<Int> = MutableStateFlow(0)
        var llamadasObtener = 0
            private set
        var llamadasRestar = 0
            private set
        var llamadasEliminar = 0
            private set
        var ultimoIdConsultado: String? = null
            private set
        var ultimaCantidadRestada: Int? = null
            private set

        override suspend fun obtenerInventario(): ApiResult<List<Articulo>> =
            ApiResult.Exito(emptyList())

        override suspend fun obtenerArticulo(articuloId: String): ApiResult<Articulo> {
            llamadasObtener++
            ultimoIdConsultado = articuloId
            return resultadoObtener
        }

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
        ): ApiResult<Articulo> {
            llamadasRestar++
            ultimaCantidadRestada = cantidad
            return resultadoRestar ?: error(CodigoError.ERROR_INTERNO)
        }

        override suspend fun actualizarArticulo(
            articuloId: String,
            cambios: CambiosArticulo
        ): ApiResult<Articulo> = error(CodigoError.ERROR_INTERNO)

        override suspend fun eliminarArticulo(articuloId: String): ApiResult<Unit> {
            llamadasEliminar++
            return resultadoEliminar ?: error(CodigoError.ERROR_INTERNO)
        }
    }
}

private fun error(codigo: CodigoError, statusCode: Int = 0): ApiResult.Error =
    ApiResult.Error(ApiError(statusCode = statusCode, codigo = codigo, mensaje = "error"))
