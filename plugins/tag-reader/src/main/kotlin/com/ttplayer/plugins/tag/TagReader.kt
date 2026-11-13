package com.ttplayer.plugins.tag

interface TagReader {
    fun readTags(filePath: String): Map<String, String>
}
