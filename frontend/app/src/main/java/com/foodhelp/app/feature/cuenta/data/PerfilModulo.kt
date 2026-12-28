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
object PerfilModulo {
    @Provides
    @Singleton
    fun providePerfilApi(retrofit: Retrofit): PerfilApi = retrofit.create(PerfilApi::class.java)

    @Provides
    @Singleton
    fun providePerfilRepositorio(api: PerfilApi, errorParser: ApiErrorParser): PerfilRepositorio =
        PerfilRepositorioImpl(api, errorParser)
}
