package com.foodhelp.app.core.session

interface TokenCipher {
    fun cifrar(texto: String): String

    fun descifrar(cifrado: String): String
}
