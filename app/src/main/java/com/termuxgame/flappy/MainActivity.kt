package com.termuxgame.flappy

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.random.Random

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme {
                FlappyGame()
            }
        }
    }
}

data class Pipe(val x: Float, val gapY: Float, val gapHeight: Float, val scored: Boolean = false)

@Composable
fun FlappyGame() {
    var birdY by remember { mutableFloatStateOf(500f) }
    var velocity by remember { mutableFloatStateOf(0f) }
    var pipes by remember { mutableStateOf(listOf<Pipe>()) }
    var score by remember { mutableIntStateOf(0) }
    var highScore by remember { mutableIntStateOf(0) }
    var gameOver by remember { mutableStateOf(false) }
    var started by remember { mutableStateOf(false) }
    var tick by remember { mutableIntStateOf(0) }

    val gravity = 0.6f
    val jumpForce = -12f
    val pipeWidth = 120f
    val gapHeight = 400f
    val pipeSpeed = 8f
    val birdX = 200f
    val birdRadius = 40f
    val groundHeight = 150f

    fun reset() {
        birdY = 500f
        velocity = 0f
        pipes = emptyList()
        score = 0
        gameOver = false
        started = false
        tick = 0
    }

    LaunchedEffect(tick) {
        if (!started || gameOver) return@LaunchedEffect
        delay(16)
        velocity += gravity
        birdY += velocity

        val newPipes = pipes.toMutableList()

        if (tick % 90 == 0) {
            val gapY = Random.nextFloat() * 600f + 200f
            newPipes.add(Pipe(x = 1200f, gapY = gapY, gapHeight = gapHeight))
        }

        for (i in newPipes.indices) {
            val p = newPipes[i]
            val moved = p.copy(x = p.x - pipeSpeed)
            if (!moved.scored && moved.x + pipeWidth < birdX) {
                score++
                newPipes[i] = moved.copy(scored = true)
            } else {
                newPipes[i] = moved
            }
        }
        pipes = newPipes.filter { it.x + pipeWidth > -100 }

        // برخورد با لوله‌ها
        for (p in pipes) {
            if (birdX + birdRadius > p.x && birdX - birdRadius < p.x + pipeWidth) {
                val gapTop = p.gapY - p.gapHeight / 2
                val gapBottom = p.gapY + p.gapHeight / 2
                if (birdY - birdRadius < gapTop || birdY + birdRadius > gapBottom) {
                    gameOver = true
                    if (score > highScore) highScore = score
                }
            }
        }

        // برخورد با سقف و زمین
        if (birdY - birdRadius < 0f || birdY + birdRadius > 1900f - groundHeight) {
            gameOver = true
            if (score > highScore) highScore = score
        }

        tick++
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF70C5CE))
            .pointerInput(started, gameOver) {
                detectTapGestures {
                    if (gameOver) {
                        reset()
                    } else {
                        if (!started) started = true
                        velocity = jumpForce
                    }
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val h = size.height
            val w = size.width

            // ابرها
            drawCircle(Color.White.copy(alpha = 0.7f), 60f, Offset(w * 0.2f, 200f))
            drawCircle(Color.White.copy(alpha = 0.7f), 50f, Offset(w * 0.3f, 220f))
            drawCircle(Color.White.copy(alpha = 0.7f), 70f, Offset(w * 0.8f, 150f))

            // لوله‌ها
            for (p in pipes) {
                val gapTop = p.gapY - p.gapHeight / 2
                val gapBottom = p.gapY + p.gapHeight / 2
                val pipeColor = Color(0xFF4CAF50)
                val pipeDark = Color(0xFF2E7D32)

                // لوله بالا
                drawRect(pipeColor, Offset(p.x, 0f), Size(pipeWidth, gapTop))
                drawRect(pipeDark, Offset(p.x + pipeWidth - 20f, 0f), Size(20f, gapTop))

                // لوله پایین
                drawRect(pipeColor, Offset(p.x, gapBottom), Size(pipeWidth, h - gapBottom - groundHeight))
                drawRect(pipeDark, Offset(p.x + pipeWidth - 20f, gapBottom), Size(20f, h - gapBottom - groundHeight))
            }

            // زمین
            drawRect(Color(0xFFDED895), Offset(0f, h - groundHeight), Size(w, groundHeight))
            drawRect(Color(0xFFC9B458), Offset(0f, h - groundHeight), Size(w, 10f))

            // پرنده
            drawCircle(Color(0xFFFFC107), birdRadius, Offset(birdX, birdY))
            drawCircle(Color(0xFF000000), 6f, Offset(birdX + 15f, birdY - 10f))
            drawCircle(Color.White, 3f, Offset(birdX + 17f, birdY - 12f))
            drawCircle(Color(0xFFFF5722), 12f, Offset(birdX + birdRadius - 5f, birdY))
        }

        // امتیاز بالای صفحه
        if (started) {
            Text(
                text = score.toString(),
                fontSize = 64.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 80.dp)
            )
        }

        // صفحه شروع
        if (!started && !gameOver) {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("🐦 Flappy", fontSize = 48.sp, fontWeight = FontWeight.Bold, color = Color.White)
                Spacer(Modifier.height(16.dp))
                Text("Tap to start", fontSize = 24.sp, color = Color.White)
            }
        }

        // صفحه Game Over
        if (gameOver) {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Game Over", fontSize = 48.sp, fontWeight = FontWeight.Bold, color = Color.White)
                Spacer(Modifier.height(24.dp))
                Text("Score: $score", fontSize = 32.sp, color = Color.White)
                Text("High: $highScore", fontSize = 24.sp, color = Color.White)
                Spacer(Modifier.height(32.dp))
                Text("Tap to restart", fontSize = 20.sp, color = Color.White)
            }
        }
    }
}

@Composable
private fun Text(text: String, fontSize: androidx.compose.ui.unit.TextUnit, fontWeight: FontWeight? = null, color: Color) {
    androidx.compose.material3.Text(text = text, fontSize = fontSize, fontWeight = fontWeight, color = color)
}
