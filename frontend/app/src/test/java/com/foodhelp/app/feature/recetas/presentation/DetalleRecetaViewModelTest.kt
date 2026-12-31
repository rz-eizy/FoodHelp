package com.foodhelp.app.feature.recetas.presentation

import com.foodhelp.app.R
import com.foodhelp.app.core.network.ApiError
import com.foodhelp.app.core.network.ApiResult
import com.foodhelp.app.core.network.CodigoError
import com.foodhelp.app.core.session.SessionManager
import com.foodhelp.app.core.session.TokenStore
import com.foodhelp.app.core.ui.error.MensajeError
import com.foodhelp.app.feature.recetas.data.RecetasRepositorio
import com.foodhelp.app.feature.recetas.domain.Ingrediente
import com.foodhelp.app.feature.recetas.domain.PasoReceta
import com.foodhelp.app.feature.recetas.domain.RecetaDetalle
import com.foodhelp.app.feature.recetas.domain.RecetaSugerida
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DetalleRecetaViewModelTest {
    @After
    fun limpiar() {
        Dispatchers.resetMain()
    }

    @Test
    fun `al entrar carga el detalle de la receta`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val repositorio = RecetasRepositorioFalso()
        repositorio.resultadoReceta = ApiResult.Exito(receta(716429))
        val viewModel = crearViewModel(repositorio)

        viewModel.alEntrar(716429)
        runCurrent()

        val estado = viewModel.estado.value
        assertFalse(estado.cargando)
        assertNull(estado.errorCarga)
        assertEquals(716429, estado.receta?.id)
        assertEquals("Receta 716429", estado.receta?.titulo)
        assertEquals(listOf(716429), repositorio.idsConsultados)
    }

    @Test
    fun `receta no encontrada avisa y vuelve`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val repositorio = RecetasRepositorioFalso()
        repositorio.resultadoReceta = error(
            CodigoError.RECETA_NO_ENCONTRADA,
            statusCode = 404
        )
        val viewModel = crearViewModel(repositorio)

        viewModel.alEntrar(99)
        runCurrent()

        val eventos = viewModel.eventos.take(2).toList()
        assertEquals(
            listOf(
                DetalleRecetaEvento.MostrarSnackbar(R.string.error_receta_no_encontrada),
                DetalleRecetaEvento.Volver
            ),
            eventos
        )
        assertFalse(viewModel.estado.value.cargando)
        assertNull(viewModel.estado.value.receta)
        assertNull(viewModel.estado.value.errorCarga)
    }

    @Test
    fun `proveedor no disponible muestra error y reintentar recarga`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val repositorio = RecetasRepositorioFalso()
        repositorio.resultadoReceta = error(
            CodigoError.SERVICIO_EXTERNO_NO_DISPONIBLE,
            statusCode = 502
        )
        val viewModel = crearViewModel(repositorio)
        viewModel.alEntrar(716429)
        runCurrent()

        assertEquals(
            MensajeError.Recurso(R.string.error_recetas_no_disponible),
            viewModel.estado.value.errorCarga
        )
        assertNull(viewModel.estado.value.receta)

        repositorio.resultadoReceta = ApiResult.Exito(receta(716429))
        viewModel.reintentar()
        runCurrent()

        assertNull(viewModel.estado.value.errorCarga)
        assertEquals(716429, viewModel.estado.value.receta?.id)
        assertEquals(listOf(716429, 716429), repositorio.idsConsultados)
    }

    @Test
    fun `sin hogar lleva a bienvenida y no autenticado a login`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val repositorioSinHogar = RecetasRepositorioFalso()
        repositorioSinHogar.resultadoReceta = error(
            CodigoError.SIN_HOGAR,
            statusCode = 403
        )
        val viewModelSinHogar = crearViewModel(repositorioSinHogar)
        viewModelSinHogar.alEntrar(1)
        runCurrent()
        assertEquals(
            DetalleRecetaEvento.IrABienvenidaHogar,
            viewModelSinHogar.eventos.first()
        )

        val repositorioNoAuth = RecetasRepositorioFalso()
        repositorioNoAuth.resultadoReceta = error(
            CodigoError.NO_AUTENTICADO,
            statusCode = 401
        )
        val sesion = crearSesion()
        val viewModelNoAuth = crearViewModel(repositorioNoAuth, sesion = sesion)
        viewModelNoAuth.alEntrar(1)
        runCurrent()
        assertEquals(DetalleRecetaEvento.IrALogin, viewModelNoAuth.eventos.first())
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
        repositorio: RecetasRepositorio,
        sesion: SessionManager? = null
    ): DetalleRecetaViewModel = DetalleRecetaViewModel(
        repositorio = repositorio,
        sessionManager = sesion ?: crearSesion()
    )

    private fun receta(id: Int): RecetaDetalle = RecetaDetalle(
        id = id,
        titulo = "Receta $id",
        imagen = "https://img.spoonacular.com/recipes/$id-312x231.jpg",
        minutos = 25,
        porciones = 4,
        ingredientes = listOf(
            Ingrediente(
                nombre = "pasta",
                cantidad = 200.0,
                unidad = "g",
                original = "200 g de pasta"
            )
        ),
        pasos = listOf(PasoReceta(numero = 1, texto = "Cook the pasta."))
    )

    private class RecetasRepositorioFalso : RecetasRepositorio {
        var resultadoReceta: ApiResult<RecetaDetalle> = error(CodigoError.ERROR_INTERNO)
        val idsConsultados = mutableListOf<Int>()

        override suspend fun obtenerSugerencias(
            revisionInventario: Int,
            forzar: Boolean
        ): ApiResult<List<RecetaSugerida>> = error("no usado en el test")

        override suspend fun obtenerReceta(recetaId: Int): ApiResult<RecetaDetalle> {
            idsConsultados += recetaId
            return resultadoReceta
        }
    }
}

private fun error(codigo: CodigoError, statusCode: Int = 0): ApiResult.Error =
    ApiResult.Error(ApiError(statusCode = statusCode, codigo = codigo, mensaje = "error"))
