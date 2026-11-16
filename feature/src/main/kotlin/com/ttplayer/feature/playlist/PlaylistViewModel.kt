package com.ttplayer.feature.playlist

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ttplayer.core.database.SongEntity
import com.ttplayer.core.database.AppDatabase
import com.ttplayer.feature.library.MusicScanner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class PlaylistUiState(
    val songs: List<SongEntity> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

class PlaylistViewModel(
    application: Application,
    private val database: AppDatabase
) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(PlaylistUiState())
    val uiState: StateFlow<PlaylistUiState> = _uiState.asStateFlow()

    private val songDao by lazy { database.songDao() }

    fun scanMusic() {
        if (_uiState.value.isLoading) return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            runCatching {
                val local = MusicScanner.scanLocalMusic(getApplication())
                val cloud = withContext(Dispatchers.IO) {
                    runCatching { songDao.getSongsBySource("BAIDU", includeLocal = false) }
                        .getOrDefault(emptyList())
                }
                // 本地以 path 去重，云端歌曲不覆盖本地同 path（理论上 path 前缀不同）。
                val merged = LinkedHashMap<String, SongEntity>(local.size + cloud.size)
                local.forEach { merged[it.path] = it }
                cloud.forEach { merged.putIfAbsent(it.path, it) }
                merged.values.toList()
            }.onSuccess { songs ->
                _uiState.update { it.copy(songs = songs, isLoading = false) }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = error.message ?: "扫描本地音乐失败"
                    )
                }
            }
        }
    }

    /**
     * 点播百度网盘歌曲后调用：把云端歌曲写入库（已存在则忽略），
     * 并刷新当前列表，使其立刻出现在播放列表里。
     */
    fun upsertCloudSong(song: SongEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { songDao.insertSongs(song) }
            val cloud = runCatching { songDao.getSongsBySource("BAIDU", includeLocal = false) }
                .getOrDefault(emptyList())
            withContext(Dispatchers.Main) {
                _uiState.update { state ->
                    val merged = LinkedHashMap<String, SongEntity>(state.songs.size + cloud.size)
                    state.songs.forEach { merged[it.path] = it }
                    cloud.forEach { merged.putIfAbsent(it.path, it) }
                    state.copy(songs = merged.values.toList())
                }
            }
        }
    }

    fun onPermissionDenied() {
        _uiState.update {
            it.copy(
                isLoading = false,
                errorMessage = "没有音频读取权限，无法扫描本地音乐"
            )
        }
    }
}
