package com.foodhelp.app.core.ui.component

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.foodhelp.app.core.ui.theme.FoodHelpTheme

@Composable
fun PrimaryButton(
    texto: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    habilitado: Boolean = true,
    cargando: Boolean = false
) {
    Button(
        onClick = { if (!cargando) onClick() },
        modifier = modifier.defaultMinSize(minHeight = 48.dp),
        enabled = habilitado,
        shape = RoundedCornerShape(12.dp)
    ) {
        if (cargando) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = MaterialTheme.colorScheme.onPrimary,
                strokeWidth = 2.dp
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(text = texto)
    }
}

@Composable
private fun PreviewPrimaryButton(darkTheme: Boolean) {
    FoodHelpTheme(darkTheme = darkTheme) {
        Surface(color = MaterialTheme.colorScheme.background) {
            PrimaryButton(texto = "Guardar", onClick = {})
        }
    }
}

@Preview(name = "Claro", showBackground = true)
@Composable
private fun PrimaryButtonClaroPreview() = PreviewPrimaryButton(darkTheme = false)

@Preview(name = "Oscuro", showBackground = true)
@Composable
private fun PrimaryButtonOscuroPreview() = PreviewPrimaryButton(darkTheme = true)
