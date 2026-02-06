package com.example.projet.ui.screens

import android.view.KeyEvent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.example.projet.data.model.ForgotPasswordRequest
import com.example.projet.data.model.VerifyCodeRequest
import com.example.projet.data.remote.RetrofitInstance
import com.example.projet.ui.theme.ProjetTheme
import kotlinx.coroutines.launch

@Composable
fun Validation(navController: NavController) {
    var otp1 by remember { mutableStateOf("") }
    var otp2 by remember { mutableStateOf("") }
    var otp3 by remember { mutableStateOf("") }
    var otp4 by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf("") }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val focusRequesters = List(4) { FocusRequester() }
    val activeIndex = remember { mutableStateOf(0) }

    // Récupérer l'email depuis la navigation précédente ou actuelle
    var email by remember { mutableStateOf("") }
    
    LaunchedEffect(Unit) {
        // Essayer de récupérer l'email depuis l'écran précédent ou actuel
        email = navController.previousBackStackEntry?.savedStateHandle?.get<String>("email")
            ?: navController.currentBackStackEntry?.savedStateHandle?.get<String>("email")
            ?: ""
    }

    val isOtpComplete = listOf(otp1, otp2, otp3, otp4).all { it.isNotEmpty() }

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
                "OTP Verification 🔐",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                textAlign = TextAlign.Center
            )

            Text(
                "Enter the 4-digit code sent to your email",
                color = Color.White.copy(alpha = 0.9f),
                fontSize = 16.sp,
                modifier = Modifier.padding(top = 8.dp, bottom = 32.dp),
                textAlign = TextAlign.Center
            )

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 8.dp)
                ) {
                    OtpBox(
                        value = otp1,
                        onValueChange = {
                            if (it.length <= 1) {
                                otp1 = it
                                activeIndex.value = 0
                                if (it.isNotEmpty()) {
                                    activeIndex.value = 1
                                    focusRequesters[1].requestFocus()
                                }
                            }
                        },
                        focusRequester = focusRequesters[0],
                        onBackspaceEmpty = {},
                        isActive = activeIndex.value == 0
                    )
                    OtpBox(
                        value = otp2,
                        onValueChange = {
                            if (it.length <= 1) {
                                otp2 = it
                                activeIndex.value = 1
                                if (it.isNotEmpty()) {
                                    activeIndex.value = 2
                                    focusRequesters[2].requestFocus()
                                }
                            }
                        },
                        focusRequester = focusRequesters[1],
                        onBackspaceEmpty = {
                            activeIndex.value = 0
                            focusRequesters[0].requestFocus()
                        },
                        isActive = activeIndex.value == 1
                    )
                    OtpBox(
                        value = otp3,
                        onValueChange = {
                            if (it.length <= 1) {
                                otp3 = it
                                activeIndex.value = 2
                                if (it.isNotEmpty()) {
                                    activeIndex.value = 3
                                    focusRequesters[3].requestFocus()
                                }
                            }
                        },
                        focusRequester = focusRequesters[2],
                        onBackspaceEmpty = {
                            activeIndex.value = 1
                            focusRequesters[1].requestFocus()
                        },
                        isActive = activeIndex.value == 2
                    )
                    OtpBox(
                        value = otp4,
                        onValueChange = {
                            if (it.length <= 1) {
                                otp4 = it
                                activeIndex.value = 3
                                if (it.isNotEmpty()) focusManager.clearFocus()
                            }
                        },
                        focusRequester = focusRequesters[3],
                        onBackspaceEmpty = {
                            activeIndex.value = 2
                            focusRequesters[2].requestFocus()
                        },
                        isActive = activeIndex.value == 3
                    )
                }

                // Error Message
                if (errorMessage.isNotEmpty()) {
                    Text(
                        text = errorMessage,
                        color = Color.Red,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }

                Spacer(modifier = Modifier.height(32.dp))

                Button(
                    onClick = {
                        val otp = otp1 + otp2 + otp3 + otp4
                        if (otp.length < 4) {
                            Toast.makeText(context, "Please enter the full 4-digit code", Toast.LENGTH_SHORT).show()
                        } else if (email.isBlank()) {
                            Toast.makeText(context, "Email not found. Please go back and try again.", Toast.LENGTH_SHORT).show()
                        } else {
                            scope.launch {
                                loading = true
                                errorMessage = ""
                                val (success, message) = verifyCode(email, otp)
                                loading = false
                                if (success) {
                                    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                                    // Naviguer vers changePassword avec l'email et le code
                                    // Passer les données via savedStateHandle
                                    navController.currentBackStackEntry?.savedStateHandle?.set("email", email)
                                    navController.currentBackStackEntry?.savedStateHandle?.set("code", otp)
                                    navController.navigate("changePassword")
                                } else {
                                    errorMessage = message
                                }
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(55.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF6A00)),
                    enabled = isOtpComplete && !loading
                ) {
                    if (loading) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(24.dp)
                        )
                    } else {
                        Text("VERIFY OTP", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                TextButton(
                    onClick = {
                        if (email.isNotBlank()) {
                            scope.launch {
                                loading = true
                                val (success, message) = resendVerificationCode(email)
                                loading = false
                                if (success) {
                                    Toast.makeText(context, "Code resent successfully!", Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                                }
                            }
                        } else {
                            Toast.makeText(context, "Email not found", Toast.LENGTH_SHORT).show()
                        }
                    },
                    enabled = !loading
                ) {
                    Text("Resend Code", color = Color.White, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
fun OtpBox(
    value: String,
    onValueChange: (String) -> Unit,
    focusRequester: FocusRequester,
    onBackspaceEmpty: () -> Unit,
    isActive: Boolean
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier
            .width(60.dp)
            .height(60.dp)
            .focusRequester(focusRequester)
            .background(Color.White.copy(alpha = 0.15f), RoundedCornerShape(12.dp))
            .onPreviewKeyEvent { keyEvent ->
                if (keyEvent.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_DEL && value.isEmpty()) {
                    onBackspaceEmpty()
                    true
                } else false
            },
        singleLine = true,
        textStyle = LocalTextStyle.current.copy(
            textAlign = TextAlign.Center,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
        ),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = if (isActive) Color.White.copy(alpha = 0.8f) else Color.White.copy(alpha = 0.3f),
            unfocusedBorderColor = if (isActive) Color.White.copy(alpha = 0.8f) else Color.White.copy(alpha = 0.3f),
            cursorColor = Color.White,
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White
        )
    )
}

/* ----------------------------------------------------------
   🔥 VERIFY CODE FUNCTION (Retrofit)
---------------------------------------------------------- */
suspend fun verifyCode(email: String, code: String): Pair<Boolean, String> {
    if (email.isBlank() || code.isBlank()) {
        return Pair(false, "Email and code are required")
    }

    return try {
        val request = VerifyCodeRequest(email = email, code = code)
        val response = RetrofitInstance.api.verifyCode(request)
        
        if (response.isSuccessful) {
            val responseBody = response.body()
            if (responseBody != null && responseBody.isValid) {
                Pair(true, responseBody.message)
            } else {
                Pair(false, "Code invalide")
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

/* ----------------------------------------------------------
   🔥 RESEND VERIFICATION CODE FUNCTION (Retrofit)
---------------------------------------------------------- */
suspend fun resendVerificationCode(email: String): Pair<Boolean, String> {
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
fun ValidationPreview() {
    ProjetTheme {
        Validation(navController = rememberNavController())
    }
}
