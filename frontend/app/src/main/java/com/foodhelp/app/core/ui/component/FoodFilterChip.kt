package com.foodhelp.app.core.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.foodhelp.app.core.ui.theme.FoodHelpTheme

@Composable
fun FoodFilterChip(
    etiqueta: String,
    seleccionado: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    FilterChip(
        selected = seleccionado,
        onClick = onClick,
        label = { Text(text = etiqueta) },
        modifier = modifier,
        colors = FilterChipDefaults.filterChipColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            labelColor = MaterialTheme.colorScheme.onSurface,
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
        )
    )
}

@Composable
private fun PreviewFoodFilterChip(darkTheme: Boolean) {
    FoodHelpTheme(darkTheme = darkTheme) {
        Surface(color = MaterialTheme.colorScheme.background) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FoodFilterChip(etiqueta = "Todos", seleccionado = true, onClick = {})
                FoodFilterChip(etiqueta = "Vencidos", seleccionado = false, onClick = {})
            }
        }
    }
}

@Preview(name = "Claro", showBackground = true)
@Composable
private fun FoodFilterChipClaroPreview() = PreviewFoodFilterChip(darkTheme = false)

@Preview(name = "Oscuro", showBackground = true)
@Composable
private fun FoodFilterChipOscuroPreview() = PreviewFoodFilterChip(darkTheme = true)
