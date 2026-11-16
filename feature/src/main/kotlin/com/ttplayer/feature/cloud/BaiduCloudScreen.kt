package com.ttplayer.feature.cloud

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

/**
 * 百度网盘音乐页面。
 *
 * 用户粘贴 access_token 后，读取网盘根目录（可进入子目录），
 * 点击音频文件时解析 dlink 并交给 [onPlayStream] 播放。
 */
@Composable
fun BaiduCloudScreen(
    initialToken: String,
    onSaveToken: (String) -> Unit,
    onPlayStream: (title: String, streamUrl: String, fsId: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var token by rememberSaveable { mutableStateOf(initialToken) }
    var currentDir by rememberSaveable { mutableStateOf("/") }
    var files by remember { mutableStateOf<List<BaiduCloudFile>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var playingId by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun load(directory: String) {
        val accessToken = token.trim()
        if (accessToken.isBlank()) {
            errorMessage = "请先填写百度网盘 access_token"
            return
        }
        loading = true
        errorMessage = null
        scope.launch {
            runCatching { BaiduPanApi.listDirectory(accessToken, directory) }
                .onSuccess { result ->
                    files = result
                    currentDir = directory
                    loading = false
                }
                .onFailure { throwable ->
                    loading = false
                    errorMessage = throwable.message ?: "读取百度网盘目录失败"
                }
        }
    }

    fun play(file: BaiduCloudFile) {
        val accessToken = token.trim()
        if (accessToken.isBlank()) {
            errorMessage = "请先填写百度网盘 access_token"
            return
        }
        playingId = file.fsId
        errorMessage = null
        scope.launch {
            runCatching { BaiduPanApi.resolveStreamUrl(accessToken, file) }
                .onSuccess { streamUrl -> onPlayStream(file.name, streamUrl, file.fsId) }
                .onFailure { throwable ->
                    errorMessage = throwable.message ?: "获取播放地址失败"
                }
            playingId = null
        }
    }

    LaunchedEffect(initialToken) {
        if (initialToken.isNotBlank() && token.isBlank()) {
            token = initialToken
        }
        if (initialToken.isNotBlank() && files.isEmpty() && !loading) {
            load("/")
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "百度网盘",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "填写 access_token 后读取网盘音乐，支持进入目录和在线播放。",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        OutlinedTextField(
            value = token,
            onValueChange = { token = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("access_token") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation()
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = {
                    val trimmed = token.trim()
                    token = trimmed
                    onSaveToken(trimmed)
                    load(currentDir)
                },
                enabled = !loading
            ) {
                Text(if (loading) "连接中…" else "保存并连接")
            }
            TextButton(
                onClick = { load(currentDir) },
                enabled = !loading
            ) {
                Text("刷新")
            }
            if (currentDir != "/") {
                TextButton(
                    onClick = { load(parentDirectory(currentDir)) },
                    enabled = !loading
                ) {
                    Text("上一级")
                }
            }
        }

        if (currentDir != "/") {
            Text(
                text = "当前目录：$currentDir",
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (loading) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        errorMessage?.let { message ->
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = message,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            if (files.isEmpty() && !loading) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (token.isBlank()) "尚未连接" else "没有找到可播放的音频文件",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.size(4.dp))
                    Text(
                        text = "请确认 token 有效，并且当前目录下有 mp3/flac 等音乐文件。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(files, key = { it.fsId }) { file ->
                        CloudFileRow(
                            file = file,
                            isBusy = playingId == file.fsId,
                            onClick = {
                                if (file.isDir) {
                                    load(file.path)
                                } else {
                                    play(file)
                                }
                            }
                        )
                    }
                }
            }
        }

        Text(
            text = "提示：access_token 只保存在本机数据库；播放地址有时效，失效后重新点击歌曲即可。",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun CloudFileRow(
    file: BaiduCloudFile,
    isBusy: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.small,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (file.isDir) "📁" else "🎵",
                fontSize = 18.sp
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = file.name,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (file.isDir) "文件夹" else formatSize(file.size),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            if (isBusy) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp
                )
            } else {
                Text(
                    text = if (file.isDir) "进入" else "播放",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

private fun parentDirectory(path: String): String {
    val trimmed = path.trimEnd('/')
    if (trimmed.isEmpty()) return "/"
    val index = trimmed.lastIndexOf('/')
    return if (index <= 0) "/" else trimmed.substring(0, index)
}

private fun formatSize(bytes: Long): String {
    if (bytes <= 0L) return "未知大小"
    val megabytes = bytes / 1024.0 / 1024.0
    return if (megabytes >= 1.0) {
        "%.1f MB".format(megabytes)
    } else {
        "%.0f KB".format(bytes / 1024.0)
    }
}
