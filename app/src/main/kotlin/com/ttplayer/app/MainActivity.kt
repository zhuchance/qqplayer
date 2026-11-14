package com.ttplayer.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.ttplayer.core.database.SongEntity
import com.ttplayer.feature.player.ClassicPlayerScreen
import com.ttplayer.feature.player.PlayerViewModel
import com.ttplayer.feature.playlist.PlaylistScreen
import com.ttplayer.feature.playlist.PlaylistUiState
import com.ttplayer.feature.playlist.PlaylistViewModel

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
            MaterialTheme(colorScheme = darkColorScheme()) {
                MainScreen()
            }
        }
    }

    @Composable
    private fun MainScreen() {
        val playlistState by playlistViewModel.uiState.collectAsState()
        val isPlaying by playerViewModel.isPlaying.collectAsState()
        val currentMediaId by playerViewModel.currentMediaId.collectAsState()

        val currentSong = remember(playlistState.songs, currentMediaId) {
            playlistState.songs.firstOrNull { it.path == currentMediaId }
        }

        val context = LocalContext.current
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
        LaunchedEffect(Unit) {
            requestScan()
        }

        TTPlayerApp(
            playlistState = playlistState,
            isPlaying = isPlaying,
            currentSong = currentSong,
            onPlayPause = { playerViewModel.togglePlayPause() },
            onPrevious = { playerViewModel.previous() },
            onNext = { playerViewModel.next() },
            onSongClick = { index ->
                playerViewModel.playSongs(playlistState.songs, index)
            },
            onScanClick = requestScan,
            onRetry = requestScan
        )
    }

    private fun requiredAudioPermission(): String =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TTPlayerApp(
    playlistState: PlaylistUiState,
    isPlaying: Boolean,
    currentSong: SongEntity?,
    onPlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSongClick: (Int) -> Unit,
    onScanClick: () -> Unit,
    onRetry: () -> Unit
) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("TTPlayer") },
                actions = {
                    TextButton(onClick = onScanClick) {
                        Text("扫描")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            ClassicPlayerScreen(
                isPlaying = isPlaying,
                currentSong = currentSong,
                onPlayPause = onPlayPause,
                onPrevious = onPrevious,
                onNext = onNext
            )

            Spacer(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(MaterialTheme.colorScheme.outlineVariant)
            )

            PlaylistScreen(
                songs = playlistState.songs,
                currentSongPath = currentSong?.path,
                isLoading = playlistState.isLoading,
                errorMessage = playlistState.errorMessage,
                onSongClick = onSongClick,
                onRetry = onRetry,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )
        }
    }
}
