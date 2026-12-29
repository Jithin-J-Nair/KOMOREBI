package jp.komorebi.app

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage

private val TripInk = Color(0xFF101820)
private val TripAccent = Color(0xFFD94F30)
private val TripMuted = Color(0xFF858780)
private val TripPaper = Color(0xFFFFFDF8)

@Composable
internal fun TripDetailScreen(
    tripName: String,
    destinations: List<Place>,
    allPlaces: List<Place>,
    onBack: () -> Unit,
    onAddPlace: (Place) -> Unit,
    onRemovePlace: (Place) -> Unit
) {
    var showPicker by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().background(Color(0xFFF5F1E8))) {
        Row(
            Modifier.fillMaxWidth().background(TripPaper).padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Outlined.ArrowBack, contentDescription = "Back to journeys", tint = TripInk)
            }
            Column(Modifier.weight(1f)) {
                Text("YOUR JOURNEY", color = TripAccent, fontSize = 9.sp, letterSpacing = 1.6.sp)
                Text(tripName, color = TripInk, fontSize = 19.sp, fontWeight = FontWeight.Medium)
            }
            Text("${destinations.size} PLACES", color = TripMuted, fontSize = 9.sp, letterSpacing = 1.sp)
        }
        Column(Modifier.padding(horizontal = 22.dp, vertical = 18.dp)) {
            Text("A journey takes shape one place at a time.", color = TripInk, fontSize = 22.sp, fontWeight = FontWeight.Light)
            Text("Your itinerary is stored on this device.", color = TripMuted, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = { showPicker = true },
                colors = ButtonDefaults.buttonColors(containerColor = TripInk),
                shape = RoundedCornerShape(3.dp)
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null)
                Spacer(Modifier.width(7.dp))
                Text("Add a destination")
            }
        }
        if (destinations.isEmpty()) {
            Column(Modifier.fillMaxWidth().padding(34.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Your itinerary is waiting.", color = TripInk, fontSize = 17.sp)
                Text("Add a place from the current curated collection.", color = TripMuted, fontSize = 12.sp)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(destinations, key = { it.id }) { place ->
                    Row(
                        Modifier.fillMaxWidth().background(TripPaper, RoundedCornerShape(4.dp)).padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AsyncImage(
                            model = place.image,
                            contentDescription = "Illustrative image of ${place.name}",
                            modifier = Modifier.size(76.dp, 82.dp),
                            contentScale = androidx.compose.ui.layout.ContentScale.Crop
                        )
                        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                            Text(place.region.uppercase(), color = TripAccent, fontSize = 8.sp, letterSpacing = 1.sp)
                            Text(place.name, color = TripInk, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            Text(place.japanese, color = TripMuted, fontSize = 11.sp)
                            Text(place.category, color = TripMuted, fontSize = 10.sp)
                        }
                        IconButton(onClick = { onRemovePlace(place) }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Remove ${place.name}", tint = TripMuted)
                        }
                    }
                }
            }
        }
    }

    if (showPicker) {
        val available = allPlaces.filterNot { candidate -> destinations.any { it.id == candidate.id } }
        AlertDialog(
            onDismissRequest = { showPicker = false },
            title = { Text("Add a place") },
            text = {
                if (available.isEmpty()) {
                    Text("All currently curated destinations are already in this journey.")
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                        items(available, key = { it.id }) { place ->
                            Column(
                                Modifier.fillMaxWidth().clickable {
                                    onAddPlace(place)
                                    showPicker = false
                                }.padding(vertical = 11.dp)
                            ) {
                                Text(place.name, color = TripInk, fontWeight = FontWeight.Medium)
                                Text("${place.japanese} · ${place.region}", color = TripMuted, fontSize = 11.sp)
                            }
                            HorizontalDivider(color = Color(0xFFE7E1D6))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPicker = false }) { Text("Close", color = TripAccent) }
            },
            containerColor = TripPaper
        )
    }
}
