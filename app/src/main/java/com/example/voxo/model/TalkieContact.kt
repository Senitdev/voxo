package com.example.voxo.model

import kotlinx.serialization.Serializable

@Serializable
data class TalkieContact(
    val name: String,
    val phone:String,
  val lastActive: String,
    val status: ContactStatus,
    val isSpeakingRightNow: Boolean = false // Si le contact est en train de parler dans votre haut-parleur
)