package com.jcalafatbarcelo.kinestemas

import android.graphics.Paint
import android.media.MediaPlayer
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

// Approved skin: daytime adventure for children, clean flat colours.
// Simplified palette only — honey wood, light parchment, leaf green, sky
// blue and an amber accent. Strong colours are reserved for functional
// coding (stroke-direction colours below, the child's own stroke).
private val Green = Color(0xFF3E8E4F)        // leaf green
private val GreenDark = Color(0xFF2E6B3A)    // leaf green, readable as text
private val Cream = Color(0xFFF7E8C3)        // light parchment (background)
private val Wood = Color(0xFFC68B4E)         // honey wood
private val WoodDark = Color(0xFF7A4E24)     // honey wood, readable as text/border
private val Gold = Color(0xFFF2A93B)         // amber accent
private val Sky = Color(0xFF9AD3EC)          // sky blue (illustration)
private val SkyDeep = Color(0xFF2F7FA3)      // sky blue, readable / functional
private val ParchmentCard = Color(0xFFFFF9EA)
private val Ink = Color(0xFF33413A)

private fun dirColor(dir: Glyphs.Dir): Color = when (dir) {
    Glyphs.Dir.DOWN -> Color(0xFF1565C0)      // blue: downwards
    Glyphs.Dir.RIGHT -> Color(0xFF2E9E4F)     // green: to the right
    Glyphs.Dir.DIAGONAL -> Color(0xFF8E44AD)  // purple: diagonal
    Glyphs.Dir.CURVE -> Color(0xFFD32F2F)     // red: curve
    Glyphs.Dir.DETAIL -> Color(0xFFF06292)    // pink: details
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val data = LetterData.load(this)
        val store = Store(this)
        setContent {
            MaterialTheme(
                colorScheme = lightColorScheme(
                    primary = Green,
                    background = Cream,
                    surface = Color.White,
                    onBackground = Ink,
                    onSurface = Ink,
                )
            ) {
                Surface(modifier = Modifier.fillMaxSize(), color = Cream) {
                    App(data, store)
                }
            }
        }
    }
}

private sealed interface Screen {
    data object Profiles : Screen
    data object Home : Screen
    data class Grid(val mission: Mission) : Screen
    data class Trace(
        val mission: Mission,
        val item: String,
        val difficulty: Difficulty = Difficulty.EASY,
    ) : Screen
    data object History : Screen
    data object About : Screen
}

@Composable
private fun App(data: LetterData, store: Store) {
    var lang by remember { mutableStateOf(store.lang) }
    val players = remember { mutableStateListOf<Player>().apply { addAll(store.loadPlayers()) } }
    var currentId by remember { mutableStateOf(store.currentPlayerId) }
    var screen by remember {
        mutableStateOf<Screen>(
            if (players.any { it.id == store.currentPlayerId }) Screen.Home else Screen.Profiles
        )
    }
    val player = players.firstOrNull { it.id == currentId }

    fun persist() = store.savePlayers(players)

    when (val s = screen) {
        Screen.Profiles -> ProfilesScreen(
            lang = lang,
            players = players,
            onPick = { p ->
                currentId = p.id
                store.currentPlayerId = p.id
                screen = Screen.Home
            },
            onCreate = { name, avatar ->
                val p = Player(id = System.currentTimeMillis(), name = name, avatar = avatar)
                players += p
                persist()
                currentId = p.id
                store.currentPlayerId = p.id
                screen = Screen.Home
            },
            onEdit = { p, name, avatar ->
                p.name = name
                p.avatar = avatar
                persist()
                // force recomposition of the list rows
                val i = players.indexOf(p)
                if (i >= 0) players[i] = p
            },
            onDelete = { p ->
                players.remove(p)
                if (currentId == p.id) currentId = -1L
                persist()
            },
        )

        Screen.Home -> if (player == null) {
            LaunchedEffect(Unit) { screen = Screen.Profiles }
        } else {
            HomeScreen(
                lang = lang,
                player = player,
                onLang = { lang = it; store.lang = it },
                onMission = { screen = Screen.Grid(it) },
                onProfiles = { screen = Screen.Profiles },
                onHistory = { screen = Screen.History },
                onAbout = { screen = Screen.About },
            )
        }

        is Screen.Grid -> if (player == null) {
            LaunchedEffect(Unit) { screen = Screen.Profiles }
        } else {
            GridScreen(
                data = data, lang = lang, player = player, mission = s.mission,
                onBack = { screen = Screen.Home },
                // Start at the hardest shield already unlocked for this
                // challenge; the selector on the trace screen can lower it.
                onItem = { item ->
                    screen = Screen.Trace(
                        s.mission, item,
                        player.highestUnlocked(lang, s.mission, item),
                    )
                },
            )
        }

        is Screen.Trace -> if (player == null) {
            LaunchedEffect(Unit) { screen = Screen.Profiles }
        } else {
            TraceScreen(
                data = data, lang = lang, player = player,
                mission = s.mission, item = s.item,
                initialDifficulty = s.difficulty,
                onBack = { screen = Screen.Grid(s.mission) },
                onNext = { next, difficulty ->
                    screen = Screen.Trace(s.mission, next, difficulty)
                },
                onSave = { stars, difficulty ->
                    // Stars are kept per shield level: beating MEDIUM never
                    // overwrites the EASY record, and vice versa.
                    player.recordStars(lang, s.mission, s.item, difficulty, stars)
                    player.attempts += Attempt(
                        lang = lang.code, mission = s.mission.name,
                        item = s.item, stars = stars, epochMs = System.currentTimeMillis(),
                        difficulty = difficulty,
                    )
                    persist()
                },
            )
        }

        Screen.History -> if (player == null) {
            LaunchedEffect(Unit) { screen = Screen.Profiles }
        } else {
            HistoryScreen(lang = lang, player = player, onBack = { screen = Screen.Home })
        }

        Screen.About -> AboutScreen(lang = lang, onBack = { screen = Screen.Home })
    }
}

private fun t(lang: Lang, ca: String, es: String) = if (lang == Lang.CA) ca else es

/** Visible app name (also strings.xml `app_name`). */
private const val APP_NAME = "Kinestemas: L'aventura d'aprendre a escriure"

private fun difficultyLabel(lang: Lang, difficulty: Difficulty): String = when (difficulty) {
    Difficulty.EASY -> t(lang, "Fàcil", "Fácil")
    Difficulty.MEDIUM -> t(lang, "Mitjà", "Medio")
    Difficulty.HARD -> t(lang, "Difícil", "Difícil")
}

/** One, two or three shields: the visual difficulty code for pre-readers. */
private fun shieldIcons(difficulty: Difficulty): String = "🛡️".repeat(difficulty.ordinal + 1)

private fun missionLabel(lang: Lang, mission: Mission): String = when (mission) {
    Mission.UPPER -> t(lang, "Majúscules", "Mayúsculas")
    Mission.LOWER -> t(lang, "Minúscules", "Minúsculas")
    Mission.NUMBERS -> t(lang, "Números", "Números")
    Mission.WORDS -> t(lang, "Paraules", "Palabras")
}

private fun missionEmoji(mission: Mission): String = when (mission) {
    Mission.UPPER -> "🔠"
    Mission.LOWER -> "🔡"
    Mission.NUMBERS -> "🔢"
    Mission.WORDS -> "📚"
}

private fun starsText(stars: Int): String = "⭐".repeat(stars) + "☆".repeat(3 - stars)

/**
 * Short LEK notice, visible in the app (home footer + kinesteme panel), not
 * only buried in About: the gestures are an adaptation, not the official ones.
 */
@Composable
private fun LekNotice(lang: Lang, modifier: Modifier = Modifier) {
    Text(
        t(
            lang,
            "✋ Gestos adaptats, inspirats en els principis públics del mètode LEK; no són els oficials de la seva guia impresa.",
            "✋ Gestos adaptados, inspirados en los principios públicos del método LEK; no son los oficiales de su guía impresa.",
        ),
        fontSize = 13.sp, color = WoodDark, modifier = modifier,
    )
}

/**
 * Flat vector illustration of the guild board's surroundings: sky, sun,
 * clouds, green hills, a honey-wood path and the guild castle. Drawn with
 * Canvas in the approved palette — no bundled artwork to license or copy.
 */
@Composable
private fun GuildScene(modifier: Modifier = Modifier) {
    Canvas(
        modifier.clip(RoundedCornerShape(6.dp))
            .border(3.dp, Wood, RoundedCornerShape(6.dp)),
    ) {
        val w = size.width
        val h = size.height
        drawRect(Sky)
        // sun with flat rays
        val sun = Offset(w * 0.86f, h * 0.30f)
        drawCircle(Gold.copy(alpha = 0.45f), radius = h * 0.30f, center = sun)
        drawCircle(Gold, radius = h * 0.20f, center = sun)
        // clouds
        listOf(0.16f to 0.24f, 0.52f to 0.16f).forEach { (cx, cy) ->
            val c = Offset(w * cx, h * cy)
            drawOval(Color.White, topLeft = Offset(c.x - h * 0.34f, c.y - h * 0.13f),
                size = Size(h * 0.68f, h * 0.26f))
            drawCircle(Color.White, radius = h * 0.16f, center = Offset(c.x - h * 0.12f, c.y - h * 0.08f))
            drawCircle(Color.White, radius = h * 0.19f, center = Offset(c.x + h * 0.10f, c.y - h * 0.10f))
        }
        // rolling leaf-green hills
        val hillBack = Path().apply {
            moveTo(0f, h * 0.72f)
            quadraticBezierTo(w * 0.28f, h * 0.42f, w * 0.58f, h * 0.70f)
            quadraticBezierTo(w * 0.82f, h * 0.88f, w, h * 0.72f)
            lineTo(w, h); lineTo(0f, h); close()
        }
        drawPath(hillBack, Green.copy(alpha = 0.55f))
        val hillFront = Path().apply {
            moveTo(0f, h * 0.88f)
            quadraticBezierTo(w * 0.35f, h * 0.60f, w * 0.72f, h * 0.86f)
            quadraticBezierTo(w * 0.90f, h * 0.96f, w, h * 0.90f)
            lineTo(w, h); lineTo(0f, h); close()
        }
        drawPath(hillFront, Green)
        // honey-wood path to the castle door
        val path = Path().apply {
            moveTo(w * 0.40f, h)
            lineTo(w * 0.475f, h * 0.74f)
            lineTo(w * 0.525f, h * 0.74f)
            lineTo(w * 0.62f, h)
            close()
        }
        drawPath(path, Wood)
        // guild castle: parchment walls, amber roofs, leaf-green flag
        val baseY = h * 0.74f
        drawRect(ParchmentCard, topLeft = Offset(w * 0.42f, h * 0.46f),
            size = Size(w * 0.16f, baseY - h * 0.46f))
        drawRect(ParchmentCard, topLeft = Offset(w * 0.375f, h * 0.38f),
            size = Size(w * 0.055f, baseY - h * 0.38f))
        drawRect(ParchmentCard, topLeft = Offset(w * 0.57f, h * 0.38f),
            size = Size(w * 0.055f, baseY - h * 0.38f))
        listOf(0.4025f, 0.5975f).forEach { cx ->
            val roof = Path().apply {
                moveTo(w * (cx - 0.045f), h * 0.38f)
                lineTo(w * cx, h * 0.20f)
                lineTo(w * (cx + 0.045f), h * 0.38f)
                close()
            }
            drawPath(roof, Gold)
        }
        val mainRoof = Path().apply {
            moveTo(w * 0.405f, h * 0.46f)
            lineTo(w * 0.50f, h * 0.28f)
            lineTo(w * 0.595f, h * 0.46f)
            close()
        }
        drawPath(mainRoof, Wood)
        drawLine(WoodDark, Offset(w * 0.50f, h * 0.28f), Offset(w * 0.50f, h * 0.14f),
            strokeWidth = h * 0.025f, cap = StrokeCap.Round)
        val flag = Path().apply {
            moveTo(w * 0.50f, h * 0.14f)
            lineTo(w * 0.575f, h * 0.185f)
            lineTo(w * 0.50f, h * 0.23f)
            close()
        }
        drawPath(flag, Green)
        // arched door + windows
        drawOval(WoodDark, topLeft = Offset(w * 0.472f, h * 0.58f),
            size = Size(w * 0.056f, h * 0.20f))
        drawCircle(SkyDeep, radius = h * 0.045f, center = Offset(w * 0.4025f, h * 0.50f))
        drawCircle(SkyDeep, radius = h * 0.045f, center = Offset(w * 0.5975f, h * 0.50f))
        // flat trees
        listOf(0.14f to 0.80f, 0.80f to 0.84f, 0.70f to 0.76f).forEach { (cx, cy) ->
            drawRect(WoodDark, topLeft = Offset(w * cx - h * 0.02f, h * cy),
                size = Size(h * 0.04f, h * 0.14f))
            drawCircle(GreenDark, radius = h * 0.13f, center = Offset(w * cx, h * cy - h * 0.06f))
        }
    }
}


/**
 * Clean square dragon badge for the celebration. The whole badge is drawn
 * inside its frame (no raster artwork, no cropped top strip), mirroring
 * shared/hero-dragon.svg in the Capacitor version.
 */
@Composable
private fun DragonBadge(modifier: Modifier = Modifier) {
    Box(
        modifier.aspectRatio(1f)
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xFFFFE9A8))
            .border(3.dp, Wood, RoundedCornerShape(6.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawCircle(Color.White, radius = h * 0.10f, center = Offset(w * 0.18f, h * 0.16f))
            drawCircle(Color.White, radius = h * 0.08f, center = Offset(w * 0.84f, h * 0.18f))
            val hills = Path().apply {
                moveTo(0f, h)
                lineTo(0f, h * 0.88f)
                quadraticBezierTo(w * 0.30f, h * 0.78f, w * 0.55f, h * 0.88f)
                quadraticBezierTo(w * 0.80f, h * 0.97f, w, h * 0.88f)
                lineTo(w, h)
                close()
            }
            drawPath(hills, Green)
        }
        Text("🐉", fontSize = 92.sp, textAlign = TextAlign.Center)
        Text(
            "🧙",
            fontSize = 34.sp,
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 10.dp),
        )
    }
}

@Composable
private fun TopBar(title: String, onBack: (() -> Unit)? = null) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            Text(
                "⬅️", fontSize = 28.sp,
                modifier = Modifier.clip(CircleShape).clickable { onBack() }.padding(8.dp),
            )
        }
        Text(title, fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Ink)
    }
}

private val AVATARS = listOf("🐉", "🦊", "🐱", "🦉", "🐸", "🦄", "🐼", "🚀")

@Composable
private fun ProfilesScreen(
    lang: Lang,
    players: List<Player>,
    onPick: (Player) -> Unit,
    onCreate: (String, String) -> Unit,
    onEdit: (Player, String, String) -> Unit,
    onDelete: (Player) -> Unit,
) {
    var showCreate by remember { mutableStateOf(players.isEmpty()) }
    var editing by remember { mutableStateOf<Player?>(null) }
    var deleting by remember { mutableStateOf<Player?>(null) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        GuildScene(Modifier.fillMaxWidth().height(120.dp))
        Spacer(Modifier.height(12.dp))
        Text("🏰🧙 Kinestemas", fontSize = 34.sp, fontWeight = FontWeight.Bold, color = GreenDark)
        Text(
            t(lang, "L'aventura d'aprendre a escriure", "La aventura de aprender a escribir"),
            fontSize = 18.sp, color = Ink,
        )
        Spacer(Modifier.height(20.dp))
        Text(
            t(lang, "Qui juga avui?", "¿Quién juega hoy?"),
            fontSize = 22.sp, fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(12.dp))
        players.forEach { p ->
            Card(
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
                    .clickable { onPick(p) },
                colors = CardDefaults.cardColors(containerColor = ParchmentCard),
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(2.dp, Wood),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            ) {
                Row(
                    Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(p.avatar, fontSize = 44.sp)
                    Spacer(Modifier.size(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(p.name, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "⭐ ${p.totalStars(Lang.CA) + p.totalStars(Lang.ES)}",
                            fontSize = 16.sp,
                        )
                    }
                    Text(
                        "✏️", fontSize = 24.sp,
                        modifier = Modifier.clip(CircleShape)
                            .clickable { editing = p }.padding(8.dp),
                    )
                    Text(
                        "🗑️", fontSize = 24.sp,
                        modifier = Modifier.clip(CircleShape)
                            .clickable { deleting = p }.padding(8.dp),
                    )
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = { showCreate = true },
            modifier = Modifier.fillMaxWidth().height(60.dp),
            shape = RoundedCornerShape(6.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Green, contentColor = Color.White),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
        ) {
            Text(t(lang, "➕ Nou jugador", "➕ Nuevo jugador"), fontSize = 20.sp)
        }
    }
    if (showCreate) {
        PlayerDialog(
            lang = lang,
            title = t(lang, "Nou jugador", "Nuevo jugador"),
            initialName = "", initialAvatar = AVATARS.first(),
            onDismiss = { showCreate = false },
            onConfirm = { name, avatar -> showCreate = false; onCreate(name, avatar) },
        )
    }
    editing?.let { p ->
        PlayerDialog(
            lang = lang,
            title = t(lang, "Editar jugador", "Editar jugador"),
            initialName = p.name, initialAvatar = p.avatar,
            onDismiss = { editing = null },
            onConfirm = { name, avatar -> editing = null; onEdit(p, name, avatar) },
        )
    }
    // Deleting a profile wipes its stars, so it always asks first.
    deleting?.let { p ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(t(lang, "Esborrar jugador?", "¿Borrar jugador?")) },
            text = {
                Text(
                    t(
                        lang,
                        "S'esborraran ${p.avatar} ${p.name} i totes les seves estrelles. No es pot desfer.",
                        "Se borrarán ${p.avatar} ${p.name} y todas sus estrellas. No se puede deshacer.",
                    )
                )
            },
            confirmButton = {
                Button(onClick = { deleting = null; onDelete(p) }) {
                    Text(t(lang, "Sí, esborra", "Sí, borrar"))
                }
            },
            dismissButton = {
                TextButton(onClick = { deleting = null }) {
                    Text(t(lang, "Cancel·la", "Cancelar"))
                }
            },
        )
    }
}

@Composable
private fun PlayerDialog(
    lang: Lang,
    title: String,
    initialName: String,
    initialAvatar: String,
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit,
) {
    var name by remember { mutableStateOf(initialName) }
    var avatar by remember { mutableStateOf(initialAvatar) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(t(lang, "Nom", "Nombre")) },
                    singleLine = true,
                )
                Spacer(Modifier.height(12.dp))
                AVATARS.chunked(4).forEach { rowAvatars ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    rowAvatars.forEach { a ->
                        Box(
                            modifier = Modifier.size(44.dp).clip(CircleShape)
                                .background(if (a == avatar) Green.copy(alpha = 0.25f) else Color.Transparent)
                                .border(
                                    2.dp,
                                    if (a == avatar) Green else Color.LightGray,
                                    CircleShape,
                                )
                                .clickable { avatar = a },
                            contentAlignment = Alignment.Center,
                        ) { Text(a, fontSize = 26.sp) }
                    }
                }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { if (name.isNotBlank()) onConfirm(name.trim(), avatar) },
                enabled = name.isNotBlank(),
            ) { Text(t(lang, "Desa", "Guardar")) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(t(lang, "Cancel·la", "Cancelar")) }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeScreen(
    lang: Lang,
    player: Player,
    onLang: (Lang) -> Unit,
    onMission: (Mission) -> Unit,
    onProfiles: () -> Unit,
    onHistory: () -> Unit,
    onAbout: () -> Unit,
) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(player.avatar, fontSize = 48.sp)
            Spacer(Modifier.size(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    t(lang, "Hola, ${player.name}!", "¡Hola, ${player.name}!"),
                    fontSize = 26.sp, fontWeight = FontWeight.Bold,
                )
                Text("⭐ ${player.totalStars(lang)}", fontSize = 18.sp)
            }
            Text(
                "👥", fontSize = 30.sp,
                modifier = Modifier.clip(CircleShape).clickable { onProfiles() }.padding(8.dp),
            )
        }
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FilterChip(
                selected = lang == Lang.CA, onClick = { onLang(Lang.CA) },
                label = { Text("Català", fontSize = 18.sp) },
            )
            FilterChip(
                selected = lang == Lang.ES, onClick = { onLang(Lang.ES) },
                label = { Text("Español", fontSize = 18.sp) },
            )
        }
        Spacer(Modifier.height(16.dp))
        GuildScene(Modifier.fillMaxWidth().height(110.dp))
        Spacer(Modifier.height(16.dp))
        Text(
            t(lang, "📌 Tria una missió del tauler ➤", "📌 Elige una misión del tablón ➤"),
            fontSize = 22.sp, fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(10.dp))
        // The guild board: a honey-wood board with the mission sheets pinned
        // to it — drawing of the target, reward marks and an arrow to enter.
        Column(
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .background(Wood)
                .border(4.dp, WoodDark, RoundedCornerShape(6.dp))
                .padding(12.dp),
        ) {
            val rewards = mapOf(
                Mission.UPPER to "🛡️", Mission.LOWER to "🗡️",
                Mission.NUMBERS to "💎", Mission.WORDS to "📜",
            )
            Mission.entries.forEach { mission ->
                Card(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
                        .clickable { onMission(mission) },
                    colors = CardDefaults.cardColors(containerColor = ParchmentCard),
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(2.dp, WoodDark),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                ) {
                    Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("📌", fontSize = 20.sp)
                        Text(missionEmoji(mission), fontSize = 44.sp)
                        Spacer(Modifier.size(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                missionLabel(lang, mission),
                                fontSize = 24.sp, fontWeight = FontWeight.Bold,
                            )
                            Text(
                                "${rewards[mission]} " +
                                    t(lang, "Recompensa", "Recompensa") + ": ⭐⭐⭐ 🛡️🛡️🛡️",
                                fontSize = 15.sp, color = WoodDark,
                            )
                        }
                        Text("➤", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = GreenDark)
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        OutlinedButton(
            onClick = onHistory,
            modifier = Modifier.fillMaxWidth().height(60.dp),
            shape = RoundedCornerShape(6.dp),
            border = BorderStroke(2.dp, WoodDark),
        ) {
            Text(t(lang, "📜 La meva història ➤", "📜 Mi historia ➤"), fontSize = 20.sp)
        }
        Spacer(Modifier.height(8.dp))
        TextButton(onClick = onAbout, modifier = Modifier.fillMaxWidth()) {
            Text(t(lang, "ℹ️ Sobre l'app i llicències", "ℹ️ Sobre la app y licencias"))
        }
        Spacer(Modifier.height(8.dp))
        LekNotice(lang)
    }
}

private fun missionItems(data: LetterData, lang: Lang, mission: Mission): List<String> =
    when (mission) {
        Mission.UPPER -> data.order(lang)
        Mission.LOWER -> data.order(lang).map { it.lowercase() }
        Mission.NUMBERS -> (0..9).map { it.toString() }
        Mission.WORDS -> data.words.getValue(lang)
    }

private fun groupLabel(lang: Lang, group: String): String = when (group) {
    "vocales" -> t(lang, "Vocals", "Vocales")
    "continuos" -> t(lang, "Sons continus", "Sonidos continuos")
    "forzados" -> t(lang, "Sons forçats", "Sonidos forzados")
    "breves" -> t(lang, "Sons breus", "Sonidos breves")
    else -> t(lang, "Especials", "Especiales")
}

@Composable
private fun GridScreen(
    data: LetterData,
    lang: Lang,
    player: Player,
    mission: Mission,
    onBack: () -> Unit,
    onItem: (String) -> Unit,
) {
    val items = missionItems(data, lang, mission)
    Column(Modifier.fillMaxSize()) {
        TopBar("${missionEmoji(mission)} ${missionLabel(lang, mission)}", onBack)
        if (mission == Mission.UPPER || mission == Mission.LOWER) {
            Text(
                t(
                    lang,
                    "Ordre dels kinestemes: vocals, continus, forçats, breus i especials.",
                    "Orden de los kinestemas: vocales, continuos, forzados, breves y especiales.",
                ),
                modifier = Modifier.padding(horizontal = 16.dp),
                fontSize = 14.sp,
            )
        }
        LazyVerticalGrid(
            columns = GridCells.Fixed(if (mission == Mission.WORDS) 2 else 4),
            modifier = Modifier.fillMaxSize().padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(items) { item ->
                val info = data.letters[item.uppercase()]
                Card(
                    modifier = Modifier.aspectRatio(if (mission == Mission.WORDS) 1.3f else 0.75f)
                        .clickable { onItem(item) },
                    colors = CardDefaults.cardColors(containerColor = ParchmentCard),
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(2.dp, Wood),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                ) {
                    Column(
                        Modifier.fillMaxSize().padding(6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        if (info != null && mission != Mission.WORDS) {
                            Text(info.emoji, fontSize = 20.sp)
                        }
                        Text(item, fontSize = if (mission == Mission.WORDS) 26.sp else 34.sp,
                            fontWeight = FontWeight.Bold)
                        // Own stars per shield level; 🔒 while a level is locked.
                        Difficulty.entries.forEach { difficulty ->
                            val unlocked = player.isUnlocked(lang, mission, item, difficulty)
                            val stars = player.starsFor(lang, mission, item, difficulty)
                            Text(
                                shieldIcons(difficulty) + " " +
                                    if (unlocked) starsText(stars) else "🔒",
                                fontSize = 11.sp,
                                color = if (unlocked) Color(0xFFB26A00) else Color.Gray,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Plays a bundled asset MP3 (`assets/audio/<assetName>.mp3`); tapping again
 * stops it. The button only enables itself when the file is actually bundled,
 * so letters whose audio is not in the APK yet show a disabled speaker
 * instead of failing silently — and light up automatically once the file
 * (ca_*.mp3 / es_*.mp3, incl. ca_cedilla and es_enye) is added to assets.
 */
@Composable
private fun SpeakerButton(lang: Lang, assetName: String) {
    val context = LocalContext.current
    val available = remember(assetName) {
        runCatching {
            context.assets.list("audio")?.contains("$assetName.mp3") == true
        }.getOrDefault(false)
    }
    var playing by remember(assetName) { mutableStateOf(false) }
    val player = remember { MediaPlayer() }
    // Stop when the letter changes or the panel leaves the screen.
    DisposableEffect(assetName) {
        onDispose { runCatching { if (player.isPlaying) player.stop() } }
    }
    DisposableEffect(Unit) {
        onDispose { runCatching { player.release() } }
    }
    Button(
        onClick = {
            if (playing) {
                runCatching { player.stop() }
                playing = false
            } else {
                runCatching {
                    player.reset()
                    context.assets.openFd("audio/$assetName.mp3").use { afd ->
                        player.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                    }
                    player.setOnCompletionListener { playing = false }
                    player.setOnErrorListener { _, _, _ -> playing = false; true }
                    player.prepare()
                    player.start()
                    playing = true
                }.onFailure { playing = false }
            }
        },
        enabled = available,
        modifier = Modifier.size(84.dp),
        shape = RoundedCornerShape(6.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Gold, contentColor = Ink,
            disabledContainerColor = Cream, disabledContentColor = Color.Gray,
        ),
        border = BorderStroke(2.dp, WoodDark),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(if (playing) "⏹️" else "🔊", fontSize = 32.sp)
            Text(t(lang, "Escolta", "Escucha"), fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
    }
}

/**
 * Free-tracing score, mirroring scoreGlyph in the Capacitor version. The
 * child's real ink is judged after the attempt: closeness/coverage, stroke
 * order, stroke direction and extra travel. Points are resampled by arc
 * length, so drawing slowly, stopping at the end of a stroke or continuing
 * well into the next one is never punished merely for producing more
 * pointer events. Starting with stroke 2 or reversing a stroke costs a
 * star even when the geometry is perfect.
 */
private data class StrokeMatch(
    val targetIndex: Int,
    val userIndex: Int,
    val quality: Float,
    val reversed: Boolean,
)

private fun resampleStroke(stroke: List<Pt>, spacing: Float = 3f): List<Pt> {
    if (stroke.isEmpty()) return emptyList()
    if (stroke.size == 1) return stroke
    return Glyphs.sample(
        stroke,
        max(2, (Glyphs.pathLength(stroke) / spacing).roundToInt() + 1),
    )
}

private fun scoreGlyph(target: List<List<Pt>>, user: List<List<Pt>>): Float {
    val cleanUser = user.filter { it.isNotEmpty() }
    val rawUserPts = cleanUser.flatten()
    val userLength = cleanUser.sumOf { Glyphs.pathLength(it).toDouble() }.toFloat()
    val targetLength = target.sumOf { Glyphs.pathLength(it).toDouble() }.toFloat()
    if (rawUserPts.size < 8 || userLength < 8f || targetLength == 0f) return 0f

    val targetSamples = target.map { stroke ->
        Glyphs.sample(stroke, max(8, (Glyphs.pathLength(stroke) / 3f).roundToInt()))
    }
    val userSamples = cleanUser.map { resampleStroke(it) }
    val targetPts = targetSamples.flatten()
    val userPts = userSamples.flatten()
    fun nearest(p: Pt, pts: List<Pt>): Float =
        pts.minOf { hypot(p.x - it.x, p.y - it.y) }
    val coverage = targetPts.count { nearest(it, userPts) <= 10f }.toFloat() / targetPts.size
    val precision = userPts.count { nearest(it, targetPts) <= 11f }.toFloat() / userPts.size
    var score = 0.62f * coverage + 0.38f * precision

    // Match each performed stroke to at most one guide stroke, best first.
    // This preserves the order in which the child actually drew them.
    val pairs = mutableListOf<StrokeMatch>()
    target.forEachIndexed { targetIndex, targetStroke ->
        cleanUser.forEachIndexed { userIndex, userStroke ->
            val tPts = targetSamples[targetIndex]
            val uPts = userSamples[userIndex]
            val cov = tPts.count { nearest(it, uPts) <= 10f }.toFloat() / tPts.size
            val prec = uPts.count { nearest(it, tPts) <= 11f }.toFloat() / uPts.size
            val quality = 0.55f * cov + 0.45f * prec
            if (quality < 0.30f) return@forEachIndexed
            val forward = hypot(
                userStroke.first().x - targetStroke.first().x,
                userStroke.first().y - targetStroke.first().y,
            ) + hypot(
                userStroke.last().x - targetStroke.last().x,
                userStroke.last().y - targetStroke.last().y,
            )
            val backward = hypot(
                userStroke.first().x - targetStroke.last().x,
                userStroke.first().y - targetStroke.last().y,
            ) + hypot(
                userStroke.last().x - targetStroke.first().x,
                userStroke.last().y - targetStroke.first().y,
            )
            val userDisplacement = hypot(
                userStroke.last().x - userStroke.first().x,
                userStroke.last().y - userStroke.first().y,
            )
            val reversed = Glyphs.pathLength(targetStroke) >= 15f &&
                userDisplacement >= 10f && backward + 8f < forward
            pairs += StrokeMatch(targetIndex, userIndex, quality, reversed)
        }
    }
    val usedTargets = mutableSetOf<Int>()
    val usedUsers = mutableSetOf<Int>()
    val matched = mutableListOf<StrokeMatch>()
    for (pair in pairs.sortedByDescending { it.quality }) {
        if (pair.targetIndex in usedTargets || pair.userIndex in usedUsers) continue
        usedTargets += pair.targetIndex
        usedUsers += pair.userIndex
        matched += pair
    }
    matched.sortBy { it.userIndex }

    var inversions = 0
    var orderPairs = 0
    for (i in matched.indices) {
        for (j in i + 1 until matched.size) {
            orderPairs++
            if (matched[i].targetIndex > matched[j].targetIndex) inversions++
        }
    }
    if (inversions > 0) {
        score -= 0.22f + 0.04f * (inversions.toFloat() / max(1, orderPairs))
    }

    val reversedLength = matched
        .filter { it.reversed }
        .sumOf { Glyphs.pathLength(target[it.targetIndex]).toDouble() }.toFloat()
    if (reversedLength > 0f) {
        score -= 0.22f + 0.08f * (reversedLength / targetLength)
    }

    val unmatchedLength = cleanUser
        .filterIndexed { index, _ -> index !in usedUsers }
        .sumOf { Glyphs.pathLength(it).toDouble() }.toFloat()
    score -= 0.18f * (unmatchedLength / max(1f, userLength))

    val extraRatio = userLength / targetLength
    if (extraRatio > 1.35f) {
        score -= min(0.25f, (extraRatio - 1.35f) * 0.25f)
    }
    return score.coerceIn(0f, 1f)
}

private fun starsForScore(score: Float): Int = when {
    score >= 0.80f -> 3
    score >= 0.60f -> 2
    score >= 0.40f -> 1
    else -> 0
}

/**
 * Start-point badge positions, pushed apart so the numbered circles never
 * overlap: badge radius is 7 glyph units, so centres stay >= 15 apart
 * (a small gap between circles), clamped inside the board. Coincident
 * starts (e.g. several strokes from one corner) get a deterministic
 * per-pair push direction instead of all stacking on the same axis.
 */
private fun badgePositions(strokes: List<List<Pt>>): List<Pt> {
    val pts = strokes.map { it.first() }.toMutableList()
    val minDist = 15f
    repeat(120) {
        for (i in pts.indices) {
            for (j in i + 1 until pts.size) {
                val dx = pts[j].x - pts[i].x
                val dy = pts[j].y - pts[i].y
                val d = hypot(dx, dy)
                if (d < minDist) {
                    val push = (minDist - d) / 2f + 0.05f
                    val ux: Float
                    val uy: Float
                    if (d < 0.01f) {
                        val angle = (i * 2.4f + j * 1.1f)
                        ux = kotlin.math.cos(angle)
                        uy = kotlin.math.sin(angle)
                    } else {
                        ux = dx / d
                        uy = dy / d
                    }
                    pts[i] = Pt(
                        (pts[i].x - ux * push).coerceIn(7.5f, 92.5f),
                        (pts[i].y - uy * push).coerceIn(7.5f, 92.5f),
                    )
                    pts[j] = Pt(
                        (pts[j].x + ux * push).coerceIn(7.5f, 92.5f),
                        (pts[j].y + uy * push).coerceIn(7.5f, 92.5f),
                    )
                }
            }
        }
    }
    return pts
}

/**
 * Shield difficulty selector shown before (and during) tracing. Each shield
 * shows its own best stars for this challenge, or a lock while it is still
 * closed; tapping a locked shield explains how to open it instead of
 * silently doing nothing.
 */
@Composable
private fun DifficultySelector(
    lang: Lang,
    player: Player,
    mission: Mission,
    item: String,
    selected: Difficulty,
    onSelect: (Difficulty) -> Unit,
    onLocked: (Difficulty) -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Text(
            t(lang, "🛡️ Tria el teu escut:", "🛡️ Elige tu escudo:"),
            fontSize = 18.sp, fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Difficulty.entries.forEach { difficulty ->
                val unlocked = player.isUnlocked(lang, mission, item, difficulty)
                val isSelected = difficulty == selected
                Box(
                    modifier = Modifier.weight(1f).height(88.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            when {
                                isSelected -> Gold.copy(alpha = 0.40f)
                                unlocked -> ParchmentCard
                                else -> Cream
                            }
                        )
                        .border(
                            if (isSelected) 3.dp else 2.dp,
                            if (isSelected) WoodDark else Wood,
                            RoundedCornerShape(6.dp),
                        )
                        .clickable { if (unlocked) onSelect(difficulty) else onLocked(difficulty) }
                        .padding(6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(shieldIcons(difficulty), fontSize = 20.sp)
                        Text(
                            difficultyLabel(lang, difficulty),
                            fontSize = 16.sp, fontWeight = FontWeight.Bold,
                            color = if (unlocked) Ink else Color.Gray,
                        )
                        Text(
                            if (unlocked) {
                                starsText(player.starsFor(lang, mission, item, difficulty))
                            } else {
                                "🔒"
                            },
                            fontSize = 14.sp,
                            color = if (unlocked) Color(0xFFB26A00) else Color.Gray,
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            when (selected) {
                Difficulty.EASY -> t(
                    lang,
                    "🛡️ Amb números i fletxes. Traçat lliure!",
                    "🛡️ Con números y flechas. ¡Trazado libre!",
                )
                Difficulty.MEDIUM -> t(
                    lang,
                    "🛡️🛡️ Amb números, sense fletxes. Traçat lliure!",
                    "🛡️🛡️ Con números, sin flechas. ¡Trazado libre!",
                )
                Difficulty.HARD -> t(
                    lang,
                    "🛡️🛡️🛡️ Sense números ni fletxes. Tu pots! 💪",
                    "🛡️🛡️🛡️ Sin números ni flechas. ¡Tú puedes! 💪",
                )
            },
            fontSize = 15.sp, color = WoodDark,
        )
    }
}

/** Base letter of a glyph for kinesteme lookup: à -> A, ç -> Ç, ñ -> Ñ. */
private fun baseLetter(glyph: Char): String = when (glyph) {
    'à', 'á', 'À', 'Á' -> "A"
    'è', 'é', 'È', 'É' -> "E"
    'ì', 'í', 'ï', 'Ì', 'Í', 'Ï' -> "I"
    'ò', 'ó', 'Ò', 'Ó' -> "O"
    'ù', 'ú', 'ü', 'Ù', 'Ú', 'Ü' -> "U"
    else -> glyph.uppercaseChar().toString()
}

@Composable
private fun TraceScreen(
    data: LetterData,
    lang: Lang,
    player: Player,
    mission: Mission,
    item: String,
    initialDifficulty: Difficulty,
    onBack: () -> Unit,
    onNext: (String, Difficulty) -> Unit,
    onSave: (Int, Difficulty) -> Unit,
) {
    var difficulty by remember(item, initialDifficulty) { mutableStateOf(initialDifficulty) }
    // A new session (retry, or switching shield) resets every piece of
    // per-attempt state, including when the item itself does not change.
    var session by remember(item) { mutableIntStateOf(0) }
    val glyphs = remember(item) { item.toList() }
    var glyphIndex by remember(item, session) { mutableIntStateOf(0) }
    val glyph = glyphs[glyphIndex]
    val strokes = remember(glyph) { Glyphs.forChar(glyph) }
    val userStrokes = remember(item, session, glyphIndex) { mutableStateListOf<List<Pt>>() }
    val currentStroke = remember(item, session, glyphIndex) { mutableStateListOf<Pt>() }
    val glyphScores = remember(item, session) { mutableStateListOf<Float>() }
    var feedback by remember(item, session) { mutableStateOf<String?>(null) }
    var lockedHint by remember(item) { mutableStateOf<String?>(null) }
    var finishedStars by remember(item, session) { mutableStateOf<Int?>(null) }
    var finishedBestBefore by remember(item, session) { mutableIntStateOf(0) }
    var finishedNextWasLocked by remember(item, session) { mutableStateOf(false) }
    var demoPlaying by remember(item, session, glyphIndex) { mutableStateOf(false) }
    var demoProgress by remember(item, session, glyphIndex) { mutableFloatStateOf(0f) }

    // Difficulty aids only teach the order; they never rail the finger.
    // EASY = numbered circles + arrows, MEDIUM = numbered circles,
    // HARD = neither. There is no guide star while playing.
    val showArrows = difficulty == Difficulty.EASY
    val showBadges = difficulty != Difficulty.HARD

    LaunchedEffect(demoPlaying, glyphIndex, session) {
        if (demoPlaying) {
            demoProgress = 0f
            val durationMs = 900f * strokes.size
            var elapsed = 0f
            while (elapsed < durationMs && demoPlaying) {
                delay(16)
                elapsed += 16f
                demoProgress = min(1f, elapsed / durationMs)
            }
            delay(400)
            demoPlaying = false
            demoProgress = 0f
        }
    }

    val info = data.letters[baseLetter(glyph)]
    val items = missionItems(data, lang, mission)
    val nextItem = items.getOrNull(items.indexOf(item) + 1)

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 24.dp),
    ) {
        TopBar(
            when (mission) {
                Mission.NUMBERS -> "🔢 $item · ${data.digitNames.getValue(lang)[item.toInt()]}"
                Mission.WORDS -> "📚 $item"
                else -> "${info?.emoji ?: ""} $item · ${info?.name(lang) ?: ""}"
            },
            onBack,
        )
        if (glyphs.size > 1) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.Center,
            ) {
                glyphs.forEachIndexed { i, c ->
                    Text(
                        c.toString(),
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Bold,
                        color = when {
                            i < glyphIndex -> GreenDark
                            i == glyphIndex -> SkyDeep
                            else -> Color.Gray
                        },
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }
            }
        }

        DifficultySelector(
            lang = lang, player = player, mission = mission, item = item,
            selected = difficulty,
            onSelect = { chosen ->
                if (chosen != difficulty) {
                    difficulty = chosen
                    lockedHint = null
                    session++ // fresh board at the new shield level
                }
            },
            onLocked = { locked ->
                val needed = Difficulty.entries[locked.ordinal - 1]
                lockedHint = t(
                    lang,
                    "🔒 L'escut ${difficultyLabel(lang, locked).lowercase()} s'obre amb " +
                        "⭐⭐⭐ a l'escut ${difficultyLabel(lang, needed).lowercase()} d'aquest repte.",
                    "🔒 El escudo ${difficultyLabel(lang, locked).lowercase()} se abre con " +
                        "⭐⭐⭐ en el escudo ${difficultyLabel(lang, needed).lowercase()} de este reto.",
                )
            },
        )
        lockedHint?.let {
            Text(
                it, fontSize = 16.sp, color = WoodDark, fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
            )
        }

        // ---- Tracing board (the protagonist: big, flat, honey-wood frame) ----
        Box(
            Modifier.fillMaxWidth().padding(16.dp).aspectRatio(1f)
                .clip(RoundedCornerShape(6.dp))
                .background(ParchmentCard)
                .border(5.dp, WoodDark, RoundedCornerShape(6.dp)),
        ) {
            Canvas(
                Modifier.fillMaxSize().pointerInput(glyphIndex, session, finishedStars) {
                    if (finishedStars != null) return@pointerInput
                    val scale = min(size.width, size.height) / 100f
                    val ox = (size.width - 100f * scale) / 2f
                    val oy = (size.height - 100f * scale) / 2f
                    fun toGlyph(o: Offset) = Pt(
                        ((o.x - ox) / scale).coerceIn(0f, 100f),
                        ((o.y - oy) / scale).coerceIn(0f, 100f),
                    )
                    detectDragGestures(
                        onDragStart = { offset ->
                            currentStroke.clear()
                            currentStroke += toGlyph(offset)
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            val p = toGlyph(change.position)
                            val last = currentStroke.lastOrNull()
                            if (last == null || hypot(p.x - last.x, p.y - last.y) > 0.8f) {
                                currentStroke += p
                            }
                        },
                        onDragEnd = {
                            if (currentStroke.size > 1) {
                                userStrokes += currentStroke.toList()
                            }
                            currentStroke.clear()
                        },
                        onDragCancel = { currentStroke.clear() },
                    )
                },
            ) {
                val scale = min(size.width, size.height) / 100f
                val ox = (size.width - 100f * scale) / 2f
                val oy = (size.height - 100f * scale) / 2f
                fun o(p: Pt) = Offset(ox + p.x * scale, oy + p.y * scale)
                fun pathOf(pts: List<Pt>): Path {
                    val path = Path()
                    pts.forEachIndexed { i, p ->
                        val off = o(p)
                        if (i == 0) path.moveTo(off.x, off.y) else path.lineTo(off.x, off.y)
                    }
                    return path
                }
                // faint ruled lines + a strip of hills, so the board sits in
                // the guild's daytime landscape without stealing attention
                listOf(20f, 50f, 80f).forEach { y ->
                    drawLine(
                        Sky.copy(alpha = 0.55f), o(Pt(4f, y)), o(Pt(96f, y)),
                        strokeWidth = 0.7f * scale, cap = StrokeCap.Round,
                    )
                }
                val hills = Path().apply {
                    moveTo(0f, size.height)
                    quadraticBezierTo(
                        size.width * 0.30f, size.height * 0.90f,
                        size.width * 0.62f, size.height * 0.97f,
                    )
                    quadraticBezierTo(
                        size.width * 0.85f, size.height * 1.02f,
                        size.width, size.height * 0.96f,
                    )
                    lineTo(size.width, size.height)
                    close()
                }
                drawPath(hills, Green.copy(alpha = 0.20f))
                // guide strokes, coloured by direction
                strokes.forEachIndexed { i, stroke ->
                    val color = dirColor(Glyphs.direction(stroke, i, strokes.size))
                    drawPath(
                        pathOf(stroke), color.copy(alpha = 0.16f),
                        style = Stroke(width = 11f * scale, cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )
                    drawPath(
                        pathOf(stroke), color.copy(alpha = 0.65f),
                        style = Stroke(width = 2.2f * scale, cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )
                    if (showArrows) {
                        // direction arrow part-way along the stroke (EASY only)
                        val samples = Glyphs.sample(stroke, 40)
                        val atIdx = (samples.size * 0.38f).roundToInt()
                            .coerceIn(1, samples.size - 2)
                        val at = samples[atIdx]
                        val ahead = samples[atIdx + 1]
                        val ang = kotlin.math.atan2(ahead.y - at.y, ahead.x - at.x)
                        val tip = o(at)
                        for (side in listOf(2.6f, -2.6f)) {
                            val a = ang + side
                            drawLine(
                                color,
                                tip,
                                Offset(
                                    tip.x + 4.5f * scale * kotlin.math.cos(a),
                                    tip.y + 4.5f * scale * kotlin.math.sin(a),
                                ),
                                strokeWidth = 1.6f * scale, cap = StrokeCap.Round,
                            )
                        }
                    }
                }
                if (showBadges) {
                    // numbered start badges (non-overlapping; not on HARD)
                    val badges = badgePositions(strokes)
                    val paint = Paint().apply {
                        textAlign = Paint.Align.CENTER
                        isFakeBoldText = true
                    }
                    badges.forEachIndexed { i, pos ->
                        val color = dirColor(Glyphs.direction(strokes[i], i, strokes.size))
                        drawCircle(Color.White, radius = 7f * scale, center = o(pos))
                        drawCircle(color, radius = 7f * scale, center = o(pos),
                            style = Stroke(width = 1.4f * scale))
                        // small dot on the true start point
                        drawCircle(color, radius = 1.6f * scale, center = o(strokes[i].first()))
                        paint.color = android.graphics.Color.rgb(
                            (color.red * 255).roundToInt(),
                            (color.green * 255).roundToInt(),
                            (color.blue * 255).roundToInt(),
                        )
                        paint.textSize = 8.5f * scale
                        drawContext.canvas.nativeCanvas.drawText(
                            (i + 1).toString(), o(pos).x, o(pos).y + 3f * scale, paint,
                        )
                    }
                }
                // demo (magic wand) progress: only the path shows, with no
                // guide star at any difficulty
                if (demoPlaying || demoProgress > 0f) {
                    val totalLen = strokes.sumOf { Glyphs.pathLength(it).toDouble() }.toFloat()
                    var remaining = totalLen * demoProgress
                    for (stroke in strokes) {
                        val len = Glyphs.pathLength(stroke)
                        if (remaining <= 0f) break
                        val frac = min(1f, remaining / len)
                        val pts = Glyphs.sample(stroke, 60)
                        val shown = pts.take(max(2, (pts.size * frac).roundToInt()))
                        drawPath(
                            pathOf(shown), Gold,
                            style = Stroke(width = 4.5f * scale, cap = StrokeCap.Round, join = StrokeJoin.Round),
                        )
                        remaining -= len
                    }
                }
                // child's strokes
                (userStrokes + listOf(currentStroke.toList())).forEach { stroke ->
                    if (stroke.size > 1) {
                        drawPath(
                            pathOf(stroke), SkyDeep.copy(alpha = 0.9f),
                            style = Stroke(width = 4.5f * scale, cap = StrokeCap.Round, join = StrokeJoin.Round),
                        )
                    }
                }
            }
        }

        // ---- Controls ----
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedButton(
                onClick = {
                    if (demoPlaying) {
                        demoPlaying = false
                        demoProgress = 0f
                    } else {
                        demoPlaying = true
                    }
                },
                modifier = Modifier.weight(1f).height(56.dp),
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(2.dp, WoodDark),
            ) {
                Text(
                    if (demoPlaying) {
                        t(lang, "⏹️ Para la varita", "⏹️ Para la varita")
                    } else {
                        t(lang, "🪄 Mira com es fa", "🪄 Mira cómo se hace")
                    },
                    fontSize = 17.sp,
                )
            }
            OutlinedButton(
                onClick = { userStrokes.clear(); currentStroke.clear(); feedback = null },
                modifier = Modifier.weight(1f).height(56.dp),
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(2.dp, WoodDark),
            ) { Text(t(lang, "🧽 Esborra", "🧽 Borrar"), fontSize = 17.sp) }
        }
        Spacer(Modifier.height(10.dp))
        Button(
            onClick = {
                if (finishedStars != null) return@Button // never save twice
                val score = scoreGlyph(strokes, userStrokes)
                val stars = starsForScore(score)
                if (stars == 0) {
                    feedback = when (difficulty) {
                        Difficulty.EASY -> t(
                            lang,
                            "Gairebé! Segueix els números i les fletxes ➤ i torna-ho a provar 💪",
                            "¡Casi! Sigue los números y las flechas ➤ e inténtalo otra vez 💪",
                        )
                        Difficulty.MEDIUM -> t(
                            lang,
                            "Gairebé! Segueix els números en ordre i torna-ho a provar 💪",
                            "¡Casi! Sigue los números en orden e inténtalo otra vez 💪",
                        )
                        Difficulty.HARD -> t(
                            lang,
                            "Gairebé! Recorda l'ordre dels traços i torna-ho a provar 💪",
                            "¡Casi! Recuerda el orden de los trazos e inténtalo otra vez 💪",
                        )
                    }
                } else if (glyphIndex < glyphs.size - 1) {
                    glyphScores += score
                    feedback = null
                    glyphIndex++
                } else {
                    glyphScores += score
                    // Celebration judges this attempt; the stored best is
                    // captured first and never goes down on a weaker repeat.
                    var overall = starsForScore(glyphScores.average().toFloat()).coerceAtLeast(1)
                    if (overall == 3 && glyphScores.any { it < 0.80f }) overall = 2
                    finishedBestBefore = player.starsFor(lang, mission, item, difficulty)
                    finishedNextWasLocked = difficulty.next()?.let {
                        !player.isUnlocked(lang, mission, item, it)
                    } ?: false
                    finishedStars = overall
                    onSave(overall, difficulty)
                }
            },
            enabled = finishedStars == null && userStrokes.isNotEmpty(),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(64.dp),
            shape = RoundedCornerShape(6.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Green, contentColor = Color.White,
            ),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
        ) {
            Text(
                if (glyphIndex < glyphs.size - 1) {
                    t(lang, "Següent lletra ➡️", "Siguiente letra ➡️")
                } else {
                    t(lang, "He acabat! ✅", "¡He terminado! ✅")
                },
                fontSize = 22.sp,
            )
        }
        feedback?.let {
            Text(
                it, fontSize = 18.sp, color = WoodDark, fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(16.dp), textAlign = TextAlign.Center,
            )
        }

        // ---- Kinesteme info panel ----
        if (info != null && mission != Mission.NUMBERS) {
            Card(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                colors = CardDefaults.cardColors(containerColor = ParchmentCard),
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(2.dp, Wood),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            ) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                "${info.emoji} ${baseLetter(glyph)} · ${info.name(lang)}" +
                                    if (info.sound.isNotEmpty()) " · «${info.sound}»" else "",
                                fontSize = 22.sp, fontWeight = FontWeight.Bold,
                            )
                            Text(
                                "✋ " + info.gesture(lang).replaceFirstChar { it.uppercase() } + ".",
                                fontSize = 17.sp,
                            )
                            Text(
                                t(lang, "Exemple: ", "Ejemplo: ") + info.example(lang),
                                fontSize = 17.sp, color = GreenDark, fontWeight = FontWeight.Bold,
                            )
                            Text(
                                t(lang, "Grup: ", "Grupo: ") + groupLabel(lang, info.group),
                                fontSize = 14.sp, color = Color.Gray,
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        // Maps every letter incl. Ç (ca_cedilla) and Ñ (es_enye);
                        // the button disables itself if the MP3 is not bundled yet.
                        SpeakerButton(lang, info.audioAsset(lang))
                    }
                    Spacer(Modifier.height(10.dp))
                    LekNotice(lang)
                }
            }
            // stroke colour legend (two rows, so it never clips on narrow phones)
            val legend = listOf(
                Glyphs.Dir.DOWN to t(lang, "baixa", "baja"),
                Glyphs.Dir.RIGHT to t(lang, "dreta", "derecha"),
                Glyphs.Dir.DIAGONAL to "diagonal",
                Glyphs.Dir.CURVE to t(lang, "corba", "curva"),
                Glyphs.Dir.DETAIL to t(lang, "detall", "detalle"),
            )
            legend.chunked(3).forEach { rowItems ->
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    rowItems.forEach { (dir, label) ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier.size(14.dp).clip(CircleShape)
                                    .background(dirColor(dir)),
                            )
                            Text(" $label", fontSize = 14.sp)
                        }
                    }
                }
            }
        }
        if (mission == Mission.NUMBERS) {
            val n = item.toInt()
            Text(
                "⭐".repeat(n) + if (n == 0) "🚫⭐" else "",
                fontSize = 30.sp, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(16.dp),
            )
        }
    }

    // ---- Celebration: scrollable card with stacked big buttons, so nothing
    // clips on small phones however many options there are ----
    finishedStars?.let { stars ->
        val nextDifficulty = difficulty.next()
        Dialog(onDismissRequest = {}) {
            Card(
                modifier = Modifier.fillMaxWidth().heightIn(max = 600.dp),
                colors = CardDefaults.cardColors(containerColor = ParchmentCard),
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(3.dp, WoodDark),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            ) {
                Column(
                    Modifier.verticalScroll(rememberScrollState()).padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    DragonBadge(Modifier.width(150.dp))
                    Text(
                        t(lang, "🎉 Molt bé, ${player.name}!", "🎉 ¡Muy bien, ${player.name}!"),
                        fontSize = 26.sp, fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                    )
                    Text(starsText(stars), fontSize = 52.sp)
                    if (finishedBestBefore > stars) {
                        Text(
                            t(lang, "La teva millor marca: ", "Tu mejor marca: ") +
                                starsText(finishedBestBefore),
                            fontSize = 16.sp, color = WoodDark,
                            fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                        )
                    }
                    Text(
                        "${shieldIcons(difficulty)} " +
                            t(
                                lang,
                                "Escut ${difficultyLabel(lang, difficulty).lowercase()}",
                                "Escudo ${difficultyLabel(lang, difficulty).lowercase()}",
                            ) + " · $item",
                        fontSize = 18.sp, color = WoodDark, fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                    )
                    Text("🎊 ✨ 🐉 ✨ 🎊", fontSize = 26.sp)
                    if (stars >= 3 && nextDifficulty != null) {
                        if (finishedNextWasLocked) Text(
                            t(
                                lang,
                                "🔓 Has desbloquejat l'escut " +
                                    "${difficultyLabel(lang, nextDifficulty).lowercase()} " +
                                    "d'aquest repte!",
                                "¡🔓 Has desbloqueado el escudo " +
                                    "${difficultyLabel(lang, nextDifficulty).lowercase()} " +
                                    "de este reto!",
                            ),
                            fontSize = 18.sp, fontWeight = FontWeight.Bold,
                            color = GreenDark, textAlign = TextAlign.Center,
                        )
                        Button(
                            onClick = {
                                difficulty = nextDifficulty
                                lockedHint = null
                                session++
                            },
                            modifier = Modifier.fillMaxWidth().height(60.dp),
                            shape = RoundedCornerShape(6.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Gold, contentColor = Ink,
                            ),
                            border = BorderStroke(2.dp, WoodDark),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                        ) {
                            Text(
                                "${shieldIcons(nextDifficulty)} " + t(
                                    lang,
                                    "Prova l'escut ${difficultyLabel(lang, nextDifficulty).lowercase()} ➡️",
                                    "Prueba el escudo ${difficultyLabel(lang, nextDifficulty).lowercase()} ➡️",
                                ),
                                fontSize = 19.sp, fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                    if (stars >= 3 && nextDifficulty == null) {
                        Text(
                            t(
                                lang,
                                "🏆 Escut més difícil completat amb ⭐⭐⭐!",
                                "¡🏆 Escudo más difícil completado con ⭐⭐⭐!",
                            ),
                            fontSize = 18.sp, fontWeight = FontWeight.Bold,
                            color = GreenDark, textAlign = TextAlign.Center,
                        )
                    }
                    if (nextItem != null) {
                        Button(
                            onClick = {
                                // Keep this shield on the next challenge when it
                                // is open there; otherwise its hardest open one.
                                val nextLevel =
                                    if (player.isUnlocked(lang, mission, nextItem, difficulty)) {
                                        difficulty
                                    } else {
                                        player.highestUnlocked(lang, mission, nextItem)
                                    }
                                onNext(nextItem, nextLevel)
                            },
                            modifier = Modifier.fillMaxWidth().height(60.dp),
                            shape = RoundedCornerShape(6.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Green, contentColor = Color.White,
                            ),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                        ) {
                            Text(
                                t(lang, "Següent repte ➡️", "Siguiente reto ➡️"),
                                fontSize = 20.sp, fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = { session++ },
                        modifier = Modifier.fillMaxWidth().height(56.dp),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(2.dp, WoodDark),
                    ) {
                        Text(
                            t(lang, "🔁 Torna-ho a fer", "🔁 Hazlo otra vez"),
                            fontSize = 18.sp,
                        )
                    }
                    TextButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            t(lang, "Torna a les missions", "Volver a las misiones"),
                            fontSize = 17.sp,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryScreen(lang: Lang, player: Player, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        TopBar(t(lang, "📜 La meva història ➤", "📜 Mi historia ➤"), onBack)
        Column(
            Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text("${player.avatar} ${player.name}", fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Text(
                "Català: ⭐ ${player.totalStars(Lang.CA)} · Español: ⭐ ${player.totalStars(Lang.ES)}",
                fontSize = 17.sp,
            )
            // Stars per shield level in the current language.
            Difficulty.entries.forEach { difficulty ->
                Text(
                    "${shieldIcons(difficulty)} ${difficultyLabel(lang, difficulty)}: " +
                        "⭐ ${player.totalStars(lang, difficulty)}",
                    fontSize = 16.sp, color = WoodDark, fontWeight = FontWeight.Bold,
                )
            }
            Spacer(Modifier.height(4.dp))
            Mission.entries.forEach { mission ->
                val prefix = "${lang.code}:${mission.name}:"
                val done = player.progress.keys
                    .filter { it.startsWith(prefix) }
                    .map { it.removePrefix(prefix).substringBeforeLast(":") }
                    .distinct().size
                val stars = player.progress.entries
                    .filter { it.key.startsWith(prefix) }
                    .sumOf { it.value }
                Text(
                    "${missionEmoji(mission)} ${missionLabel(lang, mission)}: " +
                        "$done · ⭐ $stars",
                    fontSize = 15.sp, color = Color.Gray,
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        if (player.attempts.isEmpty()) {
            Text(
                t(lang, "Encara no hi ha reptes. A jugar! 🐉", "Todavía no hay retos. ¡A jugar! 🐉"),
                modifier = Modifier.padding(16.dp), fontSize = 18.sp,
            )
        }
        LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            items(player.attempts.reversed().take(100)) { a ->
                val date = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
                    .format(Date(a.epochMs))
                val attemptMission = Mission.entries.firstOrNull { it.name == a.mission }
                val attemptLang = if (a.lang == Lang.ES.code) Lang.ES else Lang.CA
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            a.item, fontSize = 22.sp, fontWeight = FontWeight.Bold,
                        )
                        Text(
                            (attemptMission?.let {
                                "${missionEmoji(it)} ${missionLabel(lang, it)} · "
                            } ?: "") +
                                "${shieldIcons(a.difficulty)} " +
                                "${difficultyLabel(lang, a.difficulty)} · " +
                                if (attemptLang == Lang.CA) "Català" else "Español",
                            fontSize = 13.sp, color = WoodDark,
                        )
                    }
                    Text(starsText(a.stars), fontSize = 16.sp, color = Color(0xFFB26A00))
                    Spacer(Modifier.size(10.dp))
                    Text(date, fontSize = 13.sp, color = Color.Gray)
                }
            }
        }
    }
}

@Composable
private fun AboutScreen(lang: Lang, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        TopBar(t(lang, "ℹ️ Sobre l'app", "ℹ️ Sobre la app"), onBack)
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            GuildScene(Modifier.fillMaxWidth().height(100.dp))
            Text(APP_NAME, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = GreenDark)
            Text(
                t(
                    lang,
                    "App infantil de traçat de lletres, números i paraules en català i espanyol, sense internet ni comptes: els perfils i el progrés es guarden només en aquest dispositiu.",
                    "App infantil de trazado de letras, números y palabras en catalán y español, sin internet ni cuentas: los perfiles y el progreso se guardan solo en este dispositivo.",
                ),
                fontSize = 16.sp,
            )
            Text(
                t(
                    lang,
                    "🛡️ Dificultat: l'escut fàcil té números i fletxes; el mitjà, números sense fletxes; el difícil, ni números ni fletxes. Sense estrella guia en jugar: el traçat és lliure i es jutja l'ordre i la direcció. Cada escut guarda la millor marca, s'obre amb ⭐⭐⭐ a l'escut anterior del mateix repte i l'historial guarda cada intent.",
                    "🛡️ Dificultad: el escudo fácil tiene números y flechas; el medio, números sin flechas; el difícil, ni números ni flechas. Sin estrella guía al jugar: el trazado es libre y se juzgan el orden y la dirección. Cada escudo guarda la mejor marca, se abre con ⭐⭐⭐ en el escudo anterior del mismo reto y el historial guarda cada intento.",
                ),
                fontSize = 16.sp,
            )
            Text(
                t(
                    lang,
                    "Mètode LEK: els gestos són una adaptació inspirada en els principis públics del mètode LEK (Lectura y escritura por kinestemas), no els gestos oficials exactes de la seva guia impresa.",
                    "Método LEK: los gestos son una adaptación inspirada en los principios públicos del método LEK (Lectura y escritura por kinestemas), no los gestos oficiales exactos de su guía impresa.",
                ),
                fontSize = 16.sp,
            )
            Text(
                t(
                    lang,
                    "Veu en català: audiodescripcions generades amb Matxa-TTS v2 (Barcelona Supercomputing Center / Projecte Aina), veu balear femenina. Matxa és d'ús no comercial: aquests àudios no estan coberts per la llicència del codi i cal substituir-los per a un ús comercial.",
                    "Voz en catalán: audiodescripciones generadas con Matxa-TTS v2 (Barcelona Supercomputing Center / Projecte Aina), voz balear femenina. Matxa es de uso no comercial: estos audios no están cubiertos por la licencia del código y deben sustituirse para un uso comercial.",
                ),
                fontSize = 16.sp,
            )
            Text(
                t(
                    lang,
                    "Codi obert amb llicència MIT. Vegeu LICENSE i NOTICE al repositori.",
                    "Código abierto con licencia MIT. Véase LICENSE y NOTICE en el repositorio.",
                ),
                fontSize = 16.sp,
            )
        }
    }
}
