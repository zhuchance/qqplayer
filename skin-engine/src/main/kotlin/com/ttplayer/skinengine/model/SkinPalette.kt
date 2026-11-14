package com.ttplayer.skinengine.model

/**
 * 一套经典皮肤的调色板。
 *
 * 颜色统一用 ARGB Int 保存，由 UI 层转换成 Compose Color；
 * 界面代码只引用调色板字段，不写死具体颜色，后续换肤只需要改 skin.json。
 */
data class SkinPalette(
    val id: String,
    val name: String,
    val windowBackground: Int,
    val panelBackground: Int,
    val panelBackgroundEnd: Int,
    val panelBorderLight: Int,
    val panelBorderDark: Int,
    val titleBarStart: Int,
    val titleBarEnd: Int,
    val titleText: Int,
    val accent: Int,
    val textPrimary: Int,
    val textSecondary: Int,
    val displayBackground: Int,
    val displayText: Int,
    val displayTextMuted: Int,
    val listBackground: Int,
    val listRowAlt: Int,
    val listSelection: Int,
    val spectrumLow: Int,
    val spectrumMid: Int,
    val spectrumHigh: Int,
    val progressTrack: Int,
    val progressFill: Int,
    val buttonFace: Int
) {
    companion object {
        /** 配置文件缺失或损坏时的兜底皮肤（Classic Blue）。 */
        val ClassicBlue = SkinPalette(
            id = "classic-blue",
            name = "Classic Blue",
            windowBackground = 0xFF08131F.toInt(),
            panelBackground = 0xFF1C3B57.toInt(),
            panelBackgroundEnd = 0xFF0E2336.toInt(),
            panelBorderLight = 0xFF79A8CC.toInt(),
            panelBorderDark = 0xFF040B12.toInt(),
            titleBarStart = 0xFF3E7CB0.toInt(),
            titleBarEnd = 0xFF17324B.toInt(),
            titleText = 0xFFEAF6FF.toInt(),
            accent = 0xFF67D2FF.toInt(),
            textPrimary = 0xFFE6F1F8.toInt(),
            textSecondary = 0xFF93ABBD.toInt(),
            displayBackground = 0xFF030C14.toInt(),
            displayText = 0xFFB8F1FF.toInt(),
            displayTextMuted = 0xFF5E8FA8.toInt(),
            listBackground = 0xFF0B1D2C.toInt(),
            listRowAlt = 0xFF11283A.toInt(),
            listSelection = 0xFF2B6796.toInt(),
            spectrumLow = 0xFF35E08A.toInt(),
            spectrumMid = 0xFFF3D34D.toInt(),
            spectrumHigh = 0xFFFF5F4F.toInt(),
            progressTrack = 0xFF06121B.toInt(),
            progressFill = 0xFF57C8FF.toInt(),
            buttonFace = 0xFF264864.toInt()
        )
    }
}
