package com.foodhelp.app.feature.cuenta.presentation

import com.foodhelp.app.R
import com.foodhelp.app.core.network.ApiError
import com.foodhelp.app.core.network.ApiResult
import com.foodhelp.app.core.network.CodigoError
import com.foodhelp.app.core.session.SessionManager
import com.foodhelp.app.core.session.TokenStore
import com.foodhelp.app.core.ui.error.MensajeError
import com.foodhelp.app.feature.cuenta.data.CuentaRepositorio
import com.foodhelp.app.feature.cuenta.data.PerfilRepositorio
import com.foodhelp.app.feature.cuenta.domain.Perfil
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CuentaViewModelTest {
    @After
    fun limpiar() {
        Dispatchers.resetMain()
    }

    @Test
    fun `carga el perfil al iniciar`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val viewModel = crearViewModel()

        runCurrent()

        assertFalse(viewModel.estado.value.cargandoPerfil)
        assertEquals("Ana Gómez", viewModel.estado.value.nombre)
        assertEquals("ana@ejemplo.com", viewModel.estado.value.correo)
    }

    @Test
    fun `error de perfil sin red se puede reintentar`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val perfiles = PerfilRepositorioFalso(
            resultados = mutableListOf(
                errorPerfil(CodigoError.SIN_CONEXION),
                ApiResult.Exito(perfil())
            )
        )
        val viewModel = crearViewModel(perfiles = perfiles)
        runCurrent()

        assertEquals(
            MensajeError.Recurso(R.string.error_sin_conexion),
            viewModel.estado.value.errorPerfil
        )

        viewModel.reintentarCargaPerfil()
        runCurrent()

        assertEquals(2, perfiles.llamadas)
        assertEquals(null, viewModel.estado.value.errorPerfil)
        assertEquals("Ana Gómez", viewModel.estado.value.nombre)
    }

    @Test
    fun `cerrar sesion exitoso cierra sesion y va a login`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val sesion = crearSesion()
        val cuentas = CuentaRepositorioFalso()
        val viewModel = crearViewModel(sesion = sesion, cuentas = cuentas)
        runCurrent()

        viewModel.onCerrarSesionClick()
        assertTrue(viewModel.estado.value.dialogoCerrarSesion)
        viewModel.confirmarCerrarSesion()
        runCurrent()

        assertEquals(1, cuentas.llamadasCerrarSesion)
        assertEquals(SessionManager.Estado.SinSesion, sesion.estado.value)
        assertFalse(viewModel.estado.value.dialogoCerrarSesion)
        assertFalse(viewModel.estado.value.cerrando)
        assertEquals(CuentaEvento.IrALogin, viewModel.eventos.first())
    }

    @Test
    fun `cerrar sesion sin red permite reintentar o salir solo`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val sesion = crearSesion()
        val cuentas = CuentaRepositorioFalso(
            resultadoCerrar = mutableListOf(
                error(CodigoError.SIN_CONEXION),
                ApiResult.Exito(Unit)
            )
        )
        val viewModel = crearViewModel(sesion = sesion, cuentas = cuentas)
        runCurrent()

        viewModel.onCerrarSesionClick()
        viewModel.confirmarCerrarSesion()
        runCurrent()

        assertTrue(viewModel.estado.value.dialogoCerrarSesion)
        assertEquals(
            MensajeError.Recurso(R.string.error_sin_conexion),
            viewModel.estado.value.errorCerrarSesion
        )
        assertTrue(viewModel.estado.value.salirSoloDisponible)
        assertEquals(SessionManager.Estado.ConSesion, sesion.estado.value)

        viewModel.confirmarCerrarSesion()
        runCurrent()

        assertEquals(2, cuentas.llamadasCerrarSesion)
        assertEquals(SessionManager.Estado.SinSesion, sesion.estado.value)
        assertEquals(CuentaEvento.IrALogin, viewModel.eventos.first())
    }

    @Test
    fun `salir solo de este dispositivo no llama al servidor`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val sesion = crearSesion()
        val cuentas = CuentaRepositorioFalso(
            resultadoCerrar = mutableListOf(error(CodigoError.TIEMPO_AGOTADO))
        )
        val viewModel = crearViewModel(sesion = sesion, cuentas = cuentas)
        runCurrent()

        viewModel.onCerrarSesionClick()
        viewModel.confirmarCerrarSesion()
        runCurrent()
        assertTrue(viewModel.estado.value.salirSoloDisponible)

        viewModel.salirSoloEsteDispositivo()
        runCurrent()

        assertEquals(1, cuentas.llamadasCerrarSesion)
        assertEquals(SessionManager.Estado.SinSesion, sesion.estado.value)
        assertFalse(viewModel.estado.value.dialogoCerrarSesion)
        assertEquals(CuentaEvento.IrALogin, viewModel.eventos.first())
    }

    @Test
    fun `eliminar cuenta exitoso cierra sesion y va a login`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val sesion = crearSesion()
        val cuentas = CuentaRepositorioFalso()
        val viewModel = crearViewModel(sesion = sesion, cuentas = cuentas)
        runCurrent()

        viewModel.onEliminarCuentaClick()
        assertTrue(viewModel.estado.value.dialogoEliminarCuenta)
        viewModel.onContrasenaEliminarChange("Password123")
        viewModel.confirmarEliminarCuenta()
        runCurrent()

        assertEquals(1, cuentas.llamadasEliminar)
        assertEquals("Password123", cuentas.ultimaContrasena)
        assertEquals(SessionManager.Estado.SinSesion, sesion.estado.value)
        assertFalse(viewModel.estado.value.dialogoEliminarCuenta)
        assertFalse(viewModel.estado.value.eliminando)
        assertEquals(CuentaEvento.IrALogin, viewModel.eventos.first())
    }

    @Test
    fun `contrasena incorrecta muestra error en el campo sin cerrar sesion`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val sesion = crearSesion()
        val cuentas = CuentaRepositorioFalso(
            resultadoEliminar = mutableListOf(
                error(CodigoError.CONTRASENA_INCORRECTA, statusCode = 403)
            )
        )
        val viewModel = crearViewModel(sesion = sesion, cuentas = cuentas)
        runCurrent()

        viewModel.onEliminarCuentaClick()
        viewModel.onContrasenaEliminarChange("incorrecta")
        viewModel.confirmarEliminarCuenta()
        runCurrent()

        assertEquals(
            MensajeError.Recurso(R.string.error_contrasena_incorrecta),
            viewModel.estado.value.errorContrasena
        )
        assertEquals(null, viewModel.estado.value.errorEliminar)
        assertTrue(viewModel.estado.value.dialogoEliminarCuenta)
        assertFalse(viewModel.estado.value.eliminando)
        assertEquals(SessionManager.Estado.ConSesion, sesion.estado.value)
    }

    @Test
    fun `demasiados intentos al eliminar bloquea treinta segundos`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val sesion = crearSesion()
        val cuentas = CuentaRepositorioFalso(
            resultadoEliminar = mutableListOf(
                error(CodigoError.DEMASIADOS_INTENTOS, statusCode = 429)
            )
        )
        val viewModel = crearViewModel(sesion = sesion, cuentas = cuentas)
        runCurrent()

        viewModel.onEliminarCuentaClick()
        viewModel.onContrasenaEliminarChange("Password123")
        viewModel.confirmarEliminarCuenta()
        runCurrent()

        assertTrue(viewModel.estado.value.bloqueado)
        assertEquals(
            MensajeError.Recurso(R.string.error_demasiados_intentos),
            viewModel.estado.value.errorEliminar
        )
        viewModel.confirmarEliminarCuenta()
        runCurrent()
        assertEquals(1, cuentas.llamadasEliminar)
        assertEquals(SessionManager.Estado.ConSesion, sesion.estado.value)

        advanceTimeBy(CuentaViewModel.BLOQUEO_MS)
        runCurrent()
        assertFalse(viewModel.estado.value.bloqueado)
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
        perfiles: PerfilRepositorio = PerfilRepositorioFalso(),
        cuentas: CuentaRepositorio = CuentaRepositorioFalso(),
        sesion: SessionManager? = null
    ): CuentaViewModel {
        val sessionManager = sesion ?: crearSesion()
        return CuentaViewModel(perfiles, cuentas, sessionManager)
    }

    private fun perfil() = Perfil(
        id = "c1f7b82e-9d21-4f76-88a1-5f053e1ad944",
        nombre = "Ana Gómez",
        correo = "ana@ejemplo.com",
        hogar = null
    )

    private fun errorPerfil(codigo: CodigoError) = ApiResult.Error(
        ApiError(statusCode = 0, codigo = codigo, mensaje = "error")
    )

    private fun error(codigo: CodigoError, statusCode: Int = 0) = ApiResult.Error(
        ApiError(statusCode = statusCode, codigo = codigo, mensaje = "error")
    )

    private class PerfilRepositorioFalso(
        private val resultados: MutableList<ApiResult<Perfil>> = mutableListOf(
            ApiResult.Exito(
                Perfil(
                    id = "c1f7b82e-9d21-4f76-88a1-5f053e1ad944",
                    nombre = "Ana Gómez",
                    correo = "ana@ejemplo.com",
                    hogar = null
                )
            )
        )
    ) : PerfilRepositorio {
        var llamadas = 0
            private set

        override suspend fun obtenerPerfil(): ApiResult<Perfil> {
            llamadas++
            return if (resultados.size > 1) resultados.removeAt(0) else resultados.first()
        }
    }

    private class CuentaRepositorioFalso(
        private val resultadoCerrar: MutableList<ApiResult<Unit>> = mutableListOf(
            ApiResult.Exito(Unit)
        ),
        private val resultadoEliminar: MutableList<ApiResult<Unit>> = mutableListOf(
            ApiResult.Exito(Unit)
        )
    ) : CuentaRepositorio {
        var llamadasCerrarSesion = 0
            private set
        var llamadasEliminar = 0
            private set
        var ultimaContrasena: String? = null
            private set

        override suspend fun cerrarSesion(): ApiResult<Unit> {
            llamadasCerrarSesion++
            return if (resultadoCerrar.size > 1) {
                resultadoCerrar.removeAt(0)
            } else {
                resultadoCerrar.first()
            }
        }

        override suspend fun eliminarCuenta(contrasena: String): ApiResult<Unit> {
            llamadasEliminar++
            ultimaContrasena = contrasena
            return if (resultadoEliminar.size > 1) {
                resultadoEliminar.removeAt(0)
            } else {
                resultadoEliminar.first()
            }
        }
    }
}
