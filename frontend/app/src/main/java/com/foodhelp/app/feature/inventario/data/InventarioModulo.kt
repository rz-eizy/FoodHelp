package com.foodhelp.app.feature.inventario.data

import com.foodhelp.app.core.network.ApiErrorParser
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import retrofit2.Retrofit

@Module
@InstallIn(SingletonComponent::class)
object InventarioModulo {
    @Provides
    @Singleton
    fun provideInventarioApi(retrofit: Retrofit): InventarioApi =
        retrofit.create(InventarioApi::class.java)

    @Provides
    @Singleton
    fun provideInventarioRepositorio(
        api: InventarioApi,
        errorParser: ApiErrorParser
    ): InventarioRepositorio = InventarioRepositorioImpl(api, errorParser)
}
