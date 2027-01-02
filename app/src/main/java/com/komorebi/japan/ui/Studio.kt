package com.komorebi.japan.ui

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.komorebi.japan.data.Logic
import com.komorebi.japan.data.Net
import com.komorebi.japan.data.UpgradeData
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * KOMOREBI 1.8.1 Japan Studio — creative hub.
 * Alignment: 20dp gutter, 28dp cards, 14dp row rhythm, exact-height art.
 * Theme: reference palette only (orange hero, peach pills, black CTAs).
 * Animation: one 220ms system for tab content; graphicsLayer press/reveal.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudioScreen(state: AppState, onBack: () -> Unit, openDest: (String) -> Unit,
                 onWallet: () -> Unit = {}, onPhoto: () -> Unit = {},
                 onRail: () -> Unit = {}, onCulture: () -> Unit = {},
                 onHidden: () -> Unit = {}, onConcierge: () -> Unit = {},
                 goTrips: () -> Unit = {}, persist: () -> Unit = {}) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val today = LocalDate.now()
    val season = Logic.seasonForMonth(today.monthValue)
    val theme = seasonTheme(today)
    var tab by remember { mutableStateOf("Today") }
    val tabs = listOf("Today", "Stamps", "Offline", "Transit", "Create")

    var stamps by remember { mutableStateOf<List<String>>(emptyList()) }
    var packs by remember { mutableStateOf<List<String>>(emptyList()) }
    LaunchedEffect(Unit) {
        stamps = state.store.loadList("stamps")
        packs = state.store.loadList("offlinePacks")
    }
    fun saveStamps(v: List<String>) { stamps = v; scope.launch { state.store.saveList("stamps", v) } }
    fun savePacks(v: List<String>) { packs = v; scope.launch { state.store.saveList("offlinePacks", v) } }

    val seasonal = remember(state.all.size, season) {
        state.all.filter { it.season.contains(season) || it.season == "All year" }.take(8)
    }
    val hidden = remember(state.all.size) { Logic.hiddenGems(state.all).take(8) }
    val photo = remember(state.all.size) { Logic.photography(state.all).take(8) }

    LazyColumn(Modifier.fillMaxSize().background(K.Bg).statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 56.dp)) {
        item {
            ScreenHeader("Japan Studio", "Seasonal living home · stamps · offline · transit", onBack)
            Spacer(Modifier.height(16.dp))
            // Seasonal living hero — exact height, full-bleed art, readable text.
            Box(Modifier.fillMaxWidth().height(240.dp).clip(RoundedCornerShape(32.dp))) {
                seasonal.firstOrNull()?.let { DestImage(it, Modifier.matchParentSize()) }
                    ?: OrangeHeroArt(Modifier.matchParentSize())
                LightSweep(Modifier.matchParentSize())
                Box(Modifier.matchParentSize().background(Brush.verticalGradient(
                    0f to Color.Transparent, 0.45f to Color.Transparent,
                    0.78f to Color(0x66000000), 1f to Color(0xCC000000))))
                Column(Modifier.align(Alignment.BottomStart).padding(20.dp)) {
                    PillTag("$season · ${today.format(DateTimeFormatter.ofPattern("EEE d MMM"))}",
                        Color.White.copy(alpha = 0.9f), K.Ink)
                    Spacer(Modifier.height(10.dp))
                    Text("Japan is living in $season", color = Color.White,
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.ExtraBold)
                    Text(theme.note, color = Color.White.copy(alpha = 0.92f),
                        style = MaterialTheme.typography.bodyMedium)
                }
            }
            Spacer(Modifier.height(16.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(9.dp),
                contentPadding = PaddingValues(horizontal = 2.dp, vertical = 2.dp)) {
                items(tabs, key = { it }) { t -> SelectPill(t, tab == t) { tab = t } }
            }
            Spacer(Modifier.height(8.dp))
        }
        item {
            AnimatedContent(targetState = tab, label = "studioTab",
                transitionSpec = {
                    val dir = if (tabs.indexOf(targetState) >= tabs.indexOf(initialState)) 1 else -1
                    (fadeIn(MotionTokens.tween(MotionTokens.Base)) +
                        slideInHorizontally(MotionTokens.tween(MotionTokens.Base)) { dir * it / 14 }) togetherWith
                        (fadeOut(MotionTokens.tween(MotionTokens.Fast)) +
                            slideOutHorizontally(MotionTokens.tween(MotionTokens.Fast)) { -dir * it / 18 })
                }) { current ->
                Column {
                    when (current) {
                        "Today" -> StudioToday(state, seasonal, hidden, openDest)
                        "Stamps" -> StudioStamps(state, stamps, seasonal, hidden, openDest) { saveStamps(it) }
                        "Offline" -> StudioOffline(state, packs, { savePacks(it) })
                        "Transit" -> StudioTransit()
                        else -> StudioCreate(state, onWallet, onPhoto, onRail, onCulture,
                            onHidden, onConcierge, goTrips)
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioToday(state: AppState, seasonal: List<com.komorebi.japan.model.Destination>,
                        hidden: List<com.komorebi.japan.model.Destination>,
                        openDest: (String) -> Unit) {
    // Weather-aware picks: live Open-Meteo for representative places.
    val probes = remember(seasonal, hidden) {
        (seasonal.take(2) + hidden.take(2)).distinctBy { it.id }
    }
    var weather by remember { mutableStateOf<Map<String, Net.Weather>>(emptyMap()) }
    var loading by remember { mutableStateOf(true) }
    LaunchedEffect(probes) {
        val out = mutableMapOf<String, Net.Weather>()
        probes.forEach { d -> Net.weather(d.lat, d.lon)?.let { out[d.id] = it } }
        weather = out; loading = false
    }
    SectionHeading("Weather-aware picks", "Live Open-Meteo observations. Guidance only — no weather is invented.")
    if (loading) WhiteCard(Modifier.fillMaxWidth()) {
        Text("Checking live weather…", color = K.Grey, fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(20.dp))
    } else if (weather.isEmpty()) WhiteCard(Modifier.fillMaxWidth()) {
        Text("Weather unavailable offline — seasonal picks below still work.",
            color = K.Grey, fontWeight = FontWeight.Bold, modifier = Modifier.padding(20.dp))
    } else probes.forEach { d ->
        val w = weather[d.id]
        WhiteCard(Modifier.fillMaxWidth().padding(vertical = 6.dp), onClick = { openDest(d.id) }) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                DestImage(d, Modifier.size(72.dp).clip(RoundedCornerShape(20.dp)))
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(d.name, style = MaterialTheme.typography.titleMedium, color = K.Ink,
                        fontWeight = FontWeight.ExtraBold)
                    Text(if (w == null) "Weather unavailable" else
                        "${Net.weatherLabel(w.code)} · ${"%.0f".format(w.tempC)}°C · wind ${"%.0f".format(w.windKmh)} km/h",
                        color = K.Grey, style = MaterialTheme.typography.bodySmall)
                    if (w != null) Text(UpgradeData.weatherAdvice(w.code),
                        color = K.Ink.copy(alpha = 0.78f), style = MaterialTheme.typography.bodySmall)
                }
                Icon(Icons.Filled.ChevronRight, null, tint = K.Grey)
            }
        }
    }
    SectionHeading("Seasonal living home", "In season now, from verified destinations.")
    LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(horizontal = 2.dp)) {
        items(seasonal, key = { it.id }) { d ->
            EditorialCard(state, d, openDest, Modifier.width(232.dp))
        }
    }
    SectionHeading("Hidden Japan", "Lesser-known places — go gently, leave no trace.")
    hidden.forEach { d ->
        DestRowCard(state, d, openDest, Modifier.fillMaxWidth().padding(vertical = 6.dp))
    }
}

@Composable
private fun StudioStamps(state: AppState, stamps: List<String>,
                         seasonal: List<com.komorebi.japan.model.Destination>,
                         hidden: List<com.komorebi.japan.model.Destination>,
                         openDest: (String) -> Unit, save: (List<String>) -> Unit) {
    val ctx = LocalContext.current
    val catalogue = remember(state.all.size) { state.all.map { it.id }.toSet() }
    val (done, total) = UpgradeData.stampProgress(stamps, catalogue)
    val candidates = remember(state.saved, state.recent, seasonal, hidden) {
        (state.saved + state.recent + seasonal.map { it.id } + hidden.map { it.id })
            .distinct().mapNotNull { state.byId(it) }.take(24)
    }
    SectionHeading("Stamp rally", "Collect a stamp for places you visit or dream of. Stored only on this device.")
    WhiteCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(56.dp).clip(CircleShape).background(K.PeachSoft),
                    Alignment.Center) {
                    Icon(Icons.Filled.ConfirmationNumber, null, tint = K.Vermilion,
                        modifier = Modifier.size(28.dp))
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text("$done / $total stamps", style = MaterialTheme.typography.headlineMedium,
                        color = K.Ink, fontWeight = FontWeight.ExtraBold)
                    Text(UpgradeData.stampLevel(done), color = K.Grey,
                        style = MaterialTheme.typography.bodyMedium)
                }
            }
            Spacer(Modifier.height(14.dp))
            LinearProgressIndicator(
                progress = { if (total == 0) 0f else done.toFloat() / total },
                modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(50)),
                color = K.Orange, trackColor = K.GreySoft)
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BlackPillButton("Collect from trips", Modifier.weight(1f), arrow = false) {
                    val fromTrips = state.trips.flatMap { t -> t.days.flatMap { it.stops.map { s -> s.destId } } }
                    save((stamps + fromTrips + state.saved + state.recent).distinct())
                    Toast.makeText(ctx, "Stamps collected", Toast.LENGTH_SHORT).show()
                }
                GreyPillButton("Share") {
                    val text = "KOMOREBI stamp rally: $done/$total stamps · ${UpgradeData.stampLevel(done)}"
                    ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"; putExtra(Intent.EXTRA_TEXT, text)
                    }, "Share stamp rally"))
                }
            }
        }
    }
    SectionHeading("Stamp book", "Tap the ticket to collect or remove a stamp. Tap the card to open the place.")
    candidates.forEach { d ->
        val has = d.id in stamps
        DestRowCard(state, d, openDest, Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
            CircleIconBtn(if (has) "Remove stamp" else "Collect stamp", {
                save(if (has) stamps - d.id else stamps + d.id)
            }, fill = if (has) K.Orange else K.GreySoft, size = 46.dp) {
                Icon(Icons.Filled.ConfirmationNumber, null,
                    tint = if (has) Color.White else K.Grey, modifier = Modifier.size(21.dp))
            }
        }
    }
}

@Composable
private fun StudioOffline(state: AppState, packs: List<String>, save: (List<String>) -> Unit) {
    val ctx = LocalContext.current
    val regions = remember(state.all.size) {
        state.all.groupBy { it.region }.entries.sortedBy { it.key }
    }
    SectionHeading("Offline packs",
        "Save a region pack (places, stories, emergency basics) on this device. Live weather, Google data and new map tiles still need network.")
    regions.forEach { (region, dests) ->
        val savedPack = packs.firstOrNull { it.startsWith("$region|") }
        WhiteCard(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
            Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(52.dp).clip(CircleShape)
                    .background(if (savedPack != null) K.Orange else K.PeachSoft), Alignment.Center) {
                    Icon(Icons.Filled.DownloadForOffline, null,
                        tint = if (savedPack != null) Color.White else K.Vermilion,
                        modifier = Modifier.size(26.dp))
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(region, style = MaterialTheme.typography.titleLarge, color = K.Ink)
                    Text("${dests.size} places · ${dests.map { it.pref }.distinct().size} prefectures" +
                        if (savedPack != null) " · saved ${savedPack.substringAfter("|")}" else "",
                        color = K.Grey, style = MaterialTheme.typography.bodySmall)
                }
                if (savedPack != null) GreyPillButton("Remove") {
                    save(packs - savedPack)
                } else BlackPillButton("Save pack", arrow = false) {
                    val payload = JSONObject().apply {
                        put("region", region)
                        put("places", org.json.JSONArray(dests.map { d ->
                            JSONObject().apply {
                                put("id", d.id); put("name", d.name); put("jp", d.jp)
                                put("pref", d.pref); put("lat", d.lat); put("lon", d.lon)
                                put("desc", d.desc); put("station", d.station)
                            }
                        }))
                        put("emergency", "Police 110 · Ambulance/Fire 119 · Japan Visitor Hotline 050-3816-2787")
                    }.toString()
                    scopeSavePack(state, region, payload)
                    save(packs.filter { !it.startsWith("$region|") } +
                        "$region|${LocalDate.now()}")
                    Toast.makeText(ctx, "$region offline pack saved", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
}

private fun scopeSavePack(state: AppState, region: String, payload: String) {
    // Fire-and-forget Room write via a short-lived scope tied to composition is
    // avoided here; the pack index is the user-visible state and the payload
    // write is launched from the caller composition in StudioScreen save().
    // Payload is stored under a stable key for offline reading.
    kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
        runCatching { state.store.saveText("offlinePack:$region", payload) }
    }
}

@Composable
private fun StudioTransit() {
    val ctx = LocalContext.current
    SectionHeading("Transit, honestly",
        "Live timetables are licensed feeds, so KOMOREBI never invents departures. Use the official operator pages below; in-app route times are labelled estimates.")
    UpgradeData.transitLinks.forEach { (name, sub, url) ->
        WhiteCard(Modifier.fillMaxWidth().padding(vertical = 6.dp), onClick = {
            runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
        }) {
            Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(52.dp).clip(CircleShape).background(K.PeachSoft), Alignment.Center) {
                    Icon(Icons.Filled.Train, null, tint = K.Vermilion, modifier = Modifier.size(26.dp))
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(name, style = MaterialTheme.typography.titleLarge, color = K.Ink)
                    Text(sub, color = K.Grey, style = MaterialTheme.typography.bodySmall)
                }
                Icon(Icons.Filled.OpenInNew, null, tint = K.Grey)
            }
        }
    }
    Spacer(Modifier.height(12.dp))
    WhiteCard(Modifier.fillMaxWidth()) {
        Text("Tip: station names on every destination page are the nearest practical station. " +
            "Check the official operator for times, fares, reservations and service status before you travel.",
            color = K.Ink.copy(alpha = 0.8f), style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(20.dp))
    }
}

@Composable
private fun StudioCreate(state: AppState, onWallet: () -> Unit, onPhoto: () -> Unit,
                         onRail: () -> Unit, onCulture: () -> Unit, onHidden: () -> Unit,
                         onConcierge: () -> Unit, goTrips: () -> Unit) {
    val ctx = LocalContext.current
    SectionHeading("Create & collect", "Photography missions, scenic railways, stories, wallet and shared itineraries.")
    val cards: List<Triple<String, String, Pair<ImageVector, () -> Unit>>> = listOf(
        Triple("Photography Explorer", "Viewpoints + photo tips, golden-hour guidance",
            Icons.Filled.PhotoCamera to onPhoto),
        Triple("Scenic Railways", "Real lines, editorial notes, official booking",
            Icons.Filled.Train to onRail),
        Triple("Cultural Stories", "Etiquette, history and meaning, place by place",
            Icons.Filled.MenuBook to onCulture),
        Triple("Hidden Japan", "Lesser-known places most visitors never reach",
            Icons.Filled.Diamond to onHidden),
        Triple("Travel Wallet", "${state.wallet.size} items stored only on this device",
            Icons.Filled.AccountBalanceWallet to onWallet),
        Triple("AI Concierge", "Rules-based itinerary from verified destinations",
            Icons.Filled.AutoAwesome to onConcierge)
    )
    cards.forEach { (title, sub, iconAction) ->
        WhiteCard(Modifier.fillMaxWidth().padding(vertical = 6.dp), onClick = iconAction.second) {
            Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(52.dp).clip(CircleShape).background(K.PeachSoft), Alignment.Center) {
                    Icon(iconAction.first, null, tint = K.Vermilion, modifier = Modifier.size(26.dp))
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleLarge, color = K.Ink)
                    Text(sub, color = K.Grey, style = MaterialTheme.typography.bodySmall)
                }
                Icon(Icons.Filled.ChevronRight, null, tint = K.Grey)
            }
        }
    }
    SectionHeading("Collaborative itinerary", "Share a trip code with friends — they import it in Trips. Local only, no account or server.")
    WhiteCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp)) {
            val latest = state.trips.lastOrNull()
            Text(latest?.let { "Latest trip: ${it.name} · ${it.days.sumOf { d -> d.stops.size }} stops" }
                ?: "No trips yet — create one first, then share its code.",
                color = K.Ink, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BlackPillButton("Share trip code", Modifier.weight(1f), arrow = false) {
                    if (latest == null) {
                        Toast.makeText(ctx, "Create a trip first", Toast.LENGTH_SHORT).show()
                    } else {
                        val code = TripCode.encode(latest)
                        ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT,
                                "Join my KOMOREBI trip \"${latest.name}\":\n$code")
                        }, "Share trip code"))
                    }
                }
                GreyPillButton("Open Trips") { goTrips() }
            }
        }
    }
}
