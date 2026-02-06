package com.example.projet.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.example.projet.data.model.ResetPasswordRequest
import com.example.projet.data.remote.RetrofitInstance
import com.example.projet.ui.theme.ProjetTheme
import kotlinx.coroutines.launch

@Composable
fun ChangePassword(navController: NavController) {
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var confirmPasswordVisible by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf("") }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // Récupérer l'email et le code depuis la navigation précédente
    var email by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    
    LaunchedEffect(Unit) {
        // Récupérer l'email et le code depuis l'écran précédent ou actuel
        email = navController.previousBackStackEntry?.savedStateHandle?.get<String>("email")
            ?: navController.currentBackStackEntry?.savedStateHandle?.get<String>("email")
            ?: ""
        code = navController.previousBackStackEntry?.savedStateHandle?.get<String>("code")
            ?: navController.currentBackStackEntry?.savedStateHandle?.get<String>("code")
            ?: ""
    }

    val isPasswordValid = newPassword.length >= 8
    val passwordsMatch = newPassword == confirmPassword && confirmPassword.isNotEmpty()

    // Dégradé cohérent avec Login/SignUp
    val gradientBrush = Brush.linearGradient(
        colors = listOf(
            Color(0xFF00C6FF), // Bleu
            Color(0xFFEE7752), // Orange
            Color(0xFFDD2476)  // Rose
        )
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(brush = gradientBrush)
            .padding(24.dp)
    ) {
        // Bouton retour
        IconButton(
            onClick = { navController.popBackStack() },
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(top = 16.dp)
        ) {
            Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White)
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.Center)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(60.dp))

            Text(
                text = "Change Password 🔑",
                color = Color.White,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Text(
                text = "Enter your new password",
                color = Color.White.copy(alpha = 0.9f),
                fontSize = 16.sp,
                modifier = Modifier.padding(top = 8.dp, bottom = 32.dp),
                textAlign = TextAlign.Center
            )

            // Champ Nouveau mot de passe
            OutlinedTextField(
                value = newPassword,
                onValueChange = { newPassword = it },
                placeholder = { Text("New Password", color = Color.White.copy(alpha = 0.7f)) },
                leadingIcon = {
                    Icon(Icons.Default.Lock, contentDescription = null, tint = Color.White.copy(alpha = 0.8f))
                },
                trailingIcon = {
                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                        Icon(
                            if (passwordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.8f)
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White.copy(alpha = 0.1f)),
                textStyle = LocalTextStyle.current.copy(color = Color.White),
                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                isError = newPassword.isNotEmpty() && !isPasswordValid,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color.White.copy(alpha = 0.5f),
                    unfocusedBorderColor = Color.White.copy(alpha = 0.3f),
                    cursorColor = Color.White,
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                )
            )

            if (newPassword.isNotEmpty() && !isPasswordValid) {
                Text(
                    text = "Password must be at least 8 characters",
                    color = Color.Red,
                    fontSize = 13.sp,
                    modifier = Modifier
                        .align(Alignment.Start)
                        .padding(top = 6.dp, start = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Champ Confirmer mot de passe
            OutlinedTextField(
                value = confirmPassword,
                onValueChange = { confirmPassword = it },
                placeholder = { Text("Confirm Password", color = Color.White.copy(alpha = 0.7f)) },
                leadingIcon = {
                    Icon(Icons.Default.Lock, contentDescription = null, tint = Color.White.copy(alpha = 0.8f))
                },
                trailingIcon = {
                    IconButton(onClick = { confirmPasswordVisible = !confirmPasswordVisible }) {
                        Icon(
                            if (confirmPasswordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.8f)
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White.copy(alpha = 0.1f)),
                textStyle = LocalTextStyle.current.copy(color = Color.White),
                visualTransformation = if (confirmPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                isError = confirmPassword.isNotEmpty() && !passwordsMatch,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color.White.copy(alpha = 0.5f),
                    unfocusedBorderColor = Color.White.copy(alpha = 0.3f),
                    cursorColor = Color.White,
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                )
            )

            if (confirmPassword.isNotEmpty() && !passwordsMatch) {
                Text(
                    text = "Passwords do not match",
                    color = Color.Red,
                    fontSize = 13.sp,
                    modifier = Modifier
                        .align(Alignment.Start)
                        .padding(top = 6.dp, start = 4.dp)
                )
            }

            // Error Message
            if (errorMessage.isNotEmpty()) {
                Text(
                    text = errorMessage,
                    color = Color.Red,
                    fontSize = 14.sp,
                    modifier = Modifier
                        .align(Alignment.Start)
                        .padding(top = 8.dp, start = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(30.dp))

            // Bouton Change Password
            Button(
                onClick = {
                    if (!isPasswordValid) {
                        Toast.makeText(context, "Password must be at least 8 characters", Toast.LENGTH_SHORT).show()
                    } else if (!passwordsMatch) {
                        Toast.makeText(context, "Passwords do not match", Toast.LENGTH_SHORT).show()
                    } else if (email.isBlank() || code.isBlank()) {
                        Toast.makeText(context, "Missing email or code. Please start over.", Toast.LENGTH_SHORT).show()
                    } else {
                        scope.launch {
                            loading = true
                            errorMessage = ""
                            val result = changePasswordRequest(email, code, newPassword)
                            loading = false
                            if (result.first) {
                                Toast.makeText(context, result.second, Toast.LENGTH_SHORT).show()
                                navController.navigate("login") {
                                    popUpTo("forgotPassword") { inclusive = true }
                                }
                            } else {
                                errorMessage = result.second
                            }
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(55.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF6A00)),
                enabled = !loading && isPasswordValid && passwordsMatch
            ) {
                if (loading) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(24.dp)
                    )
                } else {
                    Text("Change Password", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(25.dp))

            // Retour à la connexion
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Remember your password? ", color = Color.White, fontSize = 14.sp)
                Text(
                    "Sign In",
                    color = Color(0xFFFFD54F),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { navController.navigate("login") }
                )
            }
        }
    }
}



/* ----------------------------------------------------------
   🔥 CHANGE PASSWORD FUNCTION (Retrofit)
---------------------------------------------------------- */
private suspend fun changePasswordRequest(email: String, code: String, newPassword: String): Pair<Boolean, String> {
    if (email.isBlank() || code.isBlank() || newPassword.isBlank()) {
        return Pair(false, "All fields are required")
    }

    if (newPassword.length < 8) {
        return Pair(false, "Password must be at least 8 characters")
    }

    return try {
        val request = ResetPasswordRequest(
            email = email,
            code = code,
            newPassword = newPassword
        )
        val response = RetrofitInstance.api.resetPassword(request)
        
        if (response.isSuccessful) {
            val responseBody = response.body()
            if (responseBody != null) {
                Pair(true, responseBody.message)
            } else {
                Pair(true, "Password changed successfully")
            }
        } else {
            val errorBody = try {
                response.errorBody()?.string() ?: ""
            } catch (e: Exception) {
                "Could not read error body"
            }
            Pair(false, "Erreur: ${response.code()}\n$errorBody")
        }
    } catch (e: Exception) {
        Pair(false, "Erreur réseau: ${e.message}")
    }
}

@Preview(showSystemUi = true)
@Composable
fun ChangePasswordPreview() {
    ProjetTheme {
        ChangePassword(navController = rememberNavController())
    }
}

