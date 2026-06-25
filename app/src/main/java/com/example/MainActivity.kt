package com.example

import android.content.Context
import android.content.SharedPreferences
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.*

// Colors matching sacred Hindu temple aesthetic: Maroon, Saffron, Gold, Cream, Charcoal
val DeepMaroon = Color(0xFF4A0E17)
val SoftSaffron = Color(0xFFE36414)
val BrightSaffron = Color(0xFFF58220)
val SacredGold = Color(0xFFFFB703)
val DevotionalCream = Color(0xFFFFFDF6)
val MeditativeCharcoal = Color(0xFF232526)
val HolyBlue = Color(0xFF00B4D8)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ParsaTempleTheme {
                MainScreen()
            }
        }
    }
}

@Composable
fun ParsaTempleTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = SoftSaffron,
            secondary = SacredGold,
            background = MeditativeCharcoal,
            surface = DeepMaroon,
            onPrimary = Color.White,
            onSecondary = MeditativeCharcoal,
            onBackground = DevotionalCream,
            onSurface = DevotionalCream
        ),
        content = content
    )
}

// Data structures for Darshan interactive effects
data class FlowerParticle(
    val id: Long,
    val x: Float,
    val y: Float,
    val size: Float,
    val speedY: Float,
    val speedX: Float,
    val rotation: Float,
    val rotationSpeed: Float,
    val emoji: String,
    val alpha: Float = 1.0f
)

data class WaterDrop(
    val id: Long,
    val x: Float,
    val y: Float,
    val size: Float,
    val speedY: Float
)

data class RippleRing(
    val id: Long,
    val x: Float,
    val y: Float,
    val size: Float,
    val maxSize: Float,
    val alpha: Float = 1.0f
)

data class Prayer(
    val id: String,
    val name: String,
    val prarthana: String,
    val date: String,
    var diyaLit: Boolean = false
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MainScreen() {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var selectedTab by remember { mutableStateOf(0) }

    // SharedPreferences for Persistence
    val sharedPref = remember { context.getSharedPreferences("parsa_temple_prefs", Context.MODE_PRIVATE) }

    // Chant counts states
    var chantCount by remember { mutableStateOf(sharedPref.getInt("chant_count", 0)) }
    var todayChantTotal by remember { mutableStateOf(sharedPref.getInt("today_chant_total", 0)) }
    var selectedTarget by remember { mutableStateOf(108) }

    // Prayer board states
    var prayersList by remember { mutableStateOf(loadPrayers(sharedPref)) }

    // Function to save chants
    fun saveChants(count: Int, total: Int) {
        sharedPref.edit().apply {
            putInt("chant_count", count)
            putInt("today_chant_total", total)
            apply()
        }
    }

    // Function to save prayers
    fun savePrayersList(list: List<Prayer>) {
        savePrayers(sharedPref, list)
        prayersList = list
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            NavigationBar(
                containerColor = DeepMaroon,
                tonalElevation = 8.dp
            ) {
                val tabs = listOf(
                    NavigationItem("दर्शन", Icons.Default.Home),
                    NavigationItem("जाप", Icons.Default.Star),
                    NavigationItem("डायरी", Icons.Default.Create),
                    NavigationItem("साहित्य", Icons.Default.Menu),
                    NavigationItem("मंदिर", Icons.Default.Info)
                )

                tabs.forEachIndexed { index, tab ->
                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            selectedTab = index
                        },
                        icon = {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.title,
                                tint = if (selectedTab == index) SacredGold else Color.White.copy(alpha = 0.6f)
                            )
                        },
                        label = {
                            Text(
                                text = tab.title,
                                color = if (selectedTab == index) SacredGold else Color.White.copy(alpha = 0.6f),
                                fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Normal,
                                fontSize = 11.sp
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            indicatorColor = SoftSaffron.copy(alpha = 0.3f)
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(MeditativeCharcoal, Color(0xFF151617))
                    )
                )
                .padding(innerPadding)
        ) {
            // Elegant Sacred Header
            HeaderView()

            // Main Content Switching
            Box(modifier = Modifier.weight(1f)) {
                when (selectedTab) {
                    0 -> DarshanScreen(context, haptic)
                    1 -> JaapScreen(
                        context = context,
                        haptic = haptic,
                        chantCount = chantCount,
                        todayChantTotal = todayChantTotal,
                        selectedTarget = selectedTarget,
                        onChantChanged = { newCount, newTotal ->
                            chantCount = newCount
                            todayChantTotal = newTotal
                            saveChants(newCount, newTotal)
                        },
                        onTargetChanged = { selectedTarget = it }
                    )
                    2 -> DiaryScreen(
                        haptic = haptic,
                        prayers = prayersList,
                        onPrayersChanged = { savePrayersList(it) }
                    )
                    3 -> LiteratureScreen(haptic = haptic)
                    4 -> TempleInfoScreen()
                }
            }
        }
    }
}

data class NavigationItem(val title: String, val icon: androidx.compose.ui.graphics.vector.ImageVector)

// --- SACRED HEADER COMPONENT ---
@Composable
fun HeaderView() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(DeepMaroon)
            .border(width = 1.dp, color = SacredGold.copy(alpha = 0.3f))
            .padding(vertical = 12.dp, horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(
                text = "शिव मंदिर परसा",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = SacredGold,
                fontFamily = FontFamily.Serif
            )
            Text(
                text = "ॐ नमः शिवाय",
                fontSize = 12.sp,
                color = BrightSaffron,
                fontWeight = FontWeight.Medium,
                letterSpacing = 1.sp
            )
        }

        // Hanging Divine Bells Visual
        Row {
            Icon(
                imageVector = Icons.Default.Notifications,
                contentDescription = "Temple Bell Accent",
                tint = SacredGold,
                modifier = Modifier
                    .size(24.dp)
                    .rotate(15f)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = Icons.Default.Notifications,
                contentDescription = "Temple Bell Accent 2",
                tint = SacredGold,
                modifier = Modifier
                    .size(20.dp)
                    .rotate(-10f)
            )
        }
    }
}

// --- SCREEN 1: DARSHAN & INTERACTIVE ARTI ---
@Composable
fun DarshanScreen(context: Context, haptic: androidx.compose.ui.hapticfeedback.HapticFeedback) {
    val coroutineScope = rememberCoroutineScope()

    // Interactive Darshan States
    var isDiyaLit by remember { mutableStateOf(false) }
    var bellRotation by remember { mutableStateOf(0f) }
    var isAbhishekActive by remember { mutableStateOf(false) }

    // Particle Lists
    var flowers by remember { mutableStateOf(listOf<FlowerParticle>()) }
    var waterDrops by remember { mutableStateOf(listOf<WaterDrop>()) }
    var rippleRings by remember { mutableStateOf(listOf<RippleRing>()) }

    // ID generators
    var flowerIdSeed by remember { mutableStateOf(0L) }
    var waterIdSeed by remember { mutableStateOf(0L) }
    var rippleIdSeed by remember { mutableStateOf(0L) }

    // Infinite Flame Flicker Animation
    val flameTransition = rememberInfiniteTransition(label = "DiyaFlame")
    val flameScaleY by flameTransition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(120, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "FlameScaleY"
    )
    val flameScaleX by flameTransition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(180, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "FlameScaleX"
    )

    // Handle game loop for falling flowers and pouring water drops
    LaunchedEffect(flowers.isNotEmpty(), waterDrops.isNotEmpty(), rippleRings.isNotEmpty()) {
        while (flowers.isNotEmpty() || waterDrops.isNotEmpty() || rippleRings.isNotEmpty()) {
            delay(16) // ~60 FPS update loop
            
            // Move flower particles down with gravity and apply rotation
            flowers = flowers.map { f ->
                f.copy(
                    x = f.x + f.speedX,
                    y = f.y + f.speedY,
                    rotation = f.rotation + f.rotationSpeed,
                    alpha = (f.alpha - 0.008f).coerceAtLeast(0f)
                )
            }.filter { f -> f.y < 1600f && f.alpha > 0.1f }

            // Move water drops down and spawn ripple when reaching base
            waterDrops = waterDrops.mapNotNull { w ->
                val nextY = w.y + w.speedY
                if (nextY >= 680f) {
                    // Trigger a water splash base ripple ring!
                    rippleRings = rippleRings + RippleRing(
                        id = rippleIdSeed++,
                        x = w.x,
                        y = 680f,
                        size = 5f,
                        maxSize = 60f,
                        alpha = 0.9f
                    )
                    null // Drop is consumed/absorbed
                } else {
                    w.copy(y = nextY)
                }
            }

            // Expand ripples and fade them out
            rippleRings = rippleRings.map { r ->
                r.copy(
                    size = r.size + 3.5f,
                    alpha = (r.alpha - 0.04f).coerceAtLeast(0f)
                )
            }.filter { r -> r.alpha > 0.05f }
        }
    }

    // Continuous Jal Abhishek dispenser when active
    LaunchedEffect(isAbhishekActive) {
        if (isAbhishekActive) {
            while (isAbhishekActive) {
                // Spawn stream of droplets near center-top lota spout
                val xPos = 480f + (Math.random().toFloat() * 16f - 8f) // slight spread
                waterDrops = waterDrops + WaterDrop(
                    id = waterIdSeed++,
                    x = xPos,
                    y = 210f,
                    size = 8f + Math.random().toFloat() * 4f,
                    speedY = 14f + Math.random().toFloat() * 5f
                )
                delay(40) // continuous stream of droplets
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Devotional Message Banner
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            colors = CardDefaults.cardColors(containerColor = DeepMaroon.copy(alpha = 0.4f)),
            border = BorderStroke(1.dp, SacredGold.copy(alpha = 0.2f))
        ) {
            Text(
                text = "परसा धाम के स्वयंभू शिवलिंग के साक्षात् दर्शन एवं अभिषेक",
                color = SacredGold,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp)
            )
        }

        // Live Virtual Darshan Window
        Card(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .border(BorderStroke(2.dp, SacredGold), shape = RoundedCornerShape(16.dp))
                .clip(RoundedCornerShape(16.dp)),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF101112))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(8.dp)
            ) {
                // Background Divine Aura Radiance
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    SoftSaffron.copy(alpha = if (isDiyaLit) 0.22f else 0.08f),
                                    Color.Transparent
                                ),
                                radius = 600f
                            )
                        )
                )

                // Render Canvas: Shiva Lingam, Trishul, Vasuki Snake, Temple Bell, Lota
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height

                    // 1. Draw hanging Temple Bell (at top center)
                    // Pivot of bell swing is at (w/2, 40dp)
                    val bellPivotY = 40.dp.toPx()
                    val bellLength = 70.dp.toPx()
                    
                    // Draw support rope for the bell
                    drawLine(
                        color = SacredGold.copy(alpha = 0.8f),
                        start = Offset(w / 2, 0f),
                        end = Offset(w / 2, bellPivotY),
                        strokeWidth = 3.dp.toPx()
                    )

                    // Draw the physical bell structure influenced by rotation
                    // We can draw a simple gorgeous bell with lines and arcs relative to pivot
                    // Using basic rotational transformation approximations:
                    val rad = Math.toRadians(bellRotation.toDouble())
                    val bellX = w / 2 + (bellLength * Math.sin(rad)).toFloat()
                    val bellY = bellPivotY + (bellLength * Math.cos(rad)).toFloat()

                    // Bell Head cap
                    drawCircle(
                        color = SacredGold,
                        radius = 12.dp.toPx(),
                        center = Offset(bellX, bellY)
                    )
                    // Bell Body flared cup shape
                    val bellPath = Path().apply {
                        moveTo(bellX - 10.dp.toPx(), bellY)
                        lineTo(bellX - 25.dp.toPx(), bellY + 28.dp.toPx())
                        quadraticTo(bellX, bellY + 32.dp.toPx(), bellX + 25.dp.toPx(), bellY + 28.dp.toPx())
                        lineTo(bellX + 10.dp.toPx(), bellY)
                        close()
                    }
                    drawPath(path = bellPath, color = SacredGold)
                    // Clapper of bell hanging down
                    drawCircle(
                        color = Color.Black,
                        radius = 4.dp.toPx(),
                        center = Offset(bellX + (12.dp.toPx() * Math.sin(rad)).toFloat(), bellY + 32.dp.toPx())
                    )

                    // 2. Draw Abhishek Lota (at top center-left)
                    // Tilt lota slightly if Jal Abhishek is running
                    val lotaAngle = if (isAbhishekActive) -35f else 0f
                    val lotaX = w / 2
                    val lotaY = 170f
                    
                    val lotaRad = Math.toRadians(lotaAngle.toDouble())
                    // Draw hanging golden support chain for Lota
                    drawLine(
                        color = SacredGold.copy(alpha = 0.5f),
                        start = Offset(lotaX, 0f),
                        end = Offset(lotaX, lotaY - 30f),
                        strokeWidth = 1.5.dp.toPx()
                    )

                    // Draw Lota copper pot shape
                    drawCircle(
                        color = Color(0xFFC86446), // Copper Color
                        radius = 18.dp.toPx(),
                        center = Offset(lotaX, lotaY)
                    )
                    // Spout rim
                    drawRoundRect(
                        color = Color(0xFFA04E35),
                        topLeft = Offset(lotaX - 10.dp.toPx(), lotaY + 12.dp.toPx()),
                        size = Size(20.dp.toPx(), 6.dp.toPx()),
                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                    )

                    // 3. DRAW SHIVA LINGAM (Center-Stage)
                    val cx = w / 2
                    val cy = h / 2 + 50.dp.toPx()

                    // --- Pedestal / Yoni Base ---
                    // Back pedestal rim
                    drawOval(
                        color = Color(0xFF1E1E1E),
                        topLeft = Offset(cx - 110.dp.toPx(), cy + 20.dp.toPx()),
                        size = Size(220.dp.toPx(), 45.dp.toPx())
                    )
                    // Left Drain/Spout extension
                    val spoutPath = Path().apply {
                        moveTo(cx - 90.dp.toPx(), cy + 28.dp.toPx())
                        lineTo(cx - 150.dp.toPx(), cy + 30.dp.toPx())
                        lineTo(cx - 150.dp.toPx(), cy + 42.dp.toPx())
                        lineTo(cx - 75.dp.toPx(), cy + 42.dp.toPx())
                        close()
                    }
                    drawPath(path = spoutPath, color = Color(0xFF151515))

                    // Front thick pedestal plate
                    drawRoundRect(
                        color = Color(0xFF2E2E2E),
                        topLeft = Offset(cx - 100.dp.toPx(), cy + 35.dp.toPx()),
                        size = Size(200.dp.toPx(), 20.dp.toPx()),
                        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                    )

                    // --- The Sacred Black Shivling Stone ---
                    drawRoundRect(
                        color = Color(0xFF151515),
                        topLeft = Offset(cx - 35.dp.toPx(), cy - 100.dp.toPx()),
                        size = Size(70.dp.toPx(), 135.dp.toPx()),
                        cornerRadius = CornerRadius(35.dp.toPx(), 35.dp.toPx())
                    )

                    // Highlight gradient for 3D depth of stone
                    drawOval(
                        color = Color.White.copy(alpha = 0.08f),
                        topLeft = Offset(cx - 28.dp.toPx(), cy - 92.dp.toPx()),
                        size = Size(35.dp.toPx(), 70.dp.toPx())
                    )

                    // --- Vasuki (Holy Snake) wrapped around Lingam ---
                    // Drawn as a golden coil wrapped horizontally
                    drawRoundRect(
                        color = Color(0xFFCD7F32), // Bronze/Gold Snake
                        topLeft = Offset(cx - 37.dp.toPx(), cy + 5.dp.toPx()),
                        size = Size(74.dp.toPx(), 8.dp.toPx()),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                    // Hood of Vasuki
                    val snakeHoodPath = Path().apply {
                        moveTo(cx + 34.dp.toPx(), cy + 6.dp.toPx())
                        lineTo(cx + 46.dp.toPx(), cy - 15.dp.toPx())
                        quadraticTo(cx + 52.dp.toPx(), cy - 22.dp.toPx(), cx + 44.dp.toPx(), cy - 28.dp.toPx())
                        lineTo(cx + 38.dp.toPx(), cy - 12.dp.toPx())
                        close()
                    }
                    drawPath(path = snakeHoodPath, color = Color(0xFFCD7F32))
                    // Tiny red snake eye
                    drawCircle(
                        color = Color.Red,
                        radius = 1.dp.toPx(),
                        center = Offset(cx + 44.dp.toPx(), cy - 24.dp.toPx())
                    )

                    // --- Tripundra (Ash Lines) ---
                    val lineY = cy - 50.dp.toPx()
                    drawLine(
                        color = Color.White.copy(alpha = 0.85f),
                        start = Offset(cx - 18.dp.toPx(), lineY - 4.dp.toPx()),
                        end = Offset(cx + 18.dp.toPx(), lineY - 4.dp.toPx()),
                        strokeWidth = 2.dp.toPx()
                    )
                    drawLine(
                        color = Color.White.copy(alpha = 0.85f),
                        start = Offset(cx - 22.dp.toPx(), lineY),
                        end = Offset(cx + 22.dp.toPx(), lineY),
                        strokeWidth = 2.5.dp.toPx()
                    )
                    drawLine(
                        color = Color.White.copy(alpha = 0.85f),
                        start = Offset(cx - 18.dp.toPx(), lineY + 4.dp.toPx()),
                        end = Offset(cx + 18.dp.toPx(), lineY + 4.dp.toPx()),
                        strokeWidth = 2.dp.toPx()
                    )

                    // --- Saffron/Red Tilak (Circular bindi in center of Tripundra) ---
                    drawCircle(
                        color = SoftSaffron,
                        radius = 4.5.dp.toPx(),
                        center = Offset(cx, lineY)
                    )
                    drawCircle(
                        color = SacredGold,
                        radius = 2.dp.toPx(),
                        center = Offset(cx, lineY)
                    )

                    // 4. DRAW SACRED TRISHUL (Trident standing next to Lingam)
                    val triX = cx + 80.dp.toPx()
                    val triY = cy - 20.dp.toPx()

                    // Staff/Shaft
                    drawLine(
                        color = Color(0xFFC5A059), // Brass Trishul
                        start = Offset(triX, h - 30.dp.toPx()),
                        end = Offset(triX, triY - 60.dp.toPx()),
                        strokeWidth = 3.5.dp.toPx()
                    )
                    // Center prong
                    drawLine(
                        color = Color(0xFFD4AF37),
                        start = Offset(triX, triY - 60.dp.toPx()),
                        end = Offset(triX, triY - 95.dp.toPx()),
                        strokeWidth = 3.dp.toPx()
                    )
                    // Left prong curve
                    val leftProng = Path().apply {
                        moveTo(triX, triY - 62.dp.toPx())
                        quadraticTo(triX - 16.dp.toPx(), triY - 60.dp.toPx(), triX - 16.dp.toPx(), triY - 85.dp.toPx())
                    }
                    drawPath(path = leftProng, color = Color(0xFFD4AF37), style = Stroke(width = 3.dp.toPx()))
                    // Right prong curve
                    val rightProng = Path().apply {
                        moveTo(triX, triY - 62.dp.toPx())
                        quadraticTo(triX + 16.dp.toPx(), triY - 60.dp.toPx(), triX + 16.dp.toPx(), triY - 85.dp.toPx())
                    }
                    drawPath(path = rightProng, color = Color(0xFFD4AF37), style = Stroke(width = 3.dp.toPx()))

                    // Tied Damru
                    val damruY = triY - 20.dp.toPx()
                    val damruPath = Path().apply {
                        moveTo(triX - 10.dp.toPx(), damruY - 8.dp.toPx())
                        lineTo(triX + 10.dp.toPx(), damruY - 8.dp.toPx())
                        lineTo(triX, damruY)
                        lineTo(triX + 10.dp.toPx(), damruY + 8.dp.toPx())
                        lineTo(triX - 10.dp.toPx(), damruY + 8.dp.toPx())
                        lineTo(triX, damruY)
                        close()
                    }
                    drawPath(path = damruPath, color = Color(0xFF8B4513))
                    // Red thread wrapping Damru center
                    drawCircle(
                        color = Color.Red,
                        radius = 2.5.dp.toPx(),
                        center = Offset(triX, damruY)
                    )
                }

                // 5. Draw flowing Water Droplets (Jal Abhishek)
                waterDrops.forEach { drop ->
                    Box(
                        modifier = Modifier
                            .offset(
                                x = (drop.x / LocalContext.current.resources.displayMetrics.density).dp,
                                y = (drop.y / LocalContext.current.resources.displayMetrics.density).dp
                            )
                            .size(drop.size.dp)
                            .background(HolyBlue.copy(alpha = 0.8f), shape = CircleShape)
                    )
                }

                // 6. Draw spreading Water Ripple Rings at base of Lingam
                rippleRings.forEach { ring ->
                    Box(
                        modifier = Modifier
                            .offset(
                                x = ((ring.x - ring.size) / LocalContext.current.resources.displayMetrics.density).dp,
                                y = ((ring.y - (ring.size / 3f)) / LocalContext.current.resources.displayMetrics.density).dp
                            )
                            .size(
                                width = (ring.size * 2).dp,
                                height = (ring.size * 0.7f).dp
                            )
                            .border(
                                width = 1.5.dp,
                                color = HolyBlue.copy(alpha = ring.alpha),
                                shape = CircleShape
                            )
                    )
                }

                // 7. Draw Falling Flower Petals (Pushpa Varsha)
                flowers.forEach { flower ->
                    Text(
                        text = flower.emoji,
                        fontSize = flower.size.sp,
                        modifier = Modifier
                            .offset(
                                x = (flower.x / LocalContext.current.resources.displayMetrics.density).dp,
                                y = (flower.y / LocalContext.current.resources.displayMetrics.density).dp
                            )
                            .rotate(flower.rotation)
                            .scale(flower.alpha)
                    )
                }

                // 8. Draw Interactive Aarti Diya (Bottom Center)
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 12.dp),
                    contentAlignment = Alignment.TopCenter
                ) {
                    if (isDiyaLit) {
                        // Flashing background glow
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .offset(y = (-20).dp)
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(SacredGold.copy(alpha = 0.6f), Color.Transparent)
                                    )
                                )
                        )
                        // Animated Flickering Flame
                        Box(
                            modifier = Modifier
                                .offset(y = (-14).dp)
                                .scale(flameScaleX, flameScaleY)
                                .size(width = 15.dp, height = 24.dp)
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(Color.White, SacredGold, SoftSaffron)
                                    ),
                                    shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 4.dp, bottomEnd = 4.dp)
                                )
                        )
                    }

                    // Traditional Brass Diya Stand
                    Canvas(modifier = Modifier.size(width = 75.dp, height = 25.dp)) {
                        val dw = size.width
                        val dh = size.height

                        // Base bowl of the lamp
                        val diyaBowl = Path().apply {
                            moveTo(15.dp.toPx(), 4.dp.toPx())
                            quadraticTo(dw / 2, dh + 8.dp.toPx(), dw - 15.dp.toPx(), 4.dp.toPx())
                            quadraticTo(dw / 2, dh / 2, 15.dp.toPx(), 4.dp.toPx())
                        }
                        drawPath(path = diyaBowl, color = SacredGold)

                        // Center wick nozzle
                        drawRoundRect(
                            color = Color(0xFFA04E35),
                            topLeft = Offset(dw / 2 - 3.dp.toPx(), 0f),
                            size = Size(6.dp.toPx(), 6.dp.toPx()),
                            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                        )

                        // Handle or bottom stand rod
                        drawRect(
                            color = SacredGold.copy(alpha = 0.8f),
                            topLeft = Offset(dw / 2 - 5.dp.toPx(), dh - 4.dp.toPx()),
                            size = Size(10.dp.toPx(), 5.dp.toPx())
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Aarti Plate Interactive Controls Grid
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            // Button 1: Light Diya
            ControlButton(
                title = if (isDiyaLit) "आरती शांत करें" else "दीपक जलाएं",
                icon = Icons.Default.Favorite,
                iconColor = if (isDiyaLit) SacredGold else Color.White.copy(alpha = 0.8f),
                containerColor = if (isDiyaLit) SoftSaffron.copy(alpha = 0.2f) else DeepMaroon.copy(alpha = 0.5f),
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    isDiyaLit = !isDiyaLit
                    if (isDiyaLit) {
                        playSound(context, ToneGenerator.TONE_PROP_BEEP)
                    }
                }
            )

            // Button 2: Jal Abhishek
            ControlButton(
                title = if (isAbhishekActive) "अभिषेक रोकें" else "जलाभिषेक",
                icon = Icons.Default.Refresh,
                iconColor = if (isAbhishekActive) HolyBlue else Color.White.copy(alpha = 0.8f),
                containerColor = if (isAbhishekActive) HolyBlue.copy(alpha = 0.2f) else DeepMaroon.copy(alpha = 0.5f),
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    isAbhishekActive = !isAbhishekActive
                    if (isAbhishekActive) {
                        playSound(context, ToneGenerator.TONE_DTMF_3)
                    }
                }
            )

            // Button 3: Flower Shower
            ControlButton(
                title = "पुष्प वर्षा",
                icon = Icons.Default.Star,
                iconColor = Color(0xFFFF69B4),
                containerColor = DeepMaroon.copy(alpha = 0.5f),
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    // Spawn 15 flower particles at top of screen
                    val randomEmojis = listOf("🌸", "🌼", "🌺", "🏵️", "🌻")
                    val newFlowers = (1..12).map {
                        FlowerParticle(
                            id = flowerIdSeed++,
                            x = (Math.random() * 900).toFloat(),
                            y = 0f,
                            size = 18f + (Math.random() * 12f).toFloat(),
                            speedY = 4f + (Math.random() * 5f).toFloat(),
                            speedX = ((Math.random() * 3f) - 1.5f).toFloat(),
                            rotation = (Math.random() * 360f).toFloat(),
                            rotationSpeed = ((Math.random() * 40f) - 20f).toFloat(),
                            emoji = randomEmojis.random()
                        )
                    }
                    flowers = flowers + newFlowers
                    playSound(context, ToneGenerator.TONE_PROP_BEEP2)
                }
            )

            // Button 4: Ring Bell
            ControlButton(
                title = "घंटी बजाएं",
                icon = Icons.Default.Notifications,
                iconColor = SacredGold,
                containerColor = DeepMaroon.copy(alpha = 0.5f),
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    // Trigger bell swinging rotation animation
                    coroutineScope.launch {
                        bellRotation = 25f
                        delay(150)
                        bellRotation = -22f
                        delay(150)
                        bellRotation = 18f
                        delay(150)
                        bellRotation = -12f
                        delay(150)
                        bellRotation = 8f
                        delay(150)
                        bellRotation = 0f
                    }
                    playSound(context, ToneGenerator.TONE_DTMF_D)
                }
            )
        }
    }
}

@Composable
fun ControlButton(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconColor: Color,
    containerColor: Color,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .background(containerColor, shape = CircleShape)
                .border(BorderStroke(1.dp, SacredGold.copy(alpha = 0.4f)), shape = CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = iconColor,
                modifier = Modifier.size(26.dp)
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = title,
            fontSize = 11.sp,
            color = DevotionalCream,
            fontWeight = FontWeight.Medium
        )
    }
}

// --- SCREEN 2: JAAP COUNTER (MALA SIMULATOR) ---
@Composable
fun JaapScreen(
    context: Context,
    haptic: androidx.compose.ui.hapticfeedback.HapticFeedback,
    chantCount: Int,
    todayChantTotal: Int,
    selectedTarget: Int,
    onChantChanged: (Int, Int) -> Unit,
    onTargetChanged: (Int) -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    var isBeadPressed by remember { mutableStateOf(false) }
    var scaleAnim by remember { mutableStateOf(1f) }

    // Haptic and sound feedback wrapper
    val triggerTapFeedback = {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        playSound(context, ToneGenerator.TONE_DTMF_5)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Active Mantra Callout
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            colors = CardDefaults.cardColors(containerColor = SoftSaffron.copy(alpha = 0.15f)),
            border = BorderStroke(1.5.dp, SacredGold)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "ॐ नमः शिवाय",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = SacredGold,
                    textAlign = TextAlign.Center,
                    fontFamily = FontFamily.Serif
                )
                Text(
                    text = "Om Namah Shivaya Mantra",
                    fontSize = 12.sp,
                    color = DevotionalCream.copy(alpha = 0.7f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }

        // Circular Goal Progress Visualizer
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            val progressPercent = (chantCount.toFloat() / selectedTarget.toFloat()).coerceIn(0f, 1f)

            // Giant outer ring progress indicator
            Canvas(modifier = Modifier.size(240.dp)) {
                // Background Track ring
                drawCircle(
                    color = Color.White.copy(alpha = 0.05f),
                    style = Stroke(width = 12.dp.toPx())
                )
                // Glowing active progress arc
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(SoftSaffron, SacredGold, SoftSaffron)
                    ),
                    startAngle = -90f,
                    sweepAngle = progressPercent * 360f,
                    useCenter = false,
                    style = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // Central Interactive Tactile Rudraksha Bead
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .scale(scaleAnim)
                    .size(190.dp)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color(0xFF5C2C16), Color(0xFF381A0B))
                        ),
                        shape = CircleShape
                    )
                    .border(BorderStroke(3.dp, SacredGold), shape = CircleShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null // Disable default ripple for custom scale bounce
                    ) {
                        triggerTapFeedback()
                        // Scale animate click
                        coroutineScope.launch {
                            scaleAnim = 0.90f
                            delay(50)
                            scaleAnim = 1.05f
                            delay(50)
                            scaleAnim = 1f
                        }

                        // Update states
                        val nextCount = chantCount + 1
                        if (nextCount >= selectedTarget) {
                            // Target reached celebration!
                            playSound(context, ToneGenerator.TONE_DTMF_0) // Conch Sound simulation
                            onChantChanged(0, todayChantTotal + selectedTarget)
                        } else {
                            onChantChanged(nextCount, todayChantTotal + 1)
                        }
                    }
            ) {
                // Divine Shiva Eye/Triambakam symbol in gold overlay
                Text(
                    text = "ॐ",
                    fontSize = 44.sp,
                    fontWeight = FontWeight.Bold,
                    color = SacredGold,
                    fontFamily = FontFamily.Serif
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "स्पर्श करें",
                    fontSize = 12.sp,
                    color = DevotionalCream.copy(alpha = 0.6f),
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "$chantCount / $selectedTarget",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = SacredGold
                )
            }
        }

        // Custom Target Selector Chips (11, 21, 51, 108 Target beads)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "जाप लक्ष्य:",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = DevotionalCream.copy(alpha = 0.8f)
            )

            val targets = listOf(11, 21, 51, 108)
            targets.forEach { target ->
                val isSelected = selectedTarget == target
                Box(
                    modifier = Modifier
                        .clickable {
                            triggerTapFeedback()
                            onTargetChanged(target)
                        }
                        .background(
                            color = if (isSelected) SoftSaffron else DeepMaroon.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(12.dp)
                        )
                        .border(
                            width = 1.dp,
                            color = if (isSelected) SacredGold else Color.White.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(12.dp)
                        )
                        .padding(vertical = 8.dp, horizontal = 14.dp)
                ) {
                    Text(
                        text = target.toString(),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelected) Color.White else DevotionalCream
                    )
                }
            }
        }

        // Daily Tracker History Box
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            colors = CardDefaults.cardColors(containerColor = DeepMaroon.copy(alpha = 0.3f)),
            border = BorderStroke(1.dp, SacredGold.copy(alpha = 0.2f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "आज का कुल जाप योग",
                        fontSize = 12.sp,
                        color = DevotionalCream.copy(alpha = 0.7f)
                    )
                    Text(
                        text = "$todayChantTotal मंत्र",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = SacredGold
                    )
                }

                // Reset button
                Button(
                    onClick = {
                        triggerTapFeedback()
                        onChantChanged(0, todayChantTotal)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SoftSaffron),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Reset Count",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = "रीसेट", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// --- SCREEN 3: DEVOTIONAL PRAYER BOARD (मनोकामना डायरी) ---
@Composable
fun DiaryScreen(
    haptic: androidx.compose.ui.hapticfeedback.HapticFeedback,
    prayers: List<Prayer>,
    onPrayersChanged: (List<Prayer>) -> Unit
) {
    var devoteeName by remember { mutableStateOf("") }
    var prayerMessage by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf("") }

    val handleAddPrayer = {
        if (devoteeName.isBlank() || prayerMessage.isBlank()) {
            errorMessage = "कृपया नाम और मनोकामना संदेश अवश्य भरें!"
        } else {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            errorMessage = ""
            val dateFormat = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
            val dateStr = dateFormat.format(Date())

            val newPrayer = Prayer(
                id = UUID.randomUUID().toString(),
                name = devoteeName.trim(),
                prarthana = prayerMessage.trim(),
                date = dateStr,
                diyaLit = false
            )

            // Prepend new prayer to list
            onPrayersChanged(listOf(newPrayer) + prayers)

            // Clear inputs
            devoteeName = ""
            prayerMessage = ""
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Prayer Input Section
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            colors = CardDefaults.cardColors(containerColor = DeepMaroon.copy(alpha = 0.6f)),
            border = BorderStroke(1.5.dp, SacredGold.copy(alpha = 0.4f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Text(
                    text = "महाकाल मनोकामना डायरी (अर्पण पत्र)",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = SacredGold,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                OutlinedTextField(
                    value = devoteeName,
                    onValueChange = { devoteeName = it },
                    label = { Text("श्रद्धालु का नाम / निवास स्थान", color = DevotionalCream.copy(alpha = 0.6f)) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = DevotionalCream,
                        unfocusedTextColor = DevotionalCream,
                        focusedBorderColor = SacredGold,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.3f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = prayerMessage,
                    onValueChange = { prayerMessage = it },
                    label = { Text("अपनी मनोकामना या प्रार्थना लिखें...", color = DevotionalCream.copy(alpha = 0.6f)) },
                    maxLines = 3,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = DevotionalCream,
                        unfocusedTextColor = DevotionalCream,
                        focusedBorderColor = SacredGold,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.3f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                if (errorMessage.isNotEmpty()) {
                    Text(
                        text = errorMessage,
                        color = Color.Red,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = handleAddPrayer,
                    colors = ButtonDefaults.buttonColors(containerColor = SoftSaffron),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = "Add Prayer")
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = "भोलेनाथ को मनोकामना अर्पण करें", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }

        // Subtitle Header
        Text(
            text = "मंदिर का प्रार्थना पट (Devotee Prayer Board)",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = SacredGold,
            modifier = Modifier.padding(bottom = 8.dp, start = 4.dp)
        )

        // Scrollable List of Devotee Prayers
        if (prayers.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "अभी तक कोई प्रार्थना अर्पण नहीं हुई है। प्रथम प्रार्थना अर्पण करें!",
                    fontSize = 12.sp,
                    color = DevotionalCream.copy(alpha = 0.5f),
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(prayers, key = { it.id }) { prayer ->
                    // Interactive card representing user's prayer
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateContentSize(),
                        colors = CardDefaults.cardColors(
                            containerColor = if (prayer.diyaLit) Color(0xFF5F1E25) else DeepMaroon.copy(alpha = 0.3f)
                        ),
                        border = BorderStroke(
                            width = if (prayer.diyaLit) 1.5.dp else 1.dp,
                            color = if (prayer.diyaLit) SacredGold else SacredGold.copy(alpha = 0.15f)
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = prayer.name,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = SacredGold
                                    )
                                    Text(
                                        text = prayer.date,
                                        fontSize = 10.sp,
                                        color = DevotionalCream.copy(alpha = 0.5f)
                                    )
                                }

                                // Delete Button
                                IconButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onPrayersChanged(prayers.filter { it.id != prayer.id })
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Delete Prayer",
                                        tint = Color.White.copy(alpha = 0.3f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = "“ ${prayer.prarthana} ”",
                                fontSize = 13.sp,
                                color = DevotionalCream,
                                fontWeight = FontWeight.Medium,
                                fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            // "Light Wish Lamp" interactive button
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onPrayersChanged(
                                            prayers.map {
                                                if (it.id == prayer.id) {
                                                    it.copy(diyaLit = !it.diyaLit)
                                                } else {
                                                    it
                                                }
                                            }
                                        )
                                    },
                                    colors = ButtonDefaults.textButtonColors(
                                        contentColor = if (prayer.diyaLit) SacredGold else DevotionalCream.copy(alpha = 0.6f)
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Favorite,
                                        contentDescription = "Light Diya for Wish",
                                        tint = if (prayer.diyaLit) SacredGold else Color.White.copy(alpha = 0.3f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (prayer.diyaLit) "मनोकामना दीपक प्रज्वलित है" else "मनोकामना दीपक जलाएं",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// --- SCREEN 4: DEVOTIONAL LITERATURE READING DESK ---
@Composable
fun LiteratureScreen(haptic: androidx.compose.ui.hapticfeedback.HapticFeedback) {
    var activeLiteratureIndex by remember { mutableStateOf(0) }
    var textScaleFactor by remember { mutableStateOf(16f) } // Dynamically resizable font for elderly readers!
    var isMeditating by remember { mutableStateOf(false) }

    // Breathing ring animation for meditation
    val medTransition = rememberInfiniteTransition(label = "MeditationBreathing")
    val breathingScale by medTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = LinearOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "BreathingScale"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Toggle tabs for literature selection
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
                .background(DeepMaroon.copy(alpha = 0.4f), shape = RoundedCornerShape(12.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            val sections = listOf("शिव चालीसा", "शिव आरती", "महामृत्युंजय")
            sections.forEachIndexed { idx, name ->
                val active = idx == activeLiteratureIndex
                Box(
                    modifier = Modifier
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            activeLiteratureIndex = idx
                        }
                        .background(
                            color = if (active) SoftSaffron else Color.Transparent,
                            shape = RoundedCornerShape(8.dp)
                        )
                        .padding(vertical = 8.dp, horizontal = 12.dp)
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = name,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (active) Color.White else DevotionalCream.copy(alpha = 0.8f)
                    )
                }
            }
        }

        // Meditative Drone Breathing Visualizer Box
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            colors = CardDefaults.cardColors(containerColor = DeepMaroon.copy(alpha = 0.2f)),
            border = BorderStroke(1.dp, SacredGold.copy(alpha = 0.15f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "ध्यान व जाप साधना चक्र (Breathing Aid)",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = SacredGold
                    )
                    Text(
                        text = if (isMeditating) "चक्र के साथ धीरे-धीरे सांस लें और छोड़ें" else "साधना चक्र चालू करें",
                        fontSize = 10.sp,
                        color = DevotionalCream.copy(alpha = 0.7f)
                    )
                }

                // Pulsating circle
                if (isMeditating) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .scale(breathingScale)
                            .background(SoftSaffron.copy(alpha = 0.4f), shape = CircleShape)
                            .border(BorderStroke(1.dp, SacredGold), shape = CircleShape)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                }

                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        isMeditating = !isMeditating
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = if (isMeditating) SoftSaffron else DeepMaroon),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(text = if (isMeditating) "बंद करें" else "प्रारंभ", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Adjustable controls for text size (Elderly Accessibility)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "पाठ अक्षर आकार (Font Size):",
                fontSize = 12.sp,
                color = DevotionalCream.copy(alpha = 0.8f),
                fontWeight = FontWeight.Medium
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { if (textScaleFactor > 12f) textScaleFactor -= 2f }
                ) {
                    Text(text = "अ-", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = SacredGold)
                }
                Text(
                    text = "${textScaleFactor.toInt()}px",
                    fontSize = 12.sp,
                    color = DevotionalCream,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                IconButton(
                    onClick = { if (textScaleFactor < 28f) textScaleFactor += 2f }
                ) {
                    Text(text = "अ+", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = SacredGold)
                }
            }
        }

        // Parchment styled Scrollable Text Box
        Card(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1C1A)),
            border = BorderStroke(1.5.dp, SacredGold.copy(alpha = 0.3f)),
            shape = RoundedCornerShape(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                val textToDisplay = when (activeLiteratureIndex) {
                    0 -> GetShivaChalisa()
                    1 -> GetShivaAarti()
                    else -> GetMrityunjayaMantra()
                }

                Text(
                    text = textToDisplay,
                    fontSize = textScaleFactor.sp,
                    lineHeight = (textScaleFactor * 1.5f).sp,
                    color = DevotionalCream,
                    textAlign = TextAlign.Center,
                    fontFamily = FontFamily.Serif,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

// --- SCREEN 5: TEMPLE HISTORY & VISITOR TIMELINE ---
@Composable
fun TempleInfoScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        // Grand Temple Hero Header
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            colors = CardDefaults.cardColors(containerColor = DeepMaroon),
            border = BorderStroke(1.5.dp, SacredGold)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "परसा शिव धाम का इतिहास",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = SacredGold,
                    fontFamily = FontFamily.Serif
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "ऐतिहासिक स्वयंभू शिव स्थान",
                    fontSize = 11.sp,
                    color = BrightSaffron,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        // History Content
        Text(
            text = "शिव मंदिर परसा बिहार का एक अति पावन और पौराणिक मंदिर है। जनश्रुतियों के अनुसार, यहाँ का शिवलिंग 'स्वयंभू' (अपने आप प्रकट हुआ) है। " +
                    "सैकड़ों वर्षों से यह स्थान भक्तों की आस्था का मुख्य केंद्र रहा है। विशेष रूप से सावन के महीने और महाशिवरात्रि में यहाँ भक्तों का तांता लगा रहता है, जहाँ " +
                    "जलाभिषेक करने से सभी मनोकामनाएं पूरी होती हैं।",
            fontSize = 13.sp,
            lineHeight = 20.sp,
            color = DevotionalCream.copy(alpha = 0.9f),
            textAlign = TextAlign.Justify,
            modifier = Modifier.padding(start = 4.dp, end = 4.dp, bottom = 20.dp)
        )

        // Timing Details Card
        Text(
            text = "दैनिक मंदिर समय सारिणी (Timings)",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = SacredGold,
            modifier = Modifier.padding(bottom = 10.dp, start = 4.dp)
        )

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 20.dp),
            colors = CardDefaults.cardColors(containerColor = DeepMaroon.copy(alpha = 0.3f)),
            border = BorderStroke(1.dp, SacredGold.copy(alpha = 0.15f))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                TimeRow(title = "प्रभात दर्शन (Morning Darshan):", time = "प्रातः 04:30 AM - दोपहर 12:00 PM")
                HorizontalDivider(color = SacredGold.copy(alpha = 0.1f), modifier = Modifier.padding(vertical = 8.dp))
                TimeRow(title = "भोग एवं विश्राम (Bhog & Rest):", time = "दोपहर 12:00 PM - अपराह्न 03:30 PM")
                HorizontalDivider(color = SacredGold.copy(alpha = 0.1f), modifier = Modifier.padding(vertical = 8.dp))
                TimeRow(title = "संध्या दर्शन एवं आरती (Evening Aarti):", time = "सायं 06:30 PM - रात्रि 09:00 PM")
                HorizontalDivider(color = SacredGold.copy(alpha = 0.1f), modifier = Modifier.padding(vertical = 8.dp))
                TimeRow(title = "शयन शृंगार (Closing):", time = "रात्रि 09:30 PM")
            }
        }

        // Location Info Card
        Text(
            text = "मंदिर मार्गदर्शक एवं संपर्क",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = SacredGold,
            modifier = Modifier.padding(bottom = 10.dp, start = 4.dp)
        )

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            colors = CardDefaults.cardColors(containerColor = DeepMaroon.copy(alpha = 0.3f)),
            border = BorderStroke(1.dp, SacredGold.copy(alpha = 0.15f))
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = "Map Pin",
                    tint = SoftSaffron,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column {
                    Text(
                        text = "पता / Location:",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = SacredGold
                    )
                    Text(
                        text = "परसा धाम, सारण प्रमंडल, बिहार, भारत",
                        fontSize = 12.sp,
                        color = DevotionalCream
                    )
                }
            }
        }
    }
}

@Composable
fun TimeRow(title: String, time: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = SacredGold,
            modifier = Modifier.weight(1.2f)
        )
        Text(
            text = time,
            fontSize = 12.sp,
            color = DevotionalCream,
            modifier = Modifier.weight(1.8f),
            textAlign = TextAlign.End
        )
    }
}

// --- SOOTHING AUDIO / FEEDBACK SIMULATOR ---
fun playSound(context: Context, toneType: Int) {
    try {
        val toneG = ToneGenerator(AudioManager.STREAM_MUSIC, 75)
        toneG.startTone(toneType, 120)
    } catch (e: Exception) {
        // Fallback for sandboxed preview systems without speaker access
    }
}

// --- SHAPE HELPER FOR CORNER RADII ---
fun CornerRadius(x: Float, y: Float) = androidx.compose.ui.geometry.CornerRadius(x, y)

// --- LITURGICAL REPOSITORY (HINDI DEVOTIONAL HYMNS) ---
fun GetShivaChalisa(): String {
    return "॥ श्री शिव चालीसा ॥\n\n" +
            "॥ दोहा ॥\n" +
            "जय गणेश गिरिजा सुवन, मंगल मूल सुजान।\n" +
            "कहत अयोध्यादास तुम, देहु अभय वरदान॥\n\n" +
            "॥ चौपाई ॥\n" +
            "जय गिरिजापति दीन दयाला। सदा करत सन्तन प्रतिपाला॥\n" +
            "भाल चन्द्रमा सोहत नीके। कानन कुण्डल शोभित फीके॥\n" +
            "अंग गौर शिर गंग बहाये। मुण्डमाल तन क्षार लगाये॥\n" +
            "वस्त्र खाल बाघम्बर सोहे। छवि को देख नाग मुनि मोहे॥\n" +
            "मैना मातु की हवे दुलारी। बाम अंग सोहत छवि न्यारी॥\n" +
            "कर त्रिशूल सोहत छवि भारी। करत सदा शत्रुन क्षयकारी॥\n" +
            "नन्दी गणेश सोहैं तहं कैसे। सागर मध्य कमल हैं जैसे॥\n" +
            "कार्तिक श्याम और गणराऊ। या छवि को कहि जात न काऊ॥\n" +
            "देवन जबहीं जाय पुकारा। तब ही दुख प्रभु आप निवारा॥\n" +
            "किया उपद्रव तारक भारी। देवन सब मिलि तुमहिं जुहारी॥\n" +
            "तुरत षडानन आप पठायउ। लव निमेष महं मारि गिरायउ॥\n" +
            "आप जलंधर असुर संहारा। सुयश तुम्हार विदित संसारा॥\n" +
            "त्रिपुरासुर सन युद्ध मचाई। सबहिं कृपा कर लीन्ह बचाई॥\n" +
            "किया तपहिं भागीरथ भारी। पुरब प्रतिज्ञा तासु पुरारी॥\n" +
            "दानिन महं तुम सम कोउ नाहीं। सेवक स्तुति करत सदाहीं॥\n" +
            "वेद नाम महिमा तव गाई। अकथ अनादि भेद नहीं पाई॥\n" +
            "प्रकट उदधि मन्थन में ज्वाला। जरत सुरासुर भये विहाला॥\n" +
            "कीन्ह दया तहं करी सहाई। नीलकण्ठ तब नाम कहाई॥\n" +
            "पूजन रामचन्द्र जब कीन्हा। जीत के लंक विभीषण दीन्हा॥\n" +
            "सहस कमल में हो रहे धारी। कीन्ह परीक्षा तबहिं पुरारी॥\n" +
            "एक कमल प्रभु राखेउ जोई। कमल नयन पूजन चहं सोई॥\n" +
            "कठिन भक्ति देखी प्रभु शंकर। भये प्रसन्न दिए इच्छित वर॥\n" +
            "जय जय जय अनन्त अविनाशी। करत कृपा सब के घट वासी॥\n" +
            "दुष्ट सकल नित मोहि सतावैं। भ्रमित रहे मन चैन न पावैं॥\n" +
            "त्राहि त्राहि मैं नाथ पुकारो। यहि अवसर मोहि आन उबारो॥\n" +
            "ले त्रिशूल शत्रुन को मारो। संकट से मोहि आन उबारो॥\n" +
            "मातु पिता भ्राता सब कोई। संकट में पूछत नहिं कोई॥\n" +
            "स्वामी एक है आस तुम्हारी। आय हरहु अब संकट भारी॥\n" +
            "धन निर्धन को देत सदाहीं। जो कोई जांचे सो फल पाहीं॥\n" +
            "अस्तुति केहि विधि करौं तुम्हारी। क्षमहु अपराध अनन्त हमारी॥\n" +
            "शार्दुल सिंह वाहन सोहैं। देखि छटा सुर नर मुनि मोहैं॥\n" +
            "कर त्रिशूल डमरू विराजै। नाद सुनत यमराज लराजै॥\n" +
            "नन्दी वाहन सोहत नीके। सुर मुनि देखि रूप भये फीके॥\n" +
            "जो यह पाठ करे मन लाई। ता पर होत प्रसन्न सहाई॥\n" +
            "ऋण से मुक्त होय जो गावे। पुत्र हीन सो उत्तम पावे॥\n" +
            "संध्या काल पाठ जो करई। ताके घर धन धान्य जो भरई॥\n" +
            "कष्ट हरे सब शिव सुख दाता। जनम मरण संकट मिट जाता॥\n" +
            "कहत अयोध्या आस तुम्हारी। जानि सकल दुःख हरहु हमारी॥\n\n" +
            "॥ दोहा ॥\n" +
            "नित्त नेम कर प्रातः ही, पाठ करौं चालीस।\n" +
            "तुम मेरी मनोकामना, पूर्ण करहु जगदीश॥\n" +
            "मंगसर छठि हेमन्त ऋतु, संवत चौसठ जान।\n" +
            "अस्तुति चालीसा शिवहि, पूर्ण कीन कल्याण॥"
}

fun GetShivaAarti(): String {
    return "॥ श्री शिव आरती ॥\n\n" +
            "ॐ जय शिव ओंकारा, प्रभु हर शिव ओंकारा।\n" +
            "ब्रह्मा, विष्णु, सदाशिव, अर्द्धांगी धारा॥\n" +
            "ॐ जय शिव ओंकारा...॥\n\n" +
            "एकानन चतुरानन पञ्चानन राजे।\n" +
            "हंसानन गरुड़ासन वृषवाहन साजे॥\n" +
            "ॐ जय शिव ओंकारा...॥\n\n" +
            "दो भुज चारु चतुर्भुज दसभुज अति सोहे।\n" +
            "तीनों रूप निरखते त्रिभुवन जन मोहे॥\n" +
            "ॐ जय शिव ओंकारा...॥\n\n" +
            "अक्षमाला वनमाला मुण्डमाला धारी।\n" +
            "चन्दन मृगमद सोहे, भाले शशिधारी॥\n" +
            "ॐ जय शिव ओंकारा...॥\n\n" +
            "श्वेताम्बर पीताम्बर बाघम्बर अंगे।\n" +
            "सनकादिक गरुणादिक भूतादिक संगे॥\n" +
            "ॐ जय शिव ओंकारा...॥\n\n" +
            "कर के मध्य कमण्डलु चक्र त्रिशूलधारी।\n" +
            "सुखकारी दुखहारी जगपालनकारी॥\n" +
            "ॐ जय शिव ओंकारा...॥\n\n" +
            "ब्रह्मा विष्णु सदाशिव जानत अविवेका।\n" +
            "प्रणवाक्षर के मध्ये, ये तीनों एका॥\n" +
            "ॐ जय शिव ओंकारा...॥\n\n" +
            "त्रिगुणस्वामी जी की आरती जो कोई नर गावे।\n" +
            "कहत शिवानन्द स्वामी, मनवान्छित फल पावे॥\n" +
            "ॐ जय शिव ओंकारा...॥"
}

fun GetMrityunjayaMantra(): String {
    return "॥ महा मृत्युंजय मंत्र ॥\n\n" +
            "ॐ त्र्यम्बकं यजामहे सुगन्धिं पुष्टिवर्धनम्।\n" +
            "उर्वारुकमिव बन्धनान्मृत्योर्मुक्षीय माऽमृतात्॥\n\n" +
            "॥ अर्थ ॥\n" +
            "हम त्रि-नेत्रधारी शिव की पूजा करते हैं, जो प्रत्येक श्वास में जीवन का संचार करते हैं और पूरे जगत का पालन-पोषण करते हैं। जिस प्रकार एक पका हुआ खरबूजा बेल के बंधन से मुक्त हो जाता है, उसी प्रकार हम मृत्यु के बंधनों से मुक्त होकर अमरता को प्राप्त हों।"
}

// --- PERSISTENCE HELPERS FOR PRAYER LIST ---
fun loadPrayers(pref: SharedPreferences): List<Prayer> {
    val result = mutableListOf<Prayer>()
    val jsonStr = pref.getString("prayers_json", null)
    if (!jsonStr.isNullOrBlank()) {
        try {
            val jsonArray = JSONArray(jsonStr)
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                result.add(
                    Prayer(
                        id = obj.getString("id"),
                        name = obj.getString("name"),
                        prarthana = obj.getString("prarthana"),
                        date = obj.getString("date"),
                        diyaLit = obj.optBoolean("diyaLit", false)
                    )
                )
            }
        } catch (e: Exception) {
            // Log or fallback
        }
    }
    return result
}

fun savePrayers(pref: SharedPreferences, list: List<Prayer>) {
    try {
        val jsonArray = JSONArray()
        list.forEach { prayer ->
            val obj = JSONObject().apply {
                put("id", prayer.id)
                put("name", prayer.name)
                put("prarthana", prayer.prarthana)
                put("date", prayer.date)
                put("diyaLit", prayer.diyaLit)
            }
            jsonArray.put(obj)
        }
        pref.edit().putString("prayers_json", jsonArray.toString()).apply()
    } catch (e: Exception) {
        // Log or fallback
    }
}
