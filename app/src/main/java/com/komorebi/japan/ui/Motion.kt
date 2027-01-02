package com.komorebi.japan.ui

import android.provider.Settings
import androidx.compose.animation.core.*
import androidx.compose.animation.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material3.ripple
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.NorthEast
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay
import java.time.LocalDate

/** Motion tokens + reference components (docs/REFERENCE_SPEC.md). */
object MotionTokens {
    const val Fast = 140; const val Base = 220; const val Slow = 300; const val Cinematic = 420
    val EaseOut = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
    val EaseInOut = CubicBezierEasing(0.65f, 0f, 0.35f, 1f)
    fun <T> tween(ms: Int = Base, delayMs: Int = 0) = tween<T>(ms, delayMs, EaseOut)
    fun <T> spring() = spring<T>(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow)
}

val LocalReducedMotion = compositionLocalOf { false }

@Composable
fun rememberReducedMotion(prefReduced: Boolean): Boolean {
    val ctx = LocalContext.current
    val systemOff = remember {
        runCatching {
            Settings.Global.getFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        }.getOrDefault(false)
    }
    return prefReduced || systemOff
}

@Composable
fun Reveal(index: Int = 0, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val reduced = LocalReducedMotion.current
    var shown by remember { mutableStateOf(reduced) }
    LaunchedEffect(Unit) { if (!reduced) { delay((index.coerceAtMost(6) * 42).toLong()); shown = true } }
    val a by animateFloatAsState(if (shown) 1f else 0f, MotionTokens.tween(MotionTokens.Slow), label = "revealA")
    val y by animateFloatAsState(if (shown) 0f else 22f,
        if (reduced) snap() else spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow), label = "revealY")
    val sc by animateFloatAsState(if (shown) 1f else 0.965f,
        if (reduced) snap() else spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow), label = "revealS")
    Box(modifier.graphicsLayer { alpha = a; translationY = y; scaleX = sc; scaleY = sc }) { content() }
}

/** Word-by-word title reveal; FlowRow so long titles wrap instead of clipping. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SplitTitle(text: String, style: TextStyle, color: Color, modifier: Modifier = Modifier) {
    val reduced = LocalReducedMotion.current
    val words = remember(text) { text.split(" ") }
    FlowRow(modifier.semantics { contentDescription = text },
        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        words.forEachIndexed { i, w ->
            var shown by remember(text) { mutableStateOf(reduced) }
            LaunchedEffect(text) { if (!reduced) { delay(30L + i * 45L); shown = true } }
            val a by animateFloatAsState(if (shown) 1f else 0f, MotionTokens.tween(MotionTokens.Cinematic), label = "splitA$i")
            val y by animateFloatAsState(if (shown) 0f else 18f, MotionTokens.tween(MotionTokens.Cinematic), label = "splitY$i")
            Text(w, style = style, color = color,
                modifier = Modifier.graphicsLayer { alpha = a; translationY = y })
        }
    }
}

/**
 * Shared press feedback for EVERY button/chip/card (1.8.1): bounded orange
 * ripple + spring scale-down/lift + haptic. graphicsLayer only, so press
 * animation never relayouts heavy screens. Reduced motion: ripple + haptic
 * only, no scale.
 */
@Composable
fun Modifier.pressable(onTap: () -> Unit): Modifier {
    val haptic = LocalHapticFeedback.current
    val reduced = LocalReducedMotion.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed && !reduced) 0.955f else 1f,
        if (reduced) snap() else spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
        label = "pressScale")
    val lift by animateFloatAsState(if (pressed && !reduced) 2f else 0f,
        if (reduced) snap() else spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
        label = "pressLift")
    return this.graphicsLayer { scaleX = scale; scaleY = scale; translationY = lift }
        .clickable(interactionSource = interaction,
            indication = ripple(color = K.Orange.copy(alpha = 0.22f)),
            role = Role.Button) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); onTap()
        }
}

/** Expanding pulse ring behind a round floating button (map search/GPS). */
@Composable
fun PulseRing(modifier: Modifier = Modifier, color: Color = K.Orange) {
    val reduced = LocalReducedMotion.current
    if (reduced) return
    val t = rememberInfiniteTransition(label = "pulseRing")
    val s by t.animateFloat(1f, 1.55f, infiniteRepeatable(
        tween(1800, easing = MotionTokens.EaseOut), RepeatMode.Restart), label = "pulseS")
    val a by t.animateFloat(0.35f, 0f, infiniteRepeatable(
        tween(1800, easing = MotionTokens.EaseOut), RepeatMode.Restart), label = "pulseA")
    Box(modifier.graphicsLayer { scaleX = s; scaleY = s; alpha = a }
        .clip(CircleShape).background(color))
}

/**
 * Favorite/save button with heart burst + confirmation (1.8.1): tapping to
 * save springs the heart, bursts 8 particles, and pops a check badge.
 * Unsaving is a quiet shrink. Reduced motion: state change + badge only.
 */
@Composable
fun SaveBurstButton(saved: Boolean, desc: String, onToggle: () -> Unit,
                    size: androidx.compose.ui.unit.Dp = 52.dp, fill: Color = K.GreySoft) {
    val reduced = LocalReducedMotion.current
    var burstTick by remember { mutableIntStateOf(0) }
    var confirm by remember { mutableStateOf(false) }
    val progress = remember { Animatable(1f) }
    LaunchedEffect(burstTick) {
        if (burstTick > 0 && !reduced) {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(650, easing = MotionTokens.EaseOut))
        }
    }
    LaunchedEffect(confirm) { if (confirm) { delay(1500); confirm = false } }
    val heartScale by animateFloatAsState(
        if (saved) 1f + sin(progress.value * Math.PI).toFloat() * 0.35f else 1f,
        if (reduced) snap() else spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium),
        label = "heartScale")
    Box(Modifier.size(size), Alignment.Center) {
        // Burst particles (Canvas, one-shot, no recomposition loop).
        if (!reduced && progress.value < 1f) Canvas(Modifier.size(size + 28.dp)) {
            val ctr = Offset(this.size.width / 2, this.size.height / 2)
            val colors = listOf(K.Orange, K.Vermilion, K.Peach, K.Gold)
            repeat(8) { i ->
                val ang = i * (Math.PI / 4) + 0.4
                val r = 14f + progress.value * (this.size.minDimension / 2 - 16f)
                drawCircle(colors[i % colors.size].copy(alpha = (1f - progress.value) * 0.9f),
                    radius = 5f - progress.value * 2.5f,
                    center = Offset(ctr.x + cos(ang).toFloat() * r, ctr.y + sin(ang).toFloat() * r))
            }
        }
        Box(Modifier.size(size).shadow(2.dp, CircleShape).clip(CircleShape)
            .background(fill).border(1.dp, Color(0xFFF0E6DA), CircleShape)
            .pressable {
                if (!saved) { burstTick++; confirm = true }
                onToggle()
            }.semantics { contentDescription = desc }, Alignment.Center) {
            Icon(if (saved) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                desc, tint = if (saved) K.Vermilion else K.Ink,
                modifier = Modifier.size(23.dp).graphicsLayer {
                    scaleX = heartScale; scaleY = heartScale })
        }
        AnimatedVisibility(confirm && saved,
            enter = scaleIn(spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium)) + fadeIn(),
            exit = scaleOut(tween(MotionTokens.Fast)) + fadeOut(tween(MotionTokens.Fast)),
            modifier = Modifier.align(Alignment.TopEnd)) {
            Box(Modifier.size(20.dp).shadow(2.dp, CircleShape).clip(CircleShape)
                .background(K.Orange), Alignment.Center) {
                Icon(Icons.Filled.Check, "Saved", tint = Color.White,
                    modifier = Modifier.size(13.dp))
            }
        }
    }
}

@Composable
fun ShimmerBlock(modifier: Modifier = Modifier) {
    val reduced = LocalReducedMotion.current
    val base = Color(0xFFE9E4DC)
    if (reduced) { Box(modifier.clip(RoundedCornerShape(28.dp)).background(base)); return }
    val t = rememberInfiniteTransition(label = "shimmer")
    val x by t.animateFloat(-1f, 2f, infiniteRepeatable(tween(1250, easing = LinearEasing)), label = "shimmerX")
    Box(modifier.clip(RoundedCornerShape(28.dp)).background(
        Brush.linearGradient(listOf(base, Color(0xFFFFF6EC), K.PeachSoft, base),
            start = Offset(x * 600f, x * 180f), end = Offset(x * 600f + 520f, x * 180f + 320f))))
}

@Composable
fun LoadingSkeleton() {
    Column(Modifier.fillMaxSize().background(K.Bg).statusBarsPadding().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Reveal(0) { ShimmerBlock(Modifier.fillMaxWidth().height(360.dp)) }
        Reveal(1) { ShimmerBlock(Modifier.fillMaxWidth().height(150.dp)) }
        Reveal(2) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ShimmerBlock(Modifier.weight(1f).height(180.dp)); ShimmerBlock(Modifier.weight(1f).height(180.dp))
            }
        }
        Text("Loading Japan…", color = K.Grey, fontWeight = FontWeight.Bold)
    }
}

data class SeasonTheme(val name: String, val accent: Color, val soft: Color, val note: String)
fun seasonTheme(date: LocalDate = LocalDate.now()): SeasonTheme = when (date.monthValue) {
    in 3..5 -> SeasonTheme("Spring", Color(0xFFE86A7A), K.RoseSoft, "Sakura season — blossom timing varies by region; check official forecasts.")
    in 6..8 -> SeasonTheme("Summer", K.Orange, K.PeachSoft, "Festivals, coastlines and green mountains.")
    in 9..11 -> SeasonTheme("Autumn", K.Vermilion, K.PeachSoft, "Foliage and scenic routes — colour timing varies by altitude.")
    else -> SeasonTheme("Winter", K.Vermilion, K.PeachSoft, "Snow landscapes and onsen towns.")
}

/* ---------- Reference components ---------- */

/** Peach category pill (reference: "General & Primary Care"). */
@Composable
fun PillTag(text: String, fill: Color = K.Peach, textColor: Color = K.Ink) {
    Box(Modifier.clip(RoundedCornerShape(50)).background(fill)
        .border(1.dp, Color.White.copy(alpha = 0.55f), RoundedCornerShape(50))
        .padding(horizontal = 12.dp, vertical = 5.dp)) {
        Text(text, style = MaterialTheme.typography.labelMedium, color = textColor,
            fontWeight = FontWeight.Bold)
    }
}

/** Black pill CTA with ↗ arrow (reference: "View Premium" / "↗ Direction").
 * 1.8.1: warm ink gradient, shine sweep on appear + tap, arrow nudge. */
@Composable
fun BlackPillButton(text: String, modifier: Modifier = Modifier, arrow: Boolean = true, onClick: () -> Unit) {
    val reduced = LocalReducedMotion.current
    var shineTick by remember { mutableIntStateOf(0) }
    val shine = remember { Animatable(-0.8f) }
    val arrowX = remember { Animatable(0f) }
    LaunchedEffect(shineTick) {
        if (reduced) return@LaunchedEffect
        if (shineTick == 0) delay(350)
        shine.snapTo(-0.8f)
        shine.animateTo(1.8f, tween(700, easing = MotionTokens.EaseInOut))
    }
    LaunchedEffect(shineTick) {
        if (reduced || shineTick == 0) return@LaunchedEffect
        arrowX.animateTo(5f, tween(140, easing = MotionTokens.EaseOut))
        arrowX.animateTo(0f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium))
    }
    Box(modifier.shadow(4.dp, RoundedCornerShape(50)).clip(RoundedCornerShape(50))
        .background(Brush.horizontalGradient(listOf(Color(0xFF241A14), K.Ink, Color(0xFF2E2018))))
        .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(50))
        .pressable { shineTick++; onClick() }
        .padding(horizontal = 24.dp, vertical = 15.dp),
        contentAlignment = Alignment.Center) {
        if (!reduced) Box(Modifier.matchParentSize().background(Brush.linearGradient(
            listOf(Color.Transparent, Color.White.copy(alpha = 0.20f), Color.Transparent),
            start = Offset(shine.value * 700f, 0f), end = Offset(shine.value * 700f + 260f, 160f))))
        Row(verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            if (arrow) Icon(Icons.Filled.NorthEast, null, tint = K.Peach,
                modifier = Modifier.size(17.dp).graphicsLayer { translationX = arrowX.value })
            Text(text, color = Color.White,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.labelLarge)
        }
    }
}

/** Circular icon button — white on art/map, grey on white cards. */
@Composable
fun CircleIconBtn(desc: String, onClick: () -> Unit, fill: Color = Color.White,
                  size: androidx.compose.ui.unit.Dp = 48.dp, content: @Composable () -> Unit) {
    Box(Modifier.size(size).shadow(3.dp, CircleShape).clip(CircleShape)
        .background(fill).border(1.dp, Color(0xFFF0E6DA), CircleShape).pressable(onClick)
        .semantics { contentDescription = desc },
        contentAlignment = Alignment.Center) { content() }
}

/** White pill service chip with icon disc (reference "Services" row). */
@Composable
fun ServiceChip(label: String, onClick: () -> Unit, icon: (@Composable () -> Unit)? = null) {
    Row(Modifier.shadow(2.dp, RoundedCornerShape(50)).clip(RoundedCornerShape(50))
        .background(Color.White).border(1.dp, Color(0xFFF3E9DC), RoundedCornerShape(50))
        .pressable(onClick)
        .padding(start = 8.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp)) {
        if (icon != null) Box(Modifier.size(32.dp).clip(CircleShape).background(K.PeachSoft),
            Alignment.Center) { icon() }
        Text(label, color = K.Ink, fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.labelLarge, softWrap = true)
    }
}

/** Selectable pill chip: white unselected, black selected (never outlined).
 * 1.8.1 selection morph: animated colour, spring scale, expanding dot. */
@Composable
fun SelectPill(label: String, selected: Boolean, onClick: () -> Unit) {
    val reduced = LocalReducedMotion.current
    val bg by animateColorAsState(if (selected) K.Ink else Color.White,
        MotionTokens.tween(MotionTokens.Base), label = "chipBg")
    val fg by animateColorAsState(if (selected) Color.White else K.Ink,
        MotionTokens.tween(MotionTokens.Base), label = "chipFg")
    val sc by animateFloatAsState(if (selected && !reduced) 1.045f else 1f,
        if (reduced) snap() else spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
        label = "chipScale")
    Row(Modifier.graphicsLayer { scaleX = sc; scaleY = sc }
        .shadow(if (selected) 4.dp else 1.dp, RoundedCornerShape(50))
        .clip(RoundedCornerShape(50)).background(bg)
        .border(1.dp, if (selected) Color.Transparent else Color(0xFFF3E9DC), RoundedCornerShape(50))
        .pressable(onClick)
        .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically) {
        AnimatedVisibility(selected,
            enter = expandHorizontally(MotionTokens.tween(MotionTokens.Base)) + fadeIn(),
            exit = shrinkHorizontally(MotionTokens.tween(MotionTokens.Fast)) + fadeOut()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(7.dp).clip(CircleShape).background(K.Orange))
                Spacer(Modifier.width(7.dp))
            }
        }
        Text(label, color = fg, fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.labelLarge)
    }
}

/** Peach soft chip for tags/suggestions. */
@Composable
fun PeachChip(label: String, onClick: () -> Unit = {}) {
    Box(Modifier.clip(RoundedCornerShape(50)).background(K.PeachSoft)
        .border(1.dp, K.Peach.copy(alpha = 0.6f), RoundedCornerShape(50)).pressable(onClick)
        .padding(horizontal = 14.dp, vertical = 9.dp)) {
        Text(label, color = K.Ink, fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.labelLarge)
    }
}

/** White floating card, 28dp radius, soft shadow. */
@Composable
fun WhiteCard(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null,
              content: @Composable ColumnScope.() -> Unit) {
    val m = modifier.shadow(4.dp, RoundedCornerShape(28.dp)).clip(RoundedCornerShape(28.dp))
        .background(Color.White).border(1.dp, Color(0xFFF3E9DC), RoundedCornerShape(28.dp))
    Column(if (onClick != null) m.pressable(onClick) else m, content = content)
}

/** Grey pill secondary button. */
@Composable
fun GreyPillButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(modifier.clip(RoundedCornerShape(50)).background(K.GreySoft)
        .border(1.dp, Color(0xFFE7E2D8), RoundedCornerShape(50)).pressable(onClick)
        .padding(horizontal = 18.dp, vertical = 12.dp), contentAlignment = Alignment.Center) {
        Text(text, color = K.Ink, fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.labelLarge)
    }
}

/* ---------- 1.4 premium motion system ----------
 * 60fps-minded: animations run on graphicsLayer (alpha/translation/scale),
 * infinite transitions only for small indicators, lists keyed by callers,
 * state hoisted with remember/derivedStateOf at call sites. Reduced motion
 * disables loops and springs collapse to instant. No device fps claimed. */

/** Pulsing live dot + label for auto-refreshing data. */
@Composable
fun LivePulse(label: String = "LIVE") {
    val reduced = LocalReducedMotion.current
    val t = rememberInfiniteTransition(label = "live")
    val s by t.animateFloat(1f, 1.9f, infiniteRepeatable(
        tween(1600, easing = EaseOut), RepeatMode.Restart), label = "liveS")
    val a by t.animateFloat(0.55f, 0f, infiniteRepeatable(
        tween(1600, easing = EaseOut), RepeatMode.Restart), label = "liveA")
    Row(verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        Box(Modifier.size(16.dp), Alignment.Center) {
            if (!reduced) Box(Modifier.size(10.dp).graphicsLayer {
                scaleX = s; scaleY = s; alpha = a
            }.clip(CircleShape).background(K.Orange))
            Box(Modifier.size(8.dp).clip(CircleShape).background(K.Vermilion))
        }
        Text(label, color = K.Vermilion, fontWeight = FontWeight.ExtraBold,
            style = MaterialTheme.typography.labelSmall)
    }
}

/** Number count-up with spring; instant under reduced motion. */
@Composable
fun CountUp(value: Int, suffix: String = "", color: Color = K.Ink) {
    val reduced = LocalReducedMotion.current
    val v by animateIntAsState(value, if (reduced) snap() else
        spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessLow), label = "count")
    Text("$v$suffix", color = color, fontWeight = FontWeight.ExtraBold,
        style = MaterialTheme.typography.titleLarge)
}

/** Slow light sweep overlay for hero art (graphicsLayer only). */
@Composable
fun LightSweep(modifier: Modifier = Modifier) {
    val reduced = LocalReducedMotion.current
    if (reduced) return
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { started = true }
    val x by animateFloatAsState(if (started) 1.6f else -0.6f,
        tween(1400, easing = MotionTokens.EaseInOut), label = "sweepX")
    Box(modifier.background(Brush.linearGradient(
        listOf(Color.Transparent, Color.White.copy(alpha = 0.16f), Color.Transparent),
        start = Offset(x * 900f, 0f), end = Offset(x * 900f + 420f, 520f))))
}

/** Morphing nav indicator pill that springs between tab positions. */
@Composable
fun MorphDot(fraction: Float, modifier: Modifier = Modifier) {
    val reduced = LocalReducedMotion.current
    val f by animateFloatAsState(fraction, if (reduced) snap() else
        spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow), label = "morph")
    BoxWithConstraints(modifier) {
        val w = maxWidth
        Box(Modifier.offset(x = w * f - 13.dp).width(26.dp).height(6.dp)
            .clip(RoundedCornerShape(50))
            .background(Brush.horizontalGradient(listOf(K.Orange, K.Vermilion))))
    }
}

/** Pull/refresh indicator: rotating arc + centre dot, pulses while active. */
@Composable
fun RefreshSpinner(active: Boolean) {
    val reduced = LocalReducedMotion.current
    val t = if (active && !reduced) rememberInfiniteTransition(label = "spin") else null
    val rotState = t?.animateFloat(0f, 360f, infiniteRepeatable(
        tween(850, easing = LinearEasing), RepeatMode.Restart), label = "rot")
    val rot = rotState?.value ?: 0f
    val sc by animateFloatAsState(if (active && !reduced) 1.08f else 1f,
        MotionTokens.tween(MotionTokens.Base), label = "spinScale")
    Box(Modifier.size(36.dp).graphicsLayer { scaleX = sc; scaleY = sc }
        .shadow(3.dp, CircleShape).clip(CircleShape)
        .background(Color.White).border(1.dp, Color(0xFFF3E9DC), CircleShape),
        Alignment.Center) {
        Canvas(Modifier.size(22.dp).graphicsLayer { rotationZ = if (active && !reduced) rot else 0f }) {
            drawArc(color = if (active) K.Vermilion else K.Grey, startAngle = -60f,
                sweepAngle = 270f, useCenter = false,
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 5f,
                    cap = androidx.compose.ui.graphics.StrokeCap.Round))
        }
        Box(Modifier.size(5.dp).clip(CircleShape)
            .background(if (active) K.Orange else K.Grey))
    }
}
