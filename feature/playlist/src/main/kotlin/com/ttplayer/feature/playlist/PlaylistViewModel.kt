package com.ttplayer.feature.playlist

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ttplayer.core.database.SongEntity
import com.ttplayer.feature.library.MusicScanner
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class PlaylistViewModel(application: Application) : AndroidViewModel(application) {
    private val _songs = MutableStateFlow<List<SongEntity>>(emptyList())
    val songs: StateFlow<List<SongEntity>> = _songs.asStateFlow()

    fun scanMusic() {
        viewModelScope.launch {
            val scannedSongs = MusicScanner.scanLocalMusic(getApplication<Application>())
            _songs.value = scannedSongs
        }
    }
}
