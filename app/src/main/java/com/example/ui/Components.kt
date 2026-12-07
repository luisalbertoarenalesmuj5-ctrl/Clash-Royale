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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ChestOpenReward
import com.example.model.CardCatalog
import com.example.model.CardDefinition
import com.example.model.CardRarity
import com.example.model.OnlineMatch
import com.example.model.PlayerProfile
import com.example.ui.theme.BrightGold
import com.example.ui.theme.CommonSlate
import com.example.ui.theme.ElixirMagenta
import com.example.ui.theme.EpicPurple
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.RareOrange
import com.example.ui.theme.RoyalCobalt
import com.example.ui.theme.RoyalNavyCard
import com.example.ui.theme.RoyalNavyElevated
import com.example.ui.theme.SkyAzure

fun rarityColor(rarity: CardRarity): Color = when (rarity) {
    CardRarity.COMMON -> CommonSlate
    CardRarity.RARE -> RareOrange
    CardRarity.EPIC -> EpicPurple
}

@Composable
fun TopPlayerStatusBar(profile: PlayerProfile, modifier: Modifier = Modifier) {
    Surface(
        color = RoyalNavyCard.copy(alpha = 0.95f),
        tonalElevation = 4.dp,
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, ImperialGold.copy(alpha = 0.25f), RoundedCornerShape(bottomStart = 18.dp, bottomEnd = 18.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .background(RoyalCobalt, CircleShape)
                        .border(2.dp, BrightGold, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${profile.kingLevel}",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White
                    )
                }
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = profile.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.EmojiEvents, contentDescription = "Trofeos", tint = BrightGold, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("${profile.trophies}", style = MaterialTheme.typography.labelSmall, color = BrightGold)
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                CurrencyPill(Icons.Default.MonetizationOn, "${profile.gold}", BrightGold, "Oro")
                CurrencyPill(Icons.Default.Diamond, "${profile.gems}", SkyAzure, "Gemas")
            }
        }
    }
}

@Composable
fun CurrencyPill(icon: androidx.compose.ui.graphics.vector.ImageVector, amount: String, tint: Color, desc: String) {
    Row(
        modifier = Modifier
            .background(RoyalNavyElevated, RoundedCornerShape(12.dp))
            .border(1.dp, tint.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = desc, tint = tint, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Text(amount, style = MaterialTheme.typography.labelSmall, color = Color.White)
    }
}

@Composable
fun CardTile(
    card: CardDefinition,
    level: Int,
    ownedCount: Int? = null,
    isSelected: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderCol = if (isSelected) BrightGold else rarityColor(card.rarity)
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = RoyalNavyCard),
        modifier = modifier
            .border(if (isSelected) 2.5.dp else 1.5.dp, borderCol, RoundedCornerShape(14.dp))
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(62.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(card.colorHex).copy(alpha = 0.35f), Color(0xFF0F172A))
                        ),
                        RoundedCornerShape(10.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                CharacterEmblemCanvas(card = card, modifier = Modifier.size(44.dp))
                // Elixir cost drop badge
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(4.dp)
                        .size(22.dp)
                        .background(ElixirMagenta, CircleShape)
                        .border(1.dp, Color.White, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "${card.elixirCost}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White
                    )
                }
                // Level pill
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(4.dp)
                        .background(Color(0xCC0F172A), RoundedCornerShape(6.dp))
                        .padding(horizontal = 5.dp, vertical = 1.dp)
                ) {
                    Text(
                        "Nv.$level",
                        style = MaterialTheme.typography.labelSmall,
                        color = BrightGold
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = card.nameEs,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (ownedCount != null) {
                val needed = card.upgradeCardRequirement(level)
                val ready = ownedCount >= needed && level < 16
                Text(
                    text = if (level >= 16) "MÁX" else "$ownedCount/$needed",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (ready) Color(0xFF34D399) else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun CharacterEmblemCanvas(card: CardDefinition, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val c = Offset(size.width / 2f, size.height / 2f)
        val r = size.minDimension * 0.38f
        drawCircle(Color(card.colorHex).copy(alpha = 0.28f), r * 1.25f, c)
        drawCircle(Color(card.colorHex), r, c)
        drawCircle(Color.White.copy(alpha = 0.35f), r * 0.45f, Offset(c.x - r * 0.25f, c.y - r * 0.25f))
    }
}

@Composable
fun ChestRewardDialog(reward: ChestOpenReward, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = RoyalNavyCard,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Star, contentDescription = null, tint = BrightGold)
                Spacer(Modifier.width(8.dp))
                Text("¡${reward.rarity.titleEs} Abierto!", style = MaterialTheme.typography.titleLarge, color = BrightGold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("• +${reward.gold} Monedas de Oro", color = BrightGold, fontWeight = FontWeight.Bold)
                if (reward.gems > 0) {
                    Text("• +${reward.gems} Gemas", color = SkyAzure, fontWeight = FontWeight.Bold)
                }
                reward.cards.forEach { (cardId, qty) ->
                    Text("• +${qty}x ${CardCatalog.get(cardId).nameEs}", color = Color.White)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = ImperialGold, contentColor = Color(0xFF1E1300))
            ) {
                Text("¡Genial!")
            }
        }
    )
}

@Composable
fun MatchmakingSearchingDialog(
    match: OnlineMatch,
    onPlaySmartAiNow: () -> Unit,
    onCancel: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onCancel,
        containerColor = RoyalNavyCard,
        title = {
            Text(
                text = if (match.matchType == "friendly") "Esperando a tu Rival" else "Buscando Rival en Línea",
                style = MaterialTheme.typography.titleLarge,
                color = BrightGold
            )
        },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                CircularProgressIndicator(color = ImperialGold)
                Text(
                    text = if (match.matchType == "friendly") {
                        "Sala amistosa abierta. Comparte el reto en el clan o entra contra el Comandante IA."
                    } else {
                        "Buscando jugador conectado en tiempo real..."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onPlaySmartAiNow,
                colors = ButtonDefaults.buttonColors(containerColor = ImperialGold, contentColor = Color(0xFF1E1300)),
                modifier = Modifier.testTag("fallback_ai_battle_button")
            ) {
                Icon(Icons.Default.Bolt, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Luchar vs IA Ahora")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onCancel) {
                Text("Cancelar")
            }
        }
    )
}
