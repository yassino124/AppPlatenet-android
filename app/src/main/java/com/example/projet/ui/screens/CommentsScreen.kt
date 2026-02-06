// file: app/src/main/java/com/example/projet/ui/screens/CommentsScreen.kt
package com.example.projet.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.example.projet.data.model.CommentData
import com.example.projet.ui.viewmodels.CommentViewModel
import com.example.projet.ui.viewmodels.CommentViewModelFactory
import kotlinx.coroutines.launch
import androidx.compose.foundation.shape.RoundedCornerShape // AJOUTER CET IMPORT
// IMPORT MANQUANT POUR clickable
import androidx.compose.foundation.clickable

// IMPORT MANQUANT POUR background
import androidx.compose.foundation.background

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommentsScreen(
    navController: NavController,
    reelId: String
) {
    val context = LocalContext.current
    val viewModel: CommentViewModel = viewModel(factory = CommentViewModelFactory(context))
    val scope = rememberCoroutineScope()

    // États
    val comments by viewModel.comments.collectAsState()
    val commentsLoading by viewModel.commentsLoading.collectAsState()
    val commentsError by viewModel.commentsError.collectAsState()
    val addCommentLoading by viewModel.addCommentLoading.collectAsState()
    val addCommentSuccess by viewModel.addCommentSuccess.collectAsState()

    var commentText by remember { mutableStateOf("") }

    // Charger les commentaires
    LaunchedEffect(reelId) {
        println("💬 CommentsScreen: Chargement commentaires pour $reelId")
        viewModel.loadComments(reelId)
    }

    // Réinitialiser après succès d'ajout
    LaunchedEffect(addCommentSuccess) {
        if (addCommentSuccess) {
            commentText = ""
            viewModel.clearAddCommentState()
            viewModel.refreshComments(reelId)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text("Commentaires",
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 18.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(
                            Icons.Default.ArrowBack,
                            contentDescription = "Retour",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFFFF6B35)
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.White)
                .padding(padding)
        ) {
            // ✨ CHAMP DE COMMENTAIRE EN HAUT
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                color = Color.White,
                shadowElevation = 4.dp,
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Avatar utilisateur
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFFF6B35), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Person,
                            contentDescription = "Avatar",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    // Champ de texte pour le commentaire
                    OutlinedTextField(
                        value = commentText,
                        onValueChange = { commentText = it },
                        placeholder = {
                            Text("Ajouter un commentaire...",
                                color = Color(0xFF888888),
                                fontSize = 14.sp
                            )
                        },
                        modifier = Modifier.weight(1f),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color(0xFF333333),
                            unfocusedTextColor = Color(0xFF333333),
                            focusedBorderColor = Color(0xFFFF6B35),
                            unfocusedBorderColor = Color(0xFFDDDDDD),
                            focusedLabelColor = Color(0xFFFF6B35),
                            unfocusedLabelColor = Color(0xFF888888),
                            cursorColor = Color(0xFFFF6B35),
                            focusedPlaceholderColor = Color(0xFF888888),
                            unfocusedPlaceholderColor = Color(0xFF888888)
                        ),
                        singleLine = false,
                        maxLines = 3,
                        shape = RoundedCornerShape(12.dp)
                    )

                    // Bouton d'envoi
                    IconButton(
                        onClick = {
                            if (commentText.isNotBlank() && !addCommentLoading) {
                                scope.launch {
                                    viewModel.addComment(reelId, commentText)
                                }
                            }
                        },
                        enabled = commentText.isNotBlank() && !addCommentLoading,
                        modifier = Modifier
                            .size(48.dp)
                            .background(
                                if (commentText.isNotBlank()) Color(0xFFFF6B35) else Color(0xFFEEEEEE),
                                CircleShape
                            )
                    ) {
                        if (addCommentLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.dp,
                                color = Color.White
                            )
                        } else {
                            Icon(
                                Icons.Default.Send,
                                contentDescription = "Envoyer",
                                tint = if (commentText.isNotBlank()) Color.White else Color(0xFFAAAAAA),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }

            // Liste des commentaires
            Box(modifier = Modifier.fillMaxSize()) {
                when {
                    commentsLoading && comments.isEmpty() -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(
                                    color = Color(0xFFFF6B35),
                                    strokeWidth = 3.dp
                                )
                                Spacer(modifier = Modifier.height(20.dp))
                                Text(
                                    "Chargement des commentaires...",
                                    color = Color(0xFF666666),
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }

                    commentsError != null && comments.isEmpty() -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(32.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(60.dp)
                                        .background(Color(0xFFFFF2E8), CircleShape)
                                        .padding(12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Default.ErrorOutline,
                                        contentDescription = "Erreur",
                                        tint = Color(0xFFFF6B35),
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(20.dp))
                                Text(
                                    "Oups !",
                                    color = Color(0xFF333333),
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    commentsError ?: "Une erreur est survenue",
                                    color = Color(0xFF666666),
                                    fontSize = 14.sp,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(24.dp))
                                Button(
                                    onClick = { viewModel.loadComments(reelId) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFFFF6B35)
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text(
                                        "Réessayer",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }

                    comments.isEmpty() -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(32.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(80.dp)
                                        .background(Color(0xFFF8F8F8), CircleShape)
                                        .padding(16.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Outlined.Comment,
                                        contentDescription = null,
                                        tint = Color(0xFFCCCCCC),
                                        modifier = Modifier.size(36.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(20.dp))
                                Text(
                                    "Aucun commentaire",
                                    color = Color(0xFF333333),
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    "Soyez le premier à commenter !",
                                    color = Color(0xFF666666),
                                    fontSize = 14.sp,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                            }
                        }
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(comments) { comment ->
                                CommentItem(comment = comment)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CommentItem(comment: CommentData) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            // En-tête du commentaire (utilisateur + date)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                // Avatar de l'utilisateur
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFFFF2E8), CircleShape)
                ) {
                    if (comment.user?.profilePicture != null) {
                        AsyncImage(
                            model = comment.user.profilePicture,
                            contentDescription = "Avatar",
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape),
                        )
                    } else {
                        // Initiales
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0xFFFF6B35), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            val initials = comment.user?.username?.take(2)?.uppercase() ?: "?"
                            Text(
                                text = initials,
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = comment.user?.username ?: "Utilisateur",
                        color = Color(0xFF333333),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )

                    comment.user?.fullName?.takeIf { it.isNotBlank() }?.let {
                        Text(
                            text = it,
                            color = Color(0xFF666666),
                            fontSize = 13.sp
                        )
                    }
                }

                // Date
                Text(
                    text = formatCommentDate(comment.createdAt),
                    color = Color(0xFF888888),
                    fontSize = 12.sp
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Texte du commentaire
            Text(
                text = comment.text,
                color = Color(0xFF444444),
                fontSize = 15.sp,
                lineHeight = 22.sp
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Actions du commentaire (like, réponse)
            Row(
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Bouton Like
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clickable { /* TODO: Like comment */ }
                        .padding(vertical = 4.dp, horizontal = 8.dp)
                ) {
                    Icon(
                        Icons.Outlined.ThumbUp,
                        contentDescription = "Like",
                        tint = Color(0xFF666666),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "0", // TODO: Utiliser comment.likesCount
                        color = Color(0xFF666666),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                // Bouton Répondre
                Text(
                    text = "Répondre",
                    color = Color(0xFFFF6B35),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .clickable { /* TODO: Répondre */ }
                        .padding(vertical = 4.dp, horizontal = 8.dp)
                )
            }
        }
    }
}

private fun formatCommentDate(dateString: String): String {
    return try {
        // Formatage simple de la date
        "Il y a 2h" // TODO: Implémenter le formatage réel
    } catch (e: Exception) {
        dateString
    }
}