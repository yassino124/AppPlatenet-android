package com.example.projet.ui.screens

import android.util.Log
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.PopupProperties
import com.example.projet.data.api.NominatimService
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.collections.firstOrNull
import kotlin.collections.forEach
import kotlin.collections.isNotEmpty
import kotlin.collections.joinToString
import kotlin.collections.map
import kotlin.let
import kotlin.text.split

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddressAutocompleteField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String = "Address *",
    supportingText: String = "Start typing to see address suggestions (OpenStreetMap)"
) {
    var predictions by remember { mutableStateOf<List<AutocompletePrediction>>(emptyList()) }
    var showDropdown by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    // Fetch predictions from Nominatim (OpenStreetMap) when user types
    LaunchedEffect(value) {
        if (value.length >= 3) {
            delay(500) // Debounce - Nominatim recommande max 1 requête/seconde
            isLoading = true
            scope.launch {
                try {
                    val results = NominatimService.api.searchAddress(value)
                    predictions = results.map { place ->
                        AutocompletePrediction(
                            placeId = place.place_id.toString(),
                            primaryText = place.address?.let {
                                listOfNotNull(it.road, it.suburb).joinToString(", ")
                            } ?: place.display_name.split(",").firstOrNull() ?: "",
                            secondaryText = place.address?.let {
                                listOfNotNull(it.city, it.state, it.country).joinToString(", ")
                            } ?: place.display_name,
                            fullAddress = place.display_name
                        )
                    }
                    showDropdown = predictions.isNotEmpty()
                    Log.d(
                        "AddressAutocomplete",
                        "Found ${predictions.size} predictions from Nominatim"
                    )
                } catch (e: Exception) {
                    Log.e("AddressAutocomplete", "Error fetching predictions from Nominatim", e)
                    predictions = emptyList()
                    showDropdown = false
                } finally {
                    isLoading = false
                }
            }
        } else {
            predictions = emptyList()
            showDropdown = false
            isLoading = false
        }
    }

    Box(modifier = modifier) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label) },
            modifier = Modifier.fillMaxWidth(),
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = "Location",
                    tint = Color(0xFFFF6B35)
                )
            },
            trailingIcon = {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = Color(0xFFFF6B35)
                    )
                }
            },
            supportingText = {
                Text(supportingText, color = Color(0xFF636E72))
            },
            singleLine = true
        )

        // Dropdown menu with predictions
        DropdownMenu(
            expanded = showDropdown,
            onDismissRequest = { showDropdown = false },
            modifier = Modifier.fillMaxWidth(0.9f),
            properties = PopupProperties(focusable = false)
        ) {
            predictions.forEach { prediction ->
                DropdownMenuItem(
                    text = {
                        Column {
                            Text(
                                text = prediction.primaryText,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                text = prediction.secondaryText,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF636E72)
                            )
                        }
                    },
                    onClick = {
                        onValueChange(prediction.fullAddress)
                        showDropdown = false
                        Log.d("AddressAutocomplete", "Selected: ${prediction.fullAddress}")
                    }
                )
            }
        }
    }
}

data class AutocompletePrediction(
    val placeId: String,
    val primaryText: String,
    val secondaryText: String,
    val fullAddress: String
)

