package jp.komorebi.app

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Directions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.Point

@Composable
internal fun JapanAtlasMap(
    visiblePlaces: List<Place>,
    onPlaceSelected: (Place) -> Unit,
    onOpenPlace: (Place) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val latestPlaces by rememberUpdatedState(visiblePlaces)
    val latestOnSelect by rememberUpdatedState(onPlaceSelected)
    var mapReady by remember { mutableStateOf(false) }
    var activePlace by remember { mutableStateOf<Place?>(null) }
    val mapView = remember(context) {
        MapLibre.getInstance(context.applicationContext)
        MapView(context).apply { onCreate(null) }
    }

    LaunchedEffect(visiblePlaces) {
        if (activePlace != null && visiblePlaces.none { it.id == activePlace?.id }) activePlace = null
    }

    Box(modifier) {
        AndroidView(factory = { mapView }, modifier = Modifier.fillMaxSize())
        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xD9101820))))
                .padding(horizontal = 15.dp, vertical = 14.dp)
        ) {
            val active = activePlace
            if (active != null) {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(5.dp)).background(Color(0xFFFFFDF8))
                        .clickable { onOpenPlace(active) }.padding(11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AsyncImage(active.image, active.name, Modifier.size(62.dp).clip(RoundedCornerShape(3.dp)), contentScale = ContentScale.Crop)
                    Column(Modifier.weight(1f).padding(horizontal = 11.dp)) {
                        Text(active.region.uppercase(), color = Color(0xFFD94F30), fontSize = 8.sp, letterSpacing = 1.sp)
                        Text(active.name, color = Color(0xFF101820), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text(active.japanese, color = Color(0xFF66785F), fontSize = 11.sp)
                    }
                    Icon(Icons.Outlined.ChevronRight, null, tint = Color(0xFF858780))
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            val coordinates = active.latitude.toString() + "," + active.longitude.toString()
                            val uri = Uri.parse("google.navigation:q=" + coordinates)
                            val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                                setPackage("com.google.android.apps.maps")
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            try {
                                context.startActivity(intent)
                            } catch (_: Exception) {
                                val fallback = Intent(
                                    Intent.ACTION_VIEW,
                                    Uri.parse("https://www.google.com/maps/search/?api=1&query=" + coordinates)
                                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                context.startActivity(fallback)
                            }
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = .65f))
                    ) {
                        Icon(Icons.Outlined.Directions, null)
                        Spacer(Modifier.width(6.dp))
                        Text("Directions")
                    }
                    Button(
                        onClick = { onOpenPlace(active) },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD94F30)),
                        shape = RoundedCornerShape(3.dp)
                    ) { Text("Explore place") }
                }
            } else {
                Text(
                    visiblePlaces.size.toString() + if (mapReady) " CURATED PLACES" else " PLACES · LOADING ATLAS",
                    color = Color.White, fontSize = 9.sp, letterSpacing = 1.4.sp, fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(5.dp))
                Text(
                    if (visiblePlaces.isEmpty()) "No matching places. Change your search or filters."
                    else "Move around Japan. Select a marker to discover a place.",
                    color = Color.White.copy(alpha = .88f), fontSize = 12.sp
                )
            }
        }
        Row(
            Modifier.align(Alignment.TopEnd).padding(12.dp)
                .clip(RoundedCornerShape(3.dp)).background(Color(0xFFFFFDF8).copy(alpha = .96f))
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(7.dp).clip(CircleShape).background(Color(0xFF66785F)))
            Spacer(Modifier.width(7.dp))
            Text("OPENFREEMAP · OSM", color = Color(0xFF101820), fontSize = 8.sp, letterSpacing = .8.sp)
        }
    }

    LaunchedEffect(mapView) {
        mapView.getMapAsync { map ->
            map.setStyle("https://tiles.openfreemap.org/styles/liberty") { style ->
                map.cameraPosition = CameraPosition.Builder()
                    .target(LatLng(36.2048, 138.2529))
                    .zoom(4.3)
                    .build()
                addKomorebiMarkers(style, latestPlaces)
                mapReady = true
                map.addOnMapClickListener { coordinate ->
                    val point = map.projection.toScreenLocation(coordinate)
                    val feature = map.queryRenderedFeatures(point, "komorebi-destination-circles").firstOrNull()
                    val id = feature?.getStringProperty("place_id")
                    val match = latestPlaces.firstOrNull { it.id == id }
                    if (match != null) {
                        activePlace = match
                        latestOnSelect(match)
                    }
                    feature != null
                }
            }
        }
    }

    LaunchedEffect(visiblePlaces) {
        mapView.getMapAsync { map ->
            map.style?.let { style -> addKomorebiMarkers(style, visiblePlaces) }
        }
    }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) mapView.onStart()
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) mapView.onResume()
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onPause()
            mapView.onStop()
            mapView.onDestroy()
        }
    }
}

private fun addKomorebiMarkers(style: Style, places: List<Place>) {
    val features = places.map { place ->
        Feature.fromGeometry(Point.fromLngLat(place.longitude, place.latitude)).apply {
            addStringProperty("place_id", place.id)
        }
    }.toTypedArray()
    val collection = FeatureCollection.fromFeatures(features)
    val source = style.getSourceAs<GeoJsonSource>("komorebi-destinations")
    if (source == null) {
        style.addSource(GeoJsonSource("komorebi-destinations", collection))
        style.addLayer(
            CircleLayer("komorebi-destination-circles", "komorebi-destinations").withProperties(
                PropertyFactory.circleRadius(7f),
                PropertyFactory.circleColor("#D94F30"),
                PropertyFactory.circleStrokeColor("#FFFFFF"),
                PropertyFactory.circleStrokeWidth(2f)
            )
        )
    } else {
        source.setGeoJson(collection)
    }
}
