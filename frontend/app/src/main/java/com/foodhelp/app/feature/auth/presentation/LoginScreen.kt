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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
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
fun LoginRoute(
    onIrARegistro: () -> Unit,
    onAutenticado: () -> Unit,
    onSnackbar: (Int) -> Unit,
    viewModel: LoginViewModel = hiltViewModel()
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.eventos.collect { evento ->
            when (evento) {
                is LoginEvento.MostrarSnackbar -> onSnackbar(evento.mensaje)
                LoginEvento.Autenticado -> onAutenticado()
            }
        }
    }

    LoginScreen(
        estado = estado,
        onCorreoChange = viewModel::onCorreoChange,
        onContrasenaChange = viewModel::onContrasenaChange,
        onEntrar = viewModel::iniciarSesion,
        onIrARegistro = onIrARegistro
    )
}

@Composable
fun LoginScreen(
    estado: LoginUiState,
    onCorreoChange: (String) -> Unit,
    onContrasenaChange: (String) -> Unit,
    onEntrar: () -> Unit,
    onIrARegistro: () -> Unit,
    modifier: Modifier = Modifier
) {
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
                value = estado.correo,
                onValueChange = onCorreoChange,
                label = { Text(text = stringResource(R.string.login_correo)) },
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
                label = { Text(text = stringResource(R.string.login_contrasena)) },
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
                keyboardActions = KeyboardActions(onDone = { onEntrar() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .contentType(ContentType.Password)
            )
            if (errorGeneral != null) {
                Text(
                    text = errorGeneral.aTexto(),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            PrimaryButton(
                texto = stringResource(R.string.login_entrar),
                onClick = onEntrar,
                modifier = Modifier.fillMaxWidth(),
                habilitado = !estado.bloqueado && !estado.cargando,
                cargando = estado.cargando
            )
            TextButton(
                onClick = onIrARegistro,
                modifier = Modifier.align(Alignment.CenterHorizontally),
                enabled = !estado.cargando
            ) {
                Text(text = stringResource(R.string.login_crear_cuenta))
            }
        }
    }
}

@Composable
private fun PreviewLogin(darkTheme: Boolean, estado: LoginUiState) {
    FoodHelpTheme(darkTheme = darkTheme) {
        LoginScreen(
            estado = estado,
            onCorreoChange = {},
            onContrasenaChange = {},
            onEntrar = {},
            onIrARegistro = {}
        )
    }
}

@Preview(name = "Claro", showBackground = true)
@Composable
private fun LoginClaroPreview() = PreviewLogin(darkTheme = false, estado = LoginUiState())

@Preview(name = "Oscuro", showBackground = true)
@Composable
private fun LoginOscuroPreview() = PreviewLogin(darkTheme = true, estado = LoginUiState())

@Preview(name = "Claro error", showBackground = true)
@Composable
private fun LoginErrorClaroPreview() = PreviewLogin(
    darkTheme = false,
    estado = LoginUiState(
        correo = "ana@ejemplo.com",
        contrasena = "incorrecta",
        errorGeneral = MensajeError.Recurso(R.string.error_credenciales_invalidas)
    )
)

@Preview(name = "Oscuro error", showBackground = true)
@Composable
private fun LoginErrorOscuroPreview() = PreviewLogin(
    darkTheme = true,
    estado = LoginUiState(
        correo = "ana@ejemplo.com",
        contrasena = "incorrecta",
        errorGeneral = MensajeError.Recurso(R.string.error_credenciales_invalidas)
    )
)
