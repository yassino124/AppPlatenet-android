package com.example.projet.ui.screens

import android.util.Log
import androidx.compose.animation.core.*
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timer
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import coil.compose.rememberAsyncImagePainter
import com.example.projet.data.model.DailyQuizResponse
import com.example.projet.data.model.QuizQuestion
import com.example.projet.data.remote.RetrofitInstance
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.apply
import kotlin.collections.forEach
import kotlin.collections.forEachIndexed
import kotlin.collections.isNotEmpty
import kotlin.collections.random
import kotlin.collections.removeAll
import kotlin.collections.toTypedArray
import kotlin.random.Random
import kotlin.ranges.coerceIn

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuizScreen(navController: NavController) {
    var quizQuestions by remember { mutableStateOf<List<QuizQuestion>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var currentQuestionIndex by remember { mutableStateOf(0) }
    var selectedAnswer by remember { mutableStateOf<Int?>(null) }
    var showExplanation by remember { mutableStateOf(false) }
    var score by remember { mutableStateOf(0) }
    var showResults by remember { mutableStateOf(false) }
    var timeRemaining by remember { mutableStateOf(10) }
    var timerActive by remember { mutableStateOf(true) }
    var showConfetti by remember { mutableStateOf(false) }
    var showWrongEffect by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    // Charger le quiz au démarrage
    LaunchedEffect(Unit) {
        isLoading = true
        error = null
        try {
            Log.d("Quiz", "📡 Chargement du quiz quotidien...")
            val response = RetrofitInstance.api.getDailyCulinaryQuiz()
            if (response.isSuccessful) {
                val body = response.body()
                if (body != null && body.quiz.isNotEmpty()) {
                    quizQuestions = body.quiz
                    Log.d("Quiz", "✅ ${quizQuestions.size} questions chargées")
                } else {
                    error = "Aucun quiz disponible"
                }
            } else {
                error = "Erreur lors du chargement du quiz (${response.code()})"
            }
        } catch (e: Exception) {
            Log.e("Quiz", "💥 Erreur: ${e.message}", e)
            error = "Erreur réseau: ${e.message}"
        } finally {
            isLoading = false
        }
    }

    // Écran de chargement
    if (isLoading) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF1A1A1A)),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator(
                    modifier = Modifier.size(64.dp),
                    color = Color(0xFFFF6B35)
                )
                Spacer(modifier = Modifier.height(24.dp))
                Text(
                    text = "Chargement du quiz...",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
        return
    }

    // Écran d'erreur
    if (error != null || quizQuestions.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF1A1A1A)),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(24.dp)
            ) {
                Icon(
                    Icons.Default.ErrorOutline,
                    contentDescription = null,
                    tint = Color(0xFFFF6B35),
                    modifier = Modifier.size(64.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = error ?: "Aucun quiz disponible",
                    color = Color.White,
                    fontSize = 18.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(24.dp))
                Button(
                    onClick = { navController.popBackStack() },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF6B35))
                ) {
                    Text("Retour")
                }
            }
        }
        return
    }

    // Écran de résultats
    if (showResults) {
        QuizResultsScreen(
            score = score,
            totalQuestions = quizQuestions.size,
            onRestart = {
                currentQuestionIndex = 0
                selectedAnswer = null
                showExplanation = false
                score = 0
                showResults = false
            },
            onBack = { navController.popBackStack() }
        )
        return
    }

    val currentQuestion = quizQuestions[currentQuestionIndex]
    val isLastQuestion = currentQuestionIndex == quizQuestions.size - 1

    // Timer de 10 secondes pour chaque question
    LaunchedEffect(currentQuestionIndex, timerActive) {
        if (timerActive && selectedAnswer == null) {
            timeRemaining = 10
            while (timeRemaining > 0 && selectedAnswer == null && timerActive) {
                delay(1000)
                if (selectedAnswer == null && timerActive) {
                    timeRemaining--
                }
            }
            // Si le timer arrive à 0, passer automatiquement à la question suivante
            if (timeRemaining == 0 && selectedAnswer == null) {
                selectedAnswer = -1 // Réponse invalide pour indiquer timeout
                scope.launch {
                    delay(500)
                    showExplanation = true
                    delay(2000)
                    if (isLastQuestion) {
                        showResults = true
                    } else {
                        currentQuestionIndex++
                        selectedAnswer = null
                        showExplanation = false
                        timerActive = true
                        timeRemaining = 10
                    }
                }
            }
        }
    }

    // Réinitialiser le timer quand on change de question
    LaunchedEffect(currentQuestionIndex) {
        timerActive = true
        timeRemaining = 10
        selectedAnswer = null
        showExplanation = false
        showConfetti = false
        showWrongEffect = false
    }

    // Couleurs Kahoot pour les options
    val optionColors = listOf(
        Color(0xFFE21B3C), // Rouge
        Color(0xFF1368CE), // Bleu
        Color(0xFFD89E00), // Jaune
        Color(0xFF26890C)  // Vert
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF1A1A1A))
    ) {
        // Image de fond de la question (améliorée)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp)
        ) {
            Image(
                painter = rememberAsyncImagePainter(currentQuestion.imageUrl),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )

            // Overlay sombre avec gradient
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color(0xFF1A1A1A).copy(alpha = 0.7f),
                                Color(0xFF1A1A1A)
                            )
                        )
                    )
            )
        }

        // Effets visuels
        if (showConfetti) {
            ConfettiAnimation()
        }
        if (showWrongEffect) {
            WrongAnswerEffect()
        }

        // Contenu principal
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp)
        ) {
            // Header avec score, timer et numéro de question
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Score
                Surface(
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
                    color = Color(0xFFFF6B35),
                    modifier = Modifier.shadow(
                        8.dp,
                        androidx.compose.foundation.shape.RoundedCornerShape(20.dp)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Star,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "$score",
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Timer (comme Kahoot)
                Surface(
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
                    color = when {
                        timeRemaining <= 3 -> Color(0xFFE21B3C) // Rouge si < 3s
                        timeRemaining <= 5 -> Color(0xFFD89E00) // Jaune si < 5s
                        else -> Color(0xFF1368CE) // Bleu sinon
                    },
                    modifier = Modifier.shadow(
                        8.dp,
                        androidx.compose.foundation.shape.RoundedCornerShape(20.dp)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Timer,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "$timeRemaining",
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Numéro de question
                Surface(
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
                    color = Color.White.copy(alpha = 0.2f),
                    modifier = Modifier.shadow(
                        8.dp,
                        androidx.compose.foundation.shape.RoundedCornerShape(20.dp)
                    )
                ) {
                    Text(
                        text = "${currentQuestionIndex + 1}/${quizQuestions.size}",
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Question
            Surface(
                shape = androidx.compose.foundation.shape.RoundedCornerShape(24.dp),
                color = Color.White,
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(16.dp, androidx.compose.foundation.shape.RoundedCornerShape(24.dp))
            ) {
                Text(
                    text = currentQuestion.question,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1A1A1A),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(24.dp)
                )
            }

            Spacer(modifier = Modifier.height(32.dp))

            // Options de réponse
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                currentQuestion.options.forEachIndexed { index, option ->
                    QuizOptionButton(
                        text = option,
                        color = optionColors[index],
                        isSelected = selectedAnswer == index,
                        isCorrect = index == currentQuestion.correctAnswer,
                        isWrong = selectedAnswer != null && selectedAnswer == index && index != currentQuestion.correctAnswer,
                        showExplanation = showExplanation,
                        onClick = {
                            if (selectedAnswer == null && timerActive) {
                                timerActive = false
                                selectedAnswer = index
                                val isCorrect = index == currentQuestion.correctAnswer

                                if (isCorrect) {
                                    score++
                                    showConfetti = true
                                } else {
                                    showWrongEffect = true
                                }

                                scope.launch {
                                    delay(500)
                                    showExplanation = true
                                    delay(2000)
                                    showConfetti = false
                                    showWrongEffect = false
                                    if (isLastQuestion) {
                                        showResults = true
                                    } else {
                                        currentQuestionIndex++
                                        selectedAnswer = null
                                        showExplanation = false
                                        timerActive = true
                                        timeRemaining = 10
                                    }
                                }
                            }
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // Explication (si affichée)
            if (showExplanation) {
                AnimatedExplanation(
                    explanation = currentQuestion.explanation,
                    isCorrect = selectedAnswer == currentQuestion.correctAnswer
                )
            }
        }
    }
}

@Composable
fun QuizOptionButton(
    text: String,
    color: Color,
    isSelected: Boolean,
    isCorrect: Boolean,
    isWrong: Boolean,
    showExplanation: Boolean,
    onClick: () -> Unit
) {
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 0.95f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "scale"
    )

    val backgroundColor by animateColorAsState(
        targetValue = when {
            showExplanation && isCorrect -> Color(0xFF26890C) // Vert pour bonne réponse
            showExplanation && isWrong -> Color(0xFFE21B3C) // Rouge pour mauvaise réponse
            isSelected -> color.copy(alpha = 0.9f)
            else -> color
        },
        animationSpec = tween(300),
        label = "bg_color"
    )

    Surface(
        shape = androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
        color = backgroundColor,
        modifier = Modifier
            .fillMaxWidth()
            .height(80.dp)
            .scale(scale)
            .shadow(12.dp, androidx.compose.foundation.shape.RoundedCornerShape(20.dp))
            .clickable(enabled = !showExplanation) { onClick() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = text,
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )

            if (showExplanation) {
                when {
                    isCorrect -> Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(32.dp)
                    )

                    isWrong -> Icon(
                        imageVector = Icons.Default.Cancel,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun AnimatedExplanation(
    explanation: String,
    isCorrect: Boolean
) {
    val scale by rememberInfiniteTransition(label = "explanation_scale").animateFloat(
        initialValue = 0.9f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )

    Surface(
        shape = androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
        color = if (isCorrect) Color(0xFF26890C) else Color(0xFFE21B3C),
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale)
            .shadow(12.dp, androidx.compose.foundation.shape.RoundedCornerShape(20.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (isCorrect) Icons.Default.CheckCircle else Icons.Default.Info,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(32.dp)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Text(
                text = explanation,
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun QuizResultsScreen(
    score: Int,
    totalQuestions: Int,
    onRestart: () -> Unit,
    onBack: () -> Unit
) {
    val percentage = (score.toFloat() / totalQuestions.toFloat() * 100f).toInt()
    val isExcellent = percentage >= 80
    val isGood = percentage >= 60

    val resultColor = when {
        isExcellent -> Color(0xFF26890C) // Vert
        isGood -> Color(0xFFD89E00) // Jaune
        else -> Color(0xFFE21B3C) // Rouge
    }

    val resultMessage = when {
        isExcellent -> "Excellent ! 🎉"
        isGood -> "Bien joué ! 👍"
        else -> "Continue ! 💪"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF1A1A1A)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(24.dp)
        ) {
            // Score circulaire animé
            val animatedScore by animateFloatAsState(
                targetValue = percentage.toFloat(),
                animationSpec = tween(1000, easing = FastOutSlowInEasing),
                label = "score"
            )

            Box(
                modifier = Modifier.size(200.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    progress = animatedScore / 100f,
                    modifier = Modifier.size(200.dp),
                    color = resultColor,
                    strokeWidth = 16.dp,
                    trackColor = Color.White.copy(alpha = 0.2f)
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "$score",
                        fontSize = 48.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "/ $totalQuestions",
                        fontSize = 24.sp,
                        color = Color.White.copy(alpha = 0.7f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            Text(
                text = resultMessage,
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                color = resultColor
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "$percentage% de bonnes réponses",
                fontSize = 18.sp,
                color = Color.White.copy(alpha = 0.8f)
            )

            Spacer(modifier = Modifier.height(48.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Button(
                    onClick = onBack,
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.2f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Retour", color = Color.White)
                }

                Button(
                    onClick = onRestart,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF6B35)),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Rejouer", color = Color.White)
                }
            }
        }
    }
}

// Animation de confettis pour les bonnes réponses
@Composable
fun ConfettiAnimation() {
    val particles = remember {
        mutableStateListOf(*List(50) {
            ConfettiParticleState(
                x = Random.nextFloat(),
                y = -0.1f,
                color = listOf(
                    Color(0xFFFF6B35),
                    Color(0xFF1368CE),
                    Color(0xFFD89E00),
                    Color(0xFF26890C),
                    Color(0xFFE21B3C)
                ).random(),
                rotation = Random.nextFloat() * 360f,
                velocityX = (Random.nextFloat() - 0.5f) * 0.02f,
                velocityY = Random.nextFloat() * 0.03f + 0.01f,
                rotationSpeed = (Random.nextFloat() - 0.5f) * 10f,
                alpha = 1f
            )
        }.toTypedArray())
    }

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize()
    ) {
        // CORRECTED: Access constraints directly from the lambda receiver
        val width = constraints.maxWidth.toFloat()
        val height = constraints.maxHeight.toFloat()
        var frame by remember { mutableStateOf(0) }

        LaunchedEffect(Unit) {
            while (particles.isNotEmpty()) {
                delay(16) // ~60fps
                particles.forEachIndexed { index, particle ->
                    particle.x += particle.velocityX
                    particle.y += particle.velocityY
                    particle.rotation += particle.rotationSpeed
                    if (particle.y > 0.5f) {
                        particle.alpha -= 0.02f
                    }
                }
                particles.removeAll { it.y > 1.2f || it.alpha <= 0f }
                frame++ // Force recomposition
            }
        }

        Canvas(
            modifier = Modifier.fillMaxSize()
        ) {
            particles.forEach { particle ->
                val size = 12.dp.toPx()
                val centerX = particle.x * width
                val centerY = particle.y * height

                // Dessiner un confetti rectangulaire avec rotation
                val path = Path().apply {
                    moveTo(centerX - size / 2, centerY - size / 4)
                    lineTo(centerX + size / 2, centerY - size / 4)
                    lineTo(centerX + size / 2, centerY + size / 4)
                    lineTo(centerX - size / 2, centerY + size / 4)
                    close()
                }

                translate(centerX, centerY) {
                    rotate(particle.rotation) {
                        translate(-centerX, -centerY) {
                            drawPath(
                                path,
                                particle.color.copy(alpha = particle.alpha.coerceIn(0f, 1f))
                            )
                        }
                    }
                }
            }
        }
    }
}

data class ConfettiParticleState(
    var x: Float,
    var y: Float,
    val color: Color,
    var rotation: Float,
    val velocityX: Float,
    val velocityY: Float,
    val rotationSpeed: Float,
    var alpha: Float
)


// Effet visuel pour les mauvaises réponses
@Composable
fun WrongAnswerEffect() {
    val infiniteTransition = rememberInfiniteTransition(label = "wrong_effect")
    
    val scale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.1f,
        animationSpec = infiniteRepeatable(
            animation = tween(200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )

    val alpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 0.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(300, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "alpha"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFE21B3C).copy(alpha = alpha),
                        Color.Transparent
                    )
                )
            )
            .scale(scale)
    )
}

