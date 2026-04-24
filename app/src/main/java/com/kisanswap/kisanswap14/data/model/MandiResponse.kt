package com.kisanswap.kisanswap14.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.google.gson.annotations.SerializedName

data class MandiResponse(
    @SerializedName("records") val records: List<MandiRecord>
)

@Entity(tableName = "mandi_cache")
data class MandiRecord(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    @SerializedName("state") val state: String,
    @SerializedName("district") val district: String,
    @SerializedName("market") val market: String,
    @SerializedName("commodity") val commodity: String,
    @SerializedName("variety") val variety: String,
    @SerializedName("arrival_date") val arrivalDate: String,
    @SerializedName("min_price") val minPrice: String,
    @SerializedName("max_price") val maxPrice: String,
    @SerializedName("modal_price") val modalPrice: String,
    val trend: String = "STABLE" // UP, DOWN, STABLE
)
