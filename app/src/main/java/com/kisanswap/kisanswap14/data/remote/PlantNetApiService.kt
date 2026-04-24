package com.kisanswap.kisanswap14.data.remote

import okhttp3.MultipartBody
import okhttp3.ResponseBody
import retrofit2.http.*

interface PlantNetApiService {
    @Multipart
    @POST("identify/all")
    suspend fun identifyPlant(
        @Query("api-key") apiKey: String,
        @Part images: List<MultipartBody.Part>,
        @Query("include-related-images") includeRelatedImages: Boolean = false,
        @Query("no-reject") noReject: Boolean = true,
        @Query("lang") lang: String = "en"
    ): ResponseBody
}
