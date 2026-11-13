package com.ttplayer.core.storage

import android.content.Context
import android.net.Uri
import android.os.Environment
import androidx.documentfile.provider.DocumentFile
import java.io.File

/**
 * 本地 SD 卡及外部存储访问管理
 */
object LocalStorageManager {

    /**
     * 获取传统外部存储根目录 (SD卡目录)
     * 注意：Android 10+ 需结合 requestLegacyExternalStorage 或使用 SAF
     */
    fun getSdCardRoot(): File {
        return Environment.getExternalStorageDirectory()
    }

    /**
     * 使用传统 File API 递归扫描指定后缀的文件（如 .txt, .ini, .mp3）
     */
    fun scanFilesByExtension(dir: File, extensions: List<String>): List<File> {
        val result = mutableListOf<File>()
        if (!dir.exists() || !dir.isDirectory) return result
        
        dir.listFiles()?.forEach { file ->
            if (file.isDirectory) {
                result.addAll(scanFilesByExtension(file, extensions))
            } else {
                val ext = file.extension.lowercase()
                if (extensions.contains(ext)) {
                    result.add(file)
                }
            }
        }
        return result
    }

    /**
     * 使用 Storage Access Framework (SAF) 方式读取 SD 卡目录，适配 Android 10+ 的沙盒存储机制
     */
    fun scanFilesViaSAF(context: Context, treeUri: Uri, extensions: List<String>): List<DocumentFile> {
        val result = mutableListOf<DocumentFile>()
        val rootDoc = DocumentFile.fromTreeUri(context, treeUri)
        
        rootDoc?.listFiles()?.forEach { doc ->
            if (!doc.isDirectory) {
                val name = doc.name?.lowercase() ?: \"\"
                if (extensions.any { ext -> name.endsWith(\".\\") }) {
                    result.add(doc)
                }
            }
        }
        return result
    }
}
