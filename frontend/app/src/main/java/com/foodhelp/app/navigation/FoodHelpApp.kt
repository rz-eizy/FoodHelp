package com.foodhelp.app.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.foodhelp.app.R
import com.foodhelp.app.core.session.EventosGlobales
import com.foodhelp.app.core.session.SessionManager
import com.foodhelp.app.core.ui.component.DestinoPrincipal
import com.foodhelp.app.core.ui.component.FoodBottomBar
import com.foodhelp.app.core.ui.component.FoodTopBar
import com.foodhelp.app.feature.alertas.presentation.AlertasRoute
import com.foodhelp.app.feature.alertas.presentation.ContadorAlertasViewModel
import com.foodhelp.app.feature.apertura.presentation.AperturaRoute
import com.foodhelp.app.feature.auth.presentation.LoginRoute
import com.foodhelp.app.feature.auth.presentation.RegistroRoute
import com.foodhelp.app.feature.cuenta.presentation.CuentaRoute
import com.foodhelp.app.feature.hogar.data.LimpiadorDatosHogar
import com.foodhelp.app.feature.hogar.presentation.BienvenidaHogarScreen
import com.foodhelp.app.feature.hogar.presentation.CodigoCreadoRoute
import com.foodhelp.app.feature.hogar.presentation.CrearHogarRoute
import com.foodhelp.app.feature.hogar.presentation.MiHogarRoute
import com.foodhelp.app.feature.hogar.presentation.UnirseHogarRoute
import com.foodhelp.app.feature.inventario.presentation.DetalleProductoRoute
import com.foodhelp.app.feature.inventario.presentation.EditarProductoRoute
import com.foodhelp.app.feature.inventario.presentation.InventarioRoute
import com.foodhelp.app.feature.recetas.presentation.DetalleRecetaRoute
import com.foodhelp.app.feature.recetas.presentation.RecetasRoute
import kotlinx.coroutines.launch

@Composable
fun FoodHelpApp(
    eventosGlobales: EventosGlobales,
    sessionManager: SessionManager,
    limpiadorDatosHogar: LimpiadorDatosHogar,
    navController: NavHostController = rememberNavController()
) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val destino = backStackEntry?.destination
    val pestana = pestanaDe(destino)
    val esApertura = destino?.hasRoute<Ruta.Apertura>() == true
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val controladorVolver = remember { ControladorVolver() }
    val mensajeSesionExpirada = stringResource(R.string.sesion_expirada)
    val context = LocalContext.current
    val contadorViewModel: ContadorAlertasViewModel = hiltViewModel()
    val alertasNoLeidas by contadorViewModel.noLeidas.collectAsStateWithLifecycle()

    val mostrarSnackbar: (Int) -> Unit = { mensaje ->
        scope.launch { snackbarHostState.showSnackbar(context.getString(mensaje)) }
    }

    fun irALogin(sesionExpirada: Boolean) {
        if (navController.currentDestination?.hasRoute<Ruta.Login>() == true) return
        limpiadorDatosHogar.limpiar()
        navController.navegarLimpiandoPila(Ruta.Login)
        if (sesionExpirada) {
            scope.launch { snackbarHostState.showSnackbar(mensajeSesionExpirada) }
        }
    }

    fun irABienvenidaHogar() {
        limpiadorDatosHogar.limpiar()
        val actual = navController.currentDestination
        if (actual?.hasRoute<Ruta.BienvenidaHogar>() == true) return
        navController.navegarLimpiandoPila(Ruta.BienvenidaHogar)
    }

    LaunchedEffect(destino) {
        if (pestana != null) {
            contadorViewModel.actualizar()
        }
    }

    LaunchedEffect(eventosGlobales) {
        eventosGlobales.eventos.collect { evento ->
            when (evento) {
                EventosGlobales.Evento.SesionExpirada -> {
                    sessionManager.cerrar()
                    irALogin(sesionExpirada = true)
                }

                EventosGlobales.Evento.SinHogar -> irABienvenidaHogar()
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            if (destino != null && !esApertura) {
                if (pestana != null) {
                    FoodTopBar(
                        titulo = tituloDe(destino),
                        onCampanaClick = {
                            navController.navigate(Ruta.Alertas) { launchSingleTop = true }
                        },
                        alertasNoLeidas = alertasNoLeidas,
                        onAvatarClick = {
                            navController.navigate(Ruta.Cuenta) { launchSingleTop = true }
                        }
                    )
                } else {
                    FoodTopBar(
                        titulo = tituloDe(destino),
                        onVolver = {
                            if (controladorVolver.interceptar?.invoke() != true) {
                                navController.popBackStack()
                            }
                        }
                    )
                }
            }
        },
        bottomBar = {
            if (pestana != null) {
                FoodBottomBar(
                    destinoSeleccionado = pestana,
                    onSeleccionar = { navController.navegarAPestana(it) }
                )
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Ruta.Apertura,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable<Ruta.Apertura> {
                AperturaRoute(
                    onIrALogin = { sesionExpirada -> irALogin(sesionExpirada) },
                    onIrABienvenidaHogar = { irABienvenidaHogar() },
                    onIrAInventario = {
                        navController.navegarLimpiandoPila(Ruta.Inventario)
                    }
                )
            }
            composable<Ruta.Login> {
                LoginRoute(
                    onIrARegistro = {
                        navController.navigate(Ruta.Registro) { launchSingleTop = true }
                    },
                    onAutenticado = { navController.navegarLimpiandoPila(Ruta.Apertura) },
                    onSnackbar = mostrarSnackbar
                )
            }
            composable<Ruta.Registro> {
                RegistroRoute(
                    onAutenticado = { navController.navegarLimpiandoPila(Ruta.Apertura) },
                    onSnackbar = mostrarSnackbar
                )
            }
            composable<Ruta.BienvenidaHogar> {
                BienvenidaHogarScreen(
                    onCrear = {
                        navController.navigate(Ruta.CrearHogar) { launchSingleTop = true }
                    },
                    onUnirme = {
                        navController.navigate(Ruta.UnirseHogar) { launchSingleTop = true }
                    },
                    onCuenta = {
                        navController.navigate(Ruta.Cuenta) { launchSingleTop = true }
                    }
                )
            }
            composable<Ruta.CrearHogar> {
                CrearHogarRoute(
                    onIrACodigoCreado = { codigoHogar ->
                        navController.navigate(Ruta.CodigoCreado(codigoHogar)) {
                            launchSingleTop = true
                        }
                    },
                    onIrAInventario = { navController.navegarLimpiandoPila(Ruta.Inventario) },
                    onIrALogin = { navController.navegarLimpiandoPila(Ruta.Login) },
                    onSnackbar = mostrarSnackbar
                )
            }
            composable<Ruta.UnirseHogar> {
                UnirseHogarRoute(
                    onIrAInventario = { navController.navegarLimpiandoPila(Ruta.Inventario) },
                    onIrALogin = { navController.navegarLimpiandoPila(Ruta.Login) },
                    onSnackbar = mostrarSnackbar
                )
            }
            composable<Ruta.CodigoCreado> { backStackEntry ->
                val ruta = backStackEntry.toRoute<Ruta.CodigoCreado>()
                CodigoCreadoRoute(
                    codigoHogar = ruta.codigoHogar,
                    onContinuar = { navController.navegarLimpiandoPila(Ruta.Inventario) }
                )
            }
            composable<Ruta.Inventario> {
                InventarioRoute(
                    onIrADetalle = { articuloId ->
                        navController.navigate(Ruta.DetalleProducto(articuloId)) {
                            launchSingleTop = true
                        }
                    },
                    onIrALogin = { irALogin(sesionExpirada = true) },
                    onIrABienvenidaHogar = { irABienvenidaHogar() },
                    onSnackbar = mostrarSnackbar
                )
            }
            composable<Ruta.DetalleProducto> { backStackEntry ->
                val ruta = backStackEntry.toRoute<Ruta.DetalleProducto>()
                DetalleProductoRoute(
                    articuloId = ruta.articuloId,
                    onIrAEditar = { articuloId ->
                        navController.navigate(Ruta.EditarProducto(articuloId)) {
                            launchSingleTop = true
                        }
                    },
                    onVolverAInventario = { navController.volverAInventario() },
                    onIrALogin = { irALogin(sesionExpirada = true) },
                    onIrABienvenidaHogar = { irABienvenidaHogar() },
                    onSnackbar = mostrarSnackbar
                )
            }
            composable<Ruta.EditarProducto> { backStackEntry ->
                val ruta = backStackEntry.toRoute<Ruta.EditarProducto>()
                CompositionLocalProvider(LocalControladorVolver provides controladorVolver) {
                    EditarProductoRoute(
                        articuloId = ruta.articuloId,
                        onSalir = { navController.popBackStack() },
                        onIrAInventario = { navController.volverAInventario() },
                        onIrALogin = { irALogin(sesionExpirada = true) },
                        onIrABienvenidaHogar = { irABienvenidaHogar() },
                        onSnackbar = mostrarSnackbar
                    )
                }
            }
            composable<Ruta.Alertas> {
                AlertasRoute(
                    onIrADetalle = { articuloId ->
                        navController.navigate(Ruta.DetalleProducto(articuloId)) {
                            launchSingleTop = true
                        }
                    },
                    onIrALogin = { irALogin(sesionExpirada = true) },
                    onIrABienvenidaHogar = { irABienvenidaHogar() },
                    onSnackbar = mostrarSnackbar
                )
            }
            composable<Ruta.MiHogar> {
                MiHogarRoute(
                    onIrALogin = { irALogin(sesionExpirada = true) },
                    onIrABienvenidaHogar = { irABienvenidaHogar() },
                    onSnackbar = mostrarSnackbar
                )
            }
            composable<Ruta.Recetas> {
                RecetasRoute(
                    onIrADetalle = { recetaId ->
                        navController.navigate(Ruta.DetalleReceta(recetaId)) {
                            launchSingleTop = true
                        }
                    },
                    onIrALogin = { irALogin(sesionExpirada = true) },
                    onIrABienvenidaHogar = { irABienvenidaHogar() },
                    onSnackbar = mostrarSnackbar
                )
            }
            composable<Ruta.DetalleReceta> { backStackEntry ->
                val ruta = backStackEntry.toRoute<Ruta.DetalleReceta>()
                DetalleRecetaRoute(
                    recetaId = ruta.recetaId,
                    onVolver = { navController.popBackStack() },
                    onIrALogin = { irALogin(sesionExpirada = true) },
                    onIrABienvenidaHogar = { irABienvenidaHogar() },
                    onSnackbar = mostrarSnackbar
                )
            }
            composable<Ruta.Cuenta> {
                CuentaRoute(
                    onIrALogin = { irALogin(sesionExpirada = false) },
                    onSnackbar = mostrarSnackbar
                )
            }
        }
    }
}

private fun pestanaDe(destino: NavDestination?): DestinoPrincipal? = when {
    destino?.hasRoute<Ruta.Inventario>() == true -> DestinoPrincipal.INVENTARIO
    destino?.hasRoute<Ruta.Recetas>() == true -> DestinoPrincipal.RECETAS
    destino?.hasRoute<Ruta.MiHogar>() == true -> DestinoPrincipal.HOGAR
    else -> null
}

@Composable
private fun tituloDe(destino: NavDestination?): String = when {
    destino?.hasRoute<Ruta.Login>() == true -> stringResource(R.string.pantalla_login)

    destino?.hasRoute<Ruta.Registro>() == true -> stringResource(R.string.pantalla_registro)

    destino?.hasRoute<Ruta.BienvenidaHogar>() == true ->
        stringResource(R.string.pantalla_bienvenida_hogar)

    destino?.hasRoute<Ruta.CrearHogar>() == true -> stringResource(R.string.pantalla_crear_hogar)

    destino?.hasRoute<Ruta.UnirseHogar>() == true -> stringResource(R.string.pantalla_unirse_hogar)

    destino?.hasRoute<Ruta.CodigoCreado>() == true ->
        stringResource(R.string.pantalla_codigo_creado)

    destino?.hasRoute<Ruta.Inventario>() == true -> stringResource(R.string.pestana_inventario)

    destino?.hasRoute<Ruta.DetalleProducto>() == true ->
        stringResource(R.string.pantalla_detalle_producto)

    destino?.hasRoute<Ruta.EditarProducto>() == true ->
        stringResource(R.string.pantalla_editar_producto)

    destino?.hasRoute<Ruta.Alertas>() == true -> stringResource(R.string.pantalla_alertas)

    destino?.hasRoute<Ruta.MiHogar>() == true -> stringResource(R.string.pantalla_mi_hogar)

    destino?.hasRoute<Ruta.Recetas>() == true -> stringResource(R.string.pestana_recetas)

    destino?.hasRoute<Ruta.DetalleReceta>() == true ->
        stringResource(R.string.pantalla_detalle_receta)

    destino?.hasRoute<Ruta.Cuenta>() == true -> stringResource(R.string.pantalla_cuenta)

    else -> stringResource(R.string.app_name)
}

private fun NavHostController.navegarLimpiandoPila(ruta: Ruta) {
    navigate(ruta) {
        popUpTo(graph.id) { inclusive = true }
        launchSingleTop = true
    }
}

private fun NavHostController.volverAInventario() {
    navigate(Ruta.Inventario) {
        popUpTo<Ruta.Inventario> { inclusive = false }
        launchSingleTop = true
    }
}

private fun NavHostController.navegarAPestana(destino: DestinoPrincipal) {
    val ruta = when (destino) {
        DestinoPrincipal.INVENTARIO -> Ruta.Inventario
        DestinoPrincipal.RECETAS -> Ruta.Recetas
        DestinoPrincipal.HOGAR -> Ruta.MiHogar
    }
    navigate(ruta) {
        popUpTo<Ruta.Inventario> { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
