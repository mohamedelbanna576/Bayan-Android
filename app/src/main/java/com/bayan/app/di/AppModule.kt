package com.bayan.app.di

import android.content.Context
import androidx.room.Room
import com.bayan.app.data.api.PrayerApiService
import com.bayan.app.data.api.QuranApiService
import com.bayan.app.data.api.RadioApiService
import com.bayan.app.data.db.BayanDatabase
import com.bayan.app.data.db.QuranDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides @Singleton
    fun provideOkHttpClient(): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .addInterceptor(HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC })
        .build()

    @Provides @Singleton
    fun provideQuranRetrofit(client: OkHttpClient): Retrofit = Retrofit.Builder()
        .baseUrl("https://api.alquran.cloud/v1/")
        .client(client)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    @Provides @Singleton
    fun provideQuranApi(retrofit: Retrofit): QuranApiService =
        retrofit.create(QuranApiService::class.java)

    @Provides @Singleton
    fun providePrayerApi(client: OkHttpClient): PrayerApiService = Retrofit.Builder()
        .baseUrl("https://api.aladhan.com/v1/")
        .client(client)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(PrayerApiService::class.java)

    @Provides @Singleton
    fun provideRadioApi(client: OkHttpClient): RadioApiService = Retrofit.Builder()
        .baseUrl("https://mp3quran.net/api/v3/")
        .client(client)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(RadioApiService::class.java)

    @Provides @Singleton
    fun provideDatabase(@ApplicationContext ctx: Context): BayanDatabase =
        Room.databaseBuilder(ctx, BayanDatabase::class.java, "bayan_db")
            .build()

    @Provides @Singleton
    fun provideQuranDao(db: BayanDatabase): QuranDao = db.quranDao()
}
