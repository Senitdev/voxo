package com.example.voxo.repository

import com.example.voxo.model.ContactStatus
import com.example.voxo.model.TalkieContact
import com.example.voxo.response.FriendProfile
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.android.Android
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

class ContactRepository {
    private val BASE_URL = "http://192.168.81.162:8080/api"
    private val client = HttpClient(Android) {
        install(ContentNegotiation) {
            json(Json {
                ignoreUnknownKeys = true // Évite de crasher s'il y a des champs bonus dans le JSON
            })
        }
    }
//    suspend fun GetListContact(): List<TalkieContact> {
//            return listOf(
//                TalkieContact(
//                    "1",
//                    "Alex",
//                    "En direct",
//                    ContactStatus.AVAILABLE,
//                    isSpeakingRightNow = true
//                ),
//                TalkieContact("2", "Sarah", "Il y a 5 min", ContactStatus.AVAILABLE),
//                TalkieContact("3", "Thomas", "Ne pas déranger", ContactStatus.BUSY),
//                TalkieContact("4", "Léa", "Hors ligne", ContactStatus.OFFLINE),
//                TalkieContact("5", "Julien", "Il y a 1h", ContactStatus.AVAILABLE),
//                TalkieContact("6", "Pape", "Il y a 1h", ContactStatus.AVAILABLE)
//            )
//    }
    suspend fun syncContacts(phoneNumbers: List<String>): List<TalkieContact> {
        return try {
            // Envoi de la liste en POST à votre serveur Gin
            val response = client.post("$BASE_URL/contacts/sync") {
                contentType(ContentType.Application.Json)
                setBody(phoneNumbers) // Ktor sérialise automatiquement le List
            }
            if (response.status.value == 200) {
                response.body<List<TalkieContact>>() // Ktor désérialise le JSON en liste d'objets
            }
            else{
                // Optionnel : Tu peux lever une exception personnalisée pour la catch dans le ViewModel
                throw Exception("Erreur serveur : ${response.status.value}")
            }
        } catch (e: Exception) {
            throw e
        }
    }
}

