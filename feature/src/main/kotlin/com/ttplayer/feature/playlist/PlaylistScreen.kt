package com.ttplayer.feature.playlist

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ttplayer.core.database.SongEntity
import com.ttplayer.feature.ui.ClassicTextButton
import com.ttplayer.feature.ui.ClassicWindow
import com.ttplayer.feature.ui.formatDuration
import com.ttplayer.feature.ui.lcdFontFamily
import com.ttplayer.feature.ui.toSkinColor
import com.ttplayer.skinengine.model.SkinPalette

/**
 * 千千静听经典播放列表窗口。
 * 空列表、加载中、出错、正常列表四种状态都有对应提示。
 */
@Composable
fun PlaylistScreen(
    palette: SkinPalette,
    songs: List<SongEntity>,
    currentSongPath: String?,
    isLoading: Boolean,
    errorMessage: String?,
    onSongClick: (Int) -> Unit,
    onDeleteSong: (SongEntity) -> Unit,
    onRetry: () -> Unit,
    onScan: () -> Unit,
    onAddFromCloud: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    ClassicWindow(
        title = "播放列表 · ${songs.size} 首",
        palette = palette,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "音乐库（本地 + 网盘）",
                color = palette.textSecondary.toSkinColor(),
                fontSize = 9.sp,
                maxLines = 1,
                modifier = Modifier.weight(1f)
            )
            ClassicTextButton(
                text = "☁ 添加",
                palette = palette,
                onClick = onAddFromCloud,
                modifier = Modifier.width(44.dp),
                fontSize = 9.sp
            )
            Spacer(modifier = Modifier.width(4.dp))
            ClassicTextButton(
                text = "重新扫描",
                palette = palette,
                onClick = onScan,
                modifier = Modifier.width(54.dp),
                fontSize = 9.sp
            )
        }

        Spacer(modifier = Modifier.height(3.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(17.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            palette.buttonFace.toSkinColor(),
                            palette.panelBackgroundEnd.toSkinColor()
                        )
                    )
                )
                .border(1.dp, palette.panelBorderDark.toSkinColor())
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "#",
                color = palette.textSecondary.toSkinColor(),
                fontSize = 9.sp,
                modifier = Modifier.width(24.dp)
            )
            Text(
                text = "歌曲标题",
                color = palette.textPrimary.toSkinColor(),
                fontSize = 9.sp,
                maxLines = 1,
                modifier = Modifier.weight(1.4f)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "歌手",
                color = palette.textPrimary.toSkinColor(),
                fontSize = 9.sp,
                maxLines = 1,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "时长",
                color = palette.textSecondary.toSkinColor(),
                fontSize = 9.sp,
                textAlign = TextAlign.End,
                modifier = Modifier.width(38.dp)
            )
        }

        Spacer(modifier = Modifier.height(2.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(palette.listBackground.toSkinColor())
                .border(1.dp, palette.panelBorderDark.toSkinColor())
        ) {
            when {
                isLoading -> CenteredMessage(
                    palette = palette,
                    title = "正在扫描本地音乐…",
                    detail = "首次扫描可能需要几秒钟"
                )
                errorMessage != null -> CenteredMessage(
                    palette = palette,
                    title = "扫描失败",
                    detail = errorMessage,
                    actionText = "重试",
                    onAction = onRetry
                )
                songs.isEmpty() -> CenteredMessage(
                    palette = palette,
                    title = "没有找到本地音乐",
                    detail = "请确认已授予音频读取权限，并且设备中已有音乐文件。",
                    actionText = "扫描",
                    onAction = onScan
                )
                else -> SongList(
                    palette = palette,
                    songs = songs,
                    currentSongPath = currentSongPath,
                    onSongClick = onSongClick,
                    onDeleteSong = onDeleteSong
                )
            }
        }
    }
}

@Composable
private fun SongList(
    palette: SkinPalette,
    songs: List<SongEntity>,
    currentSongPath: String?,
    onSongClick: (Int) -> Unit,
    onDeleteSong: (SongEntity) -> Unit
) {
    LazyColumn(modifier = Modifier.fillMaxSize()) {
        itemsIndexed(songs, key = { _, song -> "${song.sourceType}:${song.path}" }) { index, song ->
            val isCurrent = song.path == currentSongPath
            val background = when {
                isCurrent -> palette.listSelection.toSkinColor()
                index % 2 == 0 -> palette.listBackground.toSkinColor()
                else -> palette.listRowAlt.toSkinColor()
            }
            val titleColor = palette.textPrimary.toSkinColor()
            val secondaryColor = if (isCurrent) {
                palette.textPrimary.toSkinColor()
            } else {
                palette.textSecondary.toSkinColor()
            }
            val interactionSource = remember { MutableInteractionSource() }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(22.dp)
                    .background(background)
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null
                    ) { onSongClick(index) }
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isCurrent) "▶" else "%02d".format(index + 1),
                    color = if (isCurrent) palette.accent.toSkinColor() else palette.textSecondary.toSkinColor(),
                    fontSize = 9.sp,
                    maxLines = 1,
                    modifier = Modifier.width(24.dp)
                )
                Text(
                    text = if (song.sourceType == "BAIDU") "☁ ${song.title}" else song.title,
                    color = titleColor,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1.4f)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = song.artist,
                    color = secondaryColor,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = formatDuration(song.duration),
                    color = palette.textSecondary.toSkinColor(),
                    fontSize = 9.sp,
                    fontFamily = lcdFontFamily,
                    maxLines = 1,
                    textAlign = TextAlign.End,
                    modifier = Modifier.width(34.dp)
                )
                if (song.sourceType == "BAIDU") {
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(
                        text = "✕",
                        color = palette.accent.toSkinColor(),
                        fontSize = 10.sp,
                        maxLines = 1,
                        modifier = Modifier
                            .width(16.dp)
                            .clickable { onDeleteSong(song) }
                    )
                }
            }
        }
    }
}

@Composable
private fun CenteredMessage(
    palette: SkinPalette,
    title: String,
    detail: String? = null,
    actionText: String? = null,
    onAction: (() -> Unit)? = null
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = title,
            color = palette.textPrimary.toSkinColor(),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
        if (detail != null) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = detail,
                color = palette.textSecondary.toSkinColor(),
                fontSize = 9.sp,
                textAlign = TextAlign.Center,
                lineHeight = 13.sp
            )
        }
        if (actionText != null && onAction != null) {
            Spacer(modifier = Modifier.height(8.dp))
            ClassicTextButton(
                text = actionText,
                palette = palette,
                onClick = onAction,
                modifier = Modifier.width(52.dp)
            )
        }
    }
}
