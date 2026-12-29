package jp.komorebi.app

import android.os.Bundle
import android.animation.ValueAnimator
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage

private val Ink = Color(0xFF101820)
private val Ivory = Color(0xFFF5F1E8)
private val Vermilion = Color(0xFFD94F30)
private val Matcha = Color(0xFF66785F)
private val Muted = Color(0xFF858780)
private val Paper = Color(0xFFFFFDF8)

private object MotionTokens { const val revealMs = 720 }

internal data class Place(
    val id: String, val name: String, val japanese: String, val region: String,
    val category: String, val description: String, val image: String, val coordinates: String,
    val latitude: Double, val longitude: Double
)

private val places = listOf(
    Place("fushimi", "Fushimi Inari Taisha", "伏見稲荷大社", "Kyoto · Kansai", "Shrine",
        "A mountainside shrine known for its thousands of vermilion torii gates and forest paths.",
        "https://images.unsplash.com/photo-1478436127897-769e1b3f0f36?w=1200", "34.9671° N, 135.7727° E", 34.9671, 135.7727),
    Place("aoshima", "Aoshima Island", "青島", "Miyazaki · Kyushu", "Coast",
        "A small coastal island surrounded by wave-carved rock formations known as the Devil's Washboard.",
        "https://images.unsplash.com/photo-1500530855697-b586d89ba3ee?w=1200", "31.8024° N, 131.4748° E", 31.8024, 131.4748),
    Place("shirakawa", "Shirakawa-go", "白川郷", "Gifu · Chubu", "Village",
        "A mountain village celebrated for its traditional gassho-zukuri farmhouses.",
        "https://images.unsplash.com/photo-1493976040374-85c8e12f0c0e?w=1200", "36.2576° N, 136.9063° E", 36.2576, 136.9063),
    Place("arashiyama", "Arashiyama Bamboo Grove", "嵐山 竹林", "Kyoto · Kansai", "Nature",
        "A celebrated bamboo-lined walking route in the Arashiyama district of western Kyoto.",
        "https://images.unsplash.com/photo-1493976040374-85c8e12f0c0e?w=1200", "35.0170° N, 135.6710° E", 35.0170, 135.6710),
    Place("miyajima", "Miyajima", "宮島", "Hiroshima · Chugoku", "Island",
        "An island known for Itsukushima Shrine and its sea-facing torii gate.",
        "https://images.unsplash.com/photo-1528360983277-13d401cdc186?w=1200", "34.2960° N, 132.3197° E", 34.2960, 132.3197),
    Place("takachiho", "Takachiho Gorge", "高千穂峡", "Miyazaki · Kyushu", "Nature",
        "A dramatic gorge in northern Miyazaki, shaped by ancient volcanic activity.",
        "https://images.unsplash.com/photo-1470770841072-f978cf4d019e?w=1200", "32.7116° N, 131.3077° E", 32.7116, 131.3077)
)

private enum class Tab(val title: String) {
    Discover("Discover"), Explore("Explore"), Trips("Trips"), Saved("Saved"), Profile("Profile")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { KomorebiApp() }
    }
}

@Composable
private fun KomorebiApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("komorebi-local", 0) }
    val database = remember { jp.komorebi.app.data.KomorebiDatabase.get(context) }
    LaunchedEffect(database) {
        withContext(Dispatchers.IO) {
            jp.komorebi.app.data.LegacyPreferencesMigration.migrateIfNeeded(context, database)
        }
    }
    var saved by remember { mutableStateOf(prefs.getStringSet("saved", emptySet())?.toSet() ?: emptySet()) }
    var trips by remember { mutableStateOf(prefs.getStringSet("trips", emptySet())?.toSet() ?: emptySet()) }
    var tripPlaces by remember { mutableStateOf(prefs.getStringSet("trip-places", emptySet())?.toSet() ?: emptySet()) }
    var tab by remember { mutableStateOf(Tab.Discover) }
    var selected by remember { mutableStateOf<Place?>(null) }
    var selectedTrip by remember { mutableStateOf<String?>(null) }
    var query by remember { mutableStateOf("") }
    var dialog by remember { mutableStateOf(false) }
    var tripName by remember { mutableStateOf("") }

    fun toggleSaved(id: String) {
        val next = if (id in saved) saved - id else saved + id
        saved = next
        prefs.edit().putStringSet("saved", next).apply()
    }
    fun createTrip() {
        val normalizedName = tripName.trim().replace("|", "—").take(48)
        if (normalizedName.isNotEmpty()) {
            val next = trips + normalizedName
            trips = next
            prefs.edit().putStringSet("trips", next).apply()
            selectedTrip = normalizedName
            selected?.let { place ->
                val links = tripPlaces + "${normalizedName}|${place.id}"
                tripPlaces = links
                prefs.edit().putStringSet("trip-places", links).apply()
            }
        }
        tripName = ""
        dialog = false
    }

    MaterialTheme(colorScheme = lightColorScheme(
        primary = Vermilion, onPrimary = Color.White, background = Ivory,
        surface = Paper, onSurface = Ink, secondary = Matcha
    )) {
        Surface(Modifier.fillMaxSize(), color = Ivory) {
            if (selectedTrip != null) {
                val tripName = selectedTrip!!
                TripDetailScreen(
                    tripName = tripName,
                    destinations = places.filter { "${tripName}|${it.id}" in tripPlaces },
                    allPlaces = places,
                    onBack = { selectedTrip = null },
                    onAddPlace = { place ->
                        val next = tripPlaces + "${tripName}|${place.id}"
                        tripPlaces = next
                        prefs.edit().putStringSet("trip-places", next).apply()
                    },
                    onRemovePlace = { place ->
                        val next = tripPlaces - "${tripName}|${place.id}"
                        tripPlaces = next
                        prefs.edit().putStringSet("trip-places", next).apply()
                    }
                )
            } else if (selected != null) {
                PlaceDetail(
                    place = selected!!, saved = selected!!.id in saved,
                    onBack = { selected = null }, onSave = { toggleSaved(selected!!.id) },
                    onAddTrip = { dialog = true }
                )
            } else {
                Column(Modifier.fillMaxSize()) {
                    Box(Modifier.weight(1f)) {
                        when (tab) {
                            Tab.Discover -> DiscoverScreen(saved, query, { query = it }, { selected = it }, ::toggleSaved)
                            Tab.Explore -> ExploreScreen(query, { query = it }, { selected = it })
                            Tab.Trips -> TripsScreen(trips, tripPlaces, { dialog = true }, { selectedTrip = it })
                            Tab.Saved -> SavedScreen(saved, { selected = it }, ::toggleSaved)
                            Tab.Profile -> ProfileScreen()
                        }
                    }
                    NavigationBar(containerColor = Paper, tonalElevation = 0.dp) {
                        Tab.entries.forEach { item ->
                            val icon = when (item) {
                                Tab.Discover -> Icons.Outlined.Explore
                                Tab.Explore -> Icons.Outlined.Map
                                Tab.Trips -> Icons.Outlined.CalendarMonth
                                Tab.Saved -> Icons.Outlined.BookmarkBorder
                                Tab.Profile -> Icons.Outlined.PersonOutline
                            }
                            NavigationBarItem(
                                selected = tab == item, onClick = { tab = item },
                                icon = { Icon(icon, null) }, label = { Text(item.title, fontSize = 10.sp) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = Vermilion, selectedTextColor = Vermilion,
                                    indicatorColor = Color(0xFFF7E5DC), unselectedIconColor = Muted
                                )
                            )
                        }
                    }
                }
            }
        }
    }

    if (dialog) {
        AlertDialog(
            onDismissRequest = { dialog = false },
            title = { Text(if (selected == null) "Create a journey" else "Start a journey with this place", fontWeight = FontWeight.SemiBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(if (selected == null) "Give your Japan journey a name." else "This place will be added to your new journey.", color = Muted, fontSize = 13.sp)
                    OutlinedTextField(value = tripName, onValueChange = { tripName = it },
                        placeholder = { Text("e.g. Spring in Kyushu") }, singleLine = true)
                }
            },
            confirmButton = { TextButton(onClick = ::createTrip) { Text("Create", color = Vermilion) } },
            dismissButton = { TextButton(onClick = { dialog = false }) { Text("Cancel") } },
            containerColor = Paper
        )
    }
}

@Composable
private fun DiscoverScreen(
    saved: Set<String>, query: String, onQuery: (String) -> Unit,
    onOpen: (Place) -> Unit, onSave: (String) -> Unit
) {
    val searching = query.isNotBlank()
    val results = DestinationSearch.filter(places, query)

    LazyColumn(contentPadding = PaddingValues(bottom = 22.dp)) {
        item {
            Column(Modifier.padding(horizontal = 22.dp)) {
                Spacer(Modifier.height(22.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("K O M O R E B I", color = Ink, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.4.sp)
                        Text("JAPAN, MORE THAN A DESTINATION", color = Muted, fontSize = 8.sp, letterSpacing = 1.3.sp)
                    }
                    Box(Modifier.size(38.dp).clip(CircleShape).background(Color(0xFFE9E3D8)), contentAlignment = Alignment.Center) {
                        Text("木", color = Matcha, fontSize = 20.sp)
                    }
                }
                Spacer(Modifier.height(27.dp))
                Text("Find your own\nway through Japan.", color = Ink, fontSize = 34.sp,
                    lineHeight = 39.sp, fontWeight = FontWeight.Light, letterSpacing = (-1).sp)
                Spacer(Modifier.height(8.dp))
                Text("A living atlas of places, stories and moments.", color = Muted, fontSize = 13.sp)
                Spacer(Modifier.height(19.dp))
                SearchField(query, onQuery)
                if (!searching) {
                    Spacer(Modifier.height(23.dp))
                    Text("THE JOURNEY BEGINS", color = Vermilion, fontSize = 9.sp, letterSpacing = 1.8.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(10.dp))
                    CinematicHero(places[0], places[0].id in saved, { onOpen(places[0]) }, { onSave(places[0].id) })
                }
            }
        }
        if (searching) {
            item {
                SectionTitle("SEARCH RESULTS", "${results.size} places found")
            }
            if (results.isEmpty()) {
                item {
                    Column(Modifier.fillMaxWidth().padding(30.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("No places found.", color = Ink, fontSize = 17.sp)
                        Text("Try a destination, Japanese name or region.", color = Muted, fontSize = 12.sp)
                    }
                }
            } else {
                items(results, key = { it.id }) { place ->
                    PlaceRow(place, place.id in saved, onOpen, onSave)
                }
            }
        } else {
            item {
                SectionTitle("DISCOVER BY FEELING", "A different kind of itinerary")
                Row(Modifier.horizontalScroll(rememberScrollState()).padding(start = 22.dp), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    listOf("Quiet coastlines", "Ancient Japan", "Mountain air", "Hidden streets", "Island time").forEachIndexed { index, mood ->
                        Box(Modifier.clip(RoundedCornerShape(3.dp)).background(if (index % 2 == 0) Ink else Matcha)
                            .clickable { onOpen(places[(index + 1) % places.size]) }.padding(horizontal = 15.dp, vertical = 13.dp)) {
                            Text(mood, color = Color.White, fontSize = 12.sp)
                        }
                    }
                }
            }
            item { SectionTitle("SELECTED FOR YOU", "Places worth taking the long way for") }
            items(places.drop(1), key = { it.id }) { place -> PlaceRow(place, place.id in saved, onOpen, onSave) }
        }
        item {
            Text("KOMOREBI  ·  DISCOVER JAPAN BEYOND THE ORDINARY", color = Muted, fontSize = 8.sp,
                letterSpacing = 1.sp, modifier = Modifier.padding(22.dp))
        }
    }
}

@Composable
private fun CinematicHero(place: Place, saved: Boolean, onOpen: () -> Unit, onSave: () -> Unit) {
    val scale = if (ValueAnimator.areAnimatorsEnabled()) {
        val drift = rememberInfiniteTransition(label = "hero-camera-drift")
        val animatedScale by drift.animateFloat(
            initialValue = 1.02f,
            targetValue = 1.075f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 15000, easing = LinearEasing),
                repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
            ),
            label = "hero-image-scale"
        )
        animatedScale
    } else 1f
    var reveal by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { reveal = true }

    Box(
        Modifier.fillMaxWidth().height(390.dp).clip(RoundedCornerShape(4.dp))
            .clickable(onClick = onOpen)
    ) {
        AsyncImage(
            model = place.image,
            contentDescription = "Scenic view introducing ${place.name}",
            modifier = Modifier.fillMaxSize().graphicsLayer { scaleX = scale; scaleY = scale },
            contentScale = ContentScale.Crop
        )
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to Color(0x12000000),
                    0.38f to Color(0x08000000),
                    1f to Color(0xE6101820)
                )
            )
        )
        Column(Modifier.align(Alignment.TopStart).padding(18.dp)) {
            Text(
                "A PLACE TO BEGIN",
                color = Color.White.copy(alpha = .9f),
                fontSize = 9.sp,
                letterSpacing = 2.2.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
        AnimatedVisibility(
            visible = reveal,
            modifier = Modifier.align(Alignment.BottomStart),
            enter = fadeIn(tween(MotionTokens.revealMs, delayMillis = 220)) +
                slideInVertically(tween(MotionTokens.revealMs, delayMillis = 220)) { it / 5 }
        ) {
            Column(Modifier.fillMaxWidth().padding(start = 21.dp, end = 21.dp, bottom = 22.dp)) {
                Text(place.region.uppercase(), color = Color.White.copy(.78f), fontSize = 9.sp, letterSpacing = 2.sp)
                Spacer(Modifier.height(7.dp))
                Text(
                    "A thousand gates.\nA thousand stories.",
                    color = Color.White,
                    fontSize = 30.sp,
                    lineHeight = 34.sp,
                    fontWeight = FontWeight.Light,
                    letterSpacing = (-.7).sp
                )
                Spacer(Modifier.height(13.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("EXPLORE ${place.name.uppercase()}", color = Color.White, fontSize = 9.sp, letterSpacing = 1.3.sp)
                    Spacer(Modifier.width(8.dp))
                    Text("↗", color = Color.White, fontSize = 14.sp)
                }
            }
        }
        IconButton(
            onClick = onSave,
            modifier = Modifier.align(Alignment.TopEnd).padding(10.dp)
                .background(Color.Black.copy(.28f), CircleShape)
        ) {
            Icon(
                if (saved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                contentDescription = if (saved) "Remove saved place" else "Save place",
                tint = Color.White
            )
        }
    }
}

@Composable
private fun SearchField(value: String, onValue: (String) -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)).background(Color.White).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Filled.Search, null, tint = Muted, modifier = Modifier.size(19.dp))
        Spacer(Modifier.width(10.dp))
        BasicTextField(value, onValue, modifier = Modifier.weight(1f), singleLine = true,
            textStyle = androidx.compose.ui.text.TextStyle(color = Ink, fontSize = 13.sp),
            decorationBox = { inner ->
                if (value.isEmpty()) Text("Search places, regions, experiences…", color = Muted, fontSize = 13.sp)
                inner()
            })
    }
}

@Composable
private fun SectionTitle(kicker: String, title: String) {
    Column(Modifier.padding(start = 22.dp, end = 22.dp, top = 25.dp, bottom = 13.dp)) {
        Text(kicker, color = Vermilion, fontSize = 9.sp, letterSpacing = 1.7.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(5.dp))
        Text(title, color = Ink, fontSize = 20.sp, fontWeight = FontWeight.Light)
    }
}

@Composable
private fun PlaceRow(place: Place, saved: Boolean, onOpen: (Place) -> Unit, onSave: (String) -> Unit) {
    Row(Modifier.fillMaxWidth().clickable { onOpen(place) }.padding(horizontal = 22.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically) {
        AsyncImage(place.image, place.name, Modifier.width(108.dp).height(102.dp).clip(RoundedCornerShape(3.dp)), contentScale = ContentScale.Crop)
        Column(Modifier.weight(1f).padding(start = 13.dp, end = 3.dp)) {
            Text(place.region.uppercase(), color = Muted, fontSize = 8.sp, letterSpacing = 1.sp)
            Spacer(Modifier.height(4.dp))
            Text(place.name, color = Ink, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(place.japanese, color = Matcha, fontSize = 12.sp)
            Spacer(Modifier.height(4.dp))
            Text(place.category.uppercase(), color = Vermilion, fontSize = 8.sp, letterSpacing = 1.sp)
        }
        IconButton(onClick = { onSave(place.id) }) {
            Icon(if (saved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder, null, tint = if (saved) Vermilion else Muted)
        }
    }
}

@Composable
private fun ExploreScreen(query: String, onQuery: (String) -> Unit, onOpen: (Place) -> Unit) {
    var category by remember { mutableStateOf("All") }
    val categories = listOf("All", "Nature", "Shrine", "Village", "Island", "Coast")
    val results = DestinationSearch.filter(places, query, category)
    Column(Modifier.fillMaxSize()) {
        Column(Modifier.padding(horizontal = 20.dp).padding(top = 18.dp, bottom = 10.dp)) {
            Text("THE JAPAN ATLAS", color = Vermilion, fontSize = 9.sp, letterSpacing = 1.8.sp, fontWeight = FontWeight.Bold)
            Text("Explore by geography.", color = Ink, fontSize = 27.sp, fontWeight = FontWeight.Light)
            Spacer(Modifier.height(12.dp))
            SearchField(query, onQuery)
            Spacer(Modifier.height(8.dp))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                categories.forEach { item ->
                    FilterChip(
                        selected = category == item,
                        onClick = { category = item },
                        label = { Text(item, fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Ink,
                            selectedLabelColor = Color.White,
                            containerColor = Paper,
                            labelColor = Muted
                        )
                    )
                }
            }
        }
        JapanAtlasMap(
            visiblePlaces = results,
            onPlaceSelected = {},
            onOpenPlace = onOpen,
            modifier = Modifier.weight(1f).fillMaxWidth()
        )
    }
}

@Composable
private fun PlaceDetail(place: Place, saved: Boolean, onBack: () -> Unit, onSave: () -> Unit, onAddTrip: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxWidth().height(365.dp)) {
            AsyncImage(place.image, place.name, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0x55000000), Color.Transparent, Color(0xDD101820)))))
            IconButton(onClick = onBack, modifier = Modifier.align(Alignment.TopStart).padding(12.dp).background(Color.Black.copy(.25f), CircleShape)) {
                Icon(Icons.Filled.ArrowBack, null, tint = Color.White)
            }
            IconButton(onClick = onSave, modifier = Modifier.align(Alignment.TopEnd).padding(12.dp).background(Color.Black.copy(.25f), CircleShape)) {
                Icon(if (saved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder, null, tint = Color.White)
            }
            Column(Modifier.align(Alignment.BottomStart).padding(23.dp)) {
                Text(place.region.uppercase(), color = Color.White.copy(.8f), fontSize = 9.sp, letterSpacing = 2.sp)
                Text(place.name, color = Color.White, fontSize = 30.sp, lineHeight = 35.sp, fontWeight = FontWeight.Light)
                Text(place.japanese, color = Color.White.copy(.9f), fontSize = 17.sp)
            }
        }
        Column(Modifier.weight(1f).padding(horizontal = 22.dp).padding(top = 22.dp)) {
            Text(place.category.uppercase(), color = Vermilion, fontSize = 9.sp, letterSpacing = 1.5.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            Text(place.description, color = Ink, fontSize = 16.sp, lineHeight = 25.sp)
            Spacer(Modifier.height(20.dp))
            Text("LOCATION", color = Muted, fontSize = 9.sp, letterSpacing = 1.4.sp)
            Text(place.coordinates, color = Ink, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
            Spacer(Modifier.height(15.dp))
            Text("Illustrative Unsplash photography. Check official sources for current access, opening hours and transport information.",
                color = Muted, fontSize = 11.sp, lineHeight = 17.sp)
        }
        Row(Modifier.fillMaxWidth().background(Paper).padding(15.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = onSave, modifier = Modifier.weight(1f), shape = RoundedCornerShape(3.dp)) {
                Icon(if (saved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder, null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(5.dp)); Text(if (saved) "Saved" else "Save place")
            }
            Button(onClick = onAddTrip, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = Vermilion), shape = RoundedCornerShape(3.dp)) {
                Text("Add to trip")
            }
        }
    }
}

@Composable
private fun SavedScreen(saved: Set<String>, onOpen: (Place) -> Unit, onSave: (String) -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Column(Modifier.padding(22.dp)) {
            Text("YOUR COLLECTION", color = Vermilion, fontSize = 9.sp, letterSpacing = 1.6.sp, fontWeight = FontWeight.Bold)
            Text("Places to remember.", color = Ink, fontSize = 28.sp, fontWeight = FontWeight.Light)
            Text("${saved.size} saved places", color = Muted, fontSize = 12.sp)
        }
        val selected = places.filter { it.id in saved }
        if (selected.isEmpty()) {
            Column(Modifier.fillMaxWidth().padding(34.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Outlined.BookmarkBorder, null, tint = Matcha, modifier = Modifier.size(40.dp))
                Spacer(Modifier.height(12.dp))
                Text("Your Japan story starts here.", color = Ink, fontSize = 17.sp)
                Text("Save places as you discover them.", color = Muted, fontSize = 12.sp)
            }
        } else LazyColumn { items(selected, key = { it.id }) { PlaceRow(it, true, onOpen, onSave) } }
    }
}

@Composable
private fun TripsScreen(trips: Set<String>, tripPlaces: Set<String>, onCreate: () -> Unit, onOpen: (String) -> Unit) {
    Column(Modifier.fillMaxSize().padding(22.dp)) {
        Text("YOUR JOURNEYS", color = Vermilion, fontSize = 9.sp, letterSpacing = 1.6.sp, fontWeight = FontWeight.Bold)
        Text("The art of getting there.", color = Ink, fontSize = 28.sp, fontWeight = FontWeight.Light)
        Spacer(Modifier.height(20.dp))
        Button(onClick = onCreate, colors = ButtonDefaults.buttonColors(containerColor = Ink), shape = RoundedCornerShape(3.dp)) {
            Icon(Icons.Outlined.Add, null); Spacer(Modifier.width(8.dp)); Text("Create a journey")
        }
        Spacer(Modifier.height(20.dp))
        if (trips.isEmpty()) Text("Your next adventure is waiting.", color = Muted, fontSize = 13.sp)
        else trips.sorted().forEach { name ->
            Row(Modifier.fillMaxWidth().clickable { onOpen(name) }.padding(vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(46.dp).background(Color(0xFFE5E9DF), RoundedCornerShape(3.dp)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.Explore, null, tint = Matcha)
                }
                Column(Modifier.padding(start = 13.dp)) {
                    Text(name, color = Ink, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    Text("${tripPlaces.count { it.startsWith("$name|") }} destinations added", color = Muted, fontSize = 11.sp)
                }
            }
            HorizontalDivider(color = Color(0xFFE7E1D6))
        }
    }
}

@Composable
private fun ProfileScreen() {
    Column(Modifier.fillMaxSize().padding(22.dp)) {
        Text("KOMOREBI", color = Ink, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
        Spacer(Modifier.height(26.dp))
        Text("Travel with intention.", color = Ink, fontSize = 29.sp, fontWeight = FontWeight.Light)
        Text("Your preferences and travel settings will live here.", color = Muted, fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp))
        Spacer(Modifier.height(25.dp))
        listOf("Language · English", "Travel interests", "Accessibility", "Privacy & data", "About KOMOREBI").forEach { label ->
            Row(Modifier.fillMaxWidth().padding(vertical = 17.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(label, color = Ink, fontSize = 14.sp, modifier = Modifier.weight(1f))
                Icon(Icons.Outlined.ChevronRight, null, tint = Muted)
            }
            HorizontalDivider(color = Color(0xFFE7E1D6))
        }
        Spacer(Modifier.height(22.dp))
        Text("VERSION 0.1.0 · ANDROID FOUNDATION", color = Muted, fontSize = 9.sp, letterSpacing = 1.sp)
    }
}
