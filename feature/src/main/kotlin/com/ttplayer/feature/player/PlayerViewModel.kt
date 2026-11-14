package com.ttplayer.feature.player

import androidx.lifecycle.ViewModel
import com.ttplayer.core.database.SongEntity
import com.ttplayer.core.player.PlayMode
import com.ttplayer.core.player.PlaybackManager
import kotlinx.coroutines.flow.StateFlow

class PlayerViewModel(private val playbackManager: PlaybackManager) : ViewModel() {

    val isPlaying: StateFlow<Boolean> = playbackManager.isPlaying

    val currentMediaId: StateFlow<String?> = playbackManager.currentMediaId

    val positionMs: StateFlow<Long> = playbackManager.positionMs

    val durationMs: StateFlow<Long> = playbackManager.durationMs

    val volume: StateFlow<Float> = playbackManager.volume

    val playMode: StateFlow<PlayMode> = playbackManager.playMode

    fun togglePlayPause() = playbackManager.togglePlayPause()

    fun play() = playbackManager.play()

    fun pause() = playbackManager.pause()

    fun stop() = playbackManager.stop()

    fun next() = playbackManager.next()

    fun previous() = playbackManager.previous()

    fun seekTo(positionMs: Long) = playbackManager.seekTo(positionMs)

    fun setVolume(volume: Float) = playbackManager.setVolume(volume)

    fun cyclePlayMode() = playbackManager.cyclePlayMode()

    fun playSongs(songs: List<SongEntity>, startIndex: Int = 0) {
        playbackManager.playSongs(songs, startIndex)
    }
}
