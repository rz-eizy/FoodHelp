package com.foodhelp.app.feature.inventario.presentation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.foodhelp.app.core.ui.component.FoodFilterChip
import com.foodhelp.app.core.ui.component.LoadingSkeleton
import com.foodhelp.app.core.ui.component.PrimaryButton
import com.foodhelp.app.core.ui.error.aTexto
import com.foodhelp.app.core.ui.theme.FoodHelpTheme
import com.foodhelp.app.feature.inventario.domain.Articulo
import com.foodhelp.app.feature.inventario.domain.Categoria
import com.foodhelp.app.navigation.LocalControladorVolver
import java.time.LocalDate

data class EditarProductoAcciones(
    val onNombreChange: (String) -> Unit = {},
    val onCantidadChange: (String) -> Unit = {},
    val onFechaSeleccionada: (LocalDate) -> Unit = {},
    val onCategoriaChange: (Categoria) -> Unit = {},
    val onNombreInglesChange: (String) -> Unit = {},
    val onGuardar: () -> Unit = {},
    val onConfirmarDescartar: () -> Unit = {},
    val onCancelarDescartar: () -> Unit = {},
    val onReintentar: () -> Unit = {}
)

@Composable
fun EditarProductoRoute(
    articuloId: String,
    onSalir: () -> Unit,
    onIrAInventario: () -> Unit,
    onIrALogin: () -> Unit,
    onIrABienvenidaHogar: () -> Unit,
    onSnackbar: (Int) -> Unit,
    viewModel: EditarProductoViewModel = hiltViewModel()
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val controladorVolver = LocalControladorVolver.current

    LaunchedEffect(viewModel) {
        viewModel.eventos.collect { evento ->
            when (evento) {
                is EditarProductoEvento.MostrarSnackbar -> onSnackbar(evento.mensaje)
                EditarProductoEvento.IrALogin -> onIrALogin()
                EditarProductoEvento.IrABienvenidaHogar -> onIrABienvenidaHogar()
                EditarProductoEvento.IrAInventario -> onIrAInventario()
                EditarProductoEvento.Salir -> onSalir()
            }
        }
    }

    LaunchedEffect(articuloId) {
        viewModel.alEntrar(articuloId)
    }

    DisposableEffect(controladorVolver, viewModel) {
        controladorVolver?.interceptar = {
            viewModel.intentarVolver()
            true
        }
        onDispose {
            if (controladorVolver != null) {
                controladorVolver.interceptar = null
            }
        }
    }

    BackHandler {
        viewModel.intentarVolver()
    }

    EditarProductoScreen(
        estado = estado,
        acciones = EditarProductoAcciones(
            onNombreChange = viewModel::onNombreChange,
            onCantidadChange = viewModel::onCantidadChange,
            onFechaSeleccionada = viewModel::onFechaSeleccionada,
            onCategoriaChange = viewModel::onCategoriaChange,
            onNombreInglesChange = viewModel::onNombreInglesChange,
            onGuardar = viewModel::guardar,
            onConfirmarDescartar = viewModel::confirmarDescartar,
            onCancelarDescartar = viewModel::cancelarDescartar,
            onReintentar = viewModel::reintentar
        )
    )
}

@Composable
fun EditarProductoScreen(
    estado: EditarProductoUiState,
    acciones: EditarProductoAcciones,
    modifier: Modifier = Modifier
) {
    val mostrarErrorCompleto = estado.errorCarga != null && estado.articuloOriginal == null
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

            estado.articuloOriginal != null -> ContenidoEditar(
                estado = estado,
                acciones = acciones
            )
        }
    }
    if (estado.dialogoDescartar) {
        AlertDialog(
            onDismissRequest = acciones.onCancelarDescartar,
            title = { Text(text = stringResource(R.string.editar_descartar_titulo)) },
            text = { Text(text = stringResource(R.string.editar_descartar_aviso)) },
            confirmButton = {
                TextButton(onClick = acciones.onConfirmarDescartar) {
                    Text(text = stringResource(R.string.editar_descartar))
                }
            },
            dismissButton = {
                TextButton(onClick = acciones.onCancelarDescartar) {
                    Text(text = stringResource(R.string.editar_seguir_editando))
                }
            }
        )
    }
}

@Composable
private fun ContenidoEditar(estado: EditarProductoUiState, acciones: EditarProductoAcciones) {
    var mostrarSelectorFecha by remember { mutableStateOf(false) }
    val fechasRapidas = opcionesFechaRapida(estado.hoy)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OutlinedTextField(
            value = estado.nombre,
            onValueChange = acciones.onNombreChange,
            label = { Text(text = stringResource(R.string.agregar_nombre)) },
            isError = estado.errorNombre != null,
            supportingText = if (estado.errorNombre != null) {
                { Text(text = estado.errorNombre.aTexto()) }
            } else {
                null
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
            modifier = Modifier.fillMaxWidth(),
            enabled = !estado.guardando
        )
        OutlinedTextField(
            value = estado.cantidad,
            onValueChange = acciones.onCantidadChange,
            label = { Text(text = stringResource(R.string.agregar_cantidad)) },
            isError = estado.errorCantidad != null,
            supportingText = if (estado.errorCantidad != null) {
                { Text(text = estado.errorCantidad.aTexto()) }
            } else {
                null
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth(),
            enabled = !estado.guardando
        )
        Text(
            text = stringResource(R.string.agregar_vencimiento),
            style = MaterialTheme.typography.titleSmall
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            fechasRapidas.forEach { opcion ->
                FoodFilterChip(
                    etiqueta = stringResource(opcion.etiqueta),
                    seleccionado = estado.fechaVencimiento == opcion.fecha,
                    onClick = { acciones.onFechaSeleccionada(opcion.fecha) }
                )
            }
            FoodFilterChip(
                etiqueta = stringResource(R.string.agregar_fecha_elegir),
                seleccionado = fechasRapidas.none { it.fecha == estado.fechaVencimiento },
                onClick = { mostrarSelectorFecha = true }
            )
        }
        Text(
            text = stringResource(
                R.string.agregar_fecha_seleccionada,
                estado.fechaVencimiento.format(FORMATO_FECHA)
            ),
            style = MaterialTheme.typography.bodyMedium
        )
        if (estado.errorFecha != null) {
            Text(
                text = estado.errorFecha.aTexto(),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
            )
        }
        Text(
            text = stringResource(R.string.agregar_categoria),
            style = MaterialTheme.typography.titleSmall
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Categoria.entries.forEach { categoria ->
                FoodFilterChip(
                    etiqueta = stringResource(categoria.etiquetaRes()),
                    seleccionado = estado.categoria == categoria,
                    onClick = { acciones.onCategoriaChange(categoria) }
                )
            }
        }
        if (estado.errorCategoria != null) {
            Text(
                text = estado.errorCategoria.aTexto(),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
            )
        }
        OutlinedTextField(
            value = estado.nombreIngles,
            onValueChange = acciones.onNombreInglesChange,
            label = { Text(text = stringResource(R.string.agregar_nombre_ingles)) },
            isError = estado.errorNombreIngles != null,
            supportingText = if (estado.errorNombreIngles != null) {
                { Text(text = estado.errorNombreIngles.aTexto()) }
            } else {
                null
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
            modifier = Modifier.fillMaxWidth(),
            enabled = !estado.guardando
        )
        if (estado.errorGeneral != null) {
            Text(
                text = estado.errorGeneral.aTexto(),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium
            )
        }
        PrimaryButton(
            texto = stringResource(R.string.agregar_guardar),
            onClick = acciones.onGuardar,
            modifier = Modifier.fillMaxWidth(),
            habilitado = !estado.guardando,
            cargando = estado.guardando
        )
    }
    if (mostrarSelectorFecha) {
        SelectorFechaDialog(
            fechaSeleccionada = estado.fechaVencimiento,
            hoy = estado.hoy,
            onSeleccionar = acciones.onFechaSeleccionada,
            onDismiss = { mostrarSelectorFecha = false }
        )
    }
}

@Composable
private fun PreviewEditar(darkTheme: Boolean) {
    FoodHelpTheme(darkTheme = darkTheme) {
        EditarProductoScreen(
            estado = EditarProductoUiState(
                cargando = false,
                hoy = LocalDate.of(2026, 12, 20),
                articuloOriginal = Articulo(
                    id = "a1",
                    nombre = "Leche Descremada",
                    fechaVencimiento = LocalDate.of(2026, 12, 23),
                    cantidad = 2,
                    categoria = Categoria.LACTEOS,
                    hogarId = "h1",
                    nombreIngles = "milk"
                ),
                nombre = "Leche Descremada",
                cantidad = "2",
                fechaVencimiento = LocalDate.of(2026, 12, 23),
                categoria = Categoria.LACTEOS,
                nombreIngles = "milk"
            ),
            acciones = EditarProductoAcciones()
        )
    }
}

@Preview(name = "Claro", showBackground = true)
@Composable
private fun EditarClaroPreview() = PreviewEditar(darkTheme = false)

@Preview(name = "Oscuro", showBackground = true)
@Composable
private fun EditarOscuroPreview() = PreviewEditar(darkTheme = true)
