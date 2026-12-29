package jp.komorebi.app

import android.os.Bundle
import android.content.Intent
import android.net.Uri
import android.Manifest
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.animation.ValueAnimator
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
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
import jp.komorebi.app.data.OsmPlace
import jp.komorebi.app.data.OpenStreetMapRepository
import jp.komorebi.app.data.CurrentWeather
import jp.komorebi.app.data.OpenMeteoRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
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
private val Ivory = Color(0xFFF2F0EE)
private val Vermilion = Color(0xFFF05A32)
private val Matcha = Color(0xFF66785F)
private val Muted = Color(0xFF858780)
private val Paper = Color(0xFFFFFFFF)
private val Peach = Color(0xFFFFE6DA)
private val SoftGrey = Color(0xFFEDEDEC)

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
    LazyColumn(contentPadding = PaddingValues(bottom = 28.dp)) {
        item {
            Column(Modifier.padding(horizontal = 18.dp)) {
                Spacer(Modifier.height(18.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("K O M O R E B I", color = Ink, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.2.sp)
                        Text("DISCOVER JAPAN BEYOND THE ORDINARY", color = Muted, fontSize = 8.sp, letterSpacing = 1.sp)
                    }
                    Box(Modifier.size(42.dp).clip(CircleShape).background(Color.White), contentAlignment = Alignment.Center) {
                        Text("木", color = Vermilion, fontSize = 21.sp)
                    }
                }
                Spacer(Modifier.height(17.dp))
                if (!searching) {
                    WelcomeHero(
                        onExplore = { onOpen(places[0]) },
                        onSearch = { onQuery("Kyoto") }
                    )
                    Spacer(Modifier.height(15.dp))
                    SummaryCard(savedCount = saved.size, destinationCount = places.size)
                    Spacer(Modifier.height(24.dp))
                    Text("Explore by mood", color = Ink, fontSize = 21.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(11.dp))
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Quiet coast", "Ancient Japan", "Mountain air", "Hidden streets", "Island time").forEachIndexed { index, mood ->
                            val chipColors = listOf(Peach, Color(0xFFF4E3E6), SoftGrey, Color(0xFFE5EBDD), Color(0xFFFFEBD7))
                            Box(Modifier.clip(CircleShape).background(chipColors[index])
                                .clickable { onOpen(places[(index + 1) % places.size]) }
                                .padding(horizontal = 15.dp, vertical = 10.dp)) {
                                Text(mood, color = Ink, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(20.dp))
                SearchField(query, onQuery)
            }
        }
        if (searching) {
            item { SectionTitle("SEARCH RESULTS", "${results.size} matching destinations") }
            if (results.isEmpty()) item { EmptySearchState() }
            else items(results, key = { it.id }) { place -> PlaceRow(place, place.id in saved, onOpen, onSave) }
        } else {
            item { SectionTitle("HIDDEN JAPAN", "Take the road less travelled") }
            items(places.drop(1), key = { it.id }) { place -> EditorialPlaceCard(place, place.id in saved, onOpen, onSave) }
        }
        item {
            Text("KOMOREBI  ·  A LIVING ATLAS OF JAPAN", color = Muted, fontSize = 8.sp,
                letterSpacing = 1.sp, modifier = Modifier.padding(22.dp))
        }
    }
}

@Composable
private fun WelcomeHero(onExplore: () -> Unit, onSearch: () -> Unit) {
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(32.dp))
        .background(Brush.linearGradient(listOf(Color(0xFFFFB38B), Color(0xFFFF5A32), Color(0xFFCC3829))))
        .clickable(onClick = onExplore).padding(horizontal = 22.dp, vertical = 22.dp)) {
        Column {
            Text("YOUR JAPAN STORY STARTS HERE", color = Color.White.copy(.88f), fontSize = 9.sp, letterSpacing = 1.5.sp)
            Spacer(Modifier.height(12.dp))
            Text("Find your own\nway through Japan.", color = Color.White, fontSize = 31.sp, lineHeight = 35.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(14.dp))
            Row(Modifier.clip(CircleShape).background(Color.White.copy(.22f)).padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Text("Explore places, stories & hidden gems", color = Color.White, fontSize = 10.sp)
                Spacer(Modifier.width(7.dp))
                Text("↗", color = Color.White, fontSize = 14.sp)
            }
            Spacer(Modifier.height(20.dp))
            Button(onClick = onSearch, colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Ink),
                shape = CircleShape, contentPadding = PaddingValues(horizontal = 18.dp, vertical = 11.dp)) {
                Text("Start exploring  →", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        Box(Modifier.align(Alignment.TopEnd).size(96.dp).clip(CircleShape).background(Color.White.copy(.10f)))
        Text("日本", Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = 7.dp),
            color = Color.White.copy(.17f), fontSize = 60.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun SummaryCard(savedCount: Int, destinationCount: Int) {
    Row(Modifier.fillMaxWidth().offset(y = (-2).dp).clip(RoundedCornerShape(26.dp))
        .background(Color.White).padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(42.dp).clip(CircleShape).background(Peach), contentAlignment = Alignment.Center) {
            Icon(Icons.Outlined.Explore, null, tint = Vermilion)
        }
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Text("Your journey, your pace", color = Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Text("$savedCount saved · $destinationCount curated places in this build", color = Muted, fontSize = 10.sp)
        }
        Icon(Icons.Outlined.ChevronRight, null, tint = Muted)
    }
}

@Composable
private fun EmptySearchState() {
    Column(Modifier.fillMaxWidth().padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("No matching destinations yet", color = Ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        Text("Try a place name, Japanese name or region.", color = Muted, fontSize = 12.sp)
    }
}

@Composable
private fun EditorialPlaceCard(place: Place, saved: Boolean, onOpen: (Place) -> Unit, onSave: (String) -> Unit) {
    Box(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 7.dp)
        .height(218.dp).clip(RoundedCornerShape(28.dp)).clickable { onOpen(place) }) {
        AsyncImage(place.image, place.name, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC111111)))))
        Box(Modifier.align(Alignment.TopStart).padding(13.dp).clip(CircleShape).background(Color.White.copy(.92f))
            .padding(horizontal = 12.dp, vertical = 7.dp)) {
            Text(place.category, color = Ink, fontSize = 10.sp, fontWeight = FontWeight.Medium)
        }
        IconButton(onClick = { onSave(place.id) }, modifier = Modifier.align(Alignment.TopEnd).padding(7.dp)
            .background(Color.White.copy(.92f), CircleShape)) {
            Icon(if (saved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder, null, tint = if (saved) Vermilion else Ink)
        }
        Column(Modifier.align(Alignment.BottomStart).padding(18.dp)) {
            Text(place.region, color = Color.White.copy(.82f), fontSize = 10.sp)
            Text(place.name, color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.SemiBold)
            Text(place.japanese, color = Color.White.copy(.9f), fontSize = 12.sp)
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
        Modifier.fillMaxWidth().height(390.dp).clip(RoundedCornerShape(30.dp))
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
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Color.White).padding(16.dp),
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
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Color.White).clickable { onOpen(place) }.padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically) {
        AsyncImage(place.image, place.name, Modifier.width(104.dp).height(100.dp).clip(RoundedCornerShape(18.dp)), contentScale = ContentScale.Crop)
        Column(Modifier.weight(1f).padding(start = 13.dp, end = 3.dp)) {
            Text(place.region.uppercase(), color = Muted, fontSize = 8.sp, letterSpacing = 1.sp)
            Spacer(Modifier.height(4.dp))
            Text(place.name, color = Ink, fontSize = 15.sp, fontWeight = FontWeight.Medium, )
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
    var viewMode by remember { mutableStateOf("Map") }
    var osmResults by remember { mutableStateOf<List<OsmPlace>>(emptyList()) }
    var osmLoading by remember { mutableStateOf(false) }
    var osmError by remember { mutableStateOf<String?>(null) }
    var osmSearched by remember { mutableStateOf(false) }
    var nearbyResults by remember { mutableStateOf<List<OsmPlace>>(emptyList()) }
    var nearbyLoading by remember { mutableStateOf(false) }
    var nearbyError by remember { mutableStateOf<String?>(null) }
    var nearbyRadius by remember { mutableIntStateOf(3000) }
    var userLocation by remember { mutableStateOf<Location?>(null) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val categories = listOf("All", "Nature", "Shrine", "Village", "Island", "Coast")
    val results = DestinationSearch.filter(places, query, category)

    fun fetchNearby(location: Location) {
        userLocation = location
        nearbyLoading = true
        nearbyError = null
        scope.launch {
            try { nearbyResults = OpenStreetMapRepository.nearby(location.latitude, location.longitude, nearbyRadius) }
            catch (error: Exception) { nearbyError = error.message ?: "Nearby OpenStreetMap data is temporarily unavailable." }
            finally { nearbyLoading = false }
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        if (grants.values.any { it }) {
            val manager = context.getSystemService(android.content.Context.LOCATION_SERVICE) as LocationManager
            val location = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
                .filter { provider -> try { manager.isProviderEnabled(provider) } catch (_: Exception) { false } }
                .mapNotNull { provider -> try { manager.getLastKnownLocation(provider) } catch (_: SecurityException) { null } }
                .maxByOrNull { it.time }
            if (location == null) nearbyError = "No recent device location is available. Turn on location and try again."
            else fetchNearby(location)
        } else nearbyError = "Location permission was denied. You can still search OpenStreetMap by name."
    }

    fun requestNearby() {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!fine && !coarse) {
            locationPermissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
            return
        }
        val manager = context.getSystemService(android.content.Context.LOCATION_SERVICE) as LocationManager
        val location = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
            .filter { provider -> try { manager.isProviderEnabled(provider) } catch (_: Exception) { false } }
            .mapNotNull { provider -> try { manager.getLastKnownLocation(provider) } catch (_: SecurityException) { null } }
            .maxByOrNull { it.time }
        if (location == null) nearbyError = "No recent device location is available. Turn on location and try again."
        else fetchNearby(location)
    }

    fun searchOpenStreetMap() {
        if (query.trim().length < 2) {
            osmError = "Enter at least two characters to search OpenStreetMap."
            return
        }
        osmLoading = true
        osmError = null
        osmSearched = true
        scope.launch {
            try {
                osmResults = OpenStreetMapRepository.search(query)
            } catch (error: Exception) {
                osmError = error.message ?: "OpenStreetMap search is temporarily unavailable."
            } finally {
                osmLoading = false
            }
        }
    }

    Column(Modifier.fillMaxSize()) {
        Column(Modifier.padding(horizontal = 18.dp).padding(top = 16.dp, bottom = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("THE JAPAN ATLAS", color = Vermilion, fontSize = 9.sp, letterSpacing = 1.8.sp, fontWeight = FontWeight.Bold)
                    Text("Explore nearby & beyond.", color = Ink, fontSize = 25.sp, fontWeight = FontWeight.SemiBold)
                }
                Row(Modifier.clip(CircleShape).background(Color.White).padding(4.dp)) {
                    listOf("Map", "List", "OSM", "Nearby").forEach { mode ->
                        Box(Modifier.clip(CircleShape)
                            .background(if (viewMode == mode) Ink else Color.Transparent)
                            .clickable { viewMode = mode }
                            .padding(horizontal = 11.dp, vertical = 9.dp)) {
                            Text(mode, color = if (viewMode == mode) Color.White else Muted, fontSize = 10.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }
            Spacer(Modifier.height(11.dp))
            SearchField(query, onQuery)
            if (viewMode != "OSM" && viewMode != "Nearby") {
                Spacer(Modifier.height(7.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    categories.forEach { item ->
                        FilterChip(
                            selected = category == item,
                            onClick = { category = item },
                            label = { Text(item, fontSize = 11.sp) },
                            shape = CircleShape,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Peach, selectedLabelColor = Ink,
                                containerColor = Color.White, labelColor = Muted
                            )
                        )
                    }
                }
            } else {
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = ::searchOpenStreetMap,
                    enabled = !osmLoading,
                    modifier = Modifier.fillMaxWidth(),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = Ink)
                ) {
                    Text(if (osmLoading) "Searching OpenStreetMap…" else "Search live OpenStreetMap  ↗")
                }
                Text("Live community-mapped results for Japan. Coverage and place details vary.", color = Muted, fontSize = 10.sp,
                    modifier = Modifier.padding(top = 5.dp))
            } else {
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(3000, 10000, 25000).forEach { radius ->
                        FilterChip(selected = nearbyRadius == radius, onClick = { nearbyRadius = radius },
                            label = { Text("${radius / 1000} km", fontSize = 10.sp) }, shape = CircleShape)
                    }
                }
                Button(onClick = ::requestNearby, enabled = !nearbyLoading, modifier = Modifier.fillMaxWidth(),
                    shape = CircleShape, colors = ButtonDefaults.buttonColors(containerColor = Ink)) {
                    Text(if (nearbyLoading) "Loading nearby places…" else "Use my location · Find nearby")
                }
                Text("Uses your device's last known location. Location is accessed only after permission.",
                    color = Muted, fontSize = 9.sp, modifier = Modifier.padding(top = 4.dp))
            }
        }
        when (viewMode) {
            "Map" -> JapanAtlasMap(
                visiblePlaces = results, onPlaceSelected = {}, onOpenPlace = onOpen,
                modifier = Modifier.weight(1f).fillMaxWidth()
            )
            "List" -> if (results.isEmpty()) EmptySearchState() else LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 5.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                items(results, key = { it.id }) { place -> PlaceRow(place, false, onOpen) { } }
            }
            "Nearby" -> {
                when {
                    nearbyError != null -> Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Nearby search unavailable", color = Ink, fontWeight = FontWeight.SemiBold)
                        Text(nearbyError!!, color = Muted, fontSize = 12.sp)
                        TextButton(onClick = ::requestNearby) { Text("Retry", color = Vermilion) }
                    }
                    nearbyLoading -> Column(Modifier.fillMaxWidth().padding(30.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = Vermilion)
                        Text("Loading live places near your location…", color = Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 10.dp))
                    }
                    userLocation == null -> Column(Modifier.fillMaxWidth().padding(26.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Discover places around you", color = Ink, fontWeight = FontWeight.SemiBold)
                        Text("Grant location access and tap the button above.", color = Muted, fontSize = 12.sp)
                    }
                    nearbyResults.isEmpty() -> Column(Modifier.fillMaxWidth().padding(26.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("No mapped places returned in this radius.", color = Ink, fontWeight = FontWeight.SemiBold)
                        Text("Try a larger radius or refresh. OpenStreetMap coverage varies by area.", color = Muted, fontSize = 12.sp)
                    }
                    else -> LazyColumn(
                        modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(nearbyResults, key = { it.id }) { place ->
                            OsmPlaceRow(place) {
                                val uri = Uri.parse("geo:${place.latitude},${place.longitude}?q=${place.latitude},${place.longitude}(${Uri.encode(place.name)})")
                                context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                            }
                        }
                        item { Text("Data © OpenStreetMap contributors · ODbL", color = Muted, fontSize = 9.sp, modifier = Modifier.padding(10.dp)) }
                    }
                }
            }
            else -> {
                if (osmError != null) {
                    Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("OpenStreetMap search failed", color = Ink, fontWeight = FontWeight.SemiBold)
                        Text(osmError!!, color = Muted, fontSize = 12.sp)
                        TextButton(onClick = ::searchOpenStreetMap) { Text("Retry", color = Vermilion) }
                    }
                } else if (osmLoading) {
                    Column(Modifier.fillMaxWidth().padding(30.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = Vermilion)
                        Text("Searching live OpenStreetMap data…", color = Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 10.dp))
                    }
                } else if (osmSearched && osmResults.isEmpty()) {
                    Column(Modifier.fillMaxWidth().padding(26.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("No OpenStreetMap results for this search.", color = Ink, fontWeight = FontWeight.SemiBold)
                        Text("Try a broader term or another spelling.", color = Muted, fontSize = 12.sp)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(osmResults, key = { it.id }) { place ->
                            OsmPlaceRow(place) {
                                val uri = Uri.parse("geo:${place.latitude},${place.longitude}?q=${place.latitude},${place.longitude}(${Uri.encode(place.name)})")
                                context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                            }
                        }
                        item {
                            Text("Data © OpenStreetMap contributors · ODbL", color = Muted, fontSize = 9.sp,
                                modifier = Modifier.padding(10.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OsmPlaceRow(place: OsmPlace, onDirections: () -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Color.White).padding(15.dp)) {
        Text(place.category.uppercase(), color = Vermilion, fontSize = 9.sp, letterSpacing = 1.sp)
        Spacer(Modifier.height(4.dp))
        Text(place.name, color = Ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        place.address?.let { Text(it, color = Muted, fontSize = 11.sp, lineHeight = 16.sp) }
        place.openingHours?.let { Text("OSM opening-hours tag: $it", color = Muted, fontSize = 10.sp) }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("OSM · ${place.latitude}, ${place.longitude}", color = Muted, fontSize = 9.sp, modifier = Modifier.weight(1f))
            TextButton(onClick = onDirections) { Text("Directions ↗", color = Vermilion) }
        }
    }
}

@Composable
private fun PlaceDetail(place: Place, saved: Boolean, onBack: () -> Unit, onSave: () -> Unit, onAddTrip: () -> Unit) {
    var weather by remember(place.id) { mutableStateOf<CurrentWeather?>(null) }
    var weatherError by remember(place.id) { mutableStateOf<String?>(null) }
    var weatherLoading by remember(place.id) { mutableStateOf(true) }
    LaunchedEffect(place.id) {
        weatherLoading = true
        weatherError = null
        try { weather = OpenMeteoRepository.current(place.latitude, place.longitude) }
        catch (error: Exception) { weatherError = error.message ?: "Weather is currently unavailable." }
        finally { weatherLoading = false }
    }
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
            Spacer(Modifier.height(18.dp))
            Text("CURRENT WEATHER", color = Muted, fontSize = 9.sp, letterSpacing = 1.4.sp)
            Spacer(Modifier.height(8.dp))
            when {
                weatherLoading -> Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = Vermilion)
                    Text("Loading live weather…", color = Muted, fontSize = 11.sp, modifier = Modifier.padding(start = 9.dp))
                }
                weatherError != null -> Text("Weather unavailable: $weatherError", color = Muted, fontSize = 11.sp)
                weather != null -> Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color.White).padding(15.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Text("${weather!!.temperatureCelsius}°C", color = Ink, fontSize = 26.sp, fontWeight = FontWeight.SemiBold)
                    Column(Modifier.padding(start = 14.dp)) {
                        Text(weatherDescription(weather!!.weatherCode), color = Ink, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        Text(listOfNotNull(weather!!.relativeHumidityPercent?.let { "Humidity $it%" },
                            weather!!.windSpeedKmh?.let { "Wind $it km/h" }).joinToString(" · "),
                            color = Muted, fontSize = 10.sp)
                        weather!!.observedAt?.let { Text("Observed $it · Open-Meteo", color = Muted, fontSize = 9.sp) }
                    }
                }
            }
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
        Text("VERSION 0.2.0 · ANDROID FOUNDATION", color = Muted, fontSize = 9.sp, letterSpacing = 1.sp)
    }
}


private fun weatherDescription(code: Int): String = when (code) {
    0 -> "Clear sky"
    1 -> "Mainly clear"
    2 -> "Partly cloudy"
    3 -> "Overcast"
    45, 48 -> "Fog"
    51, 53, 55 -> "Drizzle"
    56, 57 -> "Freezing drizzle"
    61, 63, 65 -> "Rain"
    66, 67 -> "Freezing rain"
    71, 73, 75, 77 -> "Snow"
    80, 81, 82 -> "Rain showers"
    85, 86 -> "Snow showers"
    95 -> "Thunderstorm"
    96, 99 -> "Thunderstorm with hail"
    else -> "Weather code $code"
}
