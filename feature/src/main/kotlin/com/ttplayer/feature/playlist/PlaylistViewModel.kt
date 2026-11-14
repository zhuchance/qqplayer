package com.ttplayer.feature.playlist

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ttplayer.core.database.SongEntity
import com.ttplayer.feature.library.MusicScanner
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PlaylistUiState(
    val songs: List<SongEntity> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

class PlaylistViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(PlaylistUiState())
    val uiState: StateFlow<PlaylistUiState> = _uiState.asStateFlow()

    fun scanMusic() {
        if (_uiState.value.isLoading) return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            runCatching { MusicScanner.scanLocalMusic(getApplication<Application>()) }
                .onSuccess { songs ->
                    _uiState.update { it.copy(songs = songs, isLoading = false) }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = error.message ?: "扫描本地音乐失败"
                        )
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
