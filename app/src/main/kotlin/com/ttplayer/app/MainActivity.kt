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
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.ttplayer.core.database.CloudAccountEntity
import com.ttplayer.core.database.SongEntity
import com.ttplayer.feature.cloud.BaiduCloudScreen
import com.ttplayer.feature.player.ClassicPlayerScreen
import com.ttplayer.feature.player.PlayerViewModel
import com.ttplayer.feature.playlist.PlaylistScreen
import com.ttplayer.feature.playlist.PlaylistViewModel
import com.ttplayer.playbackservice.cloud.CloudPlaybackBridge
import com.ttplayer.skinengine.SkinPaletteLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val app = application as TTPlayerApplication
        val playbackManager = app.playbackManager
        val database = app.database

        val playerViewModel = ViewModelProvider(this, object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                PlayerViewModel(playbackManager) as T
        })[PlayerViewModel::class.java]

        val playlistViewModel = ViewModelProvider(this, object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                PlaylistViewModel(app, database) as T
        })[PlaylistViewModel::class.java]

        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    TTPlayerMainApp(
                        playerViewModel = playerViewModel,
                        playlistViewModel = playlistViewModel
                    )
                }
            }
        }
    }
}

@Composable
fun TTPlayerMainApp(
    playerViewModel: PlayerViewModel,
    playlistViewModel: PlaylistViewModel
) {
    val context = LocalContext.current
    val application = remember(context) {
        context.applicationContext as TTPlayerApplication
    }
    val database = application.database
    val scope = rememberCoroutineScope()

    val cloudPlayer = remember {
        CloudPlaybackBridge.buildCloudReadyPlayer(context)
    }
    DisposableEffect(Unit) {
        onDispose {
            cloudPlayer.release()
        }
    }

    // Android 13+ 需要运行时申请通知权限，否则 MediaSessionService 的前台播放通知无法显示。
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* 结果不影响播放本身，用户拒绝时仍可播放，只是没有通知控件。 */ }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    var savedToken by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        val account = withContext(Dispatchers.IO) {
            database.cloudAccountDao().getAccount("BAIDU")
        }
        if (account != null) {
            savedToken = account.accessToken
        }
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    LaunchedEffect(selectedTab) {
        when (selectedTab) {
            // 进入本地页：暂停云端 ExoPlayer，避免两套播放器同时出声。
            0 -> cloudPlayer.pause()
            // 进入网盘页：暂停本地 MediaSession 播放，避免本地音乐继续后台播放。
            1 -> application.playbackManager.pause()
        }
    }

    Scaffold(
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Text("🎵") },
                    label = { Text("千千播放器") }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Text("☁️") },
                    label = { Text("百度网盘") }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (selectedTab) {
                0 -> ClassicTab(
                    playerViewModel = playerViewModel,
                    playlistViewModel = playlistViewModel
                )
                1 -> BaiduCloudScreen(
                    initialToken = savedToken,
                    onSaveToken = { newToken ->
                        savedToken = newToken
                        scope.launch(Dispatchers.IO) {
                            database.cloudAccountDao().saveAccount(
                                CloudAccountEntity(
                                    provider = "BAIDU",
                                    accessToken = newToken
                                )
                            )
                        }
                    },
                    onPlayStream = { title, streamUrl, fsId ->
                        application.playbackManager.pause()
                        CloudPlaybackBridge.playCloudTrack(cloudPlayer, title, streamUrl)
                        // 记录到云端曲库并刷新播放列表：path 唯一索引保证同一首不会重复写入。
                        val cloudSong = SongEntity(
                            path = "baidu://$fsId",
                            title = title.substringBeforeLast('.'),
                            artist = "百度网盘",
                            album = "云端曲库",
                            duration = 0L,
                            sourceType = "BAIDU",
                            cloudFileId = fsId
                        )
                        playlistViewModel.upsertCloudSong(cloudSong)
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@Composable
private fun ClassicTab(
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

    // 首次进入且还没有扫描结果时才自动扫描，切换标签页不会重复触发。
    LaunchedEffect(Unit) {
        if (playlistState.songs.isEmpty() &&
            !playlistState.isLoading &&
            playlistState.errorMessage == null
        ) {
            requestScan()
        }
    }

    CompositionLocalProvider(LocalTextStyle provides TextStyle.Default) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(palette.windowBackground))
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

private fun requiredAudioPermission(): String =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }
