package com.foodhelp.app.feature.alertas.presentation

import com.foodhelp.app.core.network.ApiError
import com.foodhelp.app.core.network.ApiResult
import com.foodhelp.app.core.network.CodigoError
import com.foodhelp.app.feature.alertas.data.AlertasRepositorio
import com.foodhelp.app.feature.alertas.domain.Alerta
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ContadorAlertasViewModelTest {
    @After
    fun limpiar() {
        Dispatchers.resetMain()
    }

    @Test
    fun `actualizar consulta el contador y expone el valor`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val repositorio = RepositorioFalso()
        repositorio.resultadoContador = ApiResult.Exito(5)
        val viewModel = ContadorAlertasViewModel(repositorio)

        viewModel.actualizar()
        runCurrent()

        assertEquals(1, repositorio.llamadasContador)
        assertEquals(5, viewModel.noLeidas.value)
    }

    @Test
    fun `error al consultar conserva el ultimo contador`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val repositorio = RepositorioFalso()
        repositorio.resultadoContador = ApiResult.Exito(3)
        val viewModel = ContadorAlertasViewModel(repositorio)
        viewModel.actualizar()
        runCurrent()

        repositorio.resultadoContador = ApiResult.Error(
            ApiError(statusCode = 0, codigo = CodigoError.SIN_CONEXION, mensaje = "sin red")
        )
        viewModel.actualizar()
        runCurrent()

        assertEquals(2, repositorio.llamadasContador)
        assertEquals(3, viewModel.noLeidas.value)
    }

    @Test
    fun `consultas simultaneas no se duplican`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val compuerta = CompletableDeferred<Unit>()
        val repositorio = RepositorioFalso(compuerta = compuerta)
        repositorio.resultadoContador = ApiResult.Exito(1)
        val viewModel = ContadorAlertasViewModel(repositorio)

        viewModel.actualizar()
        viewModel.actualizar()
        runCurrent()
        assertEquals(1, repositorio.llamadasContador)

        compuerta.complete(Unit)
        runCurrent()
        assertEquals(1, repositorio.llamadasContador)

        viewModel.actualizar()
        runCurrent()
        assertEquals(2, repositorio.llamadasContador)
    }

    private class RepositorioFalso(private val compuerta: CompletableDeferred<Unit>? = null) :
        AlertasRepositorio {
        private val _noLeidas = MutableStateFlow(0)
        override val noLeidas: StateFlow<Int> = _noLeidas

        var resultadoContador: ApiResult<Int> = ApiResult.Exito(0)
        var llamadasContador = 0
            private set

        override suspend fun obtenerAlertas(
            leida: Boolean?,
            pagina: Int,
            tamano: Int
        ): ApiResult<List<Alerta>> = ApiResult.Exito(emptyList())

        override suspend fun marcarLeida(alertaId: String): ApiResult<Alerta> = ApiResult.Error(
            ApiError(statusCode = 0, codigo = CodigoError.ERROR_INTERNO, mensaje = "error")
        )

        override suspend fun marcarTodasLeidas(): ApiResult<Int> = ApiResult.Error(
            ApiError(statusCode = 0, codigo = CodigoError.ERROR_INTERNO, mensaje = "error")
        )

        override suspend fun actualizarContador(): ApiResult<Int> {
            llamadasContador++
            compuerta?.await()
            val resultado = resultadoContador
            if (resultado is ApiResult.Exito) {
                _noLeidas.value = resultado.datos
            }
            return resultado
        }
    }
}
