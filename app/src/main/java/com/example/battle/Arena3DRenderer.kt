package com.example.battle

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun Arena3DCanvas(
    battleState: BattleUiState,
    showGridOverlay: Boolean,
    onTapArena: (gridX: Float, gridY: Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(battleState.selectedHandIndex, battleState.leftEnemyPrincessDown, battleState.rightEnemyPrincessDown) {
                detectTapGestures { offset ->
                    val padX = size.width * 0.04f
                    val padY = size.height * 0.025f
                    val arenaW = size.width - padX * 2f
                    val arenaH = size.height - padY * 2f
                    val gx = ((offset.x - padX) / arenaW * 18f).coerceIn(0f, 18f)
                    val gy = ((offset.y - padY) / arenaH * 32f).coerceIn(0f, 32f)
                    onTapArena(gx, gy)
                }
            }
    ) {
        val padX = size.width * 0.04f
        val padY = size.height * 0.025f
        val arenaW = size.width - padX * 2f
        val arenaH = size.height - padY * 2f
        val tileW = arenaW / 18f
        val tileH = arenaH / 32f

        fun toScreen(gx: Float, gy: Float): Offset = Offset(padX + gx * tileW, padY + gy * tileH)

        // Outer medieval stone rampart frame
        drawRect(
            brush = Brush.verticalGradient(
                listOf(Color(0xFF0F172A), Color(battleState.arena.borderStoneHex), Color(0xFF090F1E))
            )
        )

        // Raised 3D Arena Floor Slab
        drawRoundRect(
            color = Color(0xAA000000),
            topLeft = Offset(padX - 5f, padY + 9f),
            size = Size(arenaW + 10f, arenaH + 7f),
            cornerRadius = CornerRadius(18f, 18f)
        )
        drawRoundRect(
            color = Color(battleState.arena.fieldPrimaryHex),
            topLeft = Offset(padX, padY),
            size = Size(arenaW, arenaH),
            cornerRadius = CornerRadius(14f, 14f)
        )

        // Checkerboard medieval turf tiles
        val altColor = Color(battleState.arena.fieldAlternateHex)
        for (row in 0 until 32) {
            if (row == 15 || row == 16) continue
            for (col in 0 until 18) {
                if ((row + col) % 2 == 0) {
                    drawRect(
                        color = altColor,
                        topLeft = Offset(padX + col * tileW, padY + row * tileH),
                        size = Size(tileW + 0.5f, tileH + 0.5f)
                    )
                }
            }
        }

        // Cobblestone royal lanes from towers to bridges
        val stoneLaneColor = Color(0x44E2E8F0)
        drawRoundRect(stoneLaneColor, Offset(padX + 2.70f * tileW, padY + 6.5f * tileH), Size(1.6f * tileW, 19f * tileH), CornerRadius(6f, 6f))
        drawRoundRect(stoneLaneColor, Offset(padX + 13.70f * tileW, padY + 6.5f * tileH), Size(1.6f * tileW, 19f * tileH), CornerRadius(6f, 6f))
        // Cross connector path in front of king towers
        drawRect(Color(0x28CBD5E1), Offset(padX + 2.7f * tileW, padY + 6.2f * tileH), Size(12.6f * tileW, 1.0f * tileH))
        drawRect(Color(0x28CBD5E1), Offset(padX + 2.7f * tileW, padY + 24.8f * tileH), Size(12.6f * tileW, 1.0f * tileH))

        // River with recessed bank shadow and animated water shimmer
        val riverTop = padY + 15f * tileH
        val riverHeight = 2f * tileH
        drawRect(Color(0x55000000), Offset(padX, riverTop - 3f), Size(arenaW, riverHeight + 6f))
        drawRect(
            brush = Brush.verticalGradient(
                listOf(Color(0xFF075985), Color(battleState.arena.riverColorHex), Color(0xFF0284C7), Color(0xFF075985))
            ),
            topLeft = Offset(padX, riverTop),
            size = Size(arenaW, riverHeight)
        )
        val waveShift = (battleState.elapsedSec * 24f) % (tileW * 3f)
        for (i in 0..8) {
            val wx = padX + ((i * tileW * 2.2f + waveShift) % arenaW)
            drawLine(
                color = Color(0x77BAE6FD),
                start = Offset(wx, riverTop + riverHeight * 0.40f),
                end = Offset((wx + tileW * 0.9f).coerceAtMost(padX + arenaW), riverTop + riverHeight * 0.40f),
                strokeWidth = 3f
            )
            drawLine(
                color = Color(0x44E0F2FE),
                start = Offset((wx + tileW * 0.4f).coerceAtMost(padX + arenaW), riverTop + riverHeight * 0.72f),
                end = Offset((wx + tileW * 1.1f).coerceAtMost(padX + arenaW), riverTop + riverHeight * 0.72f),
                strokeWidth = 2f
            )
        }

        // Two 3D Wooden & Stone Bridges
        drawBridge(padX + 2.3f * tileW, riverTop - 4f, 2.4f * tileW, riverHeight + 8f)
        drawBridge(padX + 13.3f * tileW, riverTop - 4f, 2.4f * tileW, riverHeight + 8f)

        // Corner Brazier Torch Glows
        val pulse = 0.85f + 0.15f * sin(battleState.elapsedSec * 5f)
        val corners = listOf(
            Offset(padX + 0.55f * tileW, padY + 0.6f * tileH),
            Offset(padX + 17.45f * tileW, padY + 0.6f * tileH),
            Offset(padX + 0.55f * tileW, padY + 31.4f * tileH),
            Offset(padX + 17.45f * tileW, padY + 31.4f * tileH)
        )
        corners.forEach { corner ->
            drawCircle(
                brush = Brush.radialGradient(listOf(Color(0x66F59E0B), Color.Transparent), center = corner, radius = tileW * 1.8f * pulse),
                radius = tileW * 1.8f * pulse,
                center = corner
            )
            drawCircle(Color(0xFFFBBF24), tileW * 0.25f, corner)
        }

        // Deployment validity overlay when a card is selected
        if (battleState.selectedHandIndex != null && showGridOverlay) {
            drawRect(
                color = Color(0x2810B981),
                topLeft = Offset(padX + 0.5f * tileW, padY + 17.3f * tileH),
                size = Size(17f * tileW, 13.7f * tileH)
            )
            drawRect(
                color = Color(0x8834D399),
                topLeft = Offset(padX + 0.5f * tileW, padY + 17.3f * tileH),
                size = Size(17f * tileW, 13.7f * tileH),
                style = Stroke(width = 3f)
            )
            if (battleState.leftEnemyPrincessDown) {
                drawRect(
                    color = Color(0x2810B981),
                    topLeft = Offset(padX + 0.5f * tileW, padY + 11.2f * tileH),
                    size = Size(8.5f * tileW, 6.1f * tileH)
                )
            }
            if (battleState.rightEnemyPrincessDown) {
                drawRect(
                    color = Color(0x2810B981),
                    topLeft = Offset(padX + 9.0f * tileW, padY + 11.2f * tileH),
                    size = Size(8.5f * tileW, 6.1f * tileH)
                )
            }
        }

        // Arena Stone Border Battlements
        drawRoundRect(
            color = Color(0xBB94A3B8),
            topLeft = Offset(padX, padY),
            size = Size(arenaW, arenaH),
            cornerRadius = CornerRadius(14f, 14f),
            style = Stroke(width = 4.5f)
        )

        // Draw Towers (depth-sorted by Y)
        battleState.towers.sortedBy { it.y }.forEach { tower ->
            val pos = toScreen(tower.x, tower.y)
            draw3DTower(tower, pos, tileW)
        }

        // Draw Ground & Flying Units depth-sorted by Y (air drawn above ground)
        battleState.units.sortedWith(compareBy<BattleUnit> { it.isFlying }.thenBy { it.y }).forEach { unit ->
            val pos = toScreen(unit.x, unit.y)
            draw3DUnit(unit, pos, tileW)
        }

        // Draw Projectiles
        battleState.projectiles.forEach { proj ->
            val pos = toScreen(proj.x, proj.y)
            drawProjectile(proj, pos, tileW)
        }

        // Draw Special Effects
        battleState.effects.forEach { fx ->
            val pos = toScreen(fx.x, fx.y)
            drawEffect(fx, pos, tileW)
        }
    }
}

private fun DrawScope.drawBridge(x: Float, y: Float, w: Float, h: Float) {
    drawRoundRect(
        color = Color(0x77000000),
        topLeft = Offset(x + 4f, y + 6f),
        size = Size(w, h),
        cornerRadius = CornerRadius(6f, 6f)
    )
    drawRoundRect(
        brush = Brush.horizontalGradient(listOf(Color(0xFF78350F), Color(0xFFD97706), Color(0xFF78350F))),
        topLeft = Offset(x, y),
        size = Size(w, h),
        cornerRadius = CornerRadius(6f, 6f)
    )
    val planks = 6
    for (i in 1 until planks) {
        val py = y + h * (i.toFloat() / planks)
        drawLine(Color(0xFF451A03), Offset(x + 3f, py), Offset(x + w - 3f, py), strokeWidth = 2.5f)
    }
    drawRect(Color(0xFFCBD5E1), Offset(x - 3f, y), Size(5f, h))
    drawRect(Color(0xFFCBD5E1), Offset(x + w - 2f, y), Size(5f, h))
}

private fun DrawScope.draw3DTower(tower: BattleTower, center: Offset, tileW: Float) {
    val isKing = tower.kind == TowerKind.KING
    val radius = tileW * if (isKing) 1.52f else 1.15f

    if (!tower.isAlive) {
        drawCircle(Color(0xAA0F172A), radius * 0.95f, center)
        drawCircle(Color(0xFF475569), radius * 0.72f, center, style = Stroke(width = 4f))
        drawCircle(Color(0x55F97316), radius * 0.35f, center)
        return
    }

    val teamPrimary = if (tower.side == TeamSide.PLAYER) Color(0xFF2563EB) else Color(0xFFDC2626)
    val teamRoof = if (tower.side == TeamSide.PLAYER) Color(0xFF60A5FA) else Color(0xFFF87171)
    val stoneBase = if (tower.hitFlash > 0f) Color(0xFFFFFFFF) else Color(0xFFE2E8F0)
    val stoneWall = if (tower.hitFlash > 0f) Color(0xFFFEE2E2) else Color(0xFF475569)

    // 3D Drop Shadow
    drawOval(
        color = Color(0x78000000),
        topLeft = Offset(center.x - radius * 1.08f, center.y - radius * 0.42f),
        size = Size(radius * 2.16f, radius * 1.72f)
    )

    // Extruded 3D Base Column
    val wallH = radius * 0.88f
    drawRoundRect(
        color = stoneWall,
        topLeft = Offset(center.x - radius, center.y - radius * 0.42f),
        size = Size(radius * 2f, radius * 1.25f),
        cornerRadius = CornerRadius(12f, 12f)
    )
    // Top Battlement Platform
    drawRoundRect(
        color = stoneBase,
        topLeft = Offset(center.x - radius, center.y - wallH),
        size = Size(radius * 2f, radius * 1.1f),
        cornerRadius = CornerRadius(12f, 12f)
    )
    // Corner Merlons (Battlements)
    val merlon = radius * 0.34f
    listOf(
        Offset(center.x - radius, center.y - wallH),
        Offset(center.x + radius - merlon, center.y - wallH),
        Offset(center.x - radius, center.y - wallH + radius * 1.1f - merlon),
        Offset(center.x + radius - merlon, center.y - wallH + radius * 1.1f - merlon)
    ).forEach { m ->
        drawRoundRect(Color(0xFF94A3B8), m, Size(merlon, merlon), CornerRadius(4f, 4f))
    }

    // Colored Royal Banner Roof
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(teamRoof, teamPrimary)),
        topLeft = Offset(center.x - radius * 0.72f, center.y - wallH + radius * 0.16f),
        size = Size(radius * 1.44f, radius * 0.78f),
        cornerRadius = CornerRadius(8f, 8f)
    )
    drawRoundRect(
        color = Color(0xFFFDE68A),
        topLeft = Offset(center.x - radius * 0.72f, center.y - wallH + radius * 0.16f),
        size = Size(radius * 1.44f, radius * 0.78f),
        cornerRadius = CornerRadius(8f, 8f),
        style = Stroke(width = 2.5f)
    )

    // King Crown or Princess Turret
    if (isKing) {
        val crownOffset = if (tower.isActivated) -radius * 0.35f else -radius * 0.12f
        val crownCenter = Offset(center.x, center.y - wallH * 0.55f + crownOffset)
        drawCircle(Color(0xFFF59E0B), radius * 0.38f, crownCenter)
        drawCircle(Color(0xFFFEF08A), radius * 0.22f, crownCenter)
        if (tower.isActivated) {
            rotate(tower.turretAngleDeg, pivot = crownCenter) {
                drawRoundRect(
                    color = Color(0xFF0F172A),
                    topLeft = Offset(crownCenter.x, crownCenter.y - 5f),
                    size = Size(radius * 0.72f, 10f),
                    cornerRadius = CornerRadius(4f, 4f)
                )
            }
        }
    } else {
        val turretPos = Offset(center.x, center.y - wallH * 0.45f)
        drawCircle(Color(0xFFFBBF24), radius * 0.27f, turretPos)
        rotate(tower.turretAngleDeg, pivot = turretPos) {
            drawLine(
                color = Color(0xFFFEF3C7),
                start = turretPos,
                end = Offset(turretPos.x + radius * 0.54f, turretPos.y),
                strokeWidth = 4.5f
            )
        }
    }

    // Tower Health Bar
    val barW = radius * 2.1f
    val barH = 8.5f
    val barY = center.y - wallH - 14f
    val ratio = (tower.hp.toFloat() / tower.maxHp.toFloat()).coerceIn(0f, 1f)
    drawRoundRect(Color(0xDD0F172A), Offset(center.x - barW / 2f, barY), Size(barW, barH), CornerRadius(4f, 4f))
    drawRoundRect(
        color = if (tower.side == TeamSide.PLAYER) Color(0xFF38BDF8) else Color(0xFFEF4444),
        topLeft = Offset(center.x - barW / 2f + 1f, barY + 1f),
        size = Size((barW - 2f) * ratio, barH - 2f),
        cornerRadius = CornerRadius(3f, 3f)
    )
}

private fun DrawScope.draw3DUnit(unit: BattleUnit, groundPos: Offset, tileW: Float) {
    val jumpHeight = if (unit.isJumpingRiver) sin(unit.jumpProgress * Math.PI).toFloat() * tileW * 1.4f else 0f
    val flyHeight = if (unit.isFlying) tileW * 1.25f + sin(unit.walkPhase * 0.7f) * 3.5f else 0f
    val bob = if (unit.spawnDelaySec <= 0f) abs(sin(unit.walkPhase)) * 3.5f else 0f
    val elevation = flyHeight + jumpHeight + bob

    val bodyRadius = tileW * when (unit.card.id) {
        "giant", "pekka" -> 0.86f
        "skeletons" -> 0.39f
        "archers" -> 0.46f
        "prince", "hog_rider", "valkyrie", "baby_dragon" -> 0.64f
        else -> 0.56f
    }

    // Ground Shadow
    val shadowScale = (1f - elevation / (tileW * 5f)).coerceIn(0.55f, 1f)
    drawOval(
        color = Color(0x6E000000),
        topLeft = Offset(groundPos.x - bodyRadius * shadowScale, groundPos.y - bodyRadius * 0.4f * shadowScale),
        size = Size(bodyRadius * 2f * shadowScale, bodyRadius * 1.0f * shadowScale)
    )

    val center = Offset(groundPos.x, groundPos.y - elevation)
    val teamRing = if (unit.side == TeamSide.PLAYER) Color(0xFF38BDF8) else Color(0xFFEF4444)
    val baseColor = if (unit.hitFlashTimer > 0f) Color.White else Color(unit.card.colorHex)

    // Team base indicator ring
    drawCircle(teamRing, bodyRadius * 1.12f, groundPos, style = Stroke(width = 3f))

    // Prince Charge Aura
    if (unit.isCharging) {
        drawCircle(Color(0x99FACC15), bodyRadius * 1.5f, center, style = Stroke(width = 4.5f))
    }

    val dirX = cos(unit.facingAngleRad)
    val dirY = sin(unit.facingAngleRad)

    when (unit.card.id) {
        "pekka" -> {
            drawCircle(Color(0xFF1E1B4B), bodyRadius, center)
            drawCircle(baseColor, bodyRadius * 0.84f, Offset(center.x, center.y - 2f))
            drawLine(Color(0xFFE879F9), Offset(center.x - bodyRadius * 0.6f, center.y - bodyRadius * 0.6f), Offset(center.x - bodyRadius, center.y - bodyRadius * 1.2f), 4.5f)
            drawLine(Color(0xFFE879F9), Offset(center.x + bodyRadius * 0.6f, center.y - bodyRadius * 0.6f), Offset(center.x + bodyRadius, center.y - bodyRadius * 1.2f), 4.5f)
            drawRect(Color(0xFFF0ABFC), Offset(center.x - bodyRadius * 0.45f, center.y - 3f), Size(bodyRadius * 0.9f, 4f))
            drawLine(Color(0xFFE2E8F0), center, Offset(center.x + dirX * bodyRadius * 1.45f, center.y + dirY * bodyRadius * 1.45f), 4.5f)
        }
        "baby_dragon" -> {
            val flap = sin(unit.walkPhase * 1.4f) * bodyRadius * 0.6f
            val leftWing = Path().apply {
                moveTo(center.x, center.y)
                lineTo(center.x - bodyRadius * 1.65f, center.y - flap)
                lineTo(center.x - bodyRadius * 0.8f, center.y + bodyRadius * 0.55f)
                close()
            }
            val rightWing = Path().apply {
                moveTo(center.x, center.y)
                lineTo(center.x + bodyRadius * 1.65f, center.y - flap)
                lineTo(center.x + bodyRadius * 0.8f, center.y + bodyRadius * 0.55f)
                close()
            }
            drawPath(leftWing, Color(0xFF047857))
            drawPath(rightWing, Color(0xFF047857))
            drawCircle(baseColor, bodyRadius * 0.9f, center)
            drawCircle(Color(0xFFA7F3D0), bodyRadius * 0.42f, Offset(center.x, center.y - bodyRadius * 0.3f))
        }
        "prince" -> {
            drawCircle(Color(0xFF78350F), bodyRadius, center)
            drawCircle(baseColor, bodyRadius * 0.78f, Offset(center.x, center.y - 3f))
            drawLine(Color(0xFFFEF08A), center, Offset(center.x + dirX * bodyRadius * 1.75f, center.y + dirY * bodyRadius * 1.75f), strokeWidth = 5f)
        }
        "valkyrie" -> {
            drawCircle(baseColor, bodyRadius * 0.92f, center)
            drawCircle(Color(0xFFFDE68A), bodyRadius * 0.48f, Offset(center.x, center.y - 2f))
            val swingAngle = if (unit.attackAnimTimer > 0f) unit.attackAnimTimer * 24f else unit.facingAngleRad
            val ax = center.x + cos(swingAngle) * bodyRadius * 1.38f
            val ay = center.y + sin(swingAngle) * bodyRadius * 1.38f
            drawLine(Color(0xFFE2E8F0), center, Offset(ax, ay), strokeWidth = 5f)
        }
        "wizard" -> {
            drawCircle(Color(0xFF1D4ED8), bodyRadius * 0.96f, center)
            drawCircle(baseColor, bodyRadius * 0.58f, Offset(center.x, center.y - 2f))
            drawCircle(Color(0xFFFDE047), bodyRadius * 0.28f, Offset(center.x + dirX * bodyRadius * 0.85f, center.y + dirY * bodyRadius * 0.85f))
        }
        "knight" -> {
            drawCircle(Color(0xFF334155), bodyRadius * 1.02f, center)
            drawCircle(baseColor, bodyRadius * 0.82f, Offset(center.x, center.y - 2f))
            drawLine(Color(0xFFE2E8F0), center, Offset(center.x + dirX * bodyRadius * 1.35f, center.y + dirY * bodyRadius * 1.35f), strokeWidth = 4f)
        }
        "giant" -> {
            drawCircle(Color(0xFF78350F), bodyRadius * 1.05f, center)
            drawCircle(baseColor, bodyRadius * 0.88f, Offset(center.x, center.y - 3f))
            drawCircle(Color(0xFFEA580C), bodyRadius * 0.44f, Offset(center.x, center.y + bodyRadius * 0.15f))
        }
        "hog_rider" -> {
            drawCircle(Color(0xFF78350F), bodyRadius * 1.02f, center)
            drawCircle(baseColor, bodyRadius * 0.78f, Offset(center.x, center.y - 2f))
            drawLine(Color(0xFF94A3B8), center, Offset(center.x + dirX * bodyRadius * 1.35f, center.y + dirY * bodyRadius * 1.35f), strokeWidth = 5f)
        }
        "archers" -> {
            drawCircle(Color(0xFF831843), bodyRadius, center)
            drawCircle(baseColor, bodyRadius * 0.78f, Offset(center.x, center.y - 1f))
            drawCircle(Color(0xFFFDE68A), bodyRadius * 0.25f, Offset(center.x + dirX * bodyRadius * 0.7f, center.y + dirY * bodyRadius * 0.7f))
        }
        "skeletons" -> {
            drawCircle(Color(0xFF475569), bodyRadius * 1.05f, center)
            drawCircle(Color(0xFFF8FAFC), bodyRadius * 0.85f, center)
            drawCircle(Color(0xFF0F172A), bodyRadius * 0.22f, Offset(center.x - bodyRadius * 0.25f, center.y))
            drawCircle(Color(0xFF0F172A), bodyRadius * 0.22f, Offset(center.x + bodyRadius * 0.25f, center.y))
        }
        else -> {
            drawCircle(Color(0xFF0F172A), bodyRadius * 1.02f, center)
            drawCircle(baseColor, bodyRadius * 0.88f, Offset(center.x, center.y - 2f))
        }
    }

    if (unit.spawnDelaySec > 0f) {
        drawCircle(Color(0x88FFFFFF), bodyRadius * 0.7f, center, style = Stroke(width = 3f))
    }

    // Unit HP Bar
    if (unit.hp < unit.maxHp || unit.maxHp >= 1500) {
        val barW = bodyRadius * 2.2f
        val barH = 5.5f
        val barY = center.y - bodyRadius - 9f
        val ratio = (unit.hp.toFloat() / unit.maxHp.toFloat()).coerceIn(0f, 1f)
        drawRect(Color(0xCC0F172A), Offset(center.x - barW / 2f, barY), Size(barW, barH))
        drawRect(
            color = if (unit.side == TeamSide.PLAYER) Color(0xFF38BDF8) else Color(0xFFEF4444),
            topLeft = Offset(center.x - barW / 2f, barY),
            size = Size(barW * ratio, barH)
        )
    }
}

private fun DrawScope.drawProjectile(proj: BattleProjectile, pos: Offset, tileW: Float) {
    when (proj.kind) {
        ProjectileKind.FIREBALL -> {
            drawCircle(Color(0x88F97316), tileW * 0.56f, pos)
            drawCircle(Color(0xFFFACC15), tileW * 0.32f, pos)
        }
        ProjectileKind.DRAGON_EMBER -> {
            drawCircle(Color(0x8810B981), tileW * 0.48f, pos)
            drawCircle(Color(0xFFA7F3D0), tileW * 0.26f, pos)
        }
        ProjectileKind.TOWER_BOLT -> {
            drawCircle(if (proj.side == TeamSide.PLAYER) Color(0xFF38BDF8) else Color(0xFFEF4444), tileW * 0.26f, pos)
        }
        ProjectileKind.ARROW -> {
            drawCircle(Color(0xFFE2E8F0), tileW * 0.20f, pos)
        }
    }
}

private fun DrawScope.drawEffect(fx: BattleEffect, pos: Offset, tileW: Float) {
    val progress = (1f - fx.lifetimeSec / fx.maxLifetimeSec).coerceIn(0f, 1f)
    val alpha = (1f - progress).coerceIn(0f, 1f)
    val r = tileW * fx.radiusTiles * (0.45f + progress * 0.65f)
    val base = Color(fx.colorHex).copy(alpha = alpha)

    when (fx.kind) {
        EffectKind.SPIN_360, EffectKind.SPAWN_RING, EffectKind.CHARGE_BURST -> {
            drawCircle(base, r, pos, style = Stroke(width = 5.5f))
        }
        EffectKind.EXPLOSION, EffectKind.TOWER_COLLAPSE -> {
            drawCircle(base.copy(alpha = alpha * 0.45f), r, pos)
            drawCircle(base, r, pos, style = Stroke(width = 4.5f))
        }
        EffectKind.SLASH -> {
            drawLine(
                color = base,
                start = Offset(pos.x - r * 0.7f, pos.y - r * 0.7f),
                end = Offset(pos.x + r * 0.7f, pos.y + r * 0.7f),
                strokeWidth = 5f
            )
        }
    }
}
