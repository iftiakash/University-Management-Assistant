package com.qubartech.campusly.di

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.functions.FirebaseFunctions
import com.qubartech.campusly.feature.assistant.domain.AssistantChatRepository
import com.qubartech.campusly.feature.auth.domain.AuthRepository
import com.qubartech.campusly.core.domain.CampusRepository
import com.qubartech.campusly.feature.auth.data.FirebaseAuthRepository
import com.qubartech.campusly.feature.assistant.data.FirestoreOpenAiAssistantRepository
import com.qubartech.campusly.core.data.InMemoryCampusRepository
import com.qubartech.campusly.core.data.InMemoryStructuredCampusDataSource
import com.qubartech.campusly.core.data.InMemoryUnstructuredCampusDataSource
import com.qubartech.campusly.feature.assistant.data.OpenAiQueryDetector
import com.qubartech.campusly.feature.assistant.domain.QueryDetector
import com.qubartech.campusly.core.data.StructuredCampusDataSource
import com.qubartech.campusly.core.data.UnstructuredCampusDataSource
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class CampusModule {
    @Binds
    @Singleton
    abstract fun bindCampusRepository(impl: InMemoryCampusRepository): CampusRepository

    @Binds
    @Singleton
    abstract fun bindStructuredDataSource(impl: InMemoryStructuredCampusDataSource): StructuredCampusDataSource

    @Binds
    @Singleton
    abstract fun bindUnstructuredDataSource(impl: InMemoryUnstructuredCampusDataSource): UnstructuredCampusDataSource

    @Binds
    @Singleton
    abstract fun bindAssistantChatRepository(impl: FirestoreOpenAiAssistantRepository): AssistantChatRepository

    @Binds
    @Singleton
    abstract fun bindQueryDetector(impl: OpenAiQueryDetector): QueryDetector

    @Binds
    @Singleton
    abstract fun bindAuthRepository(impl: FirebaseAuthRepository): AuthRepository

    @Binds
    @Singleton
    abstract fun bindFacultyRepository(impl: com.qubartech.campusly.feature.faculty.data.DiuFacultyRepositoryImpl): com.qubartech.campusly.feature.faculty.domain.FacultyRepository

    companion object {
        @Provides
        @Singleton
        fun provideFirestore(): FirebaseFirestore = FirebaseFirestore.getInstance()

        @Provides
        @Singleton
        fun provideFirebaseAuth(): FirebaseAuth = FirebaseAuth.getInstance()

        @Provides
        @Singleton
        fun provideFirebaseFunctions(): FirebaseFunctions =
            FirebaseFunctions.getInstance("asia-south1")

        @Provides
        @Singleton
        fun provideOkHttpClient(): OkHttpClient = OkHttpClient.Builder().build()
    }
}
