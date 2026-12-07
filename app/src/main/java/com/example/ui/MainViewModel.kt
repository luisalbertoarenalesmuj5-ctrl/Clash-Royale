package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.battle.BattleEngine
import com.example.battle.BattleResult
import com.example.battle.BattleSoundManager
import com.example.battle.BattleUiState
import com.example.battle.MatchMode
import com.example.battle.TeamSide
import com.example.data.BattleRewardSummary
import com.example.data.ChestOpenReward
import com.example.data.GameSettings
import com.example.data.PlayerRepository
import com.example.data.SettingsRepository
import com.example.data.SocialMatchRepository
import com.example.data.UiState
import com.example.model.ArenaCatalog
import com.example.model.CardCatalog
import com.example.model.ChestRarity
import com.example.model.Clan
import com.example.model.ClanMessage
import com.example.model.FriendEntry
import com.example.model.FriendRequest
import com.example.model.LeaderboardEntry
import com.example.model.OnlineMatch
import com.example.model.PlayerProfile
import com.example.model.ShopOffer
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(
    private val playerRepo: PlayerRepository,
    private val socialRepo: SocialMatchRepository,
    private val settingsRepo: SettingsRepository,
    private val currentUserId: String
) : ViewModel() {

    private val soundManager = BattleSoundManager()
    private val processedPlayIds = mutableSetOf<String>()
    private var activeOnlineMatchJob: Job? = null
    private var activeOnlinePlaysJob: Job? = null
    private var activeOnlineMatch: OnlineMatch? = null

    val battleEngine = BattleEngine(
        scope = viewModelScope,
        soundManager = soundManager,
        onLocalPlayBroadcast = { cardId, level, gx, gy ->
            val match = activeOnlineMatch ?: return@BattleEngine
            if (match.status == "active" && match.participantUids.size >= 2) {
                viewModelScope.launch {
                    socialRepo.sendMatchPlay(match.id, match.participantUids, cardId, level, gx, gy)
                }
            }
        },
        onMatchEnded = { result ->
            handleBattleCompleted(result)
        }
    )

    val battleState: StateFlow<BattleUiState> = battleEngine.state

    private val _isInBattle = MutableStateFlow(false)
    val isInBattle: StateFlow<Boolean> = _isInBattle.asStateFlow()

    private val _waitingOnlineMatch = MutableStateFlow<OnlineMatch?>(null)
    val waitingOnlineMatch: StateFlow<OnlineMatch?> = _waitingOnlineMatch.asStateFlow()

    private val _lastBattleReward = MutableStateFlow<BattleRewardSummary?>(null)
    val lastBattleReward: StateFlow<BattleRewardSummary?> = _lastBattleReward.asStateFlow()

    private val _lastChestReward = MutableStateFlow<ChestOpenReward?>(null)
    val lastChestReward: StateFlow<ChestOpenReward?> = _lastChestReward.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    val settingsState: StateFlow<GameSettings> = settingsRepo.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), GameSettings())

    val playerState: StateFlow<UiState<PlayerProfile>> = playerRepo.observePlayerProfile(currentUserId)
        .map<PlayerProfile?, UiState<PlayerProfile>> { profile ->
            if (profile != null) UiState.Success(profile) else UiState.Loading
        }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            emit(UiState.Error((fsError ?: error).message ?: "Error cargando perfil"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val leaderboardState: StateFlow<UiState<List<LeaderboardEntry>>> = playerRepo.observeLeaderboard()
        .map<List<LeaderboardEntry>, UiState<List<LeaderboardEntry>>> { UiState.Success(it) }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            emit(UiState.Error((fsError ?: error).message ?: "Error cargando clasificación"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val publicClansState: StateFlow<UiState<List<Clan>>> = socialRepo.observePublicClans()
        .map<List<Clan>, UiState<List<Clan>>> { UiState.Success(it) }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            emit(UiState.Error((fsError ?: error).message ?: "Error cargando clanes"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val currentClanState: StateFlow<Clan?> = playerState
        .flatMapLatest { ui ->
            val clanId = (ui as? UiState.Success)?.data?.clanId
            if (clanId.isNullOrBlank()) flowOf(null)
            else socialRepo.observeClan(clanId).catch { emit(null) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val clanMessagesState: StateFlow<List<ClanMessage>> = currentClanState
        .flatMapLatest { clan ->
            if (clan == null) flowOf(emptyList())
            else socialRepo.observeClanMessages(clan.id, clan.publicClan).catch { emit(emptyList()) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val friendsState: StateFlow<List<FriendEntry>> = socialRepo.observeFriends(currentUserId)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val friendRequestsState: StateFlow<List<FriendRequest>> = socialRepo.observeFriendRequests(currentUserId)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    init {
        viewModelScope.launch {
            val fallbackName = Firebase.auth.currentUser?.displayName
            val res = playerRepo.ensureProfileInitialized(fallbackName)
            res.onFailure { Log.w("MainVM", "Init profile failed: ${it.message}") }
        }
        viewModelScope.launch {
            settingsState.collect { soundManager.enabled = it.soundEffects }
        }
    }

    fun clearFeedback() { _feedbackMessage.value = null }
    fun clearChestReward() { _lastChestReward.value = null }
    fun clearBattleReward() { _lastBattleReward.value = null }

    fun startPracticeBattle() {
        val profile = (playerState.value as? UiState.Success)?.data ?: return
        activeOnlineMatch = null
        _lastBattleReward.value = null
        val arena = ArenaCatalog.arenaForTrophies(profile.trophies.toInt())
        val levels = CardCatalog.allCards.associate { it.id to profile.cardLevel(it.id) }
        battleEngine.startMatch(
            arena = arena,
            mode = MatchMode.VS_SMART_AI,
            playerName = profile.displayName,
            enemyName = "Comandante IA",
            playerKingLevel = profile.kingLevel.toInt(),
            enemyKingLevel = profile.kingLevel.toInt(),
            playerDeck = profile.deck,
            playerCardLevels = levels
        )
        _isInBattle.value = true
    }

    fun startOnlineMatchmaking(matchType: String = "ranked", targetFriendUid: String? = null) {
        val profile = (playerState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            val res = socialRepo.findOrCreateOnlineMatch(profile, matchType, targetFriendUid)
            res.onSuccess { match ->
                if (match.status == "active") {
                    launchSyncedOnlineBattle(profile, match)
                } else {
                    _waitingOnlineMatch.value = match
                    listenForMatchJoin(profile, match.id)
                }
            }.onFailure { err ->
                _feedbackMessage.value = err.message ?: "Error buscando partida"
            }
        }
    }

    fun joinClanOrFriendMatch(matchId: String) {
        val profile = (playerState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            socialRepo.joinSpecificMatch(profile, matchId).onSuccess { match ->
                launchSyncedOnlineBattle(profile, match)
            }.onFailure { err ->
                _feedbackMessage.value = err.message ?: "No se pudo unir a la partida"
            }
        }
    }

    private fun listenForMatchJoin(profile: PlayerProfile, matchId: String) {
        activeOnlineMatchJob?.cancel()
        activeOnlineMatchJob = viewModelScope.launch {
            socialRepo.observeMatch(matchId).collect { match ->
                if (match == null) return@collect
                if (match.status == "active") {
                    _waitingOnlineMatch.value = null
                    launchSyncedOnlineBattle(profile, match)
                    activeOnlineMatchJob?.cancel()
                }
            }
        }
    }

    fun cancelOnlineSearchAndPlaySmartAi() {
        val waiting = _waitingOnlineMatch.value
        _waitingOnlineMatch.value = null
        activeOnlineMatchJob?.cancel()
        if (waiting != null) {
            viewModelScope.launch { socialRepo.cancelWaitingMatch(waiting.id) }
        }
        startPracticeBattle()
    }

    fun cancelOnlineSearch() {
        val waiting = _waitingOnlineMatch.value
        _waitingOnlineMatch.value = null
        activeOnlineMatchJob?.cancel()
        if (waiting != null) {
            viewModelScope.launch { socialRepo.cancelWaitingMatch(waiting.id) }
        }
    }

    private fun launchSyncedOnlineBattle(profile: PlayerProfile, match: OnlineMatch) {
        activeOnlineMatch = match
        processedPlayIds.clear()
        _lastBattleReward.value = null
        val isHost = match.hostUid == currentUserId
        val enemyName = if (isHost) (match.guestName ?: "Rival") else match.hostName
        val enemyKing = if (isHost) (match.guestKingLevel?.toInt() ?: 11) else match.hostKingLevel.toInt()
        val arena = ArenaCatalog.arenas.getOrElse(match.arenaIndex.toInt()) { ArenaCatalog.arenas.first() }
        val levels = CardCatalog.allCards.associate { it.id to profile.cardLevel(it.id) }
        val mode = if (match.matchType == "friendly") MatchMode.FRIENDLY else MatchMode.ONLINE_RANKED

        battleEngine.startMatch(
            arena = arena,
            mode = mode,
            playerName = profile.displayName,
            enemyName = enemyName,
            playerKingLevel = profile.kingLevel.toInt(),
            enemyKingLevel = enemyKing,
            playerDeck = profile.deck,
            playerCardLevels = levels
        )
        _isInBattle.value = true

        activeOnlinePlaysJob?.cancel()
        activeOnlinePlaysJob = viewModelScope.launch {
            socialRepo.observeMatchPlays(match.id).collect { plays ->
                plays.filter { it.playerUid != currentUserId && processedPlayIds.add(it.id) }
                    .forEach { play ->
                        battleEngine.spawnRemoteEnemyCard(
                            play.cardId,
                            play.cardLevel.toInt(),
                            play.gridX.toFloat(),
                            play.gridY.toFloat()
                        )
                    }
            }
        }
    }

    private fun handleBattleCompleted(result: BattleResult) {
        val profile = (playerState.value as? UiState.Success)?.data ?: return
        val online = activeOnlineMatch
        val didWin = result.winner == TeamSide.PLAYER
        val isDraw = result.winner == null
        val isRanked = online == null || online.matchType == "ranked"

        viewModelScope.launch {
            if (online != null) {
                val isHost = online.hostUid == currentUserId
                val hostCrowns = if (isHost) result.playerCrowns else result.enemyCrowns
                val guestCrowns = if (isHost) result.enemyCrowns else result.playerCrowns
                val winnerUid = when (result.winner) {
                    TeamSide.PLAYER -> currentUserId
                    TeamSide.ENEMY -> if (isHost) online.guestUid else online.hostUid
                    null -> null
                }
                socialRepo.finishOnlineMatch(online.id, hostCrowns, guestCrowns, winnerUid)
            }
            playerRepo.recordBattleResult(profile, didWin, isDraw, result.playerCrowns, isRanked)
                .onSuccess { summary -> _lastBattleReward.value = summary }
        }
    }

    fun exitBattle() {
        activeOnlinePlaysJob?.cancel()
        activeOnlineMatch = null
        _isInBattle.value = false
    }

    // --- Progression & Economy ---

    fun swapCardIntoDeck(newCardId: String, replaceCardId: String) {
        val profile = (playerState.value as? UiState.Success)?.data ?: return
        if (newCardId in profile.deck) return
        val updated = profile.deck.map { if (it == replaceCardId) newCardId else it }
        viewModelScope.launch {
            playerRepo.updateDeck(updated)
                .onSuccess { _feedbackMessage.value = "Mazo actualizado" }
                .onFailure { _feedbackMessage.value = it.message }
        }
    }

    fun upgradeCard(cardId: String) {
        val profile = (playerState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            playerRepo.upgradeCard(profile, cardId)
                .onSuccess { _feedbackMessage.value = "¡${CardCatalog.get(cardId).nameEs} mejorada!" }
                .onFailure { _feedbackMessage.value = it.message }
        }
    }

    fun claimDailyReward() {
        val profile = (playerState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            playerRepo.claimDailyReward(profile)
                .onSuccess { (gold, gems) -> _feedbackMessage.value = "¡Recompensa diaria: +$gold Oro, +$gems Gemas!" }
                .onFailure { _feedbackMessage.value = it.message }
        }
    }

    fun startChestUnlock(chestId: String) {
        val profile = (playerState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            playerRepo.startChestUnlock(profile, chestId)
                .onFailure { _feedbackMessage.value = it.message }
        }
    }

    fun openChest(chestId: String, useGems: Boolean) {
        val profile = (playerState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            playerRepo.openChestSlot(profile, chestId, useGems)
                .onSuccess { _lastChestReward.value = it }
                .onFailure { _feedbackMessage.value = it.message }
        }
    }

    fun buyChest(rarity: ChestRarity) {
        val profile = (playerState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            playerRepo.buyChestWithGems(profile, rarity)
                .onSuccess { _lastChestReward.value = it }
                .onFailure { _feedbackMessage.value = it.message }
        }
    }

    fun purchaseOffer(offer: ShopOffer) {
        val profile = (playerState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            playerRepo.purchaseShopOffer(
                profile,
                offer.id,
                offer.goldCost,
                offer.gemCost,
                offer.cardId,
                offer.cardQuantity,
                offer.goldReward
            ).onSuccess { summary ->
                _feedbackMessage.value = "Comprado: $summary"
            }.onFailure { _feedbackMessage.value = it.message }
        }
    }

    fun updateDisplayName(name: String) {
        viewModelScope.launch {
            playerRepo.updateDisplayName(name)
                .onSuccess { _feedbackMessage.value = "Nombre actualizado" }
                .onFailure { _feedbackMessage.value = it.message }
        }
    }

    // --- Clans & Social ---

    fun createClan(name: String, desc: String, minTrophies: Int, badgeColor: String) {
        val profile = (playerState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            socialRepo.createClan(profile, name, desc, minTrophies, badgeColor)
                .onSuccess { _feedbackMessage.value = "¡Clan creado!" }
                .onFailure { _feedbackMessage.value = it.message }
        }
    }

    fun joinClan(clan: Clan) {
        val profile = (playerState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            socialRepo.joinClan(profile, clan)
                .onSuccess { _feedbackMessage.value = "Te uniste a ${clan.name}" }
                .onFailure { _feedbackMessage.value = it.message }
        }
    }

    fun leaveClan(clan: Clan) {
        val profile = (playerState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            socialRepo.leaveClan(profile, clan)
                .onSuccess { _feedbackMessage.value = "Saliste del clan" }
                .onFailure { _feedbackMessage.value = it.message }
        }
    }

    fun sendClanChat(clan: Clan, text: String) {
        val profile = (playerState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            socialRepo.sendClanMessage(clan, profile.displayName, text)
                .onFailure { _feedbackMessage.value = it.message }
        }
    }

    fun sendFriendlyClanBattleInvite(clan: Clan) {
        val profile = (playerState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            socialRepo.findOrCreateOnlineMatch(profile, "friendly", null)
                .onSuccess { match ->
                    socialRepo.sendClanMessage(
                        clan = clan,
                        senderName = profile.displayName,
                        text = "¡Desafío de Batalla Amistosa 1c1! Toca para aceptar.",
                        messageType = "friendly_invite",
                        matchId = match.id
                    )
                    _waitingOnlineMatch.value = match
                    listenForMatchJoin(profile, match.id)
                }
                .onFailure { _feedbackMessage.value = it.message }
        }
    }

    fun sendFriendRequest(target: LeaderboardEntry) {
        val profile = (playerState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            socialRepo.sendFriendRequest(profile, target)
                .onSuccess { _feedbackMessage.value = "Solicitud enviada a ${target.displayName}" }
                .onFailure { _feedbackMessage.value = it.message }
        }
    }

    fun respondFriendRequest(request: FriendRequest, accept: Boolean) {
        viewModelScope.launch {
            socialRepo.respondFriendRequest(request, accept)
                .onSuccess { _feedbackMessage.value = if (accept) "¡Amigo añadido!" else "Solicitud rechazada" }
                .onFailure { _feedbackMessage.value = it.message }
        }
    }

    // --- Settings ---

    fun setSoundEffects(enabled: Boolean) = viewModelScope.launch { settingsRepo.setSoundEffects(enabled) }
    fun setHaptics(enabled: Boolean) = viewModelScope.launch { settingsRepo.setHapticsEnabled(enabled) }
    fun setShowGrid(enabled: Boolean) = viewModelScope.launch { settingsRepo.setShowArenaGrid(enabled) }
    fun setHighFps(enabled: Boolean) = viewModelScope.launch { settingsRepo.setHighFrameRate(enabled) }

    override fun onCleared() {
        super.onCleared()
        soundManager.release()
    }
}
