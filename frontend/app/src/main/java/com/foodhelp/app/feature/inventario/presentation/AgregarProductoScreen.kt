package com.foodhelp.app.feature.inventario.presentation

import androidx.annotation.StringRes
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.foodhelp.app.R
import com.foodhelp.app.core.ui.component.FoodFilterChip
import com.foodhelp.app.core.ui.component.PrimaryButton
import com.foodhelp.app.core.ui.error.aTexto
import com.foodhelp.app.core.ui.theme.FoodHelpTheme
import com.foodhelp.app.feature.inventario.domain.Categoria
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

data class AgregarProductoAcciones(
    val onNombreChange: (String) -> Unit = {},
    val onCantidadChange: (String) -> Unit = {},
    val onFechaSeleccionada: (LocalDate) -> Unit = {},
    val onCategoriaChange: (Categoria) -> Unit = {},
    val onNombreInglesChange: (String) -> Unit = {},
    val onToggleMasOpciones: () -> Unit = {},
    val onGuardar: (Boolean) -> Unit = {},
    val onCerrar: () -> Unit = {}
)

data class OpcionFechaRapida(@StringRes val etiqueta: Int, val fecha: LocalDate)

fun opcionesFechaRapida(hoy: LocalDate): List<OpcionFechaRapida> = listOf(
    OpcionFechaRapida(R.string.agregar_fecha_hoy, hoy),
    OpcionFechaRapida(R.string.agregar_fecha_tres_dias, hoy.plusDays(3)),
    OpcionFechaRapida(R.string.agregar_fecha_semana, hoy.plusWeeks(1)),
    OpcionFechaRapida(R.string.agregar_fecha_mes, hoy.plusMonths(1))
)

internal val FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AgregarProductoSheet(
    estado: AgregarProductoUiState,
    hoy: LocalDate,
    acciones: AgregarProductoAcciones
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = acciones.onCerrar,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        ContenidoAgregarProducto(
            estado = estado,
            hoy = hoy,
            acciones = acciones
        )
    }
}

@Composable
fun ContenidoAgregarProducto(
    estado: AgregarProductoUiState,
    hoy: LocalDate,
    acciones: AgregarProductoAcciones
) {
    var mostrarSelectorFecha by remember { mutableStateOf(false) }
    val errorNombre = estado.errorNombre
    val errorCantidad = estado.errorCantidad
    val errorFecha = estado.errorFecha
    val errorCategoria = estado.errorCategoria
    val errorNombreIngles = estado.errorNombreIngles
    val errorGeneral = estado.errorGeneral
    val fechasRapidas = opcionesFechaRapida(hoy)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = stringResource(R.string.agregar_titulo),
            style = MaterialTheme.typography.titleLarge
        )
        OutlinedTextField(
            value = estado.nombre,
            onValueChange = acciones.onNombreChange,
            label = { Text(text = stringResource(R.string.agregar_nombre)) },
            isError = errorNombre != null,
            supportingText = if (errorNombre != null) {
                { Text(text = errorNombre.aTexto()) }
            } else {
                null
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            modifier = Modifier.fillMaxWidth(),
            enabled = !estado.guardando
        )
        OutlinedTextField(
            value = estado.cantidad,
            onValueChange = acciones.onCantidadChange,
            label = { Text(text = stringResource(R.string.agregar_cantidad)) },
            isError = errorCantidad != null,
            supportingText = if (errorCantidad != null) {
                { Text(text = errorCantidad.aTexto()) }
            } else {
                null
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Number,
                imeAction = ImeAction.Done
            ),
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
        if (errorFecha != null) {
            Text(
                text = errorFecha.aTexto(),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
            )
        }
        TextButton(onClick = acciones.onToggleMasOpciones) {
            Text(text = stringResource(R.string.agregar_mas_opciones))
        }
        if (estado.masOpciones) {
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
            if (errorCategoria != null) {
                Text(
                    text = errorCategoria.aTexto(),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            OutlinedTextField(
                value = estado.nombreIngles,
                onValueChange = acciones.onNombreInglesChange,
                label = { Text(text = stringResource(R.string.agregar_nombre_ingles)) },
                isError = errorNombreIngles != null,
                supportingText = if (errorNombreIngles != null) {
                    { Text(text = errorNombreIngles.aTexto()) }
                } else {
                    null
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                modifier = Modifier.fillMaxWidth(),
                enabled = !estado.guardando
            )
        }
        if (errorGeneral != null) {
            Text(
                text = errorGeneral.aTexto(),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium
            )
        }
        PrimaryButton(
            texto = stringResource(R.string.agregar_guardar),
            onClick = { acciones.onGuardar(false) },
            modifier = Modifier.fillMaxWidth(),
            habilitado = !estado.guardando,
            cargando = estado.guardando
        )
        OutlinedButton(
            onClick = { acciones.onGuardar(true) },
            enabled = !estado.guardando,
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text(text = stringResource(R.string.agregar_guardar_y_agregar_otro))
        }
    }
    if (mostrarSelectorFecha) {
        SelectorFechaDialog(
            fechaSeleccionada = estado.fechaVencimiento,
            hoy = hoy,
            onSeleccionar = acciones.onFechaSeleccionada,
            onDismiss = { mostrarSelectorFecha = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SelectorFechaDialog(
    fechaSeleccionada: LocalDate,
    hoy: LocalDate,
    onSeleccionar: (LocalDate) -> Unit,
    onDismiss: () -> Unit
) {
    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = fechaSeleccionada.toUtcMillis(),
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                !utcTimeMillis.toLocalDate().isBefore(hoy)

            override fun isSelectableYear(year: Int): Boolean = year >= hoy.year
        }
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val millis = datePickerState.selectedDateMillis
                    if (millis != null) {
                        onSeleccionar(millis.toLocalDate())
                    }
                    onDismiss()
                }
            ) {
                Text(text = stringResource(R.string.agregar_aceptar))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.inventario_cancelar))
            }
        }
    ) {
        DatePicker(state = datePickerState)
    }
}

private fun LocalDate.toUtcMillis(): Long = atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

private fun Long.toLocalDate(): LocalDate =
    Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()

@Composable
private fun PreviewAgregar(darkTheme: Boolean, estado: AgregarProductoUiState) {
    FoodHelpTheme(darkTheme = darkTheme) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            ContenidoAgregarProducto(
                estado = estado,
                hoy = LocalDate.of(2026, 12, 20),
                acciones = AgregarProductoAcciones()
            )
        }
    }
}

@Preview(name = "Claro", showBackground = true)
@Composable
private fun AgregarClaroPreview() = PreviewAgregar(
    darkTheme = false,
    estado = AgregarProductoUiState(
        visible = true,
        nombre = "Leche",
        cantidad = "1",
        fechaVencimiento = LocalDate.of(2026, 12, 23)
    )
)

@Preview(name = "Oscuro", showBackground = true)
@Composable
private fun AgregarOscuroPreview() = PreviewAgregar(
    darkTheme = true,
    estado = AgregarProductoUiState(
        visible = true,
        nombre = "Leche",
        cantidad = "1",
        fechaVencimiento = LocalDate.of(2026, 12, 23)
    )
)
