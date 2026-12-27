package com.foodhelp.app

import android.app.Application
import com.foodhelp.app.core.di.ApplicationScope
import com.foodhelp.app.core.session.SessionManager
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@HiltAndroidApp
class FoodHelpApplication : Application() {
    @Inject
    lateinit var sessionManager: SessionManager

    @Inject
    @ApplicationScope
    lateinit var applicationScope: CoroutineScope

    override fun onCreate() {
        super.onCreate()
        applicationScope.launch {
            sessionManager.restaurar()
        }
    }
}
