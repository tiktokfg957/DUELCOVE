package com.duelcove.app.domain

/** Формат серии. Veto-движок расширяемый: правила задаются списками шагов. */
enum class VetoFormat(val label: String) {
    BO1("BO1"),
    BO3("BO3"),
    BO5("BO5");

    /** Сколько карт определяется в итоговый маппул матча. */
    val mapsInSeries: Int
        get() = when (this) {
            BO1 -> 1
            BO3 -> 3
            BO5 -> 5
        }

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
    val defaultPool: List<String> get() = ids

    fun parsePool(raw: String): List<String> {
        val chosen = raw.split(",").map { it.trim() }.filter { it in ids }.distinct()
        return if (chosen.isEmpty()) ids else chosen
    }
}

/**
 * Движок veto карт по правилам Standoff 2 esports:
 * BO1 — команды поочерёдно банят карты, остаётся решающая карта;
 * BO3 — по бану от каждой стороны, два пика, ещё по бану, остаётся решающая;
 * BO5 — по бану от каждой стороны, затем по два пика, остаётся решающая карта.
 * Если турнирный пул меньше 7 карт, лишние баны отбрасываются с конца,
 * чтобы карты никогда не закончились раньше итогового набора.
 */
object VetoEngine {
    private fun baseSteps(format: VetoFormat): List<VetoStep> = when (format) {
        VetoFormat.BO1 -> listOf(
            VetoStep(VetoSide.FIRST, VetoActionType.BAN, 1),
            VetoStep(VetoSide.SECOND, VetoActionType.BAN, 2),
            VetoStep(VetoSide.FIRST, VetoActionType.BAN, 3),
            VetoStep(VetoSide.SECOND, VetoActionType.BAN, 4),
            VetoStep(VetoSide.FIRST, VetoActionType.BAN, 5),
            VetoStep(VetoSide.SECOND, VetoActionType.BAN, 6)
        )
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

    /** Можно ли провести veto в формате [format] на пуле из [poolSize] карт. */
    fun isPoolValid(format: VetoFormat, poolSize: Int): Boolean =
        poolSize >= format.mapsInSeries && steps(format, poolSize).isNotEmpty()

    fun steps(format: VetoFormat, poolSize: Int = MapPool.ids.size): List<VetoStep> {
        if (poolSize < format.mapsInSeries) return emptyList()
        val base = baseSteps(format)
        // Одна карта всегда остаётся решающей, поэтому действий не больше, чем poolSize - 1.
        val maxActions = poolSize - 1
        if (base.size <= maxActions) return base
        val result = base.toMutableList()
        while (result.size > maxActions) {
            val index = result.indexOfLast { it.action == VetoActionType.BAN }
            if (index < 0) return emptyList()
            result.removeAt(index)
        }
        return result
    }

    fun stepCount(format: VetoFormat, poolSize: Int = MapPool.ids.size): Int =
        steps(format, poolSize).size

    fun stepAt(format: VetoFormat, index: Int, poolSize: Int = MapPool.ids.size): VetoStep? =
        steps(format, poolSize).getOrNull(index)

    /** Карты, которые ещё не участвовали в veto. */
    fun deciderMapIds(poolIds: List<String>, takenMapIds: List<String>): List<String> =
        poolIds.filter { it !in takenMapIds }

    /**
     * Итоговый маппул матча после завершения всех шагов.
     * [takenMapIds] — карты в порядке действий (баны и пики).
     * Результат: выбранные карты (PICK) по порядку, затем оставшаяся решающая карта.
     */
    fun resultMaps(
        format: VetoFormat,
        poolIds: List<String>,
        actions: List<VetoActionType>,
        mapIds: List<String>
    ): List<String> {
        require(actions.size == stepCount(format, poolIds.size)) { "Veto ещё не завершено" }
        val picks = actions.indices
            .filter { actions[it] == VetoActionType.PICK }
            .map { mapIds[it] }
        val remaining = deciderMapIds(poolIds, mapIds)
        return (picks + remaining).distinct().take(format.mapsInSeries)
    }

    /** Проверка, что карта есть в пуле турнира и ещё доступна для выбора. */
    fun isAvailable(mapId: String, takenMapIds: List<String>, poolIds: List<String> = MapPool.ids): Boolean =
        mapId in poolIds && mapId !in takenMapIds
}
