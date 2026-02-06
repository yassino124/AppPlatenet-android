package com.example.projet.utils

import android.content.Context
import android.util.Log
import com.google.gson.Gson
import com.google.gson.JsonObject

/**
 * Helper pour gérer l'authentification Google
 * 
 * NOTE: Pour utiliser cette fonctionnalité, vous devez :
 * 1. Ajouter la dépendance Google Sign-In dans build.gradle.kts:
 *    implementation("com.google.android.gms:play-services-auth:20.7.0")
 * 
 * 2. Configurer Google Sign-In dans votre projet Google Cloud Console
 * 
 * 3. Obtenir le token ID depuis GoogleSignInAccount.getIdToken()
 */
object GoogleAuthHelper {
    
    private val gson = Gson()
    
    /**
     * Obtient le token Google depuis Google Sign-In
     * 
     * TODO: Implémenter avec Google Sign-In SDK
     * Exemple:
     * val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
     *     .requestIdToken("YOUR_WEB_CLIENT_ID")
     *     .requestEmail()
     *     .build()
     * val googleSignInClient = GoogleSignIn.getClient(context, gso)
     * val account = GoogleSignIn.getLastSignedInAccount(context)
     * return account?.idToken
     */
    suspend fun getGoogleToken(context: Context): String? {
        return try {
            val webClientId = context.resources.getString(com.example.projet.R.string.google_web_client_id)
            val gso = com.google.android.gms.auth.api.signin.GoogleSignInOptions.Builder(com.google.android.gms.auth.api.signin.GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(webClientId)
                .requestEmail()
                .build()
            val account = com.google.android.gms.auth.api.signin.GoogleSignIn.getLastSignedInAccount(context)
            val token = account?.idToken
            if (token == null) Log.w("GoogleAuthHelper", "No last signed-in Google account; idToken is null")
            token
        } catch (e: Exception) {
            Log.e("GoogleAuthHelper", "Error getting Google token: ${e.message}")
            null
        }
    }
    
    /**
     * Extrait l'email depuis un token Google JWT (pour test/démo)
     */
    fun extractEmailFromToken(token: String): String? {
        return try {
            val parts = token.split(".")
            if (parts.size < 2) return null
            
            val base64Url = parts[1]
            val base64 = base64Url.replace("-", "+").replace("_", "/")
            val decodedBytes = android.util.Base64.decode(base64, android.util.Base64.URL_SAFE)
            val json = String(decodedBytes)
            val jsonObject = gson.fromJson(json, JsonObject::class.java)
            jsonObject.get("email")?.asString
        } catch (e: Exception) {
            Log.e("GoogleAuthHelper", "Error extracting email from token: ${e.message}")
            null
        }
    }
    
    /**
     * Extrait le nom complet depuis un token Google JWT (pour test/démo)
     */
    fun extractNameFromToken(token: String): String? {
        return try {
            val parts = token.split(".")
            if (parts.size < 2) return null
            
            val base64Url = parts[1]
            val base64 = base64Url.replace("-", "+").replace("_", "/")
            val decodedBytes = android.util.Base64.decode(base64, android.util.Base64.URL_SAFE)
            val json = String(decodedBytes)
            val jsonObject = gson.fromJson(json, JsonObject::class.java)
            jsonObject.get("name")?.asString
        } catch (e: Exception) {
            Log.e("GoogleAuthHelper", "Error extracting name from token: ${e.message}")
            null
        }
    }
}

