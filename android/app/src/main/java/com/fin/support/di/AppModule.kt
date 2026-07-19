package com.fin.support.di

import com.fin.support.BuildConfig
import com.fin.support.data.api.ApiService
import com.fin.support.data.api.buildApiService
import com.fin.support.data.local.TokenManager
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideApiService(tokenManager: TokenManager): ApiService =
        buildApiService(BuildConfig.API_URL, tokenManager)
}
