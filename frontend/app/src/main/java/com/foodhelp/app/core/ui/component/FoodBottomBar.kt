package com.foodhelp.app.core.ui.component

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.foodhelp.app.R
import com.foodhelp.app.core.ui.theme.FoodHelpTheme

enum class DestinoPrincipal {
    INVENTARIO,
    RECETAS,
    HOGAR
}

@Composable
fun FoodBottomBar(
    destinoSeleccionado: DestinoPrincipal,
    onSeleccionar: (DestinoPrincipal) -> Unit,
    modifier: Modifier = Modifier
) {
    NavigationBar(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background
    ) {
        DestinoPrincipal.entries.forEach { destino ->
            NavigationBarItem(
                selected = destino == destinoSeleccionado,
                onClick = { onSeleccionar(destino) },
                icon = {
                    Icon(
                        painter = painterResource(iconoDe(destino)),
                        contentDescription = null
                    )
                },
                label = { Text(text = stringResource(etiquetaDe(destino))) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
        }
    }
}

@DrawableRes
private fun iconoDe(destino: DestinoPrincipal): Int = when (destino) {
    DestinoPrincipal.INVENTARIO -> R.drawable.ic_inventario
    DestinoPrincipal.RECETAS -> R.drawable.ic_recetas
    DestinoPrincipal.HOGAR -> R.drawable.ic_hogar
}

@StringRes
private fun etiquetaDe(destino: DestinoPrincipal): Int = when (destino) {
    DestinoPrincipal.INVENTARIO -> R.string.pestana_inventario
    DestinoPrincipal.RECETAS -> R.string.pestana_recetas
    DestinoPrincipal.HOGAR -> R.string.pestana_hogar
}

@Composable
private fun PreviewFoodBottomBar(darkTheme: Boolean) {
    FoodHelpTheme(darkTheme = darkTheme) {
        FoodBottomBar(
            destinoSeleccionado = DestinoPrincipal.INVENTARIO,
            onSeleccionar = {}
        )
    }
}

@Preview(name = "Claro", showBackground = true)
@Composable
private fun FoodBottomBarClaroPreview() = PreviewFoodBottomBar(darkTheme = false)

@Preview(name = "Oscuro", showBackground = true)
@Composable
private fun FoodBottomBarOscuroPreview() = PreviewFoodBottomBar(darkTheme = true)
