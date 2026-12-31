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
class CrearHogarViewModelTest {
    @After
    fun limpiar() {
        Dispatchers.resetMain()
    }

    @Test
    fun `exito crea hogar y emite codigo creado`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val hogares = HogarRepositorioFalso()
        val viewModel = crearViewModel(hogares = hogares)

        viewModel.onNombreChange("  Casa de Campo  ")
        viewModel.crear()
        runCurrent()

        assertEquals(1, hogares.llamadasCrear)
        assertEquals("Casa de Campo", hogares.ultimoNombre)
        assertEquals(CrearHogarEvento.IrACodigoCreado("K7W9MNP2QR"), viewModel.eventos.first())
        assertFalse(viewModel.estado.value.cargando)
    }

    @Test
    fun `nombre vacio se valida en local`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val hogares = HogarRepositorioFalso()
        val viewModel = crearViewModel(hogares = hogares)

        viewModel.onNombreChange("   ")
        viewModel.crear()
        runCurrent()

        assertEquals(0, hogares.llamadasCrear)
        assertEquals(
            MensajeError.Recurso(R.string.hogar_error_nombre_obligatorio),
            viewModel.estado.value.errorNombre
        )
    }

    @Test
    fun `nombre mayor a cien se valida en local`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val hogares = HogarRepositorioFalso()
        val viewModel = crearViewModel(hogares = hogares)

        viewModel.onNombreChange("a".repeat(101))
        viewModel.crear()
        runCurrent()

        assertEquals(0, hogares.llamadasCrear)
        assertEquals(
            MensajeError.Recurso(R.string.hogar_error_nombre_max),
            viewModel.estado.value.errorNombre
        )
    }

    @Test
    fun `validacion del servidor muestra error bajo el nombre`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val hogares = HogarRepositorioFalso(
            resultadoCrear = error(
                CodigoError.VALIDACION,
                statusCode = 400,
                campos = mapOf("nombre" to "El nombre no puede superar 100 caracteres")
            )
        )
        val viewModel = crearViewModel(hogares = hogares)

        viewModel.onNombreChange("Casa de Campo")
        viewModel.crear()
        runCurrent()

        assertEquals(
            MensajeError.Texto("El nombre no puede superar 100 caracteres"),
            viewModel.estado.value.errorNombre
        )
    }

    @Test
    fun `campo desconocido en validacion muestra snackbar generico`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val hogares = HogarRepositorioFalso(
            resultadoCrear = error(
                CodigoError.VALIDACION,
                statusCode = 400,
                campos = mapOf("otro" to "Valor inválido")
            )
        )
        val viewModel = crearViewModel(hogares = hogares)

        viewModel.onNombreChange("Casa de Campo")
        viewModel.crear()
        runCurrent()

        val evento = viewModel.eventos.first() as CrearHogarEvento.MostrarSnackbar
        assertEquals(R.string.error_generico, evento.mensaje)
    }

    @Test
    fun `usuario ya en hogar recarga el perfil y va al inventario`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val hogares = HogarRepositorioFalso(
            resultadoCrear = error(CodigoError.USUARIO_YA_EN_HOGAR, statusCode = 409)
        )
        val perfiles = PerfilRepositorioFalso()
        val viewModel = crearViewModel(hogares = hogares, perfiles = perfiles)

        viewModel.onNombreChange("Casa de Campo")
        viewModel.crear()
        runCurrent()

        assertEquals(1, perfiles.llamadas)
        assertEquals(CrearHogarEvento.IrAInventario, viewModel.eventos.first())
        assertFalse(viewModel.estado.value.cargando)
    }

    @Test
    fun `doble envio solo llama una vez al repositorio`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val compuerta = CompletableDeferred<Unit>()
        val hogares = HogarRepositorioFalso(compuerta = compuerta)
        val viewModel = crearViewModel(hogares = hogares)

        viewModel.onNombreChange("Casa de Campo")
        viewModel.crear()
        runCurrent()
        assertTrue(viewModel.estado.value.cargando)
        viewModel.crear()
        runCurrent()

        assertEquals(1, hogares.llamadasCrear)

        compuerta.complete(Unit)
        runCurrent()
        assertEquals(CrearHogarEvento.IrACodigoCreado("K7W9MNP2QR"), viewModel.eventos.first())
    }

    @Test
    fun `sin red conserva lo escrito y muestra error`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val hogares = HogarRepositorioFalso(
            resultadoCrear = error(CodigoError.SIN_CONEXION)
        )
        val viewModel = crearViewModel(hogares = hogares)

        viewModel.onNombreChange("Casa de Campo")
        viewModel.crear()
        runCurrent()

        assertEquals("Casa de Campo", viewModel.estado.value.nombre)
        assertEquals(
            MensajeError.Recurso(R.string.error_sin_conexion),
            viewModel.estado.value.errorGeneral
        )
        assertFalse(viewModel.estado.value.cargando)
    }

    @Test
    fun `demasiados intentos bloquea el boton treinta segundos`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val hogares = HogarRepositorioFalso(
            resultadoCrear = error(CodigoError.DEMASIADOS_INTENTOS, statusCode = 429)
        )
        val viewModel = crearViewModel(hogares = hogares)

        viewModel.onNombreChange("Casa de Campo")
        viewModel.crear()
        runCurrent()

        assertTrue(viewModel.estado.value.bloqueado)
        assertEquals(
            MensajeError.Recurso(R.string.error_demasiados_intentos),
            viewModel.estado.value.errorGeneral
        )
        viewModel.crear()
        runCurrent()
        assertEquals(1, hogares.llamadasCrear)

        advanceTimeBy(CrearHogarViewModel.BLOQUEO_MS)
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
        hogares: HogarRepositorio = HogarRepositorioFalso(),
        perfiles: PerfilRepositorio = PerfilRepositorioFalso(),
        sesion: SessionManager? = null
    ): CrearHogarViewModel = CrearHogarViewModel(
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
        private val resultadoCrear: ApiResult<Hogar> = ApiResult.Exito(hogarDePrueba()),
        private val compuerta: CompletableDeferred<Unit>? = null
    ) : HogarRepositorio {
        var llamadasCrear = 0
            private set
        var ultimoNombre: String? = null
            private set

        override suspend fun crearHogar(nombre: String): ApiResult<Hogar> {
            llamadasCrear++
            ultimoNombre = nombre
            compuerta?.await()
            return resultadoCrear
        }

        override suspend fun unirseAHogar(codigoHogar: String): ApiResult<Hogar> =
            throw IllegalStateException("No usado en CrearHogarViewModel")

        override suspend fun obtenerHogar(codigoHogar: String): ApiResult<Hogar> =
            throw IllegalStateException("No usado en CrearHogarViewModel")

        override suspend fun expulsarMiembro(usuarioId: String): ApiResult<Unit> =
            throw IllegalStateException("No usado en CrearHogarViewModel")

        override suspend fun salirDelHogar(): ApiResult<Unit> =
            throw IllegalStateException("No usado en CrearHogarViewModel")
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

private fun hogarDePrueba() = Hogar(
    id = "e4b9d032-124b-4a5f-9562-b9e7bdfa1832",
    nombre = "Casa de Campo",
    codigoHogar = "K7W9MNP2QR",
    esPropietario = true,
    usuarios = emptyList()
)
