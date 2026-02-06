package com.example.projet.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController

data class NotificationItem(
    val id: String,
    val user: String,
    val userAvatar: String? = null,
    val message: String,
    val time: String,
    val type: NotificationType,
    val isRead: Boolean = false,
    val reelPreview: String? = null
)

enum class NotificationType {
    LIKE, COMMENT, FOLLOW, TRENDING, MENTION
}

@Composable
fun NotificationScreen(navController: NavController) {
    // Données de démonstration pour les notifications
    val notifications = remember {
        listOf(
            NotificationItem(
                id = "1",
                user = "Chef Alex",
                message = "liked your reel ❤️",
                time = "5m ago",
                type = NotificationType.LIKE,
                isRead = false
            ),
            NotificationItem(
                id = "2",
                user = "foodie_jane",
                message = "commented: \"Looks delicious! 😍\"",
                time = "12m ago",
                type = NotificationType.COMMENT,
                isRead = false
            ),
            NotificationItem(
                id = "3",
                user = "Restaurant Nobu",
                message = "started following you",
                time = "1h ago",
                type = NotificationType.FOLLOW,
                isRead = true
            ),
            NotificationItem(
                id = "4",
                user = "AI Assistant",
                message = "Your reel is trending! 🚀",
                time = "2h ago",
                type = NotificationType.TRENDING,
                isRead = false
            ),
            NotificationItem(
                id = "5",
                user = "cooking_lover",
                message = "mentioned you in a comment",
                time = "3h ago",
                type = NotificationType.MENTION,
                isRead = true
            )
        )
    }

    val unreadCount = notifications.count { !it.isRead }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Notifications",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF333333)
            )

            // Badge pour les notifications non lues
            if (unreadCount > 0) {
                Badge(
                    containerColor = Color(0xFFFF6B35)
                ) {
                    Text(
                        unreadCount.toString(),
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                IconButton(
                    onClick = { /* Mark all as read */ },
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(
                        Icons.Default.DoneAll,
                        contentDescription = "Mark all as read",
                        tint = Color(0xFF333333)
                    )
                }
            }
        }

        Divider(color = Color.Gray.copy(alpha = 0.3f))

        // Liste des notifications
        if (notifications.isEmpty()) {
            EmptyNotifications()
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                items(notifications) { notification ->
                    NotificationCardModern(
                        notification = notification,
                        onClick = { /* Handle notification click */ }
                    )
                }
            }
        }
    }
}

@Composable
fun NotificationCardModern(
    notification: NotificationItem,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(0.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // User Avatar
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFFFF6B35), Color(0xFFFF8C42))
                        ),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = notification.user.take(1).uppercase(),
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            // Notification Content
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = notification.user,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF333333),
                    fontSize = 16.sp
                )
                Text(
                    text = notification.message,
                    color = Color(0xFF666666),
                    fontSize = 14.sp,
                    maxLines = 2
                )
                Text(
                    text = notification.time,
                    color = Color(0xFF999999),
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            // Notification Icon
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(
                        color = when (notification.type) {
                            NotificationType.LIKE -> Color.Red.copy(alpha = 0.1f)
                            NotificationType.COMMENT -> Color.Blue.copy(alpha = 0.1f)
                            NotificationType.FOLLOW -> Color.Green.copy(alpha = 0.1f)
                            NotificationType.TRENDING -> Color(0xFF9C27B0).copy(alpha = 0.1f)
                            NotificationType.MENTION -> Color.Yellow.copy(alpha = 0.1f)
                        },
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when (notification.type) {
                        NotificationType.LIKE -> Icons.Filled.Favorite
                        NotificationType.COMMENT -> Icons.Outlined.ChatBubbleOutline
                        NotificationType.FOLLOW -> Icons.Filled.PersonAdd
                        NotificationType.TRENDING -> Icons.Filled.TrendingUp
                        NotificationType.MENTION -> Icons.Filled.Tag
                    },
                    contentDescription = null,
                    tint = when (notification.type) {
                        NotificationType.LIKE -> Color.Red
                        NotificationType.COMMENT -> Color.Blue
                        NotificationType.FOLLOW -> Color.Green
                        NotificationType.TRENDING -> Color(0xFF9C27B0)
                        NotificationType.MENTION -> Color(0xFFFF9800)
                    },
                    modifier = Modifier.size(18.dp)
                )
            }

            // Unread indicator
            if (!notification.isRead) {
                Spacer(modifier = Modifier.width(12.dp))
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(Color(0xFFFF6B35), CircleShape)
                )
            }
        }
    }
}

@Composable
fun EmptyNotifications() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            Icons.Outlined.Notifications,
            contentDescription = null,
            tint = Color(0xFFCCCCCC),
            modifier = Modifier.size(64.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "No notifications yet",
            color = Color(0xFF333333),
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "When you get notifications, they'll appear here",
            color = Color(0xFF666666),
            fontSize = 14.sp,
            textAlign = TextAlign.Center
        )
    }
}