package com.momai.di

import android.content.Context
import com.momai.BuildConfig
import com.momai.services.ApiService
import com.momai.services.TokenManager
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Hilt module for providing app-level dependencies
 */
@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    /**
     * Provide TokenManager singleton
     */
    @Provides
    @Singleton
    fun provideTokenManager(
        @ApplicationContext context: Context
    ): TokenManager {
        return TokenManager(context)
    }

    /**
     * Provide ApiService singleton
     */
    @Provides
    @Singleton
    fun provideApiService(
        tokenManager: TokenManager
    ): ApiService {
        return ApiService.create(
            baseUrl = BuildConfig.API_BASE_URL,
            tokenManager = tokenManager
        )
    }
}
