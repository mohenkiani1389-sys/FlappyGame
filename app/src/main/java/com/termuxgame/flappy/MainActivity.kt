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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme {
                FlappyApp()
            }
        }
    }
}

enum class GameState { MENU, PLAYING, GAME_OVER }
data class Pipe(val x: Float, val gapCenterY: Float, val scored: Boolean = false)
data class Coin(val x: Float, val y: Float, val collected: Boolean = false)

@Composable
fun FlappyApp() {
    var gameState by remember { mutableStateOf(GameState.MENU) }
    var finalScore by remember { mutableIntStateOf(0) }
    var finalCoins by remember { mutableIntStateOf(0) }
    var highScore by remember { mutableIntStateOf(0) }
    var highCoins by remember { mutableIntStateOf(0) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF4facfe), Color(0xFF00f2fe))))
    ) {
        val screenWidth = constraints.maxWidth.toFloat()
        val screenHeight = constraints.maxHeight.toFloat()

        if (gameState == GameState.PLAYING || gameState == GameState.GAME_OVER) {
            GamePlayScreen(
                screenWidth = screenWidth,
                screenHeight = screenHeight,
                onGameOver = { s, c ->
                    finalScore = s
                    finalCoins = c
                    if (s > highScore) highScore = s
                    if (c > highCoins) highCoins = c
                    gameState = GameState.GAME_OVER
                }
            )
        }

        // منوی اصلی
        if (gameState == GameState.MENU) {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("FLAPPY BIRD", fontSize = 56.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                Spacer(Modifier.height(40.dp))
                Button(
                    onClick = { gameState = GameState.PLAYING },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF9800)),
                    shape = RoundedCornerShape(30.dp),
                    modifier = Modifier.width(200.dp).height(60.dp)
                ) {
                    Text("START GAME", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // منوی باخت
        if (gameState == GameState.GAME_OVER) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color.Black.copy(alpha = 0.8f))
                    .padding(32.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("GAME OVER", fontSize = 40.sp, fontWeight = FontWeight.Bold, color = Color.Red)
                    Spacer(Modifier.height(24.dp))
                    Text("Score: $finalScore", fontSize = 32.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    Text("Best Score: $highScore", fontSize = 24.sp, color = Color(0xFFFFD700))
                    Spacer(Modifier.height(16.dp))
                    Text("🪙 Coins: $finalCoins", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Color.Yellow)
                    Text("Best Coins: $highCoins", fontSize = 20.sp, color = Color(0xFFFFD700))
                    Spacer(Modifier.height(32.dp))
                    Button(
                        onClick = { gameState = GameState.MENU },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50)),
                        shape = RoundedCornerShape(30.dp)
                    ) {
                        Text("PLAY AGAIN", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun GamePlayScreen(
    screenWidth: Float,
    screenHeight: Float,
    onGameOver: (Int, Int) -> Unit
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
    var bgOffset by remember { mutableFloatStateOf(0f) }

    val gravity = 1f
    val jumpForce = -18f
    val pipeSpeed = 12f
    val pipeWidth = 160f
    val birdRadius = 45f
    val birdX = screenWidth * 0.25f
    val groundHeight = 150f

    // تنظیمات ارتفاع امن
    val pipeGap = (screenHeight * 0.4f).coerceIn(450f, 650f)
    val minGapY = pipeGap / 2f + 80f
    val maxGapY = screenHeight - groundHeight - pipeGap / 2f - 80f
    val maxDeltaY = 350f // حداکثر اختلاف ارتفاع مجاز بین دو لوله

    LaunchedEffect(started, isGameOver) {
        if (!started || isGameOver) return@LaunchedEffect
        while (true) {
            delay(16)
            tick++
            bgOffset -= 2f
            if (bgOffset < -screenWidth) bgOffset = 0f

            velocity += gravity
            birdY += velocity

            // ساخت لوله و سکه جدید
            if (pipes.isEmpty() || pipes.last().x < screenWidth - 700f) {
                val prevY = if (pipes.isEmpty()) screenHeight / 2f else pipes.last().gapCenterY
                // محاسبه ارتفاع جدید بر اساس ارتفاع قبلی (جلوگیری از غیرممکن شدن)
                val randomDelta = (Random.nextFloat() * 2f - 1f) * maxDeltaY
                val targetY = (prevY + randomDelta).coerceIn(minGapY, maxGapY)
                
                pipes = pipes + Pipe(x = screenWidth, gapCenterY = targetY)
                // سکه دقیقاً وسط فاصله (Gap) لوله قرار می‌گیره
                coins = coins + Coin(x = screenWidth + pipeWidth / 2f, y = targetY)
            }

            // آپدیت لوله‌ها
            val newPipes = pipes.map { pipe ->
                val newX = pipe.x - pipeSpeed
                var newScored = pipe.scored
                if (!newScored && newX + pipeWidth < birdX) {
                    score++
                    newScored = true
                }
                pipe.copy(x = newX, scored = newScored)
            }.filter { it.x + pipeWidth > 0 }
            pipes = newPipes

            // آپدیت سکه‌ها و تشخیص برخورد
            coins = coins.map { coin ->
                if (!coin.collected) {
                    val newX = coin.x - pipeSpeed
                    // فرمول فاصله دو نقطه (بدون رادیکال برای سرعت)
                    val dx = birdX - newX
                    val dy = birdY - coin.y
                    if (dx * dx + dy * dy < (birdRadius + 30f) * (birdRadius + 30f)) {
                        coinCount++
                        coin.copy(x = newX, collected = true)
                    } else {
                        coin.copy(x = newX)
                    }
                } else {
                    coin.copy(x = coin.x - pipeSpeed)
                }
            }.filter { it.x > -100 }

            // تشخیص برخورد با لوله‌ها
            for (pipe in pipes) {
                val gapTop = pipe.gapCenterY - pipeGap / 2f
                val gapBottom = pipe.gapCenterY + pipeGap / 2f
                if (birdX + birdRadius - 10f > pipe.x && birdX - birdRadius + 10f < pipe.x + pipeWidth) {
                    if (birdY - birdRadius + 10f < gapTop || birdY + birdRadius - 10f > gapBottom) {
                        isGameOver = true
                        onGameOver(score, coinCount)
                    }
                }
            }

            if (birdY + birdRadius > screenHeight - groundHeight || birdY - birdRadius < 0) {
                isGameOver = true
                onGameOver(score, coinCount)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(started, isGameOver) {
                detectTapGestures {
                    if (!isGameOver) {
                        started = true
                        velocity = jumpForce
                    }
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // ابرها
            drawCircle(Color.White.copy(alpha = 0.4f), 60f, Offset(bgOffset + 100f, 150f))
            drawCircle(Color.White.copy(alpha = 0.4f), 80f, Offset(bgOffset + screenWidth * 0.6f, 250f))
            drawCircle(Color.White.copy(alpha = 0.4f), 50f, Offset(bgOffset + screenWidth * 0.8f, 100f))

            // لوله‌ها
            for (pipe in pipes) {
                val gapTop = pipe.gapCenterY - pipeGap / 2f
                val gapBottom = pipe.gapCenterY + pipeGap / 2f
                
                drawRect(Color(0xFF2E7D32), Offset(pipe.x, 0f), Size(pipeWidth, gapTop))
                drawRect(Color(0xFF4CAF50), Offset(pipe.x + 10f, 0f), Size(pipeWidth - 20f, gapTop))
                drawRect(Color(0xFF1B5E20), Offset(pipe.x - 10f, gapTop - 40f), Size(pipeWidth + 20f, 40f))
                
                drawRect(Color(0xFF2E7D32), Offset(pipe.x, gapBottom), Size(pipeWidth, screenHeight - gapBottom))
                drawRect(Color(0xFF4CAF50), Offset(pipe.x + 10f, gapBottom), Size(pipeWidth - 20f, screenHeight - gapBottom))
                drawRect(Color(0xFF1B5E20), Offset(pipe.x - 10f, gapBottom), Size(pipeWidth + 20f, 40f))
            }

            // سکه‌ها (با انیمیشن چرخش)
            for (coin in coins) {
                if (!coin.collected) {
                    val scaleX = abs(sin((tick + coin.x) * 0.05f)) // انیمیشن چرخش
                    val coinRadius = 30f
                    
                    // بدنه سکه
                    drawOval(
                        color = Color(0xFFFFD700),
                        topLeft = Offset(coin.x - (coinRadius * scaleX), coin.y - coinRadius),
                        size = Size(coinRadius * 2 * scaleX, coinRadius * 2)
                    )
                    // حاشیه سکه
                    drawOval(
                        color = Color(0xFFFFA000),
                        topLeft = Offset(coin.x - (coinRadius * scaleX), coin.y - coinRadius),
                        size = Size(coinRadius * 2 * scaleX, coinRadius * 2),
                        style = Stroke(width = 4f)
                    )
                }
            }

            // زمین
            drawRect(Color(0xFFDEB887), Offset(0f, screenHeight - groundHeight), Size(screenWidth, groundHeight))
            drawRect(Color(0xFF8B4513), Offset(0f, screenHeight - groundHeight), Size(screenWidth, 15f))

            // پرنده
            val rotation = min(90f, velocity * 4f).coerceIn(-90f, 90f)
            rotate(rotation, pivot = Offset(birdX, birdY)) {
                drawCircle(Color(0xFFFFD700), birdRadius, Offset(birdX, birdY))
                drawCircle(Color(0xFFFFA000), birdRadius, Offset(birdX - 5f, birdY - 5f), style = Stroke(8f))
                
                // بال زدن پرنده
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

        // نمایش امتیاز و سکه‌ها در بالای صفحه
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 60.dp, start = 20.dp, end = 20.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "🪙 $coinCount",
                fontSize = 40.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color.Yellow
            )
            Text(
                text = score.toString(),
                fontSize = 60.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White.copy(alpha = 0.9f)
            )
        }
    }
}
