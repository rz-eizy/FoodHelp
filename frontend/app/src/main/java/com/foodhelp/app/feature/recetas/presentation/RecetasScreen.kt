package com.foodhelp.app.feature.recetas.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.foodhelp.app.R
import com.foodhelp.app.core.ui.component.EmptyState
import com.foodhelp.app.core.ui.component.ErrorState
import com.foodhelp.app.core.ui.component.InfoTag
import com.foodhelp.app.core.ui.component.LoadingSkeleton
import com.foodhelp.app.core.ui.error.aTexto
import com.foodhelp.app.core.ui.theme.FoodHelpTheme
import com.foodhelp.app.feature.recetas.domain.RecetaSugerida

data class RecetasAcciones(
    val onRefrescar: () -> Unit = {},
    val onReintentar: () -> Unit = {},
    val onRecetaClick: (RecetaSugerida) -> Unit = {}
)

@Composable
fun RecetasRoute(
    onIrADetalle: (Int) -> Unit,
    onIrALogin: () -> Unit,
    onIrABienvenidaHogar: () -> Unit,
    onSnackbar: (Int) -> Unit,
    viewModel: RecetasViewModel = hiltViewModel()
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.eventos.collect { evento ->
            when (evento) {
                is RecetasEvento.MostrarSnackbar -> onSnackbar(evento.mensaje)
                is RecetasEvento.IrADetalle -> onIrADetalle(evento.recetaId)
                RecetasEvento.IrALogin -> onIrALogin()
                RecetasEvento.IrABienvenidaHogar -> onIrABienvenidaHogar()
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.alVolver()
    }

    RecetasScreen(
        estado = estado,
        acciones = RecetasAcciones(
            onRefrescar = viewModel::refrescar,
            onReintentar = viewModel::reintentar,
            onRecetaClick = viewModel::onRecetaClick
        )
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecetasScreen(
    estado: RecetasUiState,
    acciones: RecetasAcciones,
    modifier: Modifier = Modifier
) {
    val mostrarErrorCompleto = estado.errorCarga != null && estado.sugerencias.isEmpty() &&
        !estado.inventarioVacio
    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        when {
            estado.cargandoInicial -> LoadingSkeleton(modifier = Modifier.padding(16.dp))

            mostrarErrorCompleto -> Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                ErrorState(
                    mensaje = estado.errorCarga.aTexto(),
                    onReintentar = acciones.onReintentar
                )
            }

            else -> PullToRefreshBox(
                isRefreshing = estado.refrescando,
                onRefresh = acciones.onRefrescar,
                modifier = Modifier.fillMaxSize()
            ) {
                when {
                    estado.inventarioVacio -> ContenidoVacio(
                        texto = stringResource(R.string.recetas_vacio_inventario)
                    )

                    estado.sugerencias.isEmpty() -> ContenidoVacio(
                        texto = stringResource(R.string.recetas_vacio_lista),
                        textoAccion = stringResource(R.string.reintentar),
                        onAccion = acciones.onReintentar
                    )

                    else -> ListaRecetas(
                        sugerencias = estado.sugerencias,
                        onRecetaClick = acciones.onRecetaClick
                    )
                }
            }
        }
    }
}

@Composable
private fun ContenidoVacio(
    texto: String,
    textoAccion: String? = null,
    onAccion: (() -> Unit)? = null
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        contentAlignment = Alignment.Center
    ) {
        EmptyState(
            mensaje = texto,
            textoAccion = textoAccion,
            onAccion = onAccion,
            modifier = Modifier.padding(16.dp)
        )
    }
}

@Composable
private fun ListaRecetas(
    sugerencias: List<RecetaSugerida>,
    onRecetaClick: (RecetaSugerida) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "info-idioma") {
            InfoTag(texto = stringResource(R.string.recetas_en_ingles))
        }
        items(items = sugerencias, key = { it.id }) { receta ->
            TarjetaReceta(receta = receta, onRecetaClick = onRecetaClick)
        }
    }
}

@Composable
private fun TarjetaReceta(receta: RecetaSugerida, onRecetaClick: (RecetaSugerida) -> Unit) {
    Card(
        onClick = { onRecetaClick(receta) },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            ImagenReceta(
                imagen = receta.imagen,
                titulo = receta.titulo,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 10f)
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = receta.titulo,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (receta.faltanIngredientes == 0) {
                        stringResource(R.string.recetas_tienes_todo)
                    } else {
                        pluralStringResource(
                            R.plurals.recetas_faltan_ingredientes,
                            receta.faltanIngredientes,
                            receta.faltanIngredientes
                        )
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (receta.faltanIngredientes == 0) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
        }
    }
}

@Composable
fun ImagenReceta(imagen: String?, titulo: String, modifier: Modifier = Modifier) {
    val descripcion = stringResource(R.string.recetas_imagen, titulo)
    if (imagen.isNullOrBlank()) {
        Box(
            modifier = modifier,
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(R.drawable.ic_recetas),
                        contentDescription = descripcion,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(48.dp)
                    )
                }
            }
        }
    } else {
        AsyncImage(
            model = imagen,
            contentDescription = descripcion,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    }
}

private fun estadoPreview() = RecetasUiState(
    cargandoInicial = false,
    sugerencias = listOf(
        RecetaSugerida(
            id = 716429,
            titulo = "Pasta with Garlic, Scallions, Cauliflower & Breadcrumbs",
            imagen = null,
            faltanIngredientes = 1
        ),
        RecetaSugerida(
            id = 123456,
            titulo = "Tostadas con palta",
            imagen = null,
            faltanIngredientes = 0
        )
    )
)

@Composable
private fun PreviewRecetas(darkTheme: Boolean) {
    FoodHelpTheme(darkTheme = darkTheme) {
        RecetasScreen(
            estado = estadoPreview(),
            acciones = RecetasAcciones()
        )
    }
}

@Preview(name = "Claro", showBackground = true)
@Composable
private fun RecetasClaroPreview() = PreviewRecetas(darkTheme = false)

@Preview(name = "Oscuro", showBackground = true)
@Composable
private fun RecetasOscuroPreview() = PreviewRecetas(darkTheme = true)
