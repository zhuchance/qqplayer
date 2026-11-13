package com.ttplayer.skinengine.parser

import android.content.Context
import java.io.File
import java.io.InputStream
import java.nio.charset.Charset

/**
 * 按照要求：直接当 TXT 文本读进去进行解析
 */
class SkinTextParser {

    // 从 Assets 目录直接以纯文本格式读取
    fun readFromAssets(context: Context, fileName: String): String {
        return try {
            context.assets.open(fileName).bufferedReader(Charset.forName(\"UTF-8\")).use { it.readText() }
        } catch (e: Exception) {
            e.printStackTrace()
            \"\"
        }
    }

    // 从本地文件系统（如解压后的皮肤目录）直接以纯文本读取
    fun readFromFile(file: File): String {
        return try {
            if (file.exists() && file.canRead()) {
                file.readText(Charset.forName(\"UTF-8\"))
            } else {
                \"\"
            }
        } catch (e: Exception) {
            e.printStackTrace()
            \"\"
        }
    }
    
    // 后续可以在这里加上按行解析（如 INI/TXT 格式）或 JSON 反序列化的简易逻辑
}
