package com.duelcove.app.data

/** Демонстрационные данные. Все они помечены в интерфейсе как тестовые. */
object SeedData {

    data class DemoTeam(
        val name: String,
        val tag: String,
        val emblem: Int,
        val captain: String,
        val roster: List<Pair<String, String>>,
        val wins: Int,
        val matches: Int,
        val description: String
    )

    data class DemoPlayer(
        val name: String,
        val tag: String,
        val points: Int,
        val wins: Int,
        val matches: Int
    )

    data class DemoResult(
        val teamA: String,
        val teamB: String,
        val scoreA: Int,
        val scoreB: Int,
        val tournament: String
    )

    data class NewsItem(
        val tag: String,
        val title: String,
        val body: String,
        val date: String
    )

    val teams: List<DemoTeam> = listOf(
        DemoTeam(
            "Crimson Wolves", "CW", 0, "Shiro",
            listOf("Shiro" to "CW_Shiro", "Kaito" to "CW_Kaito", "Raven" to "CW_Raven", "Nox" to "CW_Nox", "Mori" to "CW_Mori"),
            14, 20, "Агрессивная команда, играет на быстрых раундах и раннем захвате точек."
        ),
        DemoTeam(
            "Night Ravens", "NR", 1, "Vega",
            listOf("Vega" to "NR_Vega", "Lumen" to "NR_Lumen", "Dusk" to "NR_Dusk", "Orion" to "NR_Orion", "Echo" to "NR_Echo"),
            11, 18, "Стабильная пятёрка с сильной обороной и дисциплиной."
        ),
        DemoTeam(
            "Steel Phantoms", "SP", 5, "Helix",
            listOf("Helix" to "SP_Helix", "Grim" to "SP_Grim", "Volt" to "SP_Volt", "Frost" to "SP_Frost", "Axe" to "SP_Axe"),
            9, 16, "Команда выходного дня. Любит нестандартные раскидки."
        ),
        DemoTeam(
            "Redline Squad", "RS", 2, "Kira",
            listOf("Kira" to "RS_Kira", "Zed" to "RS_Zed", "Mira" to "RS_Mira", "Flint" to "RS_Flint", "Rook" to "RS_Rook"),
            8, 14, "Молодой состав, растёт от турнира к турниру."
        ),
        DemoTeam(
            "Polar Beasts", "PB", 4, "Boreas",
            listOf("Boreas" to "PB_Boreas", "Yuki" to "PB_Yuki", "Tundra" to "PB_Tundra", "Slate" to "PB_Slate", "Vento" to "PB_Vento"),
            7, 12, "Хладнокровные и терпеливые. Играют до последнего раунда."
        ),
        DemoTeam(
            "Zero Gravity", "ZG", 3, "Nova",
            listOf("Nova" to "ZG_Nova", "Pulse" to "ZG_Pulse", "Comet" to "ZG_Comet", "Drift" to "ZG_Drift", "Orbit" to "ZG_Orbit"),
            6, 13, "Экспериментальный состав с неожиданными решениями."
        ),
        DemoTeam(
            "Ion Force", "IF", 2, "Ion",
            listOf("Ion" to "IF_Ion", "Spark" to "IF_Spark", "Arc" to "IF_Arc", "Flux" to "IF_Flux", "Static" to "IF_Static"),
            5, 11, "Энергичная команда, часто меняет темп игры."
        ),
        DemoTeam(
            "Blackout", "BO", 0, "Shadow",
            listOf("Shadow" to "BO_Shadow", "Onyx" to "BO_Onyx", "Coal" to "BO_Coal", "Sable" to "BO_Sable", "Void" to "BO_Void"),
            4, 10, "Тёмная лошадка любительской сцены."
        )
    )

    val players: List<DemoPlayer> = listOf(
        DemoPlayer("Shiro", "CW", 1620, 24, 31),
        DemoPlayer("Vega", "NR", 1585, 21, 29),
        DemoPlayer("Helix", "SP", 1540, 19, 27),
        DemoPlayer("Kira", "RS", 1495, 17, 26),
        DemoPlayer("Raven", "CW", 1470, 16, 24),
        DemoPlayer("Boreas", "PB", 1435, 15, 24),
        DemoPlayer("Nova", "ZG", 1390, 13, 22),
        DemoPlayer("Zed", "RS", 1345, 12, 21),
        DemoPlayer("Ion", "IF", 1290, 10, 20),
        DemoPlayer("Shadow", "BO", 1240, 9, 19)
    )

    val demoResults: List<DemoResult> = listOf(
        DemoResult("Crimson Wolves", "Night Ravens", 13, 9, "DUELCOVE Arena Night"),
        DemoResult("Steel Phantoms", "Redline Squad", 13, 11, "DUELCOVE Arena Night"),
        DemoResult("Polar Beasts", "Zero Gravity", 8, 13, "Летний Кубок"),
        DemoResult("Night Ravens", "Blackout", 13, 4, "Летний Кубок")
    )

    val news: List<NewsItem> = listOf(
        NewsItem(
            "СОБЫТИЕ", "DUELCOVE Open #1: регистрация открыта",
            "Любительский турнир 1 на 1 для всех желающих. Участие бесплатное, без взносов и призовых.",
            "29 дек"
        ),
        NewsItem(
            "ГАЙД", "Как собрать команду 5 на 5",
            "Создайте команду в разделе «Команды», добавьте тег и логотип, затем зарегистрируйте состав на турнир.",
            "28 дек"
        ),
        NewsItem(
            "ИГРА", "Советы по Aim-режиму Standoff 2",
            "Короткие тренировки каждый день дают больше, чем редкие длинные сессии. Начните с 10 минут в день.",
            "27 дек"
        ),
        NewsItem(
            "ПЛАТФОРМА", "DUELCOVE 0.1.0: тестовая версия",
            "Это первый локальный тестовый билд. Данные хранятся только на вашем устройстве.",
            "26 дек"
        )
    )
}
