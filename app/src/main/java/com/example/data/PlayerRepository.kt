package com.example.data

import android.content.Context
import com.example.R
import com.example.model.CardCatalog
import com.example.model.ChestRarity
import com.example.model.ChestSlot
import com.example.model.LeaderboardEntry
import com.example.model.PlayerProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.random.Random

class PlayerRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Debes iniciar sesión con Google antes de acceder a Firestore.")
    }

    fun observePlayerProfile(userId: String): Flow<PlayerProfile?> = flow {
        require(userId.isNotBlank()) { "El ID de usuario no puede estar vacío." }
        val path = "players/$userId"
        emitAll(
            db.collection("players").document(userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(PlayerProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureProfileInitialized(fallbackName: String?): Result<PlayerProfile> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sesión no iniciada"))
        val playerPath = "players/$uid"
        return try {
            val docRef = db.collection("players").document(uid)
            val snap = docRef.get().await()
            if (snap.exists()) {
                val existing = snap.toObject(PlayerProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                if (existing != null) {
                    syncLeaderboard(existing)
                    return Result.success(existing)
                }
            }
            val cleanName = fallbackName?.trim()?.take(24)?.takeIf { it.length >= 2 } ?: "Caballero Real"
            val tagSuffix = uid.take(5).uppercase().replace(Regex("[^A-Z0-9]"), "X")
            val initialChest = ChestSlot(
                id = "chest_welcome",
                rarity = ChestRarity.GOLDEN.name,
                unlockAtEpochMs = 0L,
                status = "READY"
            ).toMap()
            val profile = PlayerProfile(
                id = uid,
                userId = uid,
                displayName = cleanName,
                playerTag = "#CR$tagSuffix",
                trophies = 350L,
                bestTrophies = 350L,
                gold = 1500L,
                gems = 150L,
                xp = 200L,
                kingLevel = 11L,
                wins = 0L,
                losses = 0L,
                threeCrownWins = 0L,
                deck = CardCatalog.defaultDeck,
                cardLevels = CardCatalog.defaultLevels,
                cardCounts = CardCatalog.defaultCounts,
                chestSlots = listOf(initialChest),
                dailyStreak = 0L,
                lastDailyClaimEpochMs = 0L
            )
            docRef.set(profile.toCreateMap(uid)).await()
            syncLeaderboard(profile)
            Result.success(profile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, playerPath)
            Result.failure(e)
        }
    }

    suspend fun syncLeaderboard(profile: PlayerProfile): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sesión no iniciada"))
        val path = "leaderboard/$uid"
        return try {
            val docRef = db.collection("leaderboard").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val payload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "displayName" to profile.displayName.take(24).ifBlank { "Caballero" },
                    "playerTag" to profile.playerTag.take(16).ifBlank { "#CR001" },
                    "trophies" to profile.trophies,
                    "kingLevel" to profile.kingLevel,
                    "wins" to profile.wins,
                    "publicListing" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!profile.clanName.isNullOrBlank()) payload["clanName"] = profile.clanName
                docRef.set(payload).await()
            } else {
                val updateMap = mutableMapOf<String, Any>(
                    "displayName" to profile.displayName.take(24).ifBlank { "Caballero" },
                    "trophies" to profile.trophies,
                    "kingLevel" to profile.kingLevel,
                    "wins" to profile.wins,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!profile.clanName.isNullOrBlank()) updateMap["clanName"] = profile.clanName
                docRef.update(updateMap).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeLeaderboard(): Flow<List<LeaderboardEntry>> = flow {
        requireUserId()
        val path = "leaderboard"
        emitAll(
            db.collection(path)
                .whereEqualTo("publicListing", true)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(LeaderboardEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.trophies }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser != null) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun updateDeck(newDeck: List<String>): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sesión no iniciada"))
        if (newDeck.size != 8 || newDeck.distinct().size != 8) {
            return Result.failure(IllegalArgumentException("El mazo debe tener exactamente 8 cartas distintas."))
        }
        val path = "players/$uid"
        return try {
            db.collection("players").document(uid)
                .update(
                    mapOf(
                        "deck" to newDeck,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun upgradeCard(profile: PlayerProfile, cardId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sesión no iniciada"))
        val def = CardCatalog.get(cardId)
        val currentLevel = profile.cardLevel(cardId)
        if (currentLevel >= 16) return Result.failure(IllegalStateException("La carta ya está al nivel máximo (16)."))
        val goldCost = def.upgradeGoldCost(currentLevel)
        val cardsNeeded = def.upgradeCardRequirement(currentLevel)
        val ownedCards = profile.cardCount(cardId)
        if (profile.gold < goldCost) return Result.failure(IllegalStateException("Oro insuficiente ($goldCost oro requerido)."))
        if (ownedCards < cardsNeeded) return Result.failure(IllegalStateException("Faltan cartas ($ownedCards/$cardsNeeded)."))

        val newLevels = profile.cardLevels.toMutableMap().apply { put(cardId, (currentLevel + 1).toLong()) }
        val newCounts = profile.cardCounts.toMutableMap().apply { put(cardId, (ownedCards - cardsNeeded).toLong()) }
        val xpGain = (currentLevel * 25).toLong()
        val newXp = profile.xp + xpGain
        val newKingLevel = (profile.kingLevel + if (newXp / 500 > profile.xp / 500) 1L else 0L).coerceAtMost(16L)

        val path = "players/$uid"
        return try {
            db.collection("players").document(uid).update(
                mapOf(
                    "gold" to (profile.gold - goldCost),
                    "xp" to newXp,
                    "kingLevel" to newKingLevel,
                    "cardLevels" to newLevels,
                    "cardCounts" to newCounts,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            syncLeaderboard(profile.copy(kingLevel = newKingLevel))
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateDisplayName(newName: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sesión no iniciada"))
        val clean = newName.trim()
        if (clean.length !in 2..24) {
            return Result.failure(IllegalArgumentException("El nombre debe tener entre 2 y 24 caracteres."))
        }
        val path = "players/$uid"
        return try {
            db.collection("players").document(uid).update(
                mapOf(
                    "displayName" to clean,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("leaderboard").document(uid).update(
                mapOf(
                    "displayName" to clean,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun claimDailyReward(profile: PlayerProfile): Result<Pair<Int, Int>> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sesión no iniciada"))
        val now = System.currentTimeMillis()
        val cooldownMs = 20 * 60 * 60 * 1000L
        if (now - profile.lastDailyClaimEpochMs < cooldownMs) {
            return Result.failure(IllegalStateException("Ya reclamaste tu recompensa diaria. Vuelve mañana."))
        }
        val nextStreak = (profile.dailyStreak + 1L).coerceAtMost(365L)
        val goldReward = (150 + (nextStreak.toInt().coerceAtMost(7) * 50))
        val gemReward = if (nextStreak % 7L == 0L) 30 else 10
        val path = "players/$uid"
        return try {
            db.collection("players").document(uid).update(
                mapOf(
                    "gold" to (profile.gold + goldReward),
                    "gems" to (profile.gems + gemReward),
                    "dailyStreak" to nextStreak,
                    "lastDailyClaimEpochMs" to now,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(goldReward to gemReward)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun startChestUnlock(profile: PlayerProfile, chestId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sesión no iniciada"))
        val slots = profile.parsedChests().toMutableList()
        if (slots.any { it.status == "UNLOCKING" && it.unlockAtEpochMs > System.currentTimeMillis() }) {
            return Result.failure(IllegalStateException("Ya hay un cofre desbloqueándose."))
        }
        val idx = slots.indexOfFirst { it.id == chestId }
        if (idx < 0) return Result.failure(IllegalArgumentException("Cofre no encontrado."))
        val target = slots[idx]
        val rarity = enumValues<ChestRarity>().firstOrNull { it.name == target.rarity } ?: ChestRarity.SILVER
        val unlockAt = System.currentTimeMillis() + rarity.unlockSeconds * 1000L
        slots[idx] = target.copy(status = "UNLOCKING", unlockAtEpochMs = unlockAt)
        val path = "players/$uid"
        return try {
            db.collection("players").document(uid).update(
                mapOf(
                    "chestSlots" to slots.map { it.toMap() },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun openChestSlot(profile: PlayerProfile, chestId: String, useGemsToInstant: Boolean): Result<ChestOpenReward> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sesión no iniciada"))
        val slots = profile.parsedChests().toMutableList()
        val idx = slots.indexOfFirst { it.id == chestId }
        if (idx < 0) return Result.failure(IllegalArgumentException("Cofre no encontrado."))
        val target = slots[idx]
        val rarity = enumValues<ChestRarity>().firstOrNull { it.name == target.rarity } ?: ChestRarity.SILVER
        val now = System.currentTimeMillis()
        val isReady = target.status == "READY" || (target.status == "UNLOCKING" && now >= target.unlockAtEpochMs)
        val gemCost = if (isReady) 0 else (rarity.gemCost / 3).coerceAtLeast(3)
        if (!isReady && !useGemsToInstant) {
            return Result.failure(IllegalStateException("El cofre aún está bloqueado."))
        }
        if (gemCost > 0 && profile.gems < gemCost) {
            return Result.failure(IllegalStateException("Gemas insuficientes ($gemCost gemas)."))
        }

        val reward = rollChestReward(rarity)
        val newCounts = profile.cardCounts.toMutableMap()
        reward.cards.forEach { (cardId, qty) ->
            newCounts[cardId] = (newCounts[cardId] ?: 0L) + qty
        }
        slots.removeAt(idx)
        val path = "players/$uid"
        return try {
            db.collection("players").document(uid).update(
                mapOf(
                    "gold" to (profile.gold + reward.gold),
                    "gems" to (profile.gems - gemCost + reward.gems),
                    "cardCounts" to newCounts,
                    "chestSlots" to slots.map { it.toMap() },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(reward)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun buyChestWithGems(profile: PlayerProfile, rarity: ChestRarity): Result<ChestOpenReward> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sesión no iniciada"))
        if (profile.gems < rarity.gemCost) {
            return Result.failure(IllegalStateException("Necesitas ${rarity.gemCost} gemas."))
        }
        val reward = rollChestReward(rarity)
        val newCounts = profile.cardCounts.toMutableMap()
        reward.cards.forEach { (cardId, qty) ->
            newCounts[cardId] = (newCounts[cardId] ?: 0L) + qty
        }
        val path = "players/$uid"
        return try {
            db.collection("players").document(uid).update(
                mapOf(
                    "gems" to (profile.gems - rarity.gemCost + reward.gems),
                    "gold" to (profile.gold + reward.gold),
                    "cardCounts" to newCounts,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(reward)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun purchaseShopOffer(profile: PlayerProfile, offerId: String, goldCost: Int, gemCost: Int, cardId: String?, cardQty: Int, goldReward: Int): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sesión no iniciada"))
        if (goldCost > 0 && profile.gold < goldCost) return Result.failure(IllegalStateException("Oro insuficiente."))
        if (gemCost > 0 && profile.gems < gemCost) return Result.failure(IllegalStateException("Gemas insuficientes."))
        val newCounts = profile.cardCounts.toMutableMap()
        if (!cardId.isNullOrBlank() && cardQty > 0) {
            newCounts[cardId] = (newCounts[cardId] ?: 0L) + cardQty
        }
        val path = "players/$uid"
        return try {
            db.collection("players").document(uid).update(
                mapOf(
                    "gold" to (profile.gold - goldCost + goldReward),
                    "gems" to (profile.gems - gemCost),
                    "cardCounts" to newCounts,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            val summary = buildString {
                if (!cardId.isNullOrBlank() && cardQty > 0) append("+${cardQty}x ${CardCatalog.get(cardId).nameEs}")
                if (goldReward > 0) append("+$goldReward Oro")
            }
            Result.success(summary)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordBattleResult(
        profile: PlayerProfile,
        didWin: Boolean,
        isDraw: Boolean,
        playerCrowns: Int,
        isRanked: Boolean
    ): Result<BattleRewardSummary> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sesión no iniciada"))
        val trophyDelta = when {
            !isRanked -> 0L
            isDraw -> 0L
            didWin -> (26L + playerCrowns * 2L)
            else -> -18L
        }
        val newTrophies = (profile.trophies + trophyDelta).coerceAtLeast(0L)
        val newBest = maxOf(profile.bestTrophies, newTrophies)
        val goldEarned = if (didWin) 75L + playerCrowns * 15L else 20L
        val xpEarned = if (didWin) 35L else 10L
        val slots = profile.parsedChests().toMutableList()
        var wonChest: ChestRarity? = null
        if (didWin && slots.size < 4) {
            wonChest = when {
                playerCrowns >= 3 && Random.nextFloat() < 0.45f -> ChestRarity.MAGICAL
                Random.nextFloat() < 0.35f -> ChestRarity.GOLDEN
                else -> ChestRarity.SILVER
            }
            slots.add(
                ChestSlot(
                    id = "chest_${System.currentTimeMillis()}",
                    rarity = wonChest.name,
                    unlockAtEpochMs = 0L,
                    status = "LOCKED"
                )
            )
        }
        val newWins = profile.wins + if (didWin) 1L else 0L
        val newLosses = profile.losses + if (!didWin && !isDraw) 1L else 0L
        val newThreeCrowns = profile.threeCrownWins + if (didWin && playerCrowns >= 3) 1L else 0L
        val newXp = profile.xp + xpEarned

        val path = "players/$uid"
        return try {
            db.collection("players").document(uid).update(
                mapOf(
                    "trophies" to newTrophies,
                    "bestTrophies" to newBest,
                    "gold" to (profile.gold + goldEarned),
                    "xp" to newXp,
                    "wins" to newWins,
                    "losses" to newLosses,
                    "threeCrownWins" to newThreeCrowns,
                    "chestSlots" to slots.map { it.toMap() },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            syncLeaderboard(profile.copy(trophies = newTrophies, wins = newWins))
            Result.success(BattleRewardSummary(trophyDelta.toInt(), goldEarned.toInt(), xpEarned.toInt(), wonChest))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    internal fun rollChestReward(rarity: ChestRarity): ChestOpenReward {
        val gold = Random.nextInt(rarity.goldMin, rarity.goldMax + 1)
        val gems = when (rarity) {
            ChestRarity.SILVER -> 0
            ChestRarity.GOLDEN -> Random.nextInt(1, 4)
            ChestRarity.MAGICAL -> Random.nextInt(4, 10)
            ChestRarity.ROYAL -> Random.nextInt(12, 24)
        }
        val pickedCards = CardCatalog.allCards.shuffled().take(4)
        val cards = mutableMapOf<String, Int>()
        var remaining = rarity.cardTotal
        pickedCards.forEachIndexed { index, card ->
            val share = if (index == pickedCards.lastIndex) remaining else (remaining / (pickedCards.size - index)).coerceAtLeast(1)
            cards[card.id] = share
            remaining -= share
        }
        return ChestOpenReward(rarity, gold, gems, cards)
    }
}

data class ChestOpenReward(
    val rarity: ChestRarity,
    val gold: Int,
    val gems: Int,
    val cards: Map<String, Int>
)

data class BattleRewardSummary(
    val trophyDelta: Int,
    val goldEarned: Int,
    val xpEarned: Int,
    val chestWon: ChestRarity?
)
