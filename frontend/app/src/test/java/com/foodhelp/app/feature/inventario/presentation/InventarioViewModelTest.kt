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
            listOf(
                SeccionInventario.VENCIDOS,
                SeccionInventario.PROXIMOS,
                SeccionInventario.MAS_ADELANTE
            ),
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
        assertEquals(
            listOf("vencido"),
            viewModel.estado.value.articulosFiltrados.map {
                it.articulo.id
            }
        )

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

    @Test
    fun `restar actualiza la cantidad del articulo`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val original = articulo("a1", dias = 2, cantidad = 2)
        val repositorio = InventarioRepositorioFalso(
            resultadoInventario = ApiResult.Exito(listOf(original))
        )
        repositorio.resultadoRestar = ApiResult.Exito(original.copy(cantidad = 1))
        val viewModel = crearViewModel(repositorio)
        viewModel.alVolver()
        runCurrent()

        viewModel.onRestar(original)
        runCurrent()

        assertEquals(1, repositorio.llamadasRestar)
        assertEquals(1, viewModel.estado.value.articulos.first().cantidad)
        assertNull(viewModel.estado.value.dialogoUltimaUnidad)
        assertTrue(viewModel.estado.value.restaurando.isEmpty())
    }

    @Test
    fun `restar ultima unidad pide confirmacion y con cantidad cero quita la fila`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val original = articulo("a1", dias = 2, cantidad = 1)
        val repositorio = InventarioRepositorioFalso(
            resultadoInventario = ApiResult.Exito(listOf(original))
        )
        repositorio.resultadoRestar = ApiResult.Exito(original.copy(cantidad = 0))
        val viewModel = crearViewModel(repositorio)
        viewModel.alVolver()
        runCurrent()

        viewModel.onRestar(original)
        runCurrent()
        assertEquals(original, viewModel.estado.value.dialogoUltimaUnidad)
        assertEquals(0, repositorio.llamadasRestar)

        viewModel.cancelarRestarUltima()
        assertNull(viewModel.estado.value.dialogoUltimaUnidad)
        assertEquals(0, repositorio.llamadasRestar)

        viewModel.onRestar(original)
        viewModel.confirmarRestarUltima()
        runCurrent()

        assertEquals(1, repositorio.llamadasRestar)
        assertNull(viewModel.estado.value.dialogoUltimaUnidad)
        assertTrue(viewModel.estado.value.articulos.isEmpty())
        assertTrue(viewModel.estado.value.restaurando.isEmpty())
    }

    @Test
    fun `restar bloquea la fila mientras responde`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val compuerta = CompletableDeferred<Unit>()
        val original = articulo("a1", dias = 2, cantidad = 2)
        val repositorio = InventarioRepositorioFalso(
            resultadoInventario = ApiResult.Exito(listOf(original)),
            compuertaRestar = compuerta
        )
        repositorio.resultadoRestar = ApiResult.Exito(original.copy(cantidad = 1))
        val viewModel = crearViewModel(repositorio)
        viewModel.alVolver()
        runCurrent()

        viewModel.onRestar(original)
        runCurrent()
        assertTrue("a1" in viewModel.estado.value.restaurando)

        viewModel.onRestar(original)
        runCurrent()
        assertEquals(1, repositorio.llamadasRestar)

        compuerta.complete(Unit)
        runCurrent()
        assertTrue(viewModel.estado.value.restaurando.isEmpty())
        assertEquals(1, viewModel.estado.value.articulos.first().cantidad)
    }

    @Test
    fun `cantidad insuficiente avisa y recarga el inventario`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val original = articulo("a1", dias = 2, cantidad = 3)
        val repositorio = InventarioRepositorioFalso(
            resultadoInventario = ApiResult.Exito(listOf(original))
        )
        repositorio.resultadoRestar = error(CodigoError.CANTIDAD_INSUFICIENTE, statusCode = 400)
        val viewModel = crearViewModel(repositorio)
        viewModel.alVolver()
        runCurrent()

        repositorio.resultadoInventario = ApiResult.Exito(listOf(original.copy(cantidad = 2)))
        viewModel.onRestar(original)
        runCurrent()

        assertEquals(
            InventarioEvento.MostrarSnackbar(R.string.error_cantidad_insuficiente),
            viewModel.eventos.first()
        )
        assertEquals(2, repositorio.llamadasInventario)
        assertEquals(2, viewModel.estado.value.articulos.first().cantidad)
    }

    @Test
    fun `articulo no encontrado avisa y recarga el inventario`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val original = articulo("a1", dias = 2, cantidad = 2)
        val repositorio = InventarioRepositorioFalso(
            resultadoInventario = ApiResult.Exito(listOf(original))
        )
        repositorio.resultadoRestar = error(CodigoError.ARTICULO_NO_ENCONTRADO, statusCode = 404)
        val viewModel = crearViewModel(repositorio)
        viewModel.alVolver()
        runCurrent()

        repositorio.resultadoInventario = ApiResult.Exito(emptyList())
        viewModel.onRestar(original)
        runCurrent()

        assertEquals(
            InventarioEvento.MostrarSnackbar(R.string.error_articulo_no_encontrado),
            viewModel.eventos.first()
        )
        assertEquals(2, repositorio.llamadasInventario)
        assertTrue(viewModel.estado.value.articulos.isEmpty())
    }

    @Test
    fun `error de red al restar conserva la fila y avisa`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val original = articulo("a1", dias = 2, cantidad = 2)
        val repositorio = InventarioRepositorioFalso(
            resultadoInventario = ApiResult.Exito(listOf(original))
        )
        repositorio.resultadoRestar = error(CodigoError.SIN_CONEXION)
        val viewModel = crearViewModel(repositorio)
        viewModel.alVolver()
        runCurrent()

        viewModel.onRestar(original)
        runCurrent()

        assertEquals(
            InventarioEvento.MostrarSnackbar(R.string.error_sin_conexion),
            viewModel.eventos.first()
        )
        assertEquals(1, repositorio.llamadasInventario)
        assertEquals(2, viewModel.estado.value.articulos.first().cantidad)
        assertTrue(viewModel.estado.value.restaurando.isEmpty())
    }

    @Test
    fun `abrir agregar usa hoy de santiago y valores por defecto`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val viewModel = crearViewModel(InventarioRepositorioFalso())

        viewModel.abrirAgregar()

        val agregar = viewModel.estado.value.agregar
        assertTrue(agregar.visible)
        assertEquals(LocalDate.of(2026, 12, 20), agregar.fechaVencimiento)
        assertEquals("1", agregar.cantidad)
        assertEquals(Categoria.OTROS, agregar.categoria)
        assertEquals("", agregar.nombre)
        assertEquals(LocalDate.of(2026, 12, 20), viewModel.estado.value.hoy)
    }

    @Test
    fun `fechas rapidas parten de hoy y suman dias semanas y mes`() {
        val opciones = opcionesFechaRapida(LocalDate.of(2026, 12, 20))

        assertEquals(
            listOf(
                LocalDate.of(2026, 12, 20),
                LocalDate.of(2026, 12, 23),
                LocalDate.of(2026, 12, 27),
                LocalDate.of(2027, 1, 20)
            ),
            opciones.map { it.fecha }
        )
        assertEquals(
            listOf(
                R.string.agregar_fecha_hoy,
                R.string.agregar_fecha_tres_dias,
                R.string.agregar_fecha_semana,
                R.string.agregar_fecha_mes
            ),
            opciones.map { it.etiqueta }
        )
    }

    @Test
    fun `guardar inserta reordena y cierra la hoja`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val existente = Articulo(
            id = "b",
            nombre = "Pan",
            fechaVencimiento = LocalDate.of(2026, 12, 21),
            cantidad = 1,
            categoria = Categoria.PANADERIA,
            hogarId = "h1",
            nombreIngles = null
        )
        val creado = Articulo(
            id = "a",
            nombre = "Arroz",
            fechaVencimiento = LocalDate.of(2026, 12, 21),
            cantidad = 2,
            categoria = Categoria.DESPENSA,
            hogarId = "h1",
            nombreIngles = "rice"
        )
        val repositorio = InventarioRepositorioFalso(
            resultadoInventario = ApiResult.Exito(listOf(existente))
        )
        repositorio.resultadoCrear = ApiResult.Exito(creado)
        val viewModel = crearViewModel(repositorio)
        viewModel.alVolver()
        runCurrent()

        viewModel.abrirAgregar()
        viewModel.onAgregarNombreChange("  Arroz  ")
        viewModel.onAgregarCantidadChange("2")
        viewModel.onAgregarFechaSeleccionada(LocalDate.of(2026, 12, 21))
        viewModel.onAgregarCategoriaChange(Categoria.DESPENSA)
        viewModel.onAgregarNombreInglesChange("  rice  ")
        viewModel.guardarProducto(false)
        runCurrent()

        assertEquals(1, repositorio.llamadasCrear)
        assertEquals("Arroz", repositorio.ultimoNombre)
        assertEquals(LocalDate.of(2026, 12, 21), repositorio.ultimaFecha)
        assertEquals(2, repositorio.ultimaCantidad)
        assertEquals(Categoria.DESPENSA, repositorio.ultimaCategoria)
        assertEquals("rice", repositorio.ultimoNombreIngles)
        assertEquals(listOf("a", "b"), viewModel.estado.value.articulos.map { it.id })
        assertFalse(viewModel.estado.value.agregar.visible)
    }

    @Test
    fun `guardar y agregar otro limpia nombre y cantidad y conserva fecha y categoria`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val creado = articulo("nuevo", dias = 5, cantidad = 2)
        val repositorio = InventarioRepositorioFalso()
        repositorio.resultadoCrear = ApiResult.Exito(creado)
        val viewModel = crearViewModel(repositorio)
        viewModel.alVolver()
        runCurrent()

        viewModel.abrirAgregar()
        viewModel.onAgregarNombreChange("Leche")
        viewModel.onAgregarCantidadChange("2")
        viewModel.onAgregarFechaSeleccionada(LocalDate.of(2026, 12, 25))
        viewModel.onAgregarCategoriaChange(Categoria.LACTEOS)
        viewModel.onAgregarNombreInglesChange("milk")
        viewModel.alternarMasOpcionesAgregar()
        viewModel.guardarProducto(true)
        runCurrent()

        val agregar = viewModel.estado.value.agregar
        assertTrue(agregar.visible)
        assertEquals("", agregar.nombre)
        assertEquals("1", agregar.cantidad)
        assertEquals("", agregar.nombreIngles)
        assertEquals(LocalDate.of(2026, 12, 25), agregar.fechaVencimiento)
        assertEquals(Categoria.LACTEOS, agregar.categoria)
        assertTrue(agregar.masOpciones)
        assertFalse(agregar.guardando)
        assertEquals(listOf("nuevo"), viewModel.estado.value.articulos.map { it.id })
    }

    @Test
    fun `validacion local valida nombre cantidad y fecha`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val repositorio = InventarioRepositorioFalso()
        val viewModel = crearViewModel(repositorio)
        viewModel.abrirAgregar()

        viewModel.onAgregarNombreChange("   ")
        viewModel.onAgregarCantidadChange("0")
        viewModel.onAgregarFechaSeleccionada(LocalDate.of(2026, 12, 19))
        viewModel.guardarProducto(false)
        runCurrent()

        val agregar = viewModel.estado.value.agregar
        assertEquals(0, repositorio.llamadasCrear)
        assertEquals(
            MensajeError.Recurso(R.string.agregar_error_nombre_obligatorio),
            agregar.errorNombre
        )
        assertEquals(
            MensajeError.Recurso(R.string.agregar_error_cantidad_invalida),
            agregar.errorCantidad
        )
        assertEquals(
            MensajeError.Recurso(R.string.error_fecha_vencimiento_pasada),
            agregar.errorFecha
        )
        assertTrue(agregar.visible)
    }

    @Test
    fun `fecha pasada del servidor marca la fecha y recalcula hoy`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val relojMutable = RelojMutable(Instant.parse("2026-12-20T12:00:00Z"))
        val repositorio = InventarioRepositorioFalso()
        repositorio.resultadoCrear = error(
            CodigoError.FECHA_VENCIMIENTO_PASADA,
            statusCode = 400
        )
        repositorio.alCrear = {
            relojMutable.instante = Instant.parse("2026-12-21T12:00:00Z")
        }
        val viewModel = InventarioViewModel(repositorio, crearSesion(), relojMutable)
        viewModel.alVolver()
        runCurrent()
        viewModel.abrirAgregar()

        viewModel.onAgregarNombreChange("Leche")
        viewModel.guardarProducto(false)
        runCurrent()

        val agregar = viewModel.estado.value.agregar
        assertEquals(LocalDate.of(2026, 12, 21), viewModel.estado.value.hoy)
        assertEquals(
            MensajeError.Recurso(R.string.error_fecha_vencimiento_pasada),
            agregar.errorFecha
        )
        assertEquals("Leche", agregar.nombre)
        assertTrue(agregar.visible)
        assertFalse(agregar.guardando)
    }

    @Test
    fun `fallo de red al guardar conserva lo escrito`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val repositorio = InventarioRepositorioFalso()
        repositorio.resultadoCrear = error(CodigoError.SIN_CONEXION)
        val viewModel = crearViewModel(repositorio)
        viewModel.alVolver()
        runCurrent()

        viewModel.abrirAgregar()
        viewModel.onAgregarNombreChange("Leche")
        viewModel.onAgregarCantidadChange("3")
        viewModel.onAgregarFechaSeleccionada(LocalDate.of(2026, 12, 25))
        viewModel.onAgregarCategoriaChange(Categoria.LACTEOS)
        viewModel.onAgregarNombreInglesChange("milk")
        viewModel.alternarMasOpcionesAgregar()
        viewModel.guardarProducto(false)
        runCurrent()

        val agregar = viewModel.estado.value.agregar
        assertTrue(agregar.visible)
        assertEquals("Leche", agregar.nombre)
        assertEquals("3", agregar.cantidad)
        assertEquals(LocalDate.of(2026, 12, 25), agregar.fechaVencimiento)
        assertEquals(Categoria.LACTEOS, agregar.categoria)
        assertEquals("milk", agregar.nombreIngles)
        assertTrue(agregar.masOpciones)
        assertEquals(
            MensajeError.Recurso(R.string.error_sin_conexion),
            agregar.errorGeneral
        )
        assertFalse(agregar.guardando)
    }

    @Test
    fun `validacion del servidor muestra errores por campo`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val repositorio = InventarioRepositorioFalso()
        repositorio.resultadoCrear = error(
            CodigoError.VALIDACION,
            statusCode = 400,
            campos = mapOf("nombre" to "Nombre malo", "cantidad" to "Cantidad mala")
        )
        val viewModel = crearViewModel(repositorio)
        viewModel.alVolver()
        runCurrent()
        viewModel.abrirAgregar()

        viewModel.onAgregarNombreChange("Leche")
        viewModel.guardarProducto(false)
        runCurrent()

        val agregar = viewModel.estado.value.agregar
        assertEquals(MensajeError.Texto("Nombre malo"), agregar.errorNombre)
        assertEquals(MensajeError.Texto("Cantidad mala"), agregar.errorCantidad)
        assertTrue(agregar.visible)
    }

    @Test
    fun `validacion del servidor con campo desconocido avisa por snackbar`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val repositorio = InventarioRepositorioFalso()
        repositorio.resultadoCrear = error(
            CodigoError.VALIDACION,
            statusCode = 400,
            campos = mapOf("raro" to "No esperado")
        )
        val viewModel = crearViewModel(repositorio)
        viewModel.alVolver()
        runCurrent()
        viewModel.abrirAgregar()

        viewModel.onAgregarNombreChange("Leche")
        viewModel.guardarProducto(false)
        runCurrent()

        assertEquals(
            InventarioEvento.MostrarSnackbar(R.string.error_generico),
            viewModel.eventos.first()
        )
        assertTrue(viewModel.estado.value.agregar.visible)
    }

    @Test
    fun `doble envio bloquea y cierra la hoja al terminar`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val compuerta = CompletableDeferred<Unit>()
        val repositorio = InventarioRepositorioFalso(compuertaCrear = compuerta)
        repositorio.resultadoCrear = ApiResult.Exito(articulo("a1", dias = 2, cantidad = 1))
        val viewModel = crearViewModel(repositorio)
        viewModel.alVolver()
        runCurrent()
        viewModel.abrirAgregar()
        viewModel.onAgregarNombreChange("Leche")

        viewModel.guardarProducto(false)
        runCurrent()
        assertTrue(viewModel.estado.value.agregar.guardando)

        viewModel.guardarProducto(false)
        runCurrent()
        assertEquals(1, repositorio.llamadasCrear)

        compuerta.complete(Unit)
        runCurrent()
        assertFalse(viewModel.estado.value.agregar.visible)
        assertFalse(viewModel.estado.value.agregar.guardando)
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

    private fun articulo(id: String, dias: Int, cantidad: Int = 1): Articulo = Articulo(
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
        private val compuerta: CompletableDeferred<Unit>? = null,
        private val compuertaRestar: CompletableDeferred<Unit>? = null,
        private val compuertaCrear: CompletableDeferred<Unit>? = null
    ) : InventarioRepositorio {
        override val revision: StateFlow<Int> = MutableStateFlow(0)
        var llamadasInventario = 0
            private set
        var llamadasCrear = 0
            private set
        var llamadasRestar = 0
            private set
        var alCrear: (() -> Unit)? = null
        var ultimoNombre: String? = null
            private set
        var ultimaFecha: LocalDate? = null
            private set
        var ultimaCantidad: Int? = null
            private set
        var ultimaCategoria: Categoria? = null
            private set
        var ultimoNombreIngles: String? = null
            private set

        override suspend fun obtenerInventario(): ApiResult<List<Articulo>> {
            llamadasInventario++
            compuerta?.await()
            return resultadoInventario
        }

        override suspend fun obtenerArticulo(articuloId: String): ApiResult<Articulo> =
            error(CodigoError.ERROR_INTERNO)

        override suspend fun crearArticulo(
            nombre: String,
            fechaVencimiento: LocalDate,
            cantidad: Int,
            categoria: Categoria,
            nombreIngles: String?
        ): ApiResult<Articulo> {
            llamadasCrear++
            ultimoNombre = nombre
            ultimaFecha = fechaVencimiento
            ultimaCantidad = cantidad
            ultimaCategoria = categoria
            ultimoNombreIngles = nombreIngles
            alCrear?.invoke()
            compuertaCrear?.await()
            return resultadoCrear ?: error(CodigoError.ERROR_INTERNO)
        }

        override suspend fun restarCantidad(
            articuloId: String,
            cantidad: Int
        ): ApiResult<Articulo> {
            llamadasRestar++
            compuertaRestar?.await()
            return resultadoRestar ?: error(CodigoError.ERROR_INTERNO)
        }

        override suspend fun actualizarArticulo(
            articuloId: String,
            cambios: CambiosArticulo
        ): ApiResult<Articulo> = error(CodigoError.ERROR_INTERNO)

        override suspend fun eliminarArticulo(articuloId: String): ApiResult<Unit> =
            error(CodigoError.ERROR_INTERNO)
    }
}

private fun error(
    codigo: CodigoError,
    statusCode: Int = 0,
    campos: Map<String, String> = emptyMap()
): ApiResult.Error = ApiResult.Error(
    ApiError(statusCode = statusCode, codigo = codigo, mensaje = "error", campos = campos)
)

private class RelojMutable(
    var instante: Instant,
    private val zona: ZoneId = ZoneId.of("America/Santiago")
) : Clock() {
    override fun getZone(): ZoneId = zona

    override fun withZone(zone: ZoneId): Clock = RelojMutable(instante, zone)

    override fun instant(): Instant = instante
}
