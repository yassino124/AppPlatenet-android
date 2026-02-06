package com.example.projet.ui.splash

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.projet.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Spacer

@Composable
fun Splash(navController: NavController) {

    // Animation scale du logo
    val scale by rememberInfiniteTransition().animateFloat(
        initialValue = 1f, targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(1300, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        )
    )

    // Dégradé animé
    val gradientOffset = remember { Animatable(0f) }

    // Animation typewriter du texte
    val typewriterText = remember { mutableStateOf("") }

    // Particules animées autour du logo
    val particles = remember { List(10) { Animatable(0f) } }

    LaunchedEffect(Unit) {
        gradientOffset.animateTo(1f, tween(1800))

        // Animation écriture du texte
        "Platenet".forEachIndexed { i, _ ->
            delay(80)
            typewriterText.value = "Platenet".substring(0, i + 1)
        }

        // Animation particules
        particles.forEachIndexed { index, anim ->
            launch {
                delay((index * 60).toLong())
                anim.animateTo(1f, tween(600, easing = EaseOut))
            }
        }

        delay(500)

        navController.navigate("onboarding") {
            popUpTo("splash") { inclusive = true }
            launchSingleTop = true
        }
    }

    // Ton dégradé Dishnet (orange → rose)
    val baseGradient = listOf(
        Color(0xFFFF6B6B),
        Color(0xFFFFC371)
    )

    // Animation du dégradé
    val animatedGradient = baseGradient.mapIndexed { i, c ->
        lerp(c, baseGradient[(i + 1) % baseGradient.size], gradientOffset.value)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = animatedGradient,
                    startY = 0f,
                    endY = 2000f * gradientOffset.value
                )
            ),
        contentAlignment = Alignment.Center
    ) {

        // Particules animées
        particles.forEachIndexed { i, anim ->
            val angle = i * 36f
            val dist = 100f + (i % 3) * 30f

            Box(
                modifier = Modifier
                    .offset(
                        x = (dist * kotlin.math.cos(Math.toRadians(angle.toDouble())) * anim.value).dp,
                        y = (dist * kotlin.math.sin(Math.toRadians(angle.toDouble())) * anim.value - 80f).dp
                    )
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.6f - anim.value * 0.4f))
                    .alpha(1f - anim.value)
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {

            // Logo animé
            Image(
                painter = painterResource(R.drawable.food1),
                contentDescription = null,
                modifier = Modifier
                    .size(500.dp)
                    .scale(scale * 0.9f)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(Color.White.copy(0.25f), Color.Transparent)
                        )
                    )
                    .padding(8.dp)
            )

            Spacer(Modifier.height(24.dp))

            // Typewriter text
            Text(
                text = typewriterText.value,
                color = Color.White,
                fontSize = 40.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 2.sp
            )

            Text(
                "Share your culinary journey",
                color = Color.White.copy(0.9f),
                fontSize = 16.sp,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}