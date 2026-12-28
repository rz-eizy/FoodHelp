package com.foodhelp.app.feature.apertura.presentation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.foodhelp.app.R
import com.foodhelp.app.core.ui.component.ErrorState
import com.foodhelp.app.core.ui.component.LoadingSkeleton
import com.foodhelp.app.core.ui.theme.FoodHelpTheme

@Composable
fun AperturaRoute(
    onIrALogin: (sesionExpirada: Boolean) -> Unit,
    onIrABienvenidaHogar: () -> Unit,
    onIrAInventario: () -> Unit,
    viewModel: AperturaViewModel = hiltViewModel()
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.eventos.collect { evento ->
            when (evento) {
                is AperturaEvento.IrALogin -> onIrALogin(evento.sesionExpirada)
                AperturaEvento.IrABienvenidaHogar -> onIrABienvenidaHogar()
                AperturaEvento.IrAInventario -> onIrAInventario()
            }
        }
    }

    AperturaScreen(estado = estado, onReintentar = viewModel::reintentar)
}

@Composable
fun AperturaScreen(
    estado: AperturaUiState,
    onReintentar: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            when (estado) {
                AperturaUiState.Cargando -> {
                    LoadingSkeleton(modifier = Modifier.padding(16.dp))
                }

                is AperturaUiState.Error -> {
                    ErrorState(
                        mensaje = stringResource(estado.mensaje),
                        onReintentar = onReintentar,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
            }
        }
    }
}

@Composable
private fun PreviewApertura(darkTheme: Boolean, estado: AperturaUiState) {
    FoodHelpTheme(darkTheme = darkTheme) {
        AperturaScreen(estado = estado, onReintentar = {})
    }
}

@Preview(name = "Claro cargando", showBackground = true)
@Composable
private fun AperturaCargandoClaroPreview() =
    PreviewApertura(darkTheme = false, estado = AperturaUiState.Cargando)

@Preview(name = "Oscuro cargando", showBackground = true)
@Composable
private fun AperturaCargandoOscuroPreview() =
    PreviewApertura(darkTheme = true, estado = AperturaUiState.Cargando)

@Preview(name = "Claro error", showBackground = true)
@Composable
private fun AperturaErrorClaroPreview() =
    PreviewApertura(darkTheme = false, estado = AperturaUiState.Error(R.string.error_generico))

@Preview(name = "Oscuro error", showBackground = true)
@Composable
private fun AperturaErrorOscuroPreview() =
    PreviewApertura(darkTheme = true, estado = AperturaUiState.Error(R.string.error_generico))
