package com.ttplayer.core.player

import android.content.ComponentName
import android.content.Context
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import com.ttplayer.core.database.SongEntity

class PlaybackManager(private val context: Context, serviceComponent: ComponentName) {
    private var controllerFuture: ListenableFuture<MediaController>? = null
    var controller: MediaController? = null

    init {
        val sessionToken = SessionToken(context, serviceComponent)
        controllerFuture = MediaController.Builder(context, sessionToken).buildAsync()
        controllerFuture?.addListener({
            controller = controllerFuture?.get()
        }, MoreExecutors.directExecutor())
    }

    fun play() = controller?.play()
    fun pause() = controller?.pause()
    fun next() = controller?.seekToNextMediaItem()
    fun prev() = controller?.seekToPreviousMediaItem()

    fun playSongs(songs: List<SongEntity>, startIndex: Int = 0) {
        val mediaItems = songs.map { song ->
            MediaItem.Builder()
                .setMediaId(song.path)
                .setUri(song.path)
                .build()
        }
        controller?.setMediaItems(mediaItems, startIndex, C.TIME_UNSET)
        controller?.prepare()
        controller?.play()
    }
}
