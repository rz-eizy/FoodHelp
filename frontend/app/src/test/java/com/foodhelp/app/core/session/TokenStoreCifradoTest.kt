package com.foodhelp.app.core.session

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TokenStoreCifradoTest {
    private val almacen = AlmacenEnMemoria()
    private val cipher = CipherFalso()
    private val store = TokenStoreCifrado(almacen, cipher)

    @Test
    fun `guardar cifra el valor y leer devuelve el token`() = runTest {
        store.guardar("jwt-de-prueba")

        assertEquals("cifrado:jwt-de-prueba", almacen.leerCifrado())
        assertEquals("jwt-de-prueba", store.leer())
    }

    @Test
    fun `leer sin valor guardado devuelve nulo`() = runTest {
        assertNull(store.leer())
    }

    @Test
    fun `leer con texto cifrado corrupto borra el valor y devuelve nulo`() = runTest {
        almacen.guardarCifrado("texto-corrupto")

        assertNull(store.leer())
        assertNull(almacen.leerCifrado())
    }

    @Test
    fun `borrar elimina el valor cifrado`() = runTest {
        store.guardar("jwt-de-prueba")

        store.borrar()

        assertNull(almacen.leerCifrado())
    }

    private class AlmacenEnMemoria : AlmacenCifrado {
        private var valor: String? = null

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
