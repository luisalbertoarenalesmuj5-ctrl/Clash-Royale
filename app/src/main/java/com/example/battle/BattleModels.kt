package com.example.battle

import com.example.model.ArenaCatalog
import com.example.model.ArenaDefinition
import com.example.model.CardDefinition
import com.example.model.MovementLayer
import com.example.model.TargetPreference
import kotlin.math.pow
import kotlin.math.roundToInt

enum class TeamSide { PLAYER, ENEMY }

enum class TowerKind { PRINCESS_LEFT, PRINCESS_RIGHT, KING }

data class BattleTower(
    val id: String,
    val side: TeamSide,
    val kind: TowerKind,
    val x: Float,
    val y: Float,
    val hp: Int,
    val maxHp: Int,
    val damage: Int,
    val hitSpeedSec: Float,
    val rangeTiles: Float,
    val isActivated: Boolean,
    val attackCooldown: Float = 0f,
    val turretAngleDeg: Float = if (side == TeamSide.PLAYER) -90f else 90f,
    val hitFlash: Float = 0f
) {
    val isAlive: Boolean get() = hp > 0

    companion object {
        fun towerStatsForLevel(kind: TowerKind, kingLevel: Int): Triple<Int, Int, Float> {
            val scale = 1.10.pow(kingLevel - 11)
            return if (kind == TowerKind.KING) {
                Triple((4824 * scale).roundToInt(), (109 * scale).roundToInt(), 1.0f)
            } else {
                Triple((3052 * scale).roundToInt(), (109 * scale).roundToInt(), 0.8f)
            }
        }
    }
}

data class BattleUnit(
    val id: String,
    val card: CardDefinition,
    val level: Int,
    val side: TeamSide,
    val x: Float,
    val y: Float,
    val hp: Int,
    val maxHp: Int,
    val damage: Int,
    val chargeDamage: Int?,
    val spawnDelaySec: Float = 0.85f,
    val attackCooldown: Float = 0f,
    val firstHitPending: Boolean = true,
    val chargeProgressTiles: Float = 0f,
    val isCharging: Boolean = false,
    val facingAngleRad: Float = if (side == TeamSide.PLAYER) (-Math.PI / 2).toFloat() else (Math.PI / 2).toFloat(),
    val walkPhase: Float = 0f,
    val attackAnimTimer: Float = 0f,
    val hitFlashTimer: Float = 0f,
    val jumpProgress: Float = 0f,
    val isJumpingRiver: Boolean = false
) {
    val isAlive: Boolean get() = hp > 0
    val isFlying: Boolean get() = card.movementLayer == MovementLayer.AIR
    val targetsBuildingsOnly: Boolean get() = card.targetPreference == TargetPreference.BUILDINGS
    val canHitAir: Boolean get() = card.targetPreference == TargetPreference.AIR_AND_GROUND
}

enum class ProjectileKind { ARROW, FIREBALL, DRAGON_EMBER, TOWER_BOLT }

data class BattleProjectile(
    val id: String,
    val side: TeamSide,
    val kind: ProjectileKind,
    val startX: Float,
    val startY: Float,
    val x: Float,
    val y: Float,
    val targetX: Float,
    val targetY: Float,
    val targetId: String,
    val speedTilesPerSec: Float,
    val damage: Int,
    val splashRadiusTiles: Float,
    val hitsAir: Boolean
)

enum class EffectKind { SLASH, SPIN_360, EXPLOSION, CHARGE_BURST, TOWER_COLLAPSE, SPAWN_RING }

data class BattleEffect(
    val id: String,
    val kind: EffectKind,
    val x: Float,
    val y: Float,
    val radiusTiles: Float,
    val colorHex: Long,
    val lifetimeSec: Float,
    val maxLifetimeSec: Float
)

data class FloatingDamage(
    val id: String,
    val x: Float,
    val y: Float,
    val text: String,
    val isCrit: Boolean,
    val lifetimeSec: Float
)

enum class MatchMode {
    VS_SMART_AI,
    ONLINE_RANKED,
    FRIENDLY
}

data class BattleResult(
    val winner: TeamSide?, // null = draw
    val playerCrowns: Int,
    val enemyCrowns: Int,
    val durationSec: Int
)

data class BattleUiState(
    val arena: ArenaDefinition = ArenaCatalog.arenas.first(),
    val mode: MatchMode = MatchMode.VS_SMART_AI,
    val playerName: String = "Tú",
    val enemyName: String = "Comandante IA",
    val playerKingLevel: Int = 11,
    val enemyKingLevel: Int = 11,
    val elapsedSec: Float = 0f,
    val isSuddenDeath: Boolean = false,
    val elixirMultiplier: Int = 1,
    val playerElixir: Float = 5.0f,
    val enemyElixir: Float = 5.0f,
    val handCardIds: List<String> = emptyList(),
    val nextCardId: String = "knight",
    val selectedHandIndex: Int? = null,
    val cardLevels: Map<String, Int> = emptyMap(),
    val towers: List<BattleTower> = emptyList(),
    val units: List<BattleUnit> = emptyList(),
    val projectiles: List<BattleProjectile> = emptyList(),
    val effects: List<BattleEffect> = emptyList(),
    val floatingDamages: List<FloatingDamage> = emptyList(),
    val playerCrowns: Int = 0,
    val enemyCrowns: Int = 0,
    val bannerMessage: String? = null,
    val result: BattleResult? = null,
    val isPaused: Boolean = false
) {
    val remainingSeconds: Int
        get() = if (!isSuddenDeath) {
            (180 - elapsedSec.toInt()).coerceAtLeast(0)
        } else {
            (300 - elapsedSec.toInt()).coerceAtLeast(0)
        }

    val leftEnemyPrincessDown: Boolean
        get() = towers.none { it.side == TeamSide.ENEMY && it.kind == TowerKind.PRINCESS_LEFT && it.isAlive }

    val rightEnemyPrincessDown: Boolean
        get() = towers.none { it.side == TeamSide.ENEMY && it.kind == TowerKind.PRINCESS_RIGHT && it.isAlive }

    fun isValidPlayerDrop(gridX: Float, gridY: Float): Boolean {
        if (gridX < 0.8f || gridX > 17.2f || gridY > 30.8f) return false
        if (gridY >= 17.3f) return true
        // Pocket unlocked if corresponding enemy princess tower fell
        if (gridY >= 11.2f && gridX < 9.0f && leftEnemyPrincessDown) return true
        if (gridY >= 11.2f && gridX >= 9.0f && rightEnemyPrincessDown) return true
        return false
    }
}
