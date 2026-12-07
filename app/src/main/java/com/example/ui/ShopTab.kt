package com.example.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.CardCatalog
import com.example.model.ChestRarity
import com.example.model.PlayerProfile
import com.example.model.ShopCatalog
import com.example.model.ShopOffer
import com.example.ui.theme.BrightGold
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.RoyalCobalt
import com.example.ui.theme.RoyalNavyCard
import com.example.ui.theme.RoyalNavyElevated
import com.example.ui.theme.SkyAzure

@Composable
fun ShopTab(
    profile: PlayerProfile,
    onBuyOffer: (ShopOffer) -> Unit,
    onBuyChest: (ChestRarity) -> Unit
) {
    val offers = ShopCatalog.dailyOffers()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 3D Treasure Vault Hero Banner
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .clip(RoundedCornerShape(20.dp))
                .border(1.5.dp, BrightGold.copy(alpha = 0.55f), RoundedCornerShape(20.dp))
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_shop_treasure),
                contentDescription = "Tesorería Real",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color(0xE60B132B), Color(0x880B132B), Color(0x220B132B))
                        )
                    )
                    .padding(16.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("TESORERÍA REAL", style = MaterialTheme.typography.labelSmall, color = BrightGold, fontWeight = FontWeight.Bold)
                    Text("Mercado del Reino", style = MaterialTheme.typography.headlineMedium, color = Color.White, fontWeight = FontWeight.ExtraBold)
                    Text("Cartas diarias, oro y cofres legendarios", style = MaterialTheme.typography.bodySmall, color = Color(0xFFE2E8F0))
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.LocalOffer, contentDescription = null, tint = BrightGold)
            Spacer(Modifier.width(8.dp))
            Text("Ofertas Especiales y Cartas", style = MaterialTheme.typography.titleLarge)
        }

        offers.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                pair.forEach { offer ->
                    ShopOfferCard(
                        offer = offer,
                        profile = profile,
                        onBuy = { onBuyOffer(offer) },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }

        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.CardGiftcard, contentDescription = null, tint = SkyAzure)
            Spacer(Modifier.width(8.dp))
            Text("Cofres del Tesoro", style = MaterialTheme.typography.titleLarge)
        }

        ChestRarity.entries.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                pair.forEach { rarity ->
                    ChestShopCard(
                        rarity = rarity,
                        canAfford = profile.gems >= rarity.gemCost,
                        onBuy = { onBuyChest(rarity) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun ShopOfferCard(
    offer: ShopOffer,
    profile: PlayerProfile,
    onBuy: () -> Unit,
    modifier: Modifier = Modifier
) {
    val canAfford = (offer.goldCost == 0 || profile.gold >= offer.goldCost) &&
        (offer.gemCost == 0 || profile.gems >= offer.gemCost)

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = RoyalNavyCard),
        modifier = modifier.border(1.dp, ImperialGold.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (offer.badgeEs.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .background(RoyalCobalt, RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(offer.badgeEs, style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.Bold)
                }
            }

            if (offer.cardId != null) {
                CharacterEmblemCanvas(card = CardCatalog.get(offer.cardId), modifier = Modifier.size(54.dp))
            } else {
                Icon(Icons.Default.MonetizationOn, contentDescription = null, tint = BrightGold, modifier = Modifier.size(54.dp))
            }

            Text(offer.titleEs, style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
            Text(offer.subtitleEs, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

            Button(
                onClick = onBuy,
                enabled = canAfford,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (offer.gemCost > 0) SkyAzure else ImperialGold,
                    contentColor = Color(0xFF0F172A)
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("buy_${offer.id}")
            ) {
                Icon(
                    imageVector = if (offer.gemCost > 0) Icons.Default.Diamond else Icons.Default.MonetizationOn,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = if (offer.gemCost > 0) "${offer.gemCost}" else "${offer.goldCost}",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun ChestShopCard(
    rarity: ChestRarity,
    canAfford: Boolean,
    onBuy: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = RoyalNavyElevated),
        modifier = modifier.border(1.5.dp, Color(rarity.colorHex), RoundedCornerShape(16.dp))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            TreasureChestCanvas(rarity = rarity, isReady = false, modifier = Modifier.size(56.dp))
            Text(rarity.titleEs, style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
            Text(
                text = "${rarity.cardTotal} Cartas · ${rarity.goldMin}-${rarity.goldMax} Oro",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = onBuy,
                enabled = canAfford,
                colors = ButtonDefaults.buttonColors(containerColor = SkyAzure, contentColor = Color(0xFF0F172A)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("buy_chest_${rarity.name}")
            ) {
                Icon(Icons.Default.Diamond, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("${rarity.gemCost}", fontWeight = FontWeight.Bold)
            }
        }
    }
}
