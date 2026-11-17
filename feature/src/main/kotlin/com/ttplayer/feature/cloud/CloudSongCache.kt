package com.ttplayer.feature.cloud

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

/**
 * 百度网盘歌曲本地缓存。
 *
 * 网盘返回的 dlink 有时效且需要 UA/Referer 校验，直接当播放地址会失败；
 * 这里在选歌时先把音频下载到应用私有目录，让云端歌曲获得真实的本地 path，
 * 之后就能和本地歌曲一样走统一的 MediaSession 播放引擎，并且离线可听。
 */
object CloudSongCache {

    private const val CACHE_DIR = "cloud_cache"
    private const val USER_AGENT = "pan.baidu.com"
    private const val REFERER = "https://pan.baidu.com/"
    private const val BUFFER_SIZE = 64 * 1024

    private fun cacheDir(context: Context): File =
        File(context.filesDir, CACHE_DIR).apply { if (!exists()) mkdirs() }

    private fun extensionOf(name: String): String =
        name.substringAfterLast('.', "mp3").lowercase().take(8).ifBlank { "mp3" }

    /** 已缓存文件（存在且非空），否则 null。 */
    fun cachedFile(context: Context, fsId: String, name: String): File? =
        File(cacheDir(context), "$fsId.${extensionOf(name)}")
            .takeIf { it.exists() && it.length() > 0L }

    /**
     * 确保歌曲已缓存，返回本地文件路径。
     * 命中缓存时直接返回，不再解析 dlink（离线可播）。
     */
    suspend fun ensureCached(
        context: Context,
        token: String,
        file: BaiduCloudFile,
        onProgress: ((Float) -> Unit)? = null
    ): String = withContext(Dispatchers.IO) {
        cachedFile(context, file.fsId, file.name)?.let { return@withContext it.absolutePath }

        val dlink = BaiduPanApi.resolveStreamUrl(token, file)
        val target = File(cacheDir(context), "${file.fsId}.${extensionOf(file.name)}")
        val partial = File(target.absolutePath + ".part")

        val connection = URL(dlink).openConnection() as HttpURLConnection
        connection.apply {
            requestMethod = "GET"
            connectTimeout = 15_000
            readTimeout = 30_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", USER_AGENT)
            setRequestProperty("Referer", REFERER)
        }
        try {
            val status = connection.responseCode
            if (status !in 200..299) {
                throw BaiduPanException(-status, "缓存音频失败（HTTP $status）")
            }
            val total = connection.contentLength.toLong()
            connection.inputStream.use { input ->
                FileOutputStream(partial).use { output ->
                    val buffer = ByteArray(BUFFER_SIZE)
                    var downloaded = 0L
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        if (total > 0L) onProgress?.invoke(downloaded.toFloat() / total)
                    }
                }
            }
            if (partial.length() == 0L) {
                partial.delete()
                throw BaiduPanException(-1, "缓存内容为空，请确认 token 有效")
            }
            if (!partial.renameTo(target)) {
                partial.copyTo(target, overwrite = true)
                partial.delete()
            }
            target.absolutePath
        } finally {
            connection.disconnect()
        }
    }

    /** 删除缓存文件，失败时忽略。 */
    fun deleteCached(context: Context, songPath: String) {
        runCatching {
            val cacheRoot = cacheDir(context).canonicalPath
            val file = File(songPath)
            if (file.canonicalPath.startsWith(cacheRoot)) file.delete()
        }
    }
}
