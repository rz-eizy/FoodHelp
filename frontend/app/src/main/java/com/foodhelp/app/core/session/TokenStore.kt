package com.foodhelp.app.core.session

interface TokenStore {
    suspend fun leer(): String?

    suspend fun guardar(token: String)

    suspend fun borrar()
}
