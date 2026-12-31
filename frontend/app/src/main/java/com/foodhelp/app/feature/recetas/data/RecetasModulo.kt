package com.foodhelp.app.feature.recetas.data

import com.foodhelp.app.core.network.ApiErrorParser
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import retrofit2.Retrofit

@Module
@InstallIn(SingletonComponent::class)
object RecetasModulo {
    @Provides
    @Singleton
    fun provideRecetasApi(retrofit: Retrofit): RecetasApi = retrofit.create(RecetasApi::class.java)

    @Provides
    @Singleton
    fun provideRecetasRepositorio(
        api: RecetasApi,
        errorParser: ApiErrorParser
    ): RecetasRepositorio = RecetasRepositorioImpl(api, errorParser)
}
