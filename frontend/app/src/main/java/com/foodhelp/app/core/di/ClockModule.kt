package com.foodhelp.app.core.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.time.Clock
import java.time.ZoneId
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object ClockModule {
    const val ID_ZONA_SANTIAGO = "America/Santiago"

    val zonaSantiago: ZoneId = ZoneId.of(ID_ZONA_SANTIAGO)

    @Provides
    @Singleton
    fun provideClock(): Clock = Clock.system(zonaSantiago)
}
