package com.foodhelp.app.feature.apertura.presentation

import com.foodhelp.app.R
import com.foodhelp.app.core.network.ApiError
import com.foodhelp.app.core.network.ApiResult
import com.foodhelp.app.core.network.CodigoError
import com.foodhelp.app.core.session.SessionManager
import com.foodhelp.app.core.session.TokenStore
import com.foodhelp.app.feature.cuenta.data.PerfilRepositorio
import com.foodhelp.app.feature.cuenta.domain.HogarResumen
import com.foodhelp.app.feature.cuenta.domain.Perfil
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AperturaViewModelTest {
    @Before
    fun preparar() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun limpiar() {
        Dispatchers.resetMain()
    }

    @Test
    fun `sin sesion lleva a login sin consultar el perfil`() = runTest {
        val sesion = crearSesion(autenticada = false)
        val repositorio = PerfilRepositorioFalso()

        val viewModel = AperturaViewModel(sesion, repositorio)
        advanceUntilIdle()

        assertEquals(
            AperturaEvento.IrALogin(sesionExpirada = false),
            viewModel.eventos.first()
        )
        assertEquals(0, repositorio.llamadas)
    }

    @Test
    fun `con sesion y sin hogar lleva a bienvenida de hogar`() = runTest {
        val sesion = crearSesion(autenticada = true)
        val repositorio = PerfilRepositorioFalso(resultado = exito(perfil(hogar = null)))

        val viewModel = AperturaViewModel(sesion, repositorio)
        advanceUntilIdle()

        assertEquals(AperturaEvento.IrABienvenidaHogar, viewModel.eventos.first())
        assertEquals(1, repositorio.llamadas)
    }

    @Test
    fun `con sesion y hogar lleva a inventario`() = runTest {
        val sesion = crearSesion(autenticada = true)
        val repositorio = PerfilRepositorioFalso(resultado = exito(perfil(hogar = HOGAR)))

        val viewModel = AperturaViewModel(sesion, repositorio)
        advanceUntilIdle()

        assertEquals(AperturaEvento.IrAInventario, viewModel.eventos.first())
    }

    @Test
    fun `sin red muestra error y reintentar conserva la sesion`() = runTest {
        val sesion = crearSesion(autenticada = true)
        val repositorio = PerfilRepositorioFalso(
            resultado = error(CodigoError.SIN_CONEXION)
        )

        val viewModel = AperturaViewModel(sesion, repositorio)
        advanceUntilIdle()

        assertEquals(
            AperturaUiState.Error(R.string.error_sin_conexion),
            viewModel.estado.value
        )
        assertEquals(SessionManager.Estado.ConSesion, sesion.estado.value)

        repositorio.resultado = exito(perfil(hogar = HOGAR))
        viewModel.reintentar()
        advanceUntilIdle()

        assertEquals(2, repositorio.llamadas)
        assertEquals(AperturaEvento.IrAInventario, viewModel.eventos.first())
    }

    @Test
    fun `un 401 cierra la sesion y lleva a login con aviso`() = runTest {
        val sesion = crearSesion(autenticada = true)
        val repositorio = PerfilRepositorioFalso(
            resultado = error(CodigoError.NO_AUTENTICADO, statusCode = 401)
        )

        val viewModel = AperturaViewModel(sesion, repositorio)
        advanceUntilIdle()

        assertEquals(SessionManager.Estado.SinSesion, sesion.estado.value)
        assertEquals(
            AperturaEvento.IrALogin(sesionExpirada = true),
            viewModel.eventos.first()
        )
    }

    @Test
    fun `un SIN_HOGAR del perfil lleva a bienvenida de hogar sin cerrar sesion`() = runTest {
        val sesion = crearSesion(autenticada = true)
        val repositorio = PerfilRepositorioFalso(
            resultado = error(CodigoError.SIN_HOGAR, statusCode = 403)
        )

        val viewModel = AperturaViewModel(sesion, repositorio)
        advanceUntilIdle()

        assertEquals(AperturaEvento.IrABienvenidaHogar, viewModel.eventos.first())
        assertTrue(sesion.estado.value == SessionManager.Estado.ConSesion)
    }

    private suspend fun crearSesion(autenticada: Boolean): SessionManager {
        val scope = CoroutineScope(UnconfinedTestDispatcher())
        val store = object : TokenStore {
            private var valor: String? = if (autenticada) "jwt-prueba" else null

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

    private fun perfil(hogar: HogarResumen?): Perfil = Perfil(
        id = "c1f7b82e-9d21-4f76-88a1-5f053e1ad944",
        nombre = "Ana Gómez",
        correo = "ana@ejemplo.com",
        hogar = hogar
    )

    private fun exito(perfil: Perfil): ApiResult<Perfil> = ApiResult.Exito(perfil)

    private fun error(codigo: CodigoError, statusCode: Int = 0): ApiResult<Perfil> =
        ApiResult.Error(
            ApiError(statusCode = statusCode, codigo = codigo, mensaje = "error")
        )

    private class PerfilRepositorioFalso(
        var resultado: ApiResult<Perfil> = ApiResult.Exito(
            Perfil(
                id = "id",
                nombre = "Ana",
                correo = "ana@ejemplo.com",
                hogar = null
            )
        )
    ) : PerfilRepositorio {
        var llamadas = 0

        override suspend fun obtenerPerfil(): ApiResult<Perfil> {
            llamadas++
            return resultado
        }
    }

    private companion object {
        val HOGAR = HogarResumen(
            id = "e4b9d032-124b-4a5f-9562-b9e7bdfa1832",
            nombre = "Familia Gómez",
            codigoHogar = "ABCDEF2345"
        )
    }
}
