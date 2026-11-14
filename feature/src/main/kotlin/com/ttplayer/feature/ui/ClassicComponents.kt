package com.ttplayer.feature.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ttplayer.skinengine.model.SkinPalette
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/** 把皮肤里的 ARGB Int 转成 Compose Color。 */
fun Int.toSkinColor(): Color = Color(this)

/**
 * 千千静听经典双窗口容器：深色外框 + 亮色内斜面 + 金属渐变面板 + 蓝色标题栏。
 */
@Composable
fun ClassicWindow(
    title: String,
    palette: SkinPalette,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .background(palette.windowBackground.toSkinColor())
            .border(1.dp, palette.panelBorderDark.toSkinColor())
            .padding(1.dp)
            .background(
                Brush.verticalGradient(
                    listOf(
                        palette.panelBackground.toSkinColor(),
                        palette.panelBackgroundEnd.toSkinColor()
                    )
                )
            )
            .border(
                1.dp,
                palette.panelBorderLight.toSkinColor().copy(alpha = 0.45f)
            )
            .padding(4.dp)
    ) {
        TitleBar(title = title, palette = palette)
        Spacer(modifier = Modifier.height(4.dp))
        content()
    }
}

@Composable
private fun TitleBar(title: String, palette: SkinPalette) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(20.dp)
            .background(
                Brush.horizontalGradient(
                    listOf(
                        palette.titleBarStart.toSkinColor(),
                        palette.titleBarEnd.toSkinColor()
                    )
                )
            )
            .border(1.dp, palette.panelBorderDark.toSkinColor())
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "♪",
            color = palette.accent.toSkinColor(),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = title,
            color = palette.titleText.toSkinColor(),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        WindowGlyph(palette)
        Spacer(modifier = Modifier.width(3.dp))
        WindowGlyph(palette)
    }
}

@Composable
private fun WindowGlyph(palette: SkinPalette) {
    Box(
        modifier = Modifier
            .size(11.dp)
            .background(
                Brush.verticalGradient(
                    listOf(
                        palette.panelBorderLight.toSkinColor(),
                        palette.buttonFace.toSkinColor()
                    )
                )
            )
            .border(1.dp, palette.panelBorderDark.toSkinColor())
    )
}

/**
 * 内凹面板：用于 LCD 时间、列表区域这类“陷进去”的区域。
 */
fun Modifier.classicInset(palette: SkinPalette): Modifier = this
    .background(palette.displayBackground.toSkinColor())
    .border(1.dp, palette.panelBorderDark.toSkinColor())
    .padding(1.dp)
    .border(
        1.dp,
        palette.panelBorderLight.toSkinColor().copy(alpha = 0.22f)
    )

/**
 * 经典方形按钮：左上亮、右下暗，按下时反过来。
 */
@Composable
fun ClassicButton(
    onClick: () -> Unit,
    palette: SkinPalette,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: RoundedCornerShape = RoundedCornerShape(2.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val face = if (pressed) palette.panelBackgroundEnd else palette.buttonFace

    val bevel = if (pressed) {
        listOf(
            palette.panelBorderDark.toSkinColor(),
            palette.panelBorderLight.toSkinColor()
        )
    } else {
        listOf(
            palette.panelBorderLight.toSkinColor(),
            palette.panelBorderDark.toSkinColor()
        )
    }

    Box(
        modifier = modifier
            .background(Brush.verticalGradient(bevel), shape)
            .padding(1.dp)
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(face).copy(alpha = if (enabled) 1f else 0.55f),
                        Color(face).copy(alpha = if (enabled) 0.78f else 0.4f)
                    )
                ),
                shape
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center,
        content = content
    )
}

@Composable
fun ClassicTextButton(
    text: String,
    palette: SkinPalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    fontSize: TextUnit = 10.sp
) {
    ClassicButton(
        onClick = onClick,
        palette = palette,
        modifier = modifier.height(20.dp),
        enabled = enabled
    ) {
        Text(
            text = text,
            color = if (enabled) {
                palette.textPrimary.toSkinColor()
            } else {
                palette.textSecondary.toSkinColor().copy(alpha = 0.5f)
            },
            fontSize = fontSize,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
    }
}

enum class TransportIcon { PREVIOUS, PLAY, PAUSE, STOP, NEXT }

@Composable
fun TransportButton(
    icon: TransportIcon,
    palette: SkinPalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    highlighted: Boolean = false
) {
    ClassicButton(
        onClick = onClick,
        palette = palette,
        modifier = modifier.size(24.dp),
        enabled = enabled
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(5.dp)
        ) {
            val color = when {
                !enabled -> palette.textSecondary.toSkinColor().copy(alpha = 0.35f)
                highlighted -> palette.accent.toSkinColor()
                else -> palette.textPrimary.toSkinColor()
            }
            drawTransportIcon(icon = icon, color = color)
        }
    }
}

private fun DrawScope.drawTransportIcon(icon: TransportIcon, color: Color) {
    val w = size.width
    val h = size.height

    fun triangle(vararg points: Pair<Float, Float>): Path = Path().apply {
        moveTo(points[0].first * w, points[0].second * h)
        for (index in 1 until points.size) {
            lineTo(points[index].first * w, points[index].second * h)
        }
        close()
    }

    when (icon) {
        TransportIcon.PLAY -> drawPath(
            path = triangle(0.24f to 0.1f, 0.86f to 0.5f, 0.24f to 0.9f),
            color = color
        )
        TransportIcon.PAUSE -> {
            drawRect(color, Offset(w * 0.26f, h * 0.12f), Size(w * 0.16f, h * 0.76f))
            drawRect(color, Offset(w * 0.58f, h * 0.12f), Size(w * 0.16f, h * 0.76f))
        }
        TransportIcon.STOP -> drawRect(
            color,
            Offset(w * 0.24f, h * 0.24f),
            Size(w * 0.52f, h * 0.52f)
        )
        TransportIcon.PREVIOUS -> {
            drawRect(color, Offset(w * 0.14f, h * 0.15f), Size(w * 0.13f, h * 0.7f))
            drawPath(
                path = triangle(0.86f to 0.15f, 0.32f to 0.5f, 0.86f to 0.85f),
                color = color
            )
        }
        TransportIcon.NEXT -> {
            drawRect(color, Offset(w * 0.73f, h * 0.15f), Size(w * 0.13f, h * 0.7f))
            drawPath(
                path = triangle(0.14f to 0.15f, 0.68f to 0.5f, 0.14f to 0.85f),
                color = color
            )
        }
    }
}

/**
 * 经典进度条/音量条：内凹槽 + 亮色填充 + 方形滑块。
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun ClassicSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    palette: SkinPalette,
    modifier: Modifier = Modifier
) {
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    val fraction = value.coerceIn(0f, 1f)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(14.dp)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val width = size.width.toFloat().coerceAtLeast(1f)
                    val down = awaitFirstDown(requireUnconsumed = false)
                    currentOnValueChange((down.position.x / width).coerceIn(0f, 1f))
                    down.consume()
                    drag(down.id) { change ->
                        currentOnValueChange((change.position.x / width).coerceIn(0f, 1f))
                        change.consume()
                    }
                }
            }
    ) {
        val centerY = size.height / 2f
        val grooveHeight = size.height * 0.46f
        val radius = CornerRadius(grooveHeight / 2f, grooveHeight / 2f)

        drawRoundRect(
            color = palette.panelBorderDark.toSkinColor(),
            topLeft = Offset(0f, centerY - grooveHeight / 2f),
            size = Size(size.width, grooveHeight),
            cornerRadius = radius
        )
        drawRoundRect(
            color = palette.progressTrack.toSkinColor(),
            topLeft = Offset(1f, centerY - grooveHeight / 2f + 1f),
            size = Size(
                (size.width - 2f).coerceAtLeast(0f),
                (grooveHeight - 2f).coerceAtLeast(0f)
            ),
            cornerRadius = radius
        )

        val fillWidth = ((size.width - 2f) * fraction).coerceAtLeast(0f)
        if (fillWidth > 0f) {
            drawRoundRect(
                color = palette.progressFill.toSkinColor(),
                topLeft = Offset(1f, centerY - grooveHeight / 2f + 1f),
                size = Size(fillWidth, (grooveHeight - 2f).coerceAtLeast(0f)),
                cornerRadius = radius
            )
        }

        val thumbWidth = 8.dp.toPx()
        val thumbLeft = (fillWidth - thumbWidth / 2f)
            .coerceIn(0f, (size.width - thumbWidth).coerceAtLeast(0f))
        drawRect(
            color = palette.panelBorderLight.toSkinColor(),
            topLeft = Offset(thumbLeft, 0f),
            size = Size(thumbWidth, size.height)
        )
        drawRect(
            color = palette.buttonFace.toSkinColor(),
            topLeft = Offset(thumbLeft + 1f, 1f),
            size = Size(
                (thumbWidth - 2f).coerceAtLeast(0f),
                (size.height - 2f).coerceAtLeast(0f)
            )
        )
        drawLine(
            color = palette.panelBorderDark.toSkinColor(),
            start = Offset(thumbLeft + thumbWidth / 2f, 2f),
            end = Offset(thumbLeft + thumbWidth / 2f, size.height - 2f),
            strokeWidth = 1f
        )
    }
}

/**
 * 仿千千静听的 LED 频谱。没有真实 FFT 数据时用双正弦叠加模拟跳动，
 * 暂停时保持很低的静态条，视觉上仍然是“播放器在待机”。
 */
@Composable
fun ClassicSpectrum(
    isPlaying: Boolean,
    palette: SkinPalette,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "spectrum")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = LinearEasing)
        ),
        label = "spectrumPhase"
    )

    Canvas(modifier = modifier) {
        drawRect(color = palette.displayBackground.toSkinColor())

        for (gridIndex in 1..3) {
            val y = size.height * gridIndex / 4f
            drawLine(
                color = palette.accent.toSkinColor().copy(alpha = 0.08f),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1f
            )
        }

        val barCount = 30
        val slot = size.width / barCount
        val barWidth = (slot * 0.58f).coerceAtLeast(1f)
        val time = phase * 2f * PI.toFloat()

        for (index in 0 until barCount) {
            val level = if (isPlaying) {
                val first = abs(sin((time * 1.7f + index * 0.55f).toDouble())).toFloat()
                val second = abs(sin((time * 2.6f + index * 0.29f + 1.3f).toDouble())).toFloat()
                (0.12f + first * 0.5f + second * 0.3f).coerceIn(0.08f, 1f)
            } else {
                0.05f + 0.04f * abs(sin((index * 0.7).toDouble())).toFloat()
            }

            val maxHeight = (size.height - 4f).coerceAtLeast(1f)
            val barHeight = maxHeight * level
            val left = index * slot + (slot - barWidth) / 2f
            val top = size.height - 2f - barHeight

            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        palette.spectrumHigh.toSkinColor(),
                        palette.spectrumMid.toSkinColor(),
                        palette.spectrumLow.toSkinColor()
                    ),
                    startY = top,
                    endY = size.height - 2f
                ),
                topLeft = Offset(left, top),
                size = Size(barWidth, barHeight)
            )
        }
    }
}

/** 00:00 格式，非法值显示 00:00。 */
fun formatTime(millis: Long): String {
    if (millis <= 0L) return "00:00"
    val totalSeconds = millis / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "%02d:%02d".format(minutes, seconds)
}

/** 时长未知时显示 --:--。 */
fun formatDuration(millis: Long): String {
    if (millis <= 0L) return "--:--"
    return formatTime(millis)
}

/** 播放器顶部信息统一使用等宽字体。 */
val lcdFontFamily: FontFamily = FontFamily.Monospace
