package com.example.projet.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.NavType
import androidx.navigation.navArgument
import com.example.projet.ui.viewmodel.ThemeViewModel
import com.example.projet.ui.navigation.createRestaurant

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Home(navController: NavController, themeViewModel: ThemeViewModel) {

    val innerNavController = rememberNavController()
    val currentBackStackEntry by innerNavController.currentBackStackEntryAsState()
    val currentRoute = currentBackStackEntry?.destination?.route

    val darkModeEnabled by themeViewModel.isDarkMode
    val backgroundColor = if (darkModeEnabled) Color(0xFF0A0A0A) else Color(0xFFFAFAFA)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
    ) {
        // TOP BAR
        if (currentRoute != "reels") {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(80.dp)
                    .shadow(16.dp, RoundedCornerShape(0.dp))
                    .clip(RoundedCornerShape(0.dp)),
                color = Color.Transparent
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color(0xFFFF6B35),
                                    Color(0xFFFF8E53),
                                    Color(0xFFFFAB40)
                                )
                            )
                        )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 24.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.Restaurant,
                                contentDescription = "Logo",
                                tint = Color.White,
                                modifier = Modifier.size(32.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "Platenet",
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 26.sp,
                                letterSpacing = 1.sp
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            // ✅ Icône Notifications
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.2f),
                                modifier = Modifier.size(44.dp)
                            ) {
                                IconButton(
                                    onClick = { innerNavController.navigate("notifications") },
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    BadgedBox(
                                        badge = {
                                            Badge(
                                                containerColor = Color(0xFFFF3D00),
                                                modifier = Modifier.offset(x = (-4).dp, y = 4.dp)
                                            ) {
                                                Text(
                                                    "5",
                                                    color = Color.White,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    ) {
                                        Icon(
                                            Icons.Default.Notifications,
                                            contentDescription = "Notifications",
                                            tint = Color.White,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            // ✅ Icône Chat → MessagesScreen (conversations générales)
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.2f),
                                modifier = Modifier.size(44.dp)
                            ) {
                                IconButton(
                                    onClick = {
                                        innerNavController.navigate("conversations")
                                    },
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    BadgedBox(
                                        badge = {
                                            Badge(
                                                containerColor = Color(0xFFFF3D00),
                                                modifier = Modifier.offset(x = (-4).dp, y = 4.dp)
                                            ) {
                                                Text(
                                                    "2",
                                                    color = Color.White,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    ) {
                                        Icon(
                                            Icons.Default.Chat,
                                            contentDescription = "Messages",
                                            tint = Color.White,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            // ✅ Icône Settings
                           /* Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.2f),
                                modifier = Modifier.size(44.dp)
                            ) {
                                IconButton(
                                    onClick = { innerNavController.navigate("settings") },
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Tune,
                                        contentDescription = "Settings",
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }*/
                        }
                    }
                }
            }
        }

        // MAIN NAVIGATION
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = if (currentRoute != "reels") 80.dp else 0.dp)
        ) {
            NavHost(
                navController = innerNavController,
                startDestination = "reels",
                modifier = Modifier.fillMaxSize()
            ) {
                composable(
                    route = "reels/{reelId}",
                    arguments = listOf(
                        navArgument("reelId") {
                            type = NavType.StringType
                            defaultValue = ""
                        }
                    )
                ) { backStackEntry ->
                    val reelId = backStackEntry.arguments?.getString("reelId")
                    ReelsScreen(
                        innerNavController,
                        navController,
                        initialReelId = reelId?.takeIf { it.isNotBlank() }
                    )
                }
                composable("reels") { ReelsScreen(innerNavController, navController) }
                composable("search") { SearchScreen(innerNavController) }
                composable("culinaryTrends") { CulinaryTrendsScreen(innerNavController) }

                // ✅ Route "conversations" → MessagesScreen (conversations générales)
                composable("conversations") {
                    MessagesScreen(innerNavController)
                }

                // ✅ Route "orders" → OrderMessagesScreen (commandes)
                composable(
                    route = "orders?restaurantId={restaurantId}",
                    arguments = listOf(
                        navArgument("restaurantId") {
                            type = NavType.StringType
                            defaultValue = ""
                        }
                    )
                ) { backStackEntry ->
                    val restaurantId = backStackEntry.arguments?.getString("restaurantId") ?: ""
                    OrderMessagesScreen(
                        navController = innerNavController,
                        restaurantId = restaurantId.takeIf { it.isNotBlank() }
                    )
                }
                composable("orders") { OrderMessagesScreen(innerNavController) }
                composable("comments/{reelId}") { backStackEntry ->
                    val reelId = backStackEntry.arguments?.getString("reelId") ?: ""
                    CommentsScreen(
                        navController = innerNavController, // Use innerNavController
                        reelId = reelId
                    )
                }
                composable(
                    route = "chat/{conversationId}?restaurantId={restaurantId}&participantId={participantId}&participantType={participantType}",
                    arguments = listOf(
                        navArgument("conversationId") { type = NavType.StringType },
                        navArgument("restaurantId") {
                            type = NavType.StringType
                            defaultValue = ""
                        },
                        navArgument("participantId") {
                            type = NavType.StringType
                            defaultValue = ""
                        },
                        navArgument("participantType") {
                            type = NavType.StringType
                            defaultValue = ""
                        }
                    )
                ) { backStackEntry ->
                    val conversationId = backStackEntry.arguments?.getString("conversationId") ?: ""
                    val restaurantId = backStackEntry.arguments?.getString("restaurantId")?.takeIf { it.isNotBlank() }
                    val participantId = backStackEntry.arguments?.getString("participantId")?.takeIf { it.isNotBlank() }
                    val participantType = backStackEntry.arguments?.getString("participantType")?.takeIf { it.isNotBlank() }
                    ChatScreen(
                        conversationId = conversationId,
                        navController = innerNavController,
                        restaurantId = restaurantId,
                        participantId = participantId,
                        participantType = participantType
                    )
                }
                composable("chat/{conversationId}") { backStackEntry ->
                    val conversationId = backStackEntry.arguments?.getString("conversationId") ?: ""
                    ChatScreen(conversationId = conversationId, navController = innerNavController)
                }
                composable("quiz") { QuizScreen(innerNavController) }

                // ✅ Notifications = NotificationScreen
                composable("notifications") { NotificationScreen(innerNavController) }

                composable("profile") { ProfileScreen(navController = navController) }
                composable("editProfile") { EditProfileScreen(innerNavController) }
                composable("createreels") { CreateReels(innerNavController) }
                composable("settings") {
                    SettingsScreen(
                        navController = innerNavController,
                        darkModeEnabled = darkModeEnabled,
                        onDarkModeChange = { themeViewModel.toggleDarkMode(it) }
                    )
                }

                composable("createRestaurant") {
                    CreateRestaurantScreen(
                        submitRestaurant = { context, name, address, description, imageUri, imageUrl, dishes ->
                            createRestaurant(context, name, address, description, imageUri, imageUrl, dishes)
                        }
                    )
                }

                composable("restaurant/{restaurantId}") { backStackEntry ->
                    val restaurantId = backStackEntry.arguments?.getString("restaurantId") ?: ""
                    RestaurantScreen(
                        restaurantId = restaurantId,
                        onBackClick = { innerNavController.popBackStack() },
                        onMapClick = { id ->
                            android.util.Log.d("Home", "🗺️ Navigation vers MapScreen depuis Home avec restaurantId: $id")
                            try {
                                innerNavController.navigate("map/$id")
                                android.util.Log.d("Home", "✅ Navigation réussie vers MapScreen")
                            } catch (e: Exception) {
                                android.util.Log.e("Home", "❌ Erreur navigation vers MapScreen: ${e.message}", e)
                            }
                        },
                        navController = innerNavController
                    )
                }

                composable("map/{restaurantId}") { backStackEntry ->
                    val restaurantId = backStackEntry.arguments?.getString("restaurantId") ?: ""
                    MapScreen(
                        restaurantId = restaurantId,
                        onBackClick = { innerNavController.popBackStack() }
                    )
                }
            }
        }

        // BOTTOM BAR
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 24.dp, start = 16.dp, end = 16.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            Surface(
                modifier = Modifier
                    .shadow(24.dp, RoundedCornerShape(28.dp), spotColor = Color(0xFFFF6B35).copy(alpha = 0.3f))
                    .clip(RoundedCornerShape(28.dp))
                    .height(72.dp)
                    .fillMaxWidth(),
                color = if (currentRoute == "reels") Color.Black.copy(alpha = 0.9f) else Color.White
            ) {4
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val selectedColor = if (currentRoute == "reels") Color.White else Color(0xFFFF6B35)
                    val unselectedColor = if (currentRoute == "reels") Color.White.copy(alpha = 0.5f) else Color(0xFFBDBDBD)

                    ModernNavIcon(
                        selectedIcon = Icons.Filled.PlayCircle,
                        unselectedIcon = Icons.Outlined.PlayCircleOutline,
                        label = "Reels",
                        route = "reels",
                        currentRoute = currentRoute,
                        selectedColor = selectedColor,
                        unselectedColor = unselectedColor,
                        navController = innerNavController
                    )

                    ModernNavIcon(
                        selectedIcon = Icons.Filled.TravelExplore,
                        unselectedIcon = Icons.Outlined.TravelExplore,
                        label = "Discover",
                        route = "search",
                        currentRoute = currentRoute,
                        selectedColor = selectedColor,
                        unselectedColor = unselectedColor,
                        navController = innerNavController
                    )

                    Spacer(modifier = Modifier.width(72.dp))

                    // ✅ Bouton Orders → OrderMessagesScreen (Commandes)
                    ModernNavIcon(
                        selectedIcon = Icons.Filled.ShoppingCart,
                        unselectedIcon = Icons.Outlined.ShoppingCart,
                        label = "Orders",
                        route = "orders",
                        currentRoute = currentRoute,
                        selectedColor = selectedColor,
                        unselectedColor = unselectedColor,
                        navController = innerNavController,
                        showBadge = true,
                        badgeCount = 3
                    )

                    ModernNavIcon(
                        selectedIcon = Icons.Filled.AccountCircle,
                        unselectedIcon = Icons.Outlined.AccountCircle,
                        label = "Profile",
                        route = "profile",
                        currentRoute = currentRoute,
                        selectedColor = selectedColor,
                        unselectedColor = unselectedColor,
                        navController = innerNavController
                    )
                }
            }

            // ✨ AI CREATE BUTTON
            var fabPressed by remember { mutableStateOf(false) }

            val fabScale by animateFloatAsState(
                targetValue = if (fabPressed) 0.9f else 1f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                label = "fab_scale"
            )

            val glowAlpha by rememberInfiniteTransition(label = "glow").animateFloat(
                initialValue = 0.4f,
                targetValue = 0.8f,
                animationSpec = infiniteRepeatable(
                    animation = tween(1500, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "glow_alpha"
            )

            val aiRotation by rememberInfiniteTransition(label = "ai_rot").animateFloat(
                initialValue = 0f,
                targetValue = 360f,
                animationSpec = infiniteRepeatable(
                    animation = tween(4000, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "ai_rotation"
            )

            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .offset(y = (-20).dp)
                    .size(76.dp),
                contentAlignment = Alignment.Center
            ) {
                // Glow effect
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .background(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFFFF6B35).copy(alpha = glowAlpha),
                                    Color(0xFFFF6B35).copy(alpha = 0.1f),
                                    Color.Transparent
                                )
                            ),
                            shape = CircleShape
                        )
                )

                // AI Ring
                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .rotate(aiRotation)
                        .background(
                            brush = Brush.sweepGradient(
                                colors = listOf(
                                    Color(0xFFFF6B35),
                                    Color(0xFFFFAB40),
                                    Color(0xFFFF6B35),
                                    Color(0xFFE91E63),
                                    Color(0xFFFF6B35)
                                )
                            ),
                            shape = CircleShape
                        )
                )

                // Main button
                FloatingActionButton(
                    onClick = {
                        fabPressed = true
                        innerNavController.navigate("createreels") { launchSingleTop = true }
                    },
                    shape = CircleShape,
                    containerColor = Color(0xFF1A1A1A),
                    elevation = FloatingActionButtonDefaults.elevation(12.dp, 6.dp),
                    modifier = Modifier
                        .size(60.dp)
                        .scale(fabScale)
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = "AI Create",
                        modifier = Modifier.size(28.dp),
                        tint = Color.White
                    )
                }

                // AI label
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .offset(y = 14.dp),
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFFFF6B35)
                ) {
                    Text(
                        text = "AI",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }

            LaunchedEffect(fabPressed) {
                if (fabPressed) {
                    kotlinx.coroutines.delay(150)
                    fabPressed = false
                }
            }
        }
    }
}

@Composable
fun ModernNavIcon(
    selectedIcon: ImageVector,
    unselectedIcon: ImageVector,
    label: String,
    route: String,
    currentRoute: String?,
    selectedColor: Color,
    unselectedColor: Color,
    navController: NavController,
    showBadge: Boolean = false,
    badgeCount: Int = 0
) {
    val isSelected = currentRoute == route

    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1.1f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "scale"
    )

    val iconColor by animateColorAsState(
        targetValue = if (isSelected) selectedColor else unselectedColor,
        animationSpec = tween(300),
        label = "color"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .scale(scale)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                navController.navigate(route) {
                    popUpTo(navController.graph.startDestinationId)
                    launchSingleTop = true
                }
            }
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Box {
            Icon(
                imageVector = if (isSelected) selectedIcon else unselectedIcon,
                contentDescription = label,
                tint = iconColor,
                modifier = Modifier.size(26.dp)
            )

            if (showBadge && badgeCount > 0) {
                Surface(
                    modifier = Modifier
                        .size(16.dp)
                        .align(Alignment.TopEnd)
                        .offset(x = 4.dp, y = (-4).dp),
                    shape = CircleShape,
                    color = Color(0xFFFF3D00)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = if (badgeCount > 9) "9+" else badgeCount.toString(),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = iconColor
        )

        if (isSelected) {
            Spacer(modifier = Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .background(selectedColor, CircleShape)
            )
        }
    }
}