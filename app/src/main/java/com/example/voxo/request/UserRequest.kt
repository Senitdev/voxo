package com.example.voxo.request

import kotlinx.serialization.Serializable

@Serializable
data class UserRequest(
    val phone: String,
    val name: String
)