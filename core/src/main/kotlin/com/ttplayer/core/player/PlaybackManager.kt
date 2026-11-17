package com.ttplayer.core.player

import android.content.ComponentName
import android.content.Context
import android.util.Log
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import com.ttplayer.core.database.SongEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * 播放控制的唯一入口。
 *
 * 由 Application 持有，生命周期与进程一致；界面只观察这里的 StateFlow，
 * 不再自己维护播放状态，避免旋转屏幕或重建 Activity 后状态丢失。
 */
class PlaybackManager(
    context: Context,
    serviceComponent: ComponentName
) {
    private val appContext = context.applicationContext

    private val controllerFuture: ListenableFuture<MediaController> =
        MediaController.Builder(
            appContext,
            SessionToken(appContext, serviceComponent)
        ).buildAsync()

    private var controller: MediaController? = null

    /** 播放服务连接完成前点击列表时的待播队列，连接成功后自动播放。 */
    private var pendingSongs: List<SongEntity>? = null
    private var pendingStartIndex: Int = 0

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var tickerJob: Job? = null

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _currentMediaId = MutableStateFlow<String?>(null)
    val currentMediaId: StateFlow<String?> = _currentMediaId.asStateFlow()

    private val _positionMs = MutableStateFlow(0L)
    val positionMs: StateFlow<Long> = _positionMs.asStateFlow()

    private val _durationMs = MutableStateFlow(0L)
    val durationMs: StateFlow<Long> = _durationMs.asStateFlow()

    private val _volume = MutableStateFlow(1f)
    val volume: StateFlow<Float> = _volume.asStateFlow()

    private val _playMode = MutableStateFlow(PlayMode.SEQUENCE)
    val playMode: StateFlow<PlayMode> = _playMode.asStateFlow()

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _isPlaying.value = isPlaying
            syncPosition()
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            _currentMediaId.value = mediaItem?.mediaId
            _positionMs.value = 0L
            syncPosition()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            if (playbackState == Player.STATE_ENDED) {
                _isPlaying.value = false
            }
            syncPosition()
        }

        override fun onEvents(player: Player, events: Player.Events) {
            val duration = player.duration
            _durationMs.value = if (duration > 0L) duration else 0L
            if (!player.isPlaying) {
                _positionMs.value = player.currentPosition.coerceAtLeast(0L)
            }
        }
    }

    init {
        controllerFuture.addListener(
            {
                runCatching { controllerFuture.get() }
                    .onSuccess { mediaController ->
                        controller = mediaController
                        mediaController.addListener(playerListener)
                        _isPlaying.value = mediaController.isPlaying
                        _currentMediaId.value = mediaController.currentMediaItem?.mediaId
                        _volume.value = mediaController.volume
                        applyPlayMode(_playMode.value)
                        syncPosition()

                        pendingSongs?.let { songs ->
                            val startIndex = pendingStartIndex
                            pendingSongs = null
                            playSongs(songs, startIndex)
                        }
                    }
                    .onFailure { error ->
                        Log.e(TAG, "连接播放服务失败", error)
                    }
            },
            MoreExecutors.directExecutor()
        )

        startTicker()
    }

    fun play() {
        val mediaController = controller ?: return
        when (mediaController.playbackState) {
            Player.STATE_ENDED -> {
                mediaController.seekToDefaultPosition()
                mediaController.prepare()
            }
            Player.STATE_IDLE -> mediaController.prepare()
        }
        mediaController.play()
    }

    fun pause() {
        controller?.pause()
    }

    fun togglePlayPause() {
        if (_isPlaying.value) pause() else play()
    }

    fun stop() {
        // ExoPlayer.stop() 会回到 IDLE，必须重新 prepare 才能播放；
        // 这里用“暂停 + 回到开头”实现经典播放器的停止键，体验更稳。
        val mediaController = controller
        if (mediaController != null) {
            mediaController.pause()
            mediaController.seekTo(0L)
        }
        _isPlaying.value = false
        _positionMs.value = 0L
    }

    fun next() {
        controller?.seekToNextMediaItem()
    }

    fun previous() {
        controller?.seekToPreviousMediaItem()
    }

    fun seekTo(positionMs: Long) {
        val target = positionMs.coerceAtLeast(0L)
        _positionMs.value = target
        controller?.seekTo(target)
    }

    fun setVolume(volume: Float) {
        val target = volume.coerceIn(0f, 1f)
        _volume.value = target
        controller?.volume = target
    }

    /** 顺序播放 → 列表循环 → 单曲循环 → 随机播放 → 顺序播放。 */
    fun cyclePlayMode() {
        applyPlayMode(_playMode.value.next())
    }

    private fun applyPlayMode(mode: PlayMode) {
        _playMode.value = mode
        val mediaController = controller ?: return
        when (mode) {
            PlayMode.SEQUENCE -> {
                mediaController.repeatMode = Player.REPEAT_MODE_OFF
                mediaController.shuffleModeEnabled = false
            }
            PlayMode.LOOP_ALL -> {
                mediaController.repeatMode = Player.REPEAT_MODE_ALL
                mediaController.shuffleModeEnabled = false
            }
            PlayMode.LOOP_ONE -> {
                mediaController.repeatMode = Player.REPEAT_MODE_ONE
                mediaController.shuffleModeEnabled = false
            }
            PlayMode.SHUFFLE -> {
                mediaController.repeatMode = Player.REPEAT_MODE_ALL
                mediaController.shuffleModeEnabled = true
            }
        }
    }

    /**
     * 用播放列表替换当前队列并从 [startIndex] 开始播放。
     * 列表点击、下一首/上一首都由 MediaSession 侧维护，界面不需要重复设置。
     */
    fun playSongs(songs: List<SongEntity>, startIndex: Int = 0) {
        if (songs.isEmpty()) return

        val mediaController = controller
        if (mediaController == null) {
            // 播放服务尚未连接完成，先记下来，连上后自动开始。
            pendingSongs = songs
            pendingStartIndex = startIndex
            return
        }

        val mediaItems = songs.map { song ->
            MediaItem.Builder()
                .setMediaId(song.path)
                .setUri(if (song.path.startsWith("/")) "file://${song.path}" else song.path)
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(song.title)
                        .setArtist(song.artist)
                        .build()
                )
                .build()
        }

        val safeIndex = startIndex.coerceIn(0, mediaItems.lastIndex)
        mediaController.setMediaItems(mediaItems, safeIndex, C.TIME_UNSET)
        mediaController.prepare()
        mediaController.play()

        _positionMs.value = 0L
        _durationMs.value = songs[safeIndex].duration.coerceAtLeast(0L)
    }

    private fun syncPosition() {
        val mediaController = controller ?: return
        _positionMs.value = mediaController.currentPosition.coerceAtLeast(0L)
        val duration = mediaController.duration
        _durationMs.value = if (duration > 0L) duration else 0L
    }

    private fun startTicker() {
        if (tickerJob?.isActive == true) return
        tickerJob = scope.launch {
            while (isActive) {
                val mediaController = controller
                if (mediaController != null && mediaController.isPlaying) {
                    _positionMs.value = mediaController.currentPosition.coerceAtLeast(0L)
                }
                delay(POSITION_TICK_MS)
            }
        }
    }

    fun release() {
        tickerJob?.cancel()
        tickerJob = null
        controller?.removeListener(playerListener)
        controller = null
        _isPlaying.value = false
        _currentMediaId.value = null
        _positionMs.value = 0L
        _durationMs.value = 0L
        MediaController.releaseFuture(controllerFuture)
        scope.cancel()
    }

    private companion object {
        private const val TAG = "PlaybackManager"
        private const val POSITION_TICK_MS = 250L
    }
}
