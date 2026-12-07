package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.SportsKabaddi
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.ArenaCatalog
import com.example.model.ChestRarity
import com.example.model.ChestSlot
import com.example.model.PlayerProfile
import com.example.ui.theme.BrightGold
import com.example.ui.theme.EmeraldVictory
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.RoyalCobalt
import com.example.ui.theme.RoyalNavyCard
import com.example.ui.theme.RoyalNavyElevated
import com.example.ui.theme.SkyAzure
import kotlinx.coroutines.delay

@Composable
fun HomeBattleTab(
    profile: PlayerProfile,
    onBattleOnline: () -> Unit,
    onBattleSmartAi: () -> Unit,
    onClaimDailyReward: () -> Unit,
    onStartChestUnlock: (String) -> Unit,
    onOpenChest: (String, Boolean) -> Unit
) {
    val currentArena = ArenaCatalog.arenaForTrophies(profile.trophies.toInt())
    var showArenasRoad by remember { mutableStateOf(false) }
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
            nowMs = System.currentTimeMillis()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Arena Showcase Card
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = RoyalNavyCard),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.5.dp, ImperialGold.copy(alpha = 0.45f), RoundedCornerShape(22.dp))
                .clip(RoundedCornerShape(22.dp))
                .clickable { showArenasRoad = true }
                .testTag("arena_showcase_card")
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "ARENA ${currentArena.index + 1}",
                            style = MaterialTheme.typography.labelSmall,
                            color = BrightGold
                        )
                        Text(
                            text = currentArena.nameEs,
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White
                        )
                        Text(
                            text = "${currentArena.themeNameEs} · Toca para ver Camino de Trofeos",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(Icons.Default.EmojiEvents, contentDescription = "Camino de Trofeos", tint = BrightGold, modifier = Modifier.size(34.dp))
                }

                // Miniature 3D Isometric Arena Preview
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(126.dp)
                        .clip(RoundedCornerShape(16.dp))
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawRect(
                            Brush.verticalGradient(
                                listOf(Color(currentArena.borderStoneHex), Color(currentArena.fieldPrimaryHex), Color(currentArena.fieldAlternateHex))
                            )
                        )
                        // River & bridges preview
                        drawRect(
                            Color(currentArena.riverColorHex),
                            Offset(0f, size.height * 0.44f),
                            Size(size.width, size.height * 0.12f)
                        )
                        drawRoundRect(
                            Color(0xFFB45309),
                            Offset(size.width * 0.22f, size.height * 0.41f),
                            Size(size.width * 0.14f, size.height * 0.18f),
                            CornerRadius(6f, 6f)
                        )
                        drawRoundRect(
                            Color(0xFFB45309),
                            Offset(size.width * 0.64f, size.height * 0.41f),
                            Size(size.width * 0.14f, size.height * 0.18f),
                            CornerRadius(6f, 6f)
                        )
                        // Enemy & Player Towers Preview
                        drawCircle(Color(0xFFDC2626), 16f, Offset(size.width * 0.5f, size.height * 0.18f))
                        drawCircle(Color(0xFFEF4444), 11f, Offset(size.width * 0.29f, size.height * 0.27f))
                        drawCircle(Color(0xFFEF4444), 11f, Offset(size.width * 0.71f, size.height * 0.27f))
                        drawCircle(Color(0xFF2563EB), 16f, Offset(size.width * 0.5f, size.height * 0.82f))
                        drawCircle(Color(0xFF38BDF8), 11f, Offset(size.width * 0.29f, size.height * 0.73f))
                        drawCircle(Color(0xFF38BDF8), 11f, Offset(size.width * 0.71f, size.height * 0.73f))
                    }
                }
            }
        }

        // Primary Battle CTA Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = onBattleOnline,
                colors = ButtonDefaults.buttonColors(containerColor = ImperialGold, contentColor = Color(0xFF1F1300)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .weight(1.25f)
                    .height(60.dp)
                    .testTag("battle_online_button")
            ) {
                Icon(Icons.Default.Public, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Column {
                    Text("BATALLAR", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("En línea 1c1", style = MaterialTheme.typography.labelSmall)
                }
            }

            Button(
                onClick = onBattleSmartAi,
                colors = ButtonDefaults.buttonColors(containerColor = RoyalCobalt, contentColor = Color.White),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(60.dp)
                    .testTag("battle_ai_button")
            ) {
                Icon(Icons.Default.SmartToy, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Column {
                    Text("VS IA", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Rápida", style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        // Daily Reward Banner
        val canClaimDaily = (nowMs - profile.lastDailyClaimEpochMs) >= 20 * 60 * 60 * 1000L
        Card(
            colors = CardDefaults.cardColors(containerColor = RoyalNavyElevated),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, if (canClaimDaily) EmeraldVictory else MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.CardGiftcard, contentDescription = null, tint = BrightGold, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("Recompensa Diaria · Racha ${profile.dailyStreak}", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = if (canClaimDaily) "¡Disponible! Oro y Gemas gratis" else "Vuelve mañana para seguir tu racha",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Button(
                    onClick = onClaimDailyReward,
                    enabled = canClaimDaily,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldVictory, contentColor = Color(0xFF042F1E)),
                    modifier = Modifier.testTag("claim_daily_reward_button")
                ) {
                    Text(if (canClaimDaily) "Reclamar" else "Listo")
                }
            }
        }

        // 4 Chest Slots
        Text("Cofres de Batalla (${profile.parsedChests().size}/4)", style = MaterialTheme.typography.titleLarge)
        val chests = profile.parsedChests()
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            for (slotIdx in 0 until 4) {
                val chest = chests.getOrNull(slotIdx)
                ChestSlotTile(
                    chest = chest,
                    nowMs = nowMs,
                    onStartUnlock = { chest?.let { onStartChestUnlock(it.id) } },
                    onOpen = { useGems -> chest?.let { onOpenChest(it.id, useGems) } },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    if (showArenasRoad) {
        AlertDialog(
            onDismissRequest = { showArenasRoad = false },
            containerColor = RoyalNavyCard,
            title = { Text("Arenas Desbloqueables", color = BrightGold) },
            text = {
                LazyColumn(
                    modifier = Modifier.height(340.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(ArenaCatalog.arenas) { arena ->
                        val unlocked = profile.trophies >= arena.minTrophies
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    if (arena.index == currentArena.index) RoyalCobalt.copy(alpha = 0.35f) else RoyalNavyElevated,
                                    RoundedCornerShape(12.dp)
                                )
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("${arena.index + 1}. ${arena.nameEs}", fontWeight = FontWeight.Bold, color = Color.White)
                                Text("${arena.minTrophies} Trofeos · ${arena.themeNameEs}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Icon(
                                imageVector = if (unlocked) Icons.Default.LockOpen else Icons.Default.Lock,
                                contentDescription = null,
                                tint = if (unlocked) EmeraldVictory else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            },
            confirmButton = {
                OutlinedButton(onClick = { showArenasRoad = false }) { Text("Cerrar") }
            }
        )
    }
}

@Composable
private fun ChestSlotTile(
    chest: ChestSlot?,
    nowMs: Long,
    onStartUnlock: () -> Unit,
    onOpen: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    if (chest == null) {
        Box(
            modifier = modifier
                .height(106.dp)
                .background(RoyalNavyCard.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text("Vacío", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }

    val rarity = enumValues<ChestRarity>().firstOrNull { it.name == chest.rarity } ?: ChestRarity.SILVER
    val isReady = chest.status == "READY" || (chest.status == "UNLOCKING" && nowMs >= chest.unlockAtEpochMs)
    val isUnlocking = chest.status == "UNLOCKING" && nowMs < chest.unlockAtEpochMs
    val remainingSec = ((chest.unlockAtEpochMs - nowMs) / 1000L).coerceAtLeast(0L)

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = RoyalNavyCard),
        modifier = modifier
            .height(106.dp)
            .border(1.5.dp, Color(rarity.colorHex), RoundedCornerShape(14.dp))
            .clip(RoundedCornerShape(14.dp))
            .clickable {
                when {
                    isReady -> onOpen(false)
                    isUnlocking -> onOpen(true)
                    else -> onStartUnlock()
                }
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Icon(
                imageVector = if (isReady) Icons.Default.LockOpen else Icons.Default.SportsKabaddi,
                contentDescription = rarity.titleEs,
                tint = Color(rarity.colorHex),
                modifier = Modifier.size(26.dp)
            )
            Text(
                text = rarity.titleEs.removePrefix("Cofre "),
                style = MaterialTheme.typography.labelLarge,
                color = Color.White
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        when {
                            isReady -> EmeraldVictory
                            isUnlocking -> SkyAzure
                            else -> ImperialGold
                        },
                        RoundedCornerShape(8.dp)
                    )
                    .padding(vertical = 3.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = when {
                        isReady -> "¡ABRIR!"
                        isUnlocking -> "${remainingSec}s"
                        else -> "Desbloq."
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF0F172A)
                )
            }
        }
    }
}
