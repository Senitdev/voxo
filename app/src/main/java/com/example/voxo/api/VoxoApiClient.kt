package com.example.voxo.api

import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.example.voxo.response.FriendProfile
import com.example.voxo.session.UserManagement
import io.ktor.client.*
import io.ktor.client.call.body
import io.ktor.client.engine.android.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

// Les modèles de données correspondants au format JSON de ton serveur Go
@Serializable
data class UserRequest(val phone: String, val name: String)

@Serializable
data class UserResponse(val id: Long, val phone: String, val name: String)

class VoxoApiClient(private  val userManagement: UserManagement) {
    // Remplace par l'URL de ton serveur (ou ton URL Ngrok/Render en production)
    private val BASE_URL = "http://192.168.81.162:8080/api" // 10.0.2.2 correspond à localhost pour l'émulateur Android

    private val client = HttpClient(Android) {
        install(ContentNegotiation) {
            json(Json {
                ignoreUnknownKeys = true // Évite de crasher s'il y a des champs bonus dans le JSON
            })
        }
    }

   // private fun json(json: Any) {}
    // 1. Envoyer l'inscription au serveur Gin
    suspend fun registerUser(phone: String, name: String): Boolean {
        return try {
            val response = client.post("$BASE_URL/register") {
                contentType(ContentType.Application.Json)
                setBody(UserRequest(phone, name))
            }
            userManagement.saveNom(name)
            userManagement.savePhone(phone)
            response.status == HttpStatusCode.Created

        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    // 2. Chercher un ami par son numéro
    suspend fun searchFriend(phone: String): UserResponse? {
        return try {
            val response = client.get("$BASE_URL/search") {
                parameter("phone", phone)
            }
            if (response.status == HttpStatusCode.OK) {
                response.body()

            } else {
                null
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
    // Dans votre VoxoApiClient :
    suspend fun syncContacts(phoneNumbers: List<String>): List<FriendProfile> {
        return try {
            // Envoi de la liste en POST à votre serveur Gin
            val response = client.post("$BASE_URL/contacts/sync") {
                contentType(ContentType.Application.Json)
                setBody(phoneNumbers) // Ktor sérialise automatiquement le List
            }
            if (response.status.value == 200) {
                response.body<List<FriendProfile>>() // Ktor désérialise le JSON en liste d'objets
            }
            else emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }
}