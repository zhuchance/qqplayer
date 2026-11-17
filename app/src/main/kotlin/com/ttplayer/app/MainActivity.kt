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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import com.ttplayer.feature.cloud.BaiduCloudFile
import com.ttplayer.feature.cloud.BaiduCloudScreen
import com.ttplayer.feature.player.ClassicPlayerScreen
import com.ttplayer.feature.player.PlayerViewModel
import com.ttplayer.feature.playlist.PlaylistScreen
import com.ttplayer.feature.playlist.PlaylistViewModel
import com.ttplayer.feature.ui.ClassicTextButton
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
    val application = remember(context) { context.applicationContext as TTPlayerApplication }
    val database = application.database
    val scope = rememberCoroutineScope()

    val playlistState by playlistViewModel.uiState.collectAsState()

    // Android 13+ 需要运行时申请通知权限，否则 MediaSessionService 的前台播放通知无法显示。
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* 用户拒绝时仍可播放，只是没有通知控件。 */ }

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
        if (account != null) savedToken = account.accessToken
    }

    // 主界面内容区：0 = 播放列表，1 = 百度网盘。
    var panel by remember { mutableIntStateOf(0) }

    val onSaveToken: (String) -> Unit = { newToken ->
        savedToken = newToken
        scope.launch(Dispatchers.IO) {
            database.cloudAccountDao().saveAccount(
                CloudAccountEntity(provider = "BAIDU", accessToken = newToken)
            )
        }
    }

    // 网盘选歌：统一缓存到本地并用同一个播放引擎播放，成功后切回列表。
    val onSelectCloudFile: (String, BaiduCloudFile) -> Unit = { token, file ->
        scope.launch {
            runCatching { playlistViewModel.addCloudSong(token, file) }
                .onSuccess { index ->
                    val songs = playlistViewModel.uiState.value.songs
                    playerViewModel.playSongs(songs, index)
                    panel = 0
                }
        }
    }

    CompositionLocalProvider(LocalTextStyle provides TextStyle.Default) {
        ClassicTab(
            playerViewModel = playerViewModel,
            playlistViewModel = playlistViewModel,
            playlistState = playlistState,
            panel = panel,
            onPanelChange = { panel = it },
            cloudToken = savedToken,
            onSaveToken = onSaveToken,
            onSelectCloudFile = onSelectCloudFile
        )
    }
}

@Composable
private fun ClassicTab(
    playerViewModel: PlayerViewModel,
    playlistViewModel: PlaylistViewModel,
    playlistState: com.ttplayer.feature.playlist.PlaylistUiState,
    panel: Int,
    onPanelChange: (Int) -> Unit,
    cloudToken: String,
    onSaveToken: (String) -> Unit,
    onSelectCloudFile: (String, BaiduCloudFile) -> Unit
) {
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
    val palette = remember(skinId) { SkinPaletteLoader.load(context, skinId) }

    val isPlaying by playerViewModel.isPlaying.collectAsState()
    val currentMediaId by playerViewModel.currentMediaId.collectAsState()
    val positionMs by playerViewModel.positionMs.collectAsState()
    val durationMs by playerViewModel.durationMs.collectAsState()
    val volume by playerViewModel.volume.collectAsState()
    val playMode by playerViewModel.playMode.collectAsState()

    val currentSong = remember(playlistState.songs, currentMediaId) {
        playlistState.songs.firstOrNull { it.path == currentMediaId }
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
        if (granted) playlistViewModel.scanMusic() else playlistViewModel.onPermissionDenied()
    }
    val requestScan: () -> Unit = {
        if (hasAudioPermission) playlistViewModel.scanMusic()
        else permissionLauncher.launch(audioPermission)
    }

    LaunchedEffect(Unit) {
        if (playlistState.songs.isEmpty() &&
            !playlistState.isLoading &&
            playlistState.errorMessage == null
        ) {
            requestScan()
        }
    }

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

            Spacer(modifier = Modifier.height(6.dp))

            Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(4.dp)) {
                ClassicTextButton(
                    text = if (panel == 0) "▸播放列表" else "播放列表",
                    palette = palette,
                    onClick = { onPanelChange(0) },
                    modifier = Modifier.width(76.dp),
                    fontSize = 9.sp
                )
                ClassicTextButton(
                    text = if (panel == 1) "▸百度网盘" else "百度网盘",
                    palette = palette,
                    onClick = { onPanelChange(1) },
                    modifier = Modifier.width(76.dp),
                    fontSize = 9.sp
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            when (panel) {
                0 -> PlaylistScreen(
                    palette = palette,
                    songs = playlistState.songs,
                    currentSongPath = currentSong?.path,
                    isLoading = playlistState.isLoading,
                    errorMessage = playlistState.errorMessage,
                    onSongClick = { index ->
                        playerViewModel.playSongs(playlistState.songs, index)
                    },
                    onDeleteSong = { song -> playlistViewModel.deleteSong(song) },
                    onRetry = requestScan,
                    onScan = requestScan,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
                1 -> BaiduCloudScreen(
                    palette = palette,
                    initialToken = cloudToken,
                    cachingName = playlistState.cachingName,
                    onSaveToken = onSaveToken,
                    onSelectFile = onSelectCloudFile,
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
