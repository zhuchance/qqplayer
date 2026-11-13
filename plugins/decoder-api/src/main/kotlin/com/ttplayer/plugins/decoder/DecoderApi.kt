package com.ttplayer.plugins.decoder

interface DecoderApi {
    fun decode(filePath: String): Boolean
}
