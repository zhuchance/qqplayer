package com.ttplayer.app

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.ttplayer.feature.player.ClassicPlayerScreen
import com.ttplayer.feature.player.PlayerViewModel
import com.ttplayer.feature.playlist.PlaylistScreen
import com.ttplayer.feature.playlist.PlaylistViewModel
import com.ttplayer.skinengine.SkinPaletteLoader

class MainActivity : ComponentActivity() {

    private lateinit var playerViewModel: PlayerViewModel
    private lateinit var playlistViewModel: PlaylistViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val playbackManager = (application as TTPlayerApplication).playbackManager

        playerViewModel = ViewModelProvider(this, object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                PlayerViewModel(playbackManager) as T
        })[PlayerViewModel::class.java]

        playlistViewModel = ViewModelProvider(this)[PlaylistViewModel::class.java]

        setContent {
            MainScreen(
                playerViewModel = playerViewModel,
                playlistViewModel = playlistViewModel
            )
        }
    }
}

@Composable
private fun MainScreen(
    playerViewModel: PlayerViewModel,
    playlistViewModel: PlaylistViewModel
) {
    val playlistState by playlistViewModel.uiState.collectAsState()
    val isPlaying by playerViewModel.isPlaying.collectAsState()
    val currentMediaId by playerViewModel.currentMediaId.collectAsState()
    val positionMs by playerViewModel.positionMs.collectAsState()
    val durationMs by playerViewModel.durationMs.collectAsState()
    val volume by playerViewModel.volume.collectAsState()
    val playMode by playerViewModel.playMode.collectAsState()

    val currentSong = remember(playlistState.songs, currentMediaId) {
        playlistState.songs.firstOrNull { it.path == currentMediaId }
    }

    val context = LocalContext.current
    val skinPreferences = remember(context) {
        context.getSharedPreferences("ttplayer_settings", Context.MODE_PRIVATE)
    }
    var skinId by rememberSaveable {
        mutableStateOf(
            skinPreferences.getString("skin_id", null)
                ?.takeIf { SkinPaletteLoader.builtInIds.contains(it) }
                ?: SkinPaletteLoader.builtInIds.first()
        )
    }
    val palette = remember(skinId) {
        SkinPaletteLoader.load(context, skinId)
    }

    val audioPermission = remember { requiredAudioPermission() }
    var hasAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, audioPermission) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasAudioPermission = granted
        if (granted) {
            playlistViewModel.scanMusic()
        } else {
            playlistViewModel.onPermissionDenied()
        }
    }

    val requestScan: () -> Unit = {
        if (hasAudioPermission) {
            playlistViewModel.scanMusic()
        } else {
            permissionLauncher.launch(audioPermission)
        }
    }

    // 首次进入：有权限直接扫描，没权限先申请。
    // 旋转屏幕重建 Activity 时，如果 ViewModel 里已有结果就不再重复扫描。
    LaunchedEffect(Unit) {
        if (playlistState.songs.isEmpty() &&
            !playlistState.isLoading &&
            playlistState.errorMessage == null
        ) {
            requestScan()
        }
    }

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Color(palette.accent),
            onPrimary = Color(palette.textPrimary),
            background = Color(palette.windowBackground),
            onBackground = Color(palette.textPrimary),
            surface = Color(palette.panelBackground),
            onSurface = Color(palette.textPrimary)
        )
    ) {
        // 经典皮肤控件尺寸紧凑，去掉 Material 默认 bodyLarge 的 24sp 行高。
        CompositionLocalProvider(LocalTextStyle provides TextStyle.Default) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(palette.windowBackground),
                                Color(palette.panelBorderDark).copy(alpha = 0.92f)
                            )
                        )
                    )
                    .padding(8.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 480.dp)
                        .fillMaxHeight()
                        .fillMaxWidth()
                ) {
                    ClassicPlayerScreen(
                        palette = palette,
                        isPlaying = isPlaying,
                        currentSong = currentSong,
                        positionMs = positionMs,
                        durationMs = durationMs,
                        volume = volume,
                        playMode = playMode,
                        onPlayPause = { playerViewModel.togglePlayPause() },
                        onPrevious = { playerViewModel.previous() },
                        onNext = { playerViewModel.next() },
                        onStop = { playerViewModel.stop() },
                        onSeek = { playerViewModel.seekTo(it) },
                        onVolumeChange = { playerViewModel.setVolume(it) },
                        onCyclePlayMode = { playerViewModel.cyclePlayMode() },
                        onScan = requestScan,
                        onNextSkin = {
                            val next = SkinPaletteLoader.nextId(skinId)
                            skinId = next
                            skinPreferences.edit().putString("skin_id", next).apply()
                        }
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    PlaylistScreen(
                        palette = palette,
                        songs = playlistState.songs,
                        currentSongPath = currentSong?.path,
                        isLoading = playlistState.isLoading,
                        errorMessage = playlistState.errorMessage,
                        onSongClick = { index ->
                            playerViewModel.playSongs(playlistState.songs, index)
                        },
                        onRetry = requestScan,
                        onScan = requestScan,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                }
            }
        }
    }
}

private fun requiredAudioPermission(): String =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }
