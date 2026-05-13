package com.bayan.app.data.api

import com.bayan.app.data.model.RadioStationsResponse
import retrofit2.http.GET
import retrofit2.http.Query

interface RadioApiService {
    @GET("radios")
    suspend fun getRadios(@Query("language") language: String = "ar"): RadioStationsResponse
}
