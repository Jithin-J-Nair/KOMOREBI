package com.komorebi.japan.ui

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.zIndex
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.komorebi.japan.data.Images
import com.komorebi.japan.data.Live
import com.komorebi.japan.data.Poi
import com.komorebi.japan.data.clusterPois
import kotlinx.coroutines.delay
import com.komorebi.japan.data.Logic
import com.komorebi.japan.data.Railways
import com.komorebi.japan.data.Seed
import com.komorebi.japan.data.Store
import com.komorebi.japan.model.*
import kotlinx.coroutines.launch
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import java.time.LocalDate
import java.time.LocalTime

enum class Tab(val label: String) { Discover("Discover"), Explore("Explore"), Trips("Trips"), Saved("Saved"), Profile("Profile") }

class AppState(val store: Store) {
    var loaded by mutableStateOf(false)
    var prefs by mutableStateOf(Prefs())
    var saved by mutableStateOf<List<String>>(emptyList())
    var trips by mutableStateOf<List<Trip>>(emptyList())
    var collections by mutableStateOf<List<PlaceCollection>>(listOf(PlaceCollection("Dream Japan Trip")))
    var custom by mutableStateOf<List<Destination>>(emptyList())
    var recent by mutableStateOf<List<String>>(emptyList())
    var wallet by mutableStateOf<List<WalletItem>>(emptyList())
    var searchHistory by mutableStateOf<List<String>>(emptyList())
    var feedback by mutableStateOf<List<String>>(emptyList()) // "up:id" / "down:id"
    var offlinePack by mutableStateOf<String?>(null)
    val all: List<Destination> get() = Seed.destinations + custom.filter { it.published }
    fun byId(id: String) = all.firstOrNull { it.id == id } ?: Seed.destinations.firstOrNull { it.id == id }
        ?: custom.firstOrNull { it.id == id }
}

@Composable
fun KomorebiRoot(store: Store, deepLinkDest: String? = null) {
    val state = remember { AppState(store) }
    val scope = rememberCoroutineScope()
    var tab by remember { mutableStateOf(Tab.Discover) }
    var detailId by remember { mutableStateOf<String?>(deepLinkDest) }
    var showSearch by remember { mutableStateOf(false) }
    var showSafety by remember { mutableStateOf(false) }
    var showAdmin by remember { mutableStateOf(false) }
    var showConcierge by remember { mutableStateOf(false) }
    var showWallet by remember { mutableStateOf(false) }
    var showPhoto by remember { mutableStateOf(false) }
    var showRail by remember { mutableStateOf(false) }
    var showCulture by remember { mutableStateOf(false) }
    var showHidden by remember { mutableStateOf(false) }
    var showHiking by remember { mutableStateOf(false) }
    var showPrefectures by remember { mutableStateOf(false) }
    var showCredits by remember { mutableStateOf(false) }
    var showAr by remember { mutableStateOf(false) }
    var showRoute by remember { mutableStateOf(false) }
    var showTerrain by remember { mutableStateOf(false) }
    var showToday by remember { mutableStateOf(false) }
    var showStudio by remember { mutableStateOf(false) }
    var showPhrases by remember { mutableStateOf(false) }
    var showHelp by remember { mutableStateOf(false) }
    var tripRouteId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        state.prefs = store.loadPrefs(); state.saved = store.loadSaved(); state.trips = store.loadTrips()
        state.collections = store.loadCollections(); state.custom = store.loadCustom()
        state.recent = store.loadRecent(); state.wallet = store.loadWallet()
        state.searchHistory = store.loadList("searchHistory")
        state.feedback = store.loadList("feedback")
        state.offlinePack = store.loadText("offlinePack")
        state.loaded = true
    }
    fun persist() { scope.launch {
        store.savePrefs(state.prefs); store.saveSaved(state.saved); store.saveTrips(state.trips)
        store.saveCollections(state.collections); store.saveCustom(state.custom)
        store.saveRecent(state.recent); store.saveWallet(state.wallet)
        store.saveList("searchHistory", state.searchHistory)
        store.saveList("feedback", state.feedback)
        state.offlinePack?.let { store.saveText("offlinePack", it) }
    } }
    fun openDest(id: String) {
        detailId = id
        state.recent = (listOf(id) + state.recent.filter { it != id }).take(8); persist()
    }

    val density = androidx.compose.ui.platform.LocalDensity.current
    CompositionLocalProvider(
        androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(
            density.density, if (state.prefs.largeText) 1.22f else density.fontScale)) {
    KomorebiTheme(state.prefs.dark) {
      CompositionLocalProvider(LocalReducedMotion provides rememberReducedMotion(state.prefs.reducedMotion)) {
        Surface(Modifier.fillMaxSize(), color = K.Bg) {
            val screenKey = when {
                !state.loaded -> "loading"; !state.prefs.onboarded -> "onboarding"
                detailId != null -> "detail-$detailId"; showSearch -> "search"; showSafety -> "safety"
                showAdmin -> "admin"; showConcierge -> "concierge"; showWallet -> "wallet"
                showPhoto -> "photo"; showRail -> "rail"; showCulture -> "culture"
                showHidden -> "hidden"; showHiking -> "hiking"
                showPrefectures -> "prefectures"; showCredits -> "credits"
                showAr -> "ar"; showRoute -> "route"; showTerrain -> "terrain"
                showToday -> "today"; showStudio -> "studio"; showPhrases -> "phrases"; showHelp -> "help"
                tripRouteId != null -> "triproute-$tripRouteId"; else -> "main"
            }
            // 1.7 transition system: ONE duration/easing everywhere (220ms),
            // fade + small slide only. No scale: scaling heavy screens (map,
            // image lists) forces expensive first-frame relayout = jank.
            // Tabs are NOT in this AnimatedContent (key "main"): visited tab
            // screens stay composed below, so switching never reloads the
            // map or images.
            AnimatedContent(targetState = screenKey, label = "screen",
                transitionSpec = {
                    // Detail opens shared-element style: hero scale + rise.
                    if (targetState.startsWith("detail-"))
                        (fadeIn(MotionTokens.tween(MotionTokens.Slow)) +
                            scaleIn(MotionTokens.tween(MotionTokens.Slow), initialScale = 0.94f) +
                            slideInVertically(MotionTokens.tween(MotionTokens.Slow)) { it / 14 }) togetherWith
                            fadeOut(MotionTokens.tween(MotionTokens.Fast))
                    else (fadeIn(MotionTokens.tween(MotionTokens.Base)) +
                        slideInHorizontally(MotionTokens.tween(MotionTokens.Base)) { it / 18 }) togetherWith
                        fadeOut(MotionTokens.tween(MotionTokens.Fast))
                }) { key ->
            when {
                !state.loaded -> LoadingSkeleton()
                !state.prefs.onboarded -> Onboarding(state) { persist() }
                detailId != null -> state.byId(detailId!!)?.let { d ->
                    DestinationDetail(state, d, onBack = { detailId = null }, openDest = ::openDest, persist = ::persist)
                } ?: run { detailId = null }
                showSearch -> SearchScreen(state, onBack = { showSearch = false }, persist = ::persist, openDest = { showSearch = false; openDest(it) })
                showSafety -> SafetyScreen { showSafety = false }
                showAdmin -> AdminScreen(state, onBack = { showAdmin = false }, persist = ::persist)
                showConcierge -> ConciergeScreen(state, onBack = { showConcierge = false },
                    onCreated = { showConcierge = false; tab = Tab.Trips; persist() })
                showWallet -> WalletScreen(state, onBack = { showWallet = false }, persist = ::persist)
                showPhoto -> PhotographyScreen(state, onBack = { showPhoto = false }, openDest = { showPhoto = false; openDest(it) })
                showRail -> RailwayScreen(state, onBack = { showRail = false }, openDest = { showRail = false; openDest(it) })
                showCulture -> CultureScreen(state, onBack = { showCulture = false }, openDest = { showCulture = false; openDest(it) })
                showHidden -> CollectionScreen(state, "Hidden Japan",
                    "Lesser-known places most visitors never reach — go gently, leave no trace.",
                    Logic.hiddenGems(state.all), onBack = { showHidden = false },
                    openDest = { showHidden = false; openDest(it) })
                showHiking -> CollectionScreen(state, "Hiking Japan",
                    "Mountains, gorges and trails. Check weather, gear and official trail status before you go.",
                    Logic.hiking(state.all), onBack = { showHiking = false },
                    openDest = { showHiking = false; openDest(it) }, hiking = true)
                showPrefectures -> PrefectureScreen(state, onBack = { showPrefectures = false },
                    openDest = { showPrefectures = false; openDest(it) })
                showCredits -> CreditsScreen(state, onBack = { showCredits = false },
                    openDest = { showCredits = false; openDest(it) })
                showAr -> ArScreen(state, onBack = { showAr = false },
                    openDest = { showAr = false; openDest(it) })
                showRoute -> RouteScreen(state, onBack = { showRoute = false },
                    openDest = { showRoute = false; openDest(it) })
                showTerrain -> MountainTerrainScreen(state, onBack = { showTerrain = false },
                    openDest = { showTerrain = false; openDest(it) })
                showToday -> TodayScreen(state, onBack = { showToday = false },
                    openDest = { showToday = false; openDest(it) },
                    onPhrases = { showToday = false; showPhrases = true },
                    onSafety = { showToday = false; showSafety = true })
                showStudio -> StudioScreen(state, onBack = { showStudio = false },
                    openDest = { showStudio = false; openDest(it) },
                    onWallet = { showStudio = false; showWallet = true },
                    onPhoto = { showStudio = false; showPhoto = true },
                    onRail = { showStudio = false; showRail = true },
                    onCulture = { showStudio = false; showCulture = true },
                    onHidden = { showStudio = false; showHidden = true },
                    onConcierge = { showStudio = false; showConcierge = true },
                    goTrips = { showStudio = false; tab = Tab.Trips },
                    persist = ::persist)
                showPhrases -> PhrasesScreen { showPhrases = false }
                showHelp -> HelpScreen { showHelp = false }
                tripRouteId != null -> TripRouteScreen(state, tripRouteId!!,
                    onBack = { tripRouteId = null },
                    openDest = { tripRouteId = null; openDest(it) })
                else -> Scaffold(
                    containerColor = K.Bg,
                    bottomBar = { BottomNav(tab, state.prefs.lang) { tab = it } }
                ) { pad ->
                    // Keep-alive tabs: a visited section stays composed
                    // (map tiles, scroll position, decoded images survive),
                    // inactive ones are alpha-0 + non-interactive. Crossfade
                    // is graphicsLayer-only, so no recomposition storm.
                    val visited = remember { mutableStateListOf(tab) }
                    LaunchedEffect(tab) { if (tab !in visited) visited.add(tab) }
                    Box(Modifier.padding(pad).fillMaxSize()) {
                      Tab.entries.filter { it in visited }.forEach { t ->
                        val active = t == tab
                        val a by animateFloatAsState(if (active) 1f else 0f,
                            MotionTokens.tween(MotionTokens.Base), label = "tabFade")
                        val dx by animateFloatAsState(
                            if (active) 0f else if (t.ordinal < tab.ordinal) -26f else 26f,
                            MotionTokens.tween(MotionTokens.Base), label = "tabSlide")
                        val tsc by animateFloatAsState(if (active) 1f else 0.985f,
                            MotionTokens.tween(MotionTokens.Base), label = "tabScale")
                        Box(Modifier.fillMaxSize()
                            .zIndex(if (active) 1f else 0f)
                            .graphicsLayer { alpha = a; translationX = dx; scaleX = tsc; scaleY = tsc }
                            .then(if (active) Modifier else Modifier.pointerInput(Unit) {
                                awaitPointerEventScope { while (true) {
                                    awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                                        .changes.forEach { it.consume() } } } })) {
                        when (t) {
                            Tab.Discover -> Discover(state, openDest = ::openDest, onSearch = { showSearch = true },
                                onConcierge = { showConcierge = true }, goExplore = { tab = Tab.Explore },
                                goTrips = { tab = Tab.Trips }, persist = ::persist,
                                onPhoto = { showPhoto = true }, onRail = { showRail = true },
                                onCulture = { showCulture = true }, onWallet = { showWallet = true },
                                onHidden = { showHidden = true }, onHiking = { showHiking = true },
                                onPrefectures = { showPrefectures = true },
                                onAr = { showAr = true }, onRoute = { showRoute = true },
                                onTerrain = { showTerrain = true }, onToday = { showToday = true },
                                onStudio = { showStudio = true })
                            Tab.Explore -> Explore(state, openDest = ::openDest, goDiscover = { tab = Tab.Discover },
                                onTerrain = { showTerrain = true }, onAr = { showAr = true })
                            Tab.Trips -> TripsScreen(state, persist = ::persist, openDest = ::openDest, onConcierge = { showConcierge = true },
                                onTripRoute = { tripRouteId = it })
                            Tab.Saved -> SavedScreen(state, persist = ::persist, openDest = ::openDest)
                            Tab.Profile -> ProfileScreen(state, persist = ::persist,
                                onSafety = { showSafety = true }, onAdmin = { showAdmin = true },
                                onWallet = { showWallet = true }, onCredits = { showCredits = true },
                                onHelp = { showHelp = true }, onPhrases = { showPhrases = true },
                                onStudio = { showStudio = true })
                        }
                        }
                      }
                    }
                }
            }
            }
        }
      }
    }
    }
}

/** White bottom nav: grey inactive, black active, NO indicator pill (reference). */
@Composable
fun BottomNav(tab: Tab, lang: String = "English", onTab: (Tab) -> Unit) {
    val icons = listOf(Icons.Filled.Explore, Icons.Filled.Map, Icons.Filled.Luggage,
        Icons.Filled.Bookmark, Icons.Filled.Person)
    val haptic = LocalHapticFeedback.current
    Surface(color = Color.White, shadowElevation = 4.dp) {
      Column {
        MorphDot((tab.ordinal + 0.5f) / Tab.entries.size,
            Modifier.fillMaxWidth().padding(horizontal = 8.dp).height(8.dp))
        Row(Modifier.fillMaxWidth().navigationBarsPadding()
            .padding(horizontal = 8.dp, vertical = 8.dp)) {
            Tab.entries.forEachIndexed { i, t ->
                val active = tab == t
                val tint by animateColorAsState(if (active) K.Ink else Color(0xFFB9B9B4),
                    MotionTokens.tween(MotionTokens.Base), label = "navTint")
                val iconScale by animateFloatAsState(if (active) 1.16f else 1f,
                    spring(dampingRatio = 0.5f, stiffness = 420f), label = "navIcon")
                val iconLift by animateFloatAsState(if (active) -3f else 0f,
                    MotionTokens.tween(MotionTokens.Base), label = "navLift")
                val pillA by animateFloatAsState(if (active) 1f else 0f,
                    MotionTokens.tween(MotionTokens.Base), label = "navPill")
                Column(Modifier.weight(1f).heightIn(min = 56.dp).clip(RoundedCornerShape(20.dp))
                    .semantics { selected = active; contentDescription = t.label + " tab" }
                    .pressable {
                        haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                        onTab(t)
                    }.padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.clip(RoundedCornerShape(50))
                        .background(K.PeachSoft.copy(alpha = pillA))
                        .padding(horizontal = 16.dp, vertical = 3.dp),
                        contentAlignment = Alignment.Center) {
                        Icon(icons[i], t.label, tint = tint,
                            modifier = Modifier.size(26.dp).graphicsLayer {
                                scaleX = iconScale; scaleY = iconScale; translationY = iconLift })
                    }
                    Spacer(Modifier.height(3.dp))
                    Text(com.komorebi.japan.data.L.tab(lang, t.label), color = tint, style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (active) FontWeight.ExtraBold else FontWeight.Bold)
                }
            }
        }
      }
    }
}

/* ---------------- Generated warm art (no teal mountains) ---------------- */

/** Vibrant orange-vermilion gradient with soft abstract light blobs (reference hero). */
@Composable
fun OrangeHeroArt(modifier: Modifier = Modifier) {
  Box(modifier) {
    Canvas(Modifier.matchParentSize().background(Brush.linearGradient(
        listOf(Color(0xFFFF3D00), Color(0xFFFF6A00), Color(0xFFFF9E57), Color(0xFFFFC08A)),
        start = Offset(0f, 0f), end = Offset(900f, 900f)))) {
        drawCircle(Color.White.copy(alpha = 0.28f), size.minDimension * 0.55f,
            Offset(size.width * 0.92f, size.height * 0.08f))
        drawCircle(Color(0xFFFFD9B0).copy(alpha = 0.55f), size.minDimension * 0.38f,
            Offset(size.width * 0.82f, size.height * 0.72f))
        drawCircle(Color(0xFFD92E00).copy(alpha = 0.35f), size.minDimension * 0.48f,
            Offset(size.width * 0.02f, size.height * 0.18f))
        drawCircle(Color.White.copy(alpha = 0.16f), size.minDimension * 0.30f,
            Offset(size.width * 0.28f, size.height * 0.95f))
    }
    LightSweep(Modifier.matchParentSize())
  }
}

/**
 * Per-destination generated art: warm orange/peach/rose/amber sky, pale sun disc,
 * layered rounded hills in terracotta/rust tones. Never dark teal, never sharp peaks.
 */
@Composable
fun HeroArt(d: Destination, modifier: Modifier = Modifier, drift: Float = 0f) {
    // skyTop, skyBottom, sun, hillFar, hillNear
    val palettes = listOf(
        listOf(Color(0xFFFF7A2F), Color(0xFFFFC08A), Color(0xFFFFF3E2), Color(0xFFE86A3C), Color(0xFFB84A2B)),
        listOf(Color(0xFFF26D5B), Color(0xFFF9C29B), Color(0xFFFFF0E0), Color(0xFFD95D43), Color(0xFF9E3B2E)),
        listOf(Color(0xFFFF9E45), Color(0xFFFFD9A8), Color(0xFFFFF6E8), Color(0xFFF08A4B), Color(0xFFC05A30)),
        listOf(Color(0xFFE86A7A), Color(0xFFF6C9B8), Color(0xFFFFF0E8), Color(0xFFD96C5F), Color(0xFFA34A3F)),
        listOf(Color(0xFFFF6A3D), Color(0xFFF9B98A), Color(0xFFFFF3E2), Color(0xFFE0703F), Color(0xFF8F3B26)),
        listOf(Color(0xFFF2A65A), Color(0xFFFFE0B8), Color(0xFFFFF8EC), Color(0xFFE08A52), Color(0xFFB45F36))
    )
    val p = palettes[(d.id.hashCode() and Int.MAX_VALUE) % palettes.size]
    val seed = (d.id.hashCode() and 0xFF) / 255f
    Canvas(modifier.background(Brush.verticalGradient(listOf(p[0], p[1])))) {
        // soft light blob + sun disc
        drawCircle(Color.White.copy(alpha = 0.22f), size.minDimension * 0.42f,
            Offset(size.width * 0.88f, size.height * 0.05f))
        drawCircle(p[2], size.minDimension * 0.17f,
            Offset(size.width * (0.66f + seed * 0.18f + drift * 0.04f),
                size.height * (0.32f - drift * 0.03f)))
        // far rounded hill
        val far = Path().apply {
            moveTo(0f, size.height)
            cubicTo(size.width * 0.18f, size.height * 0.52f, size.width * 0.34f, size.height * 0.48f,
                size.width * 0.52f, size.height * 0.66f)
            cubicTo(size.width * 0.70f, size.height * 0.82f, size.width * 0.84f, size.height * 0.58f,
                size.width, size.height * 0.70f)
            lineTo(size.width, size.height); close()
        }
        drawPath(far, p[3].copy(alpha = 0.85f))
        // near rounded hill
        val near = Path().apply {
            moveTo(0f, size.height)
            cubicTo(size.width * 0.22f, size.height * 0.68f, size.width * 0.40f, size.height * 0.74f,
                size.width * 0.60f, size.height * 0.86f)
            cubicTo(size.width * 0.78f, size.height * 0.96f, size.width * 0.90f, size.height * 0.82f,
                size.width, size.height * 0.90f)
            lineTo(size.width, size.height); close()
        }
        drawPath(near, p[4])
    }
}

/* ---------------- Shared building blocks ---------------- */


/** Real bundled photo (Wikimedia Commons, license-verified) with warm-art fallback. */
@Composable
fun DestImage(d: Destination, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    var bmp by remember(d.id) { mutableStateOf(DestImageCache.get(d.id)) }
    LaunchedEffect(d.id) {
        if (bmp == null) bmp = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            runCatching {
                val bytes = ctx.assets.open("images/${d.id}.jpg").use { it.readBytes() }
                val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
                android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                var sample = 1
                while (bounds.outWidth / (sample * 2) >= 720) sample *= 2
                android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size,
                    android.graphics.BitmapFactory.Options().apply { inSampleSize = sample })
                    ?.asImageBitmap()
            }.getOrNull()
        }?.also { DestImageCache.put(d.id, it) }
    }
    val b = bmp
    if (b != null) Image(b, d.name, modifier.background(Color(0xFF2A211C)),
        contentScale = ContentScale.Crop)
    else HeroArt(d, modifier)
}

/** Bounded LRU so tab/detail revisits never re-decode, memory stays sane. */
object DestImageCache {
    private val map = object : LinkedHashMap<String, ImageBitmap>(64, 0.75f, true) {
        override fun removeEldestEntry(e: MutableMap.MutableEntry<String, ImageBitmap>) = size > 64
    }
    @Synchronized fun get(k: String) = map[k]
    @Synchronized fun put(k: String, v: ImageBitmap) { map[k] = v }
}

@Composable
fun MetaRow(icon: ImageVector, text: String, color: Color = K.Grey) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = color, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(5.dp))
        Text(text, color = color, style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.weight(1f, fill = false))
    }
}

@Composable
fun SectionHeading(title: String, sub: String = "", modifier: Modifier = Modifier) {
    Column(modifier.padding(top = 28.dp, bottom = 14.dp)) {
        Text(title, style = MaterialTheme.typography.headlineMedium, color = K.Ink)
        if (sub.isNotEmpty()) Text(sub, color = K.Grey,
            style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 3.dp))
    }
}

/** Editorial large rounded art card: pill tag + white bold title over art (reference Events). */
@Composable
fun EditorialCard(state: AppState, d: Destination, openDest: (String) -> Unit,
                  modifier: Modifier = Modifier, height: androidx.compose.ui.unit.Dp = 280.dp) {
    // Exact height (not heightIn(min=…)): inside a LazyRow the height
    // constraint is unbounded, so a min-height card measured taller than
    // its fillMaxSize image — photo on the top half, blank grey/white
    // bottom, white title invisible on it (1.7.0 user screenshots).
    Box(modifier.height(height).shadow(3.dp, RoundedCornerShape(28.dp))
        .clip(RoundedCornerShape(28.dp)).background(Color(0xFF2A211C))
        .pressable { openDest(d.id) }) {
        DestImage(d, Modifier.matchParentSize())
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(
            0f to Color.Transparent, 0.42f to Color.Transparent,
            0.72f to Color(0x59000000), 1f to Color(0xC7000000))))
        Box(Modifier.padding(14.dp)) {
            PillTag(d.cat, Color.White.copy(alpha = 0.88f), K.Ink)
        }
        if (d.id in state.saved) Box(Modifier.align(Alignment.TopEnd).padding(14.dp)
            .size(34.dp).clip(CircleShape).background(Color.White), Alignment.Center) {
            Icon(Icons.Filled.Favorite, "Saved", tint = K.Vermilion, modifier = Modifier.size(18.dp))
        }
        Column(Modifier.align(Alignment.BottomStart).padding(18.dp)) {
            Text(d.name, style = MaterialTheme.typography.titleLarge, color = Color.White,
                fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.height(4.dp))
            MetaRow(Icons.Filled.LocationOn, "${d.pref} · ${d.region}", Color.White.copy(alpha = 0.92f))
        }
    }
}

/** White row card (reference map/list cards): art thumb left, peach pill, bold name, grey pin. */
@Composable
fun DestRowCard(state: AppState, d: Destination, openDest: (String) -> Unit,
                modifier: Modifier = Modifier, selected: Boolean = false,
                trailing: (@Composable () -> Unit)? = null) {
    val borderA by animateFloatAsState(if (selected) 1f else 0f,
        MotionTokens.tween(MotionTokens.Base), label = "selBorder")
    val border = Modifier.border(2.dp, K.Orange.copy(alpha = borderA), RoundedCornerShape(28.dp))
    Row(modifier.shadow(3.dp, RoundedCornerShape(28.dp)).clip(RoundedCornerShape(28.dp))
        .background(Color.White).then(border).pressable { openDest(d.id) }
        .padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
        DestImage(d, Modifier.size(84.dp).clip(RoundedCornerShape(20.dp)))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            PillTag(d.cat)
            Spacer(Modifier.height(7.dp))
            Text(d.name, style = MaterialTheme.typography.titleMedium, color = K.Ink,
                fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.height(3.dp))
            MetaRow(Icons.Filled.LocationOn, "${d.pref} · ${d.region} · ${d.jp}")
        }
        if (trailing != null) { Spacer(Modifier.width(8.dp)); trailing() }
        else if (d.id in state.saved) Icon(Icons.Filled.Bookmark, "Saved",
            tint = K.Orange, modifier = Modifier.size(20.dp))
    }
}

/** Backwards-compatible grid card = editorial card. */
@Composable
fun DestCard(state: AppState, d: Destination, openDest: (String) -> Unit, modifier: Modifier = Modifier) =
    EditorialCard(state, d, openDest, modifier, height = 230.dp)

/** Filled pill input — no outline, no rectangle (reference). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PillInput(value: String, onValue: (String) -> Unit, placeholder: String,
              modifier: Modifier = Modifier, singleLine: Boolean = true,
              leadingIcon: ImageVector? = null, fill: Color = Color.White,
              password: Boolean = false) {
    TextField(
        value = value, onValueChange = onValue, singleLine = singleLine,
        visualTransformation = if (password)
            androidx.compose.ui.text.input.PasswordVisualTransformation()
            else androidx.compose.ui.text.input.VisualTransformation.None,
        minLines = if (singleLine) 1 else 2,
        placeholder = { Text(placeholder, color = K.Grey) },
        leadingIcon = leadingIcon?.let { { Icon(it, null, tint = K.Grey) } },
        shape = if (singleLine) RoundedCornerShape(50) else RoundedCornerShape(24.dp),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = fill, unfocusedContainerColor = fill,
            disabledContainerColor = fill,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            disabledIndicatorColor = Color.Transparent,
            focusedTextColor = K.Ink, unfocusedTextColor = K.Ink,
            cursorColor = K.Orange
        ),
        modifier = modifier.shadow(3.dp, if (singleLine) RoundedCornerShape(50) else RoundedCornerShape(24.dp))
    )
}

/** Screen header: circular white back button + bold sans title + grey sub. */
@Composable
fun ScreenHeader(title: String, sub: String, onBack: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        CircleIconBtn("Back", onBack) { Icon(Icons.Filled.ArrowBack, "Back", tint = K.Ink) }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.headlineLarge, color = K.Ink)
            if (sub.isNotEmpty()) Text(sub, color = K.Grey,
                style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
fun PageTitle(title: String, sub: String) {
    Column {
        Text(title, style = MaterialTheme.typography.displayMedium, color = K.Ink)
        if (sub.isNotEmpty()) Text(sub, color = K.Grey,
            style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp))
    }
}

/* ---------------- Onboarding: orange hero + overlapping white card ---------------- */

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Onboarding(state: AppState, persist: () -> Unit) {
    var step by remember { mutableIntStateOf(0) }
    var name by remember { mutableStateOf("") }
    var lang by remember { mutableStateOf("English") }
    val interests = remember { mutableStateListOf<String>() }
    var pace by remember { mutableStateOf("Balanced") }
    var budget by remember { mutableStateOf("Moderate") }
    val allInterests = listOf("nature","food","culture","architecture","photography","shopping","nightlife",
        "history","hidden","luxury","family","onsen","coastal","mountains","tranquility","art")
    Column(Modifier.fillMaxSize().background(K.Bg).verticalScroll(rememberScrollState())) {
        Box(Modifier.fillMaxWidth().height(430.dp)) {
            OrangeHeroArt(Modifier.fillMaxSize().clip(
                RoundedCornerShape(bottomStart = 36.dp, bottomEnd = 36.dp)))
            Column(Modifier.fillMaxSize().statusBarsPadding()
                .padding(horizontal = 24.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                Text("KOMOREBI", style = MaterialTheme.typography.labelSmall, color = Color.White)
                Spacer(Modifier.height(46.dp))
                Text("Welcome to", color = Color.White, fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium)
                Text("Japan, Beyond\nthe Ordinary", color = Color.White,
                    style = MaterialTheme.typography.displayLarge,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                Spacer(Modifier.height(10.dp))
                Text("木漏れ日 — sunlight filtering through trees",
                    color = Color.White.copy(alpha = 0.92f), fontWeight = FontWeight.Bold)
            }
        }
        WhiteCard(Modifier.fillMaxWidth().padding(horizontal = 20.dp).offset(y = (-44).dp)) {
            Column(Modifier.padding(22.dp)) {
                when (step) {
                    0 -> {
                        Text("Your language", style = MaterialTheme.typography.headlineMedium, color = K.Ink)
                        Spacer(Modifier.height(14.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("English","日本語","한국어","中文","Français","Deutsch","Español","हिन्दी")
                                .forEach { l -> SelectPill(l, lang == l) { lang = l } }
                        }
                        Spacer(Modifier.height(16.dp))
                        PillInput(name, { name = it }, "Your name (optional)",
                            Modifier.fillMaxWidth(), fill = K.GreySoft)
                    }
                    1 -> {
                        Text("What draws you to Japan?", style = MaterialTheme.typography.headlineMedium, color = K.Ink)
                        Spacer(Modifier.height(14.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            allInterests.forEach { i ->
                                SelectPill(i.replaceFirstChar { it.uppercase() }, i in interests) {
                                    if (i in interests) interests.remove(i) else interests.add(i)
                                }
                            }
                        }
                    }
                    else -> {
                        Text("Travel style", style = MaterialTheme.typography.headlineMedium, color = K.Ink)
                        Spacer(Modifier.height(14.dp))
                        Text("PACE", style = MaterialTheme.typography.labelSmall, color = K.Vermilion)
                        Spacer(Modifier.height(8.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Slow","Balanced","Packed").forEach { p ->
                                SelectPill(p, pace == p) { pace = p } }
                        }
                        Spacer(Modifier.height(16.dp))
                        Text("BUDGET", style = MaterialTheme.typography.labelSmall, color = K.Vermilion)
                        Spacer(Modifier.height(8.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Backpacker","Moderate","Luxury").forEach { b ->
                                SelectPill(b, budget == b) { budget = b } }
                        }
                        Text("Continue as guest — no account needed. Your data stays on this device.",
                            color = K.Grey, modifier = Modifier.padding(top = 18.dp))
                    }
                }
                Spacer(Modifier.height(26.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    if (step > 0) GreyPillButton("Back") { step-- }
                    Spacer(Modifier.weight(1f))
                    BlackPillButton(if (step < 2) "Continue" else "Begin exploring") {
                        if (step < 2) step++ else {
                            state.prefs = state.prefs.copy(onboarded = true,
                                name = name.ifBlank { "Traveller" }, lang = lang,
                                interests = interests.ifEmpty { listOf("culture","nature") },
                                pace = pace, budget = budget, guest = true)
                            persist()
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Box(Modifier.fillMaxWidth(), Alignment.Center) {
                    Text("Skip", color = K.Grey, fontWeight = FontWeight.Bold,
                        modifier = Modifier.pressable {
                            state.prefs = state.prefs.copy(onboarded = true); persist()
                        }.padding(8.dp))
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

/* ---------------- Discover: orange hero, status pill, overlapping summary ---------------- */

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun Discover(state: AppState, openDest: (String) -> Unit, onSearch: () -> Unit,
             onConcierge: () -> Unit, goExplore: () -> Unit, goTrips: () -> Unit = {},
             persist: () -> Unit = {},
             onPhoto: () -> Unit = {}, onRail: () -> Unit = {},
             onCulture: () -> Unit = {}, onWallet: () -> Unit = {},
             onHidden: () -> Unit = {}, onHiking: () -> Unit = {},
             onPrefectures: () -> Unit = {}, onAr: () -> Unit = {},
             onRoute: () -> Unit = {}, onTerrain: () -> Unit = {},
             onToday: () -> Unit = {}, onStudio: () -> Unit = {}) {
    val today = LocalDate.now(); val season = Logic.seasonForMonth(today.monthValue)
    val hour = LocalTime.now().hour
    val greeting = Logic.greetingForHour(hour)
    // Memoised + de-duplicated: no destination repeats across Discover
    // sections (user saw Blue Pond/Furano cards again and again), and the
    // lists are not re-sorted on every recomposition.
    val featured = remember(state.all.size) { state.all[(today.dayOfYear) % state.all.size] }
    val moodDests = remember(state.all.size) {
        val used = mutableSetOf(featured.id)
        listOf("tranquility","history","mountains","hidden","nightlife","coastal","food")
            .mapNotNull { tag -> state.all.firstOrNull { tag in it.tags && it.id !in used }
                ?.also { used += it.id }?.let { tag to it } }
    }
    val sections = remember(state.all.size, state.feedback, state.prefs.interests) {
        val used = (moodDests.map { it.second.id } + featured.id).toMutableSet()
        fun take(list: List<Destination>, n: Int) =
            list.filter { it.id !in used }.take(n).also { used += it.map { d -> d.id } }
        val seasonal = take(state.all.filter { it.season.contains(season) || it.season == "All year" }, 8)
        val recommended = take(state.all.filter { "down:${it.id}" !in state.feedback }
            .sortedByDescending { d -> d.tags.count { it in state.prefs.interests } +
                if ("up:${d.id}" in state.feedback) 3 else 0 }, 6)
        val hidden = take(Logic.hiddenGems(state.all), 10)
        val bestNow = take(Logic.bestNow(state.all, today.monthValue), 10)
        val hiking = take(Logic.hiking(state.all), 10)
        listOf(seasonal, recommended, hidden, bestNow, hiking)
    }
    val (seasonal, recommended, hidden, bestNow, hiking) = sections
    val seasonTheme = seasonTheme(today)
    val moodLabels = mapOf("tranquility" to "Find tranquility", "history" to "Ancient Japan",
        "mountains" to "Chase mountain views", "hidden" to "Hidden streets",
        "nightlife" to "Japan after dark", "coastal" to "Coastal villages", "food" to "Extraordinary food")
    val moods = moodDests.map { (tag, d) -> Triple(tag, moodLabels[tag] ?: tag, d) }

    val listState = rememberLazyListState()
    var refreshing by remember { mutableStateOf(false) }
    val refreshScope = rememberCoroutineScope()
    PullToRefreshBox(isRefreshing = refreshing, onRefresh = {
        refreshing = true
        refreshScope.launch { delay(750); refreshing = false }
    }, modifier = Modifier.fillMaxSize().background(K.Bg)) {
    LazyColumn(state = listState, modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 56.dp)) {
        item { OfflineBanner() }
        item {
            // Hero (~45% of screen) + summary card overlapping its bottom edge.
            Box(Modifier.fillMaxWidth().height(560.dp)) {
                Box(Modifier.fillMaxWidth().height(460.dp)
                    .clip(RoundedCornerShape(bottomStart = 36.dp, bottomEnd = 36.dp))) {
                    // Parallax read inside graphicsLayer: scrolling does not
                    // recompose Discover (that was a major scroll-jank source).
                    Box(Modifier.fillMaxSize().graphicsLayer {
                        translationY = if (listState.firstVisibleItemIndex == 0)
                            -listState.firstVisibleItemScrollOffset * 0.35f else -120f
                    }) {
                        DestImage(featured, Modifier.fillMaxWidth().height(560.dp))
                    }
                    Box(Modifier.fillMaxSize().background(Brush.linearGradient(
                        listOf(Color(0xE6FF3D00), Color(0xB3FF6A00), Color(0x59FF9E57)),
                        start = Offset(0f, 0f), end = Offset(900f, 900f))))
                    LightSweep(Modifier.fillMaxSize())
                    Column(Modifier.fillMaxSize().statusBarsPadding()
                        .padding(horizontal = 22.dp, vertical = 16.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text("KOMOREBI", style = MaterialTheme.typography.labelSmall, color = Color.White)
                            Spacer(Modifier.weight(1f))
                            CircleIconBtn("Search", onSearch) {
                                Icon(Icons.Filled.Search, "Search", tint = K.Ink)
                            }
                        }
                        Spacer(Modifier.height(38.dp))
                        Reveal(0, Modifier.fillMaxWidth()) {
                        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(com.komorebi.japan.data.L.t(state.prefs.lang, "Welcome Back", "おかえりなさい"), color = Color.White, fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium)
                            Text("$greeting, ${state.prefs.name}", color = Color.White,
                                style = MaterialTheme.typography.displayLarge)
                            Spacer(Modifier.height(6.dp))
                            Text("$season in Japan · $today", color = Color.White.copy(alpha = 0.92f),
                                fontWeight = FontWeight.Bold)
                        }
                        }
                    }
                    // Translucent white pill status bar overlapping the hero.
                    Row(Modifier.align(Alignment.BottomCenter)
                        .padding(start = 20.dp, end = 20.dp, bottom = 74.dp)
                        .fillMaxWidth().shadow(2.dp, RoundedCornerShape(50))
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.82f))
                        .pressable { goTrips() }
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(36.dp).clip(CircleShape).background(K.Orange),
                            Alignment.Center) {
                            Text("${state.trips.size}", color = Color.White,
                                fontWeight = FontWeight.ExtraBold)
                        }
                        Spacer(Modifier.width(11.dp))
                        Text("${state.trips.size} trips in progress · ${state.saved.size} saved places",
                            color = K.Ink, fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f))
                        Icon(Icons.Filled.ChevronRight, null, tint = K.Grey)
                    }
                }
                // White summary card overlapping the hero bottom (28dp, soft shadow).
                WhiteCard(Modifier.fillMaxWidth().align(Alignment.BottomCenter)
                    .padding(horizontal = 20.dp)) {
                    Column(Modifier.padding(20.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            PillTag("Featured · $season")
                            Spacer(Modifier.width(8.dp))
                            PillTag(featured.cat, K.RoseSoft)
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(featured.name, style = MaterialTheme.typography.headlineMedium,
                            color = K.Ink)
                        Spacer(Modifier.height(5.dp))
                        MetaRow(Icons.Filled.Schedule,
                            "Best: ${featured.season} · ${featured.jp}")
                        Text(featured.desc, color = K.Ink.copy(alpha = 0.72f),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(top = 8.dp))
                        Spacer(Modifier.height(14.dp))
                        Box(Modifier.fillMaxWidth().height(1.dp).background(K.GreySoft))
                        Spacer(Modifier.height(14.dp))
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(featured.pref, fontWeight = FontWeight.ExtraBold, color = K.Ink)
                                MetaRow(Icons.Filled.LocationOn, featured.region)
                            }
                            BlackPillButton("Explore") { openDest(featured.id) }
                            Spacer(Modifier.width(10.dp))
                            val featuredCtx = LocalContext.current
                            SaveBurstButton(featured.id in state.saved, "Save featured", {
                                val adding = featured.id !in state.saved
                                state.saved = if (adding) state.saved + featured.id
                                    else state.saved - featured.id
                                persist()
                                if (adding) Toast.makeText(featuredCtx,
                                    "Saved ${featured.name}", Toast.LENGTH_SHORT).show()
                            }, size = 48.dp)
                        }
                    }
                }
            }
        }
        item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                SectionHeading(com.komorebi.japan.data.L.t(state.prefs.lang, "Services", "サービス"))
                FlowRow(Modifier.fillMaxWidth().padding(horizontal = 2.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    ServiceChip("Japan Studio", onStudio) {
                        Icon(Icons.Filled.AutoAwesome, null, tint = K.Orange, modifier = Modifier.size(18.dp)) }
                    ServiceChip("AI Concierge", onConcierge) {
                        Icon(Icons.Filled.AutoAwesome, null, tint = K.Orange, modifier = Modifier.size(18.dp)) }
                    ServiceChip("Living Atlas", goExplore) {
                        Icon(Icons.Filled.Map, null, tint = K.Orange, modifier = Modifier.size(18.dp)) }
                    ServiceChip("Photography", onPhoto) {
                        Icon(Icons.Filled.PhotoCamera, null, tint = K.Orange, modifier = Modifier.size(18.dp)) }
                    ServiceChip("Scenic Railways", onRail) {
                        Icon(Icons.Filled.Train, null, tint = K.Orange, modifier = Modifier.size(18.dp)) }
                    ServiceChip("Cultural Stories", onCulture) {
                        Icon(Icons.Filled.MenuBook, null, tint = K.Orange, modifier = Modifier.size(18.dp)) }
                    ServiceChip("Travel Wallet", onWallet) {
                        Icon(Icons.Filled.AccountBalanceWallet, null, tint = K.Orange, modifier = Modifier.size(18.dp)) }
                    ServiceChip("Hidden Gems", onHidden) {
                        Icon(Icons.Filled.Diamond, null, tint = K.Orange, modifier = Modifier.size(18.dp)) }
                    ServiceChip("Hiking", onHiking) {
                        Icon(Icons.Filled.Terrain, null, tint = K.Orange, modifier = Modifier.size(18.dp)) }
                    ServiceChip("47 Prefectures", onPrefectures) {
                        Icon(Icons.Filled.Place, null, tint = K.Orange, modifier = Modifier.size(18.dp)) }
                    ServiceChip("AR Explorer", onAr) {
                        Icon(Icons.Filled.ViewInAr, null, tint = K.Orange, modifier = Modifier.size(18.dp)) }
                    ServiceChip("Route Planner", onRoute) {
                        Icon(Icons.Filled.Route, null, tint = K.Orange, modifier = Modifier.size(18.dp)) }
                    ServiceChip("3D Terrain", onTerrain) {
                        Icon(Icons.Filled.Terrain, null, tint = K.Orange, modifier = Modifier.size(18.dp)) }
                    ServiceChip("Today", onToday) {
                        Icon(Icons.Filled.WbSunny, null, tint = K.Orange, modifier = Modifier.size(18.dp)) }
                    ServiceChip("Search Japan", onSearch) {
                        Icon(Icons.Filled.Search, null, tint = K.Orange, modifier = Modifier.size(18.dp)) }
                }
                SectionHeading(com.komorebi.japan.data.L.t(state.prefs.lang, "Discover by mood", "気分で探す"))
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(horizontal = 20.dp)) {
                itemsIndexed(moods, key = { _, it -> it.third.id }) { idx, (tag, label, d) ->
                    Reveal(idx) {
                    Box(Modifier.width(232.dp).height(292.dp)
                        .shadow(3.dp, RoundedCornerShape(28.dp)).clip(RoundedCornerShape(28.dp))
                        .background(Color(0xFF2A211C))
                        .pressable { openDest(d.id) }) {
                        DestImage(d, Modifier.matchParentSize())
                        Box(Modifier.matchParentSize().background(Brush.verticalGradient(
                            0f to Color.Transparent, 0.42f to Color.Transparent,
                            0.72f to Color(0x59000000), 1f to Color(0xC7000000))))
                        Box(Modifier.padding(14.dp)) {
                            PillTag(tag.replaceFirstChar { it.uppercase() },
                                Color.White.copy(alpha = 0.88f), K.Ink)
                        }
                        Column(Modifier.align(Alignment.BottomStart).padding(18.dp)) {
                            Text(label, style = MaterialTheme.typography.titleLarge,
                                color = Color.White, fontWeight = FontWeight.ExtraBold)
                            Spacer(Modifier.height(4.dp))
                            MetaRow(Icons.Filled.LocationOn, d.name, Color.White.copy(alpha = 0.92f))
                        }
                    }
                    }
                }
            }
            Column(Modifier.padding(horizontal = 20.dp)) {
                SectionHeading("Seasonal Japan — $season", seasonTheme.note)
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(horizontal = 20.dp)) {
                itemsIndexed(seasonal, key = { _, d -> d.id }) { idx, d -> Reveal(idx) { EditorialCard(state, d, openDest, Modifier.width(232.dp)) } }
            }
            Column(Modifier.padding(horizontal = 20.dp)) {
                SectionHeading("For you",
                    "Based on your interests: ${state.prefs.interests.joinToString()}")
            }
        }
        itemsIndexed(recommended, key = { _, d -> d.id }) { i, d ->
            Reveal(i) {
                DestRowCard(state, d, openDest,
                    Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp)) {
                    Row {
                        CircleIconBtn("More like this", {
                            state.feedback = state.feedback.filter { !it.endsWith(":${d.id}") } + "up:${d.id}"
                            persist()
                        }, fill = K.PeachSoft, size = 38.dp) {
                            Icon(Icons.Filled.ThumbUp, "More like this", tint = K.Vermilion,
                                modifier = Modifier.size(17.dp))
                        }
                        Spacer(Modifier.width(6.dp))
                        CircleIconBtn("Less like this", {
                            state.feedback = state.feedback.filter { !it.endsWith(":${d.id}") } + "down:${d.id}"
                            persist()
                        }, fill = K.GreySoft, size = 38.dp) {
                            Icon(Icons.Filled.ThumbDown, "Less like this", tint = K.Grey,
                                modifier = Modifier.size(17.dp))
                        }
                    }
                }
            }
        }
        item {
            Column(Modifier.padding(horizontal = 20.dp)) { SectionHeading(com.komorebi.japan.data.L.t(state.prefs.lang, "Curated · Hidden Japan", "知られざる日本")) }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(horizontal = 20.dp)) {
                itemsIndexed(hidden, key = { _, d -> d.id }) { idx, d -> Reveal(idx) { EditorialCard(state, d, openDest, Modifier.width(232.dp)) } }
            }
            if (state.recent.isNotEmpty()) {
                Column(Modifier.padding(horizontal = 20.dp)) { SectionHeading(com.komorebi.japan.data.L.t(state.prefs.lang, "Continue exploring", "続きを見る")) }
            }
        }
        items(state.recent.mapNotNull { state.byId(it) }, key = { it.id }) { d ->
            DestRowCard(state, d, openDest,
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp))
        }
        item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                SectionHeading("Best right now — $season",
                    "In their best season this month. Editorial guidance, not a live forecast.")
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(horizontal = 20.dp)) {
                itemsIndexed(bestNow, key = { _, d -> d.id }) { idx, d -> Reveal(idx) { EditorialCard(state, d, openDest, Modifier.width(232.dp)) } }
            }
            Column(Modifier.padding(horizontal = 20.dp)) {
                SectionHeading(com.komorebi.japan.data.L.t(state.prefs.lang, "Hiking Japan", "山とハイキング"), "Summits, gorges and forest trails across the archipelago.")
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(horizontal = 20.dp)) {
                itemsIndexed(hiking, key = { _, d -> d.id }) { idx, d -> Reveal(idx) { EditorialCard(state, d, openDest, Modifier.width(232.dp)) } }
            }
            Column(Modifier.padding(horizontal = 20.dp)) {
                SectionHeading(com.komorebi.japan.data.L.t(state.prefs.lang, "Explore all 47 prefectures", "47都道府県"),
                    "${state.all.size} places · every prefecture covered")
                WhiteCard(Modifier.fillMaxWidth(), onClick = onPrefectures) {
                    Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(52.dp).clip(CircleShape).background(K.PeachSoft),
                            Alignment.Center) {
                            Icon(Icons.Filled.Place, null, tint = K.Vermilion,
                                modifier = Modifier.size(26.dp))
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Prefecture browser", style = MaterialTheme.typography.titleLarge,
                                color = K.Ink)
                            Text("Hokkaido to Okinawa — famous sights and hidden corners",
                                color = K.Grey, style = MaterialTheme.typography.bodySmall)
                        }
                        Icon(Icons.Filled.ChevronRight, null, tint = K.Grey)
                    }
                }
            }
        }
        item {
            Text("Photos: Wikimedia Commons (CC0 / public domain / CC BY / CC BY-SA) — see Profile → Photo credits. Opening hours and prices are never invented — verify on official sites.",
                style = MaterialTheme.typography.bodySmall, color = K.Grey,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 22.dp))
        }
    }
    }
}

/* ---------------- Explore: full-screen pale map, floating UI, orange halo dots ---------------- */

/** Custom orange dot marker with halo rings, generated as a Bitmap drawable.
 *  Replaces the green default osmdroid hand pin entirely. */
fun haloMarker(ctx: android.content.Context, selected: Boolean = false, pulse: Boolean = false):
    android.graphics.drawable.Drawable =
    MarkerCache.dot(ctx, selected, pulse)

/** Cached tiny markers. 1.6 drew a fresh 116-150px halo bitmap for every
 *  one of 184 destinations on every recomposition — the red-blob map and
 *  a first-frame jank source. Now: 36px dot / 52px selected, drawn once. */
object MarkerCache {
    private val cache = mutableMapOf<String, android.graphics.drawable.Drawable>()
    fun dot(ctx: android.content.Context, selected: Boolean, pulse: Boolean = false) =
        cache.getOrPut("dot$selected$pulse") {
        val size = if (selected && pulse) 68 else if (selected) 52 else 36
        val bmp = android.graphics.Bitmap.createBitmap(size, size, android.graphics.Bitmap.Config.ARGB_8888)
        val c = android.graphics.Canvas(bmp)
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        val ctr = size / 2f
        paint.color = android.graphics.Color.argb(if (pulse) 30 else 46, 255, 90, 31)
        c.drawCircle(ctr, ctr, ctr - 1f, paint)
        if (pulse) { paint.style = android.graphics.Paint.Style.STROKE; paint.strokeWidth = 3f
            paint.color = android.graphics.Color.argb(150, 255, 90, 31)
            c.drawCircle(ctr, ctr, ctr - 3f, paint); paint.style = android.graphics.Paint.Style.FILL }
        paint.color = android.graphics.Color.WHITE
        c.drawCircle(ctr, ctr, if (pulse) 14f else ctr * 0.52f, paint)
        paint.color = android.graphics.Color.rgb(255, 90, 31)
        c.drawCircle(ctr, ctr, if (pulse) 10f else ctr * 0.38f, paint)
        android.graphics.drawable.BitmapDrawable(ctx.resources, bmp)
    }
    fun cluster(ctx: android.content.Context, count: Int) =
        cache.getOrPut("cl${count.coerceAtMost(999)}") {
            val size = when { count < 10 -> 64; count < 50 -> 76; else -> 88 }
            val bmp = android.graphics.Bitmap.createBitmap(size, size, android.graphics.Bitmap.Config.ARGB_8888)
            val c = android.graphics.Canvas(bmp)
            val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
            val ctr = size / 2f
            paint.color = android.graphics.Color.argb(52, 255, 90, 31)
            c.drawCircle(ctr, ctr, ctr - 1f, paint)
            paint.color = android.graphics.Color.rgb(255, 90, 31)
            c.drawCircle(ctr, ctr, ctr * 0.78f, paint)
            paint.color = android.graphics.Color.WHITE
            paint.textAlign = android.graphics.Paint.Align.CENTER
            paint.typeface = android.graphics.Typeface.DEFAULT_BOLD
            paint.textSize = size * 0.36f
            c.drawText("$count", ctr, ctr - (paint.descent() + paint.ascent()) / 2, paint)
            android.graphics.drawable.BitmapDrawable(ctx.resources, bmp)
        }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Explore(state: AppState, openDest: (String) -> Unit, goDiscover: () -> Unit = {},
            onTerrain: () -> Unit = {}, onAr: () -> Unit = {}) {
    var cat by remember { mutableStateOf("All") }
    var region by remember { mutableStateOf("All") }
    var listMode by remember { mutableStateOf(false) }
    var selectedId by remember { mutableStateOf<String?>(null) }
    val cats = listOf("All") + state.all.map { it.cat }.distinct().sorted()
    val regions = listOf("All") + state.all.map { it.region }.distinct().sorted()
    val shown = Logic.search(state.all, "", cat, region)
    var mapRef by remember { mutableStateOf<MapView?>(null) }
    var liveCat by remember { mutableStateOf<String?>(null) }
    var livePois by remember { mutableStateOf<List<Poi>>(emptyList()) }
    var liveLoading by remember { mutableStateOf(false) }
    var liveUpdated by remember { mutableStateOf(0L) }
    var liveFailed by remember { mutableStateOf(false) }
    var liveRadiusKm by remember { mutableStateOf(10) }
    var liveTick by remember { mutableStateOf(0) }
    var selectedPoi by remember { mutableStateOf<Poi?>(null) }
    var liveShown by remember { mutableStateOf(12) }
    var centerLat by remember { mutableStateOf(35.7148) }
    var centerLon by remember { mutableStateOf(139.7967) }
    var gpsLat by remember { mutableStateOf<Double?>(null) }
    var gpsLon by remember { mutableStateOf<Double?>(null) }
    var gpsAcc by remember { mutableStateOf<Float?>(null) }
    var followGps by remember { mutableStateOf(false) }
    var zoomBucket by remember { mutableIntStateOf(6) }
    val mapSearchCtx = LocalContext.current
    var showMapSearch by remember { mutableStateOf(false) }
    var mapQuery by remember { mutableStateOf("") }
    var mapLiveResults by remember { mutableStateOf<List<Poi>>(emptyList()) }
    var mapSearching by remember { mutableStateOf(false) }
    var recentMapSearches by remember { mutableStateOf(
        mapSearchCtx.getSharedPreferences("komorebi", 0)
            .getString("recentMapSearches", "")!!.split("\n").filter { it.isNotBlank() }) }
    fun rememberMapSearch(q: String) {
        if (q.isBlank()) return
        recentMapSearches = (listOf(q) + recentMapSearches.filter { it != q }).take(8)
        mapSearchCtx.getSharedPreferences("komorebi", 0).edit()
            .putString("recentMapSearches", recentMapSearches.joinToString("\n")).apply()
    }
    LaunchedEffect(mapQuery, showMapSearch) {
        if (!showMapSearch || mapQuery.trim().length < 2) { mapLiveResults = emptyList(); return@LaunchedEffect }
        delay(450) // debounce typing
        mapSearching = true
        val q = mapQuery.trim()
        val nom = Live.searchPlace(q).map { (name, ll) ->
            Poi(id = "nom-${ll.first}-${ll.second}", name = name.substringBefore(","),
                kind = "place", category = "Search", lat = ll.first, lon = ll.second,
                distanceM = 0.0, address = name, source = "OpenStreetMap Nominatim") }
        val goog = if (state.prefs.googleKey.isNotBlank())
            Live.googleTextSearch(state.prefs.googleKey, q) ?: emptyList() else emptyList()
        mapLiveResults = (goog + nom).distinctBy { it.id }
        mapSearching = false
    }
    val gpsCtx = LocalContext.current
    fun startGps(animate: Boolean = true, loadLive: Boolean = true) {
        runCatching {
            val lm = gpsCtx.getSystemService(android.content.Context.LOCATION_SERVICE)
                as android.location.LocationManager
            val listener = object : android.location.LocationListener {
                override fun onLocationChanged(l: android.location.Location) {
                    gpsLat = l.latitude; gpsLon = l.longitude; gpsAcc = l.accuracy
                    if (followGps) mapRef?.controller?.animateTo(
                        GeoPoint(l.latitude, l.longitude), 14.0, 600L)
                }
                @Deprecated("deprecated") override fun onStatusChanged(p: String?, s: Int, e: android.os.Bundle?) {}
                override fun onProviderEnabled(p: String) {}
                override fun onProviderDisabled(p: String) {}
            }
            listOf(android.location.LocationManager.GPS_PROVIDER,
                android.location.LocationManager.NETWORK_PROVIDER).forEach { prov ->
                runCatching { lm.getLastKnownLocation(prov)?.let {
                    gpsLat = it.latitude; gpsLon = it.longitude; gpsAcc = it.accuracy } }
                runCatching { lm.requestLocationUpdates(prov, 3000L, 5f, listener) }
            }
            gpsLat?.let { la -> gpsLon?.let { lo ->
                centerLat = la; centerLon = lo
                gpsCtx.getSharedPreferences("komorebi", 0).edit()
                    .putFloat("lastLat", la.toFloat()).putFloat("lastLon", lo.toFloat()).apply()
                if (animate) mapRef?.controller?.animateTo(GeoPoint(la, lo), 14.0, 800L)
                if (loadLive) { if (liveCat == null) liveCat = "Eat" else liveTick++ }
            } }
        }
    }
    val gpsPerm = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions()) { res ->
        if (res.values.any { it }) startGps()
        else Toast.makeText(gpsCtx, "Location permission needed for GPS nearby", Toast.LENGTH_LONG).show()
    }
    fun gpsTap() {
        val granted = androidx.core.content.ContextCompat.checkSelfPermission(gpsCtx,
            android.Manifest.permission.ACCESS_FINE_LOCATION) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED
        if (granted) startGps() else gpsPerm.launch(arrayOf(
            android.Manifest.permission.ACCESS_FINE_LOCATION,
            android.Manifest.permission.ACCESS_COARSE_LOCATION))
    }
    // Selected/GPS marker pulse (1.8.1): mutate only those marker icons
    // between cached halo frames — overlays are never rebuilt for the pulse.
    val reducedMotion = LocalReducedMotion.current
    LaunchedEffect(selectedId, selectedPoi?.id, gpsLat != null, reducedMotion) {
        if (reducedMotion) return@LaunchedEffect
        var on = false
        while (true) {
            delay(850); on = !on
            val map = mapRef ?: continue
            val selName = selectedId?.let { id -> state.all.firstOrNull { it.id == id }?.name }
            map.overlays.filterIsInstance<Marker>().forEach { m ->
                if (m.title == selName || m.title == selectedPoi?.name ||
                    m.title?.startsWith("You are here") == true)
                    m.icon = haloMarker(map.context, selected = true, pulse = on)
            }
            map.invalidate()
        }
    }
    LaunchedEffect(liveCat, liveTick) {
        val c = liveCat ?: return@LaunchedEffect
        liveLoading = true
        // GPS position wins over map centre; minimum 5 km, auto-widen 10/25 km.
        val la = gpsLat ?: mapRef?.mapCenter?.latitude ?: centerLat
        val lo = gpsLon ?: mapRef?.mapCenter?.longitude ?: centerLon
        centerLat = la; centerLon = lo
        if (c == "Google") {
            val r = Live.googlePlaces(state.prefs.googleKey, la, lo, 10000, keyword = "restaurant")
            liveFailed = r == null
            if (r != null) { livePois = r; liveRadiusKm = 10; liveUpdated = System.currentTimeMillis() }
        } else {
            val ex = Live.poisExpanding(c, la, lo, startRadiusM = 5000, limit = 120)
            liveFailed = ex == null
            if (ex != null) { livePois = ex.first; liveRadiusKm = ex.second / 1000
                liveUpdated = System.currentTimeMillis() }
        }
        liveLoading = false
        delay(60_000); liveTick++
    }
    LaunchedEffect(Unit) {
        val granted = androidx.core.content.ContextCompat.checkSelfPermission(gpsCtx,
            android.Manifest.permission.ACCESS_FINE_LOCATION) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED
        if (granted) startGps(animate = true, loadLive = false)
    }
    val cardRowState = rememberLazyListState()
    val liveRowState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    @Composable
    fun TopBar() {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            CircleIconBtn("Back to Discover", goDiscover) {
                Icon(Icons.Filled.ArrowBack, "Back", tint = K.Ink)
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(com.komorebi.japan.data.L.t(state.prefs.lang, "Living Japan Atlas", "日本の地図"), style = MaterialTheme.typography.headlineMedium,
                    color = K.Ink)
                Text("${shown.size} " + com.komorebi.japan.data.L.t(state.prefs.lang, "destinations · tap a marker", "スポット · マーカーをタップ"), color = K.Grey,
                    style = MaterialTheme.typography.bodySmall)
            }
            // White pill map/list toggle; selected side is a black circle.
            Row(Modifier.shadow(5.dp, RoundedCornerShape(50)).clip(RoundedCornerShape(50))
                .background(Color.White).padding(5.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(40.dp).clip(CircleShape)
                    .background(if (!listMode) K.Ink else Color.Transparent)
                    .pressable { listMode = false }, Alignment.Center) {
                    Icon(Icons.Filled.Map, "Map view",
                        tint = if (!listMode) Color.White else K.Grey, modifier = Modifier.size(20.dp))
                }
                Box(Modifier.size(40.dp).clip(CircleShape)
                    .background(if (listMode) K.Ink else Color.Transparent)
                    .pressable { listMode = true }, Alignment.Center) {
                    Icon(Icons.Filled.ViewList, "List view",
                        tint = if (listMode) Color.White else K.Grey, modifier = Modifier.size(20.dp))
                }
            }
        }
    }

    var showCats by remember { mutableStateOf(false) }
    @Composable
    fun ChipRows() {
        // Single scrollable row by default; category row expands via Filters pill,
        // so the map keeps its space (user screenshot feedback).
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 88.dp)) {
                item { SelectPill(if (showCats) "Filters ▾" else "Filters ▸", showCats || cat != "All") { showCats = !showCats } }
                item { SelectPill(com.komorebi.japan.data.L.t(state.prefs.lang, "3D Terrain", "3D地形"), false) { onTerrain() } }
                item { SelectPill("AR", false) { onAr() } }
                item { SelectPill("● " + com.komorebi.japan.data.L.t(state.prefs.lang, "Live places", "ライブスポット"), liveCat != null) {
                    liveCat = if (liveCat == null) "Eat" else null } }
                item { SelectPill(if (state.prefs.googleKey.isBlank()) "Google ★ 🔒" else "Google ★",
                    liveCat == "Google") { liveCat = "Google" } }
                if (liveCat != null) {
                    item { Box(Modifier.pressable { liveTick++ }) { RefreshSpinner(liveLoading) } }
                    items(Live.categories.keys.toList()) { c ->
                        SelectPill(com.komorebi.japan.data.L.cat(state.prefs.lang, c), liveCat == c) { liveCat = c } }
                } else items(regions) { r -> SelectPill(r, region == r) { region = r } }
            }
            if (showCats) LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 16.dp)) {
                items(cats) { c -> SelectPill(c, cat == c) { cat = c } }
            }
        }
    }

    if (listMode) {
        Column(Modifier.fillMaxSize().background(K.Bg).statusBarsPadding()) {
            Box(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) { TopBar() }
            ChipRows()
            if (shown.isEmpty()) Box(Modifier.fillMaxSize(), Alignment.Center) {
                Text("No destinations in this filter yet.", color = K.Grey, fontWeight = FontWeight.Bold)
            } else LazyColumn(contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                itemsIndexed(shown, key = { _, d -> d.id }) { i, d ->
                    Reveal(i) { DestRowCard(state, d, openDest, Modifier.fillMaxWidth(),
                        selected = d.id == selectedId) }
                }
            }
        }
        return
    }

    Box(Modifier.fillMaxSize().background(Color(0xFFEDEDE8))) {
        // FULL-SCREEN pale desaturated map.
        AndroidView(factory = { context ->
            Configuration.getInstance().load(context, context.getSharedPreferences("osmdroid", 0))
            Configuration.getInstance().userAgentValue = "KOMOREBI/1.2 (Android)"
            MapView(context).apply {
                setTileSource(TileSourceFactory.MAPNIK)
                // Pale, desaturated tiles like the reference: saturation ~0.12 + brightness lift.
                val sat = android.graphics.ColorMatrix().apply { setSaturation(0.12f) }
                val lift = android.graphics.ColorMatrix(floatArrayOf(
                    1.06f, 0f, 0f, 0f, 18f,
                    0f, 1.06f, 0f, 0f, 18f,
                    0f, 0f, 1.06f, 0f, 16f,
                    0f, 0f, 0f, 1f, 0f))
                lift.postConcat(sat)
                overlayManager.tilesOverlay.setColorFilter(
                    android.graphics.ColorMatrixColorFilter(lift))
                setMultiTouchControls(true)
                setBuiltInZoomControls(false)
                val prefs = context.getSharedPreferences("komorebi", 0)
                val lastLat = prefs.getFloat("lastLat", Float.NaN)
                val lastLon = prefs.getFloat("lastLon", Float.NaN)
                if (!lastLat.isNaN() && !lastLon.isNaN()) {
                    controller.setZoom(11.0)
                    controller.setCenter(GeoPoint(lastLat.toDouble(), lastLon.toDouble()))
                } else {
                    controller.setZoom(5.8)
                    controller.setCenter(GeoPoint(37.6, 138.4))
                }
                addMapListener(object : org.osmdroid.events.MapListener {
                    override fun onScroll(e: org.osmdroid.events.ScrollEvent?) = false
                    override fun onZoom(e: org.osmdroid.events.ZoomEvent?): Boolean {
                        val b = zoomLevelDouble.toInt()
                        if (b != zoomBucket) zoomBucket = b
                        return false
                    }
                })
            }.also { mapRef = it }
        }, update = { map ->
            // Rebuild overlays ONLY when something visible changed. AndroidView
            // update runs on every recomposition; 1.6 rebuilt 184 markers
            // each time (tab switch, chip tap, GPS tick) = transition jank.
            val sig = buildString {
                append(zoomBucket); append('|'); append(selectedId); append('|')
                append(shown.size); append('|'); append(shown.firstOrNull()?.id)
                append('|'); append(shown.lastOrNull()?.id); append('|')
                append(liveCat); append('|'); append(livePois.size); append('|')
                append(livePois.firstOrNull()?.id); append('|'); append(selectedPoi?.id)
                append('|'); append(gpsLat?.let { "%.4f".format(it) })
            }
            if (map.tag == sig) return@AndroidView
            map.tag = sig
            map.overlays.clear()
            // Destinations cluster by zoom: whole-Japan = count badges,
            // zoom >= 11 = individual small dots.
            val cell = when { zoomBucket >= 11 -> 0.0; zoomBucket >= 9 -> 0.35
                zoomBucket >= 7 -> 0.8; else -> 1.6 }
            if (cell == 0.0) shown.forEach { d ->
                val m = Marker(map)
                m.position = GeoPoint(d.lat, d.lon); m.title = d.name
                m.snippet = "${d.jp} · ${d.pref}"
                m.icon = haloMarker(map.context, selected = d.id == selectedId)
                m.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                m.setOnMarkerClickListener { _, _ ->
                    selectedId = d.id
                    val idx = shown.indexOfFirst { it.id == d.id }
                    if (idx >= 0) scope.launch { cardRowState.animateScrollToItem(idx) }
                    true
                }
                map.overlays.add(m)
            } else shown.groupBy { (it.lat / cell).toInt() to (it.lon / cell).toInt() }
                .values.forEach { group ->
                    val m = Marker(map)
                    val la = group.map { it.lat }.average(); val lo = group.map { it.lon }.average()
                    m.position = GeoPoint(la, lo)
                    if (group.size == 1) {
                        val d = group.first(); m.title = d.name
                        m.icon = haloMarker(map.context, selected = d.id == selectedId)
                        m.setOnMarkerClickListener { _, _ -> selectedId = d.id; true }
                    } else {
                        m.title = "${group.size} destinations — tap to zoom in"
                        m.icon = MarkerCache.cluster(map.context, group.size)
                        m.setOnMarkerClickListener { _, _ ->
                            map.controller.animateTo(GeoPoint(la, lo),
                                (map.zoomLevelDouble + 2).coerceAtMost(14.0), 600L); true }
                    }
                    m.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                    map.overlays.add(m)
                }
            if (liveCat != null && livePois.size > 25 && zoomBucket < 13) {
                clusterPois(livePois, if (zoomBucket < 10) 0.08 else 0.02).forEach { cl ->
                    val m = Marker(map)
                    m.position = GeoPoint(cl.lat, cl.lon)
                    m.title = "${cl.items.size} places — tap to zoom in"
                    m.icon = if (cl.items.size == 1) haloMarker(map.context)
                        else MarkerCache.cluster(map.context, cl.items.size)
                    m.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                    m.setOnMarkerClickListener { _, _ ->
                        if (cl.items.size == 1) selectedPoi = cl.items.first()
                        else map.controller.animateTo(GeoPoint(cl.lat, cl.lon),
                            (map.zoomLevelDouble + 2).coerceAtMost(17.0), 600L); true }
                    map.overlays.add(m)
                }
            } else if (liveCat != null) livePois.forEach { poi ->
                val m = Marker(map)
                m.position = GeoPoint(poi.lat, poi.lon); m.title = poi.name
                m.icon = haloMarker(map.context, selected = selectedPoi?.id == poi.id)
                m.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                m.setOnMarkerClickListener { _, _ -> selectedPoi = poi; true }
                map.overlays.add(m)
            }
            if (gpsLat != null && gpsLon != null) {
                val m = Marker(map)
                m.position = GeoPoint(gpsLat!!, gpsLon!!)
                m.title = "You are here" + (gpsAcc?.let { " · ±${it.toInt()} m" } ?: "")
                m.icon = haloMarker(map.context, selected = true)
                m.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                map.overlays.add(m)
            }
            map.invalidate()
        }, modifier = Modifier.fillMaxSize())

        // Prominent search button + expanding search bar (1.7).
        AnimatedVisibility(!showMapSearch,
            enter = scaleIn(spring(dampingRatio = 0.55f, stiffness = 420f)) + fadeIn(),
            exit = scaleOut(tween(MotionTokens.Fast)) + fadeOut(tween(MotionTokens.Fast)),
            modifier = Modifier.align(Alignment.TopEnd).statusBarsPadding()
                .padding(top = if (showCats) 212.dp else 148.dp, end = 16.dp)) {
            Box(Modifier.size(56.dp), Alignment.Center) {
                PulseRing(Modifier.size(56.dp))
                Box(Modifier.size(56.dp).shadow(4.dp, CircleShape).clip(CircleShape)
                    .background(K.Ink).pressable { showMapSearch = true },
                    Alignment.Center) {
                    Icon(Icons.Filled.Search, "Search map", tint = Color.White,
                        modifier = Modifier.size(26.dp))
                }
            }
        }
        AnimatedVisibility(showMapSearch,
            enter = fadeIn(MotionTokens.tween(MotionTokens.Base)) +
                expandVertically(MotionTokens.tween(MotionTokens.Slow), expandFrom = Alignment.Top) +
                scaleIn(MotionTokens.tween(MotionTokens.Slow), initialScale = 0.92f,
                    transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.92f, 0f)),
            exit = fadeOut(MotionTokens.tween(MotionTokens.Fast)) +
                shrinkVertically(MotionTokens.tween(MotionTokens.Fast), shrinkTowards = Alignment.Top),
            modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth()
                .statusBarsPadding().padding(top = if (showCats) 212.dp else 148.dp, start = 16.dp, end = 16.dp)
                .zIndex(5f)) {
            WhiteCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PillInput(mapQuery, { mapQuery = it },
                            "Search places, hotels, restaurants…",
                            Modifier.weight(1f), leadingIcon = Icons.Filled.Search,
                            fill = K.Bg)
                        CircleIconBtn("Close search", { showMapSearch = false; mapQuery = "" },
                            fill = K.GreySoft) {
                            Icon(Icons.Filled.Close, "Close", tint = K.Ink)
                        }
                    }
                    if (mapQuery.isBlank()) {
                        if (recentMapSearches.isNotEmpty()) {
                            Spacer(Modifier.height(12.dp))
                            Text("Recent searches", color = K.Grey, fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.bodySmall)
                            Spacer(Modifier.height(8.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                recentMapSearches.forEach { r ->
                                    PeachChip(r) { mapQuery = r } }
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Text("Categories", color = K.Grey, fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.bodySmall)
                        Spacer(Modifier.height(8.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Live.categories.keys.forEach { c ->
                                SelectPill(c, liveCat == c) {
                                    liveCat = c; showMapSearch = false } }
                        }
                    } else {
                        val curated = Logic.search(state.all, mapQuery, "All", "All").take(6)
                        Spacer(Modifier.height(12.dp))
                        if (mapSearching) Text("Searching Japan…", color = K.Grey,
                            fontWeight = FontWeight.Bold)
                        LazyColumn(Modifier.heightIn(max = 380.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(curated, key = { "cur-" + it.id }) { d ->
                                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
                                    .background(K.Bg).pressable {
                                        rememberMapSearch(mapQuery)
                                        showMapSearch = false; selectedId = d.id
                                        mapRef?.controller?.animateTo(
                                            GeoPoint(d.lat, d.lon), 12.0, 700L)
                                    }.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.Place, null, tint = K.Orange)
                                    Spacer(Modifier.width(10.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(d.name, fontWeight = FontWeight.ExtraBold, color = K.Ink)
                                        Text("${d.pref} · ${d.cat} · curated destination",
                                            color = K.Grey, style = MaterialTheme.typography.bodySmall)
                                    }
                                    BlackPillButton("Open", arrow = false) {
                                        rememberMapSearch(mapQuery)
                                        showMapSearch = false; openDest(d.id) }
                                }
                            }
                            items(mapLiveResults, key = { it.id }) { poi ->
                                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
                                    .background(K.Bg).pressable {
                                        rememberMapSearch(mapQuery)
                                        showMapSearch = false
                                        centerLat = poi.lat; centerLon = poi.lon
                                        selectedPoi = poi
                                        mapRef?.controller?.animateTo(
                                            GeoPoint(poi.lat, poi.lon), 15.0, 700L)
                                    }.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.Search, null, tint = K.Orange)
                                    Spacer(Modifier.width(10.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(poi.name, fontWeight = FontWeight.ExtraBold, color = K.Ink)
                                        Text(poi.address.ifBlank { poi.kind } +
                                            (poi.rating?.let { " · ★ $it" } ?: "") +
                                            " · ${poi.source}",
                                            color = K.Grey, style = MaterialTheme.typography.bodySmall)
                                    }
                                    Icon(Icons.Filled.ChevronRight, null, tint = K.Grey)
                                }
                            }
                            if (!mapSearching && curated.isEmpty() && mapLiveResults.isEmpty())
                                item { Text("No matches yet — try a place, hotel or restaurant name.",
                                    color = K.Grey, fontWeight = FontWeight.Bold) }
                        }
                    }
                }
            }
        }

        // Floating top bar + chips over the map.
        Column(Modifier.align(Alignment.TopCenter).fillMaxWidth().statusBarsPadding()
            .padding(top = 14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.padding(horizontal = 16.dp)) { TopBar() }
            ChipRows()
        }

        // Real-time GPS button + follow toggle.
        Column(Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = 240.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(56.dp), Alignment.Center) {
                if (gpsLat != null) PulseRing(Modifier.size(56.dp))
                Box(Modifier.size(56.dp).shadow(3.dp, CircleShape).clip(CircleShape)
                    .background(if (gpsLat != null) K.Orange else Color.White)
                    .pressable { gpsTap() }, Alignment.Center) {
                    Icon(Icons.Filled.MyLocation, "My GPS location",
                        tint = if (gpsLat != null) Color.White else K.Ink, modifier = Modifier.size(26.dp))
                }
            }
            if (gpsLat != null) Box(Modifier.clip(RoundedCornerShape(50)).background(Color.White)
                .pressable { followGps = !followGps }
                .padding(horizontal = 12.dp, vertical = 7.dp)) {
                Text(if (followGps) "Following ●" else "Follow",
                    style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold,
                    color = if (followGps) K.Orange else K.Ink)
            }
            gpsAcc?.let {
                Text("±${it.toInt()} m", style = MaterialTheme.typography.bodySmall, color = K.Ink,
                    modifier = Modifier.clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.92f))
                        .padding(horizontal = 9.dp, vertical = 3.dp))
            }
        }

        // Floating destination cards over the map bottom.
        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.End) {
                Text("© OpenStreetMap contributors",
                    style = MaterialTheme.typography.bodySmall, color = K.Grey,
                    modifier = Modifier.clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.85f))
                        .padding(horizontal = 9.dp, vertical = 3.dp))
            }
            Spacer(Modifier.height(8.dp))
            if (liveCat != null) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    LivePulse("$liveCat · LIVE")
                    Spacer(Modifier.width(10.dp))
                    Text(if (liveLoading) com.komorebi.japan.data.L.t(state.prefs.lang,
                            "Fetching places nearby…", "近くのスポット取得中…")
                        else "${livePois.size} " + com.komorebi.japan.data.L.t(state.prefs.lang,
                            "places within $liveRadiusKm km · updated ${fmtTime(liveUpdated)} · auto-refresh 60s",
                            "件 · ${liveRadiusKm}km以内 · 更新 ${fmtTime(liveUpdated)}"),
                        color = K.Grey, style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f, fill = false)
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.9f))
                            .padding(horizontal = 10.dp, vertical = 5.dp))
                }
                Spacer(Modifier.height(8.dp))
                if (livePois.isEmpty()) {
                    WhiteCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                        Column(Modifier.padding(18.dp)) {
                            Text(when {
                                liveLoading -> com.komorebi.japan.data.L.t(state.prefs.lang,
                                    "Loading live places…", "取得中…")
                                liveCat == "Google" && state.prefs.googleKey.isBlank() ->
                                    com.komorebi.japan.data.L.t(state.prefs.lang,
                                        "Add Google API key to unlock Google ratings, hours & photos (Profile → Settings).",
                                        "Google APIキーを追加すると評価・営業時間・写真が有効になります（プロフィール→設定）。")
                                liveFailed -> com.komorebi.japan.data.L.t(state.prefs.lang,
                                    "Live data failed to load — this is an error, not 'no places'. Tap ↻ to retry.",
                                    "取得に失敗しました。「場所がない」のではありません。↻で再試行。")
                                else -> com.komorebi.japan.data.L.t(state.prefs.lang,
                                    "No $liveCat places listed within $liveRadiusKm km in open data.",
                                    "${liveRadiusKm}km以内に未掲載です。")
                            }, color = K.Grey, fontWeight = FontWeight.Bold)
                            if (liveFailed && !liveLoading) {
                                Spacer(Modifier.height(10.dp))
                                BlackPillButton(com.komorebi.japan.data.L.t(state.prefs.lang,
                                    "Retry now", "再試行"), arrow = false) { liveTick++ }
                            }
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                } else LazyRow(state = liveRowState,
                    flingBehavior = rememberSnapFlingBehavior(liveRowState),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 20.dp)) {
                    items(livePois.take(liveShown), key = { it.id }) { poi ->
                        Box(Modifier.width(300.dp)) { PoiCard(poi, state.prefs.googleKey) { selectedPoi = poi } }
                    }
                    if (livePois.size > liveShown) item {
                        Box(Modifier.width(180.dp).height(96.dp), Alignment.Center) {
                            SelectPill("Load more (${livePois.size - liveShown})", false) {
                                liveShown += 24 }
                        }
                    }
                }
            } else if (shown.isEmpty()) {
                WhiteCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                    Text("No destinations in this filter yet.", color = K.Grey,
                        fontWeight = FontWeight.Bold, modifier = Modifier.padding(18.dp))
                }
                Spacer(Modifier.height(16.dp))
            } else {
                LazyRow(state = cardRowState,
                    flingBehavior = rememberSnapFlingBehavior(cardRowState),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 20.dp)) {
                    items(shown, key = { it.id }) { d ->
                        DestRowCard(state, d, openDest, Modifier.width(300.dp),
                            selected = d.id == selectedId)
                    }
                }
            }
        }
    }
    selectedPoi?.let { PoiSheet(it, centerLat, centerLon, { selectedPoi = null }, state.prefs.googleKey) }
}

/* ---------------- Search ---------------- */

@Composable
fun SearchScreen(state: AppState, onBack: () -> Unit, persist: () -> Unit = {}, openDest: (String) -> Unit) {
    var q by remember { mutableStateOf("") }
    var cat by remember { mutableStateOf("All") }
    var region by remember { mutableStateOf("All") }
    val results = Logic.search(state.all, q, cat, region)
    var liveResults by remember { mutableStateOf<List<Poi>>(emptyList()) }
    var liveSearching by remember { mutableStateOf(false) }
    var selectedPoi by remember { mutableStateOf<Poi?>(null) }
    LaunchedEffect(q) {
        if (q.trim().length < 3) { liveResults = emptyList(); return@LaunchedEffect }
        delay(650) // debounce Nominatim fair-use
        liveSearching = true
        val osm = Live.searchPlace(q.trim()).map { (name, ll) ->
            Poi(id = "nom-${ll.first}-${ll.second}", name = name.substringBefore(","),
                kind = "place", category = "Search", lat = ll.first, lon = ll.second,
                distanceM = 0.0, address = name, source = "Nominatim · OpenStreetMap") }
        val google = Live.googleTextSearch(state.prefs.googleKey, q.trim()) ?: emptyList()
        liveResults = google + osm
        liveSearching = false
    }
    val focus = remember { androidx.compose.ui.focus.FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    Column(Modifier.fillMaxSize().background(K.Bg).statusBarsPadding()
        .padding(top = 14.dp)) {
        Column(Modifier.padding(horizontal = 20.dp)) {
            ScreenHeader("Search Japan", "${results.size} places · English or Japanese", onBack)
            Spacer(Modifier.height(16.dp))
            PillInput(q, { q = it }, "Kyoto, 京都, onsen, castle…",
                Modifier.fillMaxWidth().focusRequester(focus),
                leadingIcon = Icons.Filled.Search)
        }
        Spacer(Modifier.height(14.dp))
        if (q.isBlank()) {
            if (state.searchHistory.isNotEmpty()) {
                Row(Modifier.padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Recent", fontWeight = FontWeight.ExtraBold, color = K.Ink)
                    Spacer(Modifier.weight(1f))
                    Text("Clear", color = K.Vermilion, fontWeight = FontWeight.Bold,
                        modifier = Modifier.pressable { state.searchHistory = emptyList(); persist() })
                }
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(horizontal = 20.dp)) {
                    items(state.searchHistory) { h -> PeachChip(h) { q = h } }
                }
                Spacer(Modifier.height(10.dp))
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 20.dp)) {
                items(listOf("onsen", "castle", "photography", "hidden", "hiking", "food", "伏見", "Kyoto")) { sug ->
                    PeachChip(sug) { q = sug }
                }
            }
            Spacer(Modifier.height(10.dp))
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 20.dp)) {
            items(listOf("All") + state.all.map { it.region }.distinct().sorted()) { r ->
                SelectPill(r, region == r) { region = r } }
        }
        Spacer(Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 20.dp)) {
            items(listOf("All") + state.all.map { it.cat }.distinct().sorted()) { c ->
                SelectPill(c, cat == c) { cat = c } }
        }
        LazyColumn(contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            itemsIndexed(results) { i, d ->
                Reveal(i) { DestRowCard(state, d, { id ->
                    if (q.isNotBlank()) {
                        state.searchHistory = (listOf(q.trim()) +
                            state.searchHistory.filter { it != q.trim() }).take(10)
                        persist()
                    }
                    openDest(id)
                }, Modifier.fillMaxWidth()) }
            }
            if (results.isEmpty() && q.isNotBlank()) item {
                Text("No curated destinations match — live results below cover all of Japan.",
                    color = K.Grey, fontWeight = FontWeight.Bold)
            }
            if (q.trim().length >= 3) {
                item {
                    Column {
                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Live across Japan", style = MaterialTheme.typography.headlineMedium,
                                color = K.Ink, modifier = Modifier.weight(1f))
                            LivePulse()
                        }
                        Text(if (state.prefs.googleKey.isBlank())
                            "OpenStreetMap Nominatim search, pinned in-app. Add a Google Places API (New) " +
                            "key in Profile for Google ratings — Google is never scraped."
                            else "Google Places (your key) + OpenStreetMap, pinned in-app.",
                            color = K.Grey, style = MaterialTheme.typography.bodySmall)
                        Spacer(Modifier.height(10.dp))
                        if (liveSearching) ShimmerBlock(Modifier.fillMaxWidth().height(84.dp))
                        else if (liveResults.isEmpty())
                            Text("No live places found for this search yet.", color = K.Grey,
                                fontWeight = FontWeight.Bold)
                    }
                }
                items(liveResults, key = { it.id }) { poi ->
                    PoiCard(poi, state.prefs.googleKey) { selectedPoi = poi }
                }
            }
        }
    }
    selectedPoi?.let { PoiSheet(it, it.lat, it.lon, { selectedPoi = null }, state.prefs.googleKey) }
}

/* ---------------- Destination detail ---------------- */

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DestinationDetail(state: AppState, d: Destination, onBack: () -> Unit,
                      openDest: (String) -> Unit, persist: () -> Unit) {
    val ctx = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var showTripPicker by remember { mutableStateOf(false) }
    val isSaved = d.id in state.saved
    val haptic = LocalHapticFeedback.current
    fun share() {
        val i = Intent(Intent.ACTION_SEND).apply { type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, "${d.name} (${d.jp}), ${d.pref} — ${d.desc}\nkomorebi://destination/${d.id}") }
        ctx.startActivity(Intent.createChooser(i, "Share destination"))
    }
    val detailListState = rememberLazyListState()
    LazyColumn(state = detailListState, modifier = Modifier.fillMaxSize().background(K.Bg),
        contentPadding = PaddingValues(bottom = 96.dp)) {
        item {
            // Large rounded art top, fading to white at its bottom edge.
            // Parallax read in graphicsLayer: scroll never recomposes detail.
            Box(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 16.dp)
                .statusBarsPadding().height(368.dp)
                .shadow(4.dp, RoundedCornerShape(32.dp)).clip(RoundedCornerShape(32.dp))) {
                Box(Modifier.fillMaxSize().graphicsLayer {
                    translationY = if (detailListState.firstVisibleItemIndex == 0)
                        detailListState.firstVisibleItemScrollOffset * 0.32f else 110f
                    val sc = 1f + (if (detailListState.firstVisibleItemIndex == 0)
                        -detailListState.firstVisibleItemScrollOffset else 0) / 2400f
                    scaleX = sc.coerceIn(1f, 1.08f); scaleY = sc.coerceIn(1f, 1.08f)
                }) { DestImage(d, Modifier.fillMaxSize()) }
                LightSweep(Modifier.fillMaxSize())
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
                    0.55f to Color.Transparent, 1f to Color.White)))
                Row(Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    CircleIconBtn("Back", onBack) {
                        Icon(Icons.Filled.ArrowBack, "Back", tint = K.Ink) }
                    Spacer(Modifier.weight(1f))
                    CircleIconBtn("Copy Japanese name", {
                        clipboard.setText(androidx.compose.ui.text.AnnotatedString(d.jp))
                        Toast.makeText(ctx, "Copied ${d.jp}", Toast.LENGTH_SHORT).show()
                    }) { Icon(Icons.Filled.ContentCopy, "Copy", tint = K.Ink, modifier = Modifier.size(20.dp)) }
                }
            }
            Column(Modifier.padding(horizontal = 22.dp)) {
                Spacer(Modifier.height(20.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PillTag(com.komorebi.japan.data.L.cat(state.prefs.lang, d.cat))
                    PillTag(com.komorebi.japan.data.L.cat(state.prefs.lang, d.region), K.RoseSoft)
                    if (d.hidden) PillTag(com.komorebi.japan.data.L.cat(state.prefs.lang, "Hidden gem"), K.PeachSoft)
                }
                Spacer(Modifier.height(12.dp))
                Text(if (com.komorebi.japan.data.L.jp(state.prefs.lang)) d.jp else d.name,
                    style = MaterialTheme.typography.displayMedium, color = K.Ink)
                Spacer(Modifier.height(6.dp))
                Text(if (com.komorebi.japan.data.L.jp(state.prefs.lang)) d.name else d.jp,
                    color = K.Grey, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(14.dp))
                MetaRow(Icons.Filled.LocationOn, "${d.pref} · ${d.region} · ${"%.4f".format(d.lat)}, ${"%.4f".format(d.lon)}")
                Spacer(Modifier.height(7.dp))
                MetaRow(Icons.Filled.Schedule, com.komorebi.japan.data.L.t(state.prefs.lang, "Best season: ${d.season} · verify hours on the official site", "ベストシーズン：${com.komorebi.japan.data.L.cat(state.prefs.lang, d.season)}"))
                Spacer(Modifier.height(20.dp))
                // Black pill Direction CTA + circular grey icon buttons.
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    BlackPillButton(com.komorebi.japan.data.L.t(state.prefs.lang, "Direction", "経路"), Modifier.weight(1f)) {
                        val i = Intent(Intent.ACTION_VIEW,
                            Uri.parse("geo:${d.lat},${d.lon}?q=${d.lat},${d.lon}(${Uri.encode(d.name)})"))
                        runCatching { ctx.startActivity(i) }
                            .onFailure { Toast.makeText(ctx, "No maps app found", Toast.LENGTH_SHORT).show() }
                    }
                    SaveBurstButton(isSaved, if (isSaved) "Saved" else "Save", {
                        haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                        val adding = !isSaved
                        state.saved = if (adding) state.saved + d.id else state.saved - d.id
                        persist()
                        if (adding) Toast.makeText(ctx, "Saved ${d.name}",
                            Toast.LENGTH_SHORT).show()
                    }, size = 52.dp)
                    CircleIconBtn("Share", { share() }, fill = K.GreySoft, size = 52.dp) {
                        Icon(Icons.Filled.Share, "Share", tint = K.Ink, modifier = Modifier.size(21.dp))
                    }
                    CircleIconBtn("Add to trip", { showTripPicker = true },
                        fill = K.GreySoft, size = 52.dp) {
                        Icon(Icons.Filled.MoreHoriz, "More", tint = K.Ink)
                    }
                }
                Spacer(Modifier.height(22.dp))
                // Story in a white card.
                WhiteCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(22.dp)) {
                        Text(com.komorebi.japan.data.L.t(state.prefs.lang, "The story", "物語"), style = MaterialTheme.typography.headlineMedium, color = K.Ink)
                        Spacer(Modifier.height(10.dp))
                        Text(if (com.komorebi.japan.data.L.jp(state.prefs.lang))
                                com.komorebi.japan.data.UpgradeData.jpLongFor(d.id)
                                    ?: com.komorebi.japan.data.L.jpSummary(d.jp, d.pref, d.cat, d.season, d.hidden)
                            else d.desc,
                            style = MaterialTheme.typography.bodyLarge, color = K.Ink.copy(alpha = 0.85f))
                        if (d.culture.isNotBlank()) {
                            Spacer(Modifier.height(20.dp))
                            Text(com.komorebi.japan.data.L.t(state.prefs.lang, "Cultural note", "文化メモ"), style = MaterialTheme.typography.titleLarge, color = K.Ink)
                            Spacer(Modifier.height(8.dp))
                            Text(d.culture, style = MaterialTheme.typography.bodyMedium,
                                color = K.Ink.copy(alpha = 0.78f))
                        }
                        Spacer(Modifier.height(20.dp))
                        Text(com.komorebi.japan.data.L.t(state.prefs.lang, "Plan your visit", "訪問プラン"), style = MaterialTheme.typography.titleLarge, color = K.Ink)
                        Spacer(Modifier.height(10.dp))
                        if (d.duration.isNotBlank()) {
                            Spacer(Modifier.height(7.dp))
                            MetaRow(Icons.Filled.Timer, "Suggested visit: ${d.duration}")
                        }
                        if (d.station.isNotBlank()) {
                            Spacer(Modifier.height(7.dp))
                            MetaRow(Icons.Filled.Train, d.station)
                        }
                        if (d.difficulty.isNotBlank() || d.elevation.isNotBlank()) {
                            Spacer(Modifier.height(7.dp))
                            MetaRow(Icons.Filled.Terrain,
                                listOf(d.difficulty, d.elevation).filter { it.isNotBlank() }
                                    .joinToString(" · ") +
                                    " — check weather, gear and official trail status")
                        }
                        if (d.photoTip.isNotBlank()) {
                            Spacer(Modifier.height(7.dp))
                            MetaRow(Icons.Filled.PhotoCamera, d.photoTip)
                        }
                        Spacer(Modifier.height(7.dp))
                        MetaRow(Icons.Filled.Accessible, d.access)
                        Spacer(Modifier.height(7.dp))
                        MetaRow(Icons.Filled.Info,
                            "Hours, tickets & contact: see Tickets section + live nearby below")
                        Images.credits[d.id]?.let { c ->
                            Spacer(Modifier.height(14.dp))
                            Text("Photo: ${c.artist} · ${c.license} · Wikimedia Commons",
                                style = MaterialTheme.typography.bodySmall, color = K.Grey)
                        }
                        if (d.tags.isNotEmpty()) {
                            Spacer(Modifier.height(16.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                d.tags.forEach { PeachChip(it.replaceFirstChar { c -> c.uppercase() }) }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                GallerySection(state, d)
                Spacer(Modifier.height(16.dp))
                EnrichmentSections(state, d)
                Spacer(Modifier.height(16.dp))
                LiveWeatherCard(state, d)
                Spacer(Modifier.height(14.dp))
                DeepSections(state, d, openDest)
                Spacer(Modifier.height(14.dp))
                TaxiCard(d)
                Spacer(Modifier.height(20.dp))
                LiveNearbySection(state, d.lat, d.lon)
                SectionHeading(com.komorebi.japan.data.L.t(state.prefs.lang, "Nearby", "近く"), com.komorebi.japan.data.L.t(state.prefs.lang, "Straight-line distance from this destination.", "このスポットからの直線距離。"))
                var radius by remember { mutableStateOf(100.0) }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(10.0 to "10 km", 30.0 to "30 km", 100.0 to "100 km",
                        Double.MAX_VALUE to "All").forEach { (r, label) ->
                        SelectPill(label, radius == r) { radius = r }
                    }
                }
                Spacer(Modifier.height(10.dp))
                val near = Logic.nearby(state.all, d, limit = 8, radiusKm = radius)
                if (near.isEmpty()) Text("Nothing within this radius yet — widen it above.",
                    color = K.Grey, fontWeight = FontWeight.Bold)
                near.forEach { (n, km) ->
                    DestRowCard(state, n, openDest,
                        Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                        PillTag("${"%.0f".format(km)} km", K.PeachSoft)
                    }
                }
            }
        }
        items(emptyList<Pair<Destination, Double>>()) { (n, km) ->
            DestRowCard(state, n, openDest,
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp)) {
                PillTag("${"%.0f".format(km)} km", K.PeachSoft)
            }
        }
    }
    if (showTripPicker) {
        ModalBottomSheet(onDismissRequest = { showTripPicker = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false),
            containerColor = Color.White, shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)) {
            Column(Modifier.padding(horizontal = 22.dp).navigationBarsPadding().padding(bottom = 64.dp)) {
                Text("Add to trip", style = MaterialTheme.typography.headlineMedium, color = K.Ink)
                Spacer(Modifier.height(12.dp))
                if (state.trips.isEmpty())
                    Text("No trips yet — create one from the Trips tab, or use the Concierge.", color = K.Grey)
                state.trips.forEach { t ->
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
                        .background(K.Bg).pressable {
                            state.trips = state.trips.map { if (it.id == t.id) it.copy(
                                days = it.days.mapIndexed { i, day ->
                                    if (i == 0) day.copy(stops = day.stops + TripStop(d.id)) else day })
                                else it }
                            persist(); showTripPicker = false
                            Toast.makeText(ctx, "Added to ${t.name}", Toast.LENGTH_SHORT).show()
                        }.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(44.dp).clip(CircleShape).background(K.PeachSoft),
                            Alignment.Center) {
                            Icon(Icons.Filled.Luggage, null, tint = K.Vermilion, modifier = Modifier.size(21.dp))
                        }
                        Spacer(Modifier.width(13.dp))
                        Column(Modifier.weight(1f)) {
                            Text(t.name, style = MaterialTheme.typography.titleMedium, color = K.Ink)
                            Text("${t.days.size} days · ${t.days.sumOf { it.stops.size }} stops",
                                color = K.Grey, style = MaterialTheme.typography.bodySmall)
                        }
                        Icon(Icons.Filled.ChevronRight, null, tint = K.Grey)
                    }
                    Spacer(Modifier.height(9.dp))
                }
            }
        }
    }
}

/* ---------------- Saved ---------------- */

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SavedScreen(state: AppState, persist: () -> Unit, openDest: (String) -> Unit) {
    var newCollection by remember { mutableStateOf("") }
    LazyColumn(Modifier.fillMaxSize().background(K.Bg).statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 28.dp)) {
        item {
            PageTitle("Saved", "${state.saved.size} places kept for later")
            SectionHeading("Collections")
            WhiteCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp)) {
                    PillInput(newCollection, { newCollection = it }, "New collection name",
                        Modifier.fillMaxWidth(), fill = K.GreySoft)
                    Spacer(Modifier.height(12.dp))
                    BlackPillButton("Create collection", Modifier.fillMaxWidth(), arrow = false) {
                        if (newCollection.isNotBlank()) {
                            state.collections = state.collections + PlaceCollection(newCollection.trim())
                            newCollection = ""; persist()
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
        }
        items(state.collections) { c ->
            WhiteCard(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                Column(Modifier.padding(18.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(c.name, style = MaterialTheme.typography.titleLarge, color = K.Ink)
                            Text("${c.items.size} places", color = K.Grey,
                                style = MaterialTheme.typography.bodySmall)
                        }
                        val ctx = LocalContext.current
                        CircleIconBtn("Share collection", {
                            val text = buildString {
                                appendLine("KOMOREBI collection · ${c.name}")
                                c.items.mapNotNull { state.byId(it) }.forEach {
                                    appendLine("• ${it.name} (${it.jp}), ${it.pref} — komorebi://destination/${it.id}")
                                }
                            }
                            val i = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"; putExtra(Intent.EXTRA_TEXT, text) }
                            ctx.startActivity(Intent.createChooser(i, "Share collection"))
                        }, fill = K.GreySoft, size = 42.dp) {
                            Icon(Icons.Filled.Share, "Share", tint = K.Ink, modifier = Modifier.size(19.dp))
                        }
                        Spacer(Modifier.width(8.dp))
                        CircleIconBtn("Delete collection", {
                            state.collections = state.collections - c; persist()
                        }, fill = K.GreySoft, size = 42.dp) {
                            Icon(Icons.Filled.Delete, "Delete", tint = K.Ink, modifier = Modifier.size(19.dp))
                        }
                    }
                    if (c.items.isEmpty()) Text("Add saved places below.", color = K.Grey,
                        modifier = Modifier.padding(top = 8.dp))
                    c.items.mapNotNull { state.byId(it) }.forEach { d ->
                        Row(Modifier.fillMaxWidth().pressable { openDest(d.id) }
                            .padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                            DestImage(d, Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)))
                            Spacer(Modifier.width(11.dp))
                            Column(Modifier.weight(1f)) {
                                Text(d.name, fontWeight = FontWeight.Bold, color = K.Ink)
                                MetaRow(Icons.Filled.LocationOn, "${d.pref} · ${d.jp}")
                            }
                            Icon(Icons.Filled.ChevronRight, null, tint = K.Grey)
                        }
                    }
                    val addable = state.saved.filter { it !in c.items }
                    if (addable.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            addable.mapNotNull { state.byId(it) }.forEach { d ->
                                PeachChip("+ ${d.name}") {
                                    state.collections = state.collections.map {
                                        if (it.name == c.name) it.copy(items = it.items + d.id) else it }
                                    persist()
                                }
                            }
                        }
                    }
                }
            }
        }
        item { SectionHeading("All saved places") }
        if (state.saved.isEmpty()) item {
            WhiteCard(Modifier.fillMaxWidth()) {
                Text("Nothing saved yet. Tap the bookmark on any destination.",
                    color = K.Grey, fontWeight = FontWeight.Bold, modifier = Modifier.padding(20.dp))
            }
        }
        items(state.saved.mapNotNull { state.byId(it) }) { d ->
            DestRowCard(state, d, openDest, Modifier.fillMaxWidth().padding(vertical = 6.dp))
        }
    }
}

/* ---------------- Trips ---------------- */

@Composable
fun TripsScreen(state: AppState, persist: () -> Unit, openDest: (String) -> Unit, onConcierge: () -> Unit,
                onTripRoute: (String) -> Unit = {}) {
    val ctx = LocalContext.current
    var newName by remember { mutableStateOf("") }
    var importCode by remember { mutableStateOf("") }
    var expandedId by remember { mutableStateOf<String?>(null) }
    LazyColumn(Modifier.fillMaxSize().background(K.Bg).statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 28.dp)) {
        item {
            PageTitle("Trips", "Design journeys, day by day.")
            Spacer(Modifier.height(18.dp))
            WhiteCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp)) {
                    PillInput(newName, { newName = it }, "New trip name",
                        Modifier.fillMaxWidth(), fill = K.GreySoft)
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        BlackPillButton("Create", Modifier.weight(1f), arrow = false) {
                            if (newName.isNotBlank()) {
                                state.trips = state.trips +
                                    Trip("trip-${System.currentTimeMillis()}", newName.trim())
                                newName = ""; persist()
                            }
                        }
                        GreyPillButton("✦ Concierge", Modifier.weight(1.25f)) { onConcierge() }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            OfflineBanner()
            WhiteCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp)) {
                    Text("Plan together", style = MaterialTheme.typography.titleLarge, color = K.Ink)
                    Text("Share a trip code with friends — they import it here. Local only, no account or server.",
                        color = K.Grey, style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(12.dp))
                    PillInput(importCode, { importCode = it }, "Paste KOMOREBI1: trip code…",
                        Modifier.fillMaxWidth(), fill = K.GreySoft)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        BlackPillButton("Import trip", Modifier.weight(1f), arrow = false) {
                            val t = TripCode.decode(importCode)
                            if (t != null) {
                                state.trips = state.trips + t; importCode = ""; persist()
                                Toast.makeText(ctx, "Trip imported", Toast.LENGTH_SHORT).show()
                            } else Toast.makeText(ctx, "That code did not parse", Toast.LENGTH_SHORT).show()
                        }
                        GreyPillButton("Offline pack") {
                            val ids = (state.trips.flatMap { t -> t.days.flatMap { d -> d.stops.map { it.destId } } } +
                                state.saved).distinct()
                            state.offlinePack = org.json.JSONObject().apply {
                                put("savedAt", System.currentTimeMillis())
                                put("places", org.json.JSONArray(ids.mapNotNull { id ->
                                    state.byId(id)?.let { d -> org.json.JSONObject().apply {
                                        put("id", d.id); put("name", d.name); put("jp", d.jp)
                                        put("pref", d.pref); put("station", d.station)
                                        put("desc", d.desc)
                                    } }
                                }))
                                put("emergency", "Police 110 · Fire/Ambulance 119 · Visitor Hotline 050-3816-2787")
                            }.toString()
                            persist()
                            Toast.makeText(ctx, "Offline pack saved: ${ids.size} places + emergency info",
                                Toast.LENGTH_LONG).show()
                        }
                    }
                    if (state.offlinePack != null) Text(
                        "Offline pack ready on this device — trips, saved places and emergency info work without network.",
                        color = K.Grey, style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 10.dp))
                }
            }
            Spacer(Modifier.height(14.dp))
            if (state.trips.isEmpty()) WhiteCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp)) {
                    PillTag("No trips yet")
                    Spacer(Modifier.height(10.dp))
                    Text("Create one above, or let the Concierge draft a grounded itinerary.",
                        color = K.Grey, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        items(state.trips) { trip ->
            WhiteCard(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                Column(Modifier.padding(18.dp)) {
                    Row(Modifier.fillMaxWidth().pressable {
                            expandedId = if (expandedId == trip.id) null else trip.id },
                        verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(48.dp).clip(CircleShape).background(K.PeachSoft),
                            Alignment.Center) {
                            Icon(Icons.Filled.Luggage, null, tint = K.Vermilion)
                        }
                        Spacer(Modifier.width(13.dp))
                        Column(Modifier.weight(1f)) {
                            Text(trip.name, style = MaterialTheme.typography.titleLarge, color = K.Ink)
                            Text("${trip.days.size} days · ${trip.days.sumOf { it.stops.size }} stops" +
                                if (trip.budgetJpy > 0) " · budget ¥${trip.budgetJpy}" else "",
                                color = K.Grey, style = MaterialTheme.typography.bodySmall)
                        }
                        Icon(if (expandedId == trip.id) Icons.Filled.ExpandLess
                             else Icons.Filled.ExpandMore, "Expand", tint = K.Grey)
                    }
                    if (expandedId == trip.id) {
                        trip.days.forEachIndexed { di, day ->
                            Row(verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(top = 18.dp, bottom = 6.dp)) {
                                Box(Modifier.size(10.dp).clip(CircleShape).background(K.Orange))
                                Spacer(Modifier.width(9.dp))
                                Text(day.label.uppercase(), style = MaterialTheme.typography.labelSmall,
                                    color = K.Vermilion)
                                Spacer(Modifier.width(10.dp))
                                Box(Modifier.weight(1f).height(1.dp).background(K.GreySoft))
                            }
                            if (day.stops.isEmpty())
                                Text("No stops — add from a destination page.", color = K.Grey)
                            day.stops.forEachIndexed { si, stop ->
                                val d = state.byId(stop.destId)
                                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Box(Modifier.size(24.dp).clip(CircleShape).background(K.Ink),
                                            Alignment.Center) {
                                            Text("${si + 1}", color = Color.White,
                                                style = MaterialTheme.typography.labelSmall)
                                        }
                                        if (si < day.stops.size - 1)
                                            Box(Modifier.width(2.dp).height(14.dp).background(K.Peach))
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    if (d != null) DestImage(d,
                                        Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)))
                                    Spacer(Modifier.width(10.dp))
                                    Column(Modifier.weight(1f).pressable { d?.let { openDest(it.id) } }) {
                                        Text(d?.name ?: stop.destId, fontWeight = FontWeight.Bold,
                                            color = K.Ink)
                                        if (d != null) MetaRow(Icons.Filled.LocationOn, "${d.pref} · ${d.jp}")
                                    }
                                    IconButton(onClick = { if (si > 0) {
                                        state.trips = moveStop(state.trips, trip.id, di, si, si - 1); persist() } }) {
                                        Icon(Icons.Filled.ArrowUpward, "Move up", tint = K.Grey) }
                                    IconButton(onClick = { if (si < day.stops.size - 1) {
                                        state.trips = moveStop(state.trips, trip.id, di, si, si + 1); persist() } }) {
                                        Icon(Icons.Filled.ArrowDownward, "Move down", tint = K.Grey) }
                                    IconButton(onClick = {
                                        state.trips = state.trips.map { t -> if (t.id == trip.id) t.copy(
                                            days = t.days.mapIndexed { i, dy ->
                                                if (i == di) dy.copy(stops = dy.stops.filterIndexed { j, _ -> j != si })
                                                else dy }) else t }
                                        persist()
                                    }) { Icon(Icons.Filled.Close, "Remove stop", tint = K.Grey) }
                                }
                            }
                        }
                        if (trip.notes.isNotEmpty()) Text(trip.notes,
                            style = MaterialTheme.typography.bodySmall, color = K.Grey,
                            modifier = Modifier.padding(top = 12.dp))
                        Spacer(Modifier.height(16.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                            GreyPillButton("+ Day") {
                                state.trips = state.trips.map {
                                    if (it.id == trip.id) it.copy(days = it.days + TripDay("Day ${it.days.size + 1}"))
                                    else it }
                                persist()
                            }
                            GreyPillButton("Export") {
                                val text = buildString {
                                    appendLine("KOMOREBI · ${trip.name}")
                                    trip.days.forEach { day -> appendLine(day.label)
                                        day.stops.forEach { s -> state.byId(s.destId)?.let {
                                            appendLine("  • ${it.name} (${it.jp}), ${it.pref}") } } }
                                    if (trip.notes.isNotEmpty()) appendLine(trip.notes)
                                }
                                val i = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"; putExtra(Intent.EXTRA_TEXT, text) }
                                ctx.startActivity(Intent.createChooser(i, "Export itinerary"))
                            }
                            GreyPillButton("Delete") {
                                state.trips = state.trips.filter { it.id != trip.id }; persist()
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                            GreyPillButton("Route map") { onTripRoute(trip.id) }
                            GreyPillButton("Share code") {
                                val i = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT,
                                        "Join my KOMOREBI trip '${trip.name}' — import this code in Trips:\n" +
                                            TripCode.encode(trip))
                                }
                                ctx.startActivity(Intent.createChooser(i, "Share trip code"))
                            }
                            GreyPillButton("Remind me") {
                                val ok = scheduleReminder(ctx, "KOMOREBI · ${trip.name}",
                                    "Your Japan journey: ${trip.days.sumOf { it.stops.size }} stops planned.",
                                    60)
                                Toast.makeText(ctx,
                                    if (ok) "Reminder set for 1 hour from now (local notification)"
                                    else "Reminder could not be scheduled",
                                    Toast.LENGTH_LONG).show()
                            }
                        }
                        // Day timing + conflict warnings
                        trip.days.forEach { day ->
                            val dests = day.stops.mapNotNull { state.byId(it.destId) }
                            if (dests.isNotEmpty()) {
                                val visitH = dests.sumOf { Logic.durationHours(it.duration) }
                                var travelH = 0.0
                                for (i in 0 until dests.size - 1) travelH += Logic.travelEstimate(
                                    Logic.haversineKm(dests[i].lat, dests[i].lon,
                                        dests[i + 1].lat, dests[i + 1].lon)).first
                                val total = visitH + travelH
                                Text("${day.label}: ~${"%.1f".format(total)} h total" +
                                    if (total > 11) " — very full, consider splitting" else "",
                                    color = if (total > 11) K.Vermilion else K.Grey,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(top = 8.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

fun moveStop(trips: List<Trip>, tripId: String, dayIdx: Int, from: Int, to: Int): List<Trip> =
    trips.map { t -> if (t.id != tripId) t else t.copy(days = t.days.mapIndexed { i, day ->
        if (i != dayIdx) day else { val s = day.stops.toMutableList()
            val item = s.removeAt(from); s.add(to, item); day.copy(stops = s) }
    }) }

/* ---------------- Concierge ---------------- */

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ConciergeScreen(state: AppState, onBack: () -> Unit, onCreated: () -> Unit) {
    var days by remember { mutableIntStateOf(4) }
    var region by remember { mutableStateOf("All Japan") }
    val regions = listOf("All Japan") + state.all.map { it.region }.distinct().sorted()
    Column(Modifier.fillMaxSize().background(K.Bg).statusBarsPadding()
        .verticalScroll(rememberScrollState()).padding(20.dp)) {
        ScreenHeader("Komorebi Concierge",
            "Grounded only in verified destinations. No invented schedules or prices.", onBack)
        Spacer(Modifier.height(20.dp))
        WhiteCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(46.dp).clip(CircleShape).background(K.Orange), Alignment.Center) {
                        Icon(Icons.Filled.AutoAwesome, null, tint = Color.White)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("Design my journey", style = MaterialTheme.typography.titleLarge, color = K.Ink)
                        Text("A transparent on-device rules engine", color = K.Grey,
                            style = MaterialTheme.typography.bodySmall)
                    }
                }
                SectionHeading("How many days?")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(2, 3, 4, 5, 7).forEach { n ->
                        SelectPill("$n days", days == n) { days = n } }
                }
                SectionHeading("Where?")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    regions.forEach { r -> SelectPill(r, region == r) { region = r } }
                }
                SectionHeading("Your interests")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.prefs.interests.forEach {
                        PeachChip(it.replaceFirstChar { c -> c.uppercase() }) }
                }
                Text("Edit interests in Profile.", color = K.Grey,
                    style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 10.dp))
                Spacer(Modifier.height(24.dp))
                BlackPillButton("Design my journey", Modifier.fillMaxWidth()) {
                    state.trips = state.trips +
                        Logic.conciergeTrip(state.all, days, state.prefs.interests, region)
                    onCreated()
                }
            }
        }
        Text("A server-side RAG concierge is a documented launch phase — see README.",
            style = MaterialTheme.typography.bodySmall, color = K.Grey,
            modifier = Modifier.padding(top = 16.dp))
    }
}

/* ---------------- Profile ---------------- */

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(state: AppState, persist: () -> Unit, onSafety: () -> Unit,
                  onAdmin: () -> Unit, onWallet: () -> Unit = {}, onCredits: () -> Unit = {},
                  onHelp: () -> Unit = {}, onPhrases: () -> Unit = {}, onStudio: () -> Unit = {}) {
    var name by remember(state.prefs.name) { mutableStateOf(state.prefs.name) }
    Column(Modifier.fillMaxSize().background(K.Bg).statusBarsPadding()
        .verticalScroll(rememberScrollState())
        .padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 28.dp)) {
        PageTitle("Profile", if (state.prefs.guest)
            "Guest traveller · data stays on this device" else "Signed in")
        Spacer(Modifier.height(18.dp))
        // Orange-gradient identity card (reference e-Card).
        Box(Modifier.fillMaxWidth().height(196.dp).shadow(4.dp, RoundedCornerShape(28.dp))
            .clip(RoundedCornerShape(28.dp))) {
            OrangeHeroArt(Modifier.fillMaxSize())
            Column(Modifier.fillMaxSize().padding(22.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    PillTag("KOMOREBI", Color.White.copy(alpha = 0.88f), K.Ink)
                    Text("${state.saved.size} saved · ${state.trips.size} trips",
                        color = Color.White, fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.bodySmall)
                }
                Spacer(Modifier.weight(1f))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(58.dp).clip(CircleShape).background(Color.White),
                        Alignment.Center) {
                        Text(state.prefs.name.take(1).uppercase(), color = K.Vermilion,
                            style = MaterialTheme.typography.headlineMedium)
                    }
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text(state.prefs.name, color = Color.White,
                            style = MaterialTheme.typography.headlineMedium)
                        Text("${state.prefs.pace} pace · ${state.prefs.budget}",
                            color = Color.White.copy(alpha = 0.92f), fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        WhiteCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(20.dp)) {
                Text("Display name", style = MaterialTheme.typography.titleLarge, color = K.Ink)
                Spacer(Modifier.height(12.dp))
                PillInput(name, { name = it }, "Your name", Modifier.fillMaxWidth(), fill = K.GreySoft)
                Spacer(Modifier.height(12.dp))
                BlackPillButton("Save name", Modifier.fillMaxWidth(), arrow = false) {
                    state.prefs = state.prefs.copy(name = name.ifBlank { "Traveller" }); persist()
                }
                Spacer(Modifier.height(18.dp))
                MetaRow(Icons.Filled.Language,
                    "Language: ${state.prefs.lang} · Pace: ${state.prefs.pace} · Budget: ${state.prefs.budget}")
                Spacer(Modifier.height(12.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.prefs.interests.forEach {
                        PeachChip(it.replaceFirstChar { c -> c.uppercase() }) }
                }
                Spacer(Modifier.height(18.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Reduce motion", fontWeight = FontWeight.Bold, color = K.Ink)
                        Text("Calms animations; also follows system animator scale",
                            style = MaterialTheme.typography.bodySmall, color = K.Grey)
                    }
                    Switch(state.prefs.reducedMotion,
                        { state.prefs = state.prefs.copy(reducedMotion = it); persist() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White, checkedTrackColor = K.Orange,
                            uncheckedThumbColor = Color.White, uncheckedTrackColor = Color(0xFFD8D8D2),
                            uncheckedBorderColor = Color.Transparent, checkedBorderColor = Color.Transparent))
                }
            }
        }
        SectionHeading("Settings")
        WhiteCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(20.dp)) {
                Text("Language / 言語", style = MaterialTheme.typography.titleLarge, color = K.Ink)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    SelectPill("English", state.prefs.lang != "Japanese") {
                        state.prefs = state.prefs.copy(lang = "English"); persist() }
                    SelectPill("日本語", state.prefs.lang == "Japanese") {
                        state.prefs = state.prefs.copy(lang = "Japanese"); persist() }
                }
                Spacer(Modifier.height(18.dp))
                Text(com.komorebi.japan.data.L.t(state.prefs.lang, "Google Places API (New) key", "Google APIキー"),
                    style = MaterialTheme.typography.titleLarge, color = K.Ink)
                Spacer(Modifier.height(6.dp))
                Text(if (state.prefs.googleKey.isBlank())
                        com.komorebi.japan.data.L.t(state.prefs.lang,
                            "Add a Google API key to unlock Google ratings, hours & photos. " +
                                "In Google Cloud: enable billing, enable \"Places API (New)\" " +
                                "(not the legacy Places API), and restrict the key to Places API (New) only. " +
                                "Do not set an Android app restriction — these are web-service calls and it would block them. " +
                                "Key is encrypted on this device (Android Keystore), never sent anywhere except Google.",
                            "Google APIキーを追加すると評価・営業時間・写真が有効になります。キーは端末内で暗号化保存されます。")
                    else com.komorebi.japan.data.L.t(state.prefs.lang,
                        "✓ Google unlocked — ratings, hours & photos live in Explore (Google ★ chip) and Live nearby.",
                        "✓ Google有効化済み — 地図のGoogleチップで評価・営業時間・写真が表示されます。"),
                    color = K.Grey, style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(10.dp))
                var gkey by remember(state.prefs.googleKey) { mutableStateOf(state.prefs.googleKey) }
                PillInput(gkey, { gkey = it }, "Paste your Google API key",
                    Modifier.fillMaxWidth(), fill = K.GreySoft, password = true)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    BlackPillButton(com.komorebi.japan.data.L.t(state.prefs.lang, "Save key", "キーを保存"),
                        Modifier.weight(1f), arrow = false) {
                        state.prefs = state.prefs.copy(googleKey = gkey.trim()); persist() }
                    val testCtx = LocalContext.current
                    val testScope = rememberCoroutineScope()
                    GreyPillButton(com.komorebi.japan.data.L.t(state.prefs.lang, "Test key", "テスト")) {
                        testScope.launch {
                            val r = Live.googlePlaces(gkey.trim(), 35.6812, 139.7671, 2000, "restaurant")
                            Toast.makeText(testCtx, if (r != null)
                                "Google key works ✓ ${r.size} places near Tokyo Station"
                                else "Key test failed — check billing is on, \"Places API (New)\" is enabled (not legacy Places API), the key is restricted to Places API (New) only, and no Android app restriction is set",
                                Toast.LENGTH_LONG).show()
                        }
                    }
                    if (state.prefs.googleKey.isNotBlank())
                        GreyPillButton(com.komorebi.japan.data.L.t(state.prefs.lang, "Clear", "削除")) {
                            gkey = ""; state.prefs = state.prefs.copy(googleKey = ""); persist() }
                }
                Spacer(Modifier.height(18.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Large text", fontWeight = FontWeight.Bold, color = K.Ink)
                        Text("Accessibility: bigger type across the app",
                            style = MaterialTheme.typography.bodySmall, color = K.Grey)
                    }
                    Switch(state.prefs.largeText,
                        { state.prefs = state.prefs.copy(largeText = it); persist() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White, checkedTrackColor = K.Orange,
                            uncheckedThumbColor = Color.White, uncheckedTrackColor = Color(0xFFD8D8D2),
                            uncheckedBorderColor = Color.Transparent, checkedBorderColor = Color.Transparent))
                }
                Spacer(Modifier.height(14.dp))
                val ctx = LocalContext.current
                val notifLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
                    androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) { }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Trip reminders", fontWeight = FontWeight.Bold, color = K.Ink)
                        Text("Local notifications only — no server push",
                            style = MaterialTheme.typography.bodySmall, color = K.Grey)
                    }
                    Switch(state.prefs.notif, { on ->
                        state.prefs = state.prefs.copy(notif = on); persist()
                        if (on && android.os.Build.VERSION.SDK_INT >= 33)
                            notifLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                    }, colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White, checkedTrackColor = K.Orange,
                        uncheckedThumbColor = Color.White, uncheckedTrackColor = Color(0xFFD8D8D2),
                        uncheckedBorderColor = Color.Transparent, checkedBorderColor = Color.Transparent))
                }
                Spacer(Modifier.height(18.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GreyPillButton("Export my data") {
                        val text = buildString {
                            appendLine("KOMOREBI local data export")
                            appendLine("Name: ${state.prefs.name} · Saved: ${state.saved.size} · Trips: ${state.trips.size}")
                            state.trips.forEach { appendLine("Trip: ${it.name} — ${TripCode.encode(it)}") }
                            appendLine("Saved: " + state.saved.joinToString())
                            appendLine("Collections: " + state.collections.joinToString { it.name })
                        }
                        val i = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"; putExtra(Intent.EXTRA_TEXT, text) }
                        ctx.startActivity(Intent.createChooser(i, "Export my data"))
                    }
                    GreyPillButton("Delete local data") {
                        state.saved = emptyList(); state.trips = emptyList()
                        state.collections = listOf(PlaceCollection("Dream Japan Trip"))
                        state.custom = emptyList(); state.recent = emptyList()
                        state.wallet = emptyList(); state.searchHistory = emptyList()
                        state.feedback = emptyList(); state.offlinePack = null
                        persist()
                        android.widget.Toast.makeText(ctx,
                            "Local data deleted from this device",
                            android.widget.Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
        SectionHeading("Travel companion")
        WhiteCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(vertical = 6.dp)) {
                ProfileRow(Icons.Filled.AutoAwesome, "Japan Studio",
                    "Seasonal home · stamp rally · offline packs · transit", onStudio)
                ProfileRow(Icons.Filled.AccountBalanceWallet, "Travel Wallet",
                    "${state.wallet.size} reservations & notes, stored only on this device", onWallet)
                ProfileRow(Icons.Filled.HealthAndSafety, "Safety & emergency resources",
                    "Official links only — no generated alerts", onSafety)
                ProfileRow(Icons.Filled.AdminPanelSettings, "Content manager (admin-lite)",
                    "Add, publish or unpublish destinations on this device", onAdmin)
                ProfileRow(Icons.Filled.Translate, "Japanese phrases",
                    "Copyable essentials for travel", onPhrases)
                ProfileRow(Icons.Filled.HelpOutline, "Help & legal",
                    "Data sources, privacy, and honest launch blockers", onHelp)
                ProfileRow(Icons.Filled.PhotoCamera, "Photo credits",
                    "${Images.credits.size} Wikimedia Commons photos · CC0 / PD / CC BY / CC BY-SA", onCredits)
            }
        }
        SectionHeading("About")
        WhiteCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(20.dp)) {
                Text("KOMOREBI 1.8.1 · Discover Japan Beyond the Ordinary.",
                    fontWeight = FontWeight.Bold, color = K.Ink)
                Spacer(Modifier.height(6.dp))
                Text("Map data © OpenStreetMap contributors. Destination seed: " +
                    "${Seed.destinations.size} places across all 47 prefectures.",
                    color = K.Grey, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(16.dp))
                GreyPillButton("Replay onboarding") {
                    state.prefs = state.prefs.copy(onboarded = false); persist()
                }
            }
        }
    }
}

@Composable
fun ProfileRow(icon: ImageVector, title: String, sub: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().pressable(onClick).padding(horizontal = 18.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(46.dp).clip(CircleShape).background(K.PeachSoft), Alignment.Center) {
            Icon(icon, null, tint = K.Vermilion, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.width(13.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = K.Ink)
            Text(sub, color = K.Grey, style = MaterialTheme.typography.bodySmall)
        }
        Icon(Icons.Filled.ChevronRight, null, tint = K.Grey)
    }
}

/* ---------------- Safety ---------------- */

@Composable
fun SafetyScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    fun open(url: String) { runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) } }
    Column(Modifier.fillMaxSize().background(K.Bg).statusBarsPadding()
        .verticalScroll(rememberScrollState()).padding(20.dp)) {
        ScreenHeader("Safety in Japan", "Official resources only", onBack)
        Spacer(Modifier.height(18.dp))
        Box(Modifier.fillMaxWidth().shadow(3.dp, RoundedCornerShape(28.dp))
            .clip(RoundedCornerShape(28.dp)).background(K.PeachSoft)) {
            Column(Modifier.padding(20.dp)) {
                PillTag("In an emergency")
                Spacer(Modifier.height(12.dp))
                Text("Police: 110 · Fire / Ambulance: 119",
                    style = MaterialTheme.typography.titleLarge, color = K.Ink)
                Spacer(Modifier.height(6.dp))
                Text("Japan Visitor Hotline (24h, multilingual): 050-3816-2787",
                    color = K.Ink.copy(alpha = 0.78f), style = MaterialTheme.typography.bodyMedium)
            }
        }
        Spacer(Modifier.height(16.dp))
        WhiteCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(vertical = 6.dp)) {
                listOf(
                    "Safety Tips app (Japan Tourism Agency)" to "https://www.jnto.go.jp/safety-tips/eng/",
                    "Japan Meteorological Agency — warnings" to "https://www.jma.go.jp/jma/indexe.html",
                    "JNTO travel safety information" to "https://www.japan.travel/en/plan/emergency-information/",
                    "NHK World — disaster information" to "https://www3.nhk.or.jp/nhkworld/en/news/"
                ).forEach { (label, url) ->
                    ProfileRow(Icons.Filled.OpenInNew, label, url) { open(url) }
                }
            }
        }
        Text("KOMOREBI never generates emergency alerts. Live alert integration requires authorised data access — see README launch blockers.",
            style = MaterialTheme.typography.bodySmall, color = K.Grey,
            modifier = Modifier.padding(top = 16.dp))
    }
}

/* ---------------- Admin-lite ---------------- */

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminScreen(state: AppState, onBack: () -> Unit, persist: () -> Unit) {
    var name by remember { mutableStateOf("") }; var jp by remember { mutableStateOf("") }
    var pref by remember { mutableStateOf("") }; var region by remember { mutableStateOf("Kanto") }
    var cat by remember { mutableStateOf("Place") }; var desc by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().background(K.Bg).statusBarsPadding()
        .verticalScroll(rememberScrollState()).padding(20.dp)) {
        ScreenHeader("Content Manager",
            "Admin-lite: local only. Server CMS + RBAC is a launch phase.", onBack)
        Spacer(Modifier.height(18.dp))
        WhiteCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(20.dp)) {
                Text("Add destination", style = MaterialTheme.typography.headlineMedium, color = K.Ink)
                Spacer(Modifier.height(16.dp))
                PillInput(name, { name = it }, "Name (English)", Modifier.fillMaxWidth(), fill = K.GreySoft)
                Spacer(Modifier.height(11.dp))
                PillInput(jp, { jp = it }, "Japanese name", Modifier.fillMaxWidth(), fill = K.GreySoft)
                Spacer(Modifier.height(11.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                    PillInput(pref, { pref = it }, "Prefecture", Modifier.weight(1f), fill = K.GreySoft)
                    PillInput(cat, { cat = it }, "Category", Modifier.weight(1f), fill = K.GreySoft)
                }
                Spacer(Modifier.height(14.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Hokkaido","Tohoku","Kanto","Chubu","Kansai","Chugoku","Shikoku","Kyushu","Okinawa")
                        .forEach { r -> SelectPill(r, region == r) { region = r } }
                }
                Spacer(Modifier.height(14.dp))
                PillInput(desc, { desc = it }, "Description", Modifier.fillMaxWidth(),
                    singleLine = false, fill = K.GreySoft)
                Spacer(Modifier.height(16.dp))
                BlackPillButton("Publish destination", Modifier.fillMaxWidth(), arrow = false) {
                    if (name.isNotBlank()) {
                        state.custom = state.custom + Destination(
                            id = "custom-${System.currentTimeMillis()}", name = name.trim(),
                            jp = jp.trim(), pref = pref.ifBlank { "Japan" }, region = region,
                            cat = cat.ifBlank { "Place" }, lat = 35.68, lon = 139.69,
                            tags = listOf("hidden"), season = "All year",
                            desc = desc.ifBlank { "Added via KOMOREBI content manager." },
                            culture = "", published = true, custom = true)
                        name = ""; jp = ""; pref = ""; desc = ""; persist()
                    }
                }
            }
        }
        SectionHeading("Your destinations (${state.custom.size})")
        if (state.custom.isEmpty())
            Text("None yet. Seed destinations (${Seed.destinations.size}) are read-only in this build.",
                color = K.Grey)
        state.custom.forEach { d ->
            WhiteCard(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    DestImage(d, Modifier.size(54.dp).clip(RoundedCornerShape(16.dp)))
                    Spacer(Modifier.width(13.dp))
                    Column(Modifier.weight(1f)) {
                        Text(d.name, style = MaterialTheme.typography.titleMedium, color = K.Ink)
                        MetaRow(Icons.Filled.LocationOn,
                            "${d.jp} · ${d.pref} · ${if (d.published) "Published" else "Draft"}")
                    }
                    Switch(d.published, { v ->
                        state.custom = state.custom.map {
                            if (it.id == d.id) it.copy(published = v) else it }
                        persist()
                    }, colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White, checkedTrackColor = K.Orange,
                        uncheckedThumbColor = Color.White, uncheckedTrackColor = Color(0xFFD8D8D2),
                        uncheckedBorderColor = Color.Transparent, checkedBorderColor = Color.Transparent))
                    IconButton(onClick = {
                        state.custom = state.custom.filter { it.id != d.id }; persist() }) {
                        Icon(Icons.Filled.Delete, "Delete", tint = K.Grey) }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

/* ---------------- Travel Wallet ---------------- */

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WalletScreen(state: AppState, onBack: () -> Unit, persist: () -> Unit) {
    var kind by remember { mutableStateOf("Hotel") }
    var title by remember { mutableStateOf("") }; var ref by remember { mutableStateOf("") }
    var detail by remember { mutableStateOf("") }; var date by remember { mutableStateOf("") }
    LazyColumn(Modifier.fillMaxSize().background(K.Bg).statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 28.dp)) {
        item {
            ScreenHeader("Travel Wallet",
                "Reservations, hotels & notes — stored only on this device, never uploaded.", onBack)
            Spacer(Modifier.height(18.dp))
            WhiteCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Hotel", "Train", "Flight", "Experience", "Note").forEach { k ->
                            SelectPill(k, kind == k) { kind = k } }
                    }
                    Spacer(Modifier.height(14.dp))
                    PillInput(title, { title = it }, "Title (e.g. Hotel Granvia Kyoto)",
                        Modifier.fillMaxWidth(), fill = K.GreySoft)
                    Spacer(Modifier.height(11.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                        PillInput(ref, { ref = it }, "Booking reference",
                            Modifier.weight(1f), fill = K.GreySoft)
                        PillInput(date, { date = it }, "Date", Modifier.weight(1f), fill = K.GreySoft)
                    }
                    Spacer(Modifier.height(11.dp))
                    PillInput(detail, { detail = it }, "Details / address / notes",
                        Modifier.fillMaxWidth(), singleLine = false, fill = K.GreySoft)
                    Spacer(Modifier.height(16.dp))
                    BlackPillButton("Add to wallet", Modifier.fillMaxWidth(), arrow = false) {
                        if (title.isNotBlank()) {
                            state.wallet = state.wallet + WalletItem(
                                "wallet-${System.currentTimeMillis()}", kind, title.trim(),
                                ref.trim(), detail.trim(), date.trim())
                            title = ""; ref = ""; detail = ""; date = ""; persist()
                        }
                    }
                }
            }
            SectionHeading("Your wallet (${state.wallet.size})")
            if (state.wallet.isEmpty()) WhiteCard(Modifier.fillMaxWidth()) {
                Text("Nothing yet. Add a hotel, train or experience reservation above.",
                    color = K.Grey, fontWeight = FontWeight.Bold, modifier = Modifier.padding(20.dp))
            }
        }
        itemsIndexed(state.wallet) { i, w ->
            Reveal(i) {
                WhiteCard(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                    Row(Modifier.padding(18.dp), verticalAlignment = Alignment.Top) {
                        Box(Modifier.size(48.dp).clip(CircleShape).background(K.PeachSoft),
                            Alignment.Center) {
                            Icon(when (w.kind) {
                                "Hotel" -> Icons.Filled.Hotel; "Train" -> Icons.Filled.Train
                                "Flight" -> Icons.Filled.Flight
                                "Experience" -> Icons.Filled.ConfirmationNumber
                                else -> Icons.Filled.StickyNote2
                            }, w.kind, tint = K.Vermilion)
                        }
                        Spacer(Modifier.width(13.dp))
                        Column(Modifier.weight(1f)) {
                            PillTag(w.kind)
                            Spacer(Modifier.height(7.dp))
                            Text(w.title, style = MaterialTheme.typography.titleLarge, color = K.Ink)
                            val meta = listOf(w.date, if (w.ref.isNotBlank()) "Ref: ${w.ref}" else "")
                                .filter { it.isNotBlank() }.joinToString(" · ")
                            if (meta.isNotBlank()) MetaRow(Icons.Filled.Schedule, meta)
                            if (w.detail.isNotBlank()) Text(w.detail,
                                color = K.Ink.copy(alpha = 0.75f),
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(top = 6.dp))
                        }
                        CircleIconBtn("Delete wallet item", {
                            state.wallet = state.wallet.filter { it.id != w.id }; persist()
                        }, fill = K.GreySoft, size = 42.dp) {
                            Icon(Icons.Filled.Delete, "Delete", tint = K.Ink, modifier = Modifier.size(19.dp))
                        }
                    }
                }
            }
        }
    }
}

/* ---------------- Photography / Railways / Cultural Stories ---------------- */

@Composable
fun PhotographyScreen(state: AppState, onBack: () -> Unit, openDest: (String) -> Unit) {
    val places = Logic.photography(state.all)
    LazyColumn(Modifier.fillMaxSize().background(K.Bg).statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 28.dp)) {
        item {
            ScreenHeader("Photography Explorer",
                "${places.size} viewpoints from verified destinations. Golden hour: roughly an hour after sunrise and before sunset — check local times.",
                onBack)
            Spacer(Modifier.height(16.dp))
        }
        itemsIndexed(places) { i, d ->
            Reveal(i) {
                EditorialCard(state, d, openDest,
                    Modifier.fillMaxWidth().padding(vertical = 7.dp), height = 250.dp)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RailwayScreen(state: AppState, onBack: () -> Unit, openDest: (String) -> Unit) {
    LazyColumn(Modifier.fillMaxSize().background(K.Bg).statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 28.dp)) {
        item {
            ScreenHeader("Scenic Railways",
                "Real lines, editorial notes. Timetables and fares: always the official operator site.",
                onBack)
            Spacer(Modifier.height(16.dp))
        }
        itemsIndexed(Railways.journeys) { i, j ->
            Reveal(i) {
                WhiteCard(Modifier.fillMaxWidth().padding(vertical = 7.dp)) {
                    Column(Modifier.padding(20.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(46.dp).clip(CircleShape).background(K.PeachSoft),
                                Alignment.Center) {
                                Icon(Icons.Filled.Train, null, tint = K.Vermilion)
                            }
                            Spacer(Modifier.width(12.dp))
                            PillTag(j.route)
                        }
                        Spacer(Modifier.height(13.dp))
                        Text(j.name, style = MaterialTheme.typography.headlineMedium, color = K.Ink)
                        Text(j.jp, color = K.Grey, style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(8.dp))
                        Text(j.note, color = K.Ink.copy(alpha = 0.78f),
                            style = MaterialTheme.typography.bodyMedium)
                        val linked = j.destIds.mapNotNull { state.byId(it) }
                        if (linked.isNotEmpty()) {
                            Spacer(Modifier.height(14.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                linked.forEach { d -> PeachChip(d.name) { openDest(d.id) } }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CultureScreen(state: AppState, onBack: () -> Unit, openDest: (String) -> Unit) {
    val stories = state.all.filter { it.culture.isNotBlank() }
    LazyColumn(Modifier.fillMaxSize().background(K.Bg).statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 28.dp)) {
        item {
            ScreenHeader("Cultural Stories",
                "Context before you visit — etiquette, history and meaning, place by place.", onBack)
            Spacer(Modifier.height(16.dp))
        }
        itemsIndexed(stories) { i, d ->
            Reveal(i) {
                WhiteCard(Modifier.fillMaxWidth().padding(vertical = 7.dp),
                    onClick = { openDest(d.id) }) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.Top) {
                        DestImage(d, Modifier.size(84.dp).clip(RoundedCornerShape(20.dp)))
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            PillTag("${d.pref} · ${d.cat}")
                            Spacer(Modifier.height(8.dp))
                            Text(d.name, style = MaterialTheme.typography.titleLarge, color = K.Ink)
                            Spacer(Modifier.height(4.dp))
                            Text(d.culture,
                                style = MaterialTheme.typography.bodyMedium,
                                color = K.Ink.copy(alpha = 0.72f))
                        }
                    }
                }
            }
        }
    }
}

/* ---------------- Collections: Hidden Japan / Hiking ---------------- */

@Composable
fun CollectionScreen(state: AppState, title: String, sub: String,
                     places: List<Destination>, onBack: () -> Unit,
                     openDest: (String) -> Unit, hiking: Boolean = false) {
    LazyColumn(Modifier.fillMaxSize().background(K.Bg).statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 28.dp)) {
        item {
            ScreenHeader(title, "${places.size} places · $sub", onBack)
            Spacer(Modifier.height(16.dp))
        }
        if (places.isNotEmpty()) item {
            EditorialCard(state, places.first(), openDest, Modifier.fillMaxWidth(), height = 300.dp)
            Spacer(Modifier.height(14.dp))
        }
        itemsIndexed(places.drop(1)) { i, d ->
            Reveal(i) {
                DestRowCard(state, d, openDest, Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                    if (hiking && d.difficulty.isNotBlank()) PillTag(d.difficulty, K.PeachSoft)
                    else if (d.hidden) PillTag("Hidden", K.PeachSoft)
                }
            }
        }
    }
}

/* ---------------- 47 Prefectures browser ---------------- */

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PrefectureScreen(state: AppState, onBack: () -> Unit, openDest: (String) -> Unit) {
    var selected by remember { mutableStateOf<String?>(null) }
    val sel = selected
    LazyColumn(Modifier.fillMaxSize().background(K.Bg).statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 28.dp)) {
        item {
            ScreenHeader(if (sel == null) "47 Prefectures" else sel,
                if (sel == null) "${state.all.size} places · tap a prefecture"
                else "${Logic.byPrefecture(state.all, sel).size} places · tap again to clear",
                onBack = { if (sel != null) selected = null else onBack() })
            Spacer(Modifier.height(16.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Seed.prefectures.forEach { pref ->
                    val n = state.all.count { it.pref == pref }
                    SelectPill("$pref · $n", sel == pref) {
                        selected = if (sel == pref) null else pref
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
        }
        val places = if (sel == null) emptyList() else Logic.byPrefecture(state.all, sel)
        itemsIndexed(places) { i, d ->
            Reveal(i) {
                DestRowCard(state, d, openDest, Modifier.fillMaxWidth().padding(vertical = 6.dp))
            }
        }
        if (sel == null) item {
            SectionHeading("Every prefecture, one atlas",
                "Famous sights, hidden corners, hiking and onsen — Hokkaido to Okinawa.")
            val featuredPrefs = listOf("Kyoto", "Hokkaido", "Nagano", "Okinawa", "Kagoshima", "Ishikawa")
            featuredPrefs.mapNotNull { p -> state.all.firstOrNull { it.pref == p } }
                .forEach { d ->
                    DestRowCard(state, d, openDest, Modifier.fillMaxWidth().padding(vertical = 6.dp))
                }
        }
    }
}

/* ---------------- Photo credits ---------------- */

@Composable
fun CreditsScreen(state: AppState, onBack: () -> Unit, openDest: (String) -> Unit) {
    val ctx = LocalContext.current
    val credited = state.all.filter { Images.has(it.id) }.sortedBy { it.name }
    LazyColumn(Modifier.fillMaxSize().background(K.Bg).statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 28.dp)) {
        item {
            ScreenHeader("Photo credits",
                "${credited.size} photos from Wikimedia Commons · CC0 / public domain / CC BY / CC BY-SA",
                onBack)
            Spacer(Modifier.height(8.dp))
            Text("Every bundled photo was license-checked at build time. " +
                "Tap a credit to open its Commons page. Places without a verified photo use generated warm art.",
                color = K.Grey, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(16.dp))
        }
        items(credited) { d ->
            val c = Images.credits[d.id]!!
            WhiteCard(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    DestImage(d, Modifier.size(64.dp).clip(RoundedCornerShape(18.dp)))
                    Spacer(Modifier.width(13.dp))
                    Column(Modifier.weight(1f).pressable { openDest(d.id) }) {
                        Text(d.name, style = MaterialTheme.typography.titleMedium, color = K.Ink)
                        Text("${c.artist} · ${c.license}", color = K.Grey,
                            style = MaterialTheme.typography.bodySmall)
                    }
                    CircleIconBtn("Open Commons page", {
                        runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(c.page))) }
                    }, fill = K.GreySoft, size = 44.dp) {
                        Icon(Icons.Filled.OpenInNew, "Open", tint = K.Ink, modifier = Modifier.size(19.dp))
                    }
                }
            }
        }
    }
}
