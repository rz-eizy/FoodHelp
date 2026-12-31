package com.foodhelp.app.feature.alertas.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.foodhelp.app.feature.alertas.data.AlertasRepositorio
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class ContadorAlertasViewModel @Inject constructor(private val repositorio: AlertasRepositorio) :
    ViewModel() {
    val noLeidas: StateFlow<Int> = repositorio.noLeidas

    private var actualizando = false

    fun actualizar() {
        if (actualizando) return
        actualizando = true
        viewModelScope.launch {
            try {
                repositorio.actualizarContador()
            } finally {
                actualizando = false
            }
        }
    }
}
