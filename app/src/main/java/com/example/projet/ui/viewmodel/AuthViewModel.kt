package com.example.projet.ui.viewmodels

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.projet.data.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AuthViewModel(private val context: Context) : ViewModel() {

    private val authRepository = AuthRepository(context)

    companion object {
        private const val TAG = "AuthViewModel"
    }

    // États d'authentification
    private val _isLoggedIn = MutableStateFlow(false)
    val isLoggedIn: StateFlow<Boolean> = _isLoggedIn.asStateFlow()

    // États de chargement
    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()

    // États d'erreur
    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    // État connexion serveur
    private val _connectionStatus = MutableStateFlow<String?>(null)
    val connectionStatus: StateFlow<String?> = _connectionStatus.asStateFlow()

    // État succès opération
    private val _successMessage = MutableStateFlow<String?>(null)
    val successMessage: StateFlow<String?> = _successMessage.asStateFlow()

    init {
        Log.d(TAG, "🚀 Initialisation AuthViewModel")
        viewModelScope.launch {
            checkLoginStatus()
            testServerConnection()
        }
        // Charger l'email sauvegardé (pas besoin de coroutine)
        loadSavedEmail()
    }

    // ✅ CORRECTION : Retirer suspend
    private fun loadSavedEmail() {
        val sharedPref = context.getSharedPreferences("user_prefs", Context.MODE_PRIVATE)
        val savedEmail = sharedPref.getString("saved_email", null)
        val rememberMe = sharedPref.getBoolean("remember_me", false)

        if (rememberMe && !savedEmail.isNullOrBlank()) {
            Log.d(TAG, "📧 Email sauvegardé chargé: $savedEmail")
        }
    }

    // 🔥 TESTER LA CONNEXION SERVEUR
    private suspend fun testServerConnection() {
        Log.d(TAG, "🔍 Test connexion serveur...")
        val result = authRepository.testConnection()
        if (result.isSuccess) {
            _connectionStatus.value = "✅ Connecté au serveur"
            Log.d(TAG, "✅ Serveur accessible")
        } else {
            val errorMsg = result.exceptionOrNull()?.message ?: "Erreur inconnue"
            _connectionStatus.value = "❌ Serveur inaccessible: $errorMsg"
            Log.e(TAG, "❌ Serveur inaccessible: $errorMsg")
        }
    }

    // 🔥 LOGIN - COMPLET AVEC REMEMBER ME
    fun login(email: String, password: String, rememberMe: Boolean = true, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _loading.value = true
            _errorMessage.value = null
            _successMessage.value = null

            Log.d(TAG, "🔄 Début processus login pour: $email, rememberMe: $rememberMe")

            // Validation basique
            if (email.isBlank() || password.isBlank()) {
                _errorMessage.value = "Please enter email and password"
                _loading.value = false
                return@launch
            }

            if (!isValidEmail(email)) {
                _errorMessage.value = "Invalid email format"
                _loading.value = false
                return@launch
            }

            Log.d(TAG, "📤 Appel repository login...")
            val result = authRepository.login(email, password)

            if (result.isSuccess) {
                Log.d(TAG, "✅ Login réussi dans ViewModel")

                // 🔥🔴🔴🔴 AJOUT: Forcer la vérification d'AuthManager
                com.example.projet.utils.AuthManager.forceCheck()

                // Sauvegarder les infos si rememberMe est activé
                if (rememberMe) {
                    saveLoginInfo(email)
                } else {
                    clearSavedLoginInfo()
                }

                _isLoggedIn.value = true
                _successMessage.value = "Login successful!"
                Log.d(TAG, "🎯 États mis à jour, appel de onSuccess")
                onSuccess()
            } else {
                val errorMsg = result.exceptionOrNull()?.message ?: "Login error"
                Log.e(TAG, "❌ Erreur login: $errorMsg")
                _errorMessage.value = errorMsg
            }

            _loading.value = false
        }
    }

    // 🔥 REGISTER - COMPLET AVEC MAPPING DES CATÉGORIES
    fun register(
        username: String,
        email: String,
        password: String,
        confirmPassword: String,
        preferredCategories: List<String>,
        isChef: Boolean,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _loading.value = true
            _errorMessage.value = null
            _successMessage.value = null

            Log.d(TAG, "🔄 Début processus inscription...")
            Log.d(TAG, "📝 Données: username=$username, email=$email, chef=$isChef")

            // Validation complète
            val validationError = validateRegistrationData(
                username, email, password, confirmPassword
            )

            if (validationError != null) {
                _errorMessage.value = validationError
                _loading.value = false
                return@launch
            }

            val role = if (isChef) "chef" else "user"

            // 🔥 CORRECTION : Mapper les catégories UI vers API
            val mappedCategories = preferredCategories.map { cuisine ->
                when (cuisine.lowercase()) {
                    "italian" -> "italian"
                    "french" -> "french"
                    "asian" -> "asian"
                    "desserts" -> "desserts"
                    "mexican" -> "mexican"
                    "indian" -> "indian"
                    else -> cuisine.lowercase()
                }
            }

            Log.d(TAG, "🎭 Rôle sélectionné: $role")
            Log.d(TAG, "📦 Catégories sélectionnées: $preferredCategories")
            Log.d(TAG, "🗺️ Catégories mappées: $mappedCategories")

            Log.d(TAG, "📤 Appel repository register...")
            val result = authRepository.register(
                username = username,
                email = email,
                password = password,
                fullName = username,
                role = role,
                preferredCategories = mappedCategories
            )

            if (result.isSuccess) {
                Log.d(TAG, "✅ Inscription réussie dans ViewModel")
                _successMessage.value = "Registration successful! You can now login."
                onSuccess()
            } else {
                val errorMsg = result.exceptionOrNull()?.message ?: "Registration error"
                Log.e(TAG, "❌ Erreur inscription: $errorMsg")
                _errorMessage.value = errorMsg
            }

            _loading.value = false
        }
    }

    // 🔥 VALIDATION DONNEES INSCRIPTION
    private fun validateRegistrationData(
        username: String,
        email: String,
        password: String,
        confirmPassword: String
    ): String? {
        return when {
            username.isBlank() -> "Username is required"
            username.length < 3 -> "Username must be at least 3 characters"
            username.length > 20 -> "Username must not exceed 20 characters"
            !username.matches(Regex("^[a-zA-Z0-9_]+$")) -> "Username can only contain letters, numbers and underscores"
            email.isBlank() -> "Email is required"
            !isValidEmail(email) -> "Invalid email format"
            password.isBlank() -> "Password is required"
            password.length < 6 -> "Password must be at least 6 characters"
            !password.matches(Regex("^(?=.*[A-Za-z])(?=.*\\d).+$")) -> "Password must contain at least one letter and one number"
            confirmPassword.isBlank() -> "Password confirmation is required"
            password != confirmPassword -> "Passwords do not match"
            else -> null
        }
    }

    // 🔥 VALIDATION EMAIL
    private fun isValidEmail(email: String): Boolean {
        val emailRegex = "^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"
        return email.matches(emailRegex.toRegex())
    }

    // 🔥 GOOGLE AUTH
// file: app/src/main/java/com/example/projet/ui/viewmodels/AuthViewModel.kt
// (Garder tout votre code existant et ajouter cette méthode)

    // 🔥 AJOUTER CETTE MÉTHODE DANS VOTRE AuthViewModel EXISTANT
    fun googleAuth(googleToken: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _loading.value = true
            _errorMessage.value = null

            Log.d(TAG, "🔄 Début Google Auth avec token...")
            val result = authRepository.googleAuth(googleToken)

            if (result.isSuccess) {
                Log.d(TAG, "✅ Google Auth réussi dans ViewModel")
                _isLoggedIn.value = true
                _successMessage.value = "Google Sign-In successful!"
                onSuccess()
            } else {
                val errorMsg = result.exceptionOrNull()?.message ?: "Google Auth error"
                Log.e(TAG, "❌ Erreur Google Auth: $errorMsg")
                _errorMessage.value = errorMsg
            }

            _loading.value = false
        }
    }

    // 🔥 VERIFIER STATUT CONNEXION
    suspend fun checkLoginStatus() {
        Log.d(TAG, "🔍 Vérification statut connexion...")
        _isLoggedIn.value = authRepository.isUserLoggedIn()
        Log.d(TAG, "📊 Statut connexion: ${_isLoggedIn.value}")
    }

    // 🔥 DECONNEXION
// Dans AuthViewModel.kt - CORRIGER la méthode logout
    fun logout() {
        viewModelScope.launch {
            Log.d(TAG, "🚪 Déconnexion...")
            try {
                authRepository.logout()
                _isLoggedIn.value = false
                _successMessage.value = "Logout successful"
                Log.d(TAG, "✅ Déconnexion effectuée dans ViewModel")
            } catch (e: Exception) {
                Log.e(TAG, "❌ Erreur lors de la déconnexion: ${e.message}")
                _errorMessage.value = "Logout error: ${e.message}"
            }
        }
    }

    // 🔥 SAUVEGARDER INFOS CONNEXION
    private fun saveLoginInfo(email: String) {
        val sharedPref = context.getSharedPreferences("user_prefs", Context.MODE_PRIVATE)
        with(sharedPref.edit()) {
            putString("saved_email", email)
            putBoolean("remember_me", true)
            apply()
        }
        Log.d(TAG, "💾 Infos de connexion sauvegardées pour: $email")
    }

    // 🔥 EFFACER INFOS SAUVEGARDEES
    private fun clearSavedLoginInfo() {
        val sharedPref = context.getSharedPreferences("user_prefs", Context.MODE_PRIVATE)
        with(sharedPref.edit()) {
            remove("saved_email")
            putBoolean("remember_me", false)
            apply()
        }
        Log.d(TAG, "🗑️ Infos de connexion effacées")
    }

    // 🔥 OBTENIR EMAIL SAUVEGARDE
    fun getSavedEmail(): String? {
        val sharedPref = context.getSharedPreferences("user_prefs", Context.MODE_PRIVATE)
        val rememberMe = sharedPref.getBoolean("remember_me", false)
        val savedEmail = sharedPref.getString("saved_email", null)

        return if (rememberMe && !savedEmail.isNullOrBlank()) {
            savedEmail
        } else {
            null
        }
    }

    // 🔥 EFFACER MESSAGES
    fun clearError() {
        _errorMessage.value = null
    }

    fun clearSuccess() {
        _successMessage.value = null
    }

    fun clearAllMessages() {
        _errorMessage.value = null
        _successMessage.value = null
    }

    // 🔥 VERIFIER CONNEXION SERVEUR (public)
    fun checkServerConnection() {
        viewModelScope.launch {
            testServerConnection()
        }
    }

    // 🔥 DEFINIR MESSAGE ERREUR
    fun setErrorMessage(message: String) {
        _errorMessage.value = message
    }
}