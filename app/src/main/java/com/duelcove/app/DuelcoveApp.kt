package com.duelcove.app

import android.app.Application
import com.duelcove.app.data.DuelcoveRepository
import com.duelcove.app.data.ProfileStore
import com.duelcove.app.data.db.AppDatabase

class DuelcoveApp : Application() {
    lateinit var repository: DuelcoveRepository
        private set

    override fun onCreate() {
        super.onCreate()
        val db = AppDatabase.build(this)
        repository = DuelcoveRepository(applicationContext, db, ProfileStore(this))
    }
}
