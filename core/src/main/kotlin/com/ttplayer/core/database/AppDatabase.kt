package com.ttplayer.core.database

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase

/**
 * path 是一首歌的稳定业务标识（本地为文件路径/contentUri，云端为 baidu://fsId）。
 * 加唯一索引后，同一首歌重复 insert 不会再产生多行，配合 [SongDao.upsertSongs] 的
 * IGNORE 策略实现“已存在则保留、不存在则新增”。
 */
@Entity(
    tableName = "songs",
    indices = [Index(value = ["path"], unique = true)]
)
data class SongEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val path: String,
    val title: String,
    val artist: String,
    val album: String,
    val duration: Long,
    /** 来源：LOCAL / BAIDU；为空时按本地歌曲处理。 */
    val sourceType: String? = null,
    /** 百度网盘文件 fs_id，仅云端歌曲使用。 */
    val cloudFileId: String? = null
)

@Dao
interface SongDao {
    @Query("SELECT * FROM songs ORDER BY title ASC")
    fun getAllSongs(): List<SongEntity>

    @Query("SELECT * FROM songs WHERE sourceType = :source OR (:includeLocal AND sourceType IS NULL) ORDER BY title ASC")
    fun getSongsBySource(source: String, includeLocal: Boolean): List<SongEntity>

    /**
     * 已存在相同 path 的记录时不替换、不报错，避免每次点播同一首云歌曲都新增一行。
     * 如果将来需要更新标题/时长等信息，再单独提供 update 查询。
     */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    fun insertSongs(vararg songs: SongEntity): List<Long>

    @Query("DELETE FROM songs WHERE sourceType = :source")
    fun deleteBySource(source: String): Int

    @Query("DELETE FROM songs WHERE path = :path")
    fun deleteByPath(path: String): Int
}

@Database(
    entities = [SongEntity::class, CloudAccountEntity::class],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun songDao(): SongDao

    abstract fun cloudAccountDao(): CloudAccountDao
}
