package com.kisanswap.kisanswap14.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "transactions")
data class Transaction(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val type: String, // "EARN" or "SPEND"
    val amount: Int,
    val description: String,
    val timestamp: Long = System.currentTimeMillis()
)
