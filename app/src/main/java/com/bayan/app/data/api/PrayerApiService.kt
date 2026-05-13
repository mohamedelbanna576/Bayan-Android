package com.bayan.app.data.api

import com.bayan.app.data.model.PrayerTimingsResponse
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface PrayerApiService {

    @GET("timings/{date}")
    suspend fun getTimings(
        @Path("date")      date: String,
        @Query("latitude") latitude: Double,
        @Query("longitude")longitude: Double,
        @Query("method")   method: Int = 5,
    ): PrayerTimingsResponse
}
