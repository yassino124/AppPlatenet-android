package com.example.projet.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MailOutline
import androidx.compose.material.icons.filled.Person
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.projet.R
import com.example.projet.ui.viewmodels.AuthViewModel
import com.example.projet.ui.viewmodels.AuthViewModelFactory

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SignUp(navController: NavController) {
    val context = LocalContext.current
    val authViewModel: AuthViewModel = viewModel(
        factory = AuthViewModelFactory(context)
    )

    // ---- UI State ----
    var username by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var isChef by remember { mutableStateOf(false) }

    // 🔥 CORRECTION: Utiliser les noms exacts qui seront mappés
    val cuisines = listOf("Italian", "French", "Asian", "Mexican", "Indian", "Desserts")
    var selectedCuisines by remember { mutableStateOf(setOf<String>()) }

    var passwordVisible by remember { mutableStateOf(false) }
    var confirmPasswordVisible by remember { mutableStateOf(false) }

    val loading by authViewModel.loading.collectAsState()
    val errorMessage by authViewModel.errorMessage.collectAsState()

    val gradientBrush = Brush.linearGradient(
        colors = listOf(Color(0xFFDD2476), Color(0xFFEE7752), Color(0xFF00C6FF))
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(gradientBrush)
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {

        Column(horizontalAlignment = Alignment.CenterHorizontally) {

            Text(
                "Join Food Reels",
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier.padding(top = 40.dp)
            )

            Text(
                "Create your culinary profile",
                fontSize = 16.sp,
                color = Color.White.copy(alpha = 0.8f),
                modifier = Modifier.padding(bottom = 20.dp)
            )

            // Username
            CustomTextField(username, { username = it }, "Username", Icons.Default.Person)
            Spacer(Modifier.height(12.dp))

            // Email
            CustomTextField(email, { email = it }, "Email", Icons.Default.MailOutline)
            Spacer(Modifier.height(12.dp))

            // Password
            CustomTextField(
                password,
                { password = it },
                "Password",
                Icons.Default.Lock,
                passwordVisible,
                { passwordVisible = !passwordVisible }
            )
            Spacer(Modifier.height(12.dp))

            // Confirm Password
            CustomTextField(
                confirmPassword,
                { confirmPassword = it },
                "Confirm Password",
                Icons.Default.Lock,
                confirmPasswordVisible,
                { confirmPasswordVisible = !confirmPasswordVisible }
            )
            Spacer(Modifier.height(20.dp))

            Text("Favorite Cuisines", color = Color.White, fontWeight = FontWeight.Medium)

            Spacer(Modifier.height(8.dp))

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                cuisines.forEach { cuisine ->
                    val selected = selectedCuisines.contains(cuisine)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (selected) Color.White.copy(alpha = 0.9f)
                                else Color.White.copy(alpha = 0.2f)
                            )
                            .clickable {
                                selectedCuisines =
                                    if (selected) selectedCuisines - cuisine
                                    else selectedCuisines + cuisine
                            }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            cuisine,
                            color = if (selected) Color(0xFF7C4DFF) else Color.White,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(
                    checked = isChef,
                    onCheckedChange = { isChef = it },
                )
                Spacer(Modifier.width(8.dp))
                Text("I'm a Professional Chef", color = Color.White)
            }

            Spacer(Modifier.height(20.dp))

            // ---- Error Message ----
            if (errorMessage != null) {
                Text(
                    errorMessage!!,
                    color = Color.Red,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
            }

            // ---- Create Account Button ----
            Button(
                onClick = {
                    authViewModel.register(
                        username = username,
                        email = email,
                        password = password,
                        confirmPassword = confirmPassword,
                        preferredCategories = selectedCuisines.toList(),
                        isChef = isChef,
                        onSuccess = {
                            // Rediriger vers login après inscription réussie
                            navController.navigate("login") {
                                popUpTo("signup") { inclusive = true }
                            }
                        }
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(55.dp),
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.15f)),
                enabled = !loading
            ) {
                if (loading) {
                    CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp)
                } else {
                    Text("Create Account", color = Color.White, fontSize = 18.sp)
                }
            }

            Spacer(Modifier.height(25.dp))

            Text("or sign up with", color = Color.White.copy(alpha = 0.7f))

            Spacer(Modifier.height(15.dp))

            // Bouton Google
            var googleLoading by remember { mutableStateOf(false) }
            Box(
                modifier = Modifier.fillMaxWidth()
            ) {
                GoogleSignUpButton(
                    onClick = {
                        if (!googleLoading) {
                            googleLoading = true
                            // TODO: Implémenter Google Sign-In SDK
                            val testToken = "google_test_token_${System.currentTimeMillis()}"
                            authViewModel.googleAuth(testToken) {
                                googleLoading = false
                            }
                        }
                    }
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

            Spacer(Modifier.height(25.dp))

            Row {
                Text("Already have an account? ", color = Color.White)
                Text(
                    "Sign In",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable {
                        authViewModel.clearError()
                        navController.navigate("login")
                    }
                )
            }
        }
    }
}

@Composable
fun CustomTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    passwordVisible: Boolean = false,
    onVisibilityChange: (() -> Unit)? = null
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, color = Color.White.copy(alpha = 0.8f)) },
        leadingIcon = { Icon(icon, contentDescription = null, tint = Color.White) },
        trailingIcon = if (onVisibilityChange != null) {
            {
                IconButton(onClick = onVisibilityChange) {
                    Icon(
                        if (passwordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                        contentDescription = null,
                        tint = Color.White
                    )
                }
            }
        } else null,
        visualTransformation = if (!passwordVisible && onVisibilityChange != null)
            PasswordVisualTransformation() else VisualTransformation.None,
        textStyle = TextStyle(color = Color.White),
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White.copy(alpha = 0.15f), RoundedCornerShape(15.dp))
            .clip(RoundedCornerShape(15.dp)),
        singleLine = true,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Color.Transparent,
            unfocusedBorderColor = Color.Transparent,
            cursorColor = Color.White
        )
    )
}

@Composable
fun GoogleSignUpButton(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(55.dp)
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.15f))
            .border(1.dp, Color.White.copy(alpha = 0.4f), RoundedCornerShape(50))
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 16.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.google1),
                contentDescription = "Google Sign Up",
                modifier = Modifier.size(24.dp)
            )
            Spacer(Modifier.width(12.dp))
            Text(
                "Continue with Google",
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}