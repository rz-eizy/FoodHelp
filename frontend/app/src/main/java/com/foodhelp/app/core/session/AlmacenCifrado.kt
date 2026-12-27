package com.foodhelp.app.core.session

interface AlmacenCifrado {
    suspend fun leerCifrado(): String?

    suspend fun guardarCifrado(valor: String)

    suspend fun borrarCifrado()
}
