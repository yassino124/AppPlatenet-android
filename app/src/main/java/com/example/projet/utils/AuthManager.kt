// AuthManager.kt
package com.example.projet.utils

import android.content.Context
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.navigation.NavController
import com.example.projet.data.remote.RetrofitInstance

object AuthManager {
    private val _isLoggedIn = mutableStateOf(false)
    val isLoggedIn: State<Boolean> = _isLoggedIn

    private val _currentToken = mutableStateOf<String?>(null)
    val currentToken: State<String?> = _currentToken

    // 🔥 NOM DES SHARED PREFERENCES
    private const val PREFS_NAME = "auth_prefs"
    private const val TOKEN_KEY = "auth_token"
    private const val USER_ID_KEY = "user_id"
    private const val USER_EMAIL_KEY = "user_email"

    // 🔥 CONTEXTE POUR SHARED PREFERENCES (fallback)
    private var appContext: Context? = null

    fun initialize(context: Context) {
        appContext = context.applicationContext
        println("✅ AUTH MANAGER: Initialized with context")
        checkAuthStatus()
    }

    init {
        println("🔧 AUTH MANAGER: Instance créée (en attente d'initialisation)")
    }

    // 🔥 OBTENIR LES SHARED PREFERENCES AVEC FALLBACK
    private fun getSharedPreferences(): android.content.SharedPreferences {
        val context = appContext ?: throw IllegalStateException("AuthManager not initialized. Call AuthManager.initialize(context) first.")

        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    // 🔥 LOGIN CORRIGÉ
    fun login(token: String, userId: String? = null, userEmail: String? = null) {
        try {
            // 1. Sauvegarder dans SharedPreferences
            getSharedPreferences().edit().apply {
                putString(TOKEN_KEY, token)
                if (!userId.isNullOrBlank()) {
                    putString(USER_ID_KEY, userId)
                }
                if (!userEmail.isNullOrBlank()) {
                    putString(USER_EMAIL_KEY, userEmail)
                }
                apply()
            }

            // 2. Mettre à jour RetrofitInstance
            RetrofitInstance.setToken(token)

            // 3. Mettre à jour l'état local
            _currentToken.value = token
            _isLoggedIn.value = true

            println("✅ AUTH MANAGER: User logged in - Token PERSISTÉ")
            println("🔐 AUTH MANAGER: Token: ${token.take(10)}..., User: $userEmail")
        } catch (e: Exception) {
            println("❌ AUTH MANAGER: Error saving token: ${e.message}")
        }
    }

    // 🔥 LOGOUT CORRIGÉ
    fun logout() {
        try {
            // 1. Supprimer de SharedPreferences
            getSharedPreferences().edit().apply {
                remove(TOKEN_KEY)
                remove(USER_ID_KEY)
                remove(USER_EMAIL_KEY)
                apply()
            }

            // 2. Mettre à jour RetrofitInstance
            RetrofitInstance.setToken(null)

            // 3. Mettre à jour l'état local
            _currentToken.value = null
            _isLoggedIn.value = false

            println("✅ AUTH MANAGER: User logged out - All data cleared")
        } catch (e: Exception) {
            println("❌ AUTH MANAGER: Error during logout: ${e.message}")
        }
    }

    // 🔥 CHECK AUTH STATUS CORRIGÉ
    fun checkAuthStatus() {
        try {
            val savedToken = getSharedPreferences().getString(TOKEN_KEY, null)

            if (!savedToken.isNullOrBlank()) {
                // Token trouvé dans SharedPreferences - utilisateur connecté
                RetrofitInstance.setToken(savedToken)
                _currentToken.value = savedToken
                _isLoggedIn.value = true
                println("🔐 AUTH MANAGER: Token loaded from SharedPreferences - LoggedIn: TRUE")
                println("👤 AUTH MANAGER: User: ${getUserEmail()}")
            } else {
                // Aucun token trouvé - utilisateur déconnecté
                RetrofitInstance.setToken(null)
                _currentToken.value = null
                _isLoggedIn.value = false
                println("🔐 AUTH MANAGER: No token found - LoggedIn: FALSE")
            }
        } catch (e: Exception) {
            println("❌ AUTH MANAGER: Error checking auth status: ${e.message}")
            _isLoggedIn.value = false
            _currentToken.value = null
        }
    }

    // 🔥 MÉTHODES UTILES
    fun getUserId(): String? {
        return try {
            getSharedPreferences().getString(USER_ID_KEY, null)
        } catch (e: Exception) {
            null
        }
    }

    fun getUserEmail(): String? {
        return try {
            getSharedPreferences().getString(USER_EMAIL_KEY, null)
        } catch (e: Exception) {
            null
        }
    }

    fun requireAuth(
        navController: NavController,
        onSuccess: () -> Unit = {},
        onFailure: () -> Unit = {}
    ) {
        checkAuthStatus()
        if (_isLoggedIn.value) {
            println("✅ AUTH MANAGER: User authenticated - proceeding")
            onSuccess()
        } else {
            println("❌ AUTH MANAGER: Auth required - redirecting to login")
            onFailure()
            navController.navigate("login") {
                popUpTo(navController.graph.startDestinationId) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    fun getTokenWithValidation(): String? {
        checkAuthStatus()
        return if (_isLoggedIn.value) _currentToken.value else null
    }

    // 🔥 FORCER LA VÉRIFICATION
    fun forceCheck() {
        try {
            checkAuthStatus()
            println("🔄 AUTH MANAGER: Force check - LoggedIn: $_isLoggedIn, Token: ${_currentToken.value?.take(10)}..., User: ${getUserEmail()}")
        } catch (e: Exception) {
            println("❌ AUTH MANAGER: Error in forceCheck: ${e.message}")
        }
    }
    fun isLoggedIn(): Boolean {
        return _isLoggedIn.value
    }
    // 🔥 MÉTHODE DEBUG
    fun debugAuthStatus() {
        try {
            val token = getSharedPreferences().getString(TOKEN_KEY, null)
            val userId = getSharedPreferences().getString(USER_ID_KEY, null)
            val userEmail = getSharedPreferences().getString(USER_EMAIL_KEY, null)

            println("🐛 DEBUG AUTH MANAGER:")
            println("🐛 Token in SharedPreferences: ${token?.take(10)}...")
            println("🐛 User ID: $userId")
            println("🐛 User Email: $userEmail")
            println("🐛 IsLoggedIn state: $_isLoggedIn")
            println("🐛 CurrentToken state: ${_currentToken.value?.take(10)}...")
        } catch (e: Exception) {
            println("❌ AUTH MANAGER: Error in debug: ${e.message}")
        }
    }
}