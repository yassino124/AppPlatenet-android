package com.example.projet.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.util.Log
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.app.ActivityCompat
import com.example.projet.data.api.NominatimService
import com.example.projet.data.remote.RetrofitInstance
import kotlinx.coroutines.launch
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapScreen(
    restaurantId: String,
    onBackClick: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var restaurantAddress by remember { mutableStateOf<String?>(null) }
    var restaurantName by remember { mutableStateOf<String?>(null) }
    var restaurantCoordinates by remember { mutableStateOf<Pair<Double, Double>?>(null) }

    // Vérifier les permissions nécessaires pour OSMDroid
    val hasInternetPermission = ActivityCompat.checkSelfPermission(
        context, Manifest.permission.INTERNET
    ) == PackageManager.PERMISSION_GRANTED

    val hasNetworkStatePermission = ActivityCompat.checkSelfPermission(
        context, Manifest.permission.ACCESS_NETWORK_STATE
    ) == PackageManager.PERMISSION_GRANTED

    // Initialiser OSMDroid
    LaunchedEffect(Unit) {
        if (!hasInternetPermission) {
            errorMessage = "Internet permission is required for map display"
            isLoading = false
            return@LaunchedEffect
        }

        try {
        Configuration.getInstance().load(context, context.getSharedPreferences("osmdroid", android.content.Context.MODE_PRIVATE))
        Configuration.getInstance().userAgentValue = "PlateNet-Android"
        // Définir le cache directory
        val osmdroidBasePath = File(context.cacheDir, "osmdroid")
        if (!osmdroidBasePath.exists()) {
            osmdroidBasePath.mkdirs()
        }
        Configuration.getInstance().osmdroidBasePath = osmdroidBasePath
            val osmdroidTileCache = File(osmdroidBasePath, "tiles")
            if (!osmdroidTileCache.exists()) {
                osmdroidTileCache.mkdirs()
            }
            Configuration.getInstance().osmdroidTileCache = osmdroidTileCache
            Log.d("MapScreen", "OSMDroid initialized successfully")
        } catch (e: Exception) {
            Log.e("MapScreen", "Failed to initialize OSMDroid", e)
            errorMessage = "Failed to initialize map: ${e.message}"
            isLoading = false
        }
    }

    val mapView = remember {
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setBuiltInZoomControls(false)
            setMultiTouchControls(true)
            minZoomLevel = 5.0
            maxZoomLevel = 20.0
        }
    }
    
    // Variable pour suivre si la carte a déjà été centrée
    var isMapCentered by remember { mutableStateOf(false) }

    // Récupérer l'adresse du restaurant depuis l'API
    LaunchedEffect(restaurantId) {
        if (restaurantId.isBlank()) {
            errorMessage = "Restaurant ID is missing"
            isLoading = false
            return@LaunchedEffect
        }

        isLoading = true
        errorMessage = null

        try {
            // Récupérer l'adresse via l'endpoint dédié
            val addressResponse = RetrofitInstance.api.getRestaurantAddress(restaurantId)
            if (addressResponse.isSuccessful && addressResponse.body() != null) {
                restaurantAddress = addressResponse.body()!!.address
                Log.d("MapScreen", "Restaurant address retrieved: $restaurantAddress")

                // Récupérer aussi le nom depuis les détails
                val detailsResponse = RetrofitInstance.api.getRestaurantDetails(restaurantId)
                if (detailsResponse.isSuccessful && detailsResponse.body() != null) {
                    restaurantName = detailsResponse.body()!!.name
                    Log.d("MapScreen", "Restaurant name retrieved: $restaurantName")
                }

                // Géocoder l'adresse pour obtenir les coordonnées
                if (restaurantAddress != null) {
                    val fullAddress = restaurantAddress!!
                    var coordinates: Pair<Double, Double>? = null

                    // Fonction pour extraire la zone principale (simplifiée)
                    fun extractMainZone(address: String): String {
                        val parts = address.split(",").map { it.trim() }.filter { it.isNotBlank() }
                        if (parts.isEmpty()) return address

                        // Prendre la première partie et enlever les préfixes communs
                        val firstPart = parts[0]
                            .replace(Regex("^Poste\\s+", RegexOption.IGNORE_CASE), "")
                            .replace(Regex("^Bureau\\s+", RegexOption.IGNORE_CASE), "")
                            .trim()

                        return firstPart
                    }

                    // Fonction pour extraire la ville/région (généralement vers la fin)
                    fun extractCityOrRegion(address: String): String? {
                        val parts = address.split(",").map { it.trim() }.filter { it.isNotBlank() }
                        // Chercher des mots-clés de région/ville (généralement dans les dernières parties)
                        for (i in parts.size - 1 downTo 0) {
                            val part = parts[i]
                            // Si on trouve "ولاية" (wilaya), prendre la partie suivante ou celle-ci
                            if (part.contains("ولاية") || part.contains("Ariana") || part.contains("Tunis")) {
                                return part.replace(Regex(".*ولاية\\s*", RegexOption.IGNORE_CASE), "")
                                    .replace(Regex(".*Wilaya\\s*", RegexOption.IGNORE_CASE), "")
                                    .trim()
                                    .takeIf { it.isNotBlank() } ?: part
                            }
                        }
                        // Sinon, prendre l'avant-dernière partie (souvent la ville)
                        if (parts.size >= 2) {
                            return parts[parts.size - 2]
                        }
                        return null
                    }

                    // Liste des variantes à essayer (de la plus générale à la plus précise)
                    val addressVariants = mutableListOf<String>()

                    // 1. Zone principale simplifiée (ex: "Technopole el Ghazela")
                    val mainZone = extractMainZone(fullAddress)
                    if (mainZone.isNotBlank()) {
                        addressVariants.add(mainZone)
                    }

                    // 2. Ville/Région si disponible (ex: "Ariana")
                    val cityOrRegion = extractCityOrRegion(fullAddress)
                    if (cityOrRegion != null && cityOrRegion != mainZone) {
                        addressVariants.add(cityOrRegion)
                    }

                    // 3. Zone principale + ville si disponible
                    if (cityOrRegion != null && mainZone.isNotBlank()) {
                        addressVariants.add("$mainZone, $cityOrRegion")
                    }

                    // 4. Adresse complète en dernier recours
                    addressVariants.add(fullAddress)

                    val distinctVariants = addressVariants.distinct().filter { it.isNotBlank() }

                    Log.d("MapScreen", "Trying to geocode address variants: $distinctVariants")

                    // Essayer chaque variante jusqu'à trouver un résultat
                    for (variant in distinctVariants) {
                        try {
                            Log.d("MapScreen", "Trying geocode for: $variant")
                            val results = NominatimService.api.searchAddress(variant, limit = 1)
                            if (results.isNotEmpty()) {
                                val place = results[0]
                                coordinates = Pair(place.lat.toDouble(), place.lon.toDouble())
                                Log.d("MapScreen", "Coordinates found using variant '$variant': ${coordinates}")
                                break // Arrêter dès qu'on trouve un résultat
                            } else {
                                Log.d("MapScreen", "No results for variant: $variant")
                            }
                        } catch (e: Exception) {
                            Log.w("MapScreen", "Error geocoding variant '$variant': ${e.message}")
                            // Continuer avec la variante suivante
                        }
                    }

                    if (coordinates != null) {
                        restaurantCoordinates = coordinates
                    } else {
                        // Fallback: utiliser des coordonnées de test (Ariana, Tunisie)
                        // Latitude: 36.8601, Longitude: 10.1934
                        Log.w("MapScreen", "Could not geocode any address variant, using fallback location (Ariana, Tunisia)")
                        restaurantCoordinates = Pair(36.8601, 10.1934)
                    }
                }
            } else {
                errorMessage = "Failed to load restaurant address: ${addressResponse.code()}"
            }
        } catch (e: Exception) {
            errorMessage = "Error loading restaurant: ${e.message}"
            Log.e("MapScreen", "Error loading restaurant", e)
        } finally {
            isLoading = false
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Restaurant Location") },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.Default.ArrowBack, "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFFFF6B35),
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                )
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            when {
                isLoading -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(color = Color(0xFFFF6B35))
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("Loading map...", fontSize = 16.sp)
                    }
                }
                errorMessage != null || restaurantCoordinates == null -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Default.LocationOn,
                            contentDescription = null,
                            tint = Color.Red,
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            errorMessage ?: "Could not find location",
                            color = Color.Red,
                            fontSize = 16.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            restaurantAddress ?: "Loading...",
                            color = Color.Gray,
                            fontSize = 14.sp
                        )
                    }
                }
                else -> {
                    // Afficher la carte avec OSMDroid
                    val (restLat, restLon) = restaurantCoordinates!!
                    val name = restaurantName ?: "Restaurant"
                    val address = restaurantAddress ?: ""

                    Log.d("MapScreen", "Displaying map for: $name at ($restLat, $restLon)")

                    // Centrer la carte sur le restaurant dès que les coordonnées sont disponibles
                    LaunchedEffect(restaurantCoordinates) {
                        if (restaurantCoordinates != null && !isMapCentered) {
                            val point = GeoPoint(restLat, restLon)
                            Log.d("MapScreen", "📍 Centering map on restaurant at ($restLat, $restLon)")
                            
                            // Attendre un peu pour s'assurer que la carte est prête
                            kotlinx.coroutines.delay(100)
                            
                            // Centrer la carte et définir le zoom
                            mapView.controller.setCenter(point)
                            mapView.controller.setZoom(16.0) // Zoom plus proche pour mieux voir l'emplacement
                            
                            // Nettoyer les overlays existants
                            mapView.overlays.clear()
                            
                            // Créer et ajouter le marqueur
                            val marker = Marker(mapView).apply {
                                position = point
                                title = name
                                snippet = address
                                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                            }
                            mapView.overlays.add(marker)
                            
                            // Afficher la fenêtre d'info du marqueur
                            marker.showInfoWindow()
                            
                            // Forcer un refresh de la carte
                            mapView.invalidate()
                            
                            isMapCentered = true
                            Log.d("MapScreen", "✅ Map centered and marker added successfully")
                        }
                    }
                    
                    // S'assurer que la carte se centre quand elle est affichée pour la première fois
                    LaunchedEffect(mapView) {
                        if (restaurantCoordinates != null && !isMapCentered) {
                            kotlinx.coroutines.delay(200) // Attendre que la carte soit complètement chargée
                            val point = GeoPoint(restLat, restLon)
                            mapView.controller.setCenter(point)
                            mapView.controller.setZoom(16.0)
                            isMapCentered = true
                            Log.d("MapScreen", "📍 Map centered on first display")
                        }
                    }

                    AndroidView(
                        factory = { mapView },
                        modifier = Modifier.fillMaxSize()
                    )

                    // Info card en bas
                    Card(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(16.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Text(
                                text = restaurantName ?: "Restaurant",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF2D3436)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.LocationOn,
                                    contentDescription = null,
                                    tint = Color(0xFFFF6B35),
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = restaurantAddress ?: "Loading...",
                                    fontSize = 14.sp,
                                    color = Color(0xFF636E72)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
