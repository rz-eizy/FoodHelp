package com.foodhelp.app.core.session

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SessionManagerTest {
    private lateinit var store: TokenStoreEnMemoria
    private lateinit var scope: CoroutineScope
    private lateinit var gestor: SessionManager

    @Before
    fun preparar() {
        store = TokenStoreEnMemoria()
        scope = CoroutineScope(UnconfinedTestDispatcher())
        gestor = SessionManager(store, scope)
    }

    @After
    fun limpiar() {
        scope.cancel()
    }

    @Test
    fun `el estado inicial es cargando`() {
        assertEquals(SessionManager.Estado.Cargando, gestor.estado.value)
        assertNull(gestor.getToken())
    }

    @Test
    fun `restaurar sin token deja la sesion sin autenticar`() = runTest {
        gestor.restaurar()

        assertEquals(SessionManager.Estado.SinSesion, gestor.estado.value)
        assertNull(gestor.getToken())
    }

    @Test
    fun `restaurar con token expone el token al provider`() = runTest {
        store.guardar("jwt-guardado")

        gestor.restaurar()

        assertEquals(SessionManager.Estado.ConSesion, gestor.estado.value)
        assertEquals("jwt-guardado", gestor.getToken())
    }

    @Test
    fun `iniciar guarda el token y lo expone al provider`() = runTest {
        gestor.iniciar("jwt-nuevo")

        assertEquals(SessionManager.Estado.ConSesion, gestor.estado.value)
        assertEquals("jwt-nuevo", gestor.getToken())
        assertEquals("jwt-nuevo", store.leer())
    }

    @Test
    fun `cerrar borra el token en memoria y en el almacen`() = runTest {
        gestor.iniciar("jwt-nuevo")

        gestor.cerrar()

        assertEquals(SessionManager.Estado.SinSesion, gestor.estado.value)
        assertNull(gestor.getToken())
        assertNull(store.leer())
    }

    @Test
    fun `sesionExpirada borra el token en memoria y en el almacen`() = runTest {
        gestor.iniciar("jwt-nuevo")

        gestor.onSesionExpirada()

        assertEquals(SessionManager.Estado.SinSesion, gestor.estado.value)
        assertNull(gestor.getToken())
        assertNull(store.leer())
    }

    @Test
    fun `restaurar con texto cifrado corrupto limpia el almacen sin lanzar excepcion`() = runTest {
        val almacen = AlmacenEnMemoria().apply { guardarCifrado("invalido") }
        val gestorCifrado = SessionManager(TokenStoreCifrado(almacen, CipherFalso()), scope)

        gestorCifrado.restaurar()

        assertEquals(SessionManager.Estado.SinSesion, gestorCifrado.estado.value)
        assertNull(gestorCifrado.getToken())
        assertNull(almacen.leerCifrado())
    }

    private class TokenStoreEnMemoria : TokenStore {
        private var valor: String? = null

        override suspend fun leer(): String? = valor

        override suspend fun guardar(token: String) {
            valor = token
        }

        override suspend fun borrar() {
            valor = null
        }
    }

    private class AlmacenEnMemoria : AlmacenCifrado {
        var valor: String? = null

        override suspend fun leerCifrado(): String? = valor

        override suspend fun guardarCifrado(valor: String) {
            this.valor = valor
        }

        override suspend fun borrarCifrado() {
            valor = null
        }
    }

    private class CipherFalso : TokenCipher {
        override fun cifrar(texto: String): String = "cifrado:$texto"

        override fun descifrar(cifrado: String): String {
            if (!cifrado.startsWith("cifrado:")) {
                throw IllegalArgumentException("Texto cifrado corrupto")
            }
            return cifrado.removePrefix("cifrado:")
        }
    }
}
