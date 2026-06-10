package com.example.voxo.response

import kotlinx.serialization.Serializable

@Serializable
data class UserResponse(
    val id: Long,
    val phone: String,
    val name: String
)