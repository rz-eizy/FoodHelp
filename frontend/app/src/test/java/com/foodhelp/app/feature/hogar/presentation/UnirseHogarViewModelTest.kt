package com.foodhelp.app.feature.hogar.presentation

import com.foodhelp.app.R
import com.foodhelp.app.core.network.ApiError
import com.foodhelp.app.core.network.ApiResult
import com.foodhelp.app.core.network.CodigoError
import com.foodhelp.app.core.session.SessionManager
import com.foodhelp.app.core.session.TokenStore
import com.foodhelp.app.core.ui.error.MensajeError
import com.foodhelp.app.feature.cuenta.data.PerfilRepositorio
import com.foodhelp.app.feature.cuenta.domain.Perfil
import com.foodhelp.app.feature.hogar.data.HogarRepositorio
import com.foodhelp.app.feature.hogar.domain.Hogar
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
class UnirseHogarViewModelTest {
    @After
    fun limpiar() {
        Dispatchers.resetMain()
    }

    @Test
    fun `exito se une y va al inventario`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val hogares = HogarRepositorioFalso()
        val viewModel = crearViewModel(hogares = hogares)

        viewModel.onCodigoChange("K7W9MNP2QR")
        viewModel.unirse()
        runCurrent()

        assertEquals(1, hogares.llamadasUnirse)
        assertEquals("K7W9MNP2QR", hogares.ultimoCodigo)
        assertEquals(UnirseHogarEvento.IrAInventario, viewModel.eventos.first())
        assertFalse(viewModel.estado.value.cargando)
    }

    @Test
    fun `codigo se normaliza a mayusculas alfanumericas y maximo diez`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val viewModel = crearViewModel()

        viewModel.onCodigoChange("k7w9-mnp2qr!xyz")
        assertEquals("K7W9MNP2QR", viewModel.estado.value.codigo)

        viewModel.onCodigoChange("abcdefghijklm")
        assertEquals("ABCDEFGHIJ", viewModel.estado.value.codigo)
    }

    @Test
    fun `codigo vacio se valida en local`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val hogares = HogarRepositorioFalso()
        val viewModel = crearViewModel(hogares = hogares)

        viewModel.unirse()
        runCurrent()

        assertEquals(0, hogares.llamadasUnirse)
        assertEquals(
            MensajeError.Recurso(R.string.hogar_error_codigo_obligatorio),
            viewModel.estado.value.errorCodigo
        )
    }

    @Test
    fun `codigo corto se valida en local`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val hogares = HogarRepositorioFalso()
        val viewModel = crearViewModel(hogares = hogares)

        viewModel.onCodigoChange("ABC123")
        viewModel.unirse()
        runCurrent()

        assertEquals(0, hogares.llamadasUnirse)
        assertEquals(
            MensajeError.Recurso(R.string.hogar_error_codigo_longitud),
            viewModel.estado.value.errorCodigo
        )
    }

    @Test
    fun `hogar no encontrado muestra error bajo el codigo`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val hogares = HogarRepositorioFalso(
            resultadoUnirse = error(CodigoError.HOGAR_NO_ENCONTRADO, statusCode = 404)
        )
        val viewModel = crearViewModel(hogares = hogares)

        viewModel.onCodigoChange("K7W9MNP2QR")
        viewModel.unirse()
        runCurrent()

        assertEquals(
            MensajeError.Recurso(R.string.error_hogar_no_encontrado),
            viewModel.estado.value.errorCodigo
        )
    }

    @Test
    fun `expulsado del hogar muestra error bajo el codigo`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val hogares = HogarRepositorioFalso(
            resultadoUnirse = error(CodigoError.EXPULSADO_DEL_HOGAR, statusCode = 403)
        )
        val viewModel = crearViewModel(hogares = hogares)

        viewModel.onCodigoChange("K7W9MNP2QR")
        viewModel.unirse()
        runCurrent()

        assertEquals(
            MensajeError.Recurso(R.string.error_expulsado_del_hogar),
            viewModel.estado.value.errorCodigo
        )
    }

    @Test
    fun `validacion del servidor muestra texto bajo el codigo`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val hogares = HogarRepositorioFalso(
            resultadoUnirse = error(
                CodigoError.VALIDACION,
                statusCode = 400,
                campos = mapOf("codigoHogar" to "El código de invitación no es válido")
            )
        )
        val viewModel = crearViewModel(hogares = hogares)

        viewModel.onCodigoChange("K7W9MNP2QR")
        viewModel.unirse()
        runCurrent()

        assertEquals(
            MensajeError.Texto("El código de invitación no es válido"),
            viewModel.estado.value.errorCodigo
        )
    }

    @Test
    fun `usuario ya en hogar recarga el perfil y va al inventario`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val hogares = HogarRepositorioFalso(
            resultadoUnirse = error(CodigoError.USUARIO_YA_EN_HOGAR, statusCode = 409)
        )
        val perfiles = PerfilRepositorioFalso()
        val viewModel = crearViewModel(hogares = hogares, perfiles = perfiles)

        viewModel.onCodigoChange("K7W9MNP2QR")
        viewModel.unirse()
        runCurrent()

        assertEquals(1, perfiles.llamadas)
        assertEquals(UnirseHogarEvento.IrAInventario, viewModel.eventos.first())
        assertFalse(viewModel.estado.value.cargando)
    }

    @Test
    fun `demasiados intentos bloquea el boton treinta segundos`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val hogares = HogarRepositorioFalso(
            resultadoUnirse = error(CodigoError.DEMASIADOS_INTENTOS, statusCode = 429)
        )
        val viewModel = crearViewModel(hogares = hogares)

        viewModel.onCodigoChange("K7W9MNP2QR")
        viewModel.unirse()
        runCurrent()

        assertTrue(viewModel.estado.value.bloqueado)
        assertEquals(
            MensajeError.Recurso(R.string.error_demasiados_intentos),
            viewModel.estado.value.errorGeneral
        )
        viewModel.unirse()
        runCurrent()
        assertEquals(1, hogares.llamadasUnirse)

        advanceTimeBy(UnirseHogarViewModel.BLOQUEO_MS)
        runCurrent()
        assertFalse(viewModel.estado.value.bloqueado)
    }

    @Test
    fun `doble envio solo llama una vez al repositorio`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val compuerta = CompletableDeferred<Unit>()
        val hogares = HogarRepositorioFalso(compuerta = compuerta)
        val viewModel = crearViewModel(hogares = hogares)

        viewModel.onCodigoChange("K7W9MNP2QR")
        viewModel.unirse()
        runCurrent()
        assertTrue(viewModel.estado.value.cargando)
        viewModel.unirse()
        runCurrent()

        assertEquals(1, hogares.llamadasUnirse)

        compuerta.complete(Unit)
        runCurrent()
        assertEquals(UnirseHogarEvento.IrAInventario, viewModel.eventos.first())
    }

    @Test
    fun `sin red conserva el codigo y muestra error`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val hogares = HogarRepositorioFalso(
            resultadoUnirse = error(CodigoError.SIN_CONEXION)
        )
        val viewModel = crearViewModel(hogares = hogares)

        viewModel.onCodigoChange("K7W9MNP2QR")
        viewModel.unirse()
        runCurrent()

        assertEquals("K7W9MNP2QR", viewModel.estado.value.codigo)
        assertEquals(
            MensajeError.Recurso(R.string.error_sin_conexion),
            viewModel.estado.value.errorGeneral
        )
        assertFalse(viewModel.estado.value.cargando)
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
        hogares: HogarRepositorio = HogarRepositorioFalso(),
        perfiles: PerfilRepositorio = PerfilRepositorioFalso(),
        sesion: SessionManager? = null
    ): UnirseHogarViewModel = UnirseHogarViewModel(
        hogarRepositorio = hogares,
        perfilRepositorio = perfiles,
        sessionManager = sesion ?: crearSesion()
    )

    private fun error(
        codigo: CodigoError,
        statusCode: Int = 0,
        campos: Map<String, String> = emptyMap()
    ): ApiResult<Hogar> = ApiResult.Error(
        ApiError(statusCode = statusCode, codigo = codigo, mensaje = "error", campos = campos)
    )

    private class HogarRepositorioFalso(
        private val resultadoUnirse: ApiResult<Hogar> = ApiResult.Exito(hogarUnirseDePrueba()),
        private val compuerta: CompletableDeferred<Unit>? = null
    ) : HogarRepositorio {
        var llamadasUnirse = 0
            private set
        var ultimoCodigo: String? = null
            private set

        override suspend fun crearHogar(nombre: String): ApiResult<Hogar> =
            throw IllegalStateException("No usado en UnirseHogarViewModel")

        override suspend fun obtenerHogar(codigoHogar: String): ApiResult<Hogar> =
            throw IllegalStateException("No usado en UnirseHogarViewModel")

        override suspend fun expulsarMiembro(usuarioId: String): ApiResult<Unit> =
            throw IllegalStateException("No usado en UnirseHogarViewModel")

        override suspend fun salirDelHogar(): ApiResult<Unit> =
            throw IllegalStateException("No usado en UnirseHogarViewModel")

        override suspend fun unirseAHogar(codigoHogar: String): ApiResult<Hogar> {
            llamadasUnirse++
            ultimoCodigo = codigoHogar
            compuerta?.await()
            return resultadoUnirse
        }
    }

    private class PerfilRepositorioFalso : PerfilRepositorio {
        var llamadas = 0
            private set

        override suspend fun obtenerPerfil(): ApiResult<Perfil> {
            llamadas++
            return ApiResult.Exito(
                Perfil(
                    id = "c1f7b82e-9d21-4f76-88a1-5f053e1ad944",
                    nombre = "Ana Gómez",
                    correo = "ana@ejemplo.com",
                    hogar = null
                )
            )
        }
    }
}

private fun hogarUnirseDePrueba() = Hogar(
    id = "e4b9d032-124b-4a5f-9562-b9e7bdfa1832",
    nombre = "Casa de Campo",
    codigoHogar = "K7W9MNP2QR",
    esPropietario = false,
    usuarios = emptyList()
)
