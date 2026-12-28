package com.foodhelp.app.feature.hogar.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.foodhelp.app.R
import com.foodhelp.app.core.ui.component.PrimaryButton
import com.foodhelp.app.core.ui.error.MensajeError
import com.foodhelp.app.core.ui.error.aTexto
import com.foodhelp.app.core.ui.theme.FoodHelpTheme

@Composable
fun CrearHogarRoute(
    onIrACodigoCreado: (String) -> Unit,
    onIrAInventario: () -> Unit,
    onIrALogin: () -> Unit,
    onSnackbar: (Int) -> Unit,
    viewModel: CrearHogarViewModel = hiltViewModel()
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.eventos.collect { evento ->
            when (evento) {
                is CrearHogarEvento.MostrarSnackbar -> onSnackbar(evento.mensaje)
                is CrearHogarEvento.IrACodigoCreado -> onIrACodigoCreado(evento.codigoHogar)
                CrearHogarEvento.IrAInventario -> onIrAInventario()
                CrearHogarEvento.IrALogin -> onIrALogin()
            }
        }
    }

    CrearHogarScreen(
        estado = estado,
        onNombreChange = viewModel::onNombreChange,
        onCrear = viewModel::crear
    )
}

@Composable
fun CrearHogarScreen(
    estado: CrearHogarUiState,
    onNombreChange: (String) -> Unit,
    onCrear: () -> Unit,
    modifier: Modifier = Modifier
) {
    val errorNombre = estado.errorNombre
    val errorGeneral = estado.errorGeneral
    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            OutlinedTextField(
                value = estado.nombre,
                onValueChange = onNombreChange,
                label = { Text(text = stringResource(R.string.hogar_nombre)) },
                isError = errorNombre != null,
                supportingText = if (errorNombre != null) {
                    { Text(text = errorNombre.aTexto()) }
                } else {
                    null
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { onCrear() }),
                modifier = Modifier.fillMaxWidth(),
                enabled = !estado.cargando
            )
            if (errorGeneral != null) {
                Text(
                    text = errorGeneral.aTexto(),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            PrimaryButton(
                texto = stringResource(R.string.hogar_crear),
                onClick = onCrear,
                modifier = Modifier.fillMaxWidth(),
                habilitado = !estado.bloqueado && !estado.cargando,
                cargando = estado.cargando
            )
        }
    }
}

@Composable
private fun PreviewCrearHogar(darkTheme: Boolean, estado: CrearHogarUiState) {
    FoodHelpTheme(darkTheme = darkTheme) {
        CrearHogarScreen(estado = estado, onNombreChange = {}, onCrear = {})
    }
}

@Preview(name = "Claro", showBackground = true)
@Composable
private fun CrearHogarClaroPreview() = PreviewCrearHogar(
    darkTheme = false,
    estado = CrearHogarUiState()
)

@Preview(name = "Oscuro", showBackground = true)
@Composable
private fun CrearHogarOscuroPreview() = PreviewCrearHogar(
    darkTheme = true,
    estado = CrearHogarUiState()
)

@Preview(name = "Claro error", showBackground = true)
@Composable
private fun CrearHogarErrorClaroPreview() = PreviewCrearHogar(
    darkTheme = false,
    estado = CrearHogarUiState(
        nombre = "Casa de Campo",
        errorNombre = MensajeError.Recurso(R.string.hogar_error_nombre_max)
    )
)

@Preview(name = "Oscuro error", showBackground = true)
@Composable
private fun CrearHogarErrorOscuroPreview() = PreviewCrearHogar(
    darkTheme = true,
    estado = CrearHogarUiState(
        nombre = "Casa de Campo",
        errorGeneral = MensajeError.Recurso(R.string.error_sin_conexion)
    )
)
