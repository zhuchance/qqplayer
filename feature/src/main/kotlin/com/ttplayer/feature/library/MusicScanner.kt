package com.ttplayer.feature.library

import android.content.ContentUris
import android.content.Context
import android.provider.MediaStore
import com.ttplayer.core.database.SongEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object MusicScanner {

    /**
     * 通过 MediaStore 读取设备上的音乐。
     *
     * 注意 [MediaStore.Audio.Media.IS_MUSIC] 过滤条件不能缺，否则会把铃声、录音也扫进来；
     * 同时优先使用 MediaStore 提供的 content:// URI，Android 10+ 分区存储下比直接读文件路径更稳。
     */
    suspend fun scanLocalMusic(context: Context): List<SongEntity> = withContext(Dispatchers.IO) {
        val songs = mutableListOf<SongEntity>()

        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.DATA,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION
        )
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"

        context.contentResolver.query(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            projection,
            selection,
            null,
            "${MediaStore.Audio.Media.TITLE} ASC"
        )?.use { cursor ->
            val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val dataColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)
            val titleColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val albumColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val durationColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idColumn)
                val filePath = cursor.getString(dataColumn)
                val contentUri = ContentUris.withAppendedId(
                    MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                    id
                ).toString()

                songs.add(
                    SongEntity(
                        path = filePath?.takeIf { it.isNotBlank() } ?: contentUri,
                        title = cursor.getString(titleColumn) ?: "未知曲目",
                        artist = cursor.getString(artistColumn) ?: "未知艺术家",
                        album = cursor.getString(albumColumn) ?: "未知专辑",
                        duration = cursor.getLong(durationColumn)
                    )
                )
            }
        }

        songs.distinctBy { it.path }
    }
}
