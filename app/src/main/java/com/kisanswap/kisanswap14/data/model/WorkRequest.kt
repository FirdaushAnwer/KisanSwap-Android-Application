package com.kisanswap.kisanswap14.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "work_requests")
data class WorkRequest(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val title: String,
    val description: String,
    val credits: Int,
    val status: String = "PENDING", // PENDING, ACCEPTED, COMPLETED
    val imageUrl: String? = null,
    val timestamp: Long = System.currentTimeMillis()
)
