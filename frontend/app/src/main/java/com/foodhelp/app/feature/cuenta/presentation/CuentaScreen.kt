package com.foodhelp.app.feature.cuenta.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.foodhelp.app.R
import com.foodhelp.app.core.ui.component.ErrorState
import com.foodhelp.app.core.ui.component.LoadingSkeleton
import com.foodhelp.app.core.ui.component.PrimaryButton
import com.foodhelp.app.core.ui.error.MensajeError
import com.foodhelp.app.core.ui.error.aTexto
import com.foodhelp.app.core.ui.theme.FoodHelpTheme

@Composable
fun CuentaRoute(
    onIrALogin: () -> Unit,
    onSnackbar: (Int) -> Unit,
    viewModel: CuentaViewModel = hiltViewModel()
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.eventos.collect { evento ->
            when (evento) {
                is CuentaEvento.MostrarSnackbar -> onSnackbar(evento.mensaje)
                CuentaEvento.IrALogin -> onIrALogin()
            }
        }
    }

    CuentaScreen(
        estado = estado,
        onReintentarCarga = viewModel::reintentarCargaPerfil,
        onCerrarSesionClick = viewModel::onCerrarSesionClick,
        onConfirmarCerrarSesion = viewModel::confirmarCerrarSesion,
        onSalirSoloEsteDispositivo = viewModel::salirSoloEsteDispositivo,
        onCancelarCerrarSesion = viewModel::cancelarCerrarSesion,
        onEliminarCuentaClick = viewModel::onEliminarCuentaClick,
        onContrasenaEliminarChange = viewModel::onContrasenaEliminarChange,
        onConfirmarEliminarCuenta = viewModel::confirmarEliminarCuenta,
        onCancelarEliminarCuenta = viewModel::cancelarEliminarCuenta
    )
}

@Composable
fun CuentaScreen(
    estado: CuentaUiState,
    onReintentarCarga: () -> Unit,
    onCerrarSesionClick: () -> Unit,
    onConfirmarCerrarSesion: () -> Unit,
    onSalirSoloEsteDispositivo: () -> Unit,
    onCancelarCerrarSesion: () -> Unit,
    onEliminarCuentaClick: () -> Unit,
    onContrasenaEliminarChange: (String) -> Unit,
    onConfirmarEliminarCuenta: () -> Unit,
    onCancelarEliminarCuenta: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        when {
            estado.cargandoPerfil -> {
                LoadingSkeleton(modifier = Modifier.padding(16.dp))
            }

            estado.errorPerfil != null -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    ErrorState(
                        mensaje = estado.errorPerfil.aTexto(),
                        onReintentar = onReintentarCarga
                    )
                }
            }

            else -> {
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
                            DatoPerfil(
                                etiqueta = stringResource(R.string.cuenta_nombre),
                                valor = estado.nombre
                            )
                            DatoPerfil(
                                etiqueta = stringResource(R.string.cuenta_correo),
                                valor = estado.correo
                            )
                        }
                    }
                    PrimaryButton(
                        texto = stringResource(R.string.cuenta_cerrar_sesion),
                        onClick = onCerrarSesionClick,
                        modifier = Modifier.fillMaxWidth()
                    )
                    TextButton(
                        onClick = onEliminarCuentaClick,
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !estado.eliminando
                    ) {
                        Text(
                            text = stringResource(R.string.cuenta_eliminar_cuenta),
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }

    if (estado.dialogoCerrarSesion) {
        DialogoCerrarSesion(
            estado = estado,
            onConfirmar = onConfirmarCerrarSesion,
            onSalirSoloEsteDispositivo = onSalirSoloEsteDispositivo,
            onCancelar = onCancelarCerrarSesion
        )
    }

    if (estado.dialogoEliminarCuenta) {
        DialogoEliminarCuenta(
            estado = estado,
            onContrasenaChange = onContrasenaEliminarChange,
            onConfirmar = onConfirmarEliminarCuenta,
            onCancelar = onCancelarEliminarCuenta
        )
    }
}

@Composable
private fun DatoPerfil(etiqueta: String, valor: String) {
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
private fun DialogoCerrarSesion(
    estado: CuentaUiState,
    onConfirmar: () -> Unit,
    onSalirSoloEsteDispositivo: () -> Unit,
    onCancelar: () -> Unit
) {
    AlertDialog(
        onDismissRequest = { if (!estado.cerrando) onCancelar() },
        title = { Text(text = stringResource(R.string.cuenta_cerrar_sesion)) },
        text = {
            val error = estado.errorCerrarSesion
            if (error != null) {
                Text(
                    text = error.aTexto(),
                    color = MaterialTheme.colorScheme.error
                )
            } else {
                Text(text = stringResource(R.string.cuenta_cerrar_sesion_aviso))
            }
        },
        confirmButton = {
            TextButton(
                onClick = onConfirmar,
                enabled = !estado.cerrando
            ) {
                Text(
                    text = if (estado.errorCerrarSesion == null) {
                        stringResource(R.string.cuenta_cerrar_sesion)
                    } else {
                        stringResource(R.string.reintentar)
                    }
                )
            }
        },
        dismissButton = {
            if (estado.salirSoloDisponible) {
                TextButton(
                    onClick = onSalirSoloEsteDispositivo,
                    enabled = !estado.cerrando
                ) {
                    Text(text = stringResource(R.string.cuenta_salir_solo_dispositivo))
                }
            } else {
                TextButton(
                    onClick = onCancelar,
                    enabled = !estado.cerrando
                ) {
                    Text(text = stringResource(R.string.cuenta_cancelar))
                }
            }
        }
    )
}

@Composable
private fun DialogoEliminarCuenta(
    estado: CuentaUiState,
    onContrasenaChange: (String) -> Unit,
    onConfirmar: () -> Unit,
    onCancelar: () -> Unit
) {
    AlertDialog(
        onDismissRequest = { if (!estado.eliminando) onCancelar() },
        title = { Text(text = stringResource(R.string.cuenta_eliminar_cuenta)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(text = stringResource(R.string.cuenta_eliminar_aviso))
                val errorContrasena = estado.errorContrasena
                val errorEliminar = estado.errorEliminar
                OutlinedTextField(
                    value = estado.contrasenaEliminar,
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
                        keyboardType = KeyboardType.Password
                    ),
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !estado.eliminando
                )
                if (errorEliminar != null) {
                    Text(
                        text = errorEliminar.aTexto(),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onConfirmar,
                enabled = !estado.eliminando && !estado.bloqueado
            ) {
                Text(text = stringResource(R.string.cuenta_eliminar_cuenta))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onCancelar,
                enabled = !estado.eliminando
            ) {
                Text(text = stringResource(R.string.cuenta_cancelar))
            }
        }
    )
}

@Composable
private fun PreviewCuenta(darkTheme: Boolean, estado: CuentaUiState) {
    FoodHelpTheme(darkTheme = darkTheme) {
        CuentaScreen(
            estado = estado,
            onReintentarCarga = {},
            onCerrarSesionClick = {},
            onConfirmarCerrarSesion = {},
            onSalirSoloEsteDispositivo = {},
            onCancelarCerrarSesion = {},
            onEliminarCuentaClick = {},
            onContrasenaEliminarChange = {},
            onConfirmarEliminarCuenta = {},
            onCancelarEliminarCuenta = {}
        )
    }
}

@Preview(name = "Claro", showBackground = true)
@Composable
private fun CuentaClaroPreview() = PreviewCuenta(
    darkTheme = false,
    estado = CuentaUiState(
        cargandoPerfil = false,
        nombre = "Ana Gómez",
        correo = "ana@ejemplo.com"
    )
)

@Preview(name = "Oscuro", showBackground = true)
@Composable
private fun CuentaOscuroPreview() = PreviewCuenta(
    darkTheme = true,
    estado = CuentaUiState(
        cargandoPerfil = false,
        nombre = "Ana Gómez",
        correo = "ana@ejemplo.com"
    )
)

@Preview(name = "Claro diálogo", showBackground = true)
@Composable
private fun CuentaDialogoClaroPreview() = PreviewCuenta(
    darkTheme = false,
    estado = CuentaUiState(
        cargandoPerfil = false,
        nombre = "Ana Gómez",
        correo = "ana@ejemplo.com",
        dialogoCerrarSesion = true
    )
)

@Preview(name = "Oscuro error", showBackground = true)
@Composable
private fun CuentaErrorClaroPreview() = PreviewCuenta(
    darkTheme = true,
    estado = CuentaUiState(
        cargandoPerfil = false,
        errorPerfil = MensajeError.Recurso(R.string.error_sin_conexion)
    )
)

@Preview(name = "Claro eliminar", showBackground = true)
@Composable
private fun CuentaEliminarClaroPreview() = PreviewCuenta(
    darkTheme = false,
    estado = CuentaUiState(
        cargandoPerfil = false,
        nombre = "Ana Gómez",
        correo = "ana@ejemplo.com",
        dialogoEliminarCuenta = true
    )
)

@Preview(name = "Oscuro eliminar", showBackground = true)
@Composable
private fun CuentaEliminarOscuroPreview() = PreviewCuenta(
    darkTheme = true,
    estado = CuentaUiState(
        cargandoPerfil = false,
        nombre = "Ana Gómez",
        correo = "ana@ejemplo.com",
        dialogoEliminarCuenta = true
    )
)
