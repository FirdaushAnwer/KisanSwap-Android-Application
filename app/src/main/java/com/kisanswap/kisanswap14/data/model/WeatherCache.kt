package com.kisanswap.kisanswap14.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "weather_cache")
data class WeatherCache(
    @PrimaryKey val id: Int = 0,
    val temp: Double,
    val humidity: Int,
    val description: String,
    val cityName: String,
    val timestamp: Long = System.currentTimeMillis()
)
