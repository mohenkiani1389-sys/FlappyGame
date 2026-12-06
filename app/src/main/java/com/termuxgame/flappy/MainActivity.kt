package com.termuxgame.flappy

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.random.Random

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme {
                MainGameApp()
            }
        }
    }
}

enum class Screen { MENU, PLAYING, SHOP, SETTINGS, GAME_OVER }
data class Pipe(val x: Float, val gapCenterY: Float, val scored: Boolean = false)
data class Coin(val x: Float, val y: Float, val collected: Boolean = false)

// فیلد imageRes اضافه شد. اگر عکسی نباشه null می‌مونه و از رنگ استفاده می‌کنه
data class CharacterItem(val id: String, val name: String, val price: Int, val color: Color, val imageRes: Int? = null)

val characters = listOf(
    CharacterItem("classic", "Classic Bird", 0, Color(0xFFFFD700), R.drawable.bird_classic),
    CharacterItem("ninja", "Ninja Bird", 50, Color(0xFF424242), null),
    CharacterItem("robot", "Robot Bird", 150, Color(0xFF00BCD4), null)
)

@Composable
fun MainGameApp() {
    var currentScreen by remember { mutableStateOf(Screen.MENU) }
    var totalCoins by remember { mutableIntStateOf(0) }
    var highScore by remember { mutableIntStateOf(0) }
    var soundEnabled by remember { mutableStateOf(true) }
    var musicEnabled by remember { mutableStateOf(true) }
    var selectedCharId by remember { mutableStateOf("classic") }
    val unlockedChars = remember { mutableStateListOf("classic") }

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(Color(0xFF1E1E1E))) {
        val screenWidth = constraints.maxWidth.toFloat()
        val screenHeight = constraints.maxHeight.toFloat()

        when (currentScreen) {
            Screen.MENU -> MenuScreen(
                totalCoins = totalCoins,
                onPlay = { currentScreen = Screen.PLAYING },
                onShop = { currentScreen = Screen.SHOP },
                onSettings = { currentScreen = Screen.SETTINGS }
            )
            Screen.SHOP -> ShopScreen(
                totalCoins = totalCoins,
                unlockedChars = unlockedChars,
                selectedCharId = selectedCharId,
                onBuy = { char ->
                    if (totalCoins >= char.price && !unlockedChars.contains(char.id)) {
                        totalCoins -= char.price
                        unlockedChars.add(char.id)
                        selectedCharId = char.id
                    } else if (unlockedChars.contains(char.id)) {
                        selectedCharId = char.id
                    }
                },
                onBack = { currentScreen = Screen.MENU }
            )
            Screen.SETTINGS -> SettingsScreen(
                soundEnabled = soundEnabled,
                musicEnabled = musicEnabled,
                onToggleSound = { soundEnabled = !soundEnabled },
                onToggleMusic = { musicEnabled = !musicEnabled },
                onBack = { currentScreen = Screen.MENU }
            )
            Screen.PLAYING, Screen.GAME_OVER -> GamePlayScreen(
                screenWidth = screenWidth,
                screenHeight = screenHeight,
                selectedChar = characters.find { it.id == selectedCharId } ?: characters[0],
                onGameOver = { score, coinsCollected ->
                    totalCoins += coinsCollected
                    if (score > highScore) highScore = score
                    currentScreen = Screen.GAME_OVER
                },
                onRestart = { currentScreen = Screen.PLAYING },
                onMenu = { currentScreen = Screen.MENU }
            )
        }
    }
}

@Composable
fun MenuScreen(totalCoins: Int, onPlay: () -> Unit, onShop: () -> Unit, onSettings: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text("FLAPPY BIRD", fontSize = 56.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
        Spacer(Modifier.height(20.dp))
        Text("🪙 $totalCoins", fontSize = 32.sp, color = Color.Yellow)
        Spacer(Modifier.height(50.dp))
        Button(onClick = onPlay, modifier = Modifier.width(200.dp).height(60.dp), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50))) { Text("PLAY", fontSize = 24.sp, fontWeight = FontWeight.Bold) }
        Spacer(Modifier.height(16.dp))
        Button(onClick = onShop, modifier = Modifier.width(200.dp).height(60.dp), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF9800))) { Text("SHOP 🛒", fontSize = 24.sp, fontWeight = FontWeight.Bold) }
        Spacer(Modifier.height(16.dp))
        Button(onClick = onSettings, modifier = Modifier.width(200.dp).height(60.dp), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2196F3))) { Text("SETTINGS ⚙️", fontSize = 24.sp, fontWeight = FontWeight.Bold) }
    }
}

@Composable
fun ShopScreen(totalCoins: Int, unlockedChars: List<String>, selectedCharId: String, onBuy: (CharacterItem) -> Unit, onBack: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("SHOP", fontSize = 40.sp, fontWeight = FontWeight.Bold, color = Color.White)
            Text("🪙 $totalCoins", fontSize = 30.sp, color = Color.Yellow)
        }
        Spacer(Modifier.height(30.dp))
        characters.forEach { char ->
            val isUnlocked = unlockedChars.contains(char.id)
            val isSelected = selectedCharId == char.id
            Card(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), colors = CardDefaults.cardColors(containerColor = if(isSelected) Color(0xFF4CAF50) else Color(0xFF333333))) {
                Row(modifier = Modifier.padding(16.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(char.name, fontSize = 24.sp, color = Color.White)
                    Button(onClick = { onBuy(char) }, enabled = !isSelected) {
                        Text(text = if (isSelected) "SELECTED" else if (isUnlocked) "SELECT" else "BUY (${char.price} 🪙)", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        Spacer(Modifier.weight(1f))
        Button(onClick = onBack, modifier = Modifier.fillMaxWidth().height(50.dp)) { Text("BACK TO MENU", fontSize = 20.sp) }
    }
}

@Composable
fun SettingsScreen(soundEnabled: Boolean, musicEnabled: Boolean, onToggleSound: () -> Unit, onToggleMusic: () -> Unit, onBack: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("SETTINGS", fontSize = 40.sp, fontWeight = FontWeight.Bold, color = Color.White)
        Spacer(Modifier.height(40.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Game Sounds", fontSize = 24.sp, color = Color.White)
            Switch(checked = soundEnabled, onCheckedChange = { onToggleSound() })
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Music", fontSize = 24.sp, color = Color.White)
            Switch(checked = musicEnabled, onCheckedChange = { onToggleMusic() })
        }
        Spacer(Modifier.weight(1f))
        Button(onClick = onBack, modifier = Modifier.fillMaxWidth().height(50.dp)) { Text("BACK TO MENU", fontSize = 20.sp) }
    }
}

@Composable
fun GamePlayScreen(
    screenWidth: Float,
    screenHeight: Float,
    selectedChar: CharacterItem,
    onGameOver: (Int, Int) -> Unit,
    onRestart: () -> Unit,
    onMenu: () -> Unit
) {
    var birdY by remember { mutableFloatStateOf(screenHeight / 2f) }
    var velocity by remember { mutableFloatStateOf(0f) }
    var pipes by remember { mutableStateOf(listOf<Pipe>()) }
    var coins by remember { mutableStateOf(listOf<Coin>()) }
    var score by remember { mutableIntStateOf(0) }
    var coinCount by remember { mutableIntStateOf(0) }
    var started by remember { mutableStateOf(false) }
    var isGameOver by remember { mutableStateOf(false) }
    var tick by remember { mutableIntStateOf(0) }

    val gravity = 1f
    val jumpForce = -18f
    val pipeSpeed = 12f
    val pipeWidth = 160f
    val birdRadius = 45f
    val birdX = screenWidth * 0.25f
    val groundHeight = 150f

    val pipeGap = (screenHeight * 0.4f).coerceIn(450f, 650f)
    val minGapY = pipeGap / 2f + 80f
    val maxGapY = screenHeight - groundHeight - pipeGap / 2f - 80f
    val maxDeltaY = 300f

    val season = (score / 10) % 3
    val bgColors = when(season) {
        0 -> listOf(Color(0xFF4facfe), Color(0xFF00f2fe))
        1 -> listOf(Color(0xFFFF7E5F), Color(0xFFFEB47B))
        else -> listOf(Color(0xFF141E30), Color(0xFF243B55))
    }
    val groundColor = when(season) {
        0 -> Color(0xFFDEB887)
        1 -> Color(0xFFD35400)
        else -> Color(0xFF2C3E50)
    }

    // لود کردن عکس پرنده در صورت وجود
    val birdImage = if (selectedChar.imageRes != null) {
        ImageBitmap.imageResource(id = selectedChar.imageRes)
    } else null

    LaunchedEffect(started, isGameOver) {
        if (!started || isGameOver) return@LaunchedEffect
        while (true) {
            delay(16)
            tick++
            velocity += gravity
            birdY += velocity

            if (pipes.isEmpty() || pipes.last().x < screenWidth - 700f) {
                val prevY = if (pipes.isEmpty()) screenHeight / 2f else pipes.last().gapCenterY
                val randomDelta = (Random.nextFloat() * 2f - 1f) * maxDeltaY
                val targetY = (prevY + randomDelta).coerceIn(minGapY, maxGapY)
                pipes = pipes + Pipe(x = screenWidth, gapCenterY = targetY)
                coins = coins + Coin(x = screenWidth + pipeWidth / 2f, y = targetY)
            }

            pipes = pipes.map { p ->
                val newX = p.x - pipeSpeed
                var newScored = p.scored
                if (!newScored && newX + pipeWidth < birdX) { score++; newScored = true }
                p.copy(x = newX, scored = newScored)
            }.filter { it.x + pipeWidth > 0 }

            coins = coins.map { c ->
                if (!c.collected) {
                    val newX = c.x - pipeSpeed
                    val dx = birdX - newX
                    val dy = birdY - c.y
                    if (dx * dx + dy * dy < (birdRadius + 30f) * (birdRadius + 30f)) {
                        coinCount++
                        c.copy(x = newX, collected = true)
                    } else c.copy(x = newX)
                } else c.copy(x = c.x - pipeSpeed)
            }.filter { it.x > -100 }

            for (p in pipes) {
                val gapTop = p.gapCenterY - pipeGap / 2f
                val gapBottom = p.gapCenterY + pipeGap / 2f
                if (birdX + birdRadius - 10f > p.x && birdX - birdRadius + 10f < p.x + pipeWidth) {
                    if (birdY - birdRadius + 10f < gapTop || birdY + birdRadius - 10f > gapBottom) {
                        isGameOver = true; onGameOver(score, coinCount)
                    }
                }
            }
            if (birdY + birdRadius > screenHeight - groundHeight || birdY - birdRadius < 0) {
                isGameOver = true; onGameOver(score, coinCount)
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(bgColors)).pointerInput(started, isGameOver) { detectTapGestures { if (!isGameOver) { started = true; velocity = jumpForce } } }) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            for (p in pipes) {
                val gapTop = p.gapCenterY - pipeGap / 2f
                val gapBottom = p.gapCenterY + pipeGap / 2f
                drawRect(Color(0xFF2E7D32), Offset(p.x, 0f), Size(pipeWidth, gapTop))
                drawRect(Color(0xFF4CAF50), Offset(p.x + 10f, 0f), Size(pipeWidth - 20f, gapTop))
                drawRect(Color(0xFF1B5E20), Offset(p.x - 10f, gapTop - 40f), Size(pipeWidth + 20f, 40f))
                drawRect(Color(0xFF2E7D32), Offset(p.x, gapBottom), Size(pipeWidth, screenHeight - gapBottom))
                drawRect(Color(0xFF4CAF50), Offset(p.x + 10f, gapBottom), Size(pipeWidth - 20f, screenHeight - gapBottom))
                drawRect(Color(0xFF1B5E20), Offset(p.x - 10f, gapBottom), Size(pipeWidth + 20f, 40f))
            }

            for (c in coins) {
                if (!c.collected) {
                    val scaleX = abs(cos((tick + c.x) * 0.02f))
                    val coinRadius = 30f
                    val coinWidth = coinRadius * 2 * scaleX
                    drawOval(Color(0xFFFFA000), Offset(c.x - coinWidth/2f + 5f, c.y - coinRadius + 5f), Size(coinWidth, coinRadius * 2))
                    drawOval(Color(0xFFFFD700), Offset(c.x - coinWidth/2f, c.y - coinRadius), Size(coinWidth, coinRadius * 2))
                    drawOval(Color(0xFFFF8F00), Offset(c.x - coinWidth/2f, c.y - coinRadius), Size(coinWidth, coinRadius * 2), style = Stroke(4f))
                    if (scaleX > 0.5f) drawCircle(Color.White.copy(alpha = 0.6f), 5f, Offset(c.x - coinWidth/4f, c.y - coinRadius/2f))
                }
            }

            drawRect(groundColor, Offset(0f, screenHeight - groundHeight), Size(screenWidth, groundHeight))
            drawRect(groundColor.copy(alpha = 0.5f), Offset(0f, screenHeight - groundHeight), Size(screenWidth, 15f))

            val rotation = min(90f, velocity * 4f).coerceIn(-90f, 90f)
            rotate(rotation, pivot = Offset(birdX, birdY)) {
                // اگر عکس وجود داشت، عکس رو بکش. در غیر این صورت دایره رنگی بکش
                if (birdImage != null) {
                    drawImage(
                        image = birdImage,
                        srcOffset = IntOffset.Zero,
                        srcSize = IntSize(birdImage.width, birdImage.height),
                        dstOffset = IntOffset((birdX - birdRadius).toInt(), (birdY - birdRadius).toInt()),
                        dstSize = IntSize((birdRadius * 2).toInt(), (birdRadius * 2).toInt())
                    )
                } else {
                    drawCircle(selectedChar.color, birdRadius, Offset(birdX, birdY))
                    drawCircle(selectedChar.color.copy(alpha = 0.7f), birdRadius, Offset(birdX - 5f, birdY - 5f), style = Stroke(8f))
                    val wingOffset = if (velocity < 0) -15f else 10f
                    drawCircle(Color.White, 20f, Offset(birdX - 10f, birdY + wingOffset))
                    drawCircle(Color.Black, 8f, Offset(birdX + 15f, birdY - 15f))
                    drawCircle(Color.White, 3f, Offset(birdX + 17f, birdY - 17f))
                    val path = Path().apply {
                        moveTo(birdX + birdRadius - 5f, birdY - 5f)
                        lineTo(birdX + birdRadius + 25f, birdY + 5f)
                        lineTo(birdX + birdRadius - 5f, birdY + 15f)
                        close()
                    }
                    drawPath(path, Color(0xFFFF5722))
                }
            }
        }

        Row(modifier = Modifier.align(Alignment.TopCenter).padding(top = 60.dp, start = 20.dp, end = 20.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("🪙 $coinCount", fontSize = 40.sp, fontWeight = FontWeight.ExtraBold, color = Color.Yellow)
            Text("$score", fontSize = 60.sp, fontWeight = FontWeight.ExtraBold, color = Color.White.copy(alpha = 0.9f))
        }
        
        if (isGameOver) {
            Box(modifier = Modifier.align(Alignment.Center).clip(RoundedCornerShape(24.dp)).background(Color.Black.copy(alpha = 0.8f)).padding(32.dp)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("GAME OVER", fontSize = 40.sp, fontWeight = FontWeight.Bold, color = Color.Red)
                    Spacer(Modifier.height(16.dp))
                    Text("Score: $score", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    Text("Coins Collected: $coinCount", fontSize = 24.sp, color = Color.Yellow)
                    Spacer(Modifier.height(24.dp))
                    Button(onClick = onRestart, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50))) { Text("RETRY") }
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = onMenu, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2196F3))) { Text("MENU") }
                }
            }
        }
    }
}
