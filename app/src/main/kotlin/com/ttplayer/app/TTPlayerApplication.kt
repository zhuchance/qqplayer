package com.ttplayer.app

import android.app.Application
import androidx.room.Room
import com.ttplayer.core.database.AppDatabase

class TTPlayerApplication : Application() {
    lateinit var database: AppDatabase
        private set

    override fun onCreate() {
        super.onCreate()
        database = Room.databaseBuilder(
            this,
            AppDatabase::class.java,
            \"ttplayer_db\"
        ).build()
    }
}
