package com.kisanswap.kisanswap14.di

import com.kisanswap.kisanswap14.data.remote.MandiApiService
import com.kisanswap.kisanswap14.data.remote.PlantNetApiService
import com.kisanswap.kisanswap14.data.remote.WeatherApiService
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import javax.inject.Named
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    @Named("weather")
    fun provideWeatherRetrofit(): Retrofit {
        return Retrofit.Builder()
            .baseUrl("https://api.openweathermap.org/data/2.5/")
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    @Provides
    @Singleton
    @Named("plantnet")
    fun providePlantNetRetrofit(): Retrofit {
        return Retrofit.Builder()
            .baseUrl("https://my-api.plantnet.org/v2/")
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    @Provides
    @Singleton
    @Named("mandi")
    fun provideMandiRetrofit(): Retrofit {
        return Retrofit.Builder()
            .baseUrl("https://api.data.gov.in/")
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    @Provides
    @Singleton
    fun provideWeatherApiService(@Named("weather") retrofit: Retrofit): WeatherApiService {
        return retrofit.create(WeatherApiService::class.java)
    }

    @Provides
    @Singleton
    fun providePlantNetApiService(@Named("plantnet") retrofit: Retrofit): PlantNetApiService {
        return retrofit.create(PlantNetApiService::class.java)
    }

    @Provides
    @Singleton
    fun provideMandiApiService(@Named("mandi") retrofit: Retrofit): MandiApiService {
        return retrofit.create(MandiApiService::class.java)
    }
}
