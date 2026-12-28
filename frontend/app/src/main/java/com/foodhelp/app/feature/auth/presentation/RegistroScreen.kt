package com.foodhelp.app.feature.auth.presentation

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
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.autofill.contentType
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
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
fun RegistroRoute(
    onAutenticado: () -> Unit,
    onSnackbar: (Int) -> Unit,
    viewModel: RegistroViewModel = hiltViewModel()
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.eventos.collect { evento ->
            when (evento) {
                is RegistroEvento.MostrarSnackbar -> onSnackbar(evento.mensaje)
                RegistroEvento.Autenticado -> onAutenticado()
            }
        }
    }

    RegistroScreen(
        estado = estado,
        onNombreChange = viewModel::onNombreChange,
        onCorreoChange = viewModel::onCorreoChange,
        onContrasenaChange = viewModel::onContrasenaChange,
        onCrearCuenta = viewModel::registrarse
    )
}

@Composable
fun RegistroScreen(
    estado: RegistroUiState,
    onNombreChange: (String) -> Unit,
    onCorreoChange: (String) -> Unit,
    onContrasenaChange: (String) -> Unit,
    onCrearCuenta: () -> Unit,
    modifier: Modifier = Modifier
) {
    val errorNombre = estado.errorNombre
    val errorCorreo = estado.errorCorreo
    val errorContrasena = estado.errorContrasena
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
                label = { Text(text = stringResource(R.string.registro_nombre)) },
                isError = errorNombre != null,
                supportingText = if (errorNombre != null) {
                    { Text(text = errorNombre.aTexto()) }
                } else {
                    null
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Text,
                    imeAction = ImeAction.Next
                ),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = estado.correo,
                onValueChange = onCorreoChange,
                label = { Text(text = stringResource(R.string.registro_correo)) },
                isError = errorCorreo != null,
                supportingText = if (errorCorreo != null) {
                    { Text(text = errorCorreo.aTexto()) }
                } else {
                    null
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Next
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .contentType(ContentType.EmailAddress)
            )
            OutlinedTextField(
                value = estado.contrasena,
                onValueChange = onContrasenaChange,
                label = { Text(text = stringResource(R.string.registro_contrasena)) },
                isError = errorContrasena != null,
                supportingText = if (errorContrasena != null) {
                    { Text(text = errorContrasena.aTexto()) }
                } else {
                    null
                },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { onCrearCuenta() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .contentType(ContentType.NewPassword)
            )
            if (errorGeneral != null) {
                Text(
                    text = errorGeneral.aTexto(),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            PrimaryButton(
                texto = stringResource(R.string.registro_crear_cuenta),
                onClick = onCrearCuenta,
                modifier = Modifier.fillMaxWidth(),
                habilitado = !estado.bloqueado && !estado.cargando,
                cargando = estado.cargando
            )
        }
    }
}

@Composable
private fun PreviewRegistro(darkTheme: Boolean, estado: RegistroUiState) {
    FoodHelpTheme(darkTheme = darkTheme) {
        RegistroScreen(
            estado = estado,
            onNombreChange = {},
            onCorreoChange = {},
            onContrasenaChange = {},
            onCrearCuenta = {}
        )
    }
}

@Preview(name = "Claro", showBackground = true)
@Composable
private fun RegistroClaroPreview() = PreviewRegistro(darkTheme = false, estado = RegistroUiState())

@Preview(name = "Oscuro", showBackground = true)
@Composable
private fun RegistroOscuroPreview() = PreviewRegistro(darkTheme = true, estado = RegistroUiState())

@Preview(name = "Claro error", showBackground = true)
@Composable
private fun RegistroErrorClaroPreview() = PreviewRegistro(
    darkTheme = false,
    estado = RegistroUiState(
        nombre = "Ana Gómez",
        correo = "ana@ejemplo.com",
        contrasena = "corta",
        errorContrasena = MensajeError.Recurso(R.string.auth_error_contrasena_rango)
    )
)

@Preview(name = "Oscuro error", showBackground = true)
@Composable
private fun RegistroErrorOscuroPreview() = PreviewRegistro(
    darkTheme = true,
    estado = RegistroUiState(
        nombre = "Ana Gómez",
        correo = "ana@ejemplo.com",
        contrasena = "corta",
        errorContrasena = MensajeError.Recurso(R.string.auth_error_contrasena_rango)
    )
)
