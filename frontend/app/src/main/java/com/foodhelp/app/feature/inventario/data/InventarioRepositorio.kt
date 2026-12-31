package com.foodhelp.app.feature.inventario.data

import com.foodhelp.app.core.network.ApiErrorParser
import com.foodhelp.app.core.network.ApiResult
import com.foodhelp.app.core.network.safeApiCall
import com.foodhelp.app.feature.inventario.domain.Articulo
import com.foodhelp.app.feature.inventario.domain.CambiosArticulo
import com.foodhelp.app.feature.inventario.domain.Categoria
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

interface InventarioRepositorio {
    val revision: StateFlow<Int>

    fun limpiarDatosHogar() = Unit

    suspend fun obtenerInventario(): ApiResult<List<Articulo>>

    suspend fun obtenerArticulo(articuloId: String): ApiResult<Articulo>

    suspend fun crearArticulo(
        nombre: String,
        fechaVencimiento: LocalDate,
        cantidad: Int,
        categoria: Categoria,
        nombreIngles: String?
    ): ApiResult<Articulo>

    suspend fun restarCantidad(articuloId: String, cantidad: Int = 1): ApiResult<Articulo>

    suspend fun actualizarArticulo(
        articuloId: String,
        cambios: CambiosArticulo
    ): ApiResult<Articulo>

    suspend fun eliminarArticulo(articuloId: String): ApiResult<Unit>
}

class InventarioRepositorioImpl @Inject constructor(
    private val api: InventarioApi,
    private val errorParser: ApiErrorParser
) : InventarioRepositorio {
    private val _revision = MutableStateFlow(0)
    override val revision: StateFlow<Int> = _revision.asStateFlow()

    override fun limpiarDatosHogar() {
        _revision.value = 0
    }

    override suspend fun obtenerInventario(): ApiResult<List<Articulo>> {
        val articulos = mutableListOf<Articulo>()
        var pagina = 0
        while (true) {
            when (
                val resultado = safeApiCall(errorParser) {
                    api.obtenerInventario(page = pagina, size = TAMANO_PAGINA)
                }
            ) {
                is ApiResult.Exito -> {
                    articulos += resultado.datos.map { it.aDominio() }
                    if (resultado.datos.size < TAMANO_PAGINA) break
                    pagina++
                }

                is ApiResult.Error -> return resultado
            }
        }
        return ApiResult.Exito(articulos)
    }

    override suspend fun obtenerArticulo(articuloId: String): ApiResult<Articulo> = when (
        val resultado = safeApiCall(errorParser) {
            api.obtenerArticulo(articuloId)
        }
    ) {
        is ApiResult.Exito -> ApiResult.Exito(resultado.datos.aDominio())
        is ApiResult.Error -> resultado
    }

    override suspend fun crearArticulo(
        nombre: String,
        fechaVencimiento: LocalDate,
        cantidad: Int,
        categoria: Categoria,
        nombreIngles: String?
    ): ApiResult<Articulo> = when (
        val resultado = safeApiCall(errorParser) {
            api.crearArticulo(
                CrearArticuloRequestDto(
                    nombre = nombre,
                    fechaVencimiento = fechaVencimiento,
                    cantidad = cantidad,
                    categoria = categoria.name,
                    nombreIngles = nombreIngles?.trim()?.takeIf { it.isNotEmpty() }
                )
            )
        }
    ) {
        is ApiResult.Exito -> {
            notificarCambio()
            ApiResult.Exito(resultado.datos.aDominio())
        }

        is ApiResult.Error -> resultado
    }

    override suspend fun restarCantidad(articuloId: String, cantidad: Int): ApiResult<Articulo> =
        when (
            val resultado = safeApiCall(errorParser) {
                api.restarCantidad(articuloId, RestarCantidadRequestDto(cantidad))
            }
        ) {
            is ApiResult.Exito -> {
                notificarCambio()
                ApiResult.Exito(resultado.datos.aDominio())
            }

            is ApiResult.Error -> resultado
        }

    override suspend fun actualizarArticulo(
        articuloId: String,
        cambios: CambiosArticulo
    ): ApiResult<Articulo> = when (
        val resultado = safeApiCall(errorParser) {
            api.actualizarArticulo(articuloId, cambios.aDto())
        }
    ) {
        is ApiResult.Exito -> {
            notificarCambio()
            ApiResult.Exito(resultado.datos.aDominio())
        }

        is ApiResult.Error -> resultado
    }

    override suspend fun eliminarArticulo(articuloId: String): ApiResult<Unit> = when (
        val resultado = safeApiCall(errorParser) {
            api.eliminarArticulo(articuloId)
        }
    ) {
        is ApiResult.Exito -> {
            notificarCambio()
            ApiResult.Exito(Unit)
        }

        is ApiResult.Error -> resultado
    }

    private fun notificarCambio() {
        _revision.update { it + 1 }
    }

    companion object {
        const val TAMANO_PAGINA = 100
    }
}
