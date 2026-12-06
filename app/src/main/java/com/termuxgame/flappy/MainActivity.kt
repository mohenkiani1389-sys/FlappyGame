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
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.min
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

@Composable
fun FlappyApp() {
    var gameState by remember { mutableStateOf(GameState.MENU) }
    var score by remember { mutableIntStateOf(0) }
    var highScore by remember { mutableIntStateOf(0) }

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
                onGameOver = { finalScore ->
                    score = finalScore
                    if (finalScore > highScore) highScore = finalScore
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
                Text(
                    text = "FLAPPY BIRD",
                    fontSize = 56.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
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
                    .background(Color.Black.copy(alpha = 0.7f))
                    .padding(32.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("GAME OVER", fontSize = 40.sp, fontWeight = FontWeight.Bold, color = Color.Red)
                    Spacer(Modifier.height(24.dp))
                    Text("Score: $score", fontSize = 32.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    Text("Best: $highScore", fontSize = 24.sp, color = Color(0xFFFFD700))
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
    onGameOver: (Int) -> Unit
) {
    var birdY by remember { mutableFloatStateOf(screenHeight / 2f) }
    var velocity by remember { mutableFloatStateOf(0f) }
    var pipes by remember { mutableStateOf(listOf<Pipe>()) }
    var score by remember { mutableIntStateOf(0) }
    var started by remember { mutableStateOf(false) }
    var isGameOver by remember { mutableStateOf(false) }
    
    // انیمیشن پس‌زمینه
    var bgOffset by remember { mutableFloatStateOf(0f) }

    val gravity = 1f
    val jumpForce = -18f
    val pipeSpeed = 12f
    val pipeWidth = 160f
    val birdRadius = 45f
    val birdX = screenWidth * 0.25f
    val groundHeight = 150f

    // محاسبه فاصله لوله‌ها بر اساس ارتفاع صفحه (تضمین عبور)
    val pipeGap = (screenHeight * 0.35f).coerceIn(400f, 600f)
    val minGapY = pipeGap / 2f + 80f
    val maxGapY = screenHeight - groundHeight - pipeGap / 2f - 80f

    LaunchedEffect(started, isGameOver) {
        if (!started || isGameOver) return@LaunchedEffect
        while (true) {
            delay(16)
            bgOffset -= 2f
            if (bgOffset < -screenWidth) bgOffset = 0f

            velocity += gravity
            birdY += velocity

            // ساخت لوله
            if (pipes.isEmpty() || pipes.last().x < screenWidth - 700f) {
                val randomY = if (maxGapY > minGapY) {
                    Random.nextFloat() * (maxGapY - minGapY) + minGapY
                } else screenHeight / 2f
                pipes = pipes + Pipe(x = screenWidth, gapCenterY = randomY)
            }

            // حرکت لوله‌ها و امتیاز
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

            // برخورد
            for (pipe in pipes) {
                val gapTop = pipe.gapCenterY - pipeGap / 2f
                val gapBottom = pipe.gapCenterY + pipeGap / 2f
                if (birdX + birdRadius - 10f > pipe.x && birdX - birdRadius + 10f < pipe.x + pipeWidth) {
                    if (birdY - birdRadius + 10f < gapTop || birdY + birdRadius - 10f > gapBottom) {
                        isGameOver = true
                        onGameOver(score)
                    }
                }
            }

            if (birdY + birdRadius > screenHeight - groundHeight || birdY - birdRadius < 0) {
                isGameOver = true
                onGameOver(score)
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
            // ابرها (پس‌زمینه متحرک)
            drawCircle(Color.White.copy(alpha = 0.4f), 60f, Offset(bgOffset + 100f, 150f))
            drawCircle(Color.White.copy(alpha = 0.4f), 80f, Offset(bgOffset + screenWidth * 0.6f, 250f))
            drawCircle(Color.White.copy(alpha = 0.4f), 50f, Offset(bgOffset + screenWidth * 0.8f, 100f))

            // لوله‌ها
            for (pipe in pipes) {
                val gapTop = pipe.gapCenterY - pipeGap / 2f
                val gapBottom = pipe.gapCenterY + pipeGap / 2f
                
                // بدنه لوله بالا
                drawRect(Color(0xFF2E7D32), Offset(pipe.x, 0f), Size(pipeWidth, gapTop))
                drawRect(Color(0xFF4CAF50), Offset(pipe.x + 10f, 0f), Size(pipeWidth - 20f, gapTop))
                // درپوش بالا
                drawRect(Color(0xFF1B5E20), Offset(pipe.x - 10f, gapTop - 40f), Size(pipeWidth + 20f, 40f))
                drawRect(Color(0xFF388E3C), Offset(pipe.x, gapTop - 35f), Size(pipeWidth, 30f))

                // بدنه لوله پایین
                drawRect(Color(0xFF2E7D32), Offset(pipe.x, gapBottom), Size(pipeWidth, screenHeight - gapBottom))
                drawRect(Color(0xFF4CAF50), Offset(pipe.x + 10f, gapBottom), Size(pipeWidth - 20f, screenHeight - gapBottom))
                // درپوش پایین
                drawRect(Color(0xFF1B5E20), Offset(pipe.x - 10f, gapBottom), Size(pipeWidth + 20f, 40f))
                drawRect(Color(0xFF388E3C), Offset(pipe.x, gapBottom + 5f), Size(pipeWidth, 30f))
            }

            // زمین
            drawRect(Color(0xFFDEB887), Offset(0f, screenHeight - groundHeight), Size(screenWidth, groundHeight))
            drawRect(Color(0xFF8B4513), Offset(0f, screenHeight - groundHeight), Size(screenWidth, 15f))

            // پرنده
            val rotation = min(90f, velocity * 4f).coerceIn(-90f, 90f)
            rotate(rotation, pivot = Offset(birdX, birdY)) {
                // بدن
                drawCircle(Color(0xFFFFD700), birdRadius, Offset(birdX, birdY))
                // سایه بدن
                drawCircle(Color(0xFFFFA000), birdRadius, Offset(birdX - 5f, birdY - 5f), style = Stroke(8f))
                // بال
                val wingOffset = if (velocity < 0) -15f else 10f
                drawCircle(Color.White, 20f, Offset(birdX - 10f, birdY + wingOffset))
                // چشم
                drawCircle(Color.Black, 8f, Offset(birdX + 15f, birdY - 15f))
                drawCircle(Color.White, 3f, Offset(birdX + 17f, birdY - 17f))
                // منقار
                val path = Path().apply {
                    moveTo(birdX + birdRadius - 5f, birdY - 5f)
                    lineTo(birdX + birdRadius + 25f, birdY + 5f)
                    lineTo(birdX + birdRadius - 5f, birdY + 15f)
                    close()
                }
                drawPath(path, Color(0xFFFF5722))
            }
        }

        // امتیاز در بازی
        Text(
            text = score.toString(),
            fontSize = 80.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Color.White.copy(alpha = 0.8f),
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 60.dp)
        )
    }
}
