package com.ttplayer.app

import android.Manifest
import android.content.ComponentName
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.ttplayer.core.player.PlaybackManager
import com.ttplayer.feature.player.ClassicPlayerScreen
import com.ttplayer.feature.player.PlayerViewModel
import com.ttplayer.feature.playlist.PlaylistScreen
import com.ttplayer.feature.playlist.PlaylistViewModel
import com.ttplayer.playbackservice.TTPlaybackService

class MainActivity : ComponentActivity() {
    private lateinit var playbackManager: PlaybackManager
    private lateinit var playerViewModel: PlayerViewModel
    private lateinit var playlistViewModel: PlaylistViewModel

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            playlistViewModel.scanMusic()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        playbackManager = PlaybackManager(this, ComponentName(this, TTPlaybackService::class.java))
        
        playerViewModel = ViewModelProvider(this, object : ViewModelProvider.Factory {
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return PlayerViewModel(playbackManager) as T
            }
        })[PlayerViewModel::class.java]

        playlistViewModel = ViewModelProvider(this)[PlaylistViewModel::class.java]

        checkPermissionsAndScan()

        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val songs by playlistViewModel.songs.collectAsState()

                    Column(modifier = Modifier.fillMaxSize()) {
                        ClassicPlayerScreen(viewModel = playerViewModel)
                        
                        Button(
                            onClick = { playlistViewModel.scanMusic() },
                            modifier = Modifier.fillMaxWidth().padding(8.dp)
                        ) {
                            Text(\"重新扫描本地音乐\")
                        }
                        
                        PlaylistScreen(
                            songs = songs,
                            onSongClick = { index -> 
                                playerViewModel.playSongs(songs, index)
                            }
                        )
                    }
                }
            }
        }
    }

    private fun checkPermissionsAndScan() {
        val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }

        if (ContextCompat.checkSelfPermission(this, permission) != PackageManager.PERMISSION_GRANTED) {
            requestPermissionLauncher.launch(permission)
        } else {
            playlistViewModel.scanMusic()
        }
    }
}
