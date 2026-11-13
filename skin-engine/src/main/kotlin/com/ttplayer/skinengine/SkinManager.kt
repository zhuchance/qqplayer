package com.ttplayer.skinengine

import android.content.Context
import com.ttplayer.skinengine.parser.SkinIniParser
import com.ttplayer.skinengine.parser.SkinTextParser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SkinManager(private val context: Context) {
    private val _currentSkin = MutableStateFlow<String>(\"default\")
    val currentSkin: StateFlow<String> = _currentSkin.asStateFlow()

    private val textParser = SkinTextParser()
    private val iniParser = SkinIniParser()

    fun loadDefaultSkin() {
        // Fallback to loading default skin from assets
        val content = textParser.readFromAssets(context, \"skins/default/skin.ini\")
        if (content.isNotEmpty()) {
            iniParser.parse(content)
            _currentSkin.value = \"default\"
        }
    }
}
