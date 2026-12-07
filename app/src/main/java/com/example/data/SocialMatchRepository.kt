package com.example.data

import android.content.Context
import com.example.R
import com.example.model.ArenaCatalog
import com.example.model.Clan
import com.example.model.ClanMessage
import com.example.model.FriendEntry
import com.example.model.FriendRequest
import com.example.model.LeaderboardEntry
import com.example.model.MatchCardPlay
import com.example.model.OnlineMatch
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

class SocialMatchRepository(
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
            ?: throw IllegalStateException("Debes iniciar sesión con Google.")
    }

    // --- CLANS ---

    fun observePublicClans(): Flow<List<Clan>> = flow {
        requireUserId()
        val path = "clans"
        emitAll(
            db.collection(path)
                .whereEqualTo("publicClan", true)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Clan::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.totalTrophies }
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

    fun observeClan(clanId: String): Flow<Clan?> = flow {
        val uid = requireUserId()
        val path = "clans/$clanId"
        emitAll(
            db.collection("clans").document(clanId)
                .snapshots()
                .map { it.toObject(Clan::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeClanMessages(clanId: String, isPublicClan: Boolean): Flow<List<ClanMessage>> = flow {
        val uid = requireUserId()
        val path = "clans/$clanId/messages"
        val query = if (isPublicClan) {
            db.collection("clans").document(clanId).collection("messages")
                .whereEqualTo("publicClan", true)
        } else {
            db.collection("clans").document(clanId).collection("messages")
                .whereArrayContains("memberUids", uid)
        }
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ClanMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createClan(
        profile: PlayerProfile,
        name: String,
        description: String,
        minTrophies: Int,
        badgeColor: String
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sesión no iniciada"))
        val cleanName = name.trim()
        if (cleanName.length !in 2..30) return Result.failure(IllegalArgumentException("Nombre entre 2 y 30 caracteres."))
        val clanRef = db.collection("clans").document()
        val clanId = clanRef.id
        val tag = "#${cleanName.take(3).uppercase().replace(Regex("[^A-Z0-9]"), "R")}${(100..999).random()}"
        val payload = mapOf(
            "name" to cleanName,
            "tag" to tag,
            "description" to description.trim().take(160),
            "badgeColor" to badgeColor,
            "leaderId" to uid,
            "memberUids" to listOf(uid),
            "memberCount" to 1L,
            "totalTrophies" to profile.trophies,
            "minTrophies" to minTrophies.toLong().coerceIn(0L, 15000L),
            "publicClan" to true,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        return try {
            clanRef.set(payload).await()
            db.collection("players").document(uid).update(
                mapOf(
                    "clanId" to clanId,
                    "clanName" to cleanName,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("leaderboard").document(uid).update(
                mapOf(
                    "clanName" to cleanName,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(clanId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "clans/$clanId")
            Result.failure(e)
        }
    }

    suspend fun joinClan(profile: PlayerProfile, clan: Clan): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sesión no iniciada"))
        if (profile.trophies < clan.minTrophies) {
            return Result.failure(IllegalStateException("Necesitas al menos ${clan.minTrophies} trofeos."))
        }
        if (clan.memberUids.contains(uid)) return Result.success(Unit)
        if (clan.memberUids.size >= 50) return Result.failure(IllegalStateException("El clan está lleno (50/50)."))
        val newMembers = clan.memberUids + uid
        return try {
            db.collection("clans").document(clan.id).update(
                mapOf(
                    "memberUids" to newMembers,
                    "memberCount" to newMembers.size.toLong(),
                    "totalTrophies" to (clan.totalTrophies + profile.trophies),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("players").document(uid).update(
                mapOf(
                    "clanId" to clan.id,
                    "clanName" to clan.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("leaderboard").document(uid).update(
                mapOf(
                    "clanName" to clan.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "clans/${clan.id}")
            Result.failure(e)
        }
    }

    suspend fun leaveClan(profile: PlayerProfile, clan: Clan): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sesión no iniciada"))
        val remaining = clan.memberUids.filterNot { it == uid }
        return try {
            if (remaining.isEmpty() && clan.leaderId == uid) {
                db.collection("clans").document(clan.id).delete().await()
            } else {
                db.collection("clans").document(clan.id).update(
                    mapOf(
                        "memberUids" to remaining,
                        "memberCount" to remaining.size.toLong(),
                        "totalTrophies" to (clan.totalTrophies - profile.trophies).coerceAtLeast(0L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            db.collection("players").document(uid).update(
                mapOf(
                    "clanId" to FieldValue.delete(),
                    "clanName" to FieldValue.delete(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("leaderboard").document(uid).update(
                mapOf(
                    "clanName" to FieldValue.delete(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "clans/${clan.id}")
            Result.failure(e)
        }
    }

    suspend fun sendClanMessage(
        clan: Clan,
        senderName: String,
        text: String,
        messageType: String = "chat",
        matchId: String? = null
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sesión no iniciada"))
        val cleanText = text.trim()
        if (cleanText.isEmpty() || cleanText.length > 240) {
            return Result.failure(IllegalArgumentException("Mensaje debe tener entre 1 y 240 caracteres."))
        }
        val msgRef = db.collection("clans").document(clan.id).collection("messages").document()
        val payload = mutableMapOf<String, Any?>(
            "clanId" to clan.id,
            "senderUid" to uid,
            "senderName" to senderName.take(24).ifBlank { "Jugador" },
            "text" to cleanText,
            "messageType" to messageType,
            "matchId" to matchId?.takeIf { it.isNotBlank() },
            "publicClan" to clan.publicClan,
            "memberUids" to clan.memberUids.take(50),
            "createdAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null } as Map<String, Any>

        return try {
            msgRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, msgRef.path)
            Result.failure(e)
        }
    }

    // --- FRIENDS ---

    fun observeFriends(userId: String): Flow<List<FriendEntry>> = flow {
        require(userId.isNotBlank())
        val path = "players/$userId/friends"
        emitAll(
            db.collection("players").document(userId).collection("friends")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(FriendEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.trophies }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeFriendRequests(userId: String): Flow<List<FriendRequest>> = flow {
        require(userId.isNotBlank())
        val path = "friend_requests"
        emitAll(
            db.collection(path)
                .whereArrayContains("participantUids", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(FriendRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun sendFriendRequest(profile: PlayerProfile, target: LeaderboardEntry): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sesión no iniciada"))
        if (target.userId == uid) return Result.failure(IllegalArgumentException("No puedes agregarte a ti mismo."))
        val reqId = "${uid}_${target.userId}".take(120)
        val payload = mapOf(
            "fromUid" to uid,
            "fromName" to profile.displayName.take(24).ifBlank { "Jugador" },
            "fromTag" to profile.playerTag.take(16).ifBlank { "#CR001" },
            "fromTrophies" to profile.trophies,
            "toUid" to target.userId,
            "toName" to target.displayName.take(24).ifBlank { "Rival" },
            "participantUids" to listOf(uid, target.userId),
            "status" to "pending",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        return try {
            db.collection("friend_requests").document(reqId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "friend_requests/$reqId")
            Result.failure(e)
        }
    }

    suspend fun respondFriendRequest(request: FriendRequest, accept: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sesión no iniciada"))
        val newStatus = if (accept) "accepted" else "declined"
        val path = "friend_requests/${request.id}"
        return try {
            db.collection("friend_requests").document(request.id).update(
                mapOf(
                    "status" to newStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (accept) {
                val friendMap = mapOf(
                    "friendUid" to request.fromUid,
                    "displayName" to request.fromName,
                    "playerTag" to request.fromTag,
                    "trophies" to request.fromTrophies,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                db.collection("players").document(uid)
                    .collection("friends").document(request.fromUid)
                    .set(friendMap).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun syncAcceptedFriendToOwnList(request: FriendRequest, targetEntry: LeaderboardEntry?): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sesión no iniciada"))
        if (request.fromUid != uid || request.status != "accepted") return Result.success(Unit)
        val path = "players/$uid/friends/${request.toUid}"
        return try {
            val docRef = db.document(path)
            if (!docRef.get().await().exists()) {
                val payload = mutableMapOf<String, Any?>(
                    "friendUid" to request.toUid,
                    "displayName" to request.toName,
                    "playerTag" to (targetEntry?.playerTag ?: "#CR000"),
                    "trophies" to (targetEntry?.trophies ?: 0L),
                    "clanName" to targetEntry?.clanName?.takeIf { it.isNotBlank() },
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- ONLINE MATCHMAKING & REAL-TIME SYNC ---

    suspend fun findOrCreateOnlineMatch(
        profile: PlayerProfile,
        matchType: String = "ranked",
        targetFriendUid: String? = null
    ): Result<OnlineMatch> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sesión no iniciada"))
        return try {
            if (matchType == "ranked") {
                val waiting = db.collection("matches")
                    .whereEqualTo("status", "waiting")
                    .limit(10)
                    .get()
                    .await()
                    .toObjects(OnlineMatch::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .firstOrNull { it.hostUid != uid && it.matchType == "ranked" }

                if (waiting != null) {
                    val matchRef = db.collection("matches").document(waiting.id)
                    val joinedParticipants = listOf(waiting.hostUid, uid)
                    matchRef.update(
                        mapOf(
                            "guestUid" to uid,
                            "guestName" to profile.displayName.take(24),
                            "guestTrophies" to profile.trophies,
                            "guestKingLevel" to profile.kingLevel,
                            "participantUids" to joinedParticipants,
                            "status" to "active",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                    val updated = waiting.copy(
                        guestUid = uid,
                        guestName = profile.displayName,
                        guestTrophies = profile.trophies,
                        guestKingLevel = profile.kingLevel,
                        participantUids = joinedParticipants,
                        status = "active"
                    )
                    return Result.success(updated)
                }
            }

            val matchRef = db.collection("matches").document()
            val arenaIndex = ArenaCatalog.arenaForTrophies(profile.trophies.toInt()).index.toLong()
            val payload = mutableMapOf<String, Any?>(
                "hostUid" to uid,
                "hostName" to profile.displayName.take(24).ifBlank { "Jugador" },
                "hostTrophies" to profile.trophies,
                "hostKingLevel" to profile.kingLevel,
                "participantUids" to listOf(uid),
                "matchType" to matchType,
                "targetFriendUid" to targetFriendUid?.takeIf { it.isNotBlank() },
                "arenaIndex" to arenaIndex,
                "status" to "waiting",
                "hostCrowns" to 0L,
                "guestCrowns" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            matchRef.set(payload).await()
            val created = OnlineMatch(
                id = matchRef.id,
                hostUid = uid,
                hostName = profile.displayName,
                hostTrophies = profile.trophies,
                hostKingLevel = profile.kingLevel,
                participantUids = listOf(uid),
                matchType = matchType,
                targetFriendUid = targetFriendUid,
                arenaIndex = arenaIndex,
                status = "waiting"
            )
            Result.success(created)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "matches")
            Result.failure(e)
        }
    }

    suspend fun joinSpecificMatch(profile: PlayerProfile, matchId: String): Result<OnlineMatch> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sesión no iniciada"))
        val path = "matches/$matchId"
        return try {
            val matchRef = db.collection("matches").document(matchId)
            val snap = matchRef.get().await()
            val match = snap.toObject(OnlineMatch::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalStateException("La partida ya no existe."))
            if (match.status != "waiting" || match.hostUid == uid) {
                return Result.failure(IllegalStateException("La partida ya comenzó o no está disponible."))
            }
            val joinedParticipants = listOf(match.hostUid, uid)
            matchRef.update(
                mapOf(
                    "guestUid" to uid,
                    "guestName" to profile.displayName.take(24),
                    "guestTrophies" to profile.trophies,
                    "guestKingLevel" to profile.kingLevel,
                    "participantUids" to joinedParticipants,
                    "status" to "active",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(
                match.copy(
                    guestUid = uid,
                    guestName = profile.displayName,
                    guestTrophies = profile.trophies,
                    guestKingLevel = profile.kingLevel,
                    participantUids = joinedParticipants,
                    status = "active"
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeMatch(matchId: String): Flow<OnlineMatch?> = flow {
        val uid = requireUserId()
        val path = "matches/$matchId"
        emitAll(
            db.collection("matches").document(matchId)
                .snapshots()
                .map { it.toObject(OnlineMatch::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeMatchPlays(matchId: String): Flow<List<MatchCardPlay>> = flow {
        val uid = requireUserId()
        val path = "matches/$matchId/plays"
        emitAll(
            db.collection("matches").document(matchId).collection("plays")
                .whereArrayContains("participantUids", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(MatchCardPlay::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun sendMatchPlay(
        matchId: String,
        participantUids: List<String>,
        cardId: String,
        cardLevel: Int,
        gridX: Float,
        gridY: Float
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sesión no iniciada"))
        val playRef = db.collection("matches").document(matchId).collection("plays").document()
        val payload = mapOf(
            "matchId" to matchId,
            "playerUid" to uid,
            "cardId" to cardId,
            "cardLevel" to cardLevel.toLong(),
            "gridX" to gridX.toDouble(),
            "gridY" to gridY.toDouble(),
            "participantUids" to participantUids,
            "createdAt" to FieldValue.serverTimestamp()
        )
        return try {
            playRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, playRef.path)
            Result.failure(e)
        }
    }

    suspend fun finishOnlineMatch(
        matchId: String,
        hostCrowns: Int,
        guestCrowns: Int,
        winnerUid: String?
    ): Result<Unit> {
        auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sesión no iniciada"))
        val path = "matches/$matchId"
        return try {
            val payload = mutableMapOf<String, Any?>(
                "status" to "finished",
                "hostCrowns" to hostCrowns.toLong().coerceIn(0L, 3L),
                "guestCrowns" to guestCrowns.toLong().coerceIn(0L, 3L),
                "winnerUid" to winnerUid?.takeIf { it.isNotBlank() },
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            db.collection("matches").document(matchId).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun cancelWaitingMatch(matchId: String): Result<Unit> {
        auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sesión no iniciada"))
        val path = "matches/$matchId"
        return try {
            db.collection("matches").document(matchId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
