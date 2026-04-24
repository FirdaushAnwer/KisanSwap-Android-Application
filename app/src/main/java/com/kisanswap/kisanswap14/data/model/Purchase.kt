package com.kisanswap.kisanswap14.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "purchases")
data class Purchase(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val title: String,
    val category: String,
    val cost: Int,
    val timestamp: Long = System.currentTimeMillis()
)
