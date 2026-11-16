package com.ttplayer.playbackservice.cloud

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory

/**
 * 百度网盘在线播放使用的独立 ExoPlayer。
 *
 * 网盘 dlink 对 UA / Referer 有校验，所以这里单独配置 HTTP 数据源，
 * 不复用 MediaSessionService 里播放本地文件的 player。
 */
object CloudPlaybackBridge {

    private const val USER_AGENT = "pan.baidu.com"
    private const val REFERER = "https://pan.baidu.com/"

    @OptIn(UnstableApi::class)
    fun buildCloudReadyPlayer(context: Context): ExoPlayer {
        val headers = mapOf(
            "User-Agent" to USER_AGENT,
            "Referer" to REFERER
        )
        val dataSourceFactory = DefaultHttpDataSource.Factory()
            .setDefaultRequestProperties(headers)
            .setConnectTimeoutMs(15_000)
            .setReadTimeoutMs(20_000)
            .setAllowCrossProtocolRedirects(true)

        return ExoPlayer.Builder(context.applicationContext)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .setUsage(C.USAGE_MEDIA)
                    .build(),
                true
            )
            .setHandleAudioBecomingNoisy(true)
            .build()
    }

    fun playCloudTrack(player: ExoPlayer, title: String, streamUrl: String) {
        val item = MediaItem.Builder()
            .setUri(streamUrl)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(title)
                    .build()
            )
            .build()
        player.setMediaItem(item)
        player.prepare()
        player.play()
    }
}
