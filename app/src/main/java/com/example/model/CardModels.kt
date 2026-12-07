package com.example.model

import kotlin.math.pow
import kotlin.math.roundToInt

enum class CardRarity(val labelEs: String, val baseStartLevel: Int, val maxUpgradeCardsBase: Int) {
    COMMON("Común", 1, 2),
    RARE("Rara", 3, 2),
    EPIC("Épica", 6, 2)
}

enum class TargetPreference(val labelEs: String) {
    GROUND("Tierra"),
    AIR_AND_GROUND("Aire y Tierra"),
    BUILDINGS("Estructuras")
}

enum class MovementLayer(val labelEs: String) {
    GROUND("Terrestre"),
    AIR("Aérea")
}

enum class SpecialAbilityType(val labelEs: String, val detailEs: String) {
    NONE("Minitanque Versátil", "Equilibrio sólido entre vida, daño y coste para defender y liderar contraataques."),
    SWARM_TRIO("Enjambre x3", "Despliega 3 esqueletos rápidos que distraen atacantes de un solo objetivo por 1 de elixir."),
    TWIN_ARCHERS("Dúo a Distancia x2", "Dos arqueras que atacan aire y tierra; se pueden dividir tras la Torre del Rey."),
    AIR_SPLASH("Vuelo + Salpicadura", "Unidad aérea resistente que dispara bolas de fuego en área (radio 1.5 casillas)."),
    RIVER_JUMP("Salto de Río", "Salta directamente sobre el río y apunta únicamente a torres y estructuras."),
    SPIN_360("Ataque Giratorio 360°", "Gira su hacha golpeando a todas las tropas terrestres a su alrededor."),
    HEAVY_TANK("Tanque de Asedio", "Absorbe fuego masivo de torres (3,968 HP en Nv.11) mientras escoltas atacan detrás."),
    FIRE_SPLASH("Magia Explosiva", "Bolas de fuego de gran alcance (5.5 casillas) con daño de área aéreo y terrestre."),
    LANCE_CHARGE("Carga de Lanza x2", "Tras avanzar 3 casillas, duplica velocidad y duplica el daño de impacto (783 en Nv.11)."),
    ARMORED_TITAN("Golpe Devastador", "Armadura pesada con el mayor daño cuerpo a cuerpo del juego (842 por golpe en Nv.11).")
}

data class CardDefinition(
    val id: String,
    val nameEs: String,
    val elixirCost: Int,
    val rarity: CardRarity,
    val unitCount: Int,
    val baseHpLevel11: Int,
    val baseDamageLevel11: Int,
    val chargeDamageLevel11: Int? = null,
    val hitSpeedSec: Float,
    val firstHitSec: Float,
    val rangeTiles: Float,
    val splashRadiusTiles: Float = 0f,
    val moveSpeedTilesPerSec: Float,
    val speedLabelEs: String,
    val targetPreference: TargetPreference,
    val movementLayer: MovementLayer,
    val specialAbility: SpecialAbilityType,
    val tacticalRoleEs: String,
    val synergiesEs: String,
    val countersEs: String,
    val colorHex: Long
) {
    fun hpAtLevel(level: Int): Int {
        val factor = 1.10.pow(level - 11)
        return (baseHpLevel11 * factor).roundToInt().coerceAtLeast(1)
    }

    fun damageAtLevel(level: Int): Int {
        val factor = 1.10.pow(level - 11)
        return (baseDamageLevel11 * factor).roundToInt().coerceAtLeast(1)
    }

    fun chargeDamageAtLevel(level: Int): Int? {
        val base = chargeDamageLevel11 ?: return null
        val factor = 1.10.pow(level - 11)
        return (base * factor).roundToInt().coerceAtLeast(1)
    }

    fun dpsAtLevel(level: Int): Int {
        return (damageAtLevel(level) / hitSpeedSec).roundToInt()
    }

    fun upgradeGoldCost(currentLevel: Int): Int {
        return when (currentLevel) {
            1 -> 5
            2 -> 20
            3 -> 50
            4 -> 150
            5 -> 400
            6 -> 1000
            7 -> 2000
            8 -> 4000
            9 -> 8000
            10 -> 15000
            11 -> 35000
            12 -> 50000
            13 -> 75000
            14 -> 100000
            15 -> 125000
            else -> 0
        }
    }

    fun upgradeCardRequirement(currentLevel: Int): Int {
        return when (currentLevel) {
            1 -> 2
            2 -> 4
            3 -> 10
            4 -> 20
            5 -> 50
            6 -> 100
            7 -> 200
            8 -> 400
            9 -> 800
            10 -> 1000
            11 -> 1500
            12 -> 2500
            13 -> 3500
            14 -> 5000
            15 -> 7500
            else -> 0
        }.let { req ->
            when (rarity) {
                CardRarity.COMMON -> req
                CardRarity.RARE -> (req / 2).coerceAtLeast(2)
                CardRarity.EPIC -> (req / 4).coerceAtLeast(1)
            }
        }
    }
}

object CardCatalog {
    // Exact Level 11 tournament-standard stats from the specification document
    val allCards: List<CardDefinition> = listOf(
        CardDefinition(
            id = "knight",
            nameEs = "Caballero",
            elixirCost = 3,
            rarity = CardRarity.COMMON,
            unitCount = 1,
            baseHpLevel11 = 1766,
            baseDamageLevel11 = 202,
            hitSpeedSec = 1.2f,
            firstHitSec = 0.5f,
            rangeTiles = 1.2f,
            moveSpeedTilesPerSec = 1.85f,
            speedLabelEs = "Media (60)",
            targetPreference = TargetPreference.GROUND,
            movementLayer = MovementLayer.GROUND,
            specialAbility = SpecialAbilityType.NONE,
            tacticalRoleEs = "Minitanque versátil de primera línea",
            synergiesEs = "Arqueras, Mago, Bebé Dragón",
            countersEs = "Tropas aéreas, P.E.K.K.A., enjambres",
            colorHex = 0xFF3B82F6
        ),
        CardDefinition(
            id = "giant",
            nameEs = "Gigante",
            elixirCost = 5,
            rarity = CardRarity.RARE,
            unitCount = 1,
            baseHpLevel11 = 3968,
            baseDamageLevel11 = 253,
            hitSpeedSec = 1.5f,
            firstHitSec = 0.5f,
            rangeTiles = 1.2f,
            moveSpeedTilesPerSec = 1.35f,
            speedLabelEs = "Lenta (45)",
            targetPreference = TargetPreference.BUILDINGS,
            movementLayer = MovementLayer.GROUND,
            specialAbility = SpecialAbilityType.HEAVY_TANK,
            tacticalRoleEs = "Tanque pesado de asedio directo a torres",
            synergiesEs = "Mago, Príncipe, Bebé Dragón",
            countersEs = "P.E.K.K.A., Esqueletos, tropas de alto DPS",
            colorHex = 0xFFF97316
        ),
        CardDefinition(
            id = "wizard",
            nameEs = "Mago",
            elixirCost = 5,
            rarity = CardRarity.RARE,
            unitCount = 1,
            baseHpLevel11 = 832,
            baseDamageLevel11 = 281,
            hitSpeedSec = 1.4f,
            firstHitSec = 0.4f,
            rangeTiles = 5.5f,
            splashRadiusTiles = 1.5f,
            moveSpeedTilesPerSec = 1.85f,
            speedLabelEs = "Media (60)",
            targetPreference = TargetPreference.AIR_AND_GROUND,
            movementLayer = MovementLayer.GROUND,
            specialAbility = SpecialAbilityType.FIRE_SPLASH,
            tacticalRoleEs = "Apoyo a distancia con daño explosivo de área",
            synergiesEs = "Gigante, P.E.K.K.A., Caballero",
            countersEs = "Valquiria encima, Caballero, Príncipe",
            colorHex = 0xFFEF4444
        ),
        CardDefinition(
            id = "archers",
            nameEs = "Arqueras",
            elixirCost = 3,
            rarity = CardRarity.COMMON,
            unitCount = 2,
            baseHpLevel11 = 304,
            baseDamageLevel11 = 112,
            hitSpeedSec = 0.9f,
            firstHitSec = 0.4f,
            rangeTiles = 5.0f,
            moveSpeedTilesPerSec = 1.9f,
            speedLabelEs = "Media",
            targetPreference = TargetPreference.AIR_AND_GROUND,
            movementLayer = MovementLayer.GROUND,
            specialAbility = SpecialAbilityType.TWIN_ARCHERS,
            tacticalRoleEs = "Defensa aérea/terrestre divisible en dos líneas",
            synergiesEs = "Caballero, Gigante, Montapuercos",
            countersEs = "Valquiria, Bebé Dragón, Mago",
            colorHex = 0xFFEC4899
        ),
        CardDefinition(
            id = "baby_dragon",
            nameEs = "Bebé Dragón",
            elixirCost = 4,
            rarity = CardRarity.EPIC,
            unitCount = 1,
            baseHpLevel11 = 1152,
            baseDamageLevel11 = 168,
            hitSpeedSec = 1.5f,
            firstHitSec = 0.5f,
            rangeTiles = 3.5f,
            splashRadiusTiles = 1.5f,
            moveSpeedTilesPerSec = 2.65f,
            speedLabelEs = "Rápida (90)",
            targetPreference = TargetPreference.AIR_AND_GROUND,
            movementLayer = MovementLayer.AIR,
            specialAbility = SpecialAbilityType.AIR_SPLASH,
            tacticalRoleEs = "Escolta aérea resistente con daño en área",
            synergiesEs = "Gigante, P.E.K.K.A., Príncipe",
            countersEs = "Mago, Arqueras detrás de tanque",
            colorHex = 0xFF10B981
        ),
        CardDefinition(
            id = "skeletons",
            nameEs = "Esqueletos",
            elixirCost = 1,
            rarity = CardRarity.COMMON,
            unitCount = 3,
            baseHpLevel11 = 81,
            baseDamageLevel11 = 81,
            hitSpeedSec = 1.1f,
            firstHitSec = 0.3f,
            rangeTiles = 0.65f,
            moveSpeedTilesPerSec = 2.65f,
            speedLabelEs = "Rápida (90)",
            targetPreference = TargetPreference.GROUND,
            movementLayer = MovementLayer.GROUND,
            specialAbility = SpecialAbilityType.SWARM_TRIO,
            tacticalRoleEs = "Ciclo rápido de 1 elixir y distracción táctica",
            synergiesEs = "Montapuercos, Caballero, Arqueras",
            countersEs = "Valquiria, Bebé Dragón, Mago",
            colorHex = 0xFFCBD5E1
        ),
        CardDefinition(
            id = "prince",
            nameEs = "Príncipe",
            elixirCost = 5,
            rarity = CardRarity.EPIC,
            unitCount = 1,
            baseHpLevel11 = 1920,
            baseDamageLevel11 = 391,
            chargeDamageLevel11 = 783,
            hitSpeedSec = 1.4f,
            firstHitSec = 0.5f,
            rangeTiles = 1.6f,
            moveSpeedTilesPerSec = 1.85f,
            speedLabelEs = "Media (60) / Carga 120",
            targetPreference = TargetPreference.GROUND,
            movementLayer = MovementLayer.GROUND,
            specialAbility = SpecialAbilityType.LANCE_CHARGE,
            tacticalRoleEs = "Atacante de castigo con carga de doble daño",
            synergiesEs = "Gigante, Bebé Dragón, Valquiria",
            countersEs = "Esqueletos, P.E.K.K.A., distraer al centro",
            colorHex = 0xFFFACC15
        ),
        CardDefinition(
            id = "pekka",
            nameEs = "P.E.K.K.A.",
            elixirCost = 7,
            rarity = CardRarity.EPIC,
            unitCount = 1,
            baseHpLevel11 = 3760,
            baseDamageLevel11 = 842,
            hitSpeedSec = 1.8f,
            firstHitSec = 0.5f,
            rangeTiles = 1.2f,
            moveSpeedTilesPerSec = 1.35f,
            speedLabelEs = "Lenta (45)",
            targetPreference = TargetPreference.GROUND,
            movementLayer = MovementLayer.GROUND,
            specialAbility = SpecialAbilityType.ARMORED_TITAN,
            tacticalRoleEs = "Antitanque implacable y contraataque letal",
            synergiesEs = "Mago, Bebé Dragón, Arqueras",
            countersEs = "Esqueletos, ataques aéreos, distracción",
            colorHex = 0xFF8B5CF6
        ),
        CardDefinition(
            id = "hog_rider",
            nameEs = "Montapuercos",
            elixirCost = 4,
            rarity = CardRarity.RARE,
            unitCount = 1,
            baseHpLevel11 = 1697,
            baseDamageLevel11 = 317,
            hitSpeedSec = 1.6f,
            firstHitSec = 0.6f,
            rangeTiles = 0.9f,
            moveSpeedTilesPerSec = 3.35f,
            speedLabelEs = "Muy Rápida (120)",
            targetPreference = TargetPreference.BUILDINGS,
            movementLayer = MovementLayer.GROUND,
            specialAbility = SpecialAbilityType.RIVER_JUMP,
            tacticalRoleEs = "Condición de victoria rápida que salta el río",
            synergiesEs = "Esqueletos, Valquiria, Arqueras",
            countersEs = "P.E.K.K.A., Príncipe, enjambres + torres",
            colorHex = 0xFFD97706
        ),
        CardDefinition(
            id = "valkyrie",
            nameEs = "Valquiria",
            elixirCost = 4,
            rarity = CardRarity.RARE,
            unitCount = 1,
            baseHpLevel11 = 1907,
            baseDamageLevel11 = 266,
            hitSpeedSec = 1.5f,
            firstHitSec = 0.4f,
            rangeTiles = 1.2f,
            splashRadiusTiles = 1.5f,
            moveSpeedTilesPerSec = 1.45f,
            speedLabelEs = "Lenta (45)",
            targetPreference = TargetPreference.GROUND,
            movementLayer = MovementLayer.GROUND,
            specialAbility = SpecialAbilityType.SPIN_360,
            tacticalRoleEs = "Luchadora de área 360° contra escoltas y enjambres",
            synergiesEs = "Montapuercos (empuje), Arqueras, Bebé Dragón",
            countersEs = "Unidades aéreas, P.E.K.K.A.",
            colorHex = 0xFFFB7185
        )
    )

    private val byId = allCards.associateBy { it.id }

    fun get(id: String): CardDefinition = byId[id] ?: allCards.first()

    val defaultDeck: List<String> = listOf(
        "knight", "archers", "giant", "wizard",
        "baby_dragon", "skeletons", "prince", "valkyrie"
    )

    val defaultLevels: Map<String, Long> = allCards.associate { it.id to 11L }
    val defaultCounts: Map<String, Long> = allCards.associate { it.id to 25L }
}
