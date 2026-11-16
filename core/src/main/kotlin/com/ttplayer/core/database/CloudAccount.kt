package com.ttplayer.core.database

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query

/**
 * 网盘账号。目前只使用百度网盘，provider 固定为 "BAIDU"。
 */
@Entity(tableName = "cloud_accounts")
data class CloudAccountEntity(
    @PrimaryKey val provider: String,
    val accessToken: String
)

@Dao
interface CloudAccountDao {
    @Query("SELECT * FROM cloud_accounts WHERE provider = :provider LIMIT 1")
    suspend fun getAccount(provider: String): CloudAccountEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveAccount(account: CloudAccountEntity)
}
