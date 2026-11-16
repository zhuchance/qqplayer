package com.ttplayer.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.annotation.OptIn
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.media3.common.util.UnstableApi
import androidx.room.Room
import com.ttplayer.core.database.AppDatabase
import com.ttplayer.core.database.CloudAccountEntity
import com.ttplayer.core.database.SongEntity
import com.ttplayer.core.database.migrations.MIGRATION_1_2
import com.ttplayer.feature.cloud.BaiduCloudScreen
import com.ttplayer.feature.player.ClassicPlayerScreen
import com.ttplayer.playbackservice.cloud.CloudPlaybackBridge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    TTPlayerMainApp()
                }
            }
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
fun TTPlayerMainApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val database = remember {
        Room.databaseBuilder(context, AppDatabase::class.java, "ttplayer.db")
            .addMigrations(MIGRATION_1_2)
            .build()
    }

    val cloudPlayer = remember {
        CloudPlaybackBridge.buildCloudReadyPlayer(context)
    }

    DisposableEffect(Unit) {
        onDispose {
            cloudPlayer.release()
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
                0 -> ClassicPlayerScreen()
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
                        CloudPlaybackBridge.playCloudTrack(cloudPlayer, title, streamUrl)
                        scope.launch(Dispatchers.IO) {
                            database.songDao().insertSongs(
                                SongEntity(
                                    path = "baidu://$fsId",
                                    title = title.substringBeforeLast('.'),
                                    artist = "百度网盘",
                                    album = "云端曲库",
                                    duration = 0L,
                                    sourceType = "BAIDU",
                                    cloudFileId = fsId
                                )
                            )
                        }
                    }
                )
            }
        }
    }
}
