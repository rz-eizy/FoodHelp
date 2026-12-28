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
import androidx.compose.ui.text.input.KeyboardCapitalization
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
fun UnirseHogarRoute(
    onIrAInventario: () -> Unit,
    onIrALogin: () -> Unit,
    onSnackbar: (Int) -> Unit,
    viewModel: UnirseHogarViewModel = hiltViewModel()
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.eventos.collect { evento ->
            when (evento) {
                is UnirseHogarEvento.MostrarSnackbar -> onSnackbar(evento.mensaje)
                UnirseHogarEvento.IrAInventario -> onIrAInventario()
                UnirseHogarEvento.IrALogin -> onIrALogin()
            }
        }
    }

    UnirseHogarScreen(
        estado = estado,
        onCodigoChange = viewModel::onCodigoChange,
        onUnirse = viewModel::unirse
    )
}

@Composable
fun UnirseHogarScreen(
    estado: UnirseHogarUiState,
    onCodigoChange: (String) -> Unit,
    onUnirse: () -> Unit,
    modifier: Modifier = Modifier
) {
    val errorCodigo = estado.errorCodigo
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
                value = estado.codigo,
                onValueChange = onCodigoChange,
                label = { Text(text = stringResource(R.string.hogar_codigo_etiqueta)) },
                isError = errorCodigo != null,
                supportingText = {
                    if (errorCodigo != null) {
                        Text(text = errorCodigo.aTexto())
                    } else {
                        Text(
                            text = stringResource(
                                R.string.hogar_codigo_contador,
                                estado.codigo.length,
                                UnirseHogarViewModel.CODIGO_LONGITUD
                            )
                        )
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Characters,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { onUnirse() }),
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
                texto = stringResource(R.string.hogar_unirse_accion),
                onClick = onUnirse,
                modifier = Modifier.fillMaxWidth(),
                habilitado = !estado.bloqueado && !estado.cargando,
                cargando = estado.cargando
            )
        }
    }
}

@Composable
private fun PreviewUnirseHogar(darkTheme: Boolean, estado: UnirseHogarUiState) {
    FoodHelpTheme(darkTheme = darkTheme) {
        UnirseHogarScreen(estado = estado, onCodigoChange = {}, onUnirse = {})
    }
}

@Preview(name = "Claro", showBackground = true)
@Composable
private fun UnirseHogarClaroPreview() = PreviewUnirseHogar(
    darkTheme = false,
    estado = UnirseHogarUiState(codigo = "K7W9MNP2QR")
)

@Preview(name = "Oscuro", showBackground = true)
@Composable
private fun UnirseHogarOscuroPreview() = PreviewUnirseHogar(
    darkTheme = true,
    estado = UnirseHogarUiState(codigo = "K7W9MNP2QR")
)

@Preview(name = "Claro error", showBackground = true)
@Composable
private fun UnirseHogarErrorClaroPreview() = PreviewUnirseHogar(
    darkTheme = false,
    estado = UnirseHogarUiState(
        codigo = "K7W9MNP2QR",
        errorCodigo = MensajeError.Recurso(R.string.error_hogar_no_encontrado)
    )
)

@Preview(name = "Oscuro error", showBackground = true)
@Composable
private fun UnirseHogarErrorOscuroPreview() = PreviewUnirseHogar(
    darkTheme = true,
    estado = UnirseHogarUiState(
        codigo = "K7W9MNP2QR",
        errorGeneral = MensajeError.Recurso(R.string.error_demasiados_intentos)
    )
)
