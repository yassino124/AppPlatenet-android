package com.example.projet.ui.screens

import android.util.Patterns
import android.widget.Toast
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Email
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.example.projet.data.model.ForgotPasswordRequest
import com.example.projet.data.remote.RetrofitInstance
import com.example.projet.ui.theme.ProjetTheme
import kotlinx.coroutines.launch

@Composable
fun ForgotPassword(navController: NavController) {
    var email by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf("") }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isEmailValid = remember(email) { Patterns.EMAIL_ADDRESS.matcher(email).matches() }

    // Dégradé cohérent avec Login/Signup
    val gradientBrush = Brush.linearGradient(
        colors = listOf(
            Color(0xFFFF8C00), // orange
            Color(0xFFFF4081), // rose
            Color(0xFF7C4DFF)  // violet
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
                text = "Forgot Password 🔒",
                color = Color.White,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Text(
                text = "Enter your email to reset your password",
                color = Color.White.copy(alpha = 0.9f),
                fontSize = 16.sp,
                modifier = Modifier.padding(top = 8.dp, bottom = 32.dp),
                textAlign = TextAlign.Center
            )

            // Champ email
            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                placeholder = { Text("Email", color = Color.White.copy(alpha = 0.7f)) },
                leadingIcon = {
                    Icon(Icons.Default.Email, contentDescription = null, tint = Color.White.copy(alpha = 0.8f))
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White.copy(alpha = 0.1f)),
                textStyle = LocalTextStyle.current.copy(color = Color.White),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                isError = email.isNotEmpty() && !isEmailValid,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color.White.copy(alpha = 0.5f),
                    unfocusedBorderColor = Color.White.copy(alpha = 0.3f),
                    cursorColor = Color.White
                )
            )

            if (email.isNotEmpty() && !isEmailValid) {
                Text(
                    text = "Invalid email format",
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

            // Bouton Send Email
            Button(
                onClick = {
                    if (isEmailValid) {
                        scope.launch {
                            loading = true
                            errorMessage = ""
                            val (success, message) = sendForgotPasswordEmail(email)
                            loading = false
                            if (success) {
                                Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                                // Passer l'email à l'écran de validation via savedStateHandle
                                navController.currentBackStackEntry?.savedStateHandle?.set("email", email)
                                navController.navigate("validation")
                            } else {
                                errorMessage = message
                            }
                        }
                    } else {
                        Toast.makeText(context, "Please enter a valid email", Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(55.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.2f)),
                enabled = !loading
            ) {
                if (loading) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(24.dp)
                    )
                } else {
                    Text("Send Email", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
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
   🔥 FORGOT PASSWORD FUNCTION (Retrofit)
---------------------------------------------------------- */
suspend fun sendForgotPasswordEmail(email: String): Pair<Boolean, String> {
    if (email.isBlank()) {
        return Pair(false, "Email is required")
    }

    return try {
        val request = ForgotPasswordRequest(email = email)
        val response = RetrofitInstance.api.forgotPassword(request)
        
        if (response.isSuccessful) {
            val responseBody = response.body()
            if (responseBody != null) {
                Pair(true, responseBody.message)
            } else {
                Pair(true, "Code de vérification envoyé")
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
fun ForgotPasswordPreview() {
    ProjetTheme {
        ForgotPassword(navController = rememberNavController())
    }
}
