package com.foodhelp.app.core.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.foodhelp.app.R
import com.foodhelp.app.core.ui.theme.FoodHelpTheme
import com.foodhelp.app.core.ui.theme.LocalColoresUrgencia
import com.foodhelp.app.core.ui.theme.ParColoresUrgencia
import com.foodhelp.app.core.util.NivelUrgencia
import com.foodhelp.app.core.util.nivelDeUrgencia

@Composable
fun UrgencyChip(dias: Int, modifier: Modifier = Modifier) {
    val colores = when (nivelDeUrgencia(dias)) {
        NivelUrgencia.VENCIDO -> LocalColoresUrgencia.current.vencido

        NivelUrgencia.PRONTO -> LocalColoresUrgencia.current.pronto

        NivelUrgencia.PROXIMO -> LocalColoresUrgencia.current.proximo

        NivelUrgencia.HOLGADO -> ParColoresUrgencia(
            fondo = MaterialTheme.colorScheme.surfaceContainer,
            texto = MaterialTheme.colorScheme.onSurface
        )
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = colores.fondo,
        contentColor = colores.texto
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_urgencia),
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = textoUrgencia(dias),
                style = MaterialTheme.typography.labelMedium
            )
        }
    }
}

@Composable
private fun textoUrgencia(dias: Int): String = when {
    dias == -1 -> stringResource(R.string.urgencia_vencio_ayer)

    dias < -1 -> {
        val diasVencido = -dias
        pluralStringResource(R.plurals.urgencia_vencio_hace_dias, diasVencido, diasVencido)
    }

    dias == 0 -> stringResource(R.string.urgencia_vence_hoy)

    dias == 1 -> stringResource(R.string.urgencia_vence_manana)

    else -> pluralStringResource(R.plurals.urgencia_vence_en_dias, dias, dias)
}

@Composable
private fun PreviewUrgencyChip(darkTheme: Boolean) {
    FoodHelpTheme(darkTheme = darkTheme) {
        Surface(color = MaterialTheme.colorScheme.background) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                UrgencyChip(dias = -2)
                UrgencyChip(dias = 1)
                UrgencyChip(dias = 6)
            }
        }
    }
}

@Preview(name = "Claro", showBackground = true)
@Composable
private fun UrgencyChipClaroPreview() = PreviewUrgencyChip(darkTheme = false)

@Preview(name = "Oscuro", showBackground = true)
@Composable
private fun UrgencyChipOscuroPreview() = PreviewUrgencyChip(darkTheme = true)
