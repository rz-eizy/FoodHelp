package com.foodhelp.app.feature.recetas.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.foodhelp.app.R
import com.foodhelp.app.core.ui.component.ErrorState
import com.foodhelp.app.core.ui.component.InfoTag
import com.foodhelp.app.core.ui.component.LoadingSkeleton
import com.foodhelp.app.core.ui.error.aTexto
import com.foodhelp.app.core.ui.theme.FoodHelpTheme
import com.foodhelp.app.feature.recetas.domain.Ingrediente
import com.foodhelp.app.feature.recetas.domain.PasoReceta
import com.foodhelp.app.feature.recetas.domain.RecetaDetalle
import com.foodhelp.app.feature.recetas.domain.textoIngrediente

data class DetalleRecetaAcciones(val onReintentar: () -> Unit = {})

@Composable
fun DetalleRecetaRoute(
    recetaId: Int,
    onVolver: () -> Unit,
    onIrALogin: () -> Unit,
    onIrABienvenidaHogar: () -> Unit,
    onSnackbar: (Int) -> Unit,
    viewModel: DetalleRecetaViewModel = hiltViewModel()
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.eventos.collect { evento ->
            when (evento) {
                is DetalleRecetaEvento.MostrarSnackbar -> onSnackbar(evento.mensaje)
                DetalleRecetaEvento.IrALogin -> onIrALogin()
                DetalleRecetaEvento.IrABienvenidaHogar -> onIrABienvenidaHogar()
                DetalleRecetaEvento.Volver -> onVolver()
            }
        }
    }

    LaunchedEffect(recetaId) {
        viewModel.alEntrar(recetaId)
    }

    DetalleRecetaScreen(
        estado = estado,
        acciones = DetalleRecetaAcciones(
            onReintentar = viewModel::reintentar
        )
    )
}

@Composable
fun DetalleRecetaScreen(
    estado: DetalleRecetaUiState,
    acciones: DetalleRecetaAcciones,
    modifier: Modifier = Modifier
) {
    val mostrarErrorCompleto = estado.errorCarga != null && estado.receta == null
    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        when {
            estado.cargando -> LoadingSkeleton(modifier = Modifier.padding(16.dp))

            mostrarErrorCompleto -> Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                ErrorState(
                    mensaje = estado.errorCarga.aTexto(),
                    onReintentar = acciones.onReintentar
                )
            }

            estado.receta != null -> ContenidoDetalleReceta(receta = estado.receta)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ContenidoDetalleReceta(receta: RecetaDetalle) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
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
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = receta.titulo,
                style = MaterialTheme.typography.headlineSmall
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                receta.minutos?.let { minutos ->
                    InfoTag(
                        texto = pluralStringResource(
                            R.plurals.receta_minutos,
                            minutos,
                            minutos
                        )
                    )
                }
                receta.porciones?.let { porciones ->
                    InfoTag(
                        texto = pluralStringResource(
                            R.plurals.receta_porciones,
                            porciones,
                            porciones
                        )
                    )
                }
                InfoTag(texto = stringResource(R.string.receta_en_ingles))
            }
            val ingredientes = receta.ingredientes
                .map(::textoIngrediente)
                .filter { it.isNotBlank() }
            if (ingredientes.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.receta_ingredientes),
                    style = MaterialTheme.typography.titleMedium
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    ingredientes.forEach { ingrediente ->
                        Text(
                            text = ingrediente,
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }
            }
            if (receta.pasos.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.receta_pasos),
                    style = MaterialTheme.typography.titleMedium
                )
                receta.pasos.forEachIndexed { index, paso ->
                    val numero = if (paso.numero > 0) paso.numero else index + 1
                    Text(
                        text = stringResource(R.string.receta_paso, numero, paso.texto),
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }
        }
    }
}

private fun recetaPreview() = RecetaDetalle(
    id = 716429,
    titulo = "Pasta with Garlic, Scallions, Cauliflower & Breadcrumbs",
    imagen = null,
    minutos = 25,
    porciones = 4,
    ingredientes = listOf(
        Ingrediente(
            nombre = "pasta",
            cantidad = 200.0,
            unidad = "g",
            original = "200 g de pasta"
        ),
        Ingrediente(
            nombre = "garlic",
            cantidad = 2.0,
            unidad = "cloves",
            original = ""
        )
    ),
    pasos = listOf(
        PasoReceta(numero = 1, texto = "Cook the pasta."),
        PasoReceta(numero = 2, texto = "Serve.")
    )
)

@Composable
private fun PreviewDetalleReceta(darkTheme: Boolean) {
    FoodHelpTheme(darkTheme = darkTheme) {
        DetalleRecetaScreen(
            estado = DetalleRecetaUiState(cargando = false, receta = recetaPreview()),
            acciones = DetalleRecetaAcciones()
        )
    }
}

@Preview(name = "Claro", showBackground = true)
@Composable
private fun DetalleRecetaClaroPreview() = PreviewDetalleReceta(darkTheme = false)

@Preview(name = "Oscuro", showBackground = true)
@Composable
private fun DetalleRecetaOscuroPreview() = PreviewDetalleReceta(darkTheme = true)
