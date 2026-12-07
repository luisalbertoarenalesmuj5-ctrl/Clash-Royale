package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.CardCatalog
import com.example.model.CardDefinition
import com.example.model.PlayerProfile
import com.example.ui.theme.BrightGold
import com.example.ui.theme.ElixirMagenta
import com.example.ui.theme.EmeraldVictory
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.RoyalCobalt
import com.example.ui.theme.RoyalNavyCard
import com.example.ui.theme.RoyalNavyElevated
import com.example.ui.theme.SkyAzure

@Composable
fun CardsDeckTab(
    profile: PlayerProfile,
    onUpgradeCard: (String) -> Unit,
    onSwapCard: (newCardId: String, replaceCardId: String) -> Unit
) {
    var inspectedCard by remember { mutableStateOf<CardDefinition?>(null) }
    var cardPendingSwapIn by remember { mutableStateOf<CardDefinition?>(null) }

    val avgElixir = if (profile.deck.isNotEmpty()) {
        profile.deck.map { CardCatalog.get(it).elixirCost }.average()
    } else 0.0

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Active 8-Card Deck Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Mazo de Batalla (8)", style = MaterialTheme.typography.titleLarge)
            Text(
                text = String.format("Coste Medio: %.1f Elixir", avgElixir),
                style = MaterialTheme.typography.labelLarge,
                color = ElixirMagenta
            )
        }

        if (cardPendingSwapIn != null) {
            Card(
                colors = CardDefaults.cardColors(containerColor = RoyalCobalt.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, SkyAzure, RoundedCornerShape(12.dp))
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "Toca una carta del mazo para reemplazarla por ${cardPendingSwapIn!!.nameEs}",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(onClick = { cardPendingSwapIn = null }) { Text("Cancelar") }
                }
            }
        }

        // 2x4 Deck Grid
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (rowIdx in 0..1) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (colIdx in 0..3) {
                        val cardId = profile.deck.getOrNull(rowIdx * 4 + colIdx) ?: CardCatalog.defaultDeck[rowIdx * 4 + colIdx]
                        val card = CardCatalog.get(cardId)
                        CardTile(
                            card = card,
                            level = profile.cardLevel(cardId),
                            ownedCount = profile.cardCount(cardId),
                            isSelected = cardPendingSwapIn != null,
                            onClick = {
                                val swapIn = cardPendingSwapIn
                                if (swapIn != null) {
                                    onSwapCard(swapIn.id, card.id)
                                    cardPendingSwapIn = null
                                } else {
                                    inspectedCard = card
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("deck_card_$cardId")
                        )
                    }
                }
            }
        }

        Text("Colección Completa (${CardCatalog.allCards.size})", style = MaterialTheme.typography.titleLarge)

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 104.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(CardCatalog.allCards, key = { it.id }) { card ->
                CardTile(
                    card = card,
                    level = profile.cardLevel(card.id),
                    ownedCount = profile.cardCount(card.id),
                    isSelected = card.id in profile.deck,
                    onClick = { inspectedCard = card },
                    modifier = Modifier.testTag("collection_card_${card.id}")
                )
            }
        }
    }

    val card = inspectedCard
    if (card != null) {
        val level = profile.cardLevel(card.id)
        val owned = profile.cardCount(card.id)
        val reqCards = card.upgradeCardRequirement(level)
        val goldCost = card.upgradeGoldCost(level)
        val canUpgrade = level < 16 && owned >= reqCards && profile.gold >= goldCost
        val inDeck = card.id in profile.deck

        AlertDialog(
            onDismissRequest = { inspectedCard = null },
            containerColor = RoyalNavyCard,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    androidx.compose.foundation.layout.Box(
                        modifier = Modifier
                            .background(
                                androidx.compose.ui.graphics.Brush.radialGradient(
                                    listOf(Color(card.colorHex).copy(alpha = 0.45f), RoyalNavyElevated)
                                ),
                                RoundedCornerShape(14.dp)
                            )
                            .border(1.5.dp, rarityColor(card.rarity), RoundedCornerShape(14.dp))
                            .padding(8.dp)
                    ) {
                        CharacterEmblemCanvas(card = card, modifier = Modifier.width(52.dp).height(52.dp))
                    }
                    Column {
                        Text("${card.nameEs} · Nv.$level", style = MaterialTheme.typography.headlineMedium, color = BrightGold)
                        Text(
                            "${card.rarity.labelEs} · ${card.elixirCost} Elixir · ${card.movementLayer.labelEs} · ${card.targetPreference.labelEs}",
                            style = MaterialTheme.typography.bodySmall,
                            color = rarityColor(card.rarity)
                        )
                    }
                }
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Card(colors = CardDefaults.cardColors(containerColor = RoyalNavyElevated)) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            StatRow("Puntos de Vida (HP)", "${card.hpAtLevel(level)} (Nv.11: ${card.baseHpLevel11})")
                            StatRow("Daño por Golpe", "${card.damageAtLevel(level)} (Nv.11: ${card.baseDamageLevel11})")
                            card.chargeDamageAtLevel(level)?.let { ch ->
                                StatRow("Daño de Carga x2", "$ch (Nv.11: ${card.chargeDamageLevel11})")
                            }
                            StatRow("DPS / Cadencia", "${card.dpsAtLevel(level)} DPS · ${card.hitSpeedSec}s (1.º: ${card.firstHitSec}s)")
                            StatRow("Alcance / Velocidad", "${card.rangeTiles} casillas · ${card.speedLabelEs}")
                            StatRow("Unidades", "x${card.unitCount}")
                        }
                    }

                    Text("Habilidad: ${card.specialAbility.labelEs}", fontWeight = FontWeight.Bold, color = SkyAzure)
                    Text(card.specialAbility.detailEs, style = MaterialTheme.typography.bodySmall, color = Color.White)
                    Text("Rol: ${card.tacticalRoleEs}", style = MaterialTheme.typography.bodySmall, color = BrightGold)
                    Text("Sinergias: ${card.synergiesEs}", style = MaterialTheme.typography.bodySmall, color = EmeraldVictory)
                    Text("Contadores: ${card.countersEs}", style = MaterialTheme.typography.bodySmall, color = Color(0xFFFCA5A5))

                    if (level < 16) {
                        Text(
                            "Mejora a Nv.${level + 1}: $owned/$reqCards cartas · $goldCost Oro",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (canUpgrade) EmeraldVictory else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!inDeck) {
                        OutlinedButton(
                            onClick = {
                                cardPendingSwapIn = card
                                inspectedCard = null
                            }
                        ) {
                            Icon(Icons.Default.SwapHoriz, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("Usar")
                        }
                    }
                    Button(
                        onClick = { onUpgradeCard(card.id) },
                        enabled = canUpgrade,
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldVictory, contentColor = Color(0xFF042F1E)),
                        modifier = Modifier.testTag("upgrade_card_button")
                    ) {
                        Icon(Icons.Default.ArrowUpward, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text(if (level >= 16) "MÁX" else "Mejorar")
                    }
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { inspectedCard = null }) { Text("Cerrar") }
            }
        )
    }
}

@Composable
private fun StatRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.labelSmall, color = Color.White)
    }
}
