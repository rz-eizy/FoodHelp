package com.foodhelp.app.core.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.foodhelp.app.R
import com.foodhelp.app.core.ui.theme.FoodHelpTheme

@Composable
fun LoadingSkeleton(modifier: Modifier = Modifier, filas: Int = 4) {
    val descripcion = stringResource(R.string.cargando)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .semantics { contentDescription = descripcion },
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        repeat(filas) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(88.dp),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainer
            ) {}
        }
    }
}

@Composable
fun EmptyState(
    mensaje: String,
    modifier: Modifier = Modifier,
    textoAccion: String? = null,
    onAccion: (() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = mensaje,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (textoAccion != null && onAccion != null) {
            PrimaryButton(texto = textoAccion, onClick = onAccion)
        }
    }
}

@Composable
fun ErrorState(mensaje: String, onReintentar: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = mensaje,
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center
        )
        PrimaryButton(
            texto = stringResource(R.string.reintentar),
            onClick = onReintentar
        )
    }
}

@Composable
private fun PreviewEstados(darkTheme: Boolean) {
    FoodHelpTheme(darkTheme = darkTheme) {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                LoadingSkeleton(filas = 2)
                EmptyState(mensaje = "Tu despensa está vacía.")
                ErrorState(mensaje = "Algo salió mal.", onReintentar = {})
            }
        }
    }
}

@Preview(name = "Claro", showBackground = true)
@Composable
private fun EstadosClaroPreview() = PreviewEstados(darkTheme = false)

@Preview(name = "Oscuro", showBackground = true)
@Composable
private fun EstadosOscuroPreview() = PreviewEstados(darkTheme = true)
