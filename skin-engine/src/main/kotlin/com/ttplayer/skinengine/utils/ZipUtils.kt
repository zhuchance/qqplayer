package com.ttplayer.skinengine.utils

import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipFile

object ZipUtils {
    fun unzipSkin(zipFilePath: String, destDirectory: String): Boolean {
        return try {
            val destDir = File(destDirectory)
            if (!destDir.exists()) destDir.mkdirs()

            ZipFile(zipFilePath).use { zip ->
                zip.entries().asSequence().forEach { entry ->
                    val destFile = File(destDir, entry.name)
                    if (!destFile.canonicalPath.startsWith(destDir.canonicalPath)) {
                        throw SecurityException(\"Zip Path Traversal Vulnerability\")
                    }
                    if (entry.isDirectory) {
                        destFile.mkdirs()
                    } else {
                        destFile.parentFile?.mkdirs()
                        zip.getInputStream(entry).use { input ->
                            FileOutputStream(destFile).use { output ->
                                input.copyTo(output)
                            }
                        }
                    }
                }
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }
}
