package com.bayan.app.data.api

import com.bayan.app.data.model.SurahDetailResponse
import com.bayan.app.data.model.EditionListResponse
import com.bayan.app.data.model.SurahListResponse
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface QuranApiService {

    @GET("surah")
    suspend fun getAllSurahs(): SurahListResponse

    @GET("surah/{id}/quran-uthmani")
    suspend fun getSurahArabic(@Path("id") id: Int): SurahDetailResponse

    @GET("surah/{id}/en.sahih")
    suspend fun getSurahEnglish(@Path("id") id: Int): SurahDetailResponse

    @GET("edition")
    suspend fun getEditions(
        @Query("format") format: String? = null,
        @Query("type") type: String? = null,
        @Query("language") language: String = "ar",
    ): EditionListResponse

    @GET("surah/{id}/{edition}")
    suspend fun getSurahByEdition(
        @Path("id") id: Int,
        @Path("edition") edition: String,
    ): SurahDetailResponse
}
