package com.ttplayer.feature.player

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ttplayer.core.database.SongEntity
import com.ttplayer.core.player.PlayMode
import com.ttplayer.feature.ui.ClassicSpectrum
import com.ttplayer.feature.ui.ClassicSlider
import com.ttplayer.feature.ui.ClassicTextButton
import com.ttplayer.feature.ui.ClassicWindow
import com.ttplayer.feature.ui.TransportButton
import com.ttplayer.feature.ui.TransportIcon
import com.ttplayer.feature.ui.classicInset
import com.ttplayer.feature.ui.formatDuration
import com.ttplayer.feature.ui.formatTime
import com.ttplayer.feature.ui.lcdFontFamily
import com.ttplayer.feature.ui.toSkinColor
import com.ttplayer.skinengine.model.SkinPalette

/**
 * 千千静听经典主窗口。所有颜色来自 [SkinPalette]，组件本身不写死配色。
 */
@Composable
fun ClassicPlayerScreen(
    palette: SkinPalette,
    isPlaying: Boolean,
    currentSong: SongEntity?,
    positionMs: Long,
    durationMs: Long,
    volume: Float,
    playMode: PlayMode,
    onPlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onStop: () -> Unit,
    onSeek: (Long) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onCyclePlayMode: () -> Unit,
    onScan: () -> Unit,
    onNextSkin: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hasSong = currentSong != null
    val totalMs = when {
        durationMs > 0L -> durationMs
        currentSong != null && currentSong.duration > 0L -> currentSong.duration
        else -> 0L
    }
    val progress = if (totalMs > 0L) {
        (positionMs.toFloat() / totalMs).coerceIn(0f, 1f)
    } else {
        0f
    }

    val title = currentSong?.title ?: "千千静听"
    val subtitle = when {
        currentSong == null -> "扫描本地音乐，开始经典播放"
        currentSong.artist.isBlank() -> currentSong.album.ifBlank { "未知专辑" }
        currentSong.album.isBlank() -> currentSong.artist
        else -> "${currentSong.artist} · ${currentSong.album}"
    }

    ClassicWindow(
        title = "TTPlayer 千千静听 · ${palette.name}",
        palette = palette,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = title,
                    color = palette.textPrimary.toSkinColor(),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = palette.textSecondary.toSkinColor(),
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "模式：${playMode.label}",
                    color = palette.accent.toSkinColor(),
                    fontSize = 9.sp,
                    maxLines = 1
                )
            }

            Column(
                modifier = Modifier
                    .width(86.dp)
                    .height(54.dp)
                    .classicInset(palette)
                    .padding(horizontal = 6.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = formatTime(positionMs),
                    color = palette.displayText.toSkinColor(),
                    fontSize = 16.sp,
                    fontFamily = lcdFontFamily,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                Text(
                    text = "/ ${formatDuration(totalMs)}",
                    color = palette.displayTextMuted.toSkinColor(),
                    fontSize = 9.sp,
                    fontFamily = lcdFontFamily,
                    maxLines = 1
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        ClassicSpectrum(
            isPlaying = isPlaying && hasSong,
            palette = palette,
            modifier = Modifier
                .fillMaxWidth()
                .height(36.dp)
                .border(1.dp, palette.panelBorderDark.toSkinColor())
        )

        Spacer(modifier = Modifier.height(4.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = formatTime(positionMs),
                color = palette.textSecondary.toSkinColor(),
                fontSize = 9.sp,
                fontFamily = lcdFontFamily,
                maxLines = 1,
                modifier = Modifier.width(34.dp)
            )
            ClassicSlider(
                value = progress,
                onValueChange = { fraction ->
                    if (totalMs > 0L) {
                        onSeek((fraction * totalMs).toLong())
                    }
                },
                palette = palette,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = formatDuration(totalMs),
                color = palette.textSecondary.toSkinColor(),
                fontSize = 9.sp,
                fontFamily = lcdFontFamily,
                maxLines = 1,
                textAlign = TextAlign.End,
                modifier = Modifier.width(38.dp)
            )
        }

        Spacer(modifier = Modifier.height(5.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            ClassicTextButton(
                text = playMode.shortLabel(),
                palette = palette,
                onClick = onCyclePlayMode,
                modifier = Modifier.width(32.dp),
                fontSize = 9.sp
            )
            TransportButton(
                icon = TransportIcon.PREVIOUS,
                palette = palette,
                onClick = onPrevious,
                enabled = hasSong
            )
            TransportButton(
                icon = if (isPlaying) TransportIcon.PAUSE else TransportIcon.PLAY,
                palette = palette,
                onClick = onPlayPause,
                enabled = hasSong,
                highlighted = true
            )
            TransportButton(
                icon = TransportIcon.STOP,
                palette = palette,
                onClick = onStop,
                enabled = hasSong
            )
            TransportButton(
                icon = TransportIcon.NEXT,
                palette = palette,
                onClick = onNext,
                enabled = hasSong
            )

            Spacer(modifier = Modifier.width(2.dp))
            Text(
                text = "音量",
                color = palette.textSecondary.toSkinColor(),
                fontSize = 9.sp,
                maxLines = 1
            )
            ClassicSlider(
                value = volume,
                onValueChange = onVolumeChange,
                palette = palette,
                modifier = Modifier.width(42.dp)
            )

            Spacer(modifier = Modifier.weight(1f))

            ClassicTextButton(
                text = "扫描",
                palette = palette,
                onClick = onScan,
                modifier = Modifier.width(34.dp),
                fontSize = 9.sp
            )
            ClassicTextButton(
                text = "换肤",
                palette = palette,
                onClick = onNextSkin,
                modifier = Modifier.width(34.dp),
                fontSize = 9.sp
            )
        }
    }
}

private fun PlayMode.shortLabel(): String = when (this) {
    PlayMode.SEQUENCE -> "顺序"
    PlayMode.LOOP_ALL -> "循环"
    PlayMode.LOOP_ONE -> "单曲"
    PlayMode.SHUFFLE -> "随机"
}
