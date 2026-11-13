package com.ttplayer.skinengine.renderer

import android.graphics.Bitmap
import com.ttplayer.skinengine.parser.SkinIniParser

class SkinRenderer(private val parser: SkinIniParser) {
    // Load bitmaps and map coordinates based on parsed INI
    fun loadSkinResources(skinPath: String) {
        // TODO: Load background, buttons, sliders using Coil or native Bitmap decoding
    }
    
    fun renderMainBackground(): Bitmap? {
        return null
    }
}
