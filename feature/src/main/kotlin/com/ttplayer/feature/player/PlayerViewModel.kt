package com.ttplayer.feature.player

import androidx.lifecycle.ViewModel
import com.ttplayer.core.database.SongEntity
import com.ttplayer.core.player.PlaybackManager
import kotlinx.coroutines.flow.StateFlow

class PlayerViewModel(private val playbackManager: PlaybackManager) : ViewModel() {

    val isPlaying: StateFlow<Boolean> = playbackManager.isPlaying

    val currentMediaId: StateFlow<String?> = playbackManager.currentMediaId

    fun togglePlayPause() = playbackManager.togglePlayPause()

    fun play() = playbackManager.play()

    fun pause() = playbackManager.pause()

    fun next() = playbackManager.next()

    fun previous() = playbackManager.previous()

    fun playSongs(songs: List<SongEntity>, startIndex: Int = 0) {
        playbackManager.playSongs(songs, startIndex)
    }
}
