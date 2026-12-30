package com.duelcove.app.domain

/** Формат серии. Veto-движок расширяемый: правила задаются списками шагов. */
enum class VetoFormat(val label: String) {
    BO1("BO1"),
    BO3("BO3"),
    BO5("BO5");

    companion object {
        fun parse(raw: String): VetoFormat = entries.firstOrNull { it.name == raw } ?: BO1
    }
}

enum class VetoSide { FIRST, SECOND }

enum class VetoActionType(val label: String) {
    BAN("Бан"),
    PICK("Пик")
}

/** Один шаг veto: какая сторона и что делает. */
data class VetoStep(
    val side: VetoSide,
    val action: VetoActionType,
    val mapNumber: Int = 1
)

/** Карта турнирного пула Standoff 2. */
data class MapInfo(
    val id: String,
    val name: String,
    val drawableName: String,
    val description: String
)

/** Турнирный пул карт DUELCOVE (7 актуальных карт Standoff 2). */
object MapPool {
    val maps: List<MapInfo> = listOf(
        MapInfo(
            "sandstone", "Sandstone", "map_sandstone",
            "Классическая пустынная карта с узкими проходами и точками A и B."
        ),
        MapInfo(
            "province", "Province", "map_province",
            "Провинциальный городок: дворы, крыши и борьба за центр карты."
        ),
        MapInfo(
            "rust", "Rust", "map_rust",
            "Промышленная зона с контейнерами, ангарами и длинными линиями."
        ),
        MapInfo(
            "breeze", "Breeze", "map_breeze",
            "Приморская карта с открытыми пространствами и быстрыми ротациями."
        ),
        MapInfo(
            "dune", "Dune", "map_dune",
            "Пустынные руины и песчаные коридоры с плотными стычками."
        ),
        MapInfo(
            "hanami", "Hanami", "map_hanami",
            "Японский квартал с пагодой, сакурой и несколькими ярусами."
        ),
        MapInfo(
            "prison", "Prison", "map_prison",
            "Зимняя тюремная зона с вышками, корпусами и закрытыми коридорами."
        )
    )

    fun byId(id: String): MapInfo? = maps.firstOrNull { it.id == id }
    fun name(id: String): String = byId(id)?.name ?: id
    val ids: List<String> get() = maps.map { it.id }
}

/**
 * Движок veto карт по правилам Standoff 2 esports:
 * BO1 — команды поочерёдно банят по 3 карты, остаётся решающая карта;
 * BO3 — по бану от каждой стороны, два пика, ещё по бану, остаётся решающая;
 * BO5 — по бану от каждой стороны, затем по два пика, остаётся решающая карта.
 * Правила описаны списком шагов, поэтому новый формат добавляется без переписывания UI.
 */
object VetoEngine {
    fun steps(format: VetoFormat): List<VetoStep> = when (format) {
        VetoFormat.BO1 -> List(3) {
            listOf(
                VetoStep(VetoSide.FIRST, VetoActionType.BAN),
                VetoStep(VetoSide.SECOND, VetoActionType.BAN)
            )
        }.flatten().mapIndexed { index, step -> step.copy(mapNumber = index + 1) }

        VetoFormat.BO3 -> listOf(
            VetoStep(VetoSide.FIRST, VetoActionType.BAN, 1),
            VetoStep(VetoSide.SECOND, VetoActionType.BAN, 2),
            VetoStep(VetoSide.FIRST, VetoActionType.PICK, 3),
            VetoStep(VetoSide.SECOND, VetoActionType.PICK, 4),
            VetoStep(VetoSide.FIRST, VetoActionType.BAN, 5),
            VetoStep(VetoSide.SECOND, VetoActionType.BAN, 6)
        )

        VetoFormat.BO5 -> listOf(
            VetoStep(VetoSide.FIRST, VetoActionType.BAN, 1),
            VetoStep(VetoSide.SECOND, VetoActionType.BAN, 2),
            VetoStep(VetoSide.FIRST, VetoActionType.PICK, 3),
            VetoStep(VetoSide.SECOND, VetoActionType.PICK, 4),
            VetoStep(VetoSide.FIRST, VetoActionType.PICK, 5),
            VetoStep(VetoSide.SECOND, VetoActionType.PICK, 6)
        )
    }

    fun stepCount(format: VetoFormat): Int = steps(format).size

    fun stepAt(format: VetoFormat, index: Int): VetoStep? = steps(format).getOrNull(index)

    /**
     * Итоговый маппул матча после завершения всех шагов.
     * [takenMapIds] — карты в порядке действий (баны и пики).
     * Результат: выбранные карты (PICK) по порядку, затем оставшаяся решающая карта.
     */
    fun deciderMapIds(takenMapIds: List<String>): List<String> =
        MapPool.ids.filter { it !in takenMapIds }

    fun resultMaps(
        format: VetoFormat,
        actions: List<VetoActionType>,
        mapIds: List<String>
    ): List<String> {
        require(actions.size == steps(format).size) { "Veto ещё не завершено" }
        val picks = actions.indices
            .filter { actions[it] == VetoActionType.PICK }
            .map { mapIds[it] }
        val remaining = deciderMapIds(mapIds)
        return when (format) {
            VetoFormat.BO1 -> remaining.take(1)
            VetoFormat.BO3 -> (picks + remaining).take(3)
            VetoFormat.BO5 -> (picks + remaining).take(5)
        }
    }

    /** Проверка, что карта ещё доступна для выбора. */
    fun isAvailable(mapId: String, takenMapIds: List<String>): Boolean =
        mapId in MapPool.ids && mapId !in takenMapIds
}
