package com.ttplayer.app

import android.app.Application
import android.content.ComponentName
import androidx.room.Room
import com.ttplayer.core.database.AppDatabase
import com.ttplayer.core.database.migrations.MIGRATION_1_2
import com.ttplayer.core.database.migrations.MIGRATION_2_3
import com.ttplayer.core.player.PlaybackManager
import com.ttplayer.playbackservice.TTPlaybackService

class TTPlayerApplication : Application() {

    lateinit var database: AppDatabase
        private set

    /**
     * 全进程唯一的播放控制器持有者。
     * 放在 Application 里可以避免 Activity 旋转/重建时重复连接 MediaSession，
     * 也让播放状态在界面重建后依然连续。
     */
    lateinit var playbackManager: PlaybackManager
        private set

    override fun onCreate() {
        super.onCreate()

        database = Room.databaseBuilder(
            this,
            AppDatabase::class.java,
            "ttplayer_db"
        )
            .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
            .build()

        playbackManager = PlaybackManager(
            this,
            ComponentName(this, TTPlaybackService::class.java)
        )
    }
}
