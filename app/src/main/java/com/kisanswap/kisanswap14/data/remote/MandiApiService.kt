package com.kisanswap.kisanswap14.data.remote

import com.kisanswap.kisanswap14.data.model.MandiResponse
import retrofit2.http.GET
import retrofit2.http.Headers
import retrofit2.http.Query

interface MandiApiService {
    @Headers(
        "User-Agent: Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/91.0.4472.124 Safari/537.36",
        "Accept: application/json"
    )
    @GET("resource/35985678-0d79-46b4-9ed6-6f13308a1d24")
    suspend fun getMandiPrices(
        @Query("api-key") apiKey: String,
        @Query("format") format: String = "json",
        @Query("limit") limit: Int = 50,
        @Query("filters[state]") state: String? = null,
        @Query("filters[district]") district: String? = null
    ): MandiResponse
}
