package com.example.projet.data.remote

import android.content.Context
import android.content.Intent
import android.util.Log
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInAccount
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.tasks.Task
//import kotlinx.coroutines.tasks.await

class GoogleSignInService(private val context: Context) {

    private val googleSignInClient: GoogleSignInClient by lazy {
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken("392208742095-d3ndk33to900aovhiop0bn5u0h2cgfk2.apps.googleusercontent.com")
            .requestEmail()
            .requestProfile()
            .build()

        GoogleSignIn.getClient(context, gso)
    }

    fun getSignInIntent(): Intent {
        return googleSignInClient.signInIntent
    }

    suspend fun handleSignInResult(data: Intent?): GoogleSignInResult {
        return try {
            if (data == null) {
                Log.e("GoogleSignIn", "❌ Sign-In data is null")
                return GoogleSignInResult.Error("Sign-In failed: No data received")
            }

            val task: Task<GoogleSignInAccount> = GoogleSignIn.getSignedInAccountFromIntent(data)
            val account = try {
                task.getResult(ApiException::class.java)
            } catch (e: ApiException) {
                Log.e("GoogleSignIn", "❌ Google Sign-In API Exception: ${e.statusCode}", e)
                return GoogleSignInResult.Error("Google Sign-In failed: ${getErrorMessage(e.statusCode)}")
            }

            // Vérifier que le compte et l'ID token sont valides
            if (account.idToken.isNullOrEmpty()) {
                Log.e("GoogleSignIn", "❌ ID Token is null or empty")
                return GoogleSignInResult.Error("Google Sign-In failed: No ID token received")
            }

            Log.d("GoogleSignIn", "✅ Google Sign-In successful: ${account.email}")
            Log.d("GoogleSignIn", "📧 Email: ${account.email}")
            Log.d("GoogleSignIn", "👤 Name: ${account.displayName}")
            Log.d("GoogleSignIn", "🆔 ID Token: ${account.idToken?.take(20)}...")

            GoogleSignInResult.Success(
                idToken = account.idToken!!,
                email = account.email ?: "",
                name = account.displayName ?: "",
                photoUrl = account.photoUrl?.toString()
            )
        } catch (e: Exception) {
            Log.e("GoogleSignIn", "❌ Google Sign-In exception: ${e.message}", e)
            GoogleSignInResult.Error("Google Sign-In failed: ${e.message ?: "Unknown error"}")
        }
    }

    /**
     * Traduit les codes d'erreur Google Sign-In en messages compréhensibles
     */
    private fun getErrorMessage(statusCode: Int): String {
        return when (statusCode) {
            GoogleSignInStatusCodes.SIGN_IN_CANCELLED -> "Sign-in cancelled"
            GoogleSignInStatusCodes.SIGN_IN_FAILED -> "Sign-in failed"
            GoogleSignInStatusCodes.SIGN_IN_CURRENTLY_IN_PROGRESS -> "Sign-in in progress"
            GoogleSignInStatusCodes.SIGN_IN_NETWORK_ERROR -> "Network error"
            GoogleSignInStatusCodes.SIGN_IN_REQUIRED -> "Sign-in required"
            else -> "Error code: $statusCode"
        }
    }

    fun signOut() {
        googleSignInClient.signOut().addOnCompleteListener {
            Log.d("GoogleSignIn", "✅ Google Sign-Out completed")
        }.addOnFailureListener { e ->
            Log.e("GoogleSignIn", "❌ Google Sign-Out failed: ${e.message}")
        }
    }

    fun revokeAccess() {
        googleSignInClient.revokeAccess().addOnCompleteListener {
            Log.d("GoogleSignIn", "✅ Google access revoked")
        }.addOnFailureListener { e ->
            Log.e("GoogleSignIn", "❌ Google revoke access failed: ${e.message}")
        }
    }

    fun getLastSignedInAccount(): GoogleSignInAccount? {
        return GoogleSignIn.getLastSignedInAccount(context)
    }

    /**
     * Vérifie si l'utilisateur est déjà connecté avec Google
     */
    fun isUserSignedIn(): Boolean {
        return getLastSignedInAccount() != null
    }
}

sealed class GoogleSignInResult {
    data class Success(
        val idToken: String,
        val email: String,
        val name: String,
        val photoUrl: String? = null
    ) : GoogleSignInResult()

    data class Error(val message: String) : GoogleSignInResult()
}

/**
 * Codes d'erreur pour Google Sign-In
 */
object GoogleSignInStatusCodes {
    const val SIGN_IN_CANCELLED = 12501
    const val SIGN_IN_FAILED = 12502
    const val SIGN_IN_CURRENTLY_IN_PROGRESS = 12502
    const val SIGN_IN_NETWORK_ERROR = 12500
    const val SIGN_IN_REQUIRED = 4
    const val API_UNAVAILABLE = 16
    const val DEVELOPER_ERROR = 10
}