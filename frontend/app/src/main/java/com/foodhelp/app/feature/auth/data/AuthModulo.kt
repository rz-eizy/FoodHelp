package com.foodhelp.app.feature.auth.data

import com.foodhelp.app.core.network.ApiErrorParser
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import retrofit2.Retrofit

@Module
@InstallIn(SingletonComponent::class)
object AuthModulo {
    @Provides
    @Singleton
    fun provideAuthApi(retrofit: Retrofit): AuthApi = retrofit.create(AuthApi::class.java)

    @Provides
    @Singleton
    fun provideAuthRepositorio(api: AuthApi, errorParser: ApiErrorParser): AuthRepositorio =
        AuthRepositorioImpl(api, errorParser)
}
