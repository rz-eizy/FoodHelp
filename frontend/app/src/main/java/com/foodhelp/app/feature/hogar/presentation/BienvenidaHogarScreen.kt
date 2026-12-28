package com.foodhelp.app.feature.hogar.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.foodhelp.app.R
import com.foodhelp.app.core.ui.component.PrimaryButton
import com.foodhelp.app.core.ui.theme.FoodHelpTheme

@Composable
fun BienvenidaHogarScreen(
    onCrear: () -> Unit,
    onUnirme: () -> Unit,
    onCuenta: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(R.string.hogar_bienvenida_mensaje),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            PrimaryButton(
                texto = stringResource(R.string.hogar_crear),
                onClick = onCrear,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedButton(
                onClick = onUnirme,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(text = stringResource(R.string.hogar_unirme))
            }
            TextButton(onClick = onCuenta) {
                Text(text = stringResource(R.string.hogar_bienvenida_cuenta))
            }
        }
    }
}

@Composable
private fun PreviewBienvenidaHogar(darkTheme: Boolean) {
    FoodHelpTheme(darkTheme = darkTheme) {
        BienvenidaHogarScreen(onCrear = {}, onUnirme = {}, onCuenta = {})
    }
}

@Preview(name = "Claro", showBackground = true)
@Composable
private fun BienvenidaHogarClaroPreview() = PreviewBienvenidaHogar(darkTheme = false)

@Preview(name = "Oscuro", showBackground = true)
@Composable
private fun BienvenidaHogarOscuroPreview() = PreviewBienvenidaHogar(darkTheme = true)
