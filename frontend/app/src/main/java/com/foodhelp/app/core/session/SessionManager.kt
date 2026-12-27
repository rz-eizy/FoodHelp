package com.foodhelp.app.core.session

import com.foodhelp.app.core.di.ApplicationScope
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class SessionManager @Inject constructor(
    private val tokenStore: TokenStore,
    @ApplicationScope private val scope: CoroutineScope
) : TokenProvider,
    SesionExpiradaHandler {
    sealed interface Estado {
        data object Cargando : Estado
        data object SinSesion : Estado
        data object ConSesion : Estado
    }

    private val _estado = MutableStateFlow<Estado>(Estado.Cargando)
    val estado: StateFlow<Estado> = _estado.asStateFlow()

    @Volatile
    private var tokenEnMemoria: String? = null

    private val mutex = Mutex()

    suspend fun restaurar() {
        val valorGuardado = mutex.withLock { tokenStore.leer() }
        tokenEnMemoria = valorGuardado
        _estado.value = if (valorGuardado.isNullOrBlank()) {
            Estado.SinSesion
        } else {
            Estado.ConSesion
        }
    }

    fun iniciar(token: String) {
        tokenEnMemoria = token
        _estado.value = Estado.ConSesion
        persistir { guardar(token) }
    }

    fun cerrar() {
        tokenEnMemoria = null
        _estado.value = Estado.SinSesion
        persistir { borrar() }
    }

    override fun getToken(): String? = tokenEnMemoria

    override fun onSesionExpirada() {
        cerrar()
    }

    private fun persistir(operacion: suspend TokenStore.() -> Unit) {
        scope.launch {
            mutex.withLock { tokenStore.operacion() }
        }
    }
}
