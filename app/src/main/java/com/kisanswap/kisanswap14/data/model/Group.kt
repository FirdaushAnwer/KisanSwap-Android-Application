package com.kisanswap.kisanswap14.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_groups")
data class UserGroup(
    @PrimaryKey
    val villageName: String,
    val joinTimestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "group_messages")
data class GroupMessage(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val villageName: String,
    val sender: String,
    val message: String,
    val time: String,
    val isMe: Boolean = false,
    val imageUrl: String? = null,
    val timestamp: Long = System.currentTimeMillis()
)
