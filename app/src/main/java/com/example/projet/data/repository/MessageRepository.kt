// app/src/main/java/com/example/projet/data/repository/MessageRepository.kt
package com.example.projet.data.repository

import android.content.Context
import android.util.Log
import com.example.projet.data.model.*
import com.example.projet.data.remote.ApiService
import com.example.projet.data.remote.RetrofitInstance

class MessageRepository(private val context: Context) {

    private val apiService: ApiService = RetrofitInstance.api
    private val tag = "MessageRepository"

    // Obtenir les messages
    suspend fun getMessages(page: Int = 1, limit: Int = 20): Result<MessagesData> {
        return try {
            Log.d(tag, "📨 Récupération des messages (page: $page, limit: $limit)")

            val response = apiService.getMessages(page, limit)

            if (response.isSuccessful) {
                val messagesResponse = response.body()
                if (messagesResponse != null && messagesResponse.statusCode == 200) {
                    val messagesData = messagesResponse.data
                    if (messagesData != null) {
                        Log.d(tag, "✅ ${messagesData.messages.size} messages récupérés")
                        Result.success(messagesData)
                    } else {
                        Result.failure(Exception("Données de messages manquantes"))
                    }
                } else {
                    Result.failure(Exception(messagesResponse?.message ?: "Erreur récupération messages"))
                }
            } else {
                Result.failure(Exception("Erreur serveur: ${response.code()}"))
            }
        } catch (e: Exception) {
            Log.e(tag, "💥 Exception récupération messages: ${e.message}")
            Result.failure(e)
        }
    }

    // Obtenir le nombre de messages non lus
    suspend fun getUnreadCount(): Result<Int> {
        return try {
            Log.d(tag, "🔔 Récupération du nombre de messages non lus")

            val response = apiService.getUnreadCount()

            if (response.isSuccessful) {
                val unreadResponse = response.body()
                if (unreadResponse != null && unreadResponse.statusCode == 200) {
                    val unreadCount = unreadResponse.data.unreadCount
                    Log.d(tag, "✅ $unreadCount messages non lus")
                    Result.success(unreadCount)
                } else {
                    Result.failure(Exception(unreadResponse?.message ?: "Erreur récupération compteur"))
                }
            } else {
                Result.failure(Exception("Erreur serveur: ${response.code()}"))
            }
        } catch (e: Exception) {
            Log.e(tag, "💥 Exception récupération compteur: ${e.message}")
            Result.failure(e)
        }
    }

    // Marquer un message comme lu
    suspend fun markAsRead(messageId: String): Result<Boolean> {
        return try {
            Log.d(tag, "📖 Marquage message comme lu: $messageId")

            val response = apiService.markAsRead(messageId)

            if (response.isSuccessful) {
                Log.d(tag, "✅ Message marqué comme lu")
                Result.success(true)
            } else {
                Result.failure(Exception("Erreur marquage message"))
            }
        } catch (e: Exception) {
            Log.e(tag, "💥 Exception marquage message: ${e.message}")
            Result.failure(e)
        }
    }

    // Marquer tous les messages comme lus
    suspend fun markAllAsRead(): Result<Boolean> {
        return try {
            Log.d(tag, "📖 Marquage de tous les messages comme lus")

            val response = apiService.markAllAsRead()

            if (response.isSuccessful) {
                Log.d(tag, "✅ Tous les messages marqués comme lus")
                Result.success(true)
            } else {
                Result.failure(Exception("Erreur marquage messages"))
            }
        } catch (e: Exception) {
            Log.e(tag, "💥 Exception marquage messages: ${e.message}")
            Result.failure(e)
        }
    }

    // Supprimer un message
    suspend fun deleteMessage(messageId: String): Result<Boolean> {
        return try {
            Log.d(tag, "🗑️ Suppression message: $messageId")

            val response = apiService.deleteMessage(messageId)

            if (response.isSuccessful) {
                Log.d(tag, "✅ Message supprimé")
                Result.success(true)
            } else {
                Result.failure(Exception("Erreur suppression message"))
            }
        } catch (e: Exception) {
            Log.e(tag, "💥 Exception suppression message: ${e.message}")
            Result.failure(e)
        }
    }
}