package com.foodhelp.app.feature.inventario.presentation

import androidx.annotation.StringRes
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.foodhelp.app.R
import com.foodhelp.app.core.ui.component.EmptyState
import com.foodhelp.app.core.ui.component.ErrorState
import com.foodhelp.app.core.ui.component.FoodFilterChip
import com.foodhelp.app.core.ui.component.LoadingSkeleton
import com.foodhelp.app.core.ui.component.ProductRow
import com.foodhelp.app.core.ui.error.aTexto
import com.foodhelp.app.core.ui.theme.FoodHelpTheme
import com.foodhelp.app.feature.inventario.domain.Articulo
import com.foodhelp.app.feature.inventario.domain.Categoria
import java.time.LocalDate

@Composable
fun InventarioRoute(
    onIrADetalle: (String) -> Unit,
    onIrALogin: () -> Unit,
    onIrABienvenidaHogar: () -> Unit,
    onSnackbar: (Int) -> Unit,
    viewModel: InventarioViewModel = hiltViewModel()
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.eventos.collect { evento ->
            when (evento) {
                is InventarioEvento.MostrarSnackbar -> onSnackbar(evento.mensaje)
                InventarioEvento.IrALogin -> onIrALogin()
                InventarioEvento.IrABienvenidaHogar -> onIrABienvenidaHogar()
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.alVolver()
    }

    InventarioScreen(
        estado = estado,
        onFiltroChange = viewModel::seleccionarFiltro,
        onReintentar = viewModel::reintentar,
        onIrADetalle = onIrADetalle,
        onRestar = viewModel::onRestar,
        onConfirmarUltimaUnidad = viewModel::confirmarRestarUltima,
        onCancelarUltimaUnidad = viewModel::cancelarRestarUltima,
        onAbrirAgregar = viewModel::abrirAgregar,
        accionesAgregar = AgregarProductoAcciones(
            onNombreChange = viewModel::onAgregarNombreChange,
            onCantidadChange = viewModel::onAgregarCantidadChange,
            onFechaSeleccionada = viewModel::onAgregarFechaSeleccionada,
            onCategoriaChange = viewModel::onAgregarCategoriaChange,
            onNombreInglesChange = viewModel::onAgregarNombreInglesChange,
            onToggleMasOpciones = viewModel::alternarMasOpcionesAgregar,
            onGuardar = viewModel::guardarProducto,
            onCerrar = viewModel::cerrarAgregar
        )
    )
}

@Composable
fun InventarioScreen(
    estado: InventarioUiState,
    onFiltroChange: (FiltroInventario) -> Unit,
    onReintentar: () -> Unit,
    onIrADetalle: (String) -> Unit,
    onRestar: (Articulo) -> Unit,
    onConfirmarUltimaUnidad: () -> Unit,
    onCancelarUltimaUnidad: () -> Unit,
    onAbrirAgregar: () -> Unit,
    accionesAgregar: AgregarProductoAcciones,
    modifier: Modifier = Modifier
) {
    val mostrarErrorCompleto = estado.errorCarga != null && estado.articulos.isEmpty()
    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            when {
                estado.cargandoInicial -> LoadingSkeleton(
                    modifier = Modifier.padding(16.dp)
                )

                mostrarErrorCompleto -> ErrorState(
                    mensaje = estado.errorCarga.aTexto(),
                    onReintentar = onReintentar,
                    modifier = Modifier.align(Alignment.Center)
                )

                else -> Column(modifier = Modifier.fillMaxSize()) {
                    FiltrosInventario(
                        estado = estado,
                        onFiltroChange = onFiltroChange
                    )
                    ContenidoInventario(
                        estado = estado,
                        onIrADetalle = onIrADetalle,
                        onRestar = onRestar
                    )
                }
            }
            if (!estado.cargandoInicial && !mostrarErrorCompleto) {
                ExtendedFloatingActionButton(
                    onClick = onAbrirAgregar,
                    icon = {
                        Icon(
                            painter = painterResource(R.drawable.ic_agregar),
                            contentDescription = null
                        )
                    },
                    text = { Text(text = stringResource(R.string.inventario_agregar)) },
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(16.dp)
                )
            }
        }
    }
    if (estado.agregar.visible) {
        AgregarProductoSheet(
            estado = estado.agregar,
            hoy = estado.hoy,
            acciones = accionesAgregar
        )
    }
    val ultimaUnidad = estado.dialogoUltimaUnidad
    if (ultimaUnidad != null) {
        AlertDialog(
            onDismissRequest = onCancelarUltimaUnidad,
            text = {
                Text(
                    text = stringResource(
                        R.string.inventario_ultima_unidad,
                        ultimaUnidad.nombre
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = onConfirmarUltimaUnidad) {
                    Text(text = stringResource(R.string.inventario_sacar))
                }
            },
            dismissButton = {
                TextButton(onClick = onCancelarUltimaUnidad) {
                    Text(text = stringResource(R.string.inventario_cancelar))
                }
            }
        )
    }
}

@Composable
private fun FiltrosInventario(
    estado: InventarioUiState,
    onFiltroChange: (FiltroInventario) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FoodFilterChip(
            etiqueta = stringResource(
                R.string.inventario_filtro_todos,
                estado.articulos.size
            ),
            seleccionado = estado.filtro == FiltroInventario.TODOS,
            onClick = { onFiltroChange(FiltroInventario.TODOS) }
        )
        FoodFilterChip(
            etiqueta = stringResource(
                R.string.inventario_filtro_vencidos,
                estado.conteoVencidos
            ),
            seleccionado = estado.filtro == FiltroInventario.VENCIDOS,
            onClick = { onFiltroChange(FiltroInventario.VENCIDOS) }
        )
        FoodFilterChip(
            etiqueta = stringResource(
                R.string.inventario_filtro_proximos,
                estado.conteoProximos
            ),
            seleccionado = estado.filtro == FiltroInventario.PROXIMOS,
            onClick = { onFiltroChange(FiltroInventario.PROXIMOS) }
        )
        FoodFilterChip(
            etiqueta = stringResource(
                R.string.inventario_filtro_mas_adelante,
                estado.conteoMasAdelante
            ),
            seleccionado = estado.filtro == FiltroInventario.MAS_ADELANTE,
            onClick = { onFiltroChange(FiltroInventario.MAS_ADELANTE) }
        )
    }
}

@Composable
private fun ContenidoInventario(
    estado: InventarioUiState,
    onIrADetalle: (String) -> Unit,
    onRestar: (Articulo) -> Unit
) {
    when {
        estado.articulos.isEmpty() -> Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            EmptyState(
                mensaje = stringResource(R.string.inventario_vacio),
                modifier = Modifier.padding(16.dp)
            )
        }

        estado.articulosFiltrados.isEmpty() -> Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            EmptyState(
                mensaje = stringResource(mensajeFiltroVacio(estado.filtro)),
                modifier = Modifier.padding(16.dp)
            )
        }

        estado.filtro == FiltroInventario.TODOS -> LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = 96.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            estado.seccionesTodos.forEach { seccion ->
                item(key = "seccion-${seccion.seccion.name}") {
                    Text(
                        text = stringResource(tituloSeccion(seccion.seccion)),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                items(items = seccion.articulos, key = { it.articulo.id }) { fila ->
                    FilaProducto(
                        fila = fila,
                        restaurando = fila.articulo.id in estado.restaurando,
                        onRestar = onRestar,
                        onIrADetalle = onIrADetalle
                    )
                }
            }
        }

        else -> LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = 96.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(items = estado.articulosFiltrados, key = { it.articulo.id }) { fila ->
                FilaProducto(
                    fila = fila,
                    restaurando = fila.articulo.id in estado.restaurando,
                    onRestar = onRestar,
                    onIrADetalle = onIrADetalle
                )
            }
        }
    }
}

@Composable
private fun FilaProducto(
    fila: ArticuloConDias,
    restaurando: Boolean,
    onRestar: (Articulo) -> Unit,
    onIrADetalle: (String) -> Unit
) {
    ProductRow(
        nombre = fila.articulo.nombre,
        unidades = fila.articulo.cantidad,
        categoria = stringResource(fila.articulo.categoria.etiquetaRes()),
        dias = fila.dias,
        onRestar = { onRestar(fila.articulo) },
        onClick = { onIrADetalle(fila.articulo.id) },
        restarHabilitado = !restaurando
    )
}

@StringRes
fun Categoria.etiquetaRes(): Int = when (this) {
    Categoria.LACTEOS -> R.string.categoria_lacteos
    Categoria.CARNES -> R.string.categoria_carnes
    Categoria.VEGETALES -> R.string.categoria_vegetales
    Categoria.FRUTAS -> R.string.categoria_frutas
    Categoria.BEBIDAS -> R.string.categoria_bebidas
    Categoria.PANADERIA -> R.string.categoria_panaderia
    Categoria.DESPENSA -> R.string.categoria_despensa
    Categoria.CONGELADOS -> R.string.categoria_congelados
    Categoria.OTROS -> R.string.categoria_otros
}

@StringRes
private fun tituloSeccion(seccion: SeccionInventario): Int = when (seccion) {
    SeccionInventario.VENCIDOS -> R.string.inventario_seccion_vencidos
    SeccionInventario.PROXIMOS -> R.string.inventario_seccion_proximos
    SeccionInventario.MAS_ADELANTE -> R.string.inventario_seccion_mas_adelante
}

@StringRes
private fun mensajeFiltroVacio(filtro: FiltroInventario): Int = when (filtro) {
    FiltroInventario.VENCIDOS, FiltroInventario.PROXIMOS -> R.string.inventario_nada_por_vencer
    FiltroInventario.MAS_ADELANTE -> R.string.inventario_sin_mas_adelante
    FiltroInventario.TODOS -> R.string.inventario_vacio
}

private fun estadoPreview() = InventarioUiState(
    cargandoInicial = false,
    hoy = LocalDate.of(2026, 12, 20),
    articulos = listOf(
        Articulo(
            id = "a1",
            nombre = "Leche",
            fechaVencimiento = LocalDate.of(2026, 12, 18),
            cantidad = 2,
            categoria = Categoria.LACTEOS,
            hogarId = "h1",
            nombreIngles = "milk"
        ),
        Articulo(
            id = "a2",
            nombre = "Huevos",
            fechaVencimiento = LocalDate.of(2026, 12, 23),
            cantidad = 6,
            categoria = Categoria.OTROS,
            hogarId = "h1",
            nombreIngles = null
        ),
        Articulo(
            id = "a3",
            nombre = "Arroz",
            fechaVencimiento = LocalDate.of(2027, 3, 1),
            cantidad = 1,
            categoria = Categoria.DESPENSA,
            hogarId = "h1",
            nombreIngles = "rice"
        )
    )
)

@Composable
private fun PreviewInventario(darkTheme: Boolean) {
    FoodHelpTheme(darkTheme = darkTheme) {
        InventarioScreen(
            estado = estadoPreview(),
            onFiltroChange = {},
            onReintentar = {},
            onIrADetalle = {},
            onRestar = {},
            onConfirmarUltimaUnidad = {},
            onCancelarUltimaUnidad = {},
            onAbrirAgregar = {},
            accionesAgregar = AgregarProductoAcciones()
        )
    }
}

@Preview(name = "Claro", showBackground = true)
@Composable
private fun InventarioClaroPreview() = PreviewInventario(darkTheme = false)

@Preview(name = "Oscuro", showBackground = true)
@Composable
private fun InventarioOscuroPreview() = PreviewInventario(darkTheme = true)
