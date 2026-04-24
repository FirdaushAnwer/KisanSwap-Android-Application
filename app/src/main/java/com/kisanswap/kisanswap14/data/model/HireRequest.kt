package com.kisanswap.kisanswap14.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Entity(tableName = "hire_requests")
@Serializable
data class HireRequest(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val senderName: String,
    val workTitle: String,
    val credits: Int,
    val status: String = "PENDING", // PENDING, ACCEPTED, REJECTED
    val timestamp: Long = System.currentTimeMillis()
)
