package com.ttplayer.feature.playlist

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ttplayer.core.database.AppDatabase
import com.ttplayer.core.database.SongEntity
import com.ttplayer.feature.cloud.BaiduCloudFile
import com.ttplayer.feature.cloud.CloudSongCache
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
    /** 正在缓存的网盘歌曲名，null 表示空闲。 */
    val cachingName: String? = null,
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
                val cloud = withContext(Dispatchers.IO) { songDao.getAllSongsForCloud() }
                mergeSongs(local, cloud)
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
     * 选播网盘歌曲：下载缓存到本地 → 生成真实 path 的歌曲 → 入库 → 刷新列表。
     * 返回新歌曲在列表中的位置，供调用方立即播放。
     */
    suspend fun addCloudSong(
        token: String,
        file: BaiduCloudFile,
        onProgress: ((Float) -> Unit)? = null
    ): Int = withContext(Dispatchers.IO) {
        _uiState.update { it.copy(cachingName = file.name, errorMessage = null) }
        try {
            val localPath = CloudSongCache.ensureCached(getApplication(), token, file, onProgress)
            val durationMs = runCatching {
                android.media.MediaMetadataRetriever().use { mmr ->
                    mmr.setDataSource(localPath)
                    mmr.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)
                        ?.toLong() ?: 0L
                }
            }.getOrDefault(0L)
            val song = SongEntity(
                path = localPath,
                title = file.name.substringBeforeLast('.'),
                artist = "百度网盘",
                album = "云端曲库",
                duration = durationMs,
                sourceType = "BAIDU",
                cloudFileId = file.fsId
            )
            songDao.insertSongs(song)

            // 复用当前列表里的本地歌曲，不重新扫描（避免权限状态变化导致列表清空）。
            val local = _uiState.value.songs.filter { it.sourceType != "BAIDU" }
            val cloud = songDao.getAllSongsForCloud()
            val songs = mergeSongs(local, cloud)
            withContext(Dispatchers.Main) {
                _uiState.update { it.copy(songs = songs, cachingName = null) }
            }
            songs.indexOfFirst { it.path == localPath }.coerceAtLeast(0)
        } catch (error: Throwable) {
            withContext(Dispatchers.Main) {
                _uiState.update {
                    it.copy(
                        cachingName = null,
                        errorMessage = error.message ?: "缓存网盘歌曲失败"
                    )
                }
            }
            throw error
        }
    }

    /** 从列表和数据库移除歌曲；云端歌曲同时删除本地缓存文件。 */
    fun deleteSong(song: SongEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                songDao.deleteByPath(song.path)
                if (song.sourceType == "BAIDU") {
                    CloudSongCache.deleteCached(getApplication(), song.path)
                }
            }
            // 本地部分直接沿用当前列表；云端部分以数据库为准，确保删除同步。
            val local = _uiState.value.songs.filter { it.sourceType != "BAIDU" }
            val cloud = songDao.getAllSongsForCloud()
            val songs = mergeSongs(local, cloud)
            withContext(Dispatchers.Main) {
                _uiState.update { it.copy(songs = songs) }
            }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    private fun mergeSongs(local: List<SongEntity>, cloud: List<SongEntity>): List<SongEntity> {
        val merged = LinkedHashMap<String, SongEntity>(local.size + cloud.size)
        local.forEach { merged[it.path] = it }
        cloud.forEach { merged[it.path] = it }
        return merged.values.toList()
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
