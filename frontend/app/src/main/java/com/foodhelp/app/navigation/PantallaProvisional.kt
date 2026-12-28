package com.foodhelp.app.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.foodhelp.app.core.ui.theme.FoodHelpTheme

@Composable
fun PantallaProvisional(titulo: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = titulo,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun PreviewPantallaProvisional(darkTheme: Boolean) {
    FoodHelpTheme(darkTheme = darkTheme) {
        Surface(color = MaterialTheme.colorScheme.background) {
            PantallaProvisional(titulo = "Inventario")
        }
    }
}

@Preview(name = "Claro", showBackground = true)
@Composable
private fun PantallaProvisionalClaroPreview() = PreviewPantallaProvisional(darkTheme = false)

@Preview(name = "Oscuro", showBackground = true)
@Composable
private fun PantallaProvisionalOscuroPreview() = PreviewPantallaProvisional(darkTheme = true)
