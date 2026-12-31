package com.foodhelp.app.feature.hogar.data

import com.foodhelp.app.core.network.ApiErrorParser
import com.foodhelp.app.feature.alertas.data.AlertasRepositorio
import com.foodhelp.app.feature.inventario.data.InventarioRepositorio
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

    @Provides
    @Singleton
    fun provideLimpiadorDatosHogar(
        inventarioRepositorio: InventarioRepositorio,
        alertasRepositorio: AlertasRepositorio
    ): LimpiadorDatosHogar = LimpiadorDatosHogarImpl(inventarioRepositorio, alertasRepositorio)
}
