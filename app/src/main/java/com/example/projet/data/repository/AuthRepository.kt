package com.example.projet.data.repository

import android.content.Context
import android.util.Log
import com.example.projet.data.local.AppDatabase
import com.example.projet.data.local.Session
import com.example.projet.data.local.UserProfile
import com.example.projet.data.model.*
import com.example.projet.data.remote.ApiService
import com.example.projet.data.remote.RetrofitInstance
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import com.example.projet.utils.AuthManager


class AuthRepository(private val context: Context) {

    private val apiService: ApiService = RetrofitInstance.api
    private val database: AppDatabase = AppDatabase.getInstance(context)
    private val sessionDao = database.sessionDao()
    private val userProfileDao = database.userProfileDao()

    companion object {
        private const val TAG = "AuthRepository"
    }

    // 🔥 LOGIN avec persistance - COMPLET
    suspend fun login(email: String, password: String): Result<LoginData> {
        return try {
            Log.d(TAG, "🔄 Tentative de login pour: $email")

            val request = LoginRequest(
                email = email.trim().lowercase(),
                password = password
            )

            Log.d(TAG, "📤 Envoi requête login...")
            val response = apiService.login(request)

            if (response.isSuccessful) {
                val loginResponse = response.body()
                if (loginResponse != null && loginResponse.data != null) {
                    Log.d(TAG, "✅ Login réussi, sauvegarde session...")
                    saveSession(loginResponse.data)
                    saveUserProfile(loginResponse.data.user)

                    // 🔥 VÉRIFICATION: Confirmer que la session est bien sauvegardée
                    val savedSession = getCurrentSession()
                    if (savedSession != null) {
                        Log.d(TAG, "✅ Session confirmée sauvegardée: ${savedSession.email}")
                    } else {
                        Log.e(TAG, "❌ ERREUR: Session non sauvegardée!")
                    }

                    Log.d(TAG, "✅ Session sauvegardée pour: ${loginResponse.data.user.email}")
                    Result.success(loginResponse.data)
                } else {
                    Log.e(TAG, "❌ Réponse invalide du serveur")
                    Result.failure(Exception("Invalid server response"))
                }
            } else {
                val errorCode = response.code()
                val errorBody = response.errorBody()?.string() ?: "Unknown error"
                Log.e(TAG, "❌ Erreur login - Code: $errorCode, Body: $errorBody")

                when (errorCode) {
                    401 -> Result.failure(Exception("Incorrect email or password"))
                    404 -> Result.failure(Exception("User not found"))
                    400 -> Result.failure(Exception("Invalid data: $errorBody"))
                    else -> Result.failure(Exception("Server error: $errorBody"))
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "💥 Exception login: ${e.message}", e)
            Result.failure(Exception("Network error: ${e.message}"))
        }
    }

    // 🔥 REGISTER VERSION MULTIPART - COMPLET
    suspend fun register(
        username: String,
        email: String,
        password: String,
        fullName: String,
        role: String,
        preferredCategories: List<String> = emptyList()
    ): Result<LoginData> {
        return try {
            Log.d(TAG, "🔄 Tentative d'inscription pour: $email, username: $username")

            val textPlain = "text/plain".toMediaType()

            // Préparer les RequestBody
            val usernamePart = username.trim().toRequestBody(textPlain)
            val emailPart = email.trim().lowercase().toRequestBody(textPlain)
            val passwordPart = password.toRequestBody(textPlain)
            val fullNamePart = fullName.trim().toRequestBody(textPlain)
            val rolePart = role.toRequestBody(textPlain)

            // ✅ Gérer les catégories préférées
            val categoriesPart = if (preferredCategories.isNotEmpty()) {
                val categoriesString = preferredCategories.joinToString(",")
                Log.d(TAG, "📦 Catégories envoyées: $categoriesString")
                categoriesString.toRequestBody(textPlain)
            } else {
                Log.d(TAG, "📦 Aucune catégorie sélectionnée")
                null
            }

            Log.d(TAG, "📤 Envoi requête register...")
            val response = apiService.register(
                username = usernamePart,
                email = emailPart,
                password = passwordPart,
                fullName = fullNamePart,
                role = rolePart,
                profile_picture = null,
                preferred_categories = categoriesPart
            )

            if (response.isSuccessful) {
                val loginResponse = response.body()
                if (loginResponse != null && loginResponse.data != null) {
                    Log.d(TAG, "✅ Inscription réussie, sauvegarde session...")
                    saveSession(loginResponse.data)
                    saveUserProfile(loginResponse.data.user)
                    Result.success(loginResponse.data)
                } else {
                    Log.e(TAG, "❌ Réponse invalide après inscription")
                    Result.failure(Exception("Invalid server response after registration"))
                }
            } else {
                val errorCode = response.code()
                val errorBody = response.errorBody()?.string() ?: "Unknown error"
                Log.e(TAG, "❌ Erreur inscription - Code: $errorCode, Body: $errorBody")

                when (errorCode) {
                    409 -> Result.failure(Exception("Email or username already used"))
                    400 -> {
                        val errorMessage = when {
                            errorBody.contains("username", ignoreCase = true) -> "Username already taken"
                            errorBody.contains("email", ignoreCase = true) -> "Email already used"
                            else -> "Invalid data: $errorBody"
                        }
                        Result.failure(Exception(errorMessage))
                    }
                    else -> Result.failure(Exception("Registration error: $errorBody"))
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "💥 Exception inscription: ${e.message}", e)
            Result.failure(Exception("Network error: ${e.message}"))
        }
    }

    // 🔥 GOOGLE AUTH - COMPLET
// file: app/src/main/java/com/example/projet/data/repository/AuthRepository.kt
// (Garder tout votre code existant et vérifier cette méthode)

    // 🔥 GOOGLE AUTH - VÉRIFIER QUE CETTE MÉTHODE EXISTE
    suspend fun googleAuth(googleToken: String): Result<LoginData> {
        return try {
            Log.d(TAG, "🔄 Tentative Google Auth avec token...")

            val request = GoogleAuthRequest(googleToken = googleToken)
            val response = apiService.googleAuth(request)

            if (response.isSuccessful) {
                val loginResponse = response.body()
                if (loginResponse != null && loginResponse.data != null) {
                    Log.d(TAG, "✅ Google Auth réussi")
                    saveSession(loginResponse.data)
                    saveUserProfile(loginResponse.data.user)
                    Result.success(loginResponse.data)
                } else {
                    Log.e(TAG, "❌ Réponse Google Auth invalide")
                    Result.failure(Exception("Invalid Google Auth response"))
                }
            } else {
                val errorCode = response.code()
                val errorBody = response.errorBody()?.string() ?: "Unknown error"
                Log.e(TAG, "❌ Erreur Google Auth - Code: $errorCode, Body: $errorBody")
                Result.failure(Exception("Google Auth error: $errorBody"))
            }
        } catch (e: Exception) {
            Log.e(TAG, "💥 Exception Google Auth: ${e.message}", e)
            Result.failure(Exception("Google Auth network error: ${e.message}"))
        }
    }

    // 🔥 TEST CONNEXION SERVEUR
    suspend fun testConnection(): Result<Boolean> {
        return try {
            Log.d(TAG, "🔍 Test connexion serveur...")
            val response = apiService.getAvatars()
            if (response.isSuccessful) {
                Log.d(TAG, "✅ Serveur accessible")
                Result.success(true)
            } else {
                Log.e(TAG, "❌ Serveur erreur: ${response.code()}")
                Result.failure(Exception("Server error: ${response.code()}"))
            }
        } catch (e: Exception) {
            Log.e(TAG, "💥 Impossible de joindre le serveur: ${e.message}")
            Result.failure(Exception("Cannot reach server: ${e.message}"))
        }
    }

    // 🔥 SAUVEGARDER LA SESSION
    private suspend fun saveSession(loginData: LoginData) {
        try {
            val session = Session(
                email = loginData.user.email,
                token = loginData.access_token
            )

            // Nettoyer ancienne session
            sessionDao.clearSession()
            // Insérer nouvelle session
            sessionDao.insertSession(session)
            // Mettre en cache pour Retrofit
            RetrofitInstance.setToken(loginData.access_token)

            // 🔥🔴🔴🔴 AJOUT CRITIQUE: Synchroniser avec AuthManager
            com.example.projet.utils.AuthManager.login(
                token = loginData.access_token,
                userId = loginData.user.user_id,
                userEmail = loginData.user.email
            )

            Log.d(TAG, "💾 Session sauvegardée dans Room + AuthManager: ${loginData.user.email}")

            // Vérification debug
            com.example.projet.utils.AuthManager.debugAuthStatus()
        } catch (e: Exception) {
            Log.e(TAG, "💥 Erreur sauvegarde session: ${e.message}")
        }
    }


    // 🔥 SAUVEGARDER LE PROFIL UTILISATEUR
    private suspend fun saveUserProfile(userData: UserData) {
        try {
            val userProfile = UserProfile(
                user_id = userData.user_id,
                username = userData.username,
                email = userData.email,
                full_name = userData.full_name,
                profile_picture = userData.profile_picture,
                role = userData.role,
                account_status = userData.account_status,
                bio = null
            )

            userProfileDao.insertOrUpdateProfile(userProfile)
            Log.d(TAG, "💾 Profil sauvegardé: ${userData.email}")
        } catch (e: Exception) {
            Log.e(TAG, "💥 Erreur sauvegarde profil: ${e.message}")
        }
    }

    // 🔥 VERIFIER SI L'UTILISATEUR EST CONNECTÉ
    suspend fun isUserLoggedIn(): Boolean {
        return try {
            val session = getCurrentSession()
            val isLoggedIn = session != null
            Log.d(TAG, "🔍 Statut connexion: $isLoggedIn")
            isLoggedIn
        } catch (e: Exception) {
            Log.e(TAG, "💥 Erreur vérification statut: ${e.message}")
            false
        }
    }

    // 🔥 OBTENIR LA SESSION ACTUELLE
    suspend fun getCurrentSession(): Session? {
        return try {
            sessionDao.getSession()
        } catch (e: Exception) {
            Log.e(TAG, "💥 Erreur récupération session: ${e.message}")
            null
        }
    }

    // 🔥 OBTENIR LE PROFIL ACTUEL
    suspend fun getCurrentProfile(): UserProfile? {
        return try {
            userProfileDao.getCurrentProfile()
        } catch (e: Exception) {
            Log.e(TAG, "💥 Erreur récupération profil: ${e.message}")
            null
        }
    }

    // 🔥 DECONNEXION
// Dans AuthRepository.kt
// Dans AuthRepository.kt - CORRIGER la méthode logout
    suspend fun logout(): Result<Boolean> {
        return try {
            Log.d(TAG, "🚀 Début du processus de déconnexion...")

            // 1. Nettoyer Room Database
            sessionDao.clearSession()
            userProfileDao.clearProfile()
            Log.d(TAG, "✅ Base de données Room nettoyée")

            // 2. Nettoyer Retrofit cache
            RetrofitInstance.setToken(null)
            Log.d(TAG, "✅ Cache Retrofit nettoyé")

            // 3. Nettoyer AuthManager
            AuthManager.logout()
            Log.d(TAG, "✅ AuthManager nettoyé")

            // 4. Nettoyer SharedPreferences
            val sharedPref = context.getSharedPreferences("user_prefs", Context.MODE_PRIVATE)
            sharedPref.edit().clear().apply()
            Log.d(TAG, "✅ SharedPreferences nettoyés")

            // 5. Vérification finale
            val sessionCheck = sessionDao.getSession()
            val profileCheck = userProfileDao.getCurrentProfile()
            val authCheck = AuthManager.isLoggedIn()

            // ✅ CORRECTION : La syntaxe est déjà correcte ici
            // AuthManager.isLoggedIn() est une fonction, pas un State
            if (sessionCheck == null && profileCheck == null && authCheck == false) {
                Log.d(TAG, "🎉 Déconnexion COMPLÈTEMENT RÉUSSIE")
                Result.success(true)
            } else {
                Log.e(TAG, "⚠️ Déconnexion partielle - certaines données persistent")
                Result.success(false)
            }

        } catch (e: Exception) {
            Log.e(TAG, "💥 ERREUR CRITIQUE lors de la déconnexion: ${e.message}", e)
            Result.failure(e)
        }
    }

    // 🔥 OBTENIR LE TOKEN
    suspend fun getToken(): String? {
        return try {
            getCurrentSession()?.token
        } catch (e: Exception) {
            Log.e(TAG, "💥 Erreur récupération token: ${e.message}")
            null
        }
    }
}