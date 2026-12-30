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
class InventarioViewModelTest {
    private val reloj = Clock.fixed(
        Instant.parse("2026-12-20T12:00:00Z"),
        ZoneId.of("America/Santiago")
    )

    @After
    fun limpiar() {
        Dispatchers.resetMain()
    }

    @Test
    fun `carga inicial agrupa por secciones y cuenta cada filtro`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val repositorio = InventarioRepositorioFalso(
            resultadoInventario = ApiResult.Exito(
                listOf(
                    articulo("vencido", dias = -1, cantidad = 1),
                    articulo("hoy", dias = 0, cantidad = 2),
                    articulo("proximo", dias = 10, cantidad = 3),
                    articulo("casi", dias = 11, cantidad = 4),
                    articulo("lejos", dias = 60, cantidad = 5)
                )
            )
        )
        val viewModel = crearViewModel(repositorio)

        viewModel.alVolver()
        runCurrent()

        val estado = viewModel.estado.value
        assertFalse(estado.cargandoInicial)
        assertEquals(LocalDate.of(2026, 12, 20), estado.hoy)
        assertEquals(1, estado.conteoVencidos)
        assertEquals(2, estado.conteoProximos)
        assertEquals(2, estado.conteoMasAdelante)
        assertEquals(5, estado.articulos.size)
        assertEquals(
            listOf(SeccionInventario.VENCIDOS, SeccionInventario.PROXIMOS, SeccionInventario.MAS_ADELANTE),
            estado.seccionesTodos.map { it.seccion }
        )
        assertEquals(listOf("vencido"), estado.seccionesTodos[0].articulos.map { it.articulo.id })
        assertEquals(
            listOf("hoy", "proximo"),
            estado.seccionesTodos[1].articulos.map { it.articulo.id }
        )
        assertEquals(
            listOf("casi", "lejos"),
            estado.seccionesTodos[2].articulos.map { it.articulo.id }
        )
        assertEquals(listOf(-1, 0, 10, 11, 60), estado.articulosConDias.map { it.dias })

        viewModel.seleccionarFiltro(FiltroInventario.VENCIDOS)
        assertEquals(listOf("vencido"), viewModel.estado.value.articulosFiltrados.map { it.articulo.id })

        viewModel.seleccionarFiltro(FiltroInventario.PROXIMOS)
        assertEquals(
            listOf("hoy", "proximo"),
            viewModel.estado.value.articulosFiltrados.map { it.articulo.id }
        )

        viewModel.seleccionarFiltro(FiltroInventario.MAS_ADELANTE)
        assertEquals(
            listOf("casi", "lejos"),
            viewModel.estado.value.articulosFiltrados.map { it.articulo.id }
        )

        viewModel.seleccionarFiltro(FiltroInventario.TODOS)
        assertEquals(5, viewModel.estado.value.articulosFiltrados.size)
    }

    @Test
    fun `error inicial muestra error a pantalla completa y reintentar recarga`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val repositorio = InventarioRepositorioFalso(
            resultadoInventario = error(CodigoError.SIN_CONEXION)
        )
        val viewModel = crearViewModel(repositorio)

        viewModel.alVolver()
        runCurrent()

        assertFalse(viewModel.estado.value.cargandoInicial)
        assertEquals(
            MensajeError.Recurso(R.string.error_sin_conexion),
            viewModel.estado.value.errorCarga
        )
        assertTrue(viewModel.estado.value.articulos.isEmpty())

        repositorio.resultadoInventario = ApiResult.Exito(listOf(articulo("a1", dias = 2)))
        viewModel.reintentar()
        runCurrent()

        assertNull(viewModel.estado.value.errorCarga)
        assertEquals(listOf("a1"), viewModel.estado.value.articulos.map { it.id })
        assertEquals(2, repositorio.llamadasInventario)
    }

    @Test
    fun `refrescar con datos conserva el contenido y avisa por snackbar`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val repositorio = InventarioRepositorioFalso(
            resultadoInventario = ApiResult.Exito(listOf(articulo("a1", dias = 2)))
        )
        val viewModel = crearViewModel(repositorio)
        viewModel.alVolver()
        runCurrent()

        repositorio.resultadoInventario = error(CodigoError.SIN_CONEXION)
        viewModel.alVolver()
        runCurrent()

        assertEquals(listOf("a1"), viewModel.estado.value.articulos.map { it.id })
        assertNull(viewModel.estado.value.errorCarga)
        assertEquals(
            InventarioEvento.MostrarSnackbar(R.string.error_sin_conexion),
            viewModel.eventos.first()
        )
    }

    @Test
    fun `sin hogar lleva a bienvenida de hogar`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val repositorio = InventarioRepositorioFalso(
            resultadoInventario = error(CodigoError.SIN_HOGAR, statusCode = 403)
        )
        val viewModel = crearViewModel(repositorio)

        viewModel.alVolver()
        runCurrent()

        assertEquals(InventarioEvento.IrABienvenidaHogar, viewModel.eventos.first())
        assertFalse(viewModel.estado.value.cargandoInicial)
    }

    @Test
    fun `no autenticado cierra sesion y lleva a login`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val repositorio = InventarioRepositorioFalso(
            resultadoInventario = error(CodigoError.NO_AUTENTICADO, statusCode = 401)
        )
        val sesion = crearSesion()
        val viewModel = crearViewModel(repositorio, sesion)

        viewModel.alVolver()
        runCurrent()

        assertEquals(InventarioEvento.IrALogin, viewModel.eventos.first())
        assertEquals(SessionManager.Estado.SinSesion, sesion.estado.value)
    }

    @Test
    fun `lista vacia no muestra error`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val repositorio = InventarioRepositorioFalso()
        val viewModel = crearViewModel(repositorio)

        viewModel.alVolver()
        runCurrent()

        val estado = viewModel.estado.value
        assertFalse(estado.cargandoInicial)
        assertNull(estado.errorCarga)
        assertTrue(estado.articulos.isEmpty())
        assertTrue(estado.seccionesTodos.isEmpty())
    }

    @Test
    fun `al volver durante la carga inicial no duplica la llamada`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val compuerta = CompletableDeferred<Unit>()
        val repositorio = InventarioRepositorioFalso(compuerta = compuerta)
        val viewModel = crearViewModel(repositorio)

        viewModel.alVolver()
        runCurrent()
        viewModel.alVolver()
        runCurrent()

        assertEquals(1, repositorio.llamadasInventario)

        compuerta.complete(Unit)
        runCurrent()
        assertFalse(viewModel.estado.value.cargandoInicial)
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
    ): InventarioViewModel = InventarioViewModel(
        repositorio = repositorio,
        sessionManager = sesion ?: crearSesion(),
        clock = reloj
    )

    private fun articulo(
        id: String,
        dias: Int,
        cantidad: Int = 1
    ): Articulo = Articulo(
        id = id,
        nombre = "Producto $id",
        fechaVencimiento = LocalDate.of(2026, 12, 20).plusDays(dias.toLong()),
        cantidad = cantidad,
        categoria = Categoria.OTROS,
        hogarId = "h1",
        nombreIngles = null
    )

    private class InventarioRepositorioFalso(
        var resultadoInventario: ApiResult<List<Articulo>> = ApiResult.Exito(emptyList()),
        var resultadoCrear: ApiResult<Articulo>? = null,
        var resultadoRestar: ApiResult<Articulo>? = null,
        private val compuerta: CompletableDeferred<Unit>? = null
    ) : InventarioRepositorio {
        override val revision: StateFlow<Int> = MutableStateFlow(0)
        var llamadasInventario = 0
            private set
        var llamadasCrear = 0
            private set
        var llamadasRestar = 0
            private set

        override suspend fun obtenerInventario(): ApiResult<List<Articulo>> {
            llamadasInventario++
            compuerta?.await()
            return resultadoInventario
        }

        override suspend fun crearArticulo(
            nombre: String,
            fechaVencimiento: LocalDate,
            cantidad: Int,
            categoria: Categoria,
            nombreIngles: String?
        ): ApiResult<Articulo> {
            llamadasCrear++
            return resultadoCrear ?: error(CodigoError.ERROR_INTERNO)
        }

        override suspend fun restarCantidad(articuloId: String, cantidad: Int): ApiResult<Articulo> {
            llamadasRestar++
            return resultadoRestar ?: error(CodigoError.ERROR_INTERNO)
        }
    }
}

private fun error(codigo: CodigoError, statusCode: Int = 0): ApiResult.Error = ApiResult.Error(
    ApiError(statusCode = statusCode, codigo = codigo, mensaje = "error")
)
