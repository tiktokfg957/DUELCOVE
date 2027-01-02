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
        VetoActionEntity::class,
        MatchMessageEntity::class,
        AdminTicketEntity::class,
        TicketMessageEntity::class
    ],
    version = 5,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun tournamentDao(): TournamentDao
    abstract fun teamDao(): TeamDao
    abstract fun matchDao(): MatchDao
    abstract fun achievementDao(): AchievementDao
    abstract fun notificationDao(): NotificationDao
    abstract fun vetoDao(): VetoDao
    abstract fun matchRoomDao(): MatchRoomDao

    companion object {
        /**
         * Миграция 1 → 2: удаляет демо-данные и старые одиночные/парные турниры,
         * переводит проект на командные турниры 5 на 5, добавляет квалификацию и veto.
         * Профиль пользователя (DataStore) и созданные пользователем команды сохраняются.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DELETE FROM team_members WHERE teamId IN (SELECT id FROM teams WHERE isDemo = 1)")
                db.execSQL("DELETE FROM teams WHERE isDemo = 1")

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

        /**
         * Миграция 2 → 3: матч-комнаты, чат командиров, подтверждение результата,
         * длительность квалификации, пул карт, правила результата и обращения к администратору.
         * Существующие профили, команды, турниры и достижения сохраняются.
         */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Турниры: новые настройки.
                db.execSQL("ALTER TABLE tournaments ADD COLUMN qualificationDays INTEGER NOT NULL DEFAULT 3")
                db.execSQL("ALTER TABLE tournaments ADD COLUMN qualificationEndsAt INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE tournaments ADD COLUMN mapPool TEXT NOT NULL DEFAULT 'sandstone,province,rust,breeze,dune,hanami,prison'")
                db.execSQL("ALTER TABLE tournaments ADD COLUMN resultRule TEXT NOT NULL DEFAULT 'OPPONENT_CONFIRM'")
                db.execSQL("ALTER TABLE tournaments ADD COLUMN resultRulesText TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE tournaments ADD COLUMN createdAt INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE tournaments SET status = 'LIVE' WHERE status = 'LIVE'")

                // Участники: командир и причина исключения.
                db.execSQL("ALTER TABLE participants ADD COLUMN captainName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE participants ADD COLUMN captainPlayerId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE participants ADD COLUMN captainUserId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE participants ADD COLUMN excludedReason TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE participants ADD COLUMN registeredAt INTEGER NOT NULL DEFAULT 0")
                db.execSQL(
                    "UPDATE participants SET captainName = COALESCE(" +
                        "(SELECT captainName FROM teams WHERE teams.id = participants.teamId), '')"
                )

                // Матчи: организация, готовность, лобби, результат и решения администратора.
                db.execSQL("ALTER TABLE bracket_matches ADD COLUMN scheduledAt INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE bracket_matches ADD COLUMN readyA INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE bracket_matches ADD COLUMN readyB INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE bracket_matches ADD COLUMN lobbyCreated INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE bracket_matches ADD COLUMN lobbyCreatorTeamId INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE bracket_matches ADD COLUMN lobbyCreatorName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE bracket_matches ADD COLUMN lobbyCreatorPlayerId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE bracket_matches ADD COLUMN resultSubmittedByTeamId INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE bracket_matches ADD COLUMN proposedWinnerId INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE bracket_matches ADD COLUMN proposedScoreA INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE bracket_matches ADD COLUMN proposedScoreB INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE bracket_matches ADD COLUMN mapResults TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE bracket_matches ADD COLUMN resultComment TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE bracket_matches ADD COLUMN screenshotPath TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE bracket_matches ADD COLUMN submittedAt INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE bracket_matches ADD COLUMN resolvedByAdmin INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE bracket_matches ADD COLUMN adminNote TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE bracket_matches ADD COLUMN techWin INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE bracket_matches ADD COLUMN updatedAt INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE bracket_matches SET status = 'IN_PROGRESS' WHERE status = 'LIVE'")

                // Команды: владелец и капитан для онлайн-прав.
                db.execSQL("ALTER TABLE teams ADD COLUMN captainUserId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE teams ADD COLUMN ownerUserId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE team_members ADD COLUMN userId TEXT NOT NULL DEFAULT ''")

                // Чат командиров и системные сообщения матч-комнаты.
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `match_messages` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`matchId` TEXT NOT NULL, " +
                        "`senderTeamId` INTEGER NOT NULL, " +
                        "`senderName` TEXT NOT NULL, " +
                        "`senderRole` TEXT NOT NULL, " +
                        "`kind` TEXT NOT NULL, " +
                        "`text` TEXT NOT NULL, " +
                        "`createdAt` INTEGER NOT NULL)"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_match_messages_matchId` ON `match_messages` (`matchId`)")

                // Обращения к администратору.
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `admin_tickets` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`tournamentId` INTEGER NOT NULL, " +
                        "`matchId` TEXT NOT NULL, " +
                        "`createdByTeamId` INTEGER NOT NULL, " +
                        "`createdByName` TEXT NOT NULL, " +
                        "`text` TEXT NOT NULL, " +
                        "`status` TEXT NOT NULL, " +
                        "`adminReply` TEXT NOT NULL, " +
                        "`createdAt` INTEGER NOT NULL, " +
                        "`resolvedAt` INTEGER NOT NULL)"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_admin_tickets_tournamentId` ON `admin_tickets` (`tournamentId`)")
            }
        }

        /**
         * Миграция 3 → 4: пауза турнира и серверные уведомления (синхронизация между устройствами).
         * Данные пользователя, команд и турниров сохраняются.
         */
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tournaments ADD COLUMN isPaused INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE tournaments ADD COLUMN pausedReason TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE notifications ADD COLUMN remoteId INTEGER NOT NULL DEFAULT 0")
            }
        }

        /**
         * Миграция 4 → 5: поддержка-чат, тема обращения, автор, архив команд.
         * Локальный кэш сохраняется; серверные данные обновляются из Supabase.
         */
        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE teams ADD COLUMN isDeleted INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE teams ADD COLUMN deletedAt INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE admin_tickets ADD COLUMN subject TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE admin_tickets ADD COLUMN createdByUserId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE admin_tickets ADD COLUMN updatedAt INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE admin_tickets ADD COLUMN lastMessageAt INTEGER NOT NULL DEFAULT 0")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `ticket_messages` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`ticketId` INTEGER NOT NULL, " +
                        "`senderRole` TEXT NOT NULL, " +
                        "`senderUserId` TEXT NOT NULL, " +
                        "`senderName` TEXT NOT NULL, " +
                        "`text` TEXT NOT NULL, " +
                        "`createdAt` INTEGER NOT NULL, " +
                        "`isRead` INTEGER NOT NULL)"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_ticket_messages_ticketId` ON `ticket_messages` (`ticketId`)")
            }
        }

        fun build(context: Context): AppDatabase =
            Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "duelcove.db")
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                .build()
    }
}
