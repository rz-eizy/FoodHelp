package com.foodhelp.app.feature.auth.presentation

import com.foodhelp.app.R
import com.foodhelp.app.core.network.ApiError
import com.foodhelp.app.core.network.ApiResult
import com.foodhelp.app.core.network.CodigoError
import com.foodhelp.app.core.session.SessionManager
import com.foodhelp.app.core.session.TokenStore
import com.foodhelp.app.core.ui.error.MensajeError
import com.foodhelp.app.feature.auth.data.AuthRepositorio
import com.foodhelp.app.feature.auth.domain.SesionAutenticada
import kotlinx.coroutines.CompletableDeferred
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
class LoginViewModelTest {
    @After
    fun limpiar() {
        Dispatchers.resetMain()
    }

    @Test
    fun `exito inicia sesion y emite autenticado`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val sesion = crearSesion()
        val repositorio = AuthRepositorioFalso()
        val viewModel = LoginViewModel(repositorio, sesion)

        viewModel.onCorreoChange("ana@ejemplo.com")
        viewModel.onContrasenaChange("MiPassword123")
        viewModel.iniciarSesion()
        runCurrent()

        assertEquals(1, repositorio.llamadas)
        assertEquals("ana@ejemplo.com", repositorio.ultimoCorreo)
        assertEquals("MiPassword123", repositorio.ultimaContrasena)
        assertEquals(SessionManager.Estado.ConSesion, sesion.estado.value)
        assertEquals("jwt-login", sesion.getToken())
        assertEquals(LoginEvento.Autenticado, viewModel.eventos.first())
        assertFalse(viewModel.estado.value.cargando)
    }

    @Test
    fun `credenciales invalidas muestra error en el formulario`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val sesion = crearSesion()
        val repositorio = AuthRepositorioFalso(
            resultado = error(CodigoError.CREDENCIALES_INVALIDAS, statusCode = 401)
        )
        val viewModel = LoginViewModel(repositorio, sesion)

        viewModel.onCorreoChange("ana@ejemplo.com")
        viewModel.onContrasenaChange("incorrecta")
        viewModel.iniciarSesion()
        runCurrent()

        assertEquals(
            MensajeError.Recurso(R.string.error_credenciales_invalidas),
            viewModel.estado.value.errorGeneral
        )
        assertEquals(SessionManager.Estado.SinSesion, sesion.estado.value)
        assertFalse(viewModel.estado.value.cargando)
    }

    @Test
    fun `campos del servidor se muestran bajo cada campo`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val sesion = crearSesion()
        val repositorio = AuthRepositorioFalso(
            resultado = error(
                CodigoError.VALIDACION,
                statusCode = 400,
                campos = mapOf(
                    "correo" to "El correo no es válido",
                    "contrasena" to "La contraseña es obligatoria"
                )
            )
        )
        val viewModel = LoginViewModel(repositorio, sesion)

        viewModel.onCorreoChange("ana@ejemplo.com")
        viewModel.onContrasenaChange("MiPassword123")
        viewModel.iniciarSesion()
        runCurrent()

        assertEquals(
            MensajeError.Texto("El correo no es válido"),
            viewModel.estado.value.errorCorreo
        )
        assertEquals(
            MensajeError.Texto("La contraseña es obligatoria"),
            viewModel.estado.value.errorContrasena
        )
    }

    @Test
    fun `campo desconocido muestra snackbar generico`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val sesion = crearSesion()
        val repositorio = AuthRepositorioFalso(
            resultado = error(
                CodigoError.VALIDACION,
                statusCode = 400,
                campos = mapOf("telefono" to "El teléfono no es válido")
            )
        )
        val viewModel = LoginViewModel(repositorio, sesion)

        viewModel.onCorreoChange("ana@ejemplo.com")
        viewModel.onContrasenaChange("MiPassword123")
        viewModel.iniciarSesion()
        runCurrent()

        val evento = viewModel.eventos.first() as LoginEvento.MostrarSnackbar
        assertEquals(R.string.error_generico, evento.mensaje)
    }

    @Test
    fun `demasiados intentos bloquea el boton treinta segundos`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val sesion = crearSesion()
        val repositorio = AuthRepositorioFalso(
            resultado = error(CodigoError.DEMASIADOS_INTENTOS, statusCode = 429)
        )
        val viewModel = LoginViewModel(repositorio, sesion)

        viewModel.onCorreoChange("ana@ejemplo.com")
        viewModel.onContrasenaChange("MiPassword123")
        viewModel.iniciarSesion()
        runCurrent()

        assertTrue(viewModel.estado.value.bloqueado)
        assertEquals(
            MensajeError.Recurso(R.string.error_demasiados_intentos),
            viewModel.estado.value.errorGeneral
        )
        viewModel.iniciarSesion()
        runCurrent()
        assertEquals(1, repositorio.llamadas)

        advanceTimeBy(LoginViewModel.BLOQUEO_MS)
        runCurrent()
        assertFalse(viewModel.estado.value.bloqueado)
    }

    @Test
    fun `sin red muestra error y conserva lo escrito`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val sesion = crearSesion()
        val repositorio = AuthRepositorioFalso(
            resultado = error(CodigoError.SIN_CONEXION)
        )
        val viewModel = LoginViewModel(repositorio, sesion)

        viewModel.onCorreoChange("ana@ejemplo.com")
        viewModel.onContrasenaChange("MiPassword123")
        viewModel.iniciarSesion()
        runCurrent()

        assertEquals(
            MensajeError.Recurso(R.string.error_sin_conexion),
            viewModel.estado.value.errorGeneral
        )
        assertEquals("ana@ejemplo.com", viewModel.estado.value.correo)
        assertEquals("MiPassword123", viewModel.estado.value.contrasena)
        assertEquals(SessionManager.Estado.SinSesion, sesion.estado.value)
    }

    @Test
    fun `doble envio solo llama una vez al repositorio`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val sesion = crearSesion()
        val compuerta = CompletableDeferred<Unit>()
        val repositorio = AuthRepositorioFalso(compuerta = compuerta)
        val viewModel = LoginViewModel(repositorio, sesion)

        viewModel.onCorreoChange("ana@ejemplo.com")
        viewModel.onContrasenaChange("MiPassword123")
        viewModel.iniciarSesion()
        runCurrent()
        assertTrue(viewModel.estado.value.cargando)
        viewModel.iniciarSesion()
        runCurrent()

        assertEquals(1, repositorio.llamadas)

        compuerta.complete(Unit)
        runCurrent()
        assertEquals(LoginEvento.Autenticado, viewModel.eventos.first())
    }

    @Test
    fun `validacion local bloquea el envio`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val sesion = crearSesion()
        val repositorio = AuthRepositorioFalso()
        val viewModel = LoginViewModel(repositorio, sesion)

        viewModel.onCorreoChange("no-es-correo")
        viewModel.onContrasenaChange("")
        viewModel.iniciarSesion()
        runCurrent()

        assertEquals(0, repositorio.llamadas)
        assertEquals(
            MensajeError.Recurso(R.string.auth_error_correo_invalido),
            viewModel.estado.value.errorCorreo
        )
        assertEquals(
            MensajeError.Recurso(R.string.auth_error_contrasena_obligatoria),
            viewModel.estado.value.errorContrasena
        )
    }

    private suspend fun crearSesion(): SessionManager {
        val scope = CoroutineScope(UnconfinedTestDispatcher())
        val store = object : TokenStore {
            private var valor: String? = null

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

    private fun error(
        codigo: CodigoError,
        statusCode: Int = 0,
        campos: Map<String, String> = emptyMap()
    ): ApiResult<SesionAutenticada> = ApiResult.Error(
        ApiError(
            statusCode = statusCode,
            codigo = codigo,
            mensaje = "error",
            campos = campos
        )
    )

    private class AuthRepositorioFalso(
        private val resultado: ApiResult<SesionAutenticada> = ApiResult.Exito(
            SesionAutenticada("jwt-login")
        ),
        private val compuerta: CompletableDeferred<Unit>? = null
    ) : AuthRepositorio {
        var llamadas = 0
        var ultimoCorreo: String? = null
        var ultimaContrasena: String? = null

        override suspend fun iniciarSesion(
            correo: String,
            contrasena: String
        ): ApiResult<SesionAutenticada> {
            llamadas++
            ultimoCorreo = correo
            ultimaContrasena = contrasena
            compuerta?.await()
            return resultado
        }

        override suspend fun registrarse(
            nombre: String,
            correo: String,
            contrasena: String
        ): ApiResult<SesionAutenticada> = throw IllegalStateException("No usado en LoginViewModel")
    }
}
