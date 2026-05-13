package com.bayan.app.data.repository

import com.bayan.app.data.api.RadioApiService
import com.bayan.app.data.model.RadioStation
import java.text.Collator
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RadioRepository @Inject constructor(
    private val api: RadioApiService,
) {
    suspend fun getRadios(): List<RadioStation> {
        val collator = Collator.getInstance(Locale("ar"))
        return api.getRadios().radios
            .filter { it.name.isNotBlank() && it.url.isNotBlank() }
            .distinctBy { it.url }
            .sortedWith(compareBy(collator) { it.name })
    }
}
