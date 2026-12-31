package com.foodhelp.app.feature.hogar.presentation

import com.foodhelp.app.R
import com.foodhelp.app.core.network.ApiError
import com.foodhelp.app.core.network.ApiResult
import com.foodhelp.app.core.network.CodigoError
import com.foodhelp.app.core.session.SessionManager
import com.foodhelp.app.core.session.TokenStore
import com.foodhelp.app.feature.cuenta.data.PerfilRepositorio
import com.foodhelp.app.feature.cuenta.domain.HogarResumen
import com.foodhelp.app.feature.cuenta.domain.Perfil
import com.foodhelp.app.feature.hogar.data.HogarRepositorio
import com.foodhelp.app.feature.hogar.data.LimpiadorDatosHogar
import com.foodhelp.app.feature.hogar.domain.Hogar
import com.foodhelp.app.feature.hogar.domain.MiembroHogar
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
class MiHogarViewModelTest {
    @After
    fun limpiar() {
        Dispatchers.resetMain()
    }

    @Test
    fun `carga el hogar usando el codigo del perfil`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val hogares = HogarRepositorioFalso()
        val viewModel = crearViewModel(hogares = hogares)

        viewModel.alVolver()
        runCurrent()

        assertEquals(1, hogares.llamadasObtener)
        assertEquals("K7W9MNP2QR", hogares.ultimoCodigo)
        val estado = viewModel.estado.value
        assertFalse(estado.cargandoInicial)
        assertEquals("Casa de Campo", estado.hogar?.nombre)
        assertEquals(2, estado.hogar?.usuarios?.size)
        assertNull(estado.errorCarga)
    }

    @Test
    fun `perfil sin hogar limpia los datos y va a bienvenida`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val perfiles = PerfilRepositorioFalso(sinHogar = true)
        val limpiador = LimpiadorFalso()
        val viewModel = crearViewModel(perfiles = perfiles, limpiador = limpiador)

        viewModel.alVolver()
        runCurrent()

        assertEquals(1, limpiador.llamadas)
        assertEquals(MiHogarEvento.IrABienvenidaHogar, viewModel.eventos.first())
    }

    @Test
    fun `propietario expulsa a un integrante`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val hogares = HogarRepositorioFalso()
        val viewModel = crearViewModel(hogares = hogares)
        viewModel.alVolver()
        runCurrent()

        val integrante = viewModel.estado.value.hogar!!.usuarios.first { !it.esPropietario }
        viewModel.expulsar(integrante)
        runCurrent()

        assertEquals(1, hogares.llamadasExpulsar)
        assertEquals("9f8432a1-55bb-4770-bc10-1845bbcd4123", hogares.ultimoExpulsado)
        assertEquals(1, viewModel.estado.value.hogar?.usuarios?.size)
        assertNull(viewModel.estado.value.expulsandoId)
    }

    @Test
    fun `no propietario muestra aviso y recarga el hogar`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val hogares = HogarRepositorioFalso(
            resultadoExpulsar = error(CodigoError.NO_PROPIETARIO, statusCode = 403)
        )
        val viewModel = crearViewModel(hogares = hogares)
        viewModel.alVolver()
        runCurrent()

        val integrante = viewModel.estado.value.hogar!!.usuarios.first { !it.esPropietario }
        viewModel.expulsar(integrante)
        runCurrent()

        assertEquals(
            MiHogarEvento.MostrarSnackbar(R.string.error_no_propietario),
            viewModel.eventos.first()
        )
        assertEquals(2, hogares.llamadasObtener)
        assertNull(viewModel.estado.value.expulsandoId)
    }

    @Test
    fun `miembro no encontrado muestra aviso y recarga el hogar`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val hogares = HogarRepositorioFalso(
            resultadoExpulsar = error(CodigoError.MIEMBRO_NO_ENCONTRADO, statusCode = 404)
        )
        val viewModel = crearViewModel(hogares = hogares)
        viewModel.alVolver()
        runCurrent()

        val integrante = viewModel.estado.value.hogar!!.usuarios.first { !it.esPropietario }
        viewModel.expulsar(integrante)
        runCurrent()

        assertEquals(
            MiHogarEvento.MostrarSnackbar(R.string.error_miembro_no_encontrado),
            viewModel.eventos.first()
        )
        assertEquals(2, hogares.llamadasObtener)
        assertNull(viewModel.estado.value.expulsandoId)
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
        hogares: HogarRepositorio = HogarRepositorioFalso(),
        limpiador: LimpiadorDatosHogar = LimpiadorFalso(),
        sesion: SessionManager? = null
    ): MiHogarViewModel = MiHogarViewModel(
        perfilRepositorio = perfiles,
        hogarRepositorio = hogares,
        limpiadorDatosHogar = limpiador,
        sessionManager = sesion ?: crearSesion()
    )

    private class LimpiadorFalso : LimpiadorDatosHogar {
        var llamadas = 0
            private set

        override fun limpiar() {
            llamadas++
        }
    }

    private class PerfilRepositorioFalso(private val sinHogar: Boolean = false) :
        PerfilRepositorio {
        override suspend fun obtenerPerfil(): ApiResult<Perfil> = ApiResult.Exito(
            Perfil(
                id = "c1f7b82e-9d21-4f76-88a1-5f053e1ad944",
                nombre = "Ana Gómez",
                correo = "ana@ejemplo.com",
                hogar = if (sinHogar) {
                    null
                } else {
                    HogarResumen(
                        id = "e4b9d032-124b-4a5f-9562-b9e7bdfa1832",
                        nombre = "Casa de Campo",
                        codigoHogar = "K7W9MNP2QR",
                        esPropietario = true
                    )
                }
            )
        )
    }

    private class HogarRepositorioFalso(
        private val resultadoObtener: ApiResult<Hogar> = exito(hogarDePrueba()),
        private val resultadoExpulsar: ApiResult<Unit> = ApiResult.Exito(Unit)
    ) : HogarRepositorio {
        var llamadasObtener = 0
            private set
        var ultimoCodigo: String? = null
            private set
        var llamadasExpulsar = 0
            private set
        var ultimoExpulsado: String? = null
            private set

        override suspend fun crearHogar(nombre: String): ApiResult<Hogar> =
            throw IllegalStateException("No usado en MiHogarViewModel")

        override suspend fun unirseAHogar(codigoHogar: String): ApiResult<Hogar> =
            throw IllegalStateException("No usado en MiHogarViewModel")

        override suspend fun obtenerHogar(codigoHogar: String): ApiResult<Hogar> {
            llamadasObtener++
            ultimoCodigo = codigoHogar
            return resultadoObtener
        }

        override suspend fun expulsarMiembro(usuarioId: String): ApiResult<Unit> {
            llamadasExpulsar++
            ultimoExpulsado = usuarioId
            return resultadoExpulsar
        }

        override suspend fun salirDelHogar(): ApiResult<Unit> =
            throw IllegalStateException("No usado en MiHogarViewModel")
    }

    companion object {
        private const val ID_ANA = "c1f7b82e-9d21-4f76-88a1-5f053e1ad944"
        private const val ID_CARLOS = "9f8432a1-55bb-4770-bc10-1845bbcd4123"

        fun hogarDePrueba(esPropietario: Boolean = true): Hogar = Hogar(
            id = "e4b9d032-124b-4a5f-9562-b9e7bdfa1832",
            nombre = "Casa de Campo",
            codigoHogar = "K7W9MNP2QR",
            esPropietario = esPropietario,
            usuarios = listOf(
                MiembroHogar(
                    id = ID_ANA,
                    nombre = "Ana Gómez",
                    esPropietario = esPropietario
                ),
                MiembroHogar(
                    id = ID_CARLOS,
                    nombre = "Carlos López",
                    esPropietario = !esPropietario
                )
            )
        )

        fun exito(hogar: Hogar): ApiResult<Hogar> = ApiResult.Exito(hogar)

        fun error(codigo: CodigoError, statusCode: Int = 0): ApiResult<Unit> = ApiResult.Error(
            ApiError(statusCode = statusCode, codigo = codigo, mensaje = "error")
        )
    }
}
