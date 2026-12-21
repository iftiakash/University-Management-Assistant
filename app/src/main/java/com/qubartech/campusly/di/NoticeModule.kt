package com.qubartech.campusly.di

import com.qubartech.campusly.feature.notices.data.NoticeRepositoryImpl

import com.qubartech.campusly.feature.notices.data.DiuNoticeApi
import com.qubartech.campusly.feature.notices.data.NoticeApi
import com.qubartech.campusly.feature.notices.domain.NoticeRepository
import com.qubartech.campusly.feature.notices.data.DiuNoticeRepositoryImpl
import com.qubartech.campusly.feature.notices.domain.DiuNoticeRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Named
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NoticeModule {

    /** Public DIU notice listing API (paginated) */
    private const val DIU_PUBLIC_BASE_URL = "https://api.diu.ac/public-diu-website/"

    /**
     * Cloud Function for vector-search over stored notice embeddings.
     * Format: https://REGION-PROJECT.cloudfunctions.net/searchNotice
     * Replace with your actual deployed URL.
     */
    private const val NOTICE_SEARCH_BASE_URL =
        "https://us-central1-my-project-1588445621041.cloudfunctions.net/"

    @Provides
    @Singleton
    fun provideJson(): Json = Json { ignoreUnknownKeys = true; coerceInputValues = true }

    @Provides
    @Singleton
    @Named("noticeHttpClient")
    fun provideNoticeOkHttpClient(): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()

    @Provides
    @Singleton
    @Named("diu")
    fun provideDiuRetrofit(json: Json, @Named("noticeHttpClient") client: OkHttpClient): Retrofit =
        Retrofit.Builder()
            .baseUrl(DIU_PUBLIC_BASE_URL)
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()

    @Provides
    @Singleton
    fun provideDiuNoticeApi(@Named("diu") retrofit: Retrofit): DiuNoticeApi =
        retrofit.create(DiuNoticeApi::class.java)

    @Provides
    @Singleton
    @Named("noticeSearch")
    fun provideNoticeSearchRetrofit(json: Json, @Named("noticeHttpClient") client: OkHttpClient): Retrofit =
        Retrofit.Builder()
            .baseUrl(NOTICE_SEARCH_BASE_URL)
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()

    @Provides
    @Singleton
    fun provideNoticeApi(@Named("noticeSearch") retrofit: Retrofit): NoticeApi =
        retrofit.create(NoticeApi::class.java)

    @Provides
    @Singleton
    fun provideNoticeRepository(impl: NoticeRepositoryImpl): NoticeRepository = impl

    @Provides
    @Singleton
    fun provideDiuNoticeRepository(impl: DiuNoticeRepositoryImpl): DiuNoticeRepository = impl
}
