package com.foodhelp.app.feature.recetas.presentation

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
import com.foodhelp.app.feature.recetas.data.RecetasRepositorio
import com.foodhelp.app.feature.recetas.domain.RecetaDetalle
import com.foodhelp.app.feature.recetas.domain.RecetaSugerida
import java.time.LocalDate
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
class RecetasViewModelTest {
    @After
    fun limpiar() {
        Dispatchers.resetMain()
    }

    @Test
    fun `carga inicial muestra las sugerencias`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val repositorio = RecetasRepositorioFalso()
        repositorio.responderSugerencias = { _, _ ->
            ApiResult.Exito(listOf(receta(716429, faltan = 1), receta(123, faltan = 0)))
        }
        val viewModel = crearViewModel(repositorio)

        viewModel.alVolver()
        runCurrent()

        val estado = viewModel.estado.value
        assertFalse(estado.cargandoInicial)
        assertFalse(estado.inventarioVacio)
        assertNull(estado.errorCarga)
        assertEquals(listOf(716429, 123), estado.sugerencias.map { it.id })
        assertEquals(listOf(0 to false), repositorio.consultas)
    }

    @Test
    fun `inventario vacio muestra el estado vacio de recetas`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val repositorio = RecetasRepositorioFalso()
        repositorio.responderSugerencias = { _, _ ->
            error(CodigoError.INVENTARIO_VACIO)
        }
        val viewModel = crearViewModel(repositorio)

        viewModel.alVolver()
        runCurrent()

        val estado = viewModel.estado.value
        assertFalse(estado.cargandoInicial)
        assertTrue(estado.inventarioVacio)
        assertTrue(estado.sugerencias.isEmpty())
        assertNull(estado.errorCarga)
    }

    @Test
    fun `inventario vacio se recupera cuando cambia la revision`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val inventario = InventarioRepositorioFalso()
        val repositorio = RecetasRepositorioFalso()
        repositorio.responderSugerencias = { revision, _ ->
            if (revision == 0) {
                error(CodigoError.INVENTARIO_VACIO)
            } else {
                ApiResult.Exito(listOf(receta(1, faltan = 0)))
            }
        }
        val viewModel = crearViewModel(repositorio, inventario = inventario)
        viewModel.alVolver()
        runCurrent()
        assertTrue(viewModel.estado.value.inventarioVacio)

        inventario.subirRevision()
        viewModel.alVolver()
        runCurrent()

        val estado = viewModel.estado.value
        assertFalse(estado.inventarioVacio)
        assertEquals(listOf(1), estado.sugerencias.map { it.id })
        assertEquals(listOf(0 to false, 1 to true), repositorio.consultas)
    }

    @Test
    fun `lista vacia con doscientos queda vacia y reintentar vuelve a consultar`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val repositorio = RecetasRepositorioFalso()
        var primera = true
        repositorio.responderSugerencias = { _, _ ->
            if (primera) {
                primera = false
                ApiResult.Exito(emptyList())
            } else {
                ApiResult.Exito(listOf(receta(1, faltan = 0)))
            }
        }
        val viewModel = crearViewModel(repositorio)
        viewModel.alVolver()
        runCurrent()

        assertFalse(viewModel.estado.value.inventarioVacio)
        assertNull(viewModel.estado.value.errorCarga)
        assertTrue(viewModel.estado.value.sugerencias.isEmpty())

        viewModel.reintentar()
        runCurrent()

        assertEquals(listOf(1), viewModel.estado.value.sugerencias.map { it.id })
        assertEquals(listOf(0 to false, 0 to true), repositorio.consultas)
    }

    @Test
    fun `proveedor no disponible muestra error y reintentar recarga`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val repositorio = RecetasRepositorioFalso()
        var fallar = true
        repositorio.responderSugerencias = { _, _ ->
            if (fallar) {
                error(CodigoError.SERVICIO_EXTERNO_NO_DISPONIBLE, statusCode = 502)
            } else {
                ApiResult.Exito(listOf(receta(1, faltan = 0)))
            }
        }
        val viewModel = crearViewModel(repositorio)
        viewModel.alVolver()
        runCurrent()

        assertEquals(
            MensajeError.Recurso(R.string.error_recetas_no_disponible),
            viewModel.estado.value.errorCarga
        )
        assertFalse(viewModel.estado.value.inventarioVacio)

        fallar = false
        viewModel.reintentar()
        runCurrent()

        assertNull(viewModel.estado.value.errorCarga)
        assertEquals(listOf(1), viewModel.estado.value.sugerencias.map { it.id })
        assertEquals(listOf(0 to false, 0 to true), repositorio.consultas)
    }

    @Test
    fun `la revision del inventario invalida las sugerencias y la misma revision no`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val inventario = InventarioRepositorioFalso()
        val repositorio = RecetasRepositorioFalso()
        repositorio.responderSugerencias = { revision, _ ->
            ApiResult.Exito(listOf(receta(1 + revision, faltan = 0)))
        }
        val viewModel = crearViewModel(repositorio, inventario = inventario)
        viewModel.alVolver()
        runCurrent()
        viewModel.alVolver()
        runCurrent()

        assertEquals(listOf(0 to false), repositorio.consultas)

        inventario.subirRevision()
        viewModel.alVolver()
        runCurrent()

        assertEquals(listOf(0 to false, 1 to true), repositorio.consultas)
        assertEquals(listOf(2), viewModel.estado.value.sugerencias.map { it.id })
    }

    @Test
    fun `refrescar fuerza la consulta y conserva la lista si falla`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val repositorio = RecetasRepositorioFalso()
        var fallar = false
        repositorio.responderSugerencias = { _, _ ->
            if (fallar) {
                error(CodigoError.SIN_CONEXION)
            } else {
                ApiResult.Exito(listOf(receta(1, faltan = 0)))
            }
        }
        val viewModel = crearViewModel(repositorio)
        viewModel.alVolver()
        runCurrent()

        fallar = true
        viewModel.refrescar()
        runCurrent()

        assertEquals(listOf(1), viewModel.estado.value.sugerencias.map { it.id })
        assertNull(viewModel.estado.value.errorCarga)
        assertFalse(viewModel.estado.value.refrescando)
        assertEquals(listOf(0 to false, 0 to true), repositorio.consultas)
        assertEquals(
            RecetasEvento.MostrarSnackbar(R.string.error_sin_conexion),
            viewModel.eventos.first()
        )
    }

    @Test
    fun `sin hogar lleva a bienvenida y no autenticado a login`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val repositorioSinHogar = RecetasRepositorioFalso()
        repositorioSinHogar.responderSugerencias = { _, _ ->
            error(CodigoError.SIN_HOGAR, statusCode = 403)
        }
        val viewModelSinHogar = crearViewModel(repositorioSinHogar)
        viewModelSinHogar.alVolver()
        runCurrent()
        assertEquals(
            RecetasEvento.IrABienvenidaHogar,
            viewModelSinHogar.eventos.first()
        )

        val repositorioNoAuth = RecetasRepositorioFalso()
        repositorioNoAuth.responderSugerencias = { _, _ ->
            error(CodigoError.NO_AUTENTICADO, statusCode = 401)
        }
        val sesion = crearSesion()
        val viewModelNoAuth = crearViewModel(repositorioNoAuth, sesion = sesion)
        viewModelNoAuth.alVolver()
        runCurrent()
        assertEquals(RecetasEvento.IrALogin, viewModelNoAuth.eventos.first())
        assertEquals(SessionManager.Estado.SinSesion, sesion.estado.value)
    }

    @Test
    fun `tocar una receta emite ir al detalle`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val repositorio = RecetasRepositorioFalso()
        val viewModel = crearViewModel(repositorio)

        viewModel.onRecetaClick(receta(716429, faltan = 2))

        assertEquals(RecetasEvento.IrADetalle(716429), viewModel.eventos.first())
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
        repositorio: RecetasRepositorio,
        inventario: InventarioRepositorio = InventarioRepositorioFalso(),
        sesion: SessionManager? = null
    ): RecetasViewModel = RecetasViewModel(
        repositorio = repositorio,
        inventarioRepositorio = inventario,
        sessionManager = sesion ?: crearSesion()
    )

    private fun receta(id: Int, faltan: Int): RecetaSugerida = RecetaSugerida(
        id = id,
        titulo = "Receta $id",
        imagen = null,
        faltanIngredientes = faltan
    )

    private class RecetasRepositorioFalso : RecetasRepositorio {
        var responderSugerencias: (Int, Boolean) -> ApiResult<List<RecetaSugerida>> =
            { _, _ -> ApiResult.Exito(emptyList()) }
        var resultadoReceta: ApiResult<RecetaDetalle> = error(CodigoError.ERROR_INTERNO)
        val consultas = mutableListOf<Pair<Int, Boolean>>()
        var limpiezas = 0
            private set

        override fun limpiarDatosHogar() {
            limpiezas++
        }

        override suspend fun obtenerSugerencias(
            revisionInventario: Int,
            forzar: Boolean
        ): ApiResult<List<RecetaSugerida>> {
            consultas += revisionInventario to forzar
            return responderSugerencias(revisionInventario, forzar)
        }

        override suspend fun obtenerReceta(recetaId: Int): ApiResult<RecetaDetalle> =
            resultadoReceta
    }

    private class InventarioRepositorioFalso : InventarioRepositorio {
        private val _revision = MutableStateFlow(0)
        override val revision: StateFlow<Int> = _revision

        fun subirRevision() {
            _revision.value += 1
        }

        override fun limpiarDatosHogar() = Unit

        override suspend fun obtenerInventario(): ApiResult<List<Articulo>> = noUsado()

        override suspend fun obtenerArticulo(articuloId: String): ApiResult<Articulo> = noUsado()

        override suspend fun crearArticulo(
            nombre: String,
            fechaVencimiento: LocalDate,
            cantidad: Int,
            categoria: Categoria,
            nombreIngles: String?
        ): ApiResult<Articulo> = noUsado()

        override suspend fun restarCantidad(
            articuloId: String,
            cantidad: Int
        ): ApiResult<Articulo> = noUsado()

        override suspend fun actualizarArticulo(
            articuloId: String,
            cambios: CambiosArticulo
        ): ApiResult<Articulo> = noUsado()

        override suspend fun eliminarArticulo(articuloId: String): ApiResult<Unit> = noUsado()

        private fun noUsado(): Nothing = error("no usado en el test")
    }
}

private fun error(codigo: CodigoError, statusCode: Int = 0): ApiResult.Error =
    ApiResult.Error(ApiError(statusCode = statusCode, codigo = codigo, mensaje = "error"))
