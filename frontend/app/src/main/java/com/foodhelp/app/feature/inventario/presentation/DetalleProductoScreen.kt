package com.foodhelp.app.feature.inventario.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.foodhelp.app.R
import com.foodhelp.app.core.ui.component.ErrorState
import com.foodhelp.app.core.ui.component.LoadingSkeleton
import com.foodhelp.app.core.ui.component.PrimaryButton
import com.foodhelp.app.core.ui.component.UrgencyChip
import com.foodhelp.app.core.ui.error.aTexto
import com.foodhelp.app.core.ui.theme.FoodHelpTheme
import com.foodhelp.app.feature.inventario.domain.Articulo
import com.foodhelp.app.feature.inventario.domain.Categoria
import java.time.LocalDate

data class DetalleProductoAcciones(
    val onCantidadChange: (String) -> Unit = {},
    val onRestar: () -> Unit = {},
    val onConfirmarRestarTodo: () -> Unit = {},
    val onCancelarRestarTodo: () -> Unit = {},
    val onEditar: () -> Unit = {},
    val onEliminarClick: () -> Unit = {},
    val onConfirmarEliminar: () -> Unit = {},
    val onCancelarEliminar: () -> Unit = {},
    val onReintentar: () -> Unit = {}
)

@Composable
fun DetalleProductoRoute(
    articuloId: String,
    onIrAEditar: (String) -> Unit,
    onVolverAInventario: () -> Unit,
    onIrALogin: () -> Unit,
    onIrABienvenidaHogar: () -> Unit,
    onSnackbar: (Int) -> Unit,
    viewModel: DetalleProductoViewModel = hiltViewModel()
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.eventos.collect { evento ->
            when (evento) {
                is DetalleProductoEvento.MostrarSnackbar -> onSnackbar(evento.mensaje)
                DetalleProductoEvento.IrALogin -> onIrALogin()
                DetalleProductoEvento.IrABienvenidaHogar -> onIrABienvenidaHogar()
                DetalleProductoEvento.VolverAInventario -> onVolverAInventario()
            }
        }
    }

    LaunchedEffect(articuloId) {
        viewModel.alEntrar(articuloId)
    }

    DetalleProductoScreen(
        estado = estado,
        acciones = DetalleProductoAcciones(
            onCantidadChange = viewModel::onCantidadARestarChange,
            onRestar = viewModel::onRestar,
            onConfirmarRestarTodo = viewModel::confirmarRestarTodo,
            onCancelarRestarTodo = viewModel::cancelarRestarTodo,
            onEditar = { onIrAEditar(articuloId) },
            onEliminarClick = viewModel::onEliminarClick,
            onConfirmarEliminar = viewModel::confirmarEliminar,
            onCancelarEliminar = viewModel::cancelarEliminar,
            onReintentar = viewModel::reintentar
        )
    )
}

@Composable
fun DetalleProductoScreen(
    estado: DetalleProductoUiState,
    acciones: DetalleProductoAcciones,
    modifier: Modifier = Modifier
) {
    val mostrarErrorCompleto = estado.errorCarga != null && estado.articulo == null
    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        when {
            estado.cargando -> LoadingSkeleton(modifier = Modifier.padding(16.dp))

            mostrarErrorCompleto -> Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                ErrorState(
                    mensaje = estado.errorCarga.aTexto(),
                    onReintentar = acciones.onReintentar
                )
            }

            estado.articulo != null -> ContenidoDetalle(
                estado = estado,
                articulo = estado.articulo,
                acciones = acciones
            )
        }
    }
    val articuloActual = estado.articulo
    if (estado.dialogoRestarTodo) {
        val articulo = estado.articulo
        if (articulo != null) {
            AlertDialog(
                onDismissRequest = acciones.onCancelarRestarTodo,
                text = {
                    Text(
                        text = stringResource(
                            R.string.inventario_ultima_unidad,
                            articulo.nombre
                        )
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = acciones.onConfirmarRestarTodo,
                        enabled = !estado.restarEnCurso
                    ) {
                        Text(text = stringResource(R.string.inventario_sacar))
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = acciones.onCancelarRestarTodo,
                        enabled = !estado.restarEnCurso
                    ) {
                        Text(text = stringResource(R.string.inventario_cancelar))
                    }
                }
            )
        }
    }
    if (estado.dialogoEliminar && articuloActual != null) {
        AlertDialog(
            onDismissRequest = {
                if (!estado.eliminando) acciones.onCancelarEliminar()
            },
            title = { Text(text = stringResource(R.string.detalle_eliminar_titulo)) },
            text = {
                Text(
                    text = stringResource(
                        R.string.detalle_eliminar_confirmacion,
                        articuloActual.nombre
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = acciones.onConfirmarEliminar,
                    enabled = !estado.eliminando
                ) {
                    Text(
                        text = stringResource(R.string.detalle_eliminar),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = acciones.onCancelarEliminar,
                    enabled = !estado.eliminando
                ) {
                    Text(text = stringResource(R.string.inventario_cancelar))
                }
            }
        )
    }
}

@Composable
private fun ContenidoDetalle(
    estado: DetalleProductoUiState,
    articulo: Articulo,
    acciones: DetalleProductoAcciones
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainer
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = articulo.nombre,
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f)
                    )
                    val dias = estado.dias
                    if (dias != null) {
                        UrgencyChip(dias = dias)
                    }
                }
                CampoDetalle(
                    etiqueta = stringResource(R.string.detalle_cantidad),
                    valor = stringResource(R.string.detalle_unidades, articulo.cantidad)
                )
                CampoDetalle(
                    etiqueta = stringResource(R.string.detalle_vencimiento),
                    valor = articulo.fechaVencimiento.format(FORMATO_FECHA)
                )
                CampoDetalle(
                    etiqueta = stringResource(R.string.detalle_categoria),
                    valor = stringResource(articulo.categoria.etiquetaRes())
                )
                CampoDetalle(
                    etiqueta = stringResource(R.string.detalle_nombre_ingles),
                    valor = articulo.nombreIngles
                        ?: stringResource(R.string.detalle_sin_nombre_ingles)
                )
            }
        }
        Text(
            text = stringResource(R.string.detalle_restar_titulo),
            style = MaterialTheme.typography.titleMedium
        )
        OutlinedTextField(
            value = estado.cantidadARestar,
            onValueChange = acciones.onCantidadChange,
            label = { Text(text = stringResource(R.string.detalle_cantidad_restar)) },
            isError = estado.errorCantidad != null,
            supportingText = if (estado.errorCantidad != null) {
                { Text(text = estado.errorCantidad.aTexto()) }
            } else {
                null
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth(),
            enabled = !estado.restarEnCurso
        )
        PrimaryButton(
            texto = stringResource(
                R.string.detalle_restar,
                estado.cantidadRestar ?: 0
            ),
            onClick = acciones.onRestar,
            modifier = Modifier.fillMaxWidth(),
            habilitado = !estado.restarEnCurso,
            cargando = estado.restarEnCurso
        )
        OutlinedButton(
            onClick = acciones.onEditar,
            enabled = !estado.restarEnCurso && !estado.eliminando,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text(text = stringResource(R.string.detalle_editar))
        }
        TextButton(
            onClick = acciones.onEliminarClick,
            enabled = !estado.restarEnCurso && !estado.eliminando,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = stringResource(R.string.detalle_eliminar),
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}

@Composable
private fun CampoDetalle(etiqueta: String, valor: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = etiqueta,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = valor,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun PreviewDetalle(darkTheme: Boolean) {
    FoodHelpTheme(darkTheme = darkTheme) {
        DetalleProductoScreen(
            estado = DetalleProductoUiState(
                cargando = false,
                hoy = LocalDate.of(2026, 12, 20),
                articulo = Articulo(
                    id = "a1",
                    nombre = "Leche Descremada",
                    fechaVencimiento = LocalDate.of(2026, 12, 23),
                    cantidad = 2,
                    categoria = Categoria.LACTEOS,
                    hogarId = "h1",
                    nombreIngles = "milk"
                )
            ),
            acciones = DetalleProductoAcciones()
        )
    }
}

@Preview(name = "Claro", showBackground = true)
@Composable
private fun DetalleClaroPreview() = PreviewDetalle(darkTheme = false)

@Preview(name = "Oscuro", showBackground = true)
@Composable
private fun DetalleOscuroPreview() = PreviewDetalle(darkTheme = true)
