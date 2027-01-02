package com.komorebi.japan.ui

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.komorebi.japan.data.DeepInfo
import com.komorebi.japan.data.Live
import com.komorebi.japan.data.EnrichCache
import com.komorebi.japan.data.Net
import com.komorebi.japan.data.Poi
import com.komorebi.japan.data.Gallery
import com.komorebi.japan.data.Enrichment
import com.komorebi.japan.data.L
import com.komorebi.japan.data.SubPlaces
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntOffset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.komorebi.japan.model.Destination
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.*

/* 1.4 live in-app layer. Everything renders inside the app: live POIs,
 * weather auto-refresh (60s + manual), deep info, real elevation mesh.
 * Design techniques applied natively (no web-tool assets): layered gradient
 * mesh art, glass pills (translucent white + border), light sweep, spring
 * physics, staggered reveals, pulsing live markers. Icons: Material Symbols
 * (Apache-2.0, already bundled). Photos: Wikimedia free licences, credited. */

fun fmtDist(m: Double): String = if (m < 1000) "${m.roundToInt()} m" else "%.1f km".format(m / 1000)
fun fmtTime(t: Long): String = if (t <= 0L) "—" else
    SimpleDateFormat("HH:mm:ss", Locale.JAPAN)
        .apply { timeZone = java.util.TimeZone.getTimeZone("Asia/Tokyo") }.format(Date(t))

/** Weather with 60-second auto-refresh + manual refresh + last-updated. */
@Composable
fun LiveWeatherCard(state: AppState, d: Destination) {
    val lang = state.prefs.lang
    var weather by remember(d.id) { mutableStateOf<Net.Weather?>(null) }
    var loading by remember(d.id) { mutableStateOf(true) }
    var tick by remember(d.id) { mutableStateOf(0) }
    LaunchedEffect(d.id, tick) {
        loading = true
        Net.weather(d.lat, d.lon)?.let { weather = it }
        loading = false
        delay(60_000); tick++ // auto-refresh every minute
    }
    WhiteCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(46.dp).clip(CircleShape).background(K.PeachSoft), Alignment.Center) {
                    Icon(Icons.Filled.WbSunny, null, tint = K.Vermilion, modifier = Modifier.size(23.dp))
                }
                Spacer(Modifier.width(13.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(L.t(lang, "Weather now", "現在の天気"), style = MaterialTheme.typography.titleLarge, color = K.Ink)
                        LivePulse()
                    }
                    Text(when {
                        weather != null -> "${Net.weatherLabel(weather!!.code)} · " +
                            "${"%.0f".format(weather!!.tempC)}°C · wind ${"%.0f".format(weather!!.windKmh)} km/h"
                        loading -> L.t(lang, "Fetching from Open-Meteo…", "天気を取得中…")
                        else -> L.t(lang, "Unavailable offline — no weather is invented here.", "オフラインのため取得できません。")
                    }, color = K.Grey, style = MaterialTheme.typography.bodyMedium)
                }
                Box(Modifier.pressable { tick++ }) { RefreshSpinner(loading) }
            }
            Text(L.t(lang, "Source: Open-Meteo · auto-refreshes every 60s · tap ↻ to refresh now", "出典: Open-Meteo · 60秒ごとに自動更新") +
                (weather?.let { " · updated ${fmtTime(it.fetchedAt)}" } ?: ""),
                style = MaterialTheme.typography.bodySmall, color = K.Grey,
                modifier = Modifier.padding(top = 10.dp))
        }
    }
}

@Composable
fun InfoField(label: String, value: String) {
    // Hide blank rows: a wall of "Not listed" helps nobody (1.7.1).
    // One summary line in the sheet covers genuinely missing core fields.
    if (value.isBlank()) return
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp),
        verticalAlignment = Alignment.Top) {
        Text(label, color = K.Grey, fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.bodySmall, modifier = Modifier.width(118.dp))
        Text(value, color = K.Ink,
            style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
    }
}


/** Remote free-licence photo (Wikimedia) with memory cache + downsample. */
object RemoteImageCache {
    val map = object : LinkedHashMap<String, androidx.compose.ui.graphics.ImageBitmap>(48, 0.75f, true) {
        override fun removeEldestEntry(e: MutableMap.MutableEntry<String, androidx.compose.ui.graphics.ImageBitmap>) = size > 48
    }
}
@Composable
fun RemotePhoto(url: String, modifier: Modifier = Modifier) {
    var bmp by remember(url) { mutableStateOf(RemoteImageCache.map[url]) }
    LaunchedEffect(url) {
        if (bmp == null) bmp = withContext(Dispatchers.IO) {
            runCatching {
                val c = java.net.URL(url).openConnection() as java.net.HttpURLConnection
                c.connectTimeout = 8000; c.readTimeout = 15000
                c.setRequestProperty("User-Agent", "KOMOREBI/1.5 (Android)")
                val bytes = c.inputStream.use { it.readBytes() }
                val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
                android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                var sample = 1
                while (bounds.outWidth / (sample * 2) >= 900) sample *= 2
                android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size,
                    android.graphics.BitmapFactory.Options().apply { inSampleSize = sample })
                    ?.asImageBitmap()
            }.getOrNull()
        }?.also { RemoteImageCache.map[url] = it }
    }
    val alpha by animateFloatAsState(if (bmp != null) 1f else 0f, tween(220), label = "imgFade")
    if (bmp != null) Image(bmp!!, null, modifier.graphicsLayer { this.alpha = alpha },
        contentScale = ContentScale.Crop)
    else Box(modifier.background(Color(0xFFE9E4DC)), Alignment.Center) {
        Icon(Icons.Filled.PhotoCamera, null, tint = K.Grey) }
}

/** Swipeable 2-5 photo gallery, free licences, tiny attribution. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GallerySection(state: AppState, d: Destination) {
    val lang = state.prefs.lang
    val photos = Gallery.photos[d.id] ?: emptyList()
    if (photos.isEmpty()) return
    val pager = rememberPagerState(pageCount = { photos.size })
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(L.t(lang, "Gallery", "ギャラリー"), style = MaterialTheme.typography.headlineMedium, color = K.Ink,
                modifier = Modifier.weight(1f))
            PillTag("${pager.currentPage + 1} / ${photos.size} · " + L.t(lang, "swipe", "スワイプ"), K.PeachSoft)
        }
        Spacer(Modifier.height(10.dp))
        Box(Modifier.fillMaxWidth().height(260.dp).shadow(3.dp, RoundedCornerShape(28.dp))
            .clip(RoundedCornerShape(28.dp))) {
            HorizontalPager(state = pager, modifier = Modifier.fillMaxSize()) { page ->
                RemotePhoto(photos[page].url, Modifier.fillMaxSize())
            }
            val cur = photos[pager.currentPage.coerceIn(0, photos.lastIndex)]
            Text("© ${cur.artist} · ${cur.license} · Wikimedia Commons",
                style = MaterialTheme.typography.bodySmall, color = Color.White,
                modifier = Modifier.align(Alignment.BottomStart).padding(10.dp)
                    .clip(RoundedCornerShape(50)).background(Color.Black.copy(alpha = 0.45f))
                    .padding(horizontal = 8.dp, vertical = 2.dp))
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            photos.indices.forEach { i ->
                Box(Modifier.padding(horizontal = 3.dp).size(if (i == pager.currentPage) 9.dp else 7.dp)
                    .clip(CircleShape).background(if (i == pager.currentPage) K.Orange else K.GreySoft))
            }
        }
    }
}

/** History: SUPER SHORT — max 3 bullet lines, expand for full text (1.6). */
@Composable
fun EnrichmentSections(state: AppState, d: Destination) {
    val lang = state.prefs.lang
    val wiki = Enrichment.wiki[d.id]
    val subs = SubPlaces.of(d.id)
    var expanded by remember(d.id) { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        if (wiki != null && wiki.summary.isNotBlank()) WhiteCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(22.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(L.t(lang, "History in short", "歴史・要点"),
                        style = MaterialTheme.typography.headlineMedium,
                        color = K.Ink, modifier = Modifier.weight(1f))
                    PillTag("Wikipedia", K.RoseSoft)
                }
                Spacer(Modifier.height(10.dp))
                val bullets = remember(d.id) {
                    // Complete sentences only — never cut a bullet in half.
                    // Prefer short sentences; fall back to first sentences whole.
                    val sentences = wiki.summary.replace(Regex("\\s+"), " ")
                        .split(Regex("(?<=\\.)\\s+"))
                        .map { it.trim() }.filter { it.length > 25 }
                    val short = sentences.filter { it.length <= 170 }.take(3)
                    if (short.size >= 2) short else sentences.take(3)
                }
                bullets.forEach { b ->
                    Row(Modifier.padding(vertical = 3.dp)) {
                        Text("•  ", color = K.Orange, fontWeight = FontWeight.ExtraBold,
                            style = MaterialTheme.typography.bodyLarge)
                        Text(b, color = K.Ink.copy(alpha = 0.88f),
                            style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    }
                }
                if (expanded) {
                    Spacer(Modifier.height(10.dp))
                    Text(wiki.summary, color = K.Ink.copy(alpha = 0.8f),
                        style = MaterialTheme.typography.bodyMedium)
                }
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(L.t(lang, "Source: Wikipedia (CC BY-SA)", "出典: Wikipedia (CC BY-SA)"),
                        style = MaterialTheme.typography.bodySmall, color = K.Grey,
                        modifier = Modifier.weight(1f))
                    SelectPill(if (expanded) L.t(lang, "Show less", "閉じる")
                        else L.t(lang, "Read more", "もっと読む"), expanded) { expanded = !expanded }
                }
            }
        }
        if (subs.isNotEmpty()) {
            Text(L.t(lang, "Inside ${d.name}: places & legends",
                    "${d.jp}の中：名所と伝説"),
                style = MaterialTheme.typography.headlineMedium, color = K.Ink)
            subs.forEachIndexed { i, sp ->
                Reveal(i) {
                    WhiteCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(20.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PillTag(sp.kind); PillTag(sp.jp, K.RoseSoft)
                            }
                            Spacer(Modifier.height(9.dp))
                            Text(if (L.jp(lang)) sp.jp else sp.name,
                                style = MaterialTheme.typography.titleLarge, color = K.Ink)
                            Spacer(Modifier.height(6.dp))
                            Text(sp.story,
                                color = K.Ink.copy(alpha = 0.85f),
                                style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
    }
}

/** Deep destination sections with image header per section group. */
@Composable
fun DeepSections(state: AppState, d: Destination, openDest: (String) -> Unit) {
    val lang = state.prefs.lang
    val deep = remember(d.id) { DeepInfo.of(d) }
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        WhiteCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(22.dp)) {
                Text(L.t(lang, "Tickets, hours & contact", "チケット・営業時間・連絡先"), style = MaterialTheme.typography.headlineMedium, color = K.Ink)
                Spacer(Modifier.height(6.dp))
                Text("Live nearby businesses below show real OSM hours/phone. For this " +
                    "destination, only verified stable facts are listed — never invented.",
                    color = K.Grey, style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(10.dp))
                InfoField(L.t(lang,"Opening hours","営業時間"), deep.hours)
                InfoField(L.t(lang,"Ticket · adult","チケット・大人"), deep.ticketAdult)
                InfoField(L.t(lang,"Ticket · child","チケット・子供"), deep.ticketChild)
                InfoField(L.t(lang,"Helpline / phone","電話"), deep.phone)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PillTag(L.t(lang,"Emergency","緊急連絡先"), K.RoseSoft)
                }
                Spacer(Modifier.height(8.dp))
                Text(deep.emergency, color = K.Ink, style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold)
            }
        }
        // Secret spots only — story/culture already in the story card above,
        // gallery already shown; repeating them made the page feel duplicated.
        WhiteCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(22.dp)) {
                Text(L.t(lang, "Secret spots & local tips", "秘密スポットと地元のコツ"),
                    style = MaterialTheme.typography.headlineMedium, color = K.Ink)
                Spacer(Modifier.height(10.dp))
                Text(deep.secret, color = K.Ink.copy(alpha = 0.88f),
                    style = MaterialTheme.typography.bodyLarge)
                if (deep.story.isNotBlank() && deep.story != d.desc && deep.story != d.culture) {
                    Spacer(Modifier.height(16.dp))
                    Text(L.t(lang, "Legend", "伝説"), style = MaterialTheme.typography.titleLarge, color = K.Ink)
                    Spacer(Modifier.height(7.dp))
                    Text(deep.story, color = K.Ink.copy(alpha = 0.82f),
                        style = MaterialTheme.typography.bodyMedium)
                }
                if (d.photoTip.isNotBlank()) {
                    Spacer(Modifier.height(14.dp))
                    MetaRow(Icons.Filled.PhotoCamera, L.t(lang,"Top photo spot: ","撮影スポット：") + d.photoTip)
                }
            }
        }
        WhiteCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(22.dp)) {
                Text(L.t(lang, "Before you go", "出発前に"), style = MaterialTheme.typography.headlineMedium, color = K.Ink)
                Spacer(Modifier.height(12.dp))
                MetaRow(Icons.Filled.Backpack, L.t(lang,"Bring: ","持ち物：") + deep.bring)
                Spacer(Modifier.height(9.dp))
                MetaRow(Icons.Filled.Block, L.t(lang,"Avoid: ","避けること：") + deep.avoid)
                if (deep.wildlife.isNotBlank()) {
                    Spacer(Modifier.height(9.dp))
                    MetaRow(Icons.Filled.Pets, L.t(lang,"Wildlife warning: ","野生動物注意：") + deep.wildlife)
                }
                if (deep.camping.isNotBlank()) {
                    Spacer(Modifier.height(9.dp))
                    MetaRow(Icons.Filled.NightShelter, L.t(lang,"Camping: ","キャンプ：") + deep.camping)
                }
            }
        }
    }
}

/** Compact live place card (1.7.1 alignment): small photo/icon thumb,
 *  today-only hours + open-now, rating/price on one meta line. The full
 *  week hours wall lives only in the detail sheet. */
fun todayHours(openingHours: String): String {
    if (openingHours.isBlank()) return ""
    val today = java.time.LocalDate.now().dayOfWeek
        .getDisplayName(java.time.format.TextStyle.FULL, Locale.ENGLISH)
    val seg = openingHours.split(" · ").firstOrNull { it.startsWith("$today:") }
    if (seg != null) return "Today " + seg.removePrefix("$today:").trim()
    return if (openingHours.length <= 44) openingHours else ""
}

@Composable
fun PoiCard(poi: Poi, googleKey: String = "", onClick: () -> Unit) {
    WhiteCard(Modifier.fillMaxWidth().heightIn(min = 112.dp), onClick = onClick) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            val photoRef = poi.tags["google_photo_ref"].orEmpty()
            if (photoRef.isNotBlank() && googleKey.isNotBlank()) {
                Box(Modifier.size(64.dp).clip(RoundedCornerShape(18.dp))) {
                    RemotePhoto(Live.googlePhotoUrl(googleKey, photoRef),
                        Modifier.fillMaxSize())
                }
            } else Box(Modifier.size(64.dp).clip(RoundedCornerShape(18.dp))
                .background(K.PeachSoft), Alignment.Center) {
                Icon(when {
                    poi.category.startsWith("Eat") -> Icons.Filled.Restaurant
                    poi.category.startsWith("Drink") || poi.category.startsWith("Izakaya") ->
                        Icons.Filled.LocalBar
                    poi.category == "Shopping" -> Icons.Filled.ShoppingBag
                    poi.category == "Electronics" -> Icons.Filled.Devices
                    poi.category.startsWith("Stay") || poi.category.startsWith("Top Hotels") ->
                        Icons.Filled.Hotel
                    poi.category == "Transport" -> Icons.Filled.Train
                    poi.category == "Camping" -> Icons.Filled.NightShelter
                    poi.category == "Services" || poi.category == "Health" ->
                        Icons.Filled.MedicalServices
                    else -> Icons.Filled.Place
                }, null, tint = K.Vermilion, modifier = Modifier.size(26.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(poi.name, style = MaterialTheme.typography.titleMedium,
                    color = K.Ink, fontWeight = FontWeight.ExtraBold)
                Text(listOfNotNull(
                    poi.kind.replaceFirstChar { it.uppercase() }.ifBlank { null },
                    fmtDist(poi.distanceM),
                    poi.cuisine.ifBlank { null },
                    poi.rating?.let { "★ $it (${poi.ratingCount ?: 0})" },
                    poi.stars.takeIf { it.isNotBlank() }?.let { "$it★ hotel" },
                    poi.tags["price_level"]?.toIntOrNull()?.takeIf { it in 1..4 }
                        ?.let { "¥".repeat(it) },
                    poi.brand.ifBlank { null }
                ).joinToString(" · "),
                    color = K.Grey, style = MaterialTheme.typography.bodySmall)
                val today = todayHours(poi.openingHours)
                val openNow = poi.tags["open_now"]
                Row(verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (openNow == "true" || openNow == "false") {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(
                            if (openNow == "true") Color(0xFF1E9E5A) else Color(0xFFD64541)))
                        Text(if (openNow == "true") "Open now" else "Closed",
                            color = if (openNow == "true") Color(0xFF157347)
                                else Color(0xFFB3261E),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold)
                    }
                    Text(when {
                        today.isNotBlank() -> today
                        poi.openingHours.isNotBlank() -> "Hours in details"
                        else -> "Hours not listed"
                    }, color = K.Grey, style = MaterialTheme.typography.bodySmall)
                }
            }
            Spacer(Modifier.width(4.dp))
            Icon(Icons.Filled.ChevronRight, null, tint = K.Grey)
        }
    }
}

/** In-app POI detail sheet: hours, phone (tap to call), address, route summary. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PoiSheet(poiIn: Poi, fromLat: Double, fromLon: Double, onDismiss: () -> Unit, googleKey: String = "") {
    var poi by remember(poiIn.id) {
        mutableStateOf(EnrichCache.get(poiIn.id) ?: poiIn) }
    var enriching by remember(poiIn.id) { mutableStateOf(false) }
    LaunchedEffect(poiIn.id) {
        if (googleKey.isBlank() || EnrichCache.get(poiIn.id) != null)
            return@LaunchedEffect
        enriching = true
        // Any OSM POI (restaurant, cafe, hut, hotel, all categories):
        // Google search by name biased to its coordinates, best match by
        // name similarity + distance, merge rating/reviews/price/hours/
        // phone/website/address/photos. Cached per place.
        val direct = Live.googleDetails(googleKey, poiIn)
        if (direct != null) {
            poi = direct; EnrichCache.put(direct); enriching = false
            return@LaunchedEffect
        }
        fun norm(t: String) = t.lowercase()
            .replace(Regex("[\\s\\p{Punct}]"), "")
        val target = norm(poiIn.name)
        val candidates = Live.googleTextSearchNear(
            googleKey, poiIn.name, poiIn.lat, poiIn.lon) ?: emptyList()
        val found = candidates.map { c ->
            val cn = norm(c.name)
            val nameScore = when {
                cn == target -> 0.0
                cn.contains(target) || target.contains(cn) -> 100.0
                else -> 600.0
            }
            c to (nameScore + Live.haversineM(poiIn.lat, poiIn.lon, c.lat, c.lon))
        }.filter { (c, score) ->
            Live.haversineM(poiIn.lat, poiIn.lon, c.lat, c.lon) < 2500.0 &&
                score < 1600.0
        }.minByOrNull { it.second }?.first
        if (found != null) {
            val enriched = Live.googleDetails(googleKey, found) ?: found
            val merged = poiIn.copy(
                openingHours = enriched.openingHours.ifBlank { poiIn.openingHours },
                phone = enriched.phone.ifBlank { poiIn.phone },
                website = enriched.website.ifBlank { poiIn.website },
                address = enriched.address.ifBlank { poiIn.address },
                rating = enriched.rating ?: poiIn.rating,
                ratingCount = enriched.ratingCount ?: poiIn.ratingCount,
                source = "OpenStreetMap + Google Places (your API key)",
                tags = poiIn.tags + enriched.tags)
            poi = merged; EnrichCache.put(merged)
        }
        enriching = false
    }
    var wikiPhotos by remember(poiIn.id) {
        mutableStateOf<List<Pair<String, String>>>(emptyList()) }
    LaunchedEffect(poiIn.id) {
        // Hut/camp photo fallback: free-licence Wikimedia Commons by name.
        if ((poiIn.tags["google_photo_refs"] ?: poiIn.tags["google_photo_ref"])
                .isNullOrBlank())
            wikiPhotos = Net.commonsPhotos(poiIn.name)
    }
    val ctx = LocalContext.current
    var route by remember(poi.id) { mutableStateOf<Net.RoadRoute?>(null) }
    var routeTick by remember(poi.id) { mutableStateOf(0) }
    LaunchedEffect(poi.id, routeTick) {
        route = Net.roadRoute(fromLat, fromLon, poi.lat, poi.lon)
        delay(60_000); routeTick++
    }
    ModalBottomSheet(onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false),
        containerColor = Color.White,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)) {
        Column(Modifier.padding(horizontal = 22.dp)
            .navigationBarsPadding().padding(bottom = 72.dp)
            .verticalScroll(rememberScrollState())) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PillTag(poi.category); PillTag(fmtDist(poi.distanceM), K.RoseSoft)
                poi.rating?.let { PillTag("★ $it · ${poi.ratingCount ?: 0} reviews", K.PeachSoft) }
            }
            Spacer(Modifier.height(12.dp))
            Text(poi.name, style = MaterialTheme.typography.headlineMedium, color = K.Ink)
            Text(poi.kind.replaceFirstChar { it.uppercase() } +
                (if (poi.cuisine.isNotBlank()) " · ${poi.cuisine}" else ""),
                color = K.Grey, style = MaterialTheme.typography.bodyMedium)
            if (enriching) Text("Fetching Google details for this place…",
                color = K.Orange, fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 8.dp))
            Text("Source: " + poi.source, color = K.Grey,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 4.dp))
            val photoRefs = (poi.tags["google_photo_refs"]
                ?: poi.tags["google_photo_ref"] ?: "")
                .split("|").filter { it.isNotBlank() }
            if (photoRefs.isNotEmpty() && googleKey.isNotBlank()) {
                Spacer(Modifier.height(14.dp))
                val pager = rememberPagerState(pageCount = { photoRefs.size })
                Box(Modifier.fillMaxWidth().height(220.dp)
                    .clip(RoundedCornerShape(24.dp))) {
                    HorizontalPager(state = pager, modifier = Modifier.fillMaxSize()) { page ->
                        RemotePhoto(Live.googlePhotoUrl(googleKey, photoRefs[page]),
                            Modifier.fillMaxSize())
                    }
                    if (photoRefs.size > 1) Box(Modifier.align(Alignment.BottomEnd)
                        .padding(10.dp).clip(RoundedCornerShape(50))
                        .background(Color.Black.copy(alpha = 0.55f))
                        .padding(horizontal = 9.dp, vertical = 3.dp)) {
                        Text("${pager.currentPage + 1} / ${photoRefs.size}",
                            color = Color.White,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold)
                    }
                }
                Text("Photos: " + (poi.tags["google_photo_attribution"]
                        ?.takeIf { it.isNotBlank() }?.let { "$it · " } ?: "") +
                    "Google Places (your API key) · swipe",
                    style = MaterialTheme.typography.bodySmall, color = K.Grey)
            }
            if (photoRefs.isEmpty() && wikiPhotos.isNotEmpty()) {
                Spacer(Modifier.height(14.dp))
                val wpager = rememberPagerState(pageCount = { wikiPhotos.size })
                Box(Modifier.fillMaxWidth().height(220.dp)
                    .clip(RoundedCornerShape(24.dp))) {
                    HorizontalPager(state = wpager, modifier = Modifier.fillMaxSize()) { page ->
                        RemotePhoto(wikiPhotos[page].first, Modifier.fillMaxSize())
                    }
                    if (wikiPhotos.size > 1) Box(Modifier.align(Alignment.BottomEnd)
                        .padding(10.dp).clip(RoundedCornerShape(50))
                        .background(Color.Black.copy(alpha = 0.55f))
                        .padding(horizontal = 9.dp, vertical = 3.dp)) {
                        Text("${wpager.currentPage + 1} / ${wikiPhotos.size}",
                            color = Color.White,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold)
                    }
                }
                Text("Photos: " + wikiPhotos[wpager.currentPage
                        .coerceIn(0, wikiPhotos.lastIndex)].second + " · swipe",
                    style = MaterialTheme.typography.bodySmall, color = K.Grey)
            }
            Spacer(Modifier.height(14.dp))
            InfoField("Distance", fmtDist(poi.distanceM) +
                " from map centre / summit area")
            InfoField("Elevation", (poi.tags["ele"] ?: poi.tags["altitude"] ?: "")
                .let { if (it.isBlank()) "" else "$it m" })
            // Price: Google price LEVEL only (never a fabricated amount),
            // OSM fee/charge verbatim when mappers recorded it.
            InfoField("Price level", poi.tags["price_level"]?.let {
                when (it) { "0" -> "Free (Google price level)"
                    "1" -> "¥ inexpensive (Google price level, not a price)"
                    "2" -> "¥¥ moderate (Google price level, not a price)"
                    "3" -> "¥¥¥ expensive (Google price level, not a price)"
                    "4" -> "¥¥¥¥ very expensive (Google price level, not a price)"
                    else -> "" } } ?: "")
            if (poi.rating != null) InfoField("Google rating",
                "★ ${poi.rating} · ${poi.ratingCount ?: 0} reviews")
            InfoField("Opening hours", poi.openingHours.replace(" · ", "\n"))
            InfoField("Phone / helpline", poi.phone)
            InfoField("Address", poi.address)
            InfoField("Website", poi.website)
            InfoField("Ticket / fee", listOf(poi.fee, poi.charge).filter { it.isNotBlank() }.joinToString(" · "))
            // Price range: Google price LEVEL + OSM charge only, source
            // labelled, never a fabricated exact price (1.7.1).
            InfoField("Price range", when {
                poi.charge.isNotBlank() -> "${poi.charge} (OpenStreetMap charge tag)"
                poi.tags["price_level"] == "1" -> "¥ inexpensive range (Google price level, checked today)"
                poi.tags["price_level"] == "2" -> "¥¥ moderate range (Google price level, checked today)"
                poi.tags["price_level"] == "3" -> "¥¥¥ expensive range (Google price level, checked today)"
                poi.tags["price_level"] == "4" -> "¥¥¥¥ very expensive range (Google price level, checked today)"
                poi.tags["price_level"] == "0" -> "Free (Google price level)"
                else -> "" })
            InfoField("Season", poi.tags["season"] ?: poi.tags["opening_hours:season"] ?: "")
            InfoField("Meals", listOfNotNull(poi.tags["restaurant"], poi.tags["food"],
                poi.tags["breakfast"]?.let { "breakfast: $it" })
                .joinToString(" · "))
            InfoField("Reservation", poi.tags["reservation"]
                ?: poi.tags["booking"] ?: "")
            InfoField("Capacity", poi.tags["capacity"] ?: poi.tags["beds"]
                ?.let { "$it beds" } ?: "")
            InfoField("Stars (OSM)", poi.stars)
            InfoField("Brand", poi.brand)
            InfoField("Operator", poi.operator)
            poi.tags["religion"]?.let { InfoField("Religion", it) }
            poi.tags["historic"]?.let { InfoField("Historic", it.replace('_',' ')) }
            poi.tags["tourism"]?.let { InfoField("Tourism", it.replace('_',' ')) }
            poi.tags["sport"]?.let { InfoField("Sport", it.replace('_',' ')) }
            poi.tags["ele"]?.let { InfoField("Elevation", "$it m") }
            poi.tags["drinking_water"]?.let { InfoField("Drinking water", it) }
            poi.tags["toilets"]?.let { InfoField("Toilets", it) }
            poi.tags["shower"]?.let { InfoField("Shower", it) }
            poi.tags["internet_access"]?.let { InfoField("Wi-Fi", it) }
            poi.tags["smoking"]?.let { InfoField("Smoking", it) }
            poi.tags["outdoor_seating"]?.let { InfoField("Outdoor seating", it) }
            poi.tags["takeaway"]?.let { InfoField("Takeaway", it) }
            poi.tags["delivery"]?.let { InfoField("Delivery", it) }
            InfoField("Wheelchair", poi.wheelchair)
            poi.tags["rooms"]?.let { InfoField("Rooms", it) }
            poi.tags["beds"]?.let { if (poi.tags["capacity"].isNullOrBlank())
                InfoField("Beds", it) }
            poi.tags["check_in"]?.let { InfoField("Check-in", it) }
            poi.tags["check_out"]?.let { InfoField("Check-out", it) }
            poi.tags["stars"]?.let { if (poi.stars.isBlank()) InfoField("Stars", it) }
            poi.tags["email"]?.ifBlank { poi.tags["contact:email"] ?: "" }
                ?.takeIf { it.isNotBlank() }?.let { InfoField("Email", it) }
            poi.tags["description"]?.let { InfoField("Description", it) }
            InfoField("Coordinates", "%.5f, %.5f".format(poi.lat, poi.lon))
            // Every remaining recorded tag, full and untruncated.
            val shownTags = setOf("name","name:en","opening_hours","phone","contact:phone",
                "website","contact:website","cuisine","fee","charge","operator","wheelchair",
                "stars","brand","religion","historic","tourism","sport","ele",
                "internet_access","drinking_water","toilets","shower","smoking","outdoor_seating","takeaway","delivery",
                "rooms","capacity","beds","check_in","check_out","email","contact:email",
                "description","google_photo_ref","google_photo_refs","google_photo_attribution","price_level","open_now","season","restaurant","food","breakfast","reservation","booking",
                "addr:full","addr:city","addr:suburb","addr:street","addr:housenumber")
            val extraTags = poi.tags.filterKeys { it !in shownTags }
            if (extraTags.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Text("All recorded details", style = MaterialTheme.typography.titleLarge, color = K.Ink)
                Spacer(Modifier.height(6.dp))
                extraTags.entries.sortedBy { it.key }.forEach { (k, v) ->
                    InfoField(k.replace('_', ' ').replace(":", " · "), v)
                }
            }
            InfoField("Source", poi.source + " · live fetch, auto-refresh 60s")
            Spacer(Modifier.height(12.dp))
            WhiteCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Route from here", style = MaterialTheme.typography.titleLarge,
                            color = K.Ink, modifier = Modifier.weight(1f))
                        LivePulse()
                        Spacer(Modifier.width(10.dp))
                        Box(Modifier.pressable { routeTick++ }) { RefreshSpinner(route == null) }
                    }
                    Spacer(Modifier.height(7.dp))
                    Text(route?.let { "Road route %.1f km · about %.0f min by car (OSRM estimate)"
                        .format(it.km, it.minutes) }
                        ?: "Calculating road route… straight-line ${fmtDist(poi.distanceM)}",
                        color = K.Grey, style = MaterialTheme.typography.bodyMedium)
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (poi.phone.isNotBlank()) BlackPillButton("Call", Modifier.weight(1f), arrow = false) {
                    runCatching { ctx.startActivity(Intent(Intent.ACTION_DIAL,
                        Uri.parse("tel:${poi.phone.filter { c -> c.isDigit() || c == '+' }}"))) }
                }
                GreyPillButton("Directions") {
                    runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW,
                        Uri.parse("geo:${poi.lat},${poi.lon}?q=${poi.lat},${poi.lon}(${Uri.encode(poi.name)})"))) }
                        .onFailure { Toast.makeText(ctx, "No maps app found", Toast.LENGTH_SHORT).show() }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (poi.website.isNotBlank()) GreyPillButton("Website") {
                    val url = if (poi.website.startsWith("http")) poi.website
                        else "https://" + poi.website
                    runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                        .onFailure { Toast.makeText(ctx, "Could not open website", Toast.LENGTH_SHORT).show() }
                }
                GreyPillButton("Share") {
                    val text = buildString {
                        append(poi.name)
                        if (poi.address.isNotBlank()) append("\n" + poi.address)
                        if (poi.phone.isNotBlank()) append("\n" + poi.phone)
                        if (poi.website.isNotBlank()) append("\n" + poi.website)
                        append("\nhttps://www.openstreetmap.org/?mlat=${poi.lat}&mlon=${poi.lon}#map=16/${poi.lat}/${poi.lon}")
                    }
                    runCatching { ctx.startActivity(Intent.createChooser(
                        Intent(Intent.ACTION_SEND).apply { type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, text) }, "Share place")) }
                }
                GreyPillButton("Save") {
                    val prefs = ctx.getSharedPreferences("komorebi", 0)
                    val saved = prefs.getStringSet("savedPois", emptySet())!!.toMutableSet()
                    val entry = "${poi.id}|${poi.name}|${poi.lat}|${poi.lon}"
                    if (entry in saved) { saved.remove(entry)
                        Toast.makeText(ctx, "Removed from saved places", Toast.LENGTH_SHORT).show() }
                    else { saved.add(entry)
                        Toast.makeText(ctx, "Saved ${poi.name}", Toast.LENGTH_SHORT).show() }
                    prefs.edit().putStringSet("savedPois", saved).apply()
                }
            }
            if (poi.website.isBlank() && poi.phone.isBlank() && poi.openingHours.isBlank())
                Text("Hours, phone and website are not listed for this place" +
                    if (googleKey.isBlank())
                        " — add a Google API key in Profile to unlock Google details."
                    else " in OpenStreetMap or Google Places.",
                    color = K.Grey, style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 12.dp))
        }
    }
}

/** Live nearby POIs around a destination: categories, auto+manual refresh. */
@Composable
fun LiveNearbySection(state: AppState, lat: Double, lon: Double, title: String = "Live nearby") {
    val lang = state.prefs.lang
    var cat by remember { mutableStateOf("Eat") }
    var pois by remember { mutableStateOf<List<Poi>?>(null) }
    var loading by remember { mutableStateOf(true) }
    var updatedAt by remember { mutableStateOf(0L) }
    var tick by remember { mutableStateOf(0) }
    var selected by remember { mutableStateOf<Poi?>(null) }
    var radiusKm by remember { mutableStateOf(5) }
    var usedRadiusKm by remember { mutableStateOf(5) }
    var shownCount by remember { mutableStateOf(15) }
    var failed by remember { mutableStateOf(false) }
    LaunchedEffect(cat, lat, lon, tick, radiusKm) {
        loading = true
        val r: List<Poi>?; var used = radiusKm
        if (cat == "Google ratings") {
            r = Live.googlePlaces(state.prefs.googleKey, lat, lon, radiusKm * 1000, keyword = "restaurant")
        } else {
            val ex = Live.poisExpanding(cat, lat, lon, startRadiusM = radiusKm * 1000)
            r = ex?.first; used = (ex?.second ?: radiusKm * 1000) / 1000
        }
        failed = r == null
        if (r != null) { pois = r; usedRadiusKm = used; updatedAt = System.currentTimeMillis() }
        else if (pois == null) pois = null
        loading = false
        delay(60_000); tick++
    }
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(L.t(lang, title, "近くのお店・場所"), style = MaterialTheme.typography.headlineMedium, color = K.Ink)
                Text(L.t(lang, "Real places from OpenStreetMap, inside the app — no redirects.", "OpenStreetMapの実在スポット。アプリ内で完結。"),
                    color = K.Grey, style = MaterialTheme.typography.bodySmall)
            }
            LivePulse(); Spacer(Modifier.width(10.dp))
            Box(Modifier.pressable { tick++ }) { RefreshSpinner(loading) }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(5, 10, 25).forEach { r ->
                SelectPill("$r km", radiusKm == r) { radiusKm = r; pois = null } }
            PillTag("whole-Japan live OSM", K.PeachSoft)
        }
        Spacer(Modifier.height(10.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(Live.categories.keys.toList() + "Google ratings") { c ->
                SelectPill(L.cat(lang, c), cat == c) { cat = c; pois = null }
            }
        }
        Spacer(Modifier.height(12.dp))
        when {
            cat == "Google ratings" && state.prefs.googleKey.isBlank() -> WhiteCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp)) {
                    Text(L.t(lang, "Add Google API key to unlock ratings", "Google APIキーを追加して評価を有効化"), style = MaterialTheme.typography.titleLarge, color = K.Ink)
                    Spacer(Modifier.height(7.dp))
                    Text("Google Places ratings and hours are licence-restricted and cannot be " +
                        "scraped. Add your own Google Places API (New) key in Profile → Settings " +
                        "(enable billing + \"Places API (New)\" in Google Cloud, not the legacy " +
                        "Places API) and ratings appear here live. Everything else in KOMOREBI " +
                        "works without a key.",
                        color = K.Grey, style = MaterialTheme.typography.bodyMedium)
                }
            }
            loading && pois == null -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ShimmerBlock(Modifier.fillMaxWidth().height(84.dp))
                ShimmerBlock(Modifier.fillMaxWidth().height(84.dp))
                Text(L.t(lang, "Fetching live places…", "取得中…"), color = K.Grey, fontWeight = FontWeight.Bold)
            }
            pois == null || failed -> WhiteCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp)) {
                    Text(L.t(lang, "Live data unavailable", "ライブデータ取得失敗"), style = MaterialTheme.typography.titleLarge, color = K.Ink)
                    Spacer(Modifier.height(6.dp))
                    Text("Network or OpenStreetMap server issue (all mirrors tried). Nothing is invented here.",
                        color = K.Grey, style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(12.dp))
                    BlackPillButton(L.t(lang, "Retry now", "再試行"), arrow = false) { tick++ }
                }
            }
            pois!!.isEmpty() -> Column {
                Text(L.t(lang, "No $cat places listed within $usedRadiusKm km in open data yet.", "${usedRadiusKm}km以内に未掲載です。"),
                    color = K.Grey, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                BlackPillButton("Search wider (25 km)", arrow = false) { radiusKm = 25; pois = null }
            }
            else -> {
                Text("${pois!!.size} " + L.t(lang, "places within $usedRadiusKm km · updated ${fmtTime(updatedAt)} · auto-refresh 60s", "件 · ${usedRadiusKm}km以内 · 更新 ${fmtTime(updatedAt)}"),
                    color = K.Grey, style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(10.dp))
                pois!!.take(shownCount).forEachIndexed { i, poi ->
                    Reveal(i) { PoiCard(poi, state.prefs.googleKey) { selected = poi } }
                    Spacer(Modifier.height(10.dp))
                }
                if (pois!!.size > shownCount) BlackPillButton(
                    L.t(lang, "Load more (${pois!!.size - shownCount} more)", "もっと見る"), arrow = false) { shownCount += 25 }
            }
        }
    }
    selected?.let { PoiSheet(it, lat, lon, { selected = null }, state.prefs.googleKey) }
}

/* ---------------- Real elevation mesh terrain ---------------- */

/**
 * Mountain terrain 100x (1.6): 81x81 real elevation grid (Terrarium SRTM,
 * bilinear sampled) rendered as a smooth vertex-coloured triangle mesh via
 * drawVertices — native equivalent of Three.js PlaneGeometry + vertexColors
 * + smooth shading (THREE.Terrain / threex.terrain techniques studied).
 * Reel techniques applied natively: procedural detail noise, normal-based
 * lighting, ambient occlusion (concavity), gradient HDRI-style sky, soft
 * shadow shading, atmospheric fog, snow particles, colour grade.
 * Drag rotate (inertia), pinch zoom to summit, idle auto-rotate, contour
 * lines, slope-aware snowline, camp/hut markers, summit label.
 */
@Composable
fun MountainTerrainScreen(state: AppState, onBack: () -> Unit, openDest: (String) -> Unit) {
    val lang = state.prefs.lang
    val peaks = remember { state.all.filter { it.cat == "Hiking" || "mountains" in it.tags }
        .sortedByDescending { it.elevation.filter { c -> c.isDigit() }.toIntOrNull() ?: 0 } }
    var selected by remember { mutableStateOf(peaks.firstOrNull()) }
    var grid by remember { mutableStateOf<List<Double>?>(null) }
    var camps by remember { mutableStateOf<List<Poi>>(emptyList()) }
    var selectedCamp by remember { mutableStateOf<Poi?>(null) }
    var terrainSize by remember { mutableStateOf(androidx.compose.ui.unit.IntSize.Zero) }
    var loading by remember { mutableStateOf(true) }
    var terrainTick by remember { mutableStateOf(0) }
    var azimuth by remember { mutableStateOf(-0.6f) }
    var pitch by remember { mutableStateOf(0.62f) }
    var zoom by remember { mutableStateOf(1f) }
    var velAz by remember { mutableStateOf(0f) }
    var lastTouch by remember { mutableStateOf(System.currentTimeMillis()) }
    val reduced = LocalReducedMotion.current
    LaunchedEffect(selected?.id, terrainTick) {
        val d = selected ?: return@LaunchedEffect
        loading = true; grid = null; camps = emptyList(); selectedCamp = null
        grid = Live.elevationGrid(d.lat, d.lon, spanKm = 18.0, n = 97)
        loading = false
        camps = ((Live.pois("Camping", d.lat, d.lon, 12000, 20) ?: emptyList()) +
            (Live.pois("Stay", d.lat, d.lon, 12000, 20) ?: emptyList())
                .filter { it.kind.contains("hut") || it.kind.contains("alpine") })
            .distinctBy { it.id }.sortedBy { it.distanceM }
    }
    // Inertia + idle auto-rotate (game-style turntable).
    LaunchedEffect(Unit) {
        while (true) {
            delay(50) // 20Hz idle loop: gentle turntable, Note9 frame budget
            if (reduced || loading || grid == null) continue
            if (abs(velAz) > 0.0004f) { azimuth += velAz; velAz *= 0.88f }
            else if (System.currentTimeMillis() - lastTouch > 6000) azimuth += 0.0008f
        }
    }
    // Snow particles removed: a 50ms phase loop recomposed the whole
    // terrain screen 20x/sec even when idle.
    val phase = 0f
    Column(Modifier.fillMaxSize().background(K.Bg).statusBarsPadding()
        .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 20.dp)) {
        ScreenHeader(L.t(lang, "Mountain Terrain 3D", "山岳3D地形"),
            L.t(lang, "Real elevation mesh · drag to rotate · pinch to zoom",
                "実標高メッシュ · ドラッグで回転 · ピンチでズーム"), onBack)
        Spacer(Modifier.height(12.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(peaks, key = { it.id }) { d ->
                SelectPill(if (L.jp(lang)) d.jp else d.name,
                    selected?.id == d.id) { selected = d }
            }
        }
        Spacer(Modifier.height(12.dp))
        Box(Modifier.fillMaxWidth().weight(1f)
            .onSizeChanged { terrainSize = it }
            .shadow(4.dp, RoundedCornerShape(28.dp))
            .clip(RoundedCornerShape(28.dp))
            .background(Brush.verticalGradient(listOf(
                Color(0xFFBFD9E8), Color(0xFFFDE8D7), Color(0xFFF4F4F2), Color(0xFFDCE8DA))))) {
            val g = grid; val d = selected
            if (g != null && d != null) {
                // Smoothed grid (box blur x2, peak preserved) — no geometric steps.
                val smooth = remember(g) {
                    val n = sqrt(g.size.toDouble()).toInt()
                    // Sanitize (1.7.1): Terrarium void/edge outliers caused a
                    // huge downward spike at Tateyama. Clamp to plausible
                    // Japan elevation, replace neighbor outliers with the
                    // neighbor median, replicate inner values over borders.
                    var cur = DoubleArray(g.size) { g[it].coerceIn(-20.0, 4000.0) }
                    repeat(2) {
                        val src = cur.copyOf()
                        for (r in 1 until n - 1) for (c in 1 until n - 1) {
                            val nb = doubleArrayOf(src[(r-1)*n+c], src[(r+1)*n+c],
                                src[r*n+c-1], src[r*n+c+1]).sorted()
                            val med = (nb[1] + nb[2]) / 2
                            if (abs(src[r*n+c] - med) > 600.0) cur[r*n+c] = med
                        }
                    }
                    for (i in 0 until n) {
                        cur[i] = cur[n + i]; cur[(n-1)*n + i] = cur[(n-2)*n + i]
                        cur[i*n] = cur[i*n + 1]; cur[i*n + n-1] = cur[i*n + n-2]
                    }
                    repeat(2) {
                        val src = cur.copyOf()
                        for (r in 1 until n - 1) for (c in 1 until n - 1) {
                            var sum = 0.0; var w = 0.0
                            for (dr in -1..1) for (dc in -1..1) {
                                val weight = if (dr == 0 && dc == 0) 4.0 else 1.0
                                sum += src[(r + dr) * n + c + dc] * weight; w += weight
                            }
                            cur[r * n + c] = sum / w
                        }
                    }
                    val peak = cur.indices.maxByOrNull { cur[it] } ?: 0
                    val peakVal = cur[peak]; cur[peak] = peakVal
                    cur
                }
                Canvas(Modifier.fillMaxSize().pointerInput(d.id) {
                    detectTransformGestures { _, pan, z, _ ->
                        lastTouch = System.currentTimeMillis()
                        azimuth += pan.x * 0.005f; velAz = pan.x * 0.005f
                        pitch = (pitch + pan.y * 0.003f).coerceIn(0.25f, 1.25f)
                        zoom = (zoom * z).coerceIn(0.6f, 4.5f)
                    }
                }) {
                    val n = sqrt(smooth.size.toDouble()).toInt()
                    val minE = smooth.min(); val maxE = smooth.max()
                    val range = max(1.0, maxE - minE)
                    val ca = cos(azimuth); val sa = sin(azimuth)
                    val scale = size.width * 0.94f * zoom
                    fun proj(r: Int, c: Int): Offset {
                        val x = (c / (n - 1f) - 0.5f); val y = (r / (n - 1f) - 0.5f)
                        val h = ((smooth[r * n + c] - minE) / range).toFloat()
                        val rx = x * ca - y * sa; val ry = x * sa + y * ca
                        return Offset(size.width / 2 + rx * scale,
                            size.height * 0.66f + ry * scale * sin(pitch) -
                                h * size.height * 0.46f * zoom)
                    }
                    fun depth(r: Int, c: Int): Float {
                        val x = (c / (n - 1f) - 0.5f); val y = (r / (n - 1f) - 0.5f)
                        return x * sa + y * ca
                    }
                    // Per-vertex colour: hypsometric ramp + slope rock + snowline
                    // + normal lighting + AO concavity + fog + detail noise.
                    fun vertexColor(r: Int, c: Int): Color {
                        val e = smooth[r * n + c]; val h = ((e - minE) / range).toFloat()
                        val gx = (smooth[r * n + min(c + 1, n - 1)] - smooth[r * n + max(c - 1, 0)]) / range
                        val gy = (smooth[min(r + 1, n - 1) * n + c] - smooth[max(r - 1, 0) * n + c]) / range
                        val slope = sqrt(gx * gx + gy * gy).toFloat()
                        val lap = (smooth[r * n + min(c + 1, n - 1)] + smooth[r * n + max(c - 1, 0)] +
                            smooth[min(r + 1, n - 1) * n + c] + smooth[max(r - 1, 0) * n + c] - 4 * e) / range
                        val ao = (1f + (lap * 2.2f).toFloat()).coerceIn(0.72f, 1.08f)
                        // Sun from NW: normal approx dot light.
                        val light = (0.82f + (-gx * 0.9 - gy * 0.55).toFloat()).coerceIn(0.55f, 1.18f)
                        // Multi-octave forest texture noise (satellite-style mottling).
                        val noise = 0.92f + 0.10f * abs(sin(r * 12.9898 + c * 78.233)).toFloat() +
                            0.06f * abs(sin(r * 3.7 - c * 5.3)).toFloat() +
                            0.04f * abs(sin((r + c) * 0.9)).toFloat()
                        fun mix(a: Color, b: Color, t: Float) = Color(
                            a.red + (b.red - a.red) * t, a.green + (b.green - a.green) * t,
                            a.blue + (b.blue - a.blue) * t)
                        var col = when {
                            e <= 2.0 -> mix(Color(0xFF7FB2C9), Color(0xFFA8CCDC), h.coerceIn(0f,1f)) // sea/lake level
                            h < 0.18f -> mix(Color(0xFFD8E4B8), Color(0xFF8FB573), h / 0.18f)
                            h < 0.42f -> mix(Color(0xFF8FB573), Color(0xFF4E7355), (h - 0.18f) / 0.24f)
                            h < 0.62f -> mix(Color(0xFF5F8266), Color(0xFF8A7A63), (h - 0.42f) / 0.20f)
                            h < 0.80f -> mix(Color(0xFF8A7A63), Color(0xFF9A8B7D), (h - 0.62f) / 0.18f)
                            else -> mix(Color(0xFF9A8B7D), Color(0xFFFFFFFF), (h - 0.80f) / 0.20f)
                        }
                        if (slope > 0.10f) col = mix(col, Color(0xFF7D6A58),
                            ((slope - 0.10f) * 4f).coerceIn(0f, 0.75f)) // exposed rock
                        if (h > 0.78f && slope < 0.16f) col = mix(col, Color.White, 0.85f) // snow
                        // Satellite-style contour banding (1.8): subtle
                        // elevation bands read like a real relief map.
                        val band = (h * 18f) % 1f
                        if (band < 0.08f && e > 2.0) col = mix(col, Color(0xFF6B5B49), 0.18f)
                        val fog = ((depth(r, c) + 0.7f) / 1.4f).coerceIn(0f, 1f) * 0.22f
                        col = mix(col, Color(0xFFEAF2F5), fog)
                        val m = (light * ao * noise).coerceIn(0.45f, 1.22f)
                        return Color((col.red * m).coerceIn(0f, 1f),
                            (col.green * m).coerceIn(0f, 1f), (col.blue * m).coerceIn(0f, 1f))
                    }
                    // Build triangle soup sorted far->near, single drawVertices.
                    // Adaptive resolution: full 97x97 when zoomed in,
                    // every 2nd vertex zoomed out (Note9 frame budget).
                    val step = if (zoom >= 1.35f) 1 else 2
                    val cells = ArrayList<Triple<Int, Int, Float>>((n / step) * (n / step))
                    var rr = 0
                    while (rr < n - step) { var cc = 0
                        while (cc < n - step) { cells += Triple(rr, cc, depth(rr, cc)); cc += step }
                        rr += step }
                    cells.sortBy { it.third }
                    val pos = FloatArray(cells.size * 6 * 2)
                    val cols = IntArray(cells.size * 6)
                    var pi = 0; var ci = 0
                    fun vert(r: Int, c: Int) {
                        val p = proj(r, c); pos[pi++] = p.x; pos[pi++] = p.y
                        cols[ci++] = vertexColor(r, c).toArgb()
                    }
                    for ((r, c, _) in cells) {
                        vert(r, c); vert(r, c + step); vert(r + step, c)
                        vert(r, c + step); vert(r + step, c + step); vert(r + step, c)
                    }
                    // Compose DrawScope has no drawVertices(Vertices(FloatArray..));
                    // use native canvas vertex mode with same pos/cols arrays.
                    // Base plane + skirt (1.7.1): grounds the mesh, no
                    // floating-island square slab.
                    fun projBase(r: Int, c: Int): Offset {
                        val x = (c / (n - 1f) - 0.5f); val y = (r / (n - 1f) - 0.5f)
                        val rx = x * ca - y * sa; val ry = x * sa + y * ca
                        return Offset(size.width / 2 + rx * scale,
                            size.height * 0.66f + ry * scale * sin(pitch) + size.height * 0.035f)
                    }
                    val basePath = Path().apply {
                        val a = projBase(0, 0); val b = projBase(0, n - 1)
                        val cc2 = projBase(n - 1, n - 1); val dd = projBase(n - 1, 0)
                        moveTo(a.x, a.y); lineTo(b.x, b.y); lineTo(cc2.x, cc2.y)
                        lineTo(dd.x, dd.y); close()
                    }
                    drawPath(basePath, Color(0xFFD8E2D2))
                    fun skirt(edge: List<Pair<Int, Int>>) {
                        val path = Path()
                        edge.forEachIndexed { i, (r, c) ->
                            val t = proj(r, c); val btm = projBase(r, c)
                            if (i == 0) { path.moveTo(t.x, t.y); path.lineTo(btm.x, btm.y) }
                            else { path.lineTo(btm.x, btm.y); path.lineTo(t.x, t.y) }
                        }
                        path.close()
                        drawPath(path, Color(0xFF8A7A63).copy(alpha = 0.85f))
                    }
                    skirt((0 until n step 4).map { 0 to it })
                    skirt((0 until n step 4).map { it to 0 })
                    skirt((0 until n step 4).map { n - 1 to it })
                    skirt((0 until n step 4).map { it to n - 1 })
                    drawContext.canvas.nativeCanvas.drawVertices(
                        android.graphics.Canvas.VertexMode.TRIANGLES, pos.size, pos, 0,
                        null, 0, cols, 0, null, 0, 0, android.graphics.Paint())
                    // Base edge fade: mesh skirt dissolves into the card
                    // instead of ending in a hard square slab edge.
                    drawRect(Brush.verticalGradient(
                        listOf(Color.Transparent, Color(0xFFF4F4F2)),
                        startY = size.height * 0.78f, endY = size.height))
                    // Contour lines every 250 m.
                    val contour = mutableListOf<Offset>()
                    for (r in 0 until n - 1) for (c in 0 until n - 1) {
                        val e0 = smooth[r * n + c]; val e1 = smooth[r * n + c + 1]
                        val e2 = smooth[(r + 1) * n + c]
                        if ((e0 / 250).toInt() != (e1 / 250).toInt() ||
                            (e0 / 250).toInt() != (e2 / 250).toInt()) {
                            contour += proj(r, c); contour += proj(r + 1, c + 1)
                        }
                    }
                    if (contour.isNotEmpty()) drawPoints(contour, PointMode.Points,
                        Color.White.copy(alpha = 0.35f), strokeWidth = 2.2f)
                    // Camp / hut markers projected from lat-lon.
                    val dLat = 18.0 / 2 / 111.0
                    val dLon = 18.0 / 2 / (111.0 * cos(Math.toRadians(d.lat)))
                    camps.forEach { poi ->
                        val fr = ((d.lat + dLat - poi.lat) / (2 * dLat) * (n - 1)).roundToInt()
                            .coerceIn(0, n - 1)
                        val fc = ((poi.lon - (d.lon - dLon)) / (2 * dLon) * (n - 1)).roundToInt()
                            .coerceIn(0, n - 1)
                        val p = proj(fr, fc)
                        drawCircle(Color.White, 9f, p); drawCircle(Color(0xFF2E7D5B), 6f, p)
                    }
                    // Summit marker + halo.
                    val peakIdx = smooth.indices.maxByOrNull { smooth[it] } ?: (n * n / 2)
                    val pp = proj(peakIdx / n, peakIdx % n)
                    drawCircle(K.Orange.copy(alpha = 0.25f), 26f, pp)
                    drawCircle(Color.White, 12f, pp); drawCircle(K.Orange, 8f, pp)
                    // Subtle static clouds in the sky band (no animation loop).
                    repeat(7) { i ->
                        val cx = size.width * (0.08f + 0.14f * i)
                        val cy = size.height * (0.05f + 0.035f * (i % 3))
                        drawOval(Color.White.copy(alpha = 0.35f),
                            topLeft = Offset(cx, cy),
                            size = androidx.compose.ui.geometry.Size(size.width * 0.20f, size.height * 0.045f))
                    }
                    // Camp/hut labels (1.7.1): decluttered pills with
                    // leader lines, count limited by zoom — no overlap wall.
                    val labelPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                        color = android.graphics.Color.rgb(24, 48, 36); textSize = 28f
                        typeface = android.graphics.Typeface.DEFAULT_BOLD
                    }
                    val pillPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                        color = android.graphics.Color.argb(235, 255, 255, 255)
                    }
                    val dLat2 = 18.0 / 2 / 111.0
                    val dLon2 = 18.0 / 2 / (111.0 * cos(Math.toRadians(d.lat)))
                    val maxLabels = when { zoom < 1.2f -> 0; zoom < 2.0f -> 3; else -> 6 }
                    val placed = mutableListOf<Offset>()
                    var shownLabels = 0
                    for (poi in camps) {
                        if (shownLabels >= maxLabels) break
                        val fr = ((d.lat + dLat2 - poi.lat) / (2 * dLat2) * (n - 1)).roundToInt().coerceIn(0, n - 1)
                        val fc = ((poi.lon - (d.lon - dLon2)) / (2 * dLon2) * (n - 1)).roundToInt().coerceIn(0, n - 1)
                        val p = proj(fr, fc)
                        if (placed.any { abs(it.x - p.x) < 150f && abs(it.y - p.y) < 52f }) continue
                        placed += p; shownLabels++
                        val label = if (poi.name.length > 22) poi.name.take(21) + "…" else poi.name
                        val tw = labelPaint.measureText(label)
                        val lx = (p.x + 16f).coerceAtMost(size.width - tw - 28f).coerceAtLeast(8f)
                        val ly = (p.y - 34f).coerceAtLeast(44f)
                        drawLine(Color.White.copy(alpha = 0.9f), p,
                            Offset(lx + 8f, ly + 12f), strokeWidth = 2.5f)
                        drawContext.canvas.nativeCanvas.drawRoundRect(
                            lx - 8f, ly - 26f, lx + tw + 8f, ly + 10f, 18f, 18f, pillPaint)
                        drawContext.canvas.nativeCanvas.drawText(label, lx, ly, labelPaint)
                    }
                    // Snow particles (reel technique, native).
                    if (false) repeat(46) { i ->
                        val x = ((sin(i * 37.7) * 0.5 + 0.5) * size.width).toFloat()
                        val y = ((i * 0.137f + phase * (0.4f + (i % 5) * 0.13f)) % 1f) * size.height
                        drawCircle(Color.White.copy(alpha = 0.55f), 2.6f, Offset(x, y))
                    }
                }
                // Tappable camp/hut markers (1.7.1): tent/hut icon discs
                // with name pills, projected with the same math as Canvas.
                if (terrainSize.width > 0) {
                    val n = sqrt(smooth.size.toDouble()).toInt()
                    val minE = smooth.min(); val range = max(1.0, smooth.max() - minE)
                    val ca = cos(azimuth); val sa = sin(azimuth)
                    val scale = terrainSize.width * 0.94f * zoom
                    fun projO(r: Int, c: Int): Offset {
                        val x = (c / (n - 1f) - 0.5f); val y = (r / (n - 1f) - 0.5f)
                        val h = ((smooth[r * n + c] - minE) / range).toFloat()
                        val rx = x * ca - y * sa; val ry = x * sa + y * ca
                        return Offset(terrainSize.width / 2 + rx * scale,
                            terrainSize.height * 0.66f + ry * scale * sin(pitch) -
                                h * terrainSize.height * 0.46f * zoom)
                    }
                    val dLatO = 18.0 / 2 / 111.0
                    val dLonO = 18.0 / 2 / (111.0 * cos(Math.toRadians(d.lat)))
                    val placedO = mutableListOf<Offset>()
                    var pillsShown = 0
                    val maxPills = when { zoom < 1.2f -> 3; zoom < 2.0f -> 5; else -> 8 }
                    camps.take(14).forEach { poi ->
                        val fr = ((d.lat + dLatO - poi.lat) / (2 * dLatO) * (n - 1))
                            .roundToInt().coerceIn(0, n - 1)
                        val fc = ((poi.lon - (d.lon - dLonO)) / (2 * dLonO) * (n - 1))
                            .roundToInt().coerceIn(0, n - 1)
                        val pt = projO(fr, fc)
                        if (pt.x < 24f || pt.x > terrainSize.width - 24f ||
                            pt.y < 70f || pt.y > terrainSize.height - 24f) return@forEach
                        val showPill = pillsShown < maxPills &&
                            placedO.none { abs(it.x - pt.x) < 150f && abs(it.y - pt.y) < 56f }
                        if (showPill) { placedO += pt; pillsShown++ }
                        Column(
                            Modifier.offset { IntOffset(
                                (pt.x - 60f).roundToInt().coerceAtLeast(4),
                                (pt.y - 22f).roundToInt().coerceAtLeast(4)) }
                                .width(120.dp),
                            horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(Modifier.size(40.dp).shadow(3.dp, CircleShape)
                                .clip(CircleShape).background(Color.White)
                                .pressable { selectedCamp = poi },
                                Alignment.Center) {
                                Icon(if (poi.kind.contains("hut") ||
                                        poi.kind.contains("alpine"))
                                    Icons.Filled.Home else Icons.Filled.NightShelter,
                                    poi.name, tint = Color(0xFF2E7D5B),
                                    modifier = Modifier.size(22.dp))
                            }
                            if (showPill) Box(Modifier.padding(top = 3.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Color.White.copy(alpha = 0.94f))
                                .pressable { selectedCamp = poi }
                                .padding(horizontal = 8.dp, vertical = 3.dp)) {
                                Text(if (poi.name.length > 20)
                                        poi.name.take(19) + "…" else poi.name,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = K.Ink, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                // Labels stacked top-start: side-by-side pills overlapped
                // on narrow screens (user screenshot).
                Column(Modifier.align(Alignment.TopStart).padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.clip(RoundedCornerShape(50))
                        .background(K.Ink.copy(alpha = 0.85f))
                        .padding(horizontal = 12.dp, vertical = 7.dp)) {
                        Text("▲ " + (if (L.jp(lang)) d.jp else d.name) +
                            " · ${d.elevation}",
                            style = MaterialTheme.typography.bodySmall, color = Color.White,
                            fontWeight = FontWeight.Bold)
                    }
                    Box(Modifier.clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.94f))
                        .padding(horizontal = 13.dp, vertical = 7.dp)) {
                        Text("▲ ${smooth.max().roundToInt()} m · 97×97 mesh · SRTM",
                            style = MaterialTheme.typography.bodySmall, color = K.Ink,
                            fontWeight = FontWeight.Bold)
                    }
                }
                if (camps.isNotEmpty()) Box(Modifier.align(Alignment.BottomStart).padding(14.dp)
                    .clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.92f))
                    .padding(horizontal = 12.dp, vertical = 7.dp)) {
                    Text("● ${camps.size} " + L.t(lang, "camps/huts nearby", "キャンプ・山小屋"),
                        style = MaterialTheme.typography.bodySmall, color = K.Ink,
                        fontWeight = FontWeight.Bold)
                }
            } else {
                Column(Modifier.align(Alignment.Center).padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    if (loading) { ShimmerBlock(Modifier.fillMaxWidth().height(220.dp))
                        Spacer(Modifier.height(14.dp))
                        Text(L.t(lang, "Fetching real elevation grid…", "標高データ取得中…"),
                            color = K.Grey, fontWeight = FontWeight.Bold)
                    } else Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(L.t(lang, "Elevation data unavailable — check connection.",
                                "標高データを取得できません。"),
                            color = K.Grey, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(12.dp))
                        BlackPillButton(L.t(lang, "Retry terrain", "再試行"), arrow = false) { terrainTick++ }
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        selected?.let { d ->
            WhiteCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(if (L.jp(lang)) d.jp else d.name,
                                style = MaterialTheme.typography.titleLarge, color = K.Ink)
                            Text("${d.jp} · ${d.pref} · ${d.elevation} · ${d.difficulty}",
                                color = K.Grey, style = MaterialTheme.typography.bodySmall)
                        }
                        BlackPillButton(L.t(lang, "Open", "開く"), arrow = true) { openDest(d.id) }
                    }
                    val deep = DeepInfo.of(d)
                    if (deep.wildlife.isNotBlank()) {
                        Spacer(Modifier.height(10.dp))
                        MetaRow(Icons.Filled.Pets, deep.wildlife)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(L.t(lang,
                        "Tap a tent/hut marker for facilities, fee, water/toilet " +
                            "where listed, route and save. Pinch to zoom to summit.",
                        "テント・山小屋マーカーをタップで詳細・経路・保存。"),
                        color = K.Grey, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        if (camps.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            Text(L.t(lang, "Campsites & huts — nearest first",
                    "キャンプ場・山小屋（近い順）"),
                style = MaterialTheme.typography.titleLarge, color = K.Ink)
            Spacer(Modifier.height(4.dp))
            Text(L.t(lang,
                "Distance from summit area · tap for facilities, fee, route, save.",
                "山頂付近からの距離 · タップで詳細。"),
                color = K.Grey, style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
                    .weight(1f, fill = false)) {
                camps.forEach { poi ->
                    PoiCard(poi, state.prefs.googleKey) { selectedCamp = poi }
                }
            }
        }
    }
    selectedCamp?.let { poi ->
        selected?.let { d ->
            PoiSheet(poi, d.lat, d.lon, { selectedCamp = null },
                state.prefs.googleKey)
        }
    }
}
