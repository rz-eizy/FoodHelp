package com.foodhelp.app.feature.alertas.presentation

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.foodhelp.app.R
import com.foodhelp.app.core.ui.component.EmptyState
import com.foodhelp.app.core.ui.component.ErrorState
import com.foodhelp.app.core.ui.component.FoodFilterChip
import com.foodhelp.app.core.ui.component.LoadingSkeleton
import com.foodhelp.app.core.ui.component.UrgencyChip
import com.foodhelp.app.core.ui.error.aTexto
import com.foodhelp.app.core.ui.theme.FoodHelpTheme
import com.foodhelp.app.feature.alertas.domain.Alerta
import java.time.LocalDate

data class AlertasAcciones(
    val onFiltroChange: (FiltroAlertas) -> Unit = {},
    val onReintentar: () -> Unit = {},
    val onMarcarTodas: () -> Unit = {},
    val onAlertaClick: (Alerta) -> Unit = {},
    val onMarcarLeida: (Alerta) -> Unit = {},
    val onCargarMas: () -> Unit = {}
)

@Composable
fun AlertasRoute(
    onIrADetalle: (String) -> Unit,
    onIrALogin: () -> Unit,
    onIrABienvenidaHogar: () -> Unit,
    onSnackbar: (Int) -> Unit,
    viewModel: AlertasViewModel = hiltViewModel()
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.eventos.collect { evento ->
            when (evento) {
                is AlertasEvento.MostrarSnackbar -> onSnackbar(evento.mensaje)
                is AlertasEvento.IrADetalle -> onIrADetalle(evento.articuloId)
                AlertasEvento.IrALogin -> onIrALogin()
                AlertasEvento.IrABienvenidaHogar -> onIrABienvenidaHogar()
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.alVolver()
    }

    AlertasScreen(
        estado = estado,
        acciones = AlertasAcciones(
            onFiltroChange = viewModel::seleccionarFiltro,
            onReintentar = viewModel::reintentar,
            onMarcarTodas = viewModel::marcarTodas,
            onAlertaClick = viewModel::onAlertaClick,
            onMarcarLeida = viewModel::marcarLeida,
            onCargarMas = viewModel::cargarMas
        )
    )
}

@Composable
fun AlertasScreen(
    estado: AlertasUiState,
    acciones: AlertasAcciones,
    modifier: Modifier = Modifier
) {
    val mostrarErrorCompleto = estado.errorCarga != null && estado.alertas.isEmpty()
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

            else -> Column(modifier = Modifier.fillMaxSize()) {
                FiltrosAlertas(
                    estado = estado,
                    onFiltroChange = acciones.onFiltroChange
                )
                CabeceraAlertas(
                    estado = estado,
                    onMarcarTodas = acciones.onMarcarTodas
                )
                ContenidoAlertas(
                    estado = estado,
                    acciones = acciones
                )
            }
        }
    }
}

@Composable
private fun FiltrosAlertas(estado: AlertasUiState, onFiltroChange: (FiltroAlertas) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FoodFilterChip(
            etiqueta = stringResource(R.string.alertas_filtro_todas),
            seleccionado = estado.filtro == FiltroAlertas.TODAS,
            onClick = { onFiltroChange(FiltroAlertas.TODAS) }
        )
        FoodFilterChip(
            etiqueta = stringResource(R.string.alertas_filtro_no_leidas, estado.noLeidas),
            seleccionado = estado.filtro == FiltroAlertas.NO_LEIDAS,
            onClick = { onFiltroChange(FiltroAlertas.NO_LEIDAS) }
        )
        FoodFilterChip(
            etiqueta = stringResource(R.string.alertas_filtro_leidas),
            seleccionado = estado.filtro == FiltroAlertas.LEIDAS,
            onClick = { onFiltroChange(FiltroAlertas.LEIDAS) }
        )
    }
}

@Composable
private fun CabeceraAlertas(estado: AlertasUiState, onMarcarTodas: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            TextButton(
                onClick = onMarcarTodas,
                enabled = estado.noLeidas > 0 &&
                    !estado.marcandoTodas &&
                    estado.marcandoLeidas.isEmpty()
            ) {
                Text(text = stringResource(R.string.alertas_marcar_todas))
            }
        }
        Text(
            text = stringResource(R.string.alertas_aviso),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ContenidoAlertas(estado: AlertasUiState, acciones: AlertasAcciones) {
    if (estado.alertas.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            EmptyState(
                mensaje = stringResource(mensajeVacio(estado.filtro)),
                modifier = Modifier.padding(16.dp)
            )
        }
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(items = estado.alertas, key = { it.id }) { alerta ->
            FilaAlerta(
                alerta = alerta,
                marcando = alerta.id in estado.marcandoLeidas || estado.marcandoTodas,
                onAlertaClick = acciones.onAlertaClick,
                onMarcarLeida = acciones.onMarcarLeida
            )
        }
        if (estado.hayMas) {
            item(key = "cargar-mas") {
                LaunchedEffect(estado.alertas.size) {
                    acciones.onCargarMas()
                }
                if (estado.cargandoMas) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
private fun FilaAlerta(
    alerta: Alerta,
    marcando: Boolean,
    onAlertaClick: (Alerta) -> Unit,
    onMarcarLeida: (Alerta) -> Unit
) {
    val fondo = if (alerta.leida) {
        MaterialTheme.colorScheme.surfaceContainer
    } else {
        MaterialTheme.colorScheme.primaryContainer
    }
    val contenido = if (alerta.leida) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.onPrimaryContainer
    }
    Card(
        onClick = { onAlertaClick(alerta) },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = fondo,
            contentColor = contenido
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!alerta.leida) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                    )
                }
                Text(
                    text = alerta.nombreProducto,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                UrgencyChip(dias = alerta.diasRestantes)
                if (!alerta.leida) {
                    TextButton(
                        onClick = { onMarcarLeida(alerta) },
                        enabled = !marcando
                    ) {
                        Text(text = stringResource(R.string.alertas_marcar_leida))
                    }
                }
            }
        }
    }
}

@StringRes
private fun mensajeVacio(filtro: FiltroAlertas): Int = when (filtro) {
    FiltroAlertas.TODAS -> R.string.alertas_vacio_todas
    FiltroAlertas.NO_LEIDAS -> R.string.alertas_vacio_no_leidas
    FiltroAlertas.LEIDAS -> R.string.alertas_vacio_leidas
}

private fun estadoPreview() = AlertasUiState(
    cargandoInicial = false,
    noLeidas = 1,
    alertas = listOf(
        Alerta(
            id = "al1",
            articuloId = "a1",
            nombreProducto = "Yogurt Natural",
            diasRestantes = 2,
            leida = false,
            fechaCreacion = LocalDate.of(2026, 11, 15),
            vencido = false
        ),
        Alerta(
            id = "al2",
            articuloId = "a2",
            nombreProducto = "Pan de molde",
            diasRestantes = -1,
            leida = true,
            fechaCreacion = LocalDate.of(2026, 11, 14),
            vencido = true
        )
    )
)

@Composable
private fun PreviewAlertas(darkTheme: Boolean) {
    FoodHelpTheme(darkTheme = darkTheme) {
        AlertasScreen(
            estado = estadoPreview(),
            acciones = AlertasAcciones()
        )
    }
}

@Preview(name = "Claro", showBackground = true)
@Composable
private fun AlertasClaroPreview() = PreviewAlertas(darkTheme = false)

@Preview(name = "Oscuro", showBackground = true)
@Composable
private fun AlertasOscuroPreview() = PreviewAlertas(darkTheme = true)
