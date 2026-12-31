package com.foodhelp.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.foodhelp.app.core.session.EventosGlobales
import com.foodhelp.app.core.session.SessionManager
import com.foodhelp.app.core.ui.theme.FoodHelpTheme
import com.foodhelp.app.feature.hogar.data.LimpiadorDatosHogar
import com.foodhelp.app.navigation.FoodHelpApp
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject
    lateinit var eventosGlobales: EventosGlobales

    @Inject
    lateinit var sessionManager: SessionManager

    @Inject
    lateinit var limpiadorDatosHogar: LimpiadorDatosHogar

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FoodHelpTheme {
                FoodHelpApp(
                    eventosGlobales = eventosGlobales,
                    sessionManager = sessionManager,
                    limpiadorDatosHogar = limpiadorDatosHogar
                )
            }
        }
    }
}
