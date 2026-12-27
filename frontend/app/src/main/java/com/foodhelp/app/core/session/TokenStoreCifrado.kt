package com.foodhelp.app.core.session

import kotlinx.coroutines.CancellationException

class TokenStoreCifrado(private val almacen: AlmacenCifrado, private val cipher: TokenCipher) :
    TokenStore {
    override suspend fun leer(): String? {
        val cifrado = almacen.leerCifrado() ?: return null
        return try {
            cipher.descifrar(cifrado)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            almacen.borrarCifrado()
            null
        }
    }

    override suspend fun guardar(token: String) {
        almacen.guardarCifrado(cipher.cifrar(token))
    }

    override suspend fun borrar() {
        almacen.borrarCifrado()
    }
}
