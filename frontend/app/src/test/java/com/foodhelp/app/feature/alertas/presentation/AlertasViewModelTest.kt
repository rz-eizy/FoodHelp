package com.foodhelp.app.feature.alertas.presentation

import com.foodhelp.app.R
import com.foodhelp.app.core.network.ApiError
import com.foodhelp.app.core.network.ApiResult
import com.foodhelp.app.core.network.CodigoError
import com.foodhelp.app.core.session.SessionManager
import com.foodhelp.app.core.session.TokenStore
import com.foodhelp.app.core.ui.error.MensajeError
import com.foodhelp.app.feature.alertas.data.AlertasRepositorio
import com.foodhelp.app.feature.alertas.domain.Alerta
import java.time.LocalDate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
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
class AlertasViewModelTest {
    @After
    fun limpiar() {
        Dispatchers.resetMain()
    }

    @Test
    fun `carga inicial trae cincuenta y cargar mas agrega la siguiente pagina`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val primeraPagina = (1..50).map { alerta("al$it", leida = false) }
        val segundaPagina = listOf(alerta("al51", leida = true), alerta("al52", leida = true))
        val repositorio = AlertasRepositorioFalso()
        repositorio.responderObtener = { _, pagina ->
            ApiResult.Exito(if (pagina == 0) primeraPagina else segundaPagina)
        }
        val viewModel = crearViewModel(repositorio)

        viewModel.alVolver()
        runCurrent()

        val estado = viewModel.estado.value
        assertFalse(estado.cargandoInicial)
        assertEquals(50, estado.alertas.size)
        assertTrue(estado.hayMas)
        assertEquals(listOf(null to 0), repositorio.consultas)

        viewModel.cargarMas()
        runCurrent()

        val actualizado = viewModel.estado.value
        assertEquals(52, actualizado.alertas.size)
        assertFalse(actualizado.hayMas)
        assertFalse(actualizado.cargandoMas)
        assertEquals(listOf(null to 0, null to 1), repositorio.consultas)
    }

    @Test
    fun `cada filtro envia leida y recarga desde la primera pagina`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val repositorio = AlertasRepositorioFalso(noLeidasInicial = 3)
        val viewModel = crearViewModel(repositorio)

        viewModel.alVolver()
        runCurrent()
        assertEquals(3, viewModel.estado.value.noLeidas)
        assertEquals(listOf(null to 0), repositorio.consultas)

        viewModel.seleccionarFiltro(FiltroAlertas.NO_LEIDAS)
        runCurrent()
        assertEquals(FiltroAlertas.NO_LEIDAS, viewModel.estado.value.filtro)
        assertEquals(false to 0, repositorio.consultas.last())

        viewModel.seleccionarFiltro(FiltroAlertas.LEIDAS)
        runCurrent()
        assertEquals(true to 0, repositorio.consultas.last())

        viewModel.seleccionarFiltro(FiltroAlertas.TODAS)
        runCurrent()
        assertEquals(null to 0, repositorio.consultas.last())
    }

    @Test
    fun `marcar una alerta la actualiza y baja el contador`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val sinLeer = alerta("al1", leida = false)
        val leida = alerta("al2", leida = true)
        val repositorio = AlertasRepositorioFalso(noLeidasInicial = 1)
        repositorio.responderObtener = { _, _ -> ApiResult.Exito(listOf(sinLeer, leida)) }
        repositorio.resultadoMarcarLeida = ApiResult.Exito(sinLeer.copy(leida = true))
        val viewModel = crearViewModel(repositorio)
        viewModel.alVolver()
        runCurrent()

        viewModel.marcarLeida(sinLeer)
        runCurrent()

        assertEquals(1, repositorio.llamadasMarcarLeida)
        assertEquals(0, viewModel.estado.value.noLeidas)
        assertTrue(viewModel.estado.value.alertas.first { it.id == "al1" }.leida)
        assertTrue(viewModel.estado.value.marcandoLeidas.isEmpty())
    }

    @Test
    fun `marcar leida en filtro no leidas quita la alerta de la lista`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val sinLeer = alerta("al1", leida = false)
        val repositorio = AlertasRepositorioFalso(noLeidasInicial = 1)
        repositorio.responderObtener = { _, _ -> ApiResult.Exito(listOf(sinLeer)) }
        repositorio.resultadoMarcarLeida = ApiResult.Exito(sinLeer.copy(leida = true))
        val viewModel = crearViewModel(repositorio)
        viewModel.alVolver()
        runCurrent()
        viewModel.seleccionarFiltro(FiltroAlertas.NO_LEIDAS)
        runCurrent()

        viewModel.marcarLeida(sinLeer)
        runCurrent()

        assertEquals(0, viewModel.estado.value.noLeidas)
        assertTrue(viewModel.estado.value.alertas.isEmpty())
    }

    @Test
    fun `marcar todas marca las alertas cargadas y deja el contador en cero`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val alertas = listOf(alerta("al1", leida = false), alerta("al2", leida = false))
        val repositorio = AlertasRepositorioFalso(noLeidasInicial = 2)
        repositorio.responderObtener = { _, _ -> ApiResult.Exito(alertas) }
        repositorio.resultadoMarcarTodas = ApiResult.Exito(2)
        val viewModel = crearViewModel(repositorio)
        viewModel.alVolver()
        runCurrent()

        viewModel.marcarTodas()
        runCurrent()

        assertEquals(1, repositorio.llamadasMarcarTodas)
        assertEquals(0, viewModel.estado.value.noLeidas)
        assertTrue(viewModel.estado.value.alertas.all { it.leida })
        assertFalse(viewModel.estado.value.marcandoTodas)
    }

    @Test
    fun `marcar todas en filtro no leidas deja la lista vacia`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val alertas = listOf(alerta("al1", leida = false))
        val repositorio = AlertasRepositorioFalso(noLeidasInicial = 1)
        repositorio.responderObtener = { _, _ -> ApiResult.Exito(alertas) }
        repositorio.resultadoMarcarTodas = ApiResult.Exito(1)
        val viewModel = crearViewModel(repositorio)
        viewModel.alVolver()
        runCurrent()
        viewModel.seleccionarFiltro(FiltroAlertas.NO_LEIDAS)
        runCurrent()

        viewModel.marcarTodas()
        runCurrent()

        assertEquals(0, viewModel.estado.value.noLeidas)
        assertTrue(viewModel.estado.value.alertas.isEmpty())
        assertFalse(viewModel.estado.value.hayMas)
    }

    @Test
    fun `alerta no encontrada avisa y recarga la lista`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val sinLeer = alerta("al1", leida = false)
        val repositorio = AlertasRepositorioFalso(noLeidasInicial = 1)
        var veces = 0
        repositorio.responderObtener = { _, _ ->
            veces++
            if (veces == 1) ApiResult.Exito(listOf(sinLeer)) else ApiResult.Exito(emptyList())
        }
        repositorio.resultadoMarcarLeida = error(
            CodigoError.ALERTA_NO_ENCONTRADA,
            statusCode = 404
        )
        val viewModel = crearViewModel(repositorio)
        viewModel.alVolver()
        runCurrent()

        viewModel.marcarLeida(sinLeer)
        runCurrent()

        assertEquals(
            AlertasEvento.MostrarSnackbar(R.string.error_alerta_no_encontrada),
            viewModel.eventos.first()
        )
        assertEquals(2, repositorio.consultas.size)
        assertTrue(viewModel.estado.value.alertas.isEmpty())
    }

    @Test
    fun `tocar una alerta abre el detalle sin marcarla`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val sinLeer = alerta("al1", leida = false)
        val repositorio = AlertasRepositorioFalso(noLeidasInicial = 1)
        repositorio.responderObtener = { _, _ -> ApiResult.Exito(listOf(sinLeer)) }
        val viewModel = crearViewModel(repositorio)
        viewModel.alVolver()
        runCurrent()

        viewModel.onAlertaClick(sinLeer)

        assertEquals(AlertasEvento.IrADetalle("a1"), viewModel.eventos.first())
        assertEquals(0, repositorio.llamadasMarcarLeida)
        assertFalse(viewModel.estado.value.alertas.first().leida)
    }

    @Test
    fun `error inicial muestra error y reintentar recarga`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val repositorio = AlertasRepositorioFalso()
        var fallar = true
        repositorio.responderObtener = { _, _ ->
            if (fallar) {
                error(CodigoError.SIN_CONEXION)
            } else {
                ApiResult.Exito(listOf(alerta("al1", leida = false)))
            }
        }
        val viewModel = crearViewModel(repositorio)

        viewModel.alVolver()
        runCurrent()

        assertFalse(viewModel.estado.value.cargandoInicial)
        assertEquals(
            MensajeError.Recurso(R.string.error_sin_conexion),
            viewModel.estado.value.errorCarga
        )
        assertTrue(viewModel.estado.value.alertas.isEmpty())

        fallar = false
        viewModel.reintentar()
        runCurrent()

        assertNull(viewModel.estado.value.errorCarga)
        assertEquals(listOf("al1"), viewModel.estado.value.alertas.map { it.id })
        assertEquals(2, repositorio.consultas.size)
    }

    @Test
    fun `refrescar con datos conserva la lista y avisa por snackbar`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val repositorio = AlertasRepositorioFalso()
        var fallar = false
        repositorio.responderObtener = { _, _ ->
            if (fallar) {
                error(CodigoError.SIN_CONEXION)
            } else {
                ApiResult.Exito(listOf(alerta("al1", leida = false)))
            }
        }
        val viewModel = crearViewModel(repositorio)
        viewModel.alVolver()
        runCurrent()

        fallar = true
        viewModel.alVolver()
        runCurrent()

        assertEquals(listOf("al1"), viewModel.estado.value.alertas.map { it.id })
        assertNull(viewModel.estado.value.errorCarga)
        assertEquals(
            AlertasEvento.MostrarSnackbar(R.string.error_sin_conexion),
            viewModel.eventos.first()
        )
    }

    @Test
    fun `sin hogar lleva a bienvenida y no autenticado a login`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val repositorioSinHogar = AlertasRepositorioFalso()
        repositorioSinHogar.responderObtener = { _, _ ->
            error(CodigoError.SIN_HOGAR, statusCode = 403)
        }
        val viewModelSinHogar = crearViewModel(repositorioSinHogar)
        viewModelSinHogar.alVolver()
        runCurrent()
        assertEquals(
            AlertasEvento.IrABienvenidaHogar,
            viewModelSinHogar.eventos.first()
        )

        val repositorioNoAuth = AlertasRepositorioFalso()
        repositorioNoAuth.responderObtener = { _, _ ->
            error(CodigoError.NO_AUTENTICADO, statusCode = 401)
        }
        val sesion = crearSesion()
        val viewModelNoAuth = crearViewModel(repositorioNoAuth, sesion)
        viewModelNoAuth.alVolver()
        runCurrent()
        assertEquals(AlertasEvento.IrALogin, viewModelNoAuth.eventos.first())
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
        repositorio: AlertasRepositorio,
        sesion: SessionManager? = null
    ): AlertasViewModel = AlertasViewModel(
        repositorio = repositorio,
        sessionManager = sesion ?: crearSesion()
    )

    private fun alerta(id: String, dias: Int = 2, leida: Boolean): Alerta = Alerta(
        id = id,
        articuloId = "a${id.removePrefix("al")}",
        nombreProducto = "Producto $id",
        diasRestantes = dias,
        leida = leida,
        fechaCreacion = LocalDate.of(2026, 11, 15),
        vencido = dias < 0
    )

    private class AlertasRepositorioFalso(noLeidasInicial: Int = 0) : AlertasRepositorio {
        private val _noLeidas = MutableStateFlow(noLeidasInicial)
        override val noLeidas: StateFlow<Int> = _noLeidas

        var responderObtener: (Boolean?, Int) -> ApiResult<List<Alerta>> =
            { _, _ -> ApiResult.Exito(emptyList()) }
        var resultadoMarcarLeida: ApiResult<Alerta> = error(CodigoError.ERROR_INTERNO)
        var resultadoMarcarTodas: ApiResult<Int> = error(CodigoError.ERROR_INTERNO)
        var resultadoContador: ApiResult<Int> = ApiResult.Exito(0)

        val consultas = mutableListOf<Pair<Boolean?, Int>>()
        var llamadasMarcarLeida = 0
            private set
        var llamadasMarcarTodas = 0
            private set
        var llamadasContador = 0
            private set

        override suspend fun obtenerAlertas(
            leida: Boolean?,
            pagina: Int,
            tamano: Int
        ): ApiResult<List<Alerta>> {
            consultas += leida to pagina
            return responderObtener(leida, pagina)
        }

        override suspend fun marcarLeida(alertaId: String): ApiResult<Alerta> {
            llamadasMarcarLeida++
            val resultado = resultadoMarcarLeida
            if (resultado is ApiResult.Exito) {
                _noLeidas.update { (it - 1).coerceAtLeast(0) }
            }
            return resultado
        }

        override suspend fun marcarTodasLeidas(): ApiResult<Int> {
            llamadasMarcarTodas++
            val resultado = resultadoMarcarTodas
            if (resultado is ApiResult.Exito) {
                _noLeidas.value = 0
            }
            return resultado
        }

        override suspend fun actualizarContador(): ApiResult<Int> {
            llamadasContador++
            val resultado = resultadoContador
            if (resultado is ApiResult.Exito) {
                _noLeidas.value = resultado.datos
            }
            return resultado
        }
    }
}

private fun error(codigo: CodigoError, statusCode: Int = 0): ApiResult.Error =
    ApiResult.Error(ApiError(statusCode = statusCode, codigo = codigo, mensaje = "error"))
