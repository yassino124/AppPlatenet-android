package com.example.projet.utils

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

object NetworkTest {
    private const val TAG = "NetworkTest"

    /**
     * Teste la connexion au backend
     * @param baseUrl URL de base du backend (ex: "http://10.0.2.2:3000" ou "http://192.168.1.100:3000")
     * @return Pair<Boolean, String> (succès, message)
     */
    suspend fun testConnection(baseUrl: String): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        try {
            val url = URL("$baseUrl/api") // Test avec /api ou juste baseUrl
            val connection = url.openConnection() as HttpURLConnection
            connection.connectTimeout = 5000
            connection.readTimeout = 5000
            connection.requestMethod = "GET"
            
            val responseCode = connection.responseCode
            connection.disconnect()
            
            if (responseCode in 200..499) {
                // 200-299 = OK, 400-499 = erreur mais serveur accessible
                Pair(true, "✅ Connexion réussie! Code: $responseCode")
            } else {
                Pair(false, "❌ Serveur accessible mais code: $responseCode")
            }
        } catch (e: java.net.ConnectException) {
            Log.e(TAG, "Connection failed", e)
            Pair(false, "❌ Impossible de se connecter à $baseUrl\n\n" +
                    "Vérifications:\n" +
                    "1. Le backend est-il démarré?\n" +
                    "2. Le backend écoute-t-il sur 0.0.0.0:3000?\n" +
                    "3. Le firewall bloque-t-il le port 3000?\n" +
                    "4. Essayez avec l'IP locale de votre machine")
        } catch (e: java.net.SocketTimeoutException) {
            Log.e(TAG, "Timeout", e)
            Pair(false, "⏱️ Timeout - Le serveur ne répond pas\n\n" +
                    "Vérifiez que le backend est démarré et accessible")
        } catch (e: Exception) {
            Log.e(TAG, "Error", e)
            Pair(false, "❌ Erreur: ${e.message}\n\n${e.localizedMessage}")
        }
    }
}

