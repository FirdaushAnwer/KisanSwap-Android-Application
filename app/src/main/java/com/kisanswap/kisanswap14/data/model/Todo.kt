package com.kisanswap.kisanswap14.data.model

import kotlinx.serialization.Serializable

@Serializable
data class Todo(
    val id: Int? = null,
    val name: String,
    val is_completed: Boolean = false
)
