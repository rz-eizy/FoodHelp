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
class RegistroViewModelTest {
    @After
    fun limpiar() {
        Dispatchers.resetMain()
    }

    @Test
    fun `exito registra la cuenta y emite autenticado`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val sesion = crearSesion()
        val repositorio = AuthRepositorioFalso()
        val viewModel = RegistroViewModel(repositorio, sesion)

        completar(viewModel)
        viewModel.registrarse()
        runCurrent()

        assertEquals(1, repositorio.llamadas)
        assertEquals("Ana Gómez", repositorio.ultimoNombre)
        assertEquals("ana@ejemplo.com", repositorio.ultimoCorreo)
        assertEquals("MiPassword123", repositorio.ultimaContrasena)
        assertEquals(SessionManager.Estado.ConSesion, sesion.estado.value)
        assertEquals("jwt-registro", sesion.getToken())
        assertEquals(RegistroEvento.Autenticado, viewModel.eventos.first())
        assertFalse(viewModel.estado.value.cargando)
    }

    @Test
    fun `correo repetido se muestra bajo el campo correo`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val sesion = crearSesion()
        val repositorio = AuthRepositorioFalso(
            resultado = error(CodigoError.CORREO_YA_REGISTRADO, statusCode = 409)
        )
        val viewModel = RegistroViewModel(repositorio, sesion)

        completar(viewModel)
        viewModel.registrarse()
        runCurrent()

        assertEquals(
            MensajeError.Recurso(R.string.error_correo_ya_registrado),
            viewModel.estado.value.errorCorreo
        )
        assertEquals(SessionManager.Estado.SinSesion, sesion.estado.value)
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
                    "nombre" to "El nombre es obligatorio",
                    "contrasena" to "La contraseña debe tener entre 8 y 72 caracteres"
                )
            )
        )
        val viewModel = RegistroViewModel(repositorio, sesion)

        completar(viewModel)
        viewModel.registrarse()
        runCurrent()

        assertEquals(
            MensajeError.Texto("El nombre es obligatorio"),
            viewModel.estado.value.errorNombre
        )
        assertEquals(
            MensajeError.Texto("La contraseña debe tener entre 8 y 72 caracteres"),
            viewModel.estado.value.errorContrasena
        )
    }

    @Test
    fun `demasiados intentos bloquea el boton treinta segundos`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val sesion = crearSesion()
        val repositorio = AuthRepositorioFalso(
            resultado = error(CodigoError.DEMASIADOS_INTENTOS, statusCode = 429)
        )
        val viewModel = RegistroViewModel(repositorio, sesion)

        completar(viewModel)
        viewModel.registrarse()
        runCurrent()

        assertTrue(viewModel.estado.value.bloqueado)
        assertEquals(
            MensajeError.Recurso(R.string.error_demasiados_intentos),
            viewModel.estado.value.errorGeneral
        )
        viewModel.registrarse()
        runCurrent()
        assertEquals(1, repositorio.llamadas)

        advanceTimeBy(RegistroViewModel.BLOQUEO_MS)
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
        val viewModel = RegistroViewModel(repositorio, sesion)

        completar(viewModel)
        viewModel.registrarse()
        runCurrent()

        assertEquals(
            MensajeError.Recurso(R.string.error_sin_conexion),
            viewModel.estado.value.errorGeneral
        )
        assertEquals("Ana Gómez", viewModel.estado.value.nombre)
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
        val viewModel = RegistroViewModel(repositorio, sesion)

        completar(viewModel)
        viewModel.registrarse()
        runCurrent()
        assertTrue(viewModel.estado.value.cargando)
        viewModel.registrarse()
        runCurrent()

        assertEquals(1, repositorio.llamadas)

        compuerta.complete(Unit)
        runCurrent()
        assertEquals(RegistroEvento.Autenticado, viewModel.eventos.first())
    }

    @Test
    fun `validacion local aplica los limites del formulario`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val sesion = crearSesion()
        val repositorio = AuthRepositorioFalso()
        val viewModel = RegistroViewModel(repositorio, sesion)

        viewModel.onNombreChange("a".repeat(101))
        viewModel.onCorreoChange("a".repeat(250) + "@ejemplo.com")
        viewModel.onContrasenaChange("corta")
        viewModel.registrarse()
        runCurrent()

        assertEquals(0, repositorio.llamadas)
        assertEquals(
            MensajeError.Recurso(R.string.auth_error_nombre_max),
            viewModel.estado.value.errorNombre
        )
        assertEquals(
            MensajeError.Recurso(R.string.auth_error_correo_max),
            viewModel.estado.value.errorCorreo
        )
        assertEquals(
            MensajeError.Recurso(R.string.auth_error_contrasena_rango),
            viewModel.estado.value.errorContrasena
        )
    }

    private fun completar(viewModel: RegistroViewModel) {
        viewModel.onNombreChange("Ana Gómez")
        viewModel.onCorreoChange("ana@ejemplo.com")
        viewModel.onContrasenaChange("MiPassword123")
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
            SesionAutenticada("jwt-registro")
        ),
        private val compuerta: CompletableDeferred<Unit>? = null
    ) : AuthRepositorio {
        var llamadas = 0
        var ultimoNombre: String? = null
        var ultimoCorreo: String? = null
        var ultimaContrasena: String? = null

        override suspend fun iniciarSesion(
            correo: String,
            contrasena: String
        ): ApiResult<SesionAutenticada> =
            throw IllegalStateException("No usado en RegistroViewModel")

        override suspend fun registrarse(
            nombre: String,
            correo: String,
            contrasena: String
        ): ApiResult<SesionAutenticada> {
            llamadas++
            ultimoNombre = nombre
            ultimoCorreo = correo
            ultimaContrasena = contrasena
            compuerta?.await()
            return resultado
        }
    }
}
