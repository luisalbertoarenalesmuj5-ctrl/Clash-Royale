package com.example.battle

import com.example.model.ArenaDefinition
import com.example.model.CardCatalog
import com.example.model.CardDefinition
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

class BattleEngine(
    private val scope: CoroutineScope,
    private val soundManager: BattleSoundManager,
    private val onLocalPlayBroadcast: ((cardId: String, cardLevel: Int, gridX: Float, gridY: Float) -> Unit)? = null,
    private val onMatchEnded: ((BattleResult) -> Unit)? = null
) {
    private val _state = MutableStateFlow(BattleUiState())
    val state: StateFlow<BattleUiState> = _state.asStateFlow()

    private var playerDeckQueue: MutableList<String> = mutableListOf()
    private var enemyDeckQueue: MutableList<String> = mutableListOf()
    private var enemyHand: MutableList<String> = mutableListOf()
    private var enemyNextCard: String = "knight"
    private var enemyCardLevels: Map<String, Int> = emptyMap()
    private var aiDecisionTimer: Float = 1.8f
    private var simulationJob: Job? = null
    private var idSeq = 0
    private var lastReportedEnd = false

    private fun nextId(prefix: String): String {
        idSeq += 1
        return "${prefix}_$idSeq"
    }

    fun startMatch(
        arena: ArenaDefinition,
        mode: MatchMode,
        playerName: String,
        enemyName: String,
        playerKingLevel: Int,
        enemyKingLevel: Int,
        playerDeck: List<String>,
        playerCardLevels: Map<String, Int>,
        enemyDeck: List<String> = CardCatalog.defaultDeck
    ) {
        simulationJob?.cancel()
        lastReportedEnd = false
        val shuffledPlayer = (if (playerDeck.size == 8) playerDeck else CardCatalog.defaultDeck).shuffled().toMutableList()
        val pHand = shuffledPlayer.take(4)
        val pNext = shuffledPlayer[4]
        playerDeckQueue = shuffledPlayer.drop(5).toMutableList()

        val shuffledEnemy = (if (enemyDeck.size == 8) enemyDeck else CardCatalog.defaultDeck).shuffled().toMutableList()
        enemyHand = shuffledEnemy.take(4).toMutableList()
        enemyNextCard = shuffledEnemy[4]
        enemyDeckQueue = shuffledEnemy.drop(5).toMutableList()
        enemyCardLevels = CardCatalog.allCards.associate { it.id to enemyKingLevel.coerceIn(1, 16) }

        val initialTowers = buildInitialTowers(playerKingLevel, enemyKingLevel)

        _state.value = BattleUiState(
            arena = arena,
            mode = mode,
            playerName = playerName,
            enemyName = enemyName,
            playerKingLevel = playerKingLevel,
            enemyKingLevel = enemyKingLevel,
            elapsedSec = 0f,
            isSuddenDeath = false,
            elixirMultiplier = 1,
            playerElixir = 5.0f,
            enemyElixir = 5.0f,
            handCardIds = pHand,
            nextCardId = pNext,
            selectedHandIndex = 0,
            cardLevels = playerCardLevels,
            towers = initialTowers,
            bannerMessage = "¡A LA ARENA!",
            result = null
        )

        simulationJob = scope.launch {
            var lastTimeNs = System.nanoTime()
            var bannerClearTimer = 2.0f
            while (isActive) {
                delay(33L) // ~30 FPS deterministic tick
                val nowNs = System.nanoTime()
                val dt = ((nowNs - lastTimeNs) / 1_000_000_000f).coerceIn(0.01f, 0.06f)
                lastTimeNs = nowNs

                val current = _state.value
                if (current.result != null) {
                    if (!lastReportedEnd) {
                        lastReportedEnd = true
                        soundManager.playVictory(current.result.winner == TeamSide.PLAYER)
                        onMatchEnded?.invoke(current.result)
                    }
                    break
                }
                if (current.isPaused) continue

                if (current.bannerMessage != null) {
                    bannerClearTimer -= dt
                    if (bannerClearTimer <= 0f) {
                        _state.update { it.copy(bannerMessage = null) }
                    }
                } else {
                    bannerClearTimer = 2.4f
                }

                tickSimulation(dt)
            }
        }
    }

    private fun buildInitialTowers(playerKingLevel: Int, enemyKingLevel: Int): List<BattleTower> {
        val (ePMax, ePDmg, ePRate) = BattleTower.towerStatsForLevel(TowerKind.PRINCESS_LEFT, enemyKingLevel)
        val (eKMax, eKDmg, eKRate) = BattleTower.towerStatsForLevel(TowerKind.KING, enemyKingLevel)
        val (pPMax, pPDmg, pPRate) = BattleTower.towerStatsForLevel(TowerKind.PRINCESS_LEFT, playerKingLevel)
        val (pKMax, pKDmg, pKRate) = BattleTower.towerStatsForLevel(TowerKind.KING, playerKingLevel)

        return listOf(
            BattleTower("e_left", TeamSide.ENEMY, TowerKind.PRINCESS_LEFT, 3.5f, 6.5f, ePMax, ePMax, ePDmg, ePRate, 7.5f, true),
            BattleTower("e_right", TeamSide.ENEMY, TowerKind.PRINCESS_RIGHT, 14.5f, 6.5f, ePMax, ePMax, ePDmg, ePRate, 7.5f, true),
            BattleTower("e_king", TeamSide.ENEMY, TowerKind.KING, 9.0f, 3.0f, eKMax, eKMax, eKDmg, eKRate, 7.0f, false),
            BattleTower("p_left", TeamSide.PLAYER, TowerKind.PRINCESS_LEFT, 3.5f, 25.5f, pPMax, pPMax, pPDmg, pPRate, 7.5f, true),
            BattleTower("p_right", TeamSide.PLAYER, TowerKind.PRINCESS_RIGHT, 14.5f, 25.5f, pPMax, pPMax, pPDmg, pPRate, 7.5f, true),
            BattleTower("p_king", TeamSide.PLAYER, TowerKind.KING, 9.0f, 29.0f, pKMax, pKMax, pKDmg, pKRate, 7.0f, false)
        )
    }

    fun selectHandCard(index: Int) {
        _state.update { it.copy(selectedHandIndex = if (it.selectedHandIndex == index) null else index) }
    }

    fun togglePause() {
        _state.update { it.copy(isPaused = !it.isPaused) }
    }

    fun forfeitMatch() {
        _state.update { current ->
            if (current.result != null) return@update current
            current.copy(
                result = BattleResult(
                    winner = TeamSide.ENEMY,
                    playerCrowns = current.playerCrowns,
                    enemyCrowns = 3,
                    durationSec = current.elapsedSec.toInt()
                )
            )
        }
    }

    fun deploySelectedCardAt(gridX: Float, gridY: Float): Boolean {
        val current = _state.value
        if (current.result != null || current.isPaused) return false
        val idx = current.selectedHandIndex ?: return false
        if (idx !in current.handCardIds.indices) return false
        val cardId = current.handCardIds[idx]
        val card = CardCatalog.get(cardId)
        if (current.playerElixir < card.elixirCost) return false
        if (!current.isValidPlayerDrop(gridX, gridY)) return false

        val level = current.cardLevels[cardId] ?: current.playerKingLevel
        val spawned = createUnitsForCard(card, level, TeamSide.PLAYER, gridX.coerceIn(1f, 17f), gridY.coerceIn(11.2f, 30.5f))

        // Rotate hand & cycle queue
        val newHand = current.handCardIds.toMutableList()
        val replacedCard = current.nextCardId
        newHand[idx] = replacedCard
        playerDeckQueue.add(cardId)
        val newNext = playerDeckQueue.removeAt(0)

        val spawnFx = BattleEffect(
            id = nextId("fx"),
            kind = EffectKind.SPAWN_RING,
            x = gridX,
            y = gridY,
            radiusTiles = 1.3f,
            colorHex = 0xFF38BDF8,
            lifetimeSec = 0.45f,
            maxLifetimeSec = 0.45f
        )

        _state.update {
            it.copy(
                playerElixir = (it.playerElixir - card.elixirCost).coerceAtLeast(0f),
                handCardIds = newHand,
                nextCardId = newNext,
                selectedHandIndex = null,
                units = it.units + spawned,
                effects = it.effects + spawnFx
            )
        }
        soundManager.playDeploy()
        onLocalPlayBroadcast?.invoke(cardId, level, gridX, gridY)
        return true
    }

    fun spawnRemoteEnemyCard(cardId: String, cardLevel: Int, remoteGridX: Float, remoteGridY: Float) {
        val card = CardCatalog.get(cardId)
        // Mirror coordinates vertically so remote player's side maps to enemy top half
        val mirroredX = (18.0f - remoteGridX).coerceIn(1f, 17f)
        val mirroredY = (32.0f - remoteGridY).coerceIn(1.5f, 20.8f)
        val spawned = createUnitsForCard(card, cardLevel, TeamSide.ENEMY, mirroredX, mirroredY)
        val spawnFx = BattleEffect(
            id = nextId("fx"),
            kind = EffectKind.SPAWN_RING,
            x = mirroredX,
            y = mirroredY,
            radiusTiles = 1.3f,
            colorHex = 0xFFEF4444,
            lifetimeSec = 0.45f,
            maxLifetimeSec = 0.45f
        )
        _state.update { it.copy(units = it.units + spawned, effects = it.effects + spawnFx) }
        soundManager.playDeploy()
    }

    private fun createUnitsForCard(
        card: CardDefinition,
        level: Int,
        side: TeamSide,
        centerX: Float,
        centerY: Float
    ): List<BattleUnit> {
        val hp = card.hpAtLevel(level)
        val dmg = card.damageAtLevel(level)
        val chargeDmg = card.chargeDamageAtLevel(level)
        val offsets = when (card.unitCount) {
            1 -> listOf(0f to 0f)
            2 -> listOf(-0.6f to 0f, 0.6f to 0f)
            else -> listOf(0f to -0.55f, -0.65f to 0.45f, 0.65f to 0.45f)
        }
        return offsets.map { (dx, dy) ->
            BattleUnit(
                id = nextId("u"),
                card = card,
                level = level,
                side = side,
                x = (centerX + dx).coerceIn(0.8f, 17.2f),
                y = (centerY + dy).coerceIn(1.2f, 30.8f),
                hp = hp,
                maxHp = hp,
                damage = dmg,
                chargeDamage = chargeDmg
            )
        }
    }

    private fun tickSimulation(dt: Float) {
        val s = _state.value
        val newElapsed = s.elapsedSec + dt

        // Determine Sudden Death & Elixir multiplier (x1, x2 at 2:00, x3 at 4:00)
        var suddenDeath = s.isSuddenDeath
        var banner = s.bannerMessage
        if (!suddenDeath && newElapsed >= 180f) {
            val pC = s.playerCrowns
            val eC = s.enemyCrowns
            if (pC != eC) {
                _state.update {
                    it.copy(
                        elapsedSec = newElapsed,
                        result = BattleResult(
                            winner = if (pC > eC) TeamSide.PLAYER else TeamSide.ENEMY,
                            playerCrowns = pC,
                            enemyCrowns = eC,
                            durationSec = 180
                        )
                    )
                }
                return
            }
            suddenDeath = true
            banner = "¡MUERTE SÚBITA!"
        } else if (suddenDeath && newElapsed >= 300f) {
            // End of 2-min overtime -> tiebreaker by lowest tower HP or draw
            val pC = s.playerCrowns
            val eC = s.enemyCrowns
            val winner = when {
                pC > eC -> TeamSide.PLAYER
                eC > pC -> TeamSide.ENEMY
                else -> {
                    val minPlayerTower = s.towers.filter { it.side == TeamSide.PLAYER && it.isAlive }.minOfOrNull { it.hp } ?: 0
                    val minEnemyTower = s.towers.filter { it.side == TeamSide.ENEMY && it.isAlive }.minOfOrNull { it.hp } ?: 0
                    when {
                        minPlayerTower > minEnemyTower -> TeamSide.PLAYER
                        minEnemyTower > minPlayerTower -> TeamSide.ENEMY
                        else -> null
                    }
                }
            }
            _state.update {
                it.copy(
                    elapsedSec = newElapsed,
                    result = BattleResult(winner, pC, eC, 300)
                )
            }
            return
        }

        val mult = when {
            newElapsed >= 240f -> 3
            newElapsed >= 120f -> 2
            else -> 1
        }
        if (s.elixirMultiplier != mult) {
            banner = if (mult == 2) "¡ELIXIR x2!" else "¡ELIXIR x3!"
        }
        // Spec: x1 = 1 per 2.8s, x2 = 1 per 1.4s, x3 = 1 per 0.7s
        val elixirRate = when (mult) {
            1 -> 1f / 2.8f
            2 -> 1f / 1.4f
            else -> 1f / 0.7f
        }
        val pElixir = (s.playerElixir + elixirRate * dt).coerceAtMost(10f)
        val eElixir = (s.enemyElixir + elixirRate * dt).coerceAtMost(10f)

        val units = s.units.map { it.copy() }.toMutableList()
        val towers = s.towers.map { it.copy() }.toMutableList()
        val projectiles = s.projectiles.map { it.copy() }.toMutableList()
        val effects = s.effects.mapNotNull { fx ->
            val rem = fx.lifetimeSec - dt
            if (rem > 0f) fx.copy(lifetimeSec = rem) else null
        }.toMutableList()
        val dmgPopups = s.floatingDamages.mapNotNull { d ->
            val rem = d.lifetimeSec - dt
            if (rem > 0f) d.copy(lifetimeSec = rem, y = d.y - 0.8f * dt) else null
        }.toMutableList()

        // Smart Tactical AI decision step
        var updatedEnemyElixir = eElixir
        if (s.mode == MatchMode.VS_SMART_AI) {
            aiDecisionTimer -= dt
            if (aiDecisionTimer <= 0f) {
                aiDecisionTimer = 0.85f
                updatedEnemyElixir = runSmartAiStep(updatedEnemyElixir, units, towers, effects)
            }
        }

        // Update Units
        for (i in units.indices) {
            var u = units[i]
            if (!u.isAlive) continue
            if (u.hitFlashTimer > 0f) u = u.copy(hitFlashTimer = (u.hitFlashTimer - dt).coerceAtLeast(0f))
            if (u.attackAnimTimer > 0f) u = u.copy(attackAnimTimer = (u.attackAnimTimer - dt).coerceAtLeast(0f))

            if (u.spawnDelaySec > 0f) {
                units[i] = u.copy(spawnDelaySec = (u.spawnDelaySec - dt).coerceAtLeast(0f))
                continue
            }

            if (u.attackCooldown > 0f) {
                u = u.copy(attackCooldown = (u.attackCooldown - dt).coerceAtLeast(0f))
            }

            // Target selection
            val target = findBestTargetForUnit(u, units, towers)
            if (target != null) {
                val dist = hypot(target.x - u.x, target.y - u.y)
                val effectiveRange = u.card.rangeTiles + target.radiusOffset
                if (dist <= effectiveRange) {
                    val angle = atan2(target.y - u.y, target.x - u.x)
                    u = u.copy(facingAngleRad = angle)
                    val readyCooldown = if (u.firstHitPending) 0f else u.attackCooldown
                    if (readyCooldown <= 0f) {
                        val hitDamage = if (u.isCharging && u.chargeDamage != null) u.chargeDamage else u.damage
                        val isChargeHit = u.isCharging && u.chargeDamage != null
                        u = u.copy(
                            attackCooldown = u.card.hitSpeedSec,
                            firstHitPending = false,
                            attackAnimTimer = 0.28f,
                            isCharging = false,
                            chargeProgressTiles = 0f
                        )
                        executeUnitAttack(u, target, hitDamage, isChargeHit, units, towers, projectiles, effects, dmgPopups)
                    } else if (u.firstHitPending) {
                        u = u.copy(attackCooldown = u.card.firstHitSec, firstHitPending = false)
                    }
                } else {
                    u = moveUnitToward(u, target.x, target.y, dt)
                }
            }
            units[i] = u
        }

        // Soft separation between living ground/air units
        applyUnitSeparation(units, dt)

        // Update Towers
        for (ti in towers.indices) {
            var t = towers[ti]
            if (!t.isAlive) continue
            if (t.hitFlash > 0f) t = t.copy(hitFlash = (t.hitFlash - dt).coerceAtLeast(0f))
            if (!t.isActivated) {
                val sidePrincessDown = towers.any { it.side == t.side && it.kind != TowerKind.KING && !it.isAlive }
                if (t.hp < t.maxHp || sidePrincessDown) {
                    t = t.copy(isActivated = true)
                }
            }
            if (t.isActivated) {
                val cd = (t.attackCooldown - dt).coerceAtLeast(0f)
                val targetUnit = units.filter { it.isAlive && it.side != t.side && it.spawnDelaySec <= 0f }
                    .minByOrNull { hypot(it.x - t.x, it.y - t.y) }
                if (targetUnit != null && hypot(targetUnit.x - t.x, targetUnit.y - t.y) <= t.rangeTiles) {
                    val angleDeg = Math.toDegrees(atan2((targetUnit.y - t.y).toDouble(), (targetUnit.x - t.x).toDouble())).toFloat()
                    t = t.copy(turretAngleDeg = angleDeg)
                    if (cd <= 0f) {
                        projectiles.add(
                            BattleProjectile(
                                id = nextId("p"),
                                side = t.side,
                                kind = ProjectileKind.TOWER_BOLT,
                                startX = t.x,
                                startY = t.y,
                                x = t.x,
                                y = t.y,
                                targetX = targetUnit.x,
                                targetY = targetUnit.y,
                                targetId = targetUnit.id,
                                speedTilesPerSec = 11.5f,
                                damage = t.damage,
                                splashRadiusTiles = 0f,
                                hitsAir = true
                            )
                        )
                        t = t.copy(attackCooldown = t.hitSpeedSec)
                    } else {
                        t = t.copy(attackCooldown = cd)
                    }
                } else {
                    t = t.copy(attackCooldown = cd)
                }
            }
            towers[ti] = t
        }

        // Update Projectiles
        val remainingProjectiles = mutableListOf<BattleProjectile>()
        for (proj in projectiles) {
            var tx = proj.targetX
            var ty = proj.targetY
            val trackedUnit = units.firstOrNull { it.id == proj.targetId && it.isAlive }
            val trackedTower = towers.firstOrNull { it.id == proj.targetId && it.isAlive }
            if (trackedUnit != null) {
                tx = trackedUnit.x
                ty = trackedUnit.y
            } else if (trackedTower != null) {
                tx = trackedTower.x
                ty = trackedTower.y
            }
            val dx = tx - proj.x
            val dy = ty - proj.y
            val dist = hypot(dx, dy)
            val step = proj.speedTilesPerSec * dt
            if (dist <= step + 0.25f) {
                resolveProjectileImpact(proj, tx, ty, units, towers, effects, dmgPopups)
            } else {
                val nx = proj.x + (dx / dist) * step
                val ny = proj.y + (dy / dist) * step
                remainingProjectiles.add(proj.copy(x = nx, y = ny, targetX = tx, targetY = ty))
            }
        }

        // Remove dead units and check crown updates
        val aliveUnits = units.filter { it.isAlive }
        val newPlayerCrowns = computeCrowns(towers, TeamSide.PLAYER)
        val newEnemyCrowns = computeCrowns(towers, TeamSide.ENEMY)

        if (newPlayerCrowns > s.playerCrowns || newEnemyCrowns > s.enemyCrowns) {
            soundManager.playTowerDown()
        }

        val enemyKingDown = towers.none { it.side == TeamSide.ENEMY && it.kind == TowerKind.KING && it.isAlive }
        val playerKingDown = towers.none { it.side == TeamSide.PLAYER && it.kind == TowerKind.KING && it.isAlive }

        val matchResult: BattleResult? = when {
            enemyKingDown -> BattleResult(TeamSide.PLAYER, 3, newEnemyCrowns, newElapsed.toInt())
            playerKingDown -> BattleResult(TeamSide.ENEMY, newPlayerCrowns, 3, newElapsed.toInt())
            suddenDeath && newPlayerCrowns > s.playerCrowns -> BattleResult(TeamSide.PLAYER, newPlayerCrowns, newEnemyCrowns, newElapsed.toInt())
            suddenDeath && newEnemyCrowns > s.enemyCrowns -> BattleResult(TeamSide.ENEMY, newPlayerCrowns, newEnemyCrowns, newElapsed.toInt())
            else -> null
        }

        _state.update {
            it.copy(
                elapsedSec = newElapsed,
                isSuddenDeath = suddenDeath,
                elixirMultiplier = mult,
                playerElixir = pElixir,
                enemyElixir = updatedEnemyElixir,
                towers = towers,
                units = aliveUnits,
                projectiles = remainingProjectiles,
                effects = effects,
                floatingDamages = dmgPopups,
                playerCrowns = newPlayerCrowns,
                enemyCrowns = newEnemyCrowns,
                bannerMessage = banner,
                result = matchResult
            )
        }
    }

    private fun computeCrowns(towers: List<BattleTower>, scorer: TeamSide): Int {
        val defender = if (scorer == TeamSide.PLAYER) TeamSide.ENEMY else TeamSide.PLAYER
        val defTowers = towers.filter { it.side == defender }
        val kingDown = defTowers.any { it.kind == TowerKind.KING && !it.isAlive }
        if (kingDown) return 3
        return defTowers.count { it.kind != TowerKind.KING && !it.isAlive }
    }

    private data class TargetRef(
        val id: String,
        val isTower: Boolean,
        val x: Float,
        val y: Float,
        val radiusOffset: Float
    )

    private fun findBestTargetForUnit(
        unit: BattleUnit,
        units: List<BattleUnit>,
        towers: List<BattleTower>
    ): TargetRef? {
        val enemySide = if (unit.side == TeamSide.PLAYER) TeamSide.ENEMY else TeamSide.PLAYER
        if (!unit.targetsBuildingsOnly) {
            val sightRadius = maxOf(5.8f, unit.card.rangeTiles + 1.5f)
            val nearestEnemyUnit = units.filter {
                it.isAlive && it.side == enemySide && it.spawnDelaySec <= 0f && (!it.isFlying || unit.canHitAir)
            }.minByOrNull { hypot(it.x - unit.x, it.y - unit.y) }

            if (nearestEnemyUnit != null && hypot(nearestEnemyUnit.x - unit.x, nearestEnemyUnit.y - unit.y) <= sightRadius) {
                return TargetRef(nearestEnemyUnit.id, false, nearestEnemyUnit.x, nearestEnemyUnit.y, 0.35f)
            }
        }
        val nearestTower = towers.filter { it.isAlive && it.side == enemySide }
            .minByOrNull { hypot(it.x - unit.x, it.y - unit.y) }
            ?: return null
        val towerRadius = if (nearestTower.kind == TowerKind.KING) 1.35f else 1.05f
        return TargetRef(nearestTower.id, true, nearestTower.x, nearestTower.y, towerRadius)
    }

    private fun moveUnitToward(unit: BattleUnit, targetX: Float, targetY: Float, dt: Float): BattleUnit {
        var destX = targetX
        var destY = targetY
        var jumping = false
        var jumpProg = unit.jumpProgress

        val crossingRiver = (unit.y > 17.0f && targetY < 15.0f) || (unit.y < 15.0f && targetY > 17.0f)
        if (!unit.isFlying && crossingRiver) {
            if (unit.card.id == "hog_rider") {
                // Hog Rider leaps straight over the river!
                if (unit.y in 14.3f..17.7f) {
                    jumping = true
                    jumpProg = ((if (unit.side == TeamSide.PLAYER) (17.7f - unit.y) else (unit.y - 14.3f)) / 3.4f).coerceIn(0f, 1f)
                }
            } else {
                // Route via closest bridge (x = 3.5 or x = 14.5)
                val bridgeX = if (unit.x < 9.0f) 3.5f else 14.5f
                val bridgeEntryY = if (unit.y > 16.0f) 16.9f else 15.1f
                if (hypot(unit.x - bridgeX, unit.y - bridgeEntryY) > 0.7f) {
                    destX = bridgeX
                    destY = bridgeEntryY
                }
            }
        }

        val dx = destX - unit.x
        val dy = destY - unit.y
        val dist = hypot(dx, dy).coerceAtLeast(0.001f)
        val speedMult = when {
            unit.isCharging -> 2.0f
            jumping -> 1.25f
            else -> 1.0f
        }
        val step = unit.card.moveSpeedTilesPerSec * speedMult * dt
        val moveRatio = (step / dist).coerceAtMost(1f)
        val nx = (unit.x + dx * moveRatio).coerceIn(0.6f, 17.4f)
        val ny = (unit.y + dy * moveRatio).coerceIn(0.8f, 31.2f)
        val angle = atan2(dy, dx)

        val newChargeProg = if (unit.card.chargeDamageLevel11 != null && !unit.isCharging) {
            unit.chargeProgressTiles + step
        } else {
            unit.chargeProgressTiles
        }
        val nowCharging = unit.isCharging || (unit.card.chargeDamageLevel11 != null && newChargeProg >= 3.0f)

        return unit.copy(
            x = nx,
            y = ny,
            facingAngleRad = angle,
            walkPhase = unit.walkPhase + dt * 9f * speedMult,
            chargeProgressTiles = newChargeProg,
            isCharging = nowCharging,
            isJumpingRiver = jumping,
            jumpProgress = jumpProg
        )
    }

    private fun applyUnitSeparation(units: MutableList<BattleUnit>, dt: Float) {
        for (i in units.indices) {
            val a = units[i]
            if (!a.isAlive || a.isJumpingRiver) continue
            for (j in i + 1 until units.size) {
                val b = units[j]
                if (!b.isAlive || b.isJumpingRiver || a.isFlying != b.isFlying) continue
                val dx = b.x - a.x
                val dy = b.y - a.y
                val d = hypot(dx, dy)
                val minSep = 0.78f
                if (d in 0.001f..minSep) {
                    val push = (minSep - d) * 3.2f * dt
                    val px = (dx / d) * push
                    val py = (dy / d) * push
                    units[i] = units[i].copy(x = (a.x - px).coerceIn(0.6f, 17.4f), y = (a.y - py).coerceIn(0.8f, 31.2f))
                    units[j] = units[j].copy(x = (b.x + px).coerceIn(0.6f, 17.4f), y = (b.y + py).coerceIn(0.8f, 31.2f))
                }
            }
        }
    }

    private fun executeUnitAttack(
        attacker: BattleUnit,
        target: TargetRef,
        damage: Int,
        isChargeCrit: Boolean,
        units: MutableList<BattleUnit>,
        towers: MutableList<BattleTower>,
        projectiles: MutableList<BattleProjectile>,
        effects: MutableList<BattleEffect>,
        dmgPopups: MutableList<FloatingDamage>
    ) {
        if (attacker.card.rangeTiles >= 2.5f) {
            val projKind = when (attacker.card.id) {
                "wizard" -> ProjectileKind.FIREBALL
                "baby_dragon" -> ProjectileKind.DRAGON_EMBER
                else -> ProjectileKind.ARROW
            }
            projectiles.add(
                BattleProjectile(
                    id = nextId("p"),
                    side = attacker.side,
                    kind = projKind,
                    startX = attacker.x,
                    startY = attacker.y,
                    x = attacker.x,
                    y = attacker.y,
                    targetX = target.x,
                    targetY = target.y,
                    targetId = target.id,
                    speedTilesPerSec = if (projKind == ProjectileKind.ARROW) 10.5f else 8.5f,
                    damage = damage,
                    splashRadiusTiles = attacker.card.splashRadiusTiles,
                    hitsAir = attacker.canHitAir
                )
            )
            return
        }

        // Melee or 360 Spin Attack (Valkyrie)
        if (attacker.card.id == "valkyrie") {
            effects.add(
                BattleEffect(
                    id = nextId("fx"),
                    kind = EffectKind.SPIN_360,
                    x = attacker.x,
                    y = attacker.y,
                    radiusTiles = attacker.card.splashRadiusTiles,
                    colorHex = 0xFFFB7185,
                    lifetimeSec = 0.28f,
                    maxLifetimeSec = 0.28f
                )
            )
            val enemySide = if (attacker.side == TeamSide.PLAYER) TeamSide.ENEMY else TeamSide.PLAYER
            for (idx in units.indices) {
                val e = units[idx]
                if (e.isAlive && e.side == enemySide && !e.isFlying && hypot(e.x - attacker.x, e.y - attacker.y) <= attacker.card.splashRadiusTiles + 0.45f) {
                    applyDamageToUnit(idx, damage, false, units, dmgPopups)
                }
            }
            for (ti in towers.indices) {
                val t = towers[ti]
                if (t.isAlive && t.side == enemySide && hypot(t.x - attacker.x, t.y - attacker.y) <= attacker.card.splashRadiusTiles + 1.35f) {
                    applyDamageToTower(ti, damage, towers, effects, dmgPopups)
                }
            }
            soundManager.playImpact(false)
            return
        }

        // Single-target melee hit
        if (isChargeCrit) {
            effects.add(
                BattleEffect(
                    id = nextId("fx"),
                    kind = EffectKind.CHARGE_BURST,
                    x = target.x,
                    y = target.y,
                    radiusTiles = 1.15f,
                    colorHex = 0xFFFACC15,
                    lifetimeSec = 0.35f,
                    maxLifetimeSec = 0.35f
                )
            )
        } else {
            effects.add(
                BattleEffect(
                    id = nextId("fx"),
                    kind = EffectKind.SLASH,
                    x = target.x,
                    y = target.y,
                    radiusTiles = 0.7f,
                    colorHex = 0xFFFFFFFF,
                    lifetimeSec = 0.2f,
                    maxLifetimeSec = 0.2f
                )
            )
        }

        if (target.isTower) {
            val ti = towers.indexOfFirst { it.id == target.id && it.isAlive }
            if (ti >= 0) applyDamageToTower(ti, damage, towers, effects, dmgPopups)
        } else {
            val ui = units.indexOfFirst { it.id == target.id && it.isAlive }
            if (ui >= 0) applyDamageToUnit(ui, damage, isChargeCrit, units, dmgPopups)
        }
        soundManager.playImpact(isChargeCrit || attacker.card.id == "pekka")
    }

    private fun resolveProjectileImpact(
        proj: BattleProjectile,
        impactX: Float,
        impactY: Float,
        units: MutableList<BattleUnit>,
        towers: MutableList<BattleTower>,
        effects: MutableList<BattleEffect>,
        dmgPopups: MutableList<FloatingDamage>
    ) {
        val enemySide = if (proj.side == TeamSide.PLAYER) TeamSide.ENEMY else TeamSide.PLAYER
        if (proj.splashRadiusTiles > 0f) {
            effects.add(
                BattleEffect(
                    id = nextId("fx"),
                    kind = EffectKind.EXPLOSION,
                    x = impactX,
                    y = impactY,
                    radiusTiles = proj.splashRadiusTiles,
                    colorHex = if (proj.kind == ProjectileKind.FIREBALL) 0xFFF97316 else 0xFF34D399,
                    lifetimeSec = 0.32f,
                    maxLifetimeSec = 0.32f
                )
            )
            for (idx in units.indices) {
                val u = units[idx]
                if (u.isAlive && u.side == enemySide && (!u.isFlying || proj.hitsAir)) {
                    if (hypot(u.x - impactX, u.y - impactY) <= proj.splashRadiusTiles + 0.35f) {
                        applyDamageToUnit(idx, proj.damage, false, units, dmgPopups)
                    }
                }
            }
            for (ti in towers.indices) {
                val t = towers[ti]
                if (t.isAlive && t.side == enemySide) {
                    val tr = if (t.kind == TowerKind.KING) 1.3f else 1.0f
                    if (hypot(t.x - impactX, t.y - impactY) <= proj.splashRadiusTiles + tr) {
                        applyDamageToTower(ti, proj.damage, towers, effects, dmgPopups)
                    }
                }
            }
        } else {
            val ui = units.indexOfFirst { it.id == proj.targetId && it.isAlive }
            if (ui >= 0) {
                applyDamageToUnit(ui, proj.damage, false, units, dmgPopups)
            } else {
                val ti = towers.indexOfFirst { it.id == proj.targetId && it.isAlive }
                if (ti >= 0) applyDamageToTower(ti, proj.damage, towers, effects, dmgPopups)
            }
        }
    }

    private fun applyDamageToUnit(
        idx: Int,
        damage: Int,
        isCrit: Boolean,
        units: MutableList<BattleUnit>,
        dmgPopups: MutableList<FloatingDamage>
    ) {
        val u = units[idx]
        val newHp = (u.hp - damage).coerceAtLeast(0)
        units[idx] = u.copy(hp = newHp, hitFlashTimer = 0.14f)
        dmgPopups.add(FloatingDamage(nextId("d"), u.x, u.y - 0.5f, "-$damage", isCrit, 0.55f))
    }

    private fun applyDamageToTower(
        ti: Int,
        damage: Int,
        towers: MutableList<BattleTower>,
        effects: MutableList<BattleEffect>,
        dmgPopups: MutableList<FloatingDamage>
    ) {
        val t = towers[ti]
        val newHp = (t.hp - damage).coerceAtLeast(0)
        towers[ti] = t.copy(hp = newHp, hitFlash = 0.16f, isActivated = true)
        dmgPopups.add(FloatingDamage(nextId("d"), t.x, t.y - 0.8f, "-$damage", false, 0.65f))
        if (newHp <= 0) {
            effects.add(
                BattleEffect(
                    id = nextId("fx"),
                    kind = EffectKind.TOWER_COLLAPSE,
                    x = t.x,
                    y = t.y,
                    radiusTiles = 2.4f,
                    colorHex = 0xFFFBBF24,
                    lifetimeSec = 0.65f,
                    maxLifetimeSec = 0.65f
                )
            )
        }
    }

    private fun runSmartAiStep(
        enemyElixir: Float,
        units: MutableList<BattleUnit>,
        towers: List<BattleTower>,
        effects: MutableList<BattleEffect>
    ): Float {
        // Check if player troops are threatening AI side (y < 16.5f)
        val threats = units.filter { it.isAlive && it.side == TeamSide.PLAYER && it.y < 16.5f }
        if (threats.isNotEmpty()) {
            val topThreat = threats.minByOrNull { it.y }!!
            val defenderCardId = when {
                topThreat.isFlying -> listOf("wizard", "archers", "baby_dragon").firstOrNull { it in enemyHand }
                topThreat.card.id in listOf("giant", "pekka", "hog_rider", "prince") ->
                    listOf("skeletons", "pekka", "valkyrie", "archers").firstOrNull { it in enemyHand }
                topThreat.card.unitCount > 1 ->
                    listOf("valkyrie", "wizard", "baby_dragon").firstOrNull { it in enemyHand }
                else -> enemyHand.minByOrNull { CardCatalog.get(it).elixirCost }
            }
            if (defenderCardId != null) {
                val card = CardCatalog.get(defenderCardId)
                if (enemyElixir >= card.elixirCost) {
                    val dropX = if (card.rangeTiles >= 3.0f) {
                        if (topThreat.x < 9f) 4.5f else 13.5f
                    } else {
                        (topThreat.x + Random.nextFloat() * 1.2f - 0.6f).coerceIn(2.0f, 16.0f)
                    }
                    val dropY = (topThreat.y - if (card.rangeTiles >= 3.0f) 3.5f else 1.5f).coerceIn(3.5f, 14.2f)
                    return spawnAiCard(defenderCardId, enemyElixir, dropX, dropY, units, effects)
                }
            }
        }

        // Proactive push when elixir is high (>= 7.5f)
        if (enemyElixir >= 7.5f) {
            val laneLeft = Random.nextBoolean()
            val tankInHand = listOf("giant", "pekka", "knight").firstOrNull { it in enemyHand }
            val pressureCard = listOf("hog_rider", "prince", "baby_dragon").firstOrNull { it in enemyHand }
            val chosen = tankInHand ?: pressureCard ?: enemyHand.firstOrNull()
            if (chosen != null) {
                val card = CardCatalog.get(chosen)
                if (enemyElixir >= card.elixirCost) {
                    val x = if (laneLeft) 3.6f else 14.4f
                    val y = if (chosen in listOf("hog_rider", "prince")) 13.8f else 5.2f
                    return spawnAiCard(chosen, enemyElixir, x, y, units, effects)
                }
            }
        }

        // Support behind an active friendly tank
        val friendlyTank = units.firstOrNull {
            it.isAlive && it.side == TeamSide.ENEMY && it.card.id in listOf("giant", "pekka", "knight") && it.y in 6f..18f
        }
        if (friendlyTank != null && enemyElixir >= 4.0f) {
            val support = listOf("wizard", "baby_dragon", "archers", "valkyrie").firstOrNull { it in enemyHand }
            if (support != null) {
                val card = CardCatalog.get(support)
                if (enemyElixir >= card.elixirCost) {
                    return spawnAiCard(support, enemyElixir, friendlyTank.x, (friendlyTank.y - 2.0f).coerceIn(3.5f, 14.0f), units, effects)
                }
            }
        }
        return enemyElixir
    }

    private fun spawnAiCard(
        cardId: String,
        currentElixir: Float,
        gridX: Float,
        gridY: Float,
        units: MutableList<BattleUnit>,
        effects: MutableList<BattleEffect>
    ): Float {
        val card = CardCatalog.get(cardId)
        val idx = enemyHand.indexOf(cardId)
        if (idx >= 0) {
            enemyHand[idx] = enemyNextCard
            enemyDeckQueue.add(cardId)
            enemyNextCard = enemyDeckQueue.removeAt(0)
        }
        val lvl = enemyCardLevels[cardId] ?: 11
        units.addAll(createUnitsForCard(card, lvl, TeamSide.ENEMY, gridX, gridY))
        effects.add(
            BattleEffect(
                id = nextId("fx"),
                kind = EffectKind.SPAWN_RING,
                x = gridX,
                y = gridY,
                radiusTiles = 1.25f,
                colorHex = 0xFFEF4444,
                lifetimeSec = 0.4f,
                maxLifetimeSec = 0.4f
            )
        )
        return (currentElixir - card.elixirCost).coerceAtLeast(0f)
    }
}
