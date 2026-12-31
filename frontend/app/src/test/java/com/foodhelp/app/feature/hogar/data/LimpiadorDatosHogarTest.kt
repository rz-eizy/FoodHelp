package com.foodhelp.app.feature.hogar.data

import com.foodhelp.app.core.network.ApiResult
import com.foodhelp.app.feature.alertas.data.AlertasRepositorio
import com.foodhelp.app.feature.alertas.domain.Alerta
import com.foodhelp.app.feature.inventario.data.InventarioRepositorio
import com.foodhelp.app.feature.inventario.domain.Articulo
import com.foodhelp.app.feature.inventario.domain.CambiosArticulo
import com.foodhelp.app.feature.inventario.domain.Categoria
import com.foodhelp.app.feature.recetas.data.RecetasRepositorio
import com.foodhelp.app.feature.recetas.domain.RecetaDetalle
import com.foodhelp.app.feature.recetas.domain.RecetaSugerida
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertTrue
import org.junit.Test

class LimpiadorDatosHogarTest {
    @Test
    fun `limpiar descarta inventario alertas y recetas en memoria`() = runTest {
        var inventarioLimpiado = false
        var alertasLimpiadas = false
        var recetasLimpiadas = false
        val limpiador = LimpiadorDatosHogarImpl(
            inventarioRepositorio = inventarioFalso { inventarioLimpiado = true },
            alertasRepositorio = alertasFalso { alertasLimpiadas = true },
            recetasRepositorio = recetasFalso { recetasLimpiadas = true }
        )

        limpiador.limpiar()

        assertTrue(inventarioLimpiado)
        assertTrue(alertasLimpiadas)
        assertTrue(recetasLimpiadas)
    }

    private fun inventarioFalso(alLimpiar: () -> Unit): InventarioRepositorio =
        object : InventarioRepositorio {
            override val revision: StateFlow<Int> = MutableStateFlow(0)

            override fun limpiarDatosHogar() = alLimpiar()

            override suspend fun obtenerInventario(): ApiResult<List<Articulo>> = noUsado()

            override suspend fun obtenerArticulo(articuloId: String): ApiResult<Articulo> =
                noUsado()

            override suspend fun crearArticulo(
                nombre: String,
                fechaVencimiento: LocalDate,
                cantidad: Int,
                categoria: Categoria,
                nombreIngles: String?
            ): ApiResult<Articulo> = noUsado()

            override suspend fun restarCantidad(
                articuloId: String,
                cantidad: Int
            ): ApiResult<Articulo> = noUsado()

            override suspend fun actualizarArticulo(
                articuloId: String,
                cambios: CambiosArticulo
            ): ApiResult<Articulo> = noUsado()

            override suspend fun eliminarArticulo(articuloId: String): ApiResult<Unit> = noUsado()
        }

    private fun alertasFalso(alLimpiar: () -> Unit): AlertasRepositorio =
        object : AlertasRepositorio {
            override val noLeidas: StateFlow<Int> = MutableStateFlow(0)

            override fun limpiarDatosHogar() = alLimpiar()

            override suspend fun obtenerAlertas(
                leida: Boolean?,
                pagina: Int,
                tamano: Int
            ): ApiResult<List<Alerta>> = noUsado()

            override suspend fun marcarLeida(alertaId: String): ApiResult<Alerta> = noUsado()

            override suspend fun marcarTodasLeidas(): ApiResult<Int> = noUsado()

            override suspend fun actualizarContador(): ApiResult<Int> = noUsado()
        }

    private fun recetasFalso(alLimpiar: () -> Unit): RecetasRepositorio =
        object : RecetasRepositorio {
            override fun limpiarDatosHogar() = alLimpiar()

            override suspend fun obtenerSugerencias(
                revisionInventario: Int,
                forzar: Boolean
            ): ApiResult<List<RecetaSugerida>> = noUsado()

            override suspend fun obtenerReceta(recetaId: Int): ApiResult<RecetaDetalle> = noUsado()
        }

    private fun noUsado(): Nothing = error("no usado en el test")
}
