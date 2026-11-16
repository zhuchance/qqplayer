package com.ttplayer.feature.cloud

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** 百度网盘文件条目，只保留播放器需要的字段。 */
data class BaiduCloudFile(
    val fsId: String,
    val name: String,
    val path: String,
    val isDir: Boolean,
    val size: Long,
    val dlink: String?
)

class BaiduPanException(
    val errno: Int,
    message: String
) : IOException(message)

/**
 * 百度网盘开放接口的最小封装。
 *
 * 使用 xpan 接口，只需要 access_token，不依赖 AppKey/Secret；
 * 所有请求都在 IO 线程执行，返回结果已过滤成目录或可播放的音频文件。
 */
object BaiduPanApi {

    private const val BASE_URL = "https://pan.baidu.com"

    private val audioExtensions = setOf(
        "mp3", "flac", "wav", "m4a", "aac", "ogg", "oga", "opus",
        "wma", "ape", "alac", "aiff", "aif", "mka"
    )

    suspend fun listDirectory(token: String, dir: String): List<BaiduCloudFile> =
        withContext(Dispatchers.IO) {
            val url = buildString {
                append(BASE_URL)
                append("/rest/2.0/xpan/file?method=list")
                append("&access_token=").append(encode(token))
                append("&dir=").append(encode(dir))
                append("&order=name&start=0&limit=1000&web=1")
            }
            val root = requestJson(url)
            val list = root.optJSONArray("list") ?: JSONArray()
            buildList {
                for (index in 0 until list.length()) {
                    val item = list.optJSONObject(index) ?: continue
                    val isDir = item.optInt("isdir") == 1
                    val name = item.optString("server_filename")
                        .ifBlank { item.optString("filename") }
                    if (!isDir && !isAudio(name)) continue
                    add(
                        BaiduCloudFile(
                            fsId = item.optLong("fs_id").toString(),
                            name = name.ifBlank { "未命名" },
                            path = item.optString("path"),
                            isDir = isDir,
                            size = item.optLong("size"),
                            dlink = cleanDlink(item.optString("dlink"))
                        )
                    )
                }
            }
        }

    /**
     * 获取可以直接播放的地址。
     * 列表接口有时不返回 dlink，此时再用 filemetas 查一次；
     * dlink 有效期很短，所以每次播放都重新解析。
     */
    suspend fun resolveStreamUrl(token: String, file: BaiduCloudFile): String =
        withContext(Dispatchers.IO) {
            // 列表里的 dlink 可能已经过期，播放前优先重新查询一次。
            val freshDlink = runCatching { fetchDlink(token, file.fsId) }.getOrDefault("")
            val dlink = freshDlink.ifBlank { cleanDlink(file.dlink) ?: "" }
            if (dlink.isBlank()) {
                throw BaiduPanException(-1, "百度网盘没有返回播放地址，请确认 token 未过期")
            }
            appendToken(dlink, token)
        }

    private fun fetchDlink(token: String, fsId: String): String {
        val url = buildString {
            append(BASE_URL)
            append("/rest/2.0/xpan/multimedia?method=filemetas")
            append("&access_token=").append(encode(token))
            append("&fsids=").append(encode("[$fsId]"))
            append("&dlink=1&thumb=0")
        }
        val root = requestJson(url)
        val list = root.optJSONArray("list") ?: return ""
        val item = list.optJSONObject(0) ?: return ""
        return cleanDlink(item.optString("dlink")) ?: ""
    }

    private fun cleanDlink(value: String?): String? =
        value?.takeIf { it.isNotBlank() && it != "null" }

    private fun appendToken(dlink: String, token: String): String {
        if (dlink.contains("access_token=")) return dlink
        val separator = if (dlink.contains('?')) "&" else "?"
        return dlink + separator + "access_token=" + encode(token)
    }

    private fun requestJson(url: String): JSONObject {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15_000
            readTimeout = 20_000
            setRequestProperty("User-Agent", "pan.baidu.com")
            setRequestProperty("Accept", "application/json")
        }
        try {
            val status = connection.responseCode
            val stream = if (status in 200..299) {
                connection.inputStream
            } else {
                connection.errorStream
            }
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (status !in 200..299) {
                throw BaiduPanException(-status, "百度网盘接口请求失败（HTTP $status）")
            }
            val json = runCatching { JSONObject(body) }.getOrElse {
                throw BaiduPanException(-2, "百度网盘返回内容无法解析")
            }
            val errno = json.optInt("errno", 0)
            if (errno != 0) {
                throw BaiduPanException(
                    errno,
                    describeError(errno, json.optString("errmsg"))
                )
            }
            return json
        } finally {
            connection.disconnect()
        }
    }

    private fun describeError(errno: Int, serverMessage: String): String {
        val message = when (errno) {
            -1 -> "参数错误"
            -2 -> "接口解析失败"
            -3 -> "文件不存在"
            -4 -> "没有权限"
            -5 -> "文件已存在"
            -6 -> "身份验证失败，请重新填写 access_token"
            -7 -> "文件名非法"
            -8 -> "文件超长"
            -9 -> "文件不存在"
            -10 -> "空间不足"
            1 -> "操作失败"
            2 -> "参数错误"
            111 -> "access_token 已过期，请重新获取"
            31045 -> "access_token 无效，请重新获取"
            31066 -> "文件不存在或已被删除"
            else -> "百度网盘错误 $errno"
        }
        return if (serverMessage.isBlank() || serverMessage == "null") {
            message
        } else {
            "$message：$serverMessage"
        }
    }

    private fun isAudio(name: String): Boolean {
        val extension = name.substringAfterLast('.', "").lowercase()
        return extension in audioExtensions
    }

    private fun encode(value: String): String = URLEncoder.encode(value, "UTF-8")
}
