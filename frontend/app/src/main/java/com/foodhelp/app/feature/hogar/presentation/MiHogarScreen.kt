package com.foodhelp.app.feature.hogar.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.foodhelp.app.R
import com.foodhelp.app.core.ui.component.ErrorState
import com.foodhelp.app.core.ui.component.InfoTag
import com.foodhelp.app.core.ui.component.LoadingSkeleton
import com.foodhelp.app.core.ui.error.aTexto
import com.foodhelp.app.core.ui.theme.FoodHelpTheme
import com.foodhelp.app.feature.hogar.domain.Hogar
import com.foodhelp.app.feature.hogar.domain.MiembroHogar

data class MiHogarAcciones(
    val onReintentar: () -> Unit = {},
    val onCompartir: (String) -> Unit = {},
    val onCopiar: (String) -> Unit = {},
    val onExpulsar: (MiembroHogar) -> Unit = {},
    val onPedirSalir: () -> Unit = {},
    val onCerrarDialogoSalida: () -> Unit = {},
    val onConfirmarSalir: () -> Unit = {}
)

@Composable
fun MiHogarRoute(
    onIrALogin: () -> Unit,
    onIrABienvenidaHogar: () -> Unit,
    onSnackbar: (Int) -> Unit,
    viewModel: MiHogarViewModel = hiltViewModel()
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(viewModel) {
        viewModel.eventos.collect { evento ->
            when (evento) {
                is MiHogarEvento.MostrarSnackbar -> onSnackbar(evento.mensaje)
                MiHogarEvento.IrALogin -> onIrALogin()
                MiHogarEvento.IrABienvenidaHogar -> onIrABienvenidaHogar()
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.alVolver()
    }

    MiHogarScreen(
        estado = estado,
        acciones = MiHogarAcciones(
            onReintentar = viewModel::reintentar,
            onCompartir = { codigo -> compartirCodigo(context, codigo) },
            onCopiar = { codigo -> copiarCodigo(context, codigo) },
            onExpulsar = viewModel::expulsar,
            onPedirSalir = viewModel::pedirSalir,
            onCerrarDialogoSalida = viewModel::cerrarDialogoSalida,
            onConfirmarSalir = viewModel::confirmarSalir
        )
    )
}

@Composable
fun MiHogarScreen(
    estado: MiHogarUiState,
    acciones: MiHogarAcciones,
    modifier: Modifier = Modifier
) {
    val mostrarErrorCompleto = estado.errorCarga != null && estado.hogar == null
    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        when {
            estado.cargandoInicial -> LoadingSkeleton(modifier = Modifier.padding(16.dp))

            mostrarErrorCompleto -> Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                ErrorState(
                    mensaje = estado.errorCarga.aTexto(),
                    onReintentar = acciones.onReintentar
                )
            }

            else -> {
                val hogar = estado.hogar ?: return@Surface
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    DatosHogar(
                        hogar = hogar,
                        onCompartir = acciones.onCompartir,
                        onCopiar = acciones.onCopiar
                    )
                    IntegrantesHogar(
                        usuarios = hogar.usuarios,
                        puedeExpulsar = hogar.esPropietario,
                        expulsandoId = estado.expulsandoId,
                        onExpulsar = acciones.onExpulsar
                    )
                    OutlinedButton(
                        onClick = acciones.onPedirSalir,
                        enabled = !estado.saliendo,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.mi_hogar_salir),
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
                estado.dialogoSalida?.let { tipo ->
                    DialogoSalirHogar(
                        tipo = tipo,
                        saliendo = estado.saliendo,
                        onCerrar = acciones.onCerrarDialogoSalida,
                        onConfirmar = acciones.onConfirmarSalir
                    )
                }
            }
        }
    }
}

@Composable
private fun DatosHogar(hogar: Hogar, onCompartir: (String) -> Unit, onCopiar: (String) -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = hogar.nombre,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.hogar_codigo_etiqueta),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = hogar.codigoHogar,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = FontFamily.Monospace
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = { onCompartir(hogar.codigoHogar) },
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(text = stringResource(R.string.hogar_codigo_compartir))
                }
                OutlinedButton(
                    onClick = { onCopiar(hogar.codigoHogar) },
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(text = stringResource(R.string.hogar_codigo_copiar))
                }
            }
        }
    }
}

@Composable
private fun IntegrantesHogar(
    usuarios: List<MiembroHogar>,
    puedeExpulsar: Boolean,
    expulsandoId: String?,
    onExpulsar: (MiembroHogar) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = stringResource(R.string.mi_hogar_integrantes),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainer
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                usuarios.forEach { miembro ->
                    FilaIntegrante(
                        miembro = miembro,
                        puedeExpulsar = puedeExpulsar,
                        habilitado = expulsandoId == null,
                        onExpulsar = onExpulsar
                    )
                }
            }
        }
    }
}

@Composable
private fun FilaIntegrante(
    miembro: MiembroHogar,
    puedeExpulsar: Boolean,
    habilitado: Boolean,
    onExpulsar: (MiembroHogar) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = miembro.nombre,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        if (miembro.esPropietario) {
            InfoTag(texto = stringResource(R.string.mi_hogar_propietario))
        }
        if (puedeExpulsar && !miembro.esPropietario) {
            var menuAbierto by remember { mutableStateOf(false) }
            Box {
                IconButton(
                    onClick = { menuAbierto = true },
                    enabled = habilitado
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_mas_opciones),
                        contentDescription = stringResource(
                            R.string.mi_hogar_mas_opciones,
                            miembro.nombre
                        )
                    )
                }
                DropdownMenu(
                    expanded = menuAbierto,
                    onDismissRequest = { menuAbierto = false }
                ) {
                    DropdownMenuItem(
                        text = { Text(text = stringResource(R.string.mi_hogar_expulsar)) },
                        onClick = {
                            menuAbierto = false
                            onExpulsar(miembro)
                        },
                        enabled = habilitado
                    )
                }
            }
        }
    }
}

@Composable
private fun DialogoSalirHogar(
    tipo: TipoSalidaHogar,
    saliendo: Boolean,
    onCerrar: () -> Unit,
    onConfirmar: () -> Unit
) {
    val mensaje = when (tipo) {
        TipoSalidaHogar.ULTIMO -> R.string.mi_hogar_salir_mensaje_ultimo
        TipoSalidaHogar.PROPIETARIO -> R.string.mi_hogar_salir_mensaje_propietario
        TipoSalidaHogar.INTEGRANTE -> R.string.mi_hogar_salir_mensaje_integrante
    }
    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text(text = stringResource(R.string.mi_hogar_salir_titulo)) },
        text = { Text(text = stringResource(mensaje)) },
        confirmButton = {
            Button(
                onClick = onConfirmar,
                enabled = !saliendo
            ) {
                Text(text = stringResource(R.string.mi_hogar_salir_confirmar))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onCerrar,
                enabled = !saliendo
            ) {
                Text(text = stringResource(R.string.mi_hogar_cancelar))
            }
        }
    )
}

private fun hogarPreview() = Hogar(
    id = "e4b9d032-124b-4a5f-9562-b9e7bdfa1832",
    nombre = "Casa de Campo",
    codigoHogar = "K7W9MNP2QR",
    esPropietario = true,
    usuarios = listOf(
        MiembroHogar(
            id = "c1f7b82e-9d21-4f76-88a1-5f053e1ad944",
            nombre = "Ana Gómez",
            esPropietario = true
        ),
        MiembroHogar(
            id = "9f8432a1-55bb-4770-bc10-1845bbcd4123",
            nombre = "Carlos López",
            esPropietario = false
        )
    )
)

@Composable
private fun PreviewMiHogar(darkTheme: Boolean, estado: MiHogarUiState) {
    FoodHelpTheme(darkTheme = darkTheme) {
        MiHogarScreen(estado = estado, acciones = MiHogarAcciones())
    }
}

@Preview(name = "Claro", showBackground = true)
@Composable
private fun MiHogarClaroPreview() = PreviewMiHogar(
    darkTheme = false,
    estado = MiHogarUiState(cargandoInicial = false, hogar = hogarPreview())
)

@Preview(name = "Oscuro", showBackground = true)
@Composable
private fun MiHogarOscuroPreview() = PreviewMiHogar(
    darkTheme = true,
    estado = MiHogarUiState(cargandoInicial = false, hogar = hogarPreview())
)
