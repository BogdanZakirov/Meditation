package com.example.meditationapp

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.annotation.OptIn
import androidx.annotation.RawRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MeditationViewModel : ViewModel() {
    var selectedDurationMinutes by mutableIntStateOf(1)
    var currentTimeSeconds by mutableIntStateOf(0)
    var isTimerRunning by mutableStateOf(false)
    var animProgress by mutableFloatStateOf(0f)

    private var timerJob: Job? = null

    fun startTimer() {
        if (isTimerRunning) return
        val totalSeconds = selectedDurationMinutes * 60
        currentTimeSeconds = totalSeconds
        isTimerRunning = true
        animProgress = 0f

        timerJob = viewModelScope.launch {
            val initialTime = totalSeconds
            while (currentTimeSeconds > 0) {
                delay(1000L)
                currentTimeSeconds--
                animProgress = (initialTime - currentTimeSeconds).toFloat() / initialTime.toFloat()
            }
            stopTimer()
        }
    }

    fun stopTimer() {
        isTimerRunning = false
        timerJob?.cancel()
        animProgress = 1f
    }

    fun resetTimer() {
        stopTimer()
        animProgress = 0f
        currentTimeSeconds = selectedDurationMinutes * 60
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            AppNavigation()
        }
    }
}

@Composable
fun AppNavigation() {
    val viewModel: MeditationViewModel = viewModel()
    var currentScreen by remember { mutableStateOf("home") }

    Box(modifier = Modifier.fillMaxSize()) {
        VideoBackground(
            videoResId = R.raw.background,
            shouldPlay = viewModel.isTimerRunning
        )

        Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.5f)))

        when (currentScreen) {
            "home" -> HomeScreen(
                viewModel = viewModel,
                onStartClick = {
                    viewModel.startTimer()
                    currentScreen = "meditation"
                }
            )
            "meditation" -> MeditationScreen(
                viewModel = viewModel,
                onBackClick = {
                    viewModel.resetTimer()
                    currentScreen = "home"
                }
            )
        }
    }
}

@Composable
fun HomeScreen(viewModel: MeditationViewModel, onStartClick: () -> Unit) {
    var showSettings by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        IconButton(
            onClick = { showSettings = !showSettings },
            modifier = Modifier.align(Alignment.TopEnd).padding(32.dp)
        ) {
            Icon(Icons.Default.Settings, contentDescription = "Settings", tint = Color.White, modifier = Modifier.size(32.dp))
        }

        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text("Медитация", color = Color.White, style = MaterialTheme.typography.displayLarge)

            Spacer(modifier = Modifier.height(60.dp))

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(160.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.1f))
                    .clickable { onStartClick() }
            ) {
                Icon(
                    imageVector = Icons.Rounded.Star,
                    contentDescription = "Start",
                    tint = Color.White,
                    modifier = Modifier.size(80.dp)
                )
            }
            Text("Начать", color = Color.White.copy(0.8f), modifier = Modifier.padding(top=16.dp))

            if (showSettings) {
                Spacer(modifier = Modifier.height(30.dp))
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.Black.copy(0.7f)),
                    modifier = Modifier.padding(horizontal = 32.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Длительность: ${viewModel.selectedDurationMinutes} мин", color = Color.White)
                        Slider(
                            value = viewModel.selectedDurationMinutes.toFloat(),
                            onValueChange = { viewModel.selectedDurationMinutes = it.toInt() },
                            valueRange = 1f..60f
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MeditationScreen(viewModel: MeditationViewModel, onBackClick: () -> Unit) {
    val animatedProgress by animateFloatAsState(
        targetValue = viewModel.animProgress,
        animationSpec = tween(durationMillis = 1000),
        label = "growth"
    )

    val minutes = viewModel.currentTimeSeconds / 60
    val seconds = viewModel.currentTimeSeconds % 60
    val timeString = String.format("%02d:%02d", minutes, seconds)

    Column(
        modifier = Modifier.fillMaxSize().clickable { onBackClick() },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(300.dp)) {
            Icon(
                imageVector = Icons.Rounded.Star,
                contentDescription = "Lotus",
                tint = Color.Magenta.copy(alpha = 0.8f),
                modifier = Modifier
                    .fillMaxSize()
                    .scale(0.5f + (animatedProgress * 0.5f))
                    .alpha(0.5f + (animatedProgress * 0.5f))
            )
        }

        Spacer(modifier = Modifier.height(40.dp))

        Text(
            text = timeString,
            color = Color.White,
            style = MaterialTheme.typography.displayLarge
        )
    }
}

@OptIn(UnstableApi::class)
@Composable
fun VideoBackground(
    @RawRes videoResId: Int,
    shouldPlay: Boolean
) {
    val context = LocalContext.current
    val exoPlayer = remember {
        ExoPlayer.Builder(context).build().apply {
            val uri = Uri.parse("android.resource://${context.packageName}/$videoResId")
            setMediaItem(MediaItem.fromUri(uri))
            prepare()
            repeatMode = Player.REPEAT_MODE_ONE
            volume = 0f
            setPlaybackSpeed(0.25f)
        }
    }

    LaunchedEffect(shouldPlay) {
        if (shouldPlay) {
            exoPlayer.play()
        } else {
            exoPlayer.pause()
        }
    }

    DisposableEffect(Unit) {
        onDispose { exoPlayer.release() }
    }

    AndroidView(
        factory = { ctx ->
            PlayerView(ctx).apply {
                player = exoPlayer
                useController = false
                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
            }
        },
        modifier = Modifier.fillMaxSize()
    )
}