package com.duelcove.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        TournamentEntity::class,
        ParticipantEntity::class,
        BracketMatchEntity::class,
        TeamEntity::class,
        TeamMemberEntity::class,
        UserMatchEntity::class,
        AchievementEntity::class,
        NotificationEntity::class,
        VetoSessionEntity::class,
        VetoActionEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun tournamentDao(): TournamentDao
    abstract fun teamDao(): TeamDao
    abstract fun matchDao(): MatchDao
    abstract fun achievementDao(): AchievementDao
    abstract fun notificationDao(): NotificationDao
    abstract fun vetoDao(): VetoDao

    companion object {
        /**
         * Миграция 1 → 2: удаляет демо-данные и старые одиночные/парные турниры,
         * переводит проект на командные турниры 5 на 5, добавляет квалификацию и veto.
         * Профиль пользователя (DataStore) и созданные пользователем команды сохраняются.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Убираем демонстрационные команды и участников.
                db.execSQL("DELETE FROM team_members WHERE teamId IN (SELECT id FROM teams WHERE isDemo = 1)")
                db.execSQL("DELETE FROM teams WHERE isDemo = 1")

                // Убираем демо-турниры и старые форматы 1x1 / 2x2.
                db.execSQL("DELETE FROM participants WHERE tournamentId IN (SELECT id FROM tournaments WHERE isDemo = 1 OR format != 'FIVE_V_FIVE')")
                db.execSQL("DELETE FROM tournaments WHERE isDemo = 1 OR format != 'FIVE_V_FIVE'")
                db.execSQL("DELETE FROM user_matches WHERE tournamentId NOT IN (SELECT id FROM tournaments)")
                db.execSQL("DELETE FROM participants WHERE tournamentId NOT IN (SELECT id FROM tournaments)")

                db.execSQL("ALTER TABLE tournaments ADD COLUMN qualifierCount INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE tournaments ADD COLUMN matchFormat TEXT NOT NULL DEFAULT 'BO1'")
                db.execSQL("UPDATE tournaments SET status = 'MAIN' WHERE status = 'LIVE'")
                db.execSQL("UPDATE tournaments SET status = 'REG_OPEN' WHERE status IN ('SOON', 'REG_CLOSED')")
                db.execSQL("UPDATE tournaments SET qualifierCount = 0 WHERE qualifierCount < 0")

                db.execSQL("ALTER TABLE participants ADD COLUMN teamId INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE participants ADD COLUMN emblem INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE participants ADD COLUMN status TEXT NOT NULL DEFAULT 'QUALIFIED'")
                db.execSQL("ALTER TABLE participants ADD COLUMN qualifiedVia TEXT NOT NULL DEFAULT ''")
                db.execSQL(
                    "UPDATE participants SET " +
                        "teamId = COALESCE((SELECT id FROM teams WHERE teams.name = participants.name), 0), " +
                        "emblem = COALESCE((SELECT emblem FROM teams WHERE teams.name = participants.name), 0), " +
                        "status = 'QUALIFIED'"
                )

                // Старые сетки 1x1/2x2 больше не нужны: пересоздаём таблицу под команды и этапы.
                db.execSQL("DROP TABLE IF EXISTS bracket_matches")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `bracket_matches` (" +
                        "`matchId` TEXT NOT NULL, " +
                        "`tournamentId` INTEGER NOT NULL, " +
                        "`stage` TEXT NOT NULL, " +
                        "`round` INTEGER NOT NULL, " +
                        "`slot` INTEGER NOT NULL, " +
                        "`teamAId` INTEGER, " +
                        "`teamBId` INTEGER, " +
                        "`scoreA` INTEGER NOT NULL, " +
                        "`scoreB` INTEGER NOT NULL, " +
                        "`finished` INTEGER NOT NULL, " +
                        "`winnerId` INTEGER, " +
                        "`status` TEXT NOT NULL, " +
                        "`mapIds` TEXT NOT NULL, " +
                        "PRIMARY KEY(`matchId`))"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_bracket_matches_tournamentId` ON `bracket_matches` (`tournamentId`)")

                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `veto_sessions` (" +
                        "`matchId` TEXT NOT NULL, " +
                        "`tournamentId` INTEGER NOT NULL, " +
                        "`format` TEXT NOT NULL, " +
                        "`firstTeamId` INTEGER NOT NULL, " +
                        "`currentStep` INTEGER NOT NULL, " +
                        "`finished` INTEGER NOT NULL, " +
                        "`resultMaps` TEXT NOT NULL, " +
                        "`createdAt` INTEGER NOT NULL, " +
                        "`finishedAt` INTEGER, " +
                        "PRIMARY KEY(`matchId`))"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `veto_actions` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`matchId` TEXT NOT NULL, " +
                        "`step` INTEGER NOT NULL, " +
                        "`teamId` INTEGER NOT NULL, " +
                        "`action` TEXT NOT NULL, " +
                        "`mapId` TEXT NOT NULL, " +
                        "`createdAt` INTEGER NOT NULL)"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_veto_actions_matchId` ON `veto_actions` (`matchId`)")
            }
        }

        fun build(context: Context): AppDatabase =
            Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "duelcove.db")
                .addMigrations(MIGRATION_1_2)
                .build()
    }
}
