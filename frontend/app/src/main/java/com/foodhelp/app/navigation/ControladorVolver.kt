package com.foodhelp.app.navigation

import androidx.compose.runtime.staticCompositionLocalOf

class ControladorVolver {
    var interceptar: (() -> Boolean)? = null
}

val LocalControladorVolver = staticCompositionLocalOf<ControladorVolver?> { null }
