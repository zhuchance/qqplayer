package com.ttplayer.skinengine.controls

import android.graphics.Bitmap

data class SkinButton(
    val id: String,
    val normalBitmap: Bitmap?,
    val pressedBitmap: Bitmap?,
    val x: Int,
    val y: Int,
    val width: Int,
    val height: Int
)
