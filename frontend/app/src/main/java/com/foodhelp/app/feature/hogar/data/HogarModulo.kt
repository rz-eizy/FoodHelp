package com.foodhelp.app.feature.hogar.data

import com.foodhelp.app.core.network.ApiErrorParser
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import retrofit2.Retrofit

@Module
@InstallIn(SingletonComponent::class)
object HogarModulo {
    @Provides
    @Singleton
    fun provideHogarApi(retrofit: Retrofit): HogarApi = retrofit.create(HogarApi::class.java)

    @Provides
    @Singleton
    fun provideHogarRepositorio(api: HogarApi, errorParser: ApiErrorParser): HogarRepositorio =
        HogarRepositorioImpl(api, errorParser)
}
