package com.ttplayer.skinengine

import android.content.Context
import com.ttplayer.skinengine.model.SkinPalette
import org.json.JSONObject

/**
 * 从 assets/skins/<id>/skin.json 读取皮肤调色板。
 * 解析失败时回落到内置的 Classic Blue，保证界面永远有可用配色。
 */
object SkinPaletteLoader {

    val builtInIds: List<String> = listOf(
        "classic-blue",
        "classic-silver",
        "classic-black"
    )

    fun nextId(currentId: String): String {
        val index = builtInIds.indexOf(currentId)
        return builtInIds[(index + 1).mod(builtInIds.size)]
    }

    fun load(context: Context, id: String): SkinPalette = runCatching {
        val json = context.assets
            .open("skins/$id/skin.json")
            .bufferedReader(Charsets.UTF_8)
            .use { it.readText() }
        parse(json)
    }.getOrElse {
        SkinPalette.ClassicBlue.copy(id = id, name = id)
    }

    private fun parse(json: String): SkinPalette {
        val obj = JSONObject(json)
        val fallback = SkinPalette.ClassicBlue

        // 颜色既可以放在 "palette" 对象里，也可以平铺在根节点，兼容更早的皮肤文件。
        val palette = obj.optJSONObject("palette") ?: obj

        fun color(key: String, default: Int): Int =
            parseColor(palette.optString(key)) ?: default

        return SkinPalette(
            id = obj.optString("id", fallback.id),
            name = obj.optString("name", fallback.name),
            windowBackground = color("windowBackground", fallback.windowBackground),
            panelBackground = color("panelBackground", fallback.panelBackground),
            panelBackgroundEnd = color("panelBackgroundEnd", fallback.panelBackgroundEnd),
            panelBorderLight = color("panelBorderLight", fallback.panelBorderLight),
            panelBorderDark = color("panelBorderDark", fallback.panelBorderDark),
            titleBarStart = color("titleBarStart", fallback.titleBarStart),
            titleBarEnd = color("titleBarEnd", fallback.titleBarEnd),
            titleText = color("titleText", fallback.titleText),
            accent = color("accent", fallback.accent),
            textPrimary = color("textPrimary", fallback.textPrimary),
            textSecondary = color("textSecondary", fallback.textSecondary),
            displayBackground = color("displayBackground", fallback.displayBackground),
            displayText = color("displayText", fallback.displayText),
            displayTextMuted = color("displayTextMuted", fallback.displayTextMuted),
            listBackground = color("listBackground", fallback.listBackground),
            listRowAlt = color("listRowAlt", fallback.listRowAlt),
            listSelection = color("listSelection", fallback.listSelection),
            spectrumLow = color("spectrumLow", fallback.spectrumLow),
            spectrumMid = color("spectrumMid", fallback.spectrumMid),
            spectrumHigh = color("spectrumHigh", fallback.spectrumHigh),
            progressTrack = color("progressTrack", fallback.progressTrack),
            progressFill = color("progressFill", fallback.progressFill),
            buttonFace = color("buttonFace", fallback.buttonFace)
        )
    }

    private fun parseColor(value: String): Int? {
        val hex = value.trim().removePrefix("#")
        if (hex.length != 6 && hex.length != 8) return null
        val parsed = hex.toLongOrNull(16) ?: return null
        return if (hex.length == 6) {
            (parsed or 0xFF000000L).toInt()
        } else {
            parsed.toInt()
        }
    }
}
