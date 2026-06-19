package com.voicegst.di

import android.content.Context
import androidx.room.Room
import com.voicegst.core.database.VoiceGstDatabase
import com.voicegst.core.network.VoiceGstApi
import com.voicegst.data.repository.*
import com.voicegst.domain.repository.*
import com.voicegst.BuildConfig
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import javax.inject.Singleton

/** Wires the modular graph: DB + network + repositories. */
@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    @Provides @Singleton
    fun db(@ApplicationContext ctx: Context): VoiceGstDatabase =
        Room.databaseBuilder(ctx, VoiceGstDatabase::class.java, "voicegst.db").build()

    @Provides fun productDao(db: VoiceGstDatabase) = db.productDao()
    @Provides fun invoiceDao(db: VoiceGstDatabase) = db.invoiceDao()

    @Provides @Singleton
    fun api(): VoiceGstApi = Retrofit.Builder()
        .baseUrl(BuildConfig.API_BASE)
        .addConverterFactory(MoshiConverterFactory.create())
        .build()
        .create(VoiceGstApi::class.java)

    @Provides @Singleton
    fun inventoryRepo(impl: InventoryRepositoryImpl): InventoryRepository = impl
    @Provides @Singleton
    fun voiceRepo(impl: VoiceRepositoryImpl): VoiceRepository = impl
}
