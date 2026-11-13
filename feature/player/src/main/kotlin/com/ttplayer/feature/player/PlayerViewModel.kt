package com.ttplayer.feature.player

import androidx.lifecycle.ViewModel
import com.ttplayer.core.player.PlaybackManager
import com.ttplayer.core.database.SongEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class PlayerViewModel(private val playbackManager: PlaybackManager) : ViewModel() {
    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    fun play() {
        playbackManager.play()
        _isPlaying.value = true
    }

    fun pause() {
        playbackManager.pause()
        _isPlaying.value = false
    }

    fun next() = playbackManager.next()
    fun prev() = playbackManager.prev()
    
    fun playSongs(songs: List<SongEntity>, startIndex: Int = 0) {
        playbackManager.playSongs(songs, startIndex)
        _isPlaying.value = true
    }
}
