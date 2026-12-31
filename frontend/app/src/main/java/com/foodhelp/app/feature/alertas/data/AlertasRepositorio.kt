package com.foodhelp.app.feature.alertas.data

import com.foodhelp.app.core.network.ApiErrorParser
import com.foodhelp.app.core.network.ApiResult
import com.foodhelp.app.core.network.safeApiCall
import com.foodhelp.app.feature.alertas.domain.Alerta
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

interface AlertasRepositorio {
    val noLeidas: StateFlow<Int>

    fun limpiarDatosHogar() = Unit

    suspend fun obtenerAlertas(
        leida: Boolean?,
        pagina: Int,
        tamano: Int = TAMANO_PAGINA_ALERTAS
    ): ApiResult<List<Alerta>>

    suspend fun marcarLeida(alertaId: String): ApiResult<Alerta>

    suspend fun marcarTodasLeidas(): ApiResult<Int>

    suspend fun actualizarContador(): ApiResult<Int>
}

class AlertasRepositorioImpl @Inject constructor(
    private val api: AlertasApi,
    private val errorParser: ApiErrorParser
) : AlertasRepositorio {
    private val _noLeidas = MutableStateFlow(0)
    override val noLeidas: StateFlow<Int> = _noLeidas.asStateFlow()

    override fun limpiarDatosHogar() {
        _noLeidas.value = 0
    }

    override suspend fun obtenerAlertas(
        leida: Boolean?,
        pagina: Int,
        tamano: Int
    ): ApiResult<List<Alerta>> = when (
        val resultado = safeApiCall(errorParser) {
            api.obtenerAlertas(page = pagina, size = tamano, leida = leida)
        }
    ) {
        is ApiResult.Exito -> ApiResult.Exito(resultado.datos.map { it.aDominio() })
        is ApiResult.Error -> resultado
    }

    override suspend fun marcarLeida(alertaId: String): ApiResult<Alerta> = when (
        val resultado = safeApiCall(errorParser) {
            api.marcarLeida(alertaId)
        }
    ) {
        is ApiResult.Exito -> {
            _noLeidas.update { (it - 1).coerceAtLeast(0) }
            ApiResult.Exito(resultado.datos.aDominio())
        }

        is ApiResult.Error -> resultado
    }

    override suspend fun marcarTodasLeidas(): ApiResult<Int> = when (
        val resultado = safeApiCall(errorParser) {
            api.marcarTodasLeidas()
        }
    ) {
        is ApiResult.Exito -> {
            _noLeidas.value = 0
            ApiResult.Exito(resultado.datos.actualizadas)
        }

        is ApiResult.Error -> resultado
    }

    override suspend fun actualizarContador(): ApiResult<Int> = when (
        val resultado = safeApiCall(errorParser) {
            api.obtenerContador()
        }
    ) {
        is ApiResult.Exito -> {
            val noLeidas = resultado.datos.noLeidas
            _noLeidas.value = noLeidas
            ApiResult.Exito(noLeidas)
        }

        is ApiResult.Error -> resultado
    }
}

const val TAMANO_PAGINA_ALERTAS = 50
