package com.kisanswap.kisanswap14.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Entity(tableName = "market_items")
@Serializable
data class MarketItem(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val title: String,
    val description: String,
    val cost: Int,
    val category: String, // MACHINES, CATTLE, FERTILIZER, EXPERTS, FARMERS
    val details: String,
    val location: String,
    val rating: String,
    val experience: String,
    val imageUrl: String? = null // For manual picture updates
)

@Entity(tableName = "available_groups")
@Serializable
data class VillageGroup(
    @PrimaryKey
    val villageName: String,
    val displayName: String,
    val memberCount: Int,
    val imageUrl: String? = null
)
