package com.foodhelp.app.core.ui.error

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource

sealed interface MensajeError {
    data class Recurso(@StringRes val id: Int) : MensajeError

    data class Texto(val texto: String) : MensajeError
}

@Composable
fun MensajeError.aTexto(): String = when (this) {
    is MensajeError.Recurso -> stringResource(id)
    is MensajeError.Texto -> texto
}
