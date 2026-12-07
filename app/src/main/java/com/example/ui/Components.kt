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
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ChestOpenReward
import com.example.model.CardCatalog
import com.example.model.CardDefinition
import com.example.model.CardRarity
import com.example.model.ChestRarity
import com.example.model.OnlineMatch
import com.example.model.PlayerProfile
import com.example.ui.theme.BrightGold
import com.example.ui.theme.CommonSlate
import com.example.ui.theme.ElixirDeep
import com.example.ui.theme.ElixirMagenta
import com.example.ui.theme.EmeraldVictory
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
        color = RoyalNavyCard.copy(alpha = 0.96f),
        tonalElevation = 6.dp,
        modifier = modifier
            .fillMaxWidth()
            .border(
                1.dp,
                Brush.horizontalGradient(
                    listOf(ImperialGold.copy(alpha = 0.25f), BrightGold.copy(alpha = 0.6f), ImperialGold.copy(alpha = 0.25f))
                ),
                RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp)
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                // Royal Crown King Level Emblem
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .background(
                            Brush.verticalGradient(listOf(SkyAzure, RoyalCobalt)),
                            RoundedCornerShape(11.dp)
                        )
                        .border(2.dp, BrightGold, RoundedCornerShape(11.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${profile.kingLevel}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = profile.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.EmojiEvents,
                            contentDescription = "Trofeos",
                            tint = BrightGold,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            "${profile.trophies}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = BrightGold
                        )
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
            .background(
                Brush.horizontalGradient(listOf(RoyalNavyElevated, RoyalNavyCard)),
                RoundedCornerShape(12.dp)
            )
            .border(1.dp, tint.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = desc, tint = tint, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Text(amount, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = Color.White)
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
    val rarCol = rarityColor(card.rarity)
    val borderCol = if (isSelected) BrightGold else rarCol
    Card(
        shape = RoundedCornerShape(15.dp),
        colors = CardDefaults.cardColors(containerColor = RoyalNavyCard),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected) 8.dp else 3.dp),
        modifier = modifier
            .border(if (isSelected) 2.5.dp else 1.5.dp, borderCol, RoundedCornerShape(15.dp))
            .clip(RoundedCornerShape(15.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(66.dp)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                Color(card.colorHex).copy(alpha = 0.48f),
                                rarCol.copy(alpha = 0.16f),
                                Color(0xFF0A1020)
                            )
                        ),
                        RoundedCornerShape(11.dp)
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(11.dp)),
                contentAlignment = Alignment.Center
            ) {
                CharacterEmblemCanvas(card = card, modifier = Modifier.size(50.dp))
                // Elixir cost crystal badge
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(4.dp)
                        .size(23.dp)
                        .background(
                            Brush.verticalGradient(listOf(ElixirMagenta, ElixirDeep)),
                            CircleShape
                        )
                        .border(1.2.dp, Color.White.copy(alpha = 0.9f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "${card.elixirCost}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                }
                // Level pill
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(4.dp)
                        .background(Color(0xDD090E1C), RoundedCornerShape(6.dp))
                        .border(0.8.dp, BrightGold.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 5.dp, vertical = 1.dp)
                ) {
                    Text(
                        "Nv.$level",
                        style = MaterialTheme.typography.labelSmall,
                        color = BrightGold,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = card.nameEs,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (ownedCount != null) {
                val needed = card.upgradeCardRequirement(level).coerceAtLeast(1)
                val ready = ownedCount >= needed && level < 16
                val ratio = if (level >= 16) 1f else (ownedCount.toFloat() / needed.toFloat()).coerceIn(0f, 1f)
                Spacer(Modifier.height(2.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(12.dp)
                        .background(Color(0xFF0F172A), RoundedCornerShape(6.dp))
                        .clip(RoundedCornerShape(6.dp))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(ratio)
                            .background(
                                if (ready) EmeraldVictory else SkyAzure.copy(alpha = 0.75f)
                            )
                    )
                    Text(
                        text = if (level >= 16) "MÁX" else "$ownedCount/$needed",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
            }
        }
    }
}

@Composable
fun CharacterEmblemCanvas(card: CardDefinition, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val c = Offset(w / 2f, h / 2f)
        val r = size.minDimension * 0.40f
        val primary = Color(card.colorHex)

        // Atmospheric glow halo
        drawCircle(
            brush = Brush.radialGradient(
                listOf(primary.copy(alpha = 0.45f), Color.Transparent),
                center = c,
                radius = r * 1.35f
            ),
            radius = r * 1.35f,
            center = c
        )

        when (card.id) {
            "knight" -> {
                // Gleaming broadsword diagonally behind helm
                rotate(-38f, pivot = c) {
                    drawRoundRect(Color(0xFFE2E8F0), Offset(c.x - w * 0.06f, h * 0.08f), Size(w * 0.12f, h * 0.68f), CornerRadius(6f, 6f))
                    drawRoundRect(Color(0xFFF59E0B), Offset(c.x - w * 0.18f, h * 0.62f), Size(w * 0.36f, h * 0.08f), CornerRadius(4f, 4f))
                }
                // Royal Steel Helm + Golden Cross Visor
                drawRoundRect(Color(0xFF64748B), Offset(w * 0.25f, h * 0.24f), Size(w * 0.50f, h * 0.54f), CornerRadius(w * 0.16f, w * 0.16f))
                drawRoundRect(Color(0xFF94A3B8), Offset(w * 0.28f, h * 0.26f), Size(w * 0.22f, h * 0.46f), CornerRadius(w * 0.12f, w * 0.12f))
                // Plume
                drawOval(Color(0xFF2563EB), Offset(w * 0.36f, h * 0.10f), Size(w * 0.28f, h * 0.18f))
                // Visor T
                drawRect(Color(0xFF0F172A), Offset(w * 0.30f, h * 0.44f), Size(w * 0.40f, h * 0.07f))
                drawRect(Color(0xFFFBBF24), Offset(w * 0.46f, h * 0.26f), Size(w * 0.08f, h * 0.48f))
            }
            "giant" -> {
                // Massive armored pauldrons + ginger beard + fist
                drawOval(Color(0xFF92400E), Offset(w * 0.12f, h * 0.34f), Size(w * 0.76f, h * 0.50f))
                drawCircle(Color(0xFFFDBA74), r * 0.68f, Offset(c.x, h * 0.36f))
                // Ginger beard
                val beard = Path().apply {
                    moveTo(w * 0.28f, h * 0.40f)
                    lineTo(w * 0.72f, h * 0.40f)
                    lineTo(w * 0.62f, h * 0.74f)
                    lineTo(w * 0.38f, h * 0.74f)
                    close()
                }
                drawPath(beard, Color(0xFFEA580C))
                // Knuckle fist
                drawRoundRect(Color(0xFFFDBA74), Offset(w * 0.32f, h * 0.62f), Size(w * 0.36f, h * 0.24f), CornerRadius(8f, 8f))
                drawRoundRect(Color(0xFFF59E0B), Offset(w * 0.16f, h * 0.42f), Size(w * 0.14f, h * 0.20f), CornerRadius(6f, 6f))
                drawRoundRect(Color(0xFFF59E0B), Offset(w * 0.70f, h * 0.42f), Size(w * 0.14f, h * 0.20f), CornerRadius(6f, 6f))
            }
            "wizard" -> {
                // Arcane Blue Hooded Cloak + Fiery Orb
                val hood = Path().apply {
                    moveTo(w * 0.50f, h * 0.10f)
                    lineTo(w * 0.84f, h * 0.78f)
                    lineTo(w * 0.16f, h * 0.78f)
                    close()
                }
                drawPath(hood, Color(0xFF1D4ED8))
                drawCircle(Color(0xFF0F172A), r * 0.48f, Offset(c.x, h * 0.44f))
                drawCircle(Color(0xFF38BDF8), r * 0.12f, Offset(w * 0.43f, h * 0.43f))
                drawCircle(Color(0xFF38BDF8), r * 0.12f, Offset(w * 0.57f, h * 0.43f))
                // Blazing Fireball Orb
                drawCircle(Color(0x88F97316), r * 0.56f, Offset(w * 0.66f, h * 0.68f))
                drawCircle(Color(0xFFFACC15), r * 0.32f, Offset(w * 0.66f, h * 0.68f))
            }
            "archers" -> {
                // Recurve Bow & Fletched Arrow + Pink Hood
                drawArc(
                    color = Color(0xFF92400E),
                    startAngle = -65f,
                    sweepAngle = 130f,
                    useCenter = false,
                    topLeft = Offset(w * 0.18f, h * 0.14f),
                    size = Size(w * 0.62f, h * 0.72f),
                    style = Stroke(width = w * 0.08f, cap = StrokeCap.Round)
                )
                drawLine(Color(0xFFFDE68A), Offset(w * 0.46f, h * 0.18f), Offset(w * 0.46f, h * 0.82f), strokeWidth = 2.5f)
                // Arrow
                drawLine(Color(0xFFE2E8F0), Offset(w * 0.20f, c.y), Offset(w * 0.86f, c.y), strokeWidth = w * 0.06f)
                val tip = Path().apply {
                    moveTo(w * 0.92f, c.y)
                    lineTo(w * 0.74f, c.y - h * 0.11f)
                    lineTo(w * 0.74f, c.y + h * 0.11f)
                    close()
                }
                drawPath(tip, Color(0xFFEC4899))
            }
            "baby_dragon" -> {
                // Winged Emerald Dragon Emblem + Fire Breath
                val wings = Path().apply {
                    moveTo(c.x, h * 0.46f)
                    lineTo(w * 0.08f, h * 0.22f)
                    lineTo(w * 0.20f, h * 0.56f)
                    lineTo(c.x, h * 0.54f)
                    lineTo(w * 0.80f, h * 0.56f)
                    lineTo(w * 0.92f, h * 0.22f)
                    close()
                }
                drawPath(wings, Color(0xFF047857))
                drawCircle(Color(0xFF10B981), r * 0.65f, Offset(c.x, h * 0.54f))
                drawCircle(Color(0xFF6EE7B7), r * 0.34f, Offset(c.x, h * 0.62f))
                // Horns & Ember Eyes
                drawCircle(Color(0xFFFACC15), r * 0.14f, Offset(w * 0.40f, h * 0.48f))
                drawCircle(Color(0xFFFACC15), r * 0.14f, Offset(w * 0.60f, h * 0.48f))
                drawCircle(Color(0x8834D399), r * 0.28f, Offset(c.x, h * 0.78f))
            }
            "skeletons" -> {
                // Crossed Bone Blades + Ivory Skull
                rotate(35f, pivot = c) {
                    drawRoundRect(Color(0xFFCBD5E1), Offset(c.x - w * 0.05f, h * 0.14f), Size(w * 0.10f, h * 0.72f), CornerRadius(5f, 5f))
                }
                rotate(-35f, pivot = c) {
                    drawRoundRect(Color(0xFFCBD5E1), Offset(c.x - w * 0.05f, h * 0.14f), Size(w * 0.10f, h * 0.72f), CornerRadius(5f, 5f))
                }
                drawCircle(Color(0xFFF8FAFC), r * 0.64f, Offset(c.x, h * 0.44f))
                drawRoundRect(Color(0xFFF8FAFC), Offset(w * 0.36f, h * 0.56f), Size(w * 0.28f, h * 0.20f), CornerRadius(5f, 5f))
                drawCircle(Color(0xFF0F172A), r * 0.17f, Offset(w * 0.41f, h * 0.45f))
                drawCircle(Color(0xFF0F172A), r * 0.17f, Offset(w * 0.59f, h * 0.45f))
            }
            "prince" -> {
                // Golden Jousting Lance + Royal Helmet
                rotate(-32f, pivot = c) {
                    val lance = Path().apply {
                        moveTo(c.x, h * 0.06f)
                        lineTo(c.x + w * 0.10f, h * 0.78f)
                        lineTo(c.x - w * 0.10f, h * 0.78f)
                        close()
                    }
                    drawPath(lance, Color(0xFFFDE047))
                    drawRect(Color(0xFF78350F), Offset(c.x - w * 0.04f, h * 0.78f), Size(w * 0.08f, h * 0.14f))
                }
                drawCircle(Color(0xFFF59E0B), r * 0.64f, Offset(c.x, h * 0.54f))
                drawCircle(Color(0xFFFEF08A), r * 0.35f, Offset(c.x - r * 0.18f, h * 0.48f))
                drawOval(Color(0xFFDC2626), Offset(w * 0.36f, h * 0.18f), Size(w * 0.28f, h * 0.20f))
            }
            "pekka" -> {
                // Iconic Horned Dark-Steel Armor + Glowing Violet Eyes
                val leftHorn = Path().apply {
                    moveTo(w * 0.28f, h * 0.38f)
                    lineTo(w * 0.10f, h * 0.12f)
                    lineTo(w * 0.38f, h * 0.28f)
                    close()
                }
                val rightHorn = Path().apply {
                    moveTo(w * 0.72f, h * 0.38f)
                    lineTo(w * 0.90f, h * 0.12f)
                    lineTo(w * 0.62f, h * 0.28f)
                    close()
                }
                drawPath(leftHorn, Color(0xFFE879F9))
                drawPath(rightHorn, Color(0xFFE879F9))
                drawRoundRect(Color(0xFF312E81), Offset(w * 0.22f, h * 0.26f), Size(w * 0.56f, h * 0.56f), CornerRadius(14f, 14f))
                drawRoundRect(Color(0xFF1E1B4B), Offset(w * 0.26f, h * 0.30f), Size(w * 0.48f, h * 0.48f), CornerRadius(12f, 12f))
                // Glowing Magenta Eyes
                drawRoundRect(Color(0xFFF0ABFC), Offset(w * 0.31f, h * 0.47f), Size(w * 0.14f, h * 0.09f), CornerRadius(4f, 4f))
                drawRoundRect(Color(0xFFF0ABFC), Offset(w * 0.55f, h * 0.47f), Size(w * 0.14f, h * 0.09f), CornerRadius(4f, 4f))
            }
            "hog_rider" -> {
                // Heavy Iron War Hammer + Mohawk
                rotate(-28f, pivot = c) {
                    drawRect(Color(0xFF78350F), Offset(c.x - w * 0.05f, h * 0.30f), Size(w * 0.10f, h * 0.58f))
                    drawRoundRect(Color(0xFF475569), Offset(c.x - w * 0.28f, h * 0.18f), Size(w * 0.56f, h * 0.24f), CornerRadius(7f, 7f))
                    drawRoundRect(Color(0xFFFBBF24), Offset(c.x - w * 0.28f, h * 0.18f), Size(w * 0.56f, h * 0.24f), CornerRadius(7f, 7f), style = Stroke(width = 3f))
                }
                drawOval(Color(0xFFDC2626), Offset(w * 0.36f, h * 0.56f), Size(w * 0.28f, h * 0.24f))
            }
            else -> {
                // Valkyrie Double-Headed Battle Axe
                drawRect(Color(0xFF78350F), Offset(c.x - w * 0.05f, h * 0.14f), Size(w * 0.10f, h * 0.74f))
                val leftBlade = Path().apply {
                    moveTo(c.x - w * 0.04f, h * 0.28f)
                    lineTo(w * 0.12f, h * 0.18f)
                    lineTo(w * 0.12f, h * 0.58f)
                    lineTo(c.x - w * 0.04f, h * 0.48f)
                    close()
                }
                val rightBlade = Path().apply {
                    moveTo(c.x + w * 0.04f, h * 0.28f)
                    lineTo(w * 0.88f, h * 0.18f)
                    lineTo(w * 0.88f, h * 0.58f)
                    lineTo(c.x + w * 0.04f, h * 0.48f)
                    close()
                }
                drawPath(leftBlade, Color(0xFFE2E8F0))
                drawPath(rightBlade, Color(0xFFE2E8F0))
                drawCircle(Color(0xFFEA580C), r * 0.28f, Offset(c.x, h * 0.38f))
            }
        }
    }
}

@Composable
fun TreasureChestCanvas(rarity: ChestRarity, isReady: Boolean, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val rim = Color(rarity.colorHex)
        val woodDark = Color(0xFF5C2D11)
        val woodLight = Color(0xFF8B4513)

        if (isReady) {
            drawCircle(
                brush = Brush.radialGradient(listOf(EmeraldVictory.copy(alpha = 0.55f), Color.Transparent)),
                radius = size.minDimension * 0.55f
            )
        }

        // Chest Body
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(woodLight, woodDark)),
            topLeft = Offset(w * 0.12f, h * 0.42f),
            size = Size(w * 0.76f, h * 0.46f),
            cornerRadius = CornerRadius(10f, 10f)
        )
        // Curved Chest Lid
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(rim.copy(alpha = 0.9f), woodLight)),
            topLeft = Offset(w * 0.10f, h * 0.18f),
            size = Size(w * 0.80f, h * 0.30f),
            cornerRadius = CornerRadius(16f, 16f)
        )
        // Metallic Rarity Straps
        drawRect(rim, Offset(w * 0.24f, h * 0.18f), Size(w * 0.10f, h * 0.70f))
        drawRect(rim, Offset(w * 0.66f, h * 0.18f), Size(w * 0.10f, h * 0.70f))
        // Center Golden Lock Clasp
        drawRoundRect(
            color = BrightGold,
            topLeft = Offset(w * 0.42f, h * 0.38f),
            size = Size(w * 0.16f, h * 0.22f),
            cornerRadius = CornerRadius(6f, 6f)
        )
        drawCircle(Color(0xFF0F172A), w * 0.035f, Offset(w * 0.50f, h * 0.48f))
    }
}

@Composable
fun ChestRewardDialog(reward: ChestOpenReward, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = RoyalNavyCard,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TreasureChestCanvas(rarity = reward.rarity, isReady = true, modifier = Modifier.size(38.dp))
                Spacer(Modifier.width(10.dp))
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
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CharacterEmblemCanvas(card = CardCatalog.get(cardId), modifier = Modifier.size(26.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("+${qty}x ${CardCatalog.get(cardId).nameEs}", color = Color.White, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = ImperialGold, contentColor = Color(0xFF1E1300))
            ) {
                Text("¡Genial!", fontWeight = FontWeight.Bold)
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
