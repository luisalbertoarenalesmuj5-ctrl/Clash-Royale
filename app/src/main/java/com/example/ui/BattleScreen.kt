package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.R
import com.example.battle.Arena3DCanvas
import com.example.battle.BattleUiState
import com.example.battle.TeamSide
import com.example.data.BattleRewardSummary
import com.example.model.CardCatalog
import com.example.ui.theme.BrightGold
import com.example.ui.theme.CrimsonRival
import com.example.ui.theme.ElixirDeep
import com.example.ui.theme.ElixirMagenta
import com.example.ui.theme.EmeraldVictory
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.RoyalCobalt
import com.example.ui.theme.RoyalNavy
import com.example.ui.theme.RoyalNavyCard
import com.example.ui.theme.SkyAzure

@Composable
fun BattleScreen(
    battleState: BattleUiState,
    showGridOverlay: Boolean,
    hapticsEnabled: Boolean,
    rewardSummary: BattleRewardSummary?,
    onSelectHandCard: (Int) -> Unit,
    onDeployAt: (Float, Float) -> Boolean,
    onTogglePause: () -> Unit,
    onForfeit: () -> Unit,
    onExitBattle: () -> Unit
) {
    val haptics = LocalHapticFeedback.current

    BackHandler(enabled = true) {
        if (battleState.result != null) {
            onExitBattle()
        } else {
            onTogglePause()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(RoyalNavy)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Top HUD: Enemy Info, Crowns, Match Timer, Elixir Multiplier, Pause
        Surface(
            color = Color(0xFF0F172A),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = battleState.enemyName,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color(0xFFFCA5A5),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${battleState.arena.nameEs} · Rey Nv.${battleState.enemyKingLevel}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Crown Scoreboard
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .background(RoyalNavyCard, RoundedCornerShape(12.dp))
                        .border(1.dp, ImperialGold.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text("${battleState.playerCrowns}", color = SkyAzure, fontWeight = FontWeight.Bold)
                    Icon(Icons.Default.Star, contentDescription = "Coronas", tint = BrightGold, modifier = Modifier.size(16.dp).padding(horizontal = 2.dp))
                    Text("-", color = Color.White)
                    Icon(Icons.Default.Star, contentDescription = null, tint = CrimsonRival, modifier = Modifier.size(16.dp).padding(horizontal = 2.dp))
                    Text("${battleState.enemyCrowns}", color = CrimsonRival, fontWeight = FontWeight.Bold)
                }

                Spacer(Modifier.width(8.dp))

                // Match Timer + x1/x2/x3 Elixir Multiplier
                val rem = battleState.remainingSeconds
                val mins = rem / 60
                val secs = rem % 60
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = String.format("%d:%02d", mins, secs),
                        style = MaterialTheme.typography.titleMedium,
                        color = if (battleState.isSuddenDeath) CrimsonRival else BrightGold
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (battleState.isSuddenDeath) {
                            Text("MUERTE SÚBITA ", style = MaterialTheme.typography.labelSmall, color = CrimsonRival)
                        }
                        Box(
                            modifier = Modifier
                                .background(
                                    if (battleState.elixirMultiplier > 1) ElixirMagenta else RoyalCobalt,
                                    RoundedCornerShape(6.dp)
                                )
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                        ) {
                            Text("x${battleState.elixirMultiplier}", style = MaterialTheme.typography.labelSmall, color = Color.White)
                        }
                    }
                }

                IconButton(
                    onClick = onTogglePause,
                    modifier = Modifier.testTag("battle_pause_button")
                ) {
                    Icon(
                        imageVector = if (battleState.isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                        contentDescription = "Pausar batalla",
                        tint = Color.White
                    )
                }
            }
        }

        // Center 3D-Styled Battle Arena
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            Arena3DCanvas(
                battleState = battleState,
                showGridOverlay = showGridOverlay,
                onTapArena = { gx, gy ->
                    val deployed = onDeployAt(gx, gy)
                    if (deployed && hapticsEnabled) {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                }
            )

            // Center Announcement Banner
            androidx.compose.animation.AnimatedVisibility(
                visible = battleState.bannerMessage != null,
                modifier = Modifier.align(Alignment.Center)
            ) {
                Surface(
                    color = Color(0xDD0F172A),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.border(2.dp, BrightGold, RoundedCornerShape(16.dp))
                ) {
                    Text(
                        text = battleState.bannerMessage.orEmpty(),
                        style = MaterialTheme.typography.headlineMedium,
                        color = BrightGold,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 10.dp)
                    )
                }
            }
        }

        // Bottom HUD: Elixir Bar + 4-Card Hand + Next Card
        Surface(
            color = Color(0xFF0F172A),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, ImperialGold.copy(alpha = 0.25f), RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Elixir Bar (0..10)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .background(ElixirMagenta, CircleShape)
                            .border(1.5.dp, Color.White, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${battleState.playerElixir.toInt()}",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(16.dp)
                            .background(Color(0xFF1E293B), RoundedCornerShape(8.dp))
                            .border(1.dp, ElixirMagenta.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                            .clip(RoundedCornerShape(8.dp))
                    ) {
                        val frac = (battleState.playerElixir / 10f).coerceIn(0f, 1f)
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(frac)
                                .background(Brush.horizontalGradient(listOf(ElixirDeep, ElixirMagenta)))
                        )
                        Row(modifier = Modifier.fillMaxSize()) {
                            repeat(10) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .border(0.5.dp, Color(0x55000000))
                                )
                            }
                        }
                    }
                }

                // 4-Card Hand + Next Card Preview
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    battleState.handCardIds.forEachIndexed { idx, cardId ->
                        val card = CardCatalog.get(cardId)
                        val level = battleState.cardLevels[cardId] ?: battleState.playerKingLevel
                        val affordable = battleState.playerElixir >= card.elixirCost
                        val selected = battleState.selectedHandIndex == idx
                        CardTile(
                            card = card,
                            level = level,
                            isSelected = selected,
                            onClick = { onSelectHandCard(idx) },
                            modifier = Modifier
                                .weight(1f)
                                .alpha(if (affordable) 1f else 0.5f)
                                .testTag("hand_card_$idx")
                        )
                    }

                    // Next Card Mini Slot
                    val nextCard = CardCatalog.get(battleState.nextCardId)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(54.dp)
                            .background(RoyalNavyCard, RoundedCornerShape(10.dp))
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
                            .padding(4.dp)
                    ) {
                        Text("SIG.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(2.dp))
                        CharacterEmblemCanvas(card = nextCard, modifier = Modifier.size(28.dp))
                        Text("${nextCard.elixirCost}", style = MaterialTheme.typography.labelSmall, color = ElixirMagenta)
                    }
                }
            }
        }
    }

    // Pause / Forfeit Dialog
    if (battleState.isPaused && battleState.result == null) {
        AlertDialog(
            onDismissRequest = onTogglePause,
            containerColor = RoyalNavyCard,
            title = { Text("Batalla en Pausa", color = BrightGold) },
            text = { Text("Puedes reanudar el combate o rendirte en esta arena.") },
            confirmButton = {
                Button(
                    onClick = onTogglePause,
                    colors = ButtonDefaults.buttonColors(containerColor = ImperialGold, contentColor = Color(0xFF1F1300))
                ) {
                    Text("Reanudar")
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = onForfeit,
                    modifier = Modifier.testTag("forfeit_battle_button")
                ) {
                    Icon(Icons.Default.Flag, contentDescription = null, tint = CrimsonRival)
                    Spacer(Modifier.width(6.dp))
                    Text("Rendirse", color = CrimsonRival)
                }
            }
        )
    }

    // Victory / Defeat Result Dialog
    val result = battleState.result
    if (result != null) {
        val won = result.winner == TeamSide.PLAYER
        val draw = result.winner == null
        AlertDialog(
            onDismissRequest = {},
            containerColor = RoyalNavyCard,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.EmojiEvents,
                        contentDescription = null,
                        tint = when {
                            won -> BrightGold
                            draw -> SkyAzure
                            else -> CrimsonRival
                        }
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = when {
                            won -> "¡VICTORIA REAL!"
                            draw -> "EMPATE ÉPICO"
                            else -> "DERROTA"
                        },
                        style = MaterialTheme.typography.headlineMedium,
                        color = if (won) BrightGold else if (draw) SkyAzure else CrimsonRival
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(104.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, BrightGold.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_battle_champions),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Text(
                        "Coronas: ${result.playerCrowns} - ${result.enemyCrowns}",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                    if (rewardSummary != null) {
                        val sign = if (rewardSummary.trophyDelta >= 0) "+" else ""
                        Text("• Trofeos: $sign${rewardSummary.trophyDelta}", color = BrightGold, fontWeight = FontWeight.Bold)
                        Text("• Oro ganado: +${rewardSummary.goldEarned}", color = BrightGold)
                        Text("• Experiencia: +${rewardSummary.xpEarned} XP", color = EmeraldVictory)
                        if (rewardSummary.chestWon != null) {
                            Text("• ¡Cofre obtenido: ${rewardSummary.chestWon.titleEs}!", color = SkyAzure, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = onExitBattle,
                    colors = ButtonDefaults.buttonColors(containerColor = ImperialGold, contentColor = Color(0xFF1F1300)),
                    modifier = Modifier.testTag("exit_battle_button")
                ) {
                    Text("Volver al Menú")
                }
            }
        )
    }
}
