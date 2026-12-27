package com.foodhelp.app.core.session

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first

private val Context.sesionDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "foodhelp_sesion"
)

class DataStoreAlmacenCifrado(private val context: Context) : AlmacenCifrado {
    override suspend fun leerCifrado(): String? =
        context.sesionDataStore.data.first()[PREFERENCIA_CIFRADA]

    override suspend fun guardarCifrado(valor: String) {
        context.sesionDataStore.edit { preferencias ->
            preferencias[PREFERENCIA_CIFRADA] = valor
        }
    }

    override suspend fun borrarCifrado() {
        context.sesionDataStore.edit { preferencias ->
            preferencias.remove(PREFERENCIA_CIFRADA)
        }
    }

    private companion object {
        val PREFERENCIA_CIFRADA = stringPreferencesKey("token_cifrado")
    }
}
