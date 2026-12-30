package com.duelcove.app.domain

/** Идентификаторы достижений. Используются как ключи в базе данных. */
enum class AchievementId(val iconKey: String) {
    FIRST_STEP("flag"),
    ARENA_FIGHTER("shield"),
    FIRST_WIN("trophy"),
    VETERAN("medal"),
    WIN_STREAK("fire"),
    TEAM_PLAYER("group"),
    CAPTAIN("crown"),
    COLLECTOR("collection"),
    ACTIVE_PLAYER("bolt"),
    LEGEND("legend")
}

data class AchievementDef(
    val id: AchievementId,
    val title: String,
    val description: String,
    val condition: String,
    val target: Int
)

data class AchievementInput(
    val registered: Boolean = false,
    val tournamentsParticipated: Int = 0,
    val wins: Int = 0,
    val bestWinStreak: Int = 0,
    val matchesPlayed: Int = 0,
    val inTeam: Boolean = false,
    val isCaptain: Boolean = false
)

data class AchievementProgress(
    val def: AchievementDef,
    val current: Int,
    val target: Int,
    val unlocked: Boolean,
    val unlockedAt: Long? = null
) {
    val fraction: Float get() = if (target <= 0) 0f else (current.toFloat() / target).coerceIn(0f, 1f)
}

data class AchievementEvaluation(
    val progress: List<AchievementProgress>,
    val newlyUnlocked: List<AchievementId>
)

object Achievements {
    val all: List<AchievementDef> = listOf(
        AchievementDef(
            AchievementId.FIRST_STEP, "Первый шаг",
            "Завершить регистрацию в DUELCOVE и создать профиль бойца.",
            "Заполнить профиль: никнейм и игровой ID.", 1
        ),
        AchievementDef(
            AchievementId.ARENA_FIGHTER, "Боец арены",
            "Принять участие в первом турнире и выйти на матч.",
            "Сыграть хотя бы один матч на турнире.", 1
        ),
        AchievementDef(
            AchievementId.FIRST_WIN, "Первая победа",
            "Одержать первую победу в матче DUELCOVE.",
            "Выиграть один матч.", 1
        ),
        AchievementDef(
            AchievementId.VETERAN, "Ветеран",
            "Принять участие в десяти турнирах DUELCOVE.",
            "Сыграть матчи на 10 разных турнирах.", 10
        ),
        AchievementDef(
            AchievementId.WIN_STREAK, "Победная серия",
            "Одержать три победы подряд.",
            "Выиграть 3 матча без поражений между ними.", 3
        ),
        AchievementDef(
            AchievementId.TEAM_PLAYER, "Командный игрок",
            "Вступить в команду или создать собственную.",
            "Быть участником хотя бы одной команды.", 1
        ),
        AchievementDef(
            AchievementId.CAPTAIN, "Капитан",
            "Создать собственную команду.",
            "Создать команду в разделе «Команды».", 1
        ),
        AchievementDef(
            AchievementId.COLLECTOR, "Коллекционер",
            "Получить пять достижений DUELCOVE.",
            "Открыть 5 достижений.", 5
        ),
        AchievementDef(
            AchievementId.ACTIVE_PLAYER, "Активный участник",
            "Сыграть двадцать матчей на турнирах.",
            "Провести 20 матчей.", 20
        ),
        AchievementDef(
            AchievementId.LEGEND, "Легенда DUELCOVE",
            "Получить все основные достижения платформы.",
            "Открыть 9 достижений из списка.", 9
        )
    )

    fun byId(id: AchievementId): AchievementDef = all.first { it.id == id }

    /**
     * Считает прогресс и определяет новые достижения.
     * [alreadyUnlocked] — ключи уже открытых достижений (имя enum).
     */
    fun evaluate(input: AchievementInput, alreadyUnlocked: Set<String>): AchievementEvaluation {
        val base: Map<AchievementId, Int> = mapOf(
            AchievementId.FIRST_STEP to if (input.registered) 1 else 0,
            AchievementId.ARENA_FIGHTER to input.tournamentsParticipated.coerceIn(0, 1),
            AchievementId.FIRST_WIN to input.wins.coerceIn(0, 1),
            AchievementId.VETERAN to input.tournamentsParticipated.coerceAtLeast(0),
            AchievementId.WIN_STREAK to input.bestWinStreak.coerceAtLeast(0),
            AchievementId.TEAM_PLAYER to if (input.inTeam) 1 else 0,
            AchievementId.CAPTAIN to if (input.isCaptain) 1 else 0,
            AchievementId.ACTIVE_PLAYER to input.matchesPlayed.coerceAtLeast(0)
        )
        val targets: Map<AchievementId, Int> = all.associate { it.id to it.target }

        val unlockedBase = base.filter { (id, current) -> current >= (targets[id] ?: 1) }.keys
        val collectorCurrent = unlockedBase.size.coerceAtMost(5)
        val collectorUnlocked = collectorCurrent >= 5

        val beforeLegend: Set<AchievementId> = unlockedBase + if (collectorUnlocked) setOf(AchievementId.COLLECTOR) else emptySet()
        val legendCurrent = beforeLegend.size.coerceAtMost(9)
        val legendUnlocked = legendCurrent >= 9

        fun progressOf(id: AchievementId, current: Int, unlocked: Boolean): AchievementProgress {
            val def = byId(id)
            return AchievementProgress(
                def = def,
                current = current.coerceAtMost(def.target),
                target = def.target,
                unlocked = unlocked
            )
        }

        val list = mutableListOf<AchievementProgress>()
        for (def in all) {
            val p = when (def.id) {
                AchievementId.COLLECTOR -> progressOf(def.id, collectorCurrent, collectorUnlocked)
                AchievementId.LEGEND -> progressOf(def.id, legendCurrent, legendUnlocked)
                else -> progressOf(def.id, base[def.id] ?: 0, unlockedBase.contains(def.id))
            }
            list += p
        }
        val nowUnlocked = list.filter { it.unlocked }.map { it.def.id }
        val newly = nowUnlocked.filter { it.name !in alreadyUnlocked }
        return AchievementEvaluation(list, newly)
    }
}
