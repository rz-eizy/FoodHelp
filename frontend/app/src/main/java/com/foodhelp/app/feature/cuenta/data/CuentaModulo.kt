package com.foodhelp.app.feature.cuenta.data

import com.foodhelp.app.core.network.ApiErrorParser
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import retrofit2.Retrofit

@Module
@InstallIn(SingletonComponent::class)
object CuentaModulo {
    @Provides
    @Singleton
    fun provideCuentaApi(retrofit: Retrofit): CuentaApi = retrofit.create(CuentaApi::class.java)

    @Provides
    @Singleton
    fun provideCuentaRepositorio(api: CuentaApi, errorParser: ApiErrorParser): CuentaRepositorio =
        CuentaRepositorioImpl(api, errorParser)
}
