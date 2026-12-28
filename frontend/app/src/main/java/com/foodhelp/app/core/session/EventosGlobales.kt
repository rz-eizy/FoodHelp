package com.foodhelp.app.core.session

import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow

@Singleton
class EventosGlobales @Inject constructor() {
    sealed interface Evento {
        data object SesionExpirada : Evento

        data object SinHogar : Evento
    }

    private val _eventos = Channel<Evento>(Channel.BUFFERED)
    val eventos: Flow<Evento> = _eventos.receiveAsFlow()

    fun sesionExpirada() {
        _eventos.trySend(Evento.SesionExpirada)
    }

    fun sinHogar() {
        _eventos.trySend(Evento.SinHogar)
    }
}
