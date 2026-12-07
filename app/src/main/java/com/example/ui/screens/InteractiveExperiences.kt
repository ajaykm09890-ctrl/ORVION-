package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.AppRegion
import com.example.data.model.CatalogItem
import com.example.data.model.CloudGameSession
import com.example.data.model.MiniGameType
import com.example.data.model.RegionCatalog
import com.example.ui.theme.CoralError
import com.example.ui.theme.ElectricJade
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.WarmAmber
import kotlinx.coroutines.delay
import kotlin.math.hypot
import kotlin.random.Random

@Composable
fun EbookReaderScreen(
    item: CatalogItem,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)

    var selectedChapter by remember { mutableIntStateOf(0) }
    var fontSizeSp by remember { mutableIntStateOf(16) }
    var sepiaMode by remember { mutableStateOf(false) }

    val bgColor = if (sepiaMode) Color(0xFFF4ECD8) else MaterialTheme.colorScheme.background
    val textColor = if (sepiaMode) Color(0xFF2B2118) else MaterialTheme.colorScheme.onBackground
    val chapters = item.ebookChapters.ifEmpty {
        listOf(com.example.data.model.EbookChapter("Chapter 1", item.description))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                IconButton(onClick = onClose, modifier = Modifier.testTag("close_reader_button")) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_close),
                        tint = textColor
                    )
                }
                Column {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = textColor,
                        maxLines = 1
                    )
                    Text(
                        text = item.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = textColor.copy(alpha = 0.7f),
                        maxLines = 1
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { fontSizeSp = (fontSizeSp - 2).coerceAtLeast(13) }) {
                    Icon(Icons.Rounded.Remove, contentDescription = "Decrease font", tint = textColor)
                }
                IconButton(onClick = { fontSizeSp = (fontSizeSp + 2).coerceAtMost(24) }) {
                    Icon(Icons.Rounded.Add, contentDescription = "Increase font", tint = textColor)
                }
                OutlinedButton(
                    onClick = { sepiaMode = !sepiaMode },
                    border = BorderStroke(1.dp, textColor.copy(alpha = 0.4f))
                ) {
                    Text(if (sepiaMode) "Dark" else "Sepia", color = textColor)
                }
            }
        }

        if (chapters.size > 1) {
            TabRow(
                selectedTabIndex = selectedChapter,
                containerColor = bgColor,
                contentColor = if (sepiaMode) Color(0xFF78350F) else ElectricJade
            ) {
                chapters.forEachIndexed { idx, _ ->
                    Tab(
                        selected = selectedChapter == idx,
                        onClick = { selectedChapter = idx },
                        text = { Text("Ch. ${idx + 1}", color = textColor) }
                    )
                }
            }
        }

        val chapter = chapters[selectedChapter.coerceIn(0, chapters.lastIndex)]
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
        ) {
            Text(
                text = chapter.title,
                style = MaterialTheme.typography.headlineSmall,
                color = if (sepiaMode) Color(0xFF6B3E15) else ElectricJade
            )
            Spacer(Modifier.height(14.dp))
            Text(
                text = chapter.content,
                fontSize = fontSizeSp.sp,
                lineHeight = (fontSizeSp + 9).sp,
                color = textColor
            )
        }
    }
}

@Composable
fun AppLauncherScreen(
    item: CatalogItem,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)

    var sprintSeconds by remember { mutableIntStateOf(25 * 60) }
    var running by remember { mutableStateOf(false) }

    LaunchedEffect(running) {
        while (running && sprintSeconds > 0) {
            delay(1000L)
            sprintSeconds -= 1
        }
        if (sprintSeconds == 0) running = false
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose, modifier = Modifier.testTag("close_app_button")) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.cd_close)
                )
            }
            Column {
                Text(item.title, style = MaterialTheme.typography.titleLarge)
                Text(item.subtitle, style = MaterialTheme.typography.bodyMedium, color = SkyCyan)
            }
        }
        Spacer(Modifier.height(16.dp))

        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, SkyCyan.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Installed App Sandbox",
                    style = MaterialTheme.typography.labelLarge,
                    color = SkyCyan
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "%02d:%02d".format(sprintSeconds / 60, sprintSeconds % 60),
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onClick = { running = !running }) {
                        Icon(
                            imageVector = if (running) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                            contentDescription = null
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (running) "Pause" else "Start Session")
                    }
                    OutlinedButton(onClick = {
                        running = false
                        sprintSeconds = 25 * 60
                    }) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Reset")
                    }
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        Text("Included Features", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        item.appHighlights.forEach { highlight ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(vertical = 6.dp)
            ) {
                Icon(Icons.Rounded.Check, contentDescription = null, tint = ElectricJade, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(highlight, style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}

private data class FallingObstacle(
    val xFraction: Float,
    val yFraction: Float,
    val isOrb: Boolean
)

@Composable
fun CloudGamePlayScreen(
    title: String,
    gameType: MiniGameType,
    cloudSession: CloudGameSession?,
    nowMillis: Long,
    activeRegion: AppRegion = RegionCatalog.defaultRegion,
    onHighScoreChanged: (Long) -> Unit,
    onEndSession: ((CloudGameSession) -> Unit)?,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)

    var score by remember { mutableLongStateOf(0L) }
    var bestScore by remember { mutableLongStateOf(cloudSession?.highScore ?: 0L) }
    var playerX by remember { mutableFloatStateOf(0.5f) }
    var gameOver by remember { mutableStateOf(false) }
    val obstacles = remember { mutableStateListOf<FallingObstacle>() }
    var targetX by remember { mutableFloatStateOf(0.5f) }
    var targetY by remember { mutableFloatStateOf(0.5f) }

    LaunchedEffect(gameOver, gameType) {
        var tick = 0
        while (!gameOver) {
            delay(32L)
            tick++
            if (gameType != MiniGameType.QUANTUM_TAP) {
                if (tick % 14 == 0) {
                    obstacles.add(
                        FallingObstacle(
                            xFraction = Random.nextFloat().coerceIn(0.1f, 0.9f),
                            yFraction = 0.02f,
                            isOrb = Random.nextInt(10) < 4
                        )
                    )
                }
                val updated = mutableListOf<FallingObstacle>()
                for (obs in obstacles) {
                    val ny = obs.yFraction + 0.022f
                    val dist = hypot((obs.xFraction - playerX).toDouble(), (ny - 0.85f).toDouble())
                    if (dist < 0.085) {
                        if (obs.isOrb) {
                            score += 25L
                            if (score > bestScore) {
                                bestScore = score
                                onHighScoreChanged(bestScore)
                            }
                        } else {
                            gameOver = true
                        }
                    } else if (ny < 0.98f) {
                        updated.add(obs.copy(yFraction = ny))
                    } else if (!obs.isOrb) {
                        score += 5L
                        if (score > bestScore) {
                            bestScore = score
                            onHighScoreChanged(bestScore)
                        }
                    }
                }
                obstacles.clear()
                obstacles.addAll(updated)
            }
        }
    }

    val remainingSecs = cloudSession?.let { ((it.expiresAtMillis - nowMillis) / 1000L).coerceAtLeast(0L) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF060911))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                IconButton(onClick = onClose, modifier = Modifier.testTag("close_game_button")) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_close),
                        tint = Color.White
                    )
                }
                Column {
                    Text(title, style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Text(
                        text = if (cloudSession != null) {
                            "Cloud Stream • ${RegionCatalog.formatCloudRate(activeRegion)} Pass"
                        } else {
                            "Offline Downloaded Game"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricJade
                    )
                }
            }
            if (remainingSecs != null) {
                Surface(color = Color(0xFF122620), shape = RoundedCornerShape(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Rounded.Timer, contentDescription = null, tint = ElectricJade, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "%02d:%02d".format(remainingSecs / 60L, remainingSecs % 60L),
                            style = MaterialTheme.typography.labelMedium,
                            color = ElectricJade
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(color = Color(0xFF141B29), shape = RoundedCornerShape(12.dp)) {
                Text(
                    text = "SCORE: $score",
                    style = MaterialTheme.typography.labelLarge,
                    color = WarmAmber,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }
            Surface(color = Color(0xFF141B29), shape = RoundedCornerShape(12.dp)) {
                Text(
                    text = "BEST: $bestScore",
                    style = MaterialTheme.typography.labelLarge,
                    color = ElectricJade,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }
            if (cloudSession != null && onEndSession != null) {
                OutlinedButton(
                    onClick = { onEndSession(cloudSession.copy(highScore = bestScore)) },
                    border = BorderStroke(1.dp, CoralError)
                ) {
                    Text("End Pass", color = CoralError)
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0B101D), RoundedCornerShape(20.dp))
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(gameType, gameOver) {
                        if (gameType == MiniGameType.QUANTUM_TAP) {
                            detectTapGestures { offset ->
                                if (!gameOver) {
                                    val tx = targetX * size.width
                                    val ty = targetY * size.height
                                    if (hypot((offset.x - tx).toDouble(), (offset.y - ty).toDouble()) < 110.0) {
                                        score += 20L
                                        if (score > bestScore) {
                                            bestScore = score
                                            onHighScoreChanged(bestScore)
                                        }
                                        targetX = Random.nextFloat().coerceIn(0.15f, 0.85f)
                                        targetY = Random.nextFloat().coerceIn(0.15f, 0.85f)
                                    }
                                }
                            }
                        } else {
                            detectDragGestures { change, _ ->
                                change.consume()
                                playerX = (change.position.x / size.width).coerceIn(0.08f, 0.92f)
                            }
                        }
                    }
            ) {
                // Draw subtle arcade grid lines
                val step = size.width / 8f
                for (i in 1 until 8) {
                    drawLine(
                        color = Color(0xFF162036),
                        start = Offset(i * step, 0f),
                        end = Offset(i * step, size.height),
                        strokeWidth = 1.5f
                    )
                }

                if (gameType == MiniGameType.QUANTUM_TAP) {
                    val cx = targetX * size.width
                    val cy = targetY * size.height
                    drawCircle(color = ElectricJade.copy(alpha = 0.25f), radius = 64f, center = Offset(cx, cy))
                    drawCircle(color = ElectricJade, radius = 34f, center = Offset(cx, cy))
                } else {
                    for (obs in obstacles) {
                        val ox = obs.xFraction * size.width
                        val oy = obs.yFraction * size.height
                        if (obs.isOrb) {
                            drawCircle(color = ElectricJade, radius = 20f, center = Offset(ox, oy))
                        } else {
                            drawRoundRect(
                                color = CoralError,
                                topLeft = Offset(ox - 28f, oy - 14f),
                                size = Size(56f, 28f),
                                cornerRadius = CornerRadius(8f, 8f)
                            )
                        }
                    }
                    // Player ship / paddle
                    val px = playerX * size.width
                    val py = size.height * 0.85f
                    drawCircle(color = SkyCyan.copy(alpha = 0.25f), radius = 44f, center = Offset(px, py))
                    drawRoundRect(
                        color = WarmAmber,
                        topLeft = Offset(px - 36f, py - 16f),
                        size = Size(72f, 32f),
                        cornerRadius = CornerRadius(14f, 14f)
                    )
                }
            }

            Text(
                text = if (gameType == MiniGameType.QUANTUM_TAP) {
                    "Tap the glowing emerald nodes to score!"
                } else {
                    "Drag horizontally to catch emerald orbs & dodge coral blocks"
                },
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.7f),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(14.dp)
            )

            if (gameOver) {
                Surface(
                    color = Color(0xEE0B101D),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, ElectricJade),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Text("Run Complete!", style = MaterialTheme.typography.headlineSmall, color = Color.White)
                        Spacer(Modifier.height(6.dp))
                        Text("Score: $score • Best: $bestScore", style = MaterialTheme.typography.bodyLarge, color = WarmAmber)
                        Spacer(Modifier.height(14.dp))
                        Button(onClick = {
                            score = 0L
                            obstacles.clear()
                            gameOver = false
                        }) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Play Again")
                        }
                    }
                }
            }
        }
    }
}
