// file: app/src/main/java/com/example/projet/ui/screens/Login.kt
package com.example.projet.ui.screens

import android.content.Context
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.projet.R
import com.example.projet.data.remote.GoogleSignInService
import com.example.projet.ui.viewmodels.AuthViewModel
import com.example.projet.ui.viewmodels.AuthViewModelFactory
import kotlinx.coroutines.launch

@Composable
fun Login(navController: NavController) {
    val context = LocalContext.current
    val authViewModel: AuthViewModel = viewModel(
        factory = AuthViewModelFactory(context)
    )
    val coroutineScope = rememberCoroutineScope()

    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var rememberMe by remember { mutableStateOf(true) }

    val loading by authViewModel.loading.collectAsState()
    val errorMessage by authViewModel.errorMessage.collectAsState()
    val isLoggedIn by authViewModel.isLoggedIn.collectAsState()

    // 🔥 GOOGLE SIGN-IN
    val googleSignInService = remember { GoogleSignInService(context) }
    var googleLoading by remember { mutableStateOf(false) }

    // Launcher pour Google Sign-In - 🔥 CORRECTION: Déclaré correctement dans le composable
    val googleSignInLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        googleLoading = true
        // Traiter le résultat dans une coroutine
        coroutineScope.launch {
            try {
                val signInResult = googleSignInService.handleSignInResult(result.data)
                when (signInResult) {
                    is com.example.projet.data.remote.GoogleSignInResult.Success -> {
                        Log.d("Login", "✅ Google Sign-In réussi: ${signInResult.email}")
                        // Appeler l'API backend avec le token Google
                        authViewModel.googleAuth(signInResult.idToken) {
                            googleLoading = false
                        }
                    }
                    is com.example.projet.data.remote.GoogleSignInResult.Error -> {
                        Log.e("Login", "❌ Google Sign-In échoué: ${signInResult.message}")
                        authViewModel.setErrorMessage("Google Sign-In failed: ${signInResult.message}")
                        googleLoading = false
                    }
                }
            } catch (e: Exception) {
                Log.e("Login", "💥 Erreur Google Sign-In: ${e.message}")
                authViewModel.setErrorMessage("Google Sign-In error: ${e.message}")
                googleLoading = false
            }
        }
    }
    LaunchedEffect(Unit) {
        println("🔍 LOGIN: Vérification statut auth...")
        com.example.projet.utils.AuthManager.forceCheck()

        // Si déjà connecté, rediriger IMMÉDIATEMENT
        if (com.example.projet.utils.AuthManager.isLoggedIn.value) {
            println("✅ LOGIN: Utilisateur déjà connecté - redirection auto vers home")
            navController.navigate("home") {
                popUpTo("login") { inclusive = true }
            }
        }

        // Charger l'email sauvegardé
        val savedEmail = authViewModel.getSavedEmail()
        if (!savedEmail.isNullOrBlank()) {
            email = savedEmail
        }
    }
    // Charger l'email sauvegardé au démarrage
    LaunchedEffect(Unit) {
        val savedEmail = authViewModel.getSavedEmail()
        if (!savedEmail.isNullOrBlank()) {
            email = savedEmail
        }
    }

    // Observer le statut de connexion pour la navigation
    LaunchedEffect(isLoggedIn) {
        if (isLoggedIn) {
            Log.d("Login", "✅ Navigation vers home déclenchée")
            navController.navigate("home") {
                popUpTo("login") { inclusive = true }
            }
        }
    }

    // 🔥 INTERFACE COMPOSABLE
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF00C6FF),
                        Color(0xFFEE7752),
                        Color(0xFFDD2476)
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(60.dp))

            // Titre principal
            Text(
                text = "Welcome Back 👋",
                color = Color.White,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Text(
                text = "Sign in to continue your culinary journey",
                color = Color.White.copy(alpha = 0.9f),
                fontSize = 16.sp,
                modifier = Modifier.padding(top = 4.dp, bottom = 32.dp),
                textAlign = TextAlign.Center
            )

            // Champ Email
            TransparentTextField(
                value = email,
                onValueChange = { email = it },
                label = "Email",
                icon = Icons.Default.Email,
                keyboardType = KeyboardType.Email
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Champ Mot de passe
            TransparentTextField(
                value = password,
                onValueChange = { password = it },
                label = "Password",
                icon = Icons.Default.Lock,
                isPassword = true,
                passwordVisible = passwordVisible,
                onPasswordToggle = { passwordVisible = !passwordVisible }
            )

            // Remember Me + Forgot Password
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Remember Me
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable { rememberMe = !rememberMe }
                ) {
                    Checkbox(
                        checked = rememberMe,
                        onCheckedChange = { rememberMe = it },
                        colors = CheckboxDefaults.colors(
                            checkedColor = Color.White,
                            uncheckedColor = Color.White.copy(alpha = 0.7f),
                            checkmarkColor = Color(0xFFFF6A00)
                        )
                    )
                    Text(
                        text = "Remember me",
                        color = Color.White,
                        fontSize = 14.sp
                    )
                }

                // Forgot Password
                Text(
                    text = "Forgot Password?",
                    color = Color.White,
                    fontSize = 14.sp,
                    modifier = Modifier.clickable {
                        navController.navigate("forgotPassword")
                    }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Error Message
            if (errorMessage != null) {
                Text(
                    text = errorMessage!!,
                    color = Color.Red,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Bouton Sign In
            Button(
                onClick = {
                    Log.d("Login", "🔄 Clic sur Sign In")
                    if (email.isBlank() || password.isBlank()) {
                        authViewModel.setErrorMessage("Please enter email and password")
                    } else {
                        authViewModel.login(email, password, rememberMe) {
                            Log.d("Login", "📞 Callback login appelé")
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(55.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF6A00)),
                enabled = !loading
            ) {
                if (loading) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(24.dp)
                    )
                } else {
                    Text("Sign In", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Texte "or continue with"
            Text(
                text = "or continue with",
                color = Color.White.copy(alpha = 0.8f),
                fontSize = 14.sp
            )

            Spacer(modifier = Modifier.height(16.dp))

            // 🔥 BOUTON GOOGLE CORRIGÉ
            Box(
                modifier = Modifier.fillMaxWidth()
            ) {
                GoogleSignInButton(
                    onClick = {
                        if (!googleLoading) {
                            Log.d("Login", "🔄 Lancement Google Sign-In")
                            val signInIntent = googleSignInService.getSignInIntent()
                            googleSignInLauncher.launch(signInIntent)
                        }
                    },
                    enabled = !googleLoading
                )

                if (googleLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(24.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            // Lien vers Sign Up
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Don't have an account? ", color = Color.White, fontSize = 14.sp)
                Text(
                    "Sign Up",
                    color = Color(0xFFFF6A00),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable {
                        authViewModel.clearError()
                        navController.navigate("signup")
                    }
                )
            }
        }
    }
}

@Composable
fun TransparentTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    keyboardType: KeyboardType = KeyboardType.Text,
    isPassword: Boolean = false,
    passwordVisible: Boolean = false,
    onPasswordToggle: (() -> Unit)? = null
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = { Text(label, color = Color.White.copy(alpha = 0.7f)) },
        leadingIcon = {
            Icon(icon, contentDescription = null, tint = Color.White.copy(alpha = 0.8f))
        },
        trailingIcon = {
            if (isPassword && onPasswordToggle != null) {
                val visibilityIcon =
                    if (passwordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff
                IconButton(onClick = onPasswordToggle) {
                    Icon(
                        visibilityIcon,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.8f)
                    )
                }
            }
        },
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.1f)),
        textStyle = LocalTextStyle.current.copy(color = Color.White),
        visualTransformation = if (isPassword && !passwordVisible) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Color.White.copy(alpha = 0.5f),
            unfocusedBorderColor = Color.White.copy(alpha = 0.3f),
            cursorColor = Color.White
        )
    )
}

@Composable
fun GoogleSignInButton(
    onClick: () -> Unit,
    enabled: Boolean = true
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(55.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (enabled) Color.White.copy(alpha = 0.15f)
                else Color.White.copy(alpha = 0.05f)
            )
            .clickable(
                enabled = enabled,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 16.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.google1),
                contentDescription = "Google Sign In",
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                "Continue with Google",
                color = if (enabled) Color.White else Color.White.copy(alpha = 0.5f),
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}