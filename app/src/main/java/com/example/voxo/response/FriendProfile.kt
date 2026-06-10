package com.example.voxo.response

import kotlinx.serialization.Serializable

@Serializable
// Modèle de données pour correspondre à la réponse du serveur
data class FriendProfile(
    val name: String,
    val phone: String
)