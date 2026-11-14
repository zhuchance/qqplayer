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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * 播放控制的唯一入口。
 *
 * 由 Application 持有，生命周期与进程一致；界面只观察 [isPlaying] / [currentMediaId]，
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

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _currentMediaId = MutableStateFlow<String?>(null)
    val currentMediaId: StateFlow<String?> = _currentMediaId.asStateFlow()

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _isPlaying.value = isPlaying
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            _currentMediaId.value = mediaItem?.mediaId
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            if (playbackState == Player.STATE_ENDED) {
                _isPlaying.value = false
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
    }

    fun play() {
        controller?.play()
    }

    fun pause() {
        controller?.pause()
    }

    fun togglePlayPause() {
        if (_isPlaying.value) pause() else play()
    }

    fun next() {
        controller?.seekToNextMediaItem()
    }

    fun previous() {
        controller?.seekToPreviousMediaItem()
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
                .setUri(song.path)
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(song.title)
                        .setArtist(song.artist)
                        .build()
                )
                .build()
        }

        mediaController.setMediaItems(
            mediaItems,
            startIndex.coerceIn(0, mediaItems.lastIndex),
            C.TIME_UNSET
        )
        mediaController.prepare()
        mediaController.play()
    }

    fun release() {
        controller?.removeListener(playerListener)
        controller = null
        _isPlaying.value = false
        _currentMediaId.value = null
        MediaController.releaseFuture(controllerFuture)
    }

    private companion object {
        private const val TAG = "PlaybackManager"
    }
}
