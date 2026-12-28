package com.foodhelp.app.core.ui.component

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.foodhelp.app.R
import com.foodhelp.app.core.ui.theme.FoodHelpTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FoodTopBar(
    titulo: String,
    modifier: Modifier = Modifier,
    onVolver: (() -> Unit)? = null,
    onCampanaClick: (() -> Unit)? = null,
    alertasNoLeidas: Int = 0,
    onAvatarClick: (() -> Unit)? = null
) {
    TopAppBar(
        title = { Text(text = titulo) },
        modifier = modifier,
        navigationIcon = {
            if (onVolver != null) {
                IconButton(onClick = onVolver) {
                    Icon(
                        painter = painterResource(R.drawable.ic_volver),
                        contentDescription = stringResource(R.string.topbar_volver)
                    )
                }
            }
        },
        actions = {
            if (onCampanaClick != null) {
                IconButton(onClick = onCampanaClick) {
                    BadgedBox(
                        badge = {
                            if (alertasNoLeidas > 0) {
                                Badge {
                                    Text(
                                        text = if (alertasNoLeidas > 99) {
                                            stringResource(R.string.topbar_contador_maximo)
                                        } else {
                                            stringResource(
                                                R.string.topbar_contador_alertas,
                                                alertasNoLeidas
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_campana),
                            contentDescription = stringResource(R.string.topbar_alertas)
                        )
                    }
                }
            }
            if (onAvatarClick != null) {
                IconButton(onClick = onAvatarClick) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_avatar),
                            contentDescription = stringResource(R.string.topbar_cuenta),
                            modifier = Modifier
                                .padding(6.dp)
                                .size(20.dp)
                        )
                    }
                }
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            actionIconContentColor = MaterialTheme.colorScheme.onSurface,
            navigationIconContentColor = MaterialTheme.colorScheme.onSurface
        )
    )
}

@Composable
private fun PreviewFoodTopBar(darkTheme: Boolean, conRetorno: Boolean) {
    FoodHelpTheme(darkTheme = darkTheme) {
        Surface(color = MaterialTheme.colorScheme.background) {
            if (conRetorno) {
                FoodTopBar(titulo = "Detalle", onVolver = {})
            } else {
                FoodTopBar(
                    titulo = "Inventario",
                    onCampanaClick = {},
                    alertasNoLeidas = 3,
                    onAvatarClick = {}
                )
            }
        }
    }
}

@Preview(name = "Claro", showBackground = true)
@Composable
private fun FoodTopBarPestanaClaroPreview() =
    PreviewFoodTopBar(darkTheme = false, conRetorno = false)

@Preview(name = "Oscuro", showBackground = true)
@Composable
private fun FoodTopBarPestanaOscuroPreview() =
    PreviewFoodTopBar(darkTheme = true, conRetorno = false)

@Preview(name = "Claro retorno", showBackground = true)
@Composable
private fun FoodTopBarRetornoClaroPreview() =
    PreviewFoodTopBar(darkTheme = false, conRetorno = true)

@Preview(name = "Oscuro retorno", showBackground = true)
@Composable
private fun FoodTopBarRetornoOscuroPreview() =
    PreviewFoodTopBar(darkTheme = true, conRetorno = true)
