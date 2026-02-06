package com.example.projet.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.example.projet.R
import com.example.projet.ui.theme.ProjetTheme

@Composable
fun OnboardingScreen(navController: NavController) {
    val pages = listOf(
        OnboardingPage(
            title = "Create & Share",
            description = "Upload delicious food reels and share your culinary creations with the world",
            icon = R.drawable.camera,
            colors = listOf(Color(0xFFFF6A00), Color(0xFFFF8C8C))
        ),
        OnboardingPage(
            title = "Follow Chefs",
            description = "Connect with top chefs, restaurants, and food enthusiasts from around the globe",
            icon = R.drawable.group,
            colors = listOf(Color(0xFFDA5CF3), Color(0xFFFF9E9E))
        ),
        OnboardingPage(
            title = "Discover Nearby",
            description = "Find trending dishes and restaurants near you with AI recommendations",
            icon = R.drawable.location,
            colors = listOf(Color(0xFFFFA500), Color(0xFFFF6A00))
        )
    )

    var page by remember { mutableStateOf(0) }
    val current = pages[page]

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(brush = Brush.verticalGradient(current.colors))
            .padding(24.dp)
    ) {
        // Skip cliquable
        Text(
            text = "Skip",
            color = Color.White,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp)
                .clickable { 
                    navController.navigate("login") {
                        popUpTo("onboarding") { inclusive = true }
                    }
                }
        )

        // Contenu central
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.align(Alignment.Center)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(100.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.2f))
            ) {
                Image(
                    painter = painterResource(id = current.icon),
                    contentDescription = null,
                    modifier = Modifier.size(48.dp)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = current.title,
                color = Color.White,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = current.description,
                color = Color.White.copy(alpha = 0.9f),
                fontSize = 16.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }

        // Bouton Next / Get Started
        Button(
            onClick = {
                if (page < pages.lastIndex) {
                    page++
                } else {
                    navController.navigate("login") {
                        popUpTo("onboarding") { inclusive = true }
                    }
                }
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(28.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.White,
                contentColor = Color.Black
            )
        ) {
            Text(
                text = if (page == pages.lastIndex) "Get Started" else "Next",
                fontSize = 18.sp
            )
        }
    }
}

data class OnboardingPage(
    val title: String,
    val description: String,
    val icon: Int,
    val colors: List<Color>
)

@Preview(showSystemUi = true)
@Composable
fun OnboardingScreenPreview() {
    ProjetTheme {
        OnboardingScreen(navController = rememberNavController())
    }
}
