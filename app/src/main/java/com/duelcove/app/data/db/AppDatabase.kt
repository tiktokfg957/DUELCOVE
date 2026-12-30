package com.duelcove.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        TournamentEntity::class,
        ParticipantEntity::class,
        BracketMatchEntity::class,
        TeamEntity::class,
        TeamMemberEntity::class,
        UserMatchEntity::class,
        AchievementEntity::class,
        NotificationEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun tournamentDao(): TournamentDao
    abstract fun teamDao(): TeamDao
    abstract fun matchDao(): MatchDao
    abstract fun achievementDao(): AchievementDao
    abstract fun notificationDao(): NotificationDao

    companion object {
        fun build(context: Context): AppDatabase =
            Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "duelcove.db")
                .fallbackToDestructiveMigration()
                .build()
    }
}
