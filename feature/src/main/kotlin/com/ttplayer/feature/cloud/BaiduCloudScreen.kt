package com.ttplayer.feature.cloud

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.window.Dialog
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ttplayer.feature.ui.ClassicTextButton
import com.ttplayer.feature.ui.ClassicWindow
import com.ttplayer.feature.ui.classicInset
import com.ttplayer.feature.ui.toSkinColor
import com.ttplayer.skinengine.model.SkinPalette
import kotlinx.coroutines.launch

/**
 * 百度网盘面板，作为主界面的一个可切换内容区。
 * 沿用经典皮肤配色；选歌后通过 [onSelectFile] 交给上层统一缓存并播放。
 */
@Composable
fun BaiduCloudScreen(
    palette: SkinPalette,
    initialToken: String,
    cachingName: String? = null,
    onSaveToken: (String) -> Unit,
    onSelectFile: (token: String, file: BaiduCloudFile) -> Unit,
    modifier: Modifier = Modifier
) {
    var token by rememberSaveable { mutableStateOf(initialToken) }
    var currentDir by rememberSaveable { mutableStateOf("/") }
    var files by remember { mutableStateOf<List<BaiduCloudFile>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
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

    LaunchedEffect(initialToken) {
        if (initialToken.isNotBlank() && token.isBlank()) {
            token = initialToken
        }
        if (initialToken.isNotBlank() && files.isEmpty() && !loading) {
            load("/")
        }
    }

    ClassicWindow(
        title = "百度网盘 · ${if (currentDir == "/") "根目录" else currentDir}",
        palette = palette,
        modifier = modifier
    ) {
        // access_token 输入
        Text(
            text = "access_token",
            color = palette.textSecondary.toSkinColor(),
            fontSize = 9.sp,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(2.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(24.dp)
                .classicInset(palette)
                .padding(horizontal = 6.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            BasicTextField(
                value = token,
                onValueChange = { token = it },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                textStyle = TextStyle(
                    color = palette.displayText.toSkinColor(),
                    fontSize = 10.sp
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            ClassicTextButton(
                text = "保存并连接",
                palette = palette,
                onClick = {
                    val trimmed = token.trim()
                    token = trimmed
                    onSaveToken(trimmed)
                    load(currentDir)
                },
                modifier = Modifier.width(64.dp),
                fontSize = 9.sp
            )
            ClassicTextButton(
                text = "刷新",
                palette = palette,
                onClick = { load(currentDir) },
                modifier = Modifier.width(38.dp),
                fontSize = 9.sp
            )
            if (currentDir != "/") {
                ClassicTextButton(
                    text = "上一级",
                    palette = palette,
                    onClick = { load(parentDirectory(currentDir)) },
                    modifier = Modifier.width(44.dp),
                    fontSize = 9.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        val status = when {
            cachingName != null -> "正在缓存：$cachingName"
            loading -> "正在读取目录…"
            errorMessage != null -> errorMessage
            else -> null
        }
        if (status != null) {
            Text(
                text = status,
                color = if (errorMessage != null && cachingName == null && !loading) {
                    palette.accent.toSkinColor()
                } else {
                    palette.textSecondary.toSkinColor()
                },
                fontSize = 9.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(3.dp))
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(palette.listBackground.toSkinColor())
                .border(1.dp, palette.panelBorderDark.toSkinColor())
        ) {
            when {
                files.isEmpty() && !loading -> Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (token.isBlank()) "尚未连接" else "没有可播放的音频文件",
                        color = palette.textPrimary.toSkinColor(),
                        fontSize = 11.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "填写 token 后连接，点击歌曲即缓存并播放",
                        color = palette.textSecondary.toSkinColor(),
                        fontSize = 9.sp
                    )
                }
                else -> LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(files, key = { it.fsId }) { file ->
                        CloudFileRow(
                            file = file,
                            palette = palette,
                            isCaching = cachingName == file.name,
                            onClick = {
                                if (file.isDir) {
                                    load(file.path)
                                } else {
                                    val accessToken = token.trim()
                                    if (accessToken.isBlank()) {
                                        errorMessage = "请先填写百度网盘 access_token"
                                    } else {
                                        errorMessage = null
                                        onSelectFile(accessToken, file)
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CloudFileRow(
    file: BaiduCloudFile,
    palette: SkinPalette,
    isCaching: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(22.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = when {
                isCaching -> "◌"
                file.isDir -> "▸"
                else -> "♪"
            },
            color = if (isCaching) palette.accent.toSkinColor() else palette.textSecondary.toSkinColor(),
            fontSize = 11.sp,
            maxLines = 1,
            modifier = Modifier.width(20.dp)
        )
        Text(
            text = file.name,
            color = palette.textPrimary.toSkinColor(),
            fontSize = 10.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = if (file.isDir) "目录" else formatSize(file.size),
            color = palette.textSecondary.toSkinColor(),
            fontSize = 9.sp,
            maxLines = 1,
            modifier = Modifier.width(52.dp)
        )
    }
}

private fun parentDirectory(path: String): String {
    val trimmed = path.trimEnd('/')
    if (trimmed.isEmpty()) return "/"
    val index = trimmed.lastIndexOf('/')
    return if (index <= 0) "/" else trimmed.substring(0, index)
}

private fun formatSize(bytes: Long): String {
    if (bytes <= 0L) return "未知"
    val megabytes = bytes / 1024.0 / 1024.0
    return if (megabytes >= 1.0) {
        "%.1f MB".format(megabytes)
    } else {
        "%.0f KB".format(bytes / 1024.0)
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// BaiduCloudPicker：在播放列表界面内嵌弹层，选歌后不需要切换 panel。
// ─────────────────────────────────────────────────────────────────────────────

/**
 * 以 Dialog 形式弹出的百度网盘文件选择器。
 * 供 PlaylistScreen 顶部"☁ 添加"按钮调用，不影响原有 BaiduCloudScreen 全屏版。
 */
@Composable
fun BaiduCloudPicker(
    palette: SkinPalette,
    initialToken: String,
    cachingName: String? = null,
    onSaveToken: (String) -> Unit,
    onSelectFile: (token: String, file: BaiduCloudFile) -> Unit,
    onDismiss: () -> Unit
) {
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        androidx.compose.foundation.layout.Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.85f)
                .background(
                    palette.windowBackground.toSkinColor(),
                    androidx.compose.foundation.shape.RoundedCornerShape(4.dp)
                )
                .border(
                    1.dp,
                    palette.panelBorderDark.toSkinColor(),
                    androidx.compose.foundation.shape.RoundedCornerShape(4.dp)
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(8.dp)
            ) {
                // 标题栏
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(28.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "☁ 百度网盘 · 选择歌曲",
                        color = palette.textPrimary.toSkinColor(),
                        fontSize = 11.sp,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    ClassicTextButton(
                        text = "✕ 关闭",
                        palette = palette,
                        onClick = onDismiss,
                        modifier = Modifier.width(52.dp),
                        fontSize = 9.sp
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                // 复用 BaiduCloudScreen 的完整内容（不含外层 ClassicWindow）
                BaiduCloudScreen(
                    palette = palette,
                    initialToken = initialToken,
                    cachingName = cachingName,
                    onSaveToken = onSaveToken,
                    onSelectFile = { token, file ->
                        onSelectFile(token, file)
                        onDismiss()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
            }
        }
    }
}
