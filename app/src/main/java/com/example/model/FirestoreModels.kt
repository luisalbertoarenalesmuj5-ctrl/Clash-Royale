package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class ChestSlot(
    val id: String = "",
    val rarity: String = ChestRarity.SILVER.name,
    val unlockAtEpochMs: Long = 0L,
    val status: String = "LOCKED" // LOCKED, UNLOCKING, READY
) {
    fun toMap(): Map<String, Any> = mapOf(
        "id" to id,
        "rarity" to rarity,
        "unlockAtEpochMs" to unlockAtEpochMs,
        "status" to status
    )

    companion object {
        fun fromRaw(raw: Map<*, *>): ChestSlot {
            return ChestSlot(
                id = (raw["id"] as? String).orEmpty(),
                rarity = (raw["rarity"] as? String) ?: ChestRarity.SILVER.name,
                unlockAtEpochMs = (raw["unlockAtEpochMs"] as? Number)?.toLong() ?: 0L,
                status = (raw["status"] as? String) ?: "LOCKED"
            )
        }
    }
}

@Keep
@IgnoreExtraProperties
data class PlayerProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Jugador",
    val playerTag: String = "#CR0001",
    val trophies: Long = 0L,
    val bestTrophies: Long = 0L,
    val gold: Long = 1200L,
    val gems: Long = 120L,
    val xp: Long = 150L,
    val kingLevel: Long = 11L,
    val wins: Long = 0L,
    val losses: Long = 0L,
    val threeCrownWins: Long = 0L,
    val clanId: String? = null,
    val clanName: String? = null,
    val deck: List<String> = CardCatalog.defaultDeck,
    val cardLevels: Map<String, Long> = CardCatalog.defaultLevels,
    val cardCounts: Map<String, Long> = CardCatalog.defaultCounts,
    val chestSlots: List<Map<String, Any>> = emptyList(),
    val dailyStreak: Long = 0L,
    val lastDailyClaimEpochMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun parsedChests(): List<ChestSlot> = chestSlots.map { ChestSlot.fromRaw(it) }

    fun cardLevel(cardId: String): Int {
        return (cardLevels[cardId] as? Number)?.toInt()?.coerceIn(1, 16) ?: 11
    }

    fun cardCount(cardId: String): Int {
        return (cardCounts[cardId] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0
    }

    fun toCreateMap(uid: String): Map<String, Any> {
        val base = mutableMapOf<String, Any>(
            "userId" to uid,
            "displayName" to displayName.take(24).ifBlank { "Jugador" },
            "playerTag" to playerTag.take(16).ifBlank { "#CR0001" },
            "trophies" to trophies,
            "bestTrophies" to bestTrophies,
            "gold" to gold,
            "gems" to gems,
            "xp" to xp,
            "kingLevel" to kingLevel,
            "wins" to wins,
            "losses" to losses,
            "threeCrownWins" to threeCrownWins,
            "deck" to deck,
            "cardLevels" to cardLevels,
            "cardCounts" to cardCounts,
            "chestSlots" to chestSlots,
            "dailyStreak" to dailyStreak,
            "lastDailyClaimEpochMs" to lastDailyClaimEpochMs,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (!clanId.isNullOrBlank()) base["clanId"] = clanId
        if (!clanName.isNullOrBlank()) base["clanName"] = clanName
        return base
    }
}

@Keep
@IgnoreExtraProperties
data class FriendEntry(
    @DocumentId val id: String = "",
    val friendUid: String = "",
    val displayName: String = "",
    val playerTag: String = "",
    val trophies: Long = 0L,
    val clanName: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LeaderboardEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val playerTag: String = "",
    val trophies: Long = 0L,
    val kingLevel: Long = 11L,
    val wins: Long = 0L,
    val clanName: String? = null,
    val publicListing: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Clan(
    @DocumentId val id: String = "",
    val name: String = "",
    val tag: String = "",
    val description: String = "",
    val badgeColor: String = "#2563EB",
    val leaderId: String = "",
    val memberUids: List<String> = emptyList(),
    val memberCount: Long = 1L,
    val totalTrophies: Long = 0L,
    val minTrophies: Long = 0L,
    val publicClan: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ClanMessage(
    @DocumentId val id: String = "",
    val clanId: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    val text: String = "",
    val messageType: String = "chat", // chat, friendly_invite, system
    val matchId: String? = null,
    val publicClan: Boolean = true,
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FriendRequest(
    @DocumentId val id: String = "",
    val fromUid: String = "",
    val fromName: String = "",
    val fromTag: String = "",
    val fromTrophies: Long = 0L,
    val toUid: String = "",
    val toName: String = "",
    val participantUids: List<String> = emptyList(),
    val status: String = "pending", // pending, accepted, declined
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class OnlineMatch(
    @DocumentId val id: String = "",
    val hostUid: String = "",
    val hostName: String = "",
    val hostTrophies: Long = 0L,
    val hostKingLevel: Long = 11L,
    val guestUid: String? = null,
    val guestName: String? = null,
    val guestTrophies: Long? = null,
    val guestKingLevel: Long? = null,
    val participantUids: List<String> = emptyList(),
    val matchType: String = "ranked", // ranked, friendly
    val targetFriendUid: String? = null,
    val arenaIndex: Long = 0L,
    val status: String = "waiting", // waiting, active, finished
    val hostCrowns: Long = 0L,
    val guestCrowns: Long = 0L,
    val winnerUid: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MatchCardPlay(
    @DocumentId val id: String = "",
    val matchId: String = "",
    val playerUid: String = "",
    val cardId: String = "",
    val cardLevel: Long = 11L,
    val gridX: Double = 9.0,
    val gridY: Double = 24.0,
    val participantUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null
)
