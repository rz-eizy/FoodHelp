package com.foodhelp.app.feature.alertas.data

import com.foodhelp.app.core.network.ApiErrorParser
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import retrofit2.Retrofit

@Module
@InstallIn(SingletonComponent::class)
object AlertasModulo {
    @Provides
    @Singleton
    fun provideAlertasApi(retrofit: Retrofit): AlertasApi = retrofit.create(AlertasApi::class.java)

    @Provides
    @Singleton
    fun provideAlertasRepositorio(
        api: AlertasApi,
        errorParser: ApiErrorParser
    ): AlertasRepositorio = AlertasRepositorioImpl(api, errorParser)
}
