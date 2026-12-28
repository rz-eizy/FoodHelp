package com.foodhelp.app.core.ui.component

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.foodhelp.app.core.ui.theme.FoodHelpTheme

@Composable
fun InfoTag(texto: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
    ) {
        Text(
            text = texto,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelMedium
        )
    }
}

@Composable
private fun PreviewInfoTag(darkTheme: Boolean) {
    FoodHelpTheme(darkTheme = darkTheme) {
        Surface(color = MaterialTheme.colorScheme.background) {
            InfoTag(texto = "30 minutos")
        }
    }
}

@Preview(name = "Claro", showBackground = true)
@Composable
private fun InfoTagClaroPreview() = PreviewInfoTag(darkTheme = false)

@Preview(name = "Oscuro", showBackground = true)
@Composable
private fun InfoTagOscuroPreview() = PreviewInfoTag(darkTheme = true)
