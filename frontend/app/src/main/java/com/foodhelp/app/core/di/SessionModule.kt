package com.foodhelp.app.core.di

import android.content.Context
import com.foodhelp.app.core.session.DataStoreAlmacenCifrado
import com.foodhelp.app.core.session.EventosGlobales
import com.foodhelp.app.core.session.KeystoreTokenCipher
import com.foodhelp.app.core.session.SesionExpiradaHandler
import com.foodhelp.app.core.session.SessionManager
import com.foodhelp.app.core.session.TokenCipher
import com.foodhelp.app.core.session.TokenProvider
import com.foodhelp.app.core.session.TokenStore
import com.foodhelp.app.core.session.TokenStoreCifrado
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope

@Module
@InstallIn(SingletonComponent::class)
object SessionModule {
    @Provides
    @Singleton
    fun provideTokenCipher(): TokenCipher = KeystoreTokenCipher()

    @Provides
    @Singleton
    fun provideTokenStore(@ApplicationContext context: Context, cipher: TokenCipher): TokenStore =
        TokenStoreCifrado(DataStoreAlmacenCifrado(context), cipher)

    @Provides
    @Singleton
    fun provideSessionManager(
        tokenStore: TokenStore,
        @ApplicationScope scope: CoroutineScope
    ): SessionManager = SessionManager(tokenStore, scope)

    @Provides
    @Singleton
    fun provideTokenProvider(sessionManager: SessionManager): TokenProvider = sessionManager

    @Provides
    @Singleton
    fun provideSesionExpiradaHandler(
        sessionManager: SessionManager,
        eventosGlobales: EventosGlobales
    ): SesionExpiradaHandler = SesionExpiradaHandler {
        sessionManager.onSesionExpirada()
        eventosGlobales.sesionExpirada()
    }
}
