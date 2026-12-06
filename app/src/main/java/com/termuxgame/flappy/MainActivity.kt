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
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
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
                FlappyGame()
            }
        }
    }
}

data class Pipe(val x: Float, val gapCenterY: Float, val scored: Boolean = false)

@Composable
fun FlappyGame() {
    var screenSize by remember { mutableStateOf(Size.Zero) }
    var birdY by remember { mutableFloatStateOf(0f) }
    var velocity by remember { mutableFloatStateOf(0f) }
    var pipes by remember { mutableStateOf(listOf<Pipe>()) }
    var score by remember { mutableIntStateOf(0) }
    var highScore by remember { mutableIntStateOf(0) }
    var gameOver by remember { mutableStateOf(false) }
    var started by remember { mutableStateOf(false) }

    val gravity = 0.8f
    val jumpForce = -15f
    val pipeSpeed = 12f
    val pipeGap = 600f
    val pipeWidth = 150f
    val birdRadius = 50f
    val birdX = 300f
    val groundHeight = 200f

    LaunchedEffect(screenSize) {
        if (screenSize != Size.Zero && birdY == 0f) {
            birdY = screenSize.height / 2f
        }
    }

    LaunchedEffect(started, gameOver, screenSize) {
        if (!started || gameOver || screenSize == Size.Zero) return@LaunchedEffect
        
        while (true) {
            delay(16)
            velocity += gravity
            birdY += velocity

            if (pipes.isEmpty() || pipes.last().x < screenSize.width - 800f) {
                val minGapY = pipeGap / 2f + 100f
                val maxGapY = screenSize.height - groundHeight - pipeGap / 2f - 100f
                if (maxGapY > minGapY) {
                    val randomY = Random.nextFloat() * (maxGapY - minGapY) + minGapY
                    pipes = pipes + Pipe(x = screenSize.width, gapCenterY = randomY)
                }
            }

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

            for (pipe in pipes) {
                val gapTop = pipe.gapCenterY - pipeGap / 2f
                val gapBottom = pipe.gapCenterY + pipeGap / 2f
                if (birdX + birdRadius > pipe.x && birdX - birdRadius < pipe.x + pipeWidth) {
                    if (birdY - birdRadius < gapTop || birdY + birdRadius > gapBottom) {
                        gameOver = true
                        if (score > highScore) highScore = score
                    }
                }
            }

            if (birdY + birdRadius > screenSize.height - groundHeight || birdY - birdRadius < 0) {
                gameOver = true
                if (score > highScore) highScore = score
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF70C5CE))
            .onSizeChanged { screenSize = Size(it.width.toFloat(), it.height.toFloat()) }
            .pointerInput(started, gameOver) {
                detectTapGestures {
                    if (gameOver) {
                        birdY = screenSize.height / 2f
                        velocity = 0f
                        pipes = emptyList()
                        score = 0
                        gameOver = false
                        started = false
                    } else {
                        started = true
                        velocity = jumpForce
                    }
                }
            }
    ) {
        if (screenSize != Size.Zero) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(Color.White.copy(alpha = 0.5f), 80f, Offset(screenSize.width * 0.2f, 200f))
                drawCircle(Color.White.copy(alpha = 0.5f), 60f, Offset(screenSize.width * 0.3f, 250f))
                drawCircle(Color.White.copy(alpha = 0.5f), 100f, Offset(screenSize.width * 0.8f, 150f))

                for (pipe in pipes) {
                    val gapTop = pipe.gapCenterY - pipeGap / 2f
                    val gapBottom = pipe.gapCenterY + pipeGap / 2f
                    drawRect(Color(0xFF1B5E20), Offset(pipe.x, 0f), Size(pipeWidth, gapTop))
                    drawRect(Color(0xFF4CAF50), Offset(pipe.x + 10f, 0f), Size(pipeWidth - 20f, gapTop))
                    drawRect(Color(0xFF1B5E20), Offset(pipe.x, gapBottom), Size(pipeWidth, screenSize.height - gapBottom))
                    drawRect(Color(0xFF4CAF50), Offset(pipe.x + 10f, gapBottom), Size(pipeWidth - 20f, screenSize.height - gapBottom))
                }

                drawRect(Color(0xFFDED895), Offset(0f, screenSize.height - groundHeight), Size(screenSize.width, groundHeight))
                drawRect(Color(0xFFC9B458), Offset(0f, screenSize.height - groundHeight), Size(screenSize.width, 20f))

                val rotation = min(90f, (velocity * 5f)).coerceIn(-90f, 90f)
                rotate(rotation, pivot = Offset(birdX, birdY)) {
                    drawCircle(Color(0xFFFFC107), birdRadius, Offset(birdX, birdY))
                    drawCircle(Color(0xFFFF9800), birdRadius, Offset(birdX - 10f, birdY), style = Stroke(10f))
                    drawCircle(Color.Black, 8f, Offset(birdX + 20f, birdY - 15f))
                    drawCircle(Color.White, 4f, Offset(birdX + 22f, birdY - 17f))
                    val path = Path().apply {
                        moveTo(birdX + birdRadius - 5f, birdY - 10f)
                        lineTo(birdX + birdRadius + 20f, birdY)
                        lineTo(birdX + birdRadius - 5f, birdY + 10f)
                        close()
                    }
                    drawPath(path, Color(0xFFFF5722))
                }
            }

            if (started && !gameOver) {
                Text(
                    text = score.toString(),
                    fontSize = 80.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = 80.dp)
                )
            }

            if (!started && !gameOver) {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("🐦 Flappy", fontSize = 56.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                    Spacer(Modifier.height(20.dp))
                    Text("Tap to start", fontSize = 28.sp, color = Color.White)
                }
            }

            if (gameOver) {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Game Over", fontSize = 56.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                    Spacer(Modifier.height(20.dp))
                    Text("Score: $score", fontSize = 36.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    Text("High Score: $highScore", fontSize = 28.sp, color = Color.White)
                    Spacer(Modifier.height(40.dp))
                    Text("Tap to restart", fontSize = 24.sp, color = Color.White)
                }
            }
        }
    }
}
