package com.komorebi.japan.ui

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.TextureView
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.komorebi.japan.data.L
import com.komorebi.japan.data.Logic
import com.komorebi.japan.data.Net
import com.komorebi.japan.model.Destination
import kotlinx.coroutines.launch
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

fun isOnline(ctx: Context): Boolean {
    val cm = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    val net = cm.activeNetwork ?: return false
    val caps = cm.getNetworkCapabilities(net) ?: return false
    return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
}

@Composable
fun OfflineBanner() {
    val ctx = LocalContext.current
    if (!isOnline(ctx)) Row(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(50)).background(K.Ink).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Filled.CloudOff, null, tint = Color.White, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(9.dp))
        Text("Offline — showing saved & downloaded content. Live weather/maps need network.",
            color = Color.White, fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.bodySmall)
    }
}

/* ---------------- Weather (Open-Meteo, no key) ---------------- */

@Composable
fun WeatherCard(d: Destination) {
    var weather by remember(d.id) { mutableStateOf<Net.Weather?>(null) }
    var failed by remember(d.id) { mutableStateOf(false) }
    var loading by remember(d.id) { mutableStateOf(true) }
    LaunchedEffect(d.id) {
        weather = Net.weather(d.lat, d.lon); failed = weather == null; loading = false
    }
    WhiteCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(46.dp).clip(CircleShape).background(K.PeachSoft), Alignment.Center) {
                    Icon(Icons.Filled.WbSunny, null, tint = K.Vermilion, modifier = Modifier.size(23.dp))
                }
                Spacer(Modifier.width(13.dp))
                Column(Modifier.weight(1f)) {
                    Text("Weather now", style = MaterialTheme.typography.titleLarge, color = K.Ink)
                    Text(when {
                        loading -> "Fetching from Open-Meteo…"
                        failed -> "Unavailable offline — no weather is invented here."
                        else -> "${Net.weatherLabel(weather!!.code)} · ${"%.0f".format(weather!!.tempC)}°C · " +
                            "wind ${"%.0f".format(weather!!.windKmh)} km/h"
                    }, color = K.Grey, style = MaterialTheme.typography.bodyMedium)
                }
            }
            if (weather != null) Text(
                "Source: Open-Meteo · observed ${weather!!.observedAt.replace("T", " ")} JST · " +
                    "fetched ${SimpleDateFormat("HH:mm", Locale.JAPAN).format(Date(weather!!.fetchedAt))}",
                style = MaterialTheme.typography.bodySmall, color = K.Grey,
                modifier = Modifier.padding(top = 10.dp))
        }
    }
}

/* ---------------- Taxi card + transport guidance ---------------- */

@Composable
fun TaxiCard(d: Destination) {
    val ctx = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val cardText = "タクシー運転手様\n${d.jp} までお願いします。\n" +
        "${d.pref} · ${d.name}\n緯度経度: ${"%.5f".format(d.lat)}, ${"%.5f".format(d.lon)}"
    WhiteCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp)) {
            Text("Getting there", style = MaterialTheme.typography.titleLarge, color = K.Ink)
            Spacer(Modifier.height(10.dp))
            if (d.station.isNotBlank()) MetaRow(Icons.Filled.Train, d.station)
            Spacer(Modifier.height(7.dp))
            MetaRow(Icons.Filled.DirectionsBus,
                "Local buses serve most stations — check the operator's official timetable; exact times are never invented here.")
            Spacer(Modifier.height(14.dp))
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(K.PeachSoft)
                .padding(16.dp)) {
                Column {
                    PillTag("Taxi card · show the driver")
                    Spacer(Modifier.height(10.dp))
                    Text(cardText, color = K.Ink, style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BlackPillButton("Copy Japanese", Modifier.weight(1f), arrow = false) {
                    clipboard.setText(AnnotatedString(cardText))
                    Toast.makeText(ctx, "Taxi card copied", Toast.LENGTH_SHORT).show()
                }
                GreyPillButton("Timetables") {
                    runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW,
                        Uri.parse("https://www.japan.travel/en/plan/getting-around/"))) }
                }
            }
        }
    }
}

/* ---------------- Reminders (local notifications, no FCM) ---------------- */

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val title = intent.getStringExtra("title") ?: "KOMOREBI trip reminder"
        val body = intent.getStringExtra("body") ?: "Your Japan journey awaits."
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(
            NotificationChannel("trips", "Trip reminders", NotificationManager.IMPORTANCE_DEFAULT))
        val open = PendingIntent.getActivity(ctx, 7,
            Intent(ctx, Class.forName("com.komorebi.japan.MainActivity")),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val n = NotificationCompat.Builder(ctx, "trips")
            .setSmallIcon(android.R.drawable.ic_dialog_map)
            .setContentTitle(title).setContentText(body)
            .setContentIntent(open).setAutoCancel(true).build()
        runCatching { nm.notify((System.currentTimeMillis() % 100000).toInt(), n) }
    }
}

fun scheduleReminder(ctx: Context, title: String, body: String, delayMinutes: Long): Boolean {
    val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val pi = PendingIntent.getBroadcast(ctx, (System.currentTimeMillis() % 100000).toInt(),
        Intent(ctx, ReminderReceiver::class.java).putExtra("title", title).putExtra("body", body),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    return runCatching {
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,
            System.currentTimeMillis() + delayMinutes * 60_000, pi); true
    }.getOrDefault(false)
}

/* ---------------- AR Explorer (sensor-based, honest label) ---------------- */

@Composable
fun ArScreen(state: AppState, onBack: () -> Unit, openDest: (String) -> Unit) {
    val ctx = LocalContext.current
    var granted by remember { mutableStateOf(
        ContextCompat.checkSelfPermission(ctx, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED) }
    var locGranted by remember { mutableStateOf(
        ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED) }
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()) { res ->
        granted = res[Manifest.permission.CAMERA] == true
        locGranted = res[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            res[Manifest.permission.ACCESS_COARSE_LOCATION] == true
    }
    var heading by remember { mutableStateOf(0f) }
    var myLat by remember { mutableStateOf(35.0116) } // manual fallback: Kyoto
    var myLon by remember { mutableStateOf(135.7681) }
    var manualName by remember { mutableStateOf("Kyoto (manual)") }
    var gpsFix by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val sm = ctx.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val sensor = sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val listener = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) {
                val r = FloatArray(9); val o = FloatArray(3)
                SensorManager.getRotationMatrixFromVector(r, e.values)
                SensorManager.getOrientation(r, o)
                heading = ((Math.toDegrees(o[0].toDouble()) + 360) % 360).toFloat()
            }
            override fun onAccuracyChanged(s: Sensor?, a: Int) {}
        }
        if (sensor != null) sm.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        onDispose { sm.unregisterListener(listener) }
    }
    LaunchedEffect(locGranted) {
        if (!locGranted) return@LaunchedEffect
        runCatching {
            val lm = ctx.getSystemService(Context.LOCATION_SERVICE) as LocationManager
            val last = lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                ?: lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
            if (last != null) { myLat = last.latitude; myLon = last.longitude; gpsFix = true }
            lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 4000L, 10f,
                object : LocationListener {
                    override fun onLocationChanged(l: Location) {
                        myLat = l.latitude; myLon = l.longitude; gpsFix = true
                    }
                    @Deprecated("deprecated") override fun onStatusChanged(p: String?, s: Int, e: Bundle?) {}
                    override fun onProviderEnabled(p: String) {}
                    override fun onProviderDisabled(p: String) {}
                })
        }
    }
    val nearby = state.all.map { d ->
        Triple(d, Logic.haversineKm(myLat, myLon, d.lat, d.lon),
            Logic.bearingDeg(myLat, myLon, d.lat, d.lon))
    }.sortedBy { it.second }.take(24)

    Box(Modifier.fillMaxSize().background(K.Ink)) {
        if (granted) {
            AndroidView(factory = { c ->
                TextureView(c).also { tv ->
                    tv.surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                        override fun onSurfaceTextureAvailable(st: android.graphics.SurfaceTexture, w: Int, h: Int) {
                            runCatching {
                                val cm = c.getSystemService(Context.CAMERA_SERVICE)
                                    as android.hardware.camera2.CameraManager
                                val camId = cm.cameraIdList.firstOrNull { id ->
                                    cm.getCameraCharacteristics(id).get(
                                        android.hardware.camera2.CameraCharacteristics.LENS_FACING) ==
                                        android.hardware.camera2.CameraCharacteristics.LENS_FACING_BACK
                                } ?: cm.cameraIdList.first()
                                if (ContextCompat.checkSelfPermission(c, Manifest.permission.CAMERA) ==
                                    PackageManager.PERMISSION_GRANTED) {
                                    cm.openCamera(camId, object :
                                        android.hardware.camera2.CameraDevice.StateCallback() {
                                        override fun onOpened(device: android.hardware.camera2.CameraDevice) {
                                            val surface = android.view.Surface(st)
                                            device.createCaptureSession(listOf(surface), object :
                                                android.hardware.camera2.CameraCaptureSession.StateCallback() {
                                                override fun onConfigured(s: android.hardware.camera2.CameraCaptureSession) {
                                                    val req = device.createCaptureRequest(
                                                        android.hardware.camera2.CameraDevice.TEMPLATE_PREVIEW)
                                                    req.addTarget(surface)
                                                    runCatching { s.setRepeatingRequest(req.build(), null, null) }
                                                }
                                                override fun onConfigureFailed(s: android.hardware.camera2.CameraCaptureSession) {}
                                            }, null)
                                        }
                                        override fun onDisconnected(device: android.hardware.camera2.CameraDevice) { device.close() }
                                        override fun onError(device: android.hardware.camera2.CameraDevice, e: Int) { device.close() }
                                    }, null)
                                }
                            }
                        }
                        override fun onSurfaceTextureSizeChanged(st: android.graphics.SurfaceTexture, w: Int, h: Int) {}
                        override fun onSurfaceTextureDestroyed(st: android.graphics.SurfaceTexture) = true
                        override fun onSurfaceTextureUpdated(st: android.graphics.SurfaceTexture) {}
                    }
                }
            }, modifier = Modifier.fillMaxSize())
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.18f)))
        }
        // Bearing markers across a ~70° field of view.
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val w = maxWidth; val h = maxHeight
            nearby.forEach { (d, km, bearing) ->
                var rel = (bearing - heading + 540) % 360 - 180
                if (abs(rel) < 38) {
                    val xFrac = 0.5 + rel / 76.0
                    val yFrac = 0.62 - (1.0 / (1.0 + km / 18.0)) * 0.34
                    Column(Modifier.offset(x = w * xFrac.toFloat() - 52.dp, y = h * yFrac.toFloat())
                        .width(104.dp).pressable { openDest(d.id) },
                        horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.size(44.dp).clip(CircleShape).background(Color.White)
                            .shadow(6.dp, CircleShape), Alignment.Center) {
                            Icon(Icons.Filled.Place, d.name, tint = K.Orange,
                                modifier = Modifier.size(24.dp))
                        }
                        Spacer(Modifier.height(5.dp))
                        Box(Modifier.clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.94f))
                            .padding(horizontal = 10.dp, vertical = 5.dp)) {
                            Text("${d.name} · ${if (km < 10) "%.1f".format(km) else "%.0f".format(km)} km",
                                style = MaterialTheme.typography.labelMedium, color = K.Ink)
                        }
                    }
                }
            }
        }
        Column(Modifier.fillMaxSize().statusBarsPadding().padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircleIconBtn("Back", onBack) { Icon(Icons.Filled.ArrowBack, "Back", tint = K.Ink) }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("AR Explorer", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                    Text("Sensor AR · compass ${heading.toInt()}° · " +
                        if (gpsFix) "GPS position" else manualName,
                        color = Color.White.copy(alpha = 0.9f),
                        style = MaterialTheme.typography.bodySmall)
                }
                PillTag("Not ARCore", Color.White.copy(alpha = 0.9f), K.Ink)
            }
            Spacer(Modifier.weight(1f))
            if (!granted || !locGranted) {
                WhiteCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(20.dp)) {
                        Text("See Japan around you", style = MaterialTheme.typography.titleLarge, color = K.Ink)
                        Spacer(Modifier.height(8.dp))
                        Text("Camera shows the real world behind destination markers; " +
                            "location + compass place them by bearing and distance. " +
                            "Nothing leaves this device. Deny and you can still explore " +
                            "from a manual position below.",
                            color = K.Grey, style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(14.dp))
                        BlackPillButton("Allow camera & location", Modifier.fillMaxWidth(), arrow = false) {
                            launcher.launch(arrayOf(Manifest.permission.CAMERA,
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION))
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Tokyo" to (35.6762 to 139.6503),
                                "Kyoto" to (35.0116 to 135.7681),
                                "Osaka" to (34.6937 to 135.5023),
                                "Sapporo" to (43.0618 to 141.3545)).forEach { (name, ll) ->
                                PeachChip(name) {
                                    myLat = ll.first; myLon = ll.second
                                    manualName = "$name (manual)"; gpsFix = false
                                }
                            }
                        }
                    }
                }
            } else {
                WhiteCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Nearest places", style = MaterialTheme.typography.titleMedium, color = K.Ink)
                        Spacer(Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                            items(nearby.take(10)) { (d, km, _) ->
                                PeachChip("${d.name} · ${"%.0f".format(km)} km") { openDest(d.id) }
                            }
                        }
                    }
                }
            }
        }
    }
}

/* ---------------- Route planner: OSRM road route + train/bus guidance ---------------- */

@Composable
fun RouteScreen(state: AppState, onBack: () -> Unit, openDest: (String) -> Unit) {
    var fromId by remember { mutableStateOf(state.all.firstOrNull { it.id == "sensoji" }?.id ?: state.all.first().id) }
    var toId by remember { mutableStateOf(state.all.firstOrNull { it.id == "fushimi-inari" }?.id ?: state.all.last().id) }
    var pickingFrom by remember { mutableStateOf(true) }
    var query by remember { mutableStateOf("") }
    var road by remember { mutableStateOf<Net.RoadRoute?>(null) }
    var roadState by remember { mutableStateOf("idle") }
    val from = state.byId(fromId)!!; val to = state.byId(toId)!!
    val straightKm = Logic.haversineKm(from.lat, from.lon, to.lat, to.lon)
    val (trainH, trainLabel) = Logic.travelEstimate(straightKm)
    LaunchedEffect(fromId, toId) {
        roadState = "loading"; road = Net.roadRoute(from.lat, from.lon, to.lat, to.lon)
        roadState = if (road != null) "ok" else "fallback"
    }
    LazyColumn(Modifier.fillMaxSize().background(K.Bg).statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 28.dp)) {
        item {
            ScreenHeader("Route planner", "Road route via OSRM · rail times are estimates", onBack)
            Spacer(Modifier.height(16.dp))
            WhiteCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        SelectPill("From: ${from.name}", pickingFrom) { pickingFrom = true }
                        SelectPill("To: ${to.name}", !pickingFrom) { pickingFrom = false }
                    }
                    Spacer(Modifier.height(12.dp))
                    PillInput(query, { query = it }, "Search place to set ${if (pickingFrom) "start" else "destination"}…",
                        Modifier.fillMaxWidth(), fill = K.GreySoft, leadingIcon = Icons.Filled.Search)
                    if (query.isNotBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Logic.search(state.all, query).take(6).forEach { d ->
                            Row(Modifier.fillMaxWidth().pressable {
                                if (pickingFrom) fromId = d.id else toId = d.id; query = ""
                            }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                DestImage(d, Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)))
                                Spacer(Modifier.width(11.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(d.name, fontWeight = FontWeight.Bold, color = K.Ink)
                                    MetaRow(Icons.Filled.LocationOn, "${d.pref} · ${d.jp}")
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            // Route map
            Box(Modifier.fillMaxWidth().height(330.dp).shadow(8.dp, RoundedCornerShape(28.dp))
                .clip(RoundedCornerShape(28.dp))) {
                AndroidView(factory = { c ->
                    Configuration.getInstance().load(c, c.getSharedPreferences("osmdroid", 0))
                    Configuration.getInstance().userAgentValue = "KOMOREBI/1.3 (Android)"
                    MapView(c).apply {
                        setTileSource(TileSourceFactory.MAPNIK)
                        val sat = android.graphics.ColorMatrix().apply { setSaturation(0.12f) }
                        overlayManager.tilesOverlay.setColorFilter(
                            android.graphics.ColorMatrixColorFilter(sat))
                        setMultiTouchControls(true); setBuiltInZoomControls(false)
                    }
                }, update = { map ->
                    map.overlays.clear()
                    val pts = road?.points?.map { GeoPoint(it.first, it.second) }
                        ?: listOf(GeoPoint(from.lat, from.lon), GeoPoint(to.lat, to.lon))
                    val line = Polyline(map)
                    line.setPoints(pts)
                    line.outlinePaint.color = android.graphics.Color.rgb(255, 90, 31)
                    line.outlinePaint.strokeWidth = 11f
                    map.overlays.add(line)
                    listOf(from, to).forEach { d ->
                        val m = Marker(map)
                        m.position = GeoPoint(d.lat, d.lon); m.title = d.name
                        m.icon = haloMarker(map.context, selected = d.id == to.id)
                        m.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                        m.setOnMarkerClickListener { _, _ -> openDest(d.id); true }
                        map.overlays.add(m)
                    }
                    val mid = GeoPoint((from.lat + to.lat) / 2, (from.lon + to.lon) / 2)
                    map.controller.setCenter(mid)
                    map.controller.setZoom(when {
                        straightKm < 20 -> 11.0; straightKm < 80 -> 9.0
                        straightKm < 250 -> 7.5; else -> 6.0 })
                    map.invalidate()
                }, modifier = Modifier.fillMaxSize())
                Box(Modifier.align(Alignment.BottomEnd).padding(10.dp)
                    .clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.88f))
                    .padding(horizontal = 9.dp, vertical = 3.dp)) {
                    Text("© OpenStreetMap contributors · OSRM",
                        style = MaterialTheme.typography.bodySmall, color = K.Grey)
                }
            }
            Spacer(Modifier.height(14.dp))
            WhiteCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp)) {
                    Text("${from.name} → ${to.name}",
                        style = MaterialTheme.typography.titleLarge, color = K.Ink)
                    Spacer(Modifier.height(12.dp))
                    MetaRow(Icons.Filled.DirectionsCar, when (roadState) {
                        "loading" -> "Fetching road route from OSRM…"
                        "ok" -> "Road: ${"%.0f".format(road!!.km)} km · about " +
                            "${"%.1f".format(road!!.minutes / 60)} h driving (OSRM estimate)"
                        else -> "Road route unavailable offline — straight line " +
                            "${"%.0f".format(straightKm)} km shown as estimate"
                    })
                    Spacer(Modifier.height(8.dp))
                    MetaRow(Icons.Filled.Train,
                        "Rail: about ${"%.1f".format(trainH)} h · $trainLabel — not a timetable")
                    if (from.station.isNotBlank()) {
                        Spacer(Modifier.height(8.dp)); MetaRow(Icons.Filled.Place, "Start: ${from.station}")
                    }
                    if (to.station.isNotBlank()) {
                        Spacer(Modifier.height(8.dp)); MetaRow(Icons.Filled.Place, "Arrive: ${to.station}")
                    }
                    Spacer(Modifier.height(8.dp))
                    MetaRow(Icons.Filled.DirectionsBus,
                        "Highway buses often link these hubs — check official operator timetables for departures.")
                    Spacer(Modifier.height(16.dp))
                    val ctx = LocalContext.current
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        BlackPillButton("Official timetables", Modifier.weight(1f), arrow = false) {
                            runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW,
                                Uri.parse("https://www.japan.travel/en/plan/getting-around/"))) }
                        }
                        GreyPillButton("Open destination") { openDest(to.id) }
                    }
                }
            }
        }
    }
}

/* ---------------- 3D terrain-style atlas (stylized, honestly labeled) ---------------- */

@Composable
fun TerrainScreen(state: AppState, onBack: () -> Unit, openDest: (String) -> Unit) {
    var scale by remember { mutableStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var selected by remember { mutableStateOf<Destination?>(null) }
    var region by remember { mutableStateOf("All") }
    val places = if (region == "All") state.all else state.all.filter { it.region == region }
    Column(Modifier.fillMaxSize().background(K.Bg).statusBarsPadding()
        .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 20.dp)) {
        ScreenHeader("3D Terrain Atlas",
            "Stylized tilted terrain — marker height hints elevation, not surveyed 3D", onBack)
        Spacer(Modifier.height(12.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(listOf("All") + state.all.map { it.region }.distinct().sorted()) { r ->
                SelectPill(r, region == r) { region = r }
            }
        }
        Spacer(Modifier.height(12.dp))
        Box(Modifier.fillMaxWidth().weight(1f).shadow(8.dp, RoundedCornerShape(28.dp))
            .clip(RoundedCornerShape(28.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFFF7E8D8), Color(0xFFE9E4DA), Color(0xFFDCE5DC))))) {
            Canvas(Modifier.fillMaxSize()
                .pointerInput(places) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        scale = (scale * zoom).coerceIn(0.7f, 5f); offset += pan
                    }
                }
                .pointerInput(places, scale, offset) {
                    detectTapGestures { tap ->
                        val proj = places.map { d -> d to project(d, size.width.toFloat(),
                            size.height.toFloat(), scale, offset) }
                        selected = proj.minByOrNull { (_, p) ->
                            val dx = p.x - tap.x; val dy = p.y - tap.y; dx * dx + dy * dy
                        }?.takeIf { (_, p) ->
                            val dx = p.x - tap.x; val dy = p.y - tap.y
                            dx * dx + dy * dy < 90f * 90f
                        }?.first
                    }
                }) {
                // Tilted ground grid
                val horizon = size.height * 0.16f
                for (i in 0..12) {
                    val y = horizon + (size.height - horizon) * (i / 12f) * (i / 12f)
                    drawLine(Color.White.copy(alpha = 0.35f), Offset(0f, y),
                        Offset(size.width, y), strokeWidth = 1.5f)
                }
                val sorted = places.sortedBy { it.lat } // far (north) first
                sorted.forEach { d ->
                    val p = project(d, size.width, size.height, scale, offset)
                    if (p.x < -60 || p.x > size.width + 60 || p.y < -80 || p.y > size.height + 60)
                        return@forEach
                    val elev = d.elevation.filter { it.isDigit() }.toIntOrNull() ?: 0
                    val hgt = (14f + (elev / 3800f) * 90f +
                        if (d.cat == "Hiking") 26f else 0f) * scale.coerceAtMost(2f)
                    val isSel = selected?.id == d.id
                    // shadow + extruded stem + peak
                    drawOval(Color.Black.copy(alpha = 0.14f),
                        topLeft = Offset(p.x - 16f, p.y - 5f),
                        size = androidx.compose.ui.geometry.Size(32f, 10f))
                    val peak = Path().apply {
                        moveTo(p.x - 17f, p.y); lineTo(p.x, p.y - hgt); lineTo(p.x + 17f, p.y); close()
                    }
                    drawPath(peak, if (isSel) K.Ink else Color(0xFF9DB29A))
                    val face = Path().apply {
                        moveTo(p.x, p.y - hgt); lineTo(p.x + 17f, p.y); lineTo(p.x, p.y); close()
                    }
                    drawPath(face, if (isSel) K.Orange else Color(0xFF7E9779))
                    drawCircle(Color.White, 7f, Offset(p.x, p.y - hgt))
                    drawCircle(K.Orange, 5f, Offset(p.x, p.y - hgt))
                }
            }
            Box(Modifier.align(Alignment.TopEnd).padding(12.dp)
                .clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.92f))
                .padding(horizontal = 12.dp, vertical = 6.dp)) {
                Text("Pinch to zoom · drag · tap a peak",
                    style = MaterialTheme.typography.bodySmall, color = K.Grey,
                    fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(12.dp))
        val sel = selected
        if (sel != null) DestRowCard(state, sel, openDest, Modifier.fillMaxWidth(), selected = true) {
            if (sel.elevation.isNotBlank()) PillTag(sel.elevation, K.PeachSoft)
        } else WhiteCard(Modifier.fillMaxWidth()) {
            Text("${places.size} places · taller peaks = higher / hiking destinations. " +
                "For exact geography use the pale 2D Living Atlas.",
                color = K.Grey, style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(18.dp))
        }
    }
}

private fun project(d: Destination, w: Float, h: Float, scale: Float, offset: Offset): Offset {
    // Japan bounds approx lon 129-146, lat 31-45.5; tilt compresses latitude.
    val x = ((d.lon - 129.0) / 17.0).toFloat()
    val y = ((45.5 - d.lat) / 14.5).toFloat()
    val cx = w / 2f; val cy = h / 2f
    val px = (x * w * 1.15f - w * 0.07f - cx) * scale + cx + offset.x
    val py = ((0.16f + y * 0.80f) * h - cy) * scale + cy + offset.y
    return Offset(px, py)
}

/* ---------------- In-trip companion: Today ---------------- */

@Composable
fun TodayScreen(state: AppState, onBack: () -> Unit, openDest: (String) -> Unit,
                onPhrases: () -> Unit = {}, onSafety: () -> Unit = {}) {
    val trip = state.trips.firstOrNull()
    val stops = trip?.days?.firstOrNull()?.stops?.mapNotNull { state.byId(it.destId) } ?: emptyList()
    LazyColumn(Modifier.fillMaxSize().background(K.Bg).statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 28.dp)) {
        item {
            ScreenHeader("Today in Japan", trip?.name ?: "Create a trip to light up your day", onBack)
            Spacer(Modifier.height(6.dp)); OfflineBanner(); Spacer(Modifier.height(8.dp))
        }
        if (stops.isEmpty()) item {
            WhiteCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp)) {
                    Text("No stops planned yet", style = MaterialTheme.typography.titleLarge, color = K.Ink)
                    Spacer(Modifier.height(8.dp))
                    Text("Add destinations to a trip and this becomes your day companion: " +
                        "next stop, weather, phrases, currency and emergency shortcuts.",
                        color = K.Grey, style = MaterialTheme.typography.bodyMedium)
                }
            }
            Spacer(Modifier.height(14.dp))
        } else {
            item {
                Text("Next stop", style = MaterialTheme.typography.headlineMedium, color = K.Ink)
                Spacer(Modifier.height(10.dp))
                EditorialCard(state, stops.first(), openDest, Modifier.fillMaxWidth(), height = 260.dp)
                Spacer(Modifier.height(14.dp))
                WeatherCard(stops.first())
                Spacer(Modifier.height(14.dp))
                TaxiCard(stops.first())
                Spacer(Modifier.height(18.dp))
                Text("Today's sequence", style = MaterialTheme.typography.headlineMedium, color = K.Ink)
                Spacer(Modifier.height(10.dp))
            }
            itemsIndexed(stops) { i, d ->
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(30.dp).clip(CircleShape).background(K.Ink), Alignment.Center) {
                        Text("${i + 1}", color = Color.White, fontWeight = FontWeight.ExtraBold,
                            style = MaterialTheme.typography.labelMedium)
                    }
                    Spacer(Modifier.width(10.dp))
                    DestRowCard(state, d, openDest, Modifier.weight(1f)) {
                        if (d.duration.isNotBlank()) PillTag(d.duration, K.PeachSoft)
                    }
                }
            }
            item { Spacer(Modifier.height(8.dp)) }
        }
        item {
            CurrencyCard()
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BlackPillButton("Japanese phrases", Modifier.weight(1f), arrow = false) { onPhrases() }
                GreyPillButton("Safety") { onSafety() }
            }
            Spacer(Modifier.height(14.dp))
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(K.PeachSoft)
                .padding(20.dp)) {
                Column {
                    PillTag("Emergency")
                    Spacer(Modifier.height(10.dp))
                    Text("Police 110 · Fire / Ambulance 119",
                        style = MaterialTheme.typography.titleLarge, color = K.Ink)
                    Text("Japan Visitor Hotline (24h): 050-3816-2787",
                        color = K.Ink.copy(alpha = 0.78f), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@Composable
fun CurrencyCard() {
    var amount by remember { mutableStateOf("100") }
    var code by remember { mutableStateOf("USD") }
    var rate by remember { mutableStateOf<Double?>(null) }
    var rateDate by remember { mutableStateOf("") }
    var manual by remember { mutableStateOf("") }
    LaunchedEffect(code) {
        val r = Net.jpyPer(code); rate = r?.first; rateDate = r?.second ?: ""
    }
    val effective = manual.toDoubleOrNull() ?: rate
    WhiteCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp)) {
            Text("Currency converter", style = MaterialTheme.typography.titleLarge, color = K.Ink)
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("USD", "EUR", "GBP", "INR", "AUD").forEach { c ->
                    SelectPill(c, code == c) { code = c; manual = "" }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically) {
                PillInput(amount, { amount = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    "Amount in $code", Modifier.weight(1f), fill = K.GreySoft)
                Text("→", fontWeight = FontWeight.ExtraBold, color = K.Ink)
                Text(if (effective != null)
                    "¥${"%,.0f".format((amount.toDoubleOrNull() ?: 0.0) * effective)}"
                    else "rate unavailable",
                    style = MaterialTheme.typography.titleLarge, color = K.Ink)
            }
            Spacer(Modifier.height(10.dp))
            Text(when {
                manual.toDoubleOrNull() != null -> "Using your manual rate: ¥$manual per $code"
                rate != null -> "ECB reference via Frankfurter · $rateDate · ¥${"%.2f".format(rate)} per $code (indicative, not a bank rate)"
                else -> "Live rate unavailable offline — enter a manual rate below."
            }, color = K.Grey, style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(10.dp))
            PillInput(manual, { manual = it.filter { ch -> ch.isDigit() || ch == '.' } },
                "Manual rate: JPY per 1 $code (optional)", Modifier.fillMaxWidth(), fill = K.GreySoft)
        }
    }
}

/* ---------------- Phrases + Help/Legal ---------------- */

@Composable
fun PhrasesScreen(onBack: () -> Unit) {
    val clipboard = LocalClipboardManager.current
    val ctx = LocalContext.current
    val phrases = listOf(
        "Hello" to "こんにちは (Konnichiwa)", "Thank you" to "ありがとうございます (Arigatō gozaimasu)",
        "Excuse me / sorry" to "すみません (Sumimasen)", "Please" to "お願いします (Onegaishimasu)",
        "Where is the station?" to "駅はどこですか？ (Eki wa doko desu ka?)",
        "How much is this?" to "これはいくらですか？ (Kore wa ikura desu ka?)",
        "The bill, please" to "お会計お願いします (Okaikei onegaishimasu)",
        "No meat, please" to "肉は入れないでください (Niku wa irenaide kudasai)",
        "Help!" to "助けてください！ (Tasukete kudasai!)",
        "I need a doctor" to "医者が必要です (Isha ga hitsuyō desu)",
        "Is there an English menu?" to "英語のメニューはありますか？ (Eigo no menyū wa arimasu ka?)",
        "Photo OK?" to "写真を撮ってもいいですか？ (Shashin o totte mo ii desu ka?)"
    )
    LazyColumn(Modifier.fillMaxSize().background(K.Bg).statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 28.dp)) {
        item {
            ScreenHeader("Japanese phrases", "Tap to copy · speak slowly, smile often", onBack)
            Spacer(Modifier.height(16.dp))
        }
        items(phrases) { (en, jp) ->
            WhiteCard(Modifier.fillMaxWidth().padding(vertical = 6.dp), onClick = {
                clipboard.setText(AnnotatedString(jp.substringBefore(" (")))
                Toast.makeText(ctx, "Copied", Toast.LENGTH_SHORT).show()
            }) {
                Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(en, style = MaterialTheme.typography.titleMedium, color = K.Ink)
                        Text(jp, color = K.Grey, style = MaterialTheme.typography.bodyMedium)
                    }
                    Icon(Icons.Filled.ContentCopy, "Copy", tint = K.Grey, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

@Composable
fun HelpScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    Column(Modifier.fillMaxSize().background(K.Bg).statusBarsPadding()
        .verticalScroll(rememberScrollState()).padding(20.dp)) {
        ScreenHeader("Help & legal", "How KOMOREBI works, honestly", onBack)
        Spacer(Modifier.height(16.dp))
        WhiteCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(20.dp)) {
                Text("What KOMOREBI is", style = MaterialTheme.typography.titleLarge, color = K.Ink)
                Spacer(Modifier.height(8.dp))
                Text("A Japan discovery and trip-planning companion. Destination data is editorial " +
                    "and stored on your device; opening hours, prices and exact timetables are " +
                    "never invented — always verify on official sites before travelling.",
                    color = K.Ink.copy(alpha = 0.8f), style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(16.dp))
                Text("Data & privacy", style = MaterialTheme.typography.titleLarge, color = K.Ink)
                Spacer(Modifier.height(8.dp))
                Text("Trips, saved places, wallet and preferences stay on this device (Room). " +
                    "Map tiles: OpenStreetMap contributors. Weather: Open-Meteo. Road routes: OSRM. " +
                    "Currency: Frankfurter/ECB reference. Photos: Wikimedia Commons under " +
                    "CC0 / public domain / CC BY / CC BY-SA — see Profile → Photo credits. " +
                    "Camera and location in AR Explorer never leave the device.",
                    color = K.Ink.copy(alpha = 0.8f), style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(16.dp))
                Text("Not yet available", style = MaterialTheme.typography.titleLarge, color = K.Ink)
                Spacer(Modifier.height(8.dp))
                Text("Accounts, cloud sync, server admin, live transit departures, bookings and " +
                    "payments need backend services, licences and merchant setup — they are " +
                    "documented launch items, not hidden placeholders.",
                    color = K.Ink.copy(alpha = 0.8f), style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(18.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GreyPillButton("JNTO Japan") {
                        runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW,
                            Uri.parse("https://www.japan.travel/en/"))) }
                    }
                    GreyPillButton("Safety tips") {
                        runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW,
                            Uri.parse("https://www.jnto.go.jp/safety-tips/eng/"))) }
                    }
                }
            }
        }
    }
}

/* ---------------- Trip route map (day colors) + collaborative trip codes ---------------- */

val DayColors = listOf(0xFFFF5A1F, 0xFF161616, 0xFF7E9779, 0xFFE86A7A, 0xFF4A7FB5,
    0xFFF2A65A, 0xFF8E6FB8).map { Color(it) }

@Composable
fun TripRouteScreen(state: AppState, tripId: String, onBack: () -> Unit,
                    openDest: (String) -> Unit) {
    val trip = state.trips.firstOrNull { it.id == tripId }
    Column(Modifier.fillMaxSize().background(K.Bg).statusBarsPadding()
        .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 20.dp)) {
        ScreenHeader(trip?.name ?: "Trip route",
            "Day-coloured route · straight segments are estimates", onBack)
        Spacer(Modifier.height(14.dp))
        if (trip == null || trip.days.all { it.stops.isEmpty() }) {
            WhiteCard(Modifier.fillMaxWidth()) {
                Text("Add stops to this trip to draw its route map.",
                    color = K.Grey, modifier = Modifier.padding(20.dp))
            }
            return@Column
        }
        Box(Modifier.fillMaxWidth().weight(1f).shadow(8.dp, RoundedCornerShape(28.dp))
            .clip(RoundedCornerShape(28.dp))) {
            AndroidView(factory = { c ->
                Configuration.getInstance().load(c, c.getSharedPreferences("osmdroid", 0))
                Configuration.getInstance().userAgentValue = "KOMOREBI/1.3 (Android)"
                MapView(c).apply {
                    setTileSource(TileSourceFactory.MAPNIK)
                    val sat = android.graphics.ColorMatrix().apply { setSaturation(0.12f) }
                    overlayManager.tilesOverlay.setColorFilter(
                        android.graphics.ColorMatrixColorFilter(sat))
                    setMultiTouchControls(true); setBuiltInZoomControls(false)
                }
            }, update = { map ->
                map.overlays.clear()
                val allPts = mutableListOf<GeoPoint>()
                trip.days.forEachIndexed { di, day ->
                    val pts = day.stops.mapNotNull { state.byId(it.destId) }
                        .map { GeoPoint(it.lat, it.lon) }
                    allPts += pts
                    if (pts.size > 1) {
                        val line = Polyline(map)
                        line.setPoints(pts)
                        val col = DayColors[di % DayColors.size]
                        line.outlinePaint.color = android.graphics.Color.rgb(
                            (col.red * 255).toInt(), (col.green * 255).toInt(), (col.blue * 255).toInt())
                        line.outlinePaint.strokeWidth = 11f
                        map.overlays.add(line)
                    }
                    day.stops.mapNotNull { state.byId(it.destId) }.forEach { d ->
                        val m = Marker(map)
                        m.position = GeoPoint(d.lat, d.lon)
                        m.title = "Day ${di + 1} · ${d.name}"
                        m.icon = haloMarker(map.context)
                        m.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                        m.setOnMarkerClickListener { _, _ -> openDest(d.id); true }
                        map.overlays.add(m)
                    }
                }
                if (allPts.isNotEmpty()) {
                    map.controller.setCenter(GeoPoint(
                        allPts.map { it.latitude }.average(),
                        allPts.map { it.longitude }.average()))
                    map.controller.setZoom(7.0)
                }
                map.invalidate()
            }, modifier = Modifier.fillMaxSize())
        }
        Spacer(Modifier.height(12.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            itemsIndexed(trip.days) { di, day ->
                Box(Modifier.clip(RoundedCornerShape(50))
                    .background(DayColors[di % DayColors.size])
                    .padding(horizontal = 14.dp, vertical = 9.dp)) {
                    Text("${day.label} · ${day.stops.size} stops", color = Color.White,
                        fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        // Timing estimate + conflict warning per day
        trip.days.forEachIndexed { di, day ->
            val dests = day.stops.mapNotNull { state.byId(it.destId) }
            if (dests.isEmpty()) return@forEachIndexed
            val visitH = dests.sumOf { Logic.durationHours(it.duration) }
            var travelH = 0.0
            for (i in 0 until dests.size - 1) {
                val km = Logic.haversineKm(dests[i].lat, dests[i].lon,
                    dests[i + 1].lat, dests[i + 1].lon)
                travelH += Logic.travelEstimate(km).first
            }
            val total = visitH + travelH
            Row(verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(vertical = 3.dp)) {
                Box(Modifier.size(10.dp).clip(CircleShape)
                    .background(DayColors[di % DayColors.size]))
                Spacer(Modifier.width(9.dp))
                Text("${day.label}: ~${"%.1f".format(total)} h " +
                    "(${"%.1f".format(visitH)} h visiting + ${"%.1f".format(travelH)} h travel est.)" +
                    if (total > 11) "  ⚠ Very full day — consider splitting" else "",
                    color = if (total > 11) K.Vermilion else K.Grey,
                    fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

/** Collaborative trip code: Base64 JSON, share/import locally — no server. */
object TripCode {
    fun encode(trip: com.komorebi.japan.model.Trip): String {
        val o = org.json.JSONObject().apply {
            put("v", 1); put("name", trip.name); put("notes", trip.notes)
            put("days", org.json.JSONArray().apply {
                trip.days.forEach { day -> put(org.json.JSONObject().apply {
                    put("label", day.label)
                    put("stops", org.json.JSONArray(day.stops.map { it.destId }))
                }) }
            })
        }
        return "KOMOREBI1:" + android.util.Base64.encodeToString(
            o.toString().toByteArray(Charsets.UTF_8), android.util.Base64.NO_WRAP)
    }
    fun decode(code: String): com.komorebi.japan.model.Trip? = runCatching {
        val raw = code.trim().removePrefix("KOMOREBI1:")
        val o = org.json.JSONObject(String(
            android.util.Base64.decode(raw, android.util.Base64.NO_WRAP), Charsets.UTF_8))
        val daysA = o.getJSONArray("days")
        com.komorebi.japan.model.Trip(
            id = "trip-${System.currentTimeMillis()}",
            name = o.optString("name", "Shared trip") + " (shared)",
            days = List(daysA.length()) { i ->
                val d = daysA.getJSONObject(i)
                val stops = d.getJSONArray("stops")
                com.komorebi.japan.model.TripDay(d.optString("label", "Day ${i + 1}"),
                    List(stops.length()) { j ->
                        com.komorebi.japan.model.TripStop(stops.getString(j)) })
            },
            notes = o.optString("notes"))
    }.getOrNull()
}
