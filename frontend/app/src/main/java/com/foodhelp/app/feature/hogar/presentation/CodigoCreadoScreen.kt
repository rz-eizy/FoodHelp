package com.foodhelp.app.feature.hogar.presentation

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.foodhelp.app.R
import com.foodhelp.app.core.ui.component.PrimaryButton
import com.foodhelp.app.core.ui.theme.FoodHelpTheme

@Composable
fun CodigoCreadoRoute(codigoHogar: String, onContinuar: () -> Unit) {
    val context = LocalContext.current
    CodigoCreadoScreen(
        codigoHogar = codigoHogar,
        onCompartir = { compartirCodigo(context, codigoHogar) },
        onCopiar = { copiarCodigo(context, codigoHogar) },
        onContinuar = onContinuar
    )
}

@Composable
fun CodigoCreadoScreen(
    codigoHogar: String,
    onCompartir: () -> Unit,
    onCopiar: () -> Unit,
    onContinuar: () -> Unit,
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
                text = stringResource(R.string.hogar_compartir_texto, codigoHogar),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainer
            ) {
                Text(
                    text = codigoHogar,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = FontFamily.Monospace
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onCompartir,
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(text = stringResource(R.string.hogar_codigo_compartir))
                }
                OutlinedButton(
                    onClick = onCopiar,
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(text = stringResource(R.string.hogar_codigo_copiar))
                }
            }
            PrimaryButton(
                texto = stringResource(R.string.hogar_codigo_continuar),
                onClick = onContinuar,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

internal fun compartirCodigo(context: Context, codigoHogar: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(
            Intent.EXTRA_TEXT,
            context.getString(R.string.hogar_compartir_texto, codigoHogar)
        )
    }
    val chooser = Intent.createChooser(
        intent,
        context.getString(R.string.hogar_compartir_titulo)
    )
    context.startActivity(chooser)
}

internal fun copiarCodigo(context: Context, codigoHogar: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(
        ClipData.newPlainText(
            context.getString(R.string.hogar_codigo_etiqueta),
            codigoHogar
        )
    )
    Toast.makeText(context, R.string.hogar_codigo_copiado, Toast.LENGTH_SHORT).show()
}

@Composable
private fun PreviewCodigoCreado(darkTheme: Boolean) {
    FoodHelpTheme(darkTheme = darkTheme) {
        CodigoCreadoScreen(
            codigoHogar = "K7W9MNP2QR",
            onCompartir = {},
            onCopiar = {},
            onContinuar = {}
        )
    }
}

@Preview(name = "Claro", showBackground = true)
@Composable
private fun CodigoCreadoClaroPreview() = PreviewCodigoCreado(darkTheme = false)

@Preview(name = "Oscuro", showBackground = true)
@Composable
private fun CodigoCreadoOscuroPreview() = PreviewCodigoCreado(darkTheme = true)
