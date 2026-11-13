package com.ttplayer.feature.lyrics

class LrcParser {
    fun parse(lrcContent: String): List<String> {
        // Basic LRC parsing placeholder
        return lrcContent.lines().filter { it.isNotBlank() }
    }
}
