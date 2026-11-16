package com.ttplayer.core.database.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * 1 -> 2：
 * - songs 表新增来源字段，允许为空，旧歌曲按本地歌曲处理；
 * - 新增 cloud_accounts 表，保存网盘 access_token。
 */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(database: SupportSQLiteDatabase) {
        database.execSQL("ALTER TABLE `songs` ADD COLUMN `sourceType` TEXT")
        database.execSQL("ALTER TABLE `songs` ADD COLUMN `cloudFileId` TEXT")
        database.execSQL(
            "CREATE TABLE IF NOT EXISTS `cloud_accounts` (" +
                "`provider` TEXT NOT NULL, " +
                "`accessToken` TEXT NOT NULL, " +
                "PRIMARY KEY(`provider`))"
        )
    }
}

/**
 * 2 -> 3：
 * - 给 songs.path 建唯一索引，使重复 insert 同一首歌（尤其云端点播）不再累积多行。
 *
 * 建索引前先清理可能已存在的重复 path：保留每组 id 最小的一条，其余删除。
 * 新装用户走 onCreate，不会执行这里；仅在已存在 v2 数据库时才需要这段。
 */
val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(database: SupportSQLiteDatabase) {
        database.execSQL(
            """
            DELETE FROM `songs`
            WHERE id NOT IN (
                SELECT MIN(id) FROM `songs` GROUP BY `path`
            )
            """.trimIndent()
        )
        database.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_songs_path` ON `songs` (`path`)")
    }
}
