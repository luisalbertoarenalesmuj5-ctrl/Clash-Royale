package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.SportsKabaddi
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.LocalGuestProfileStore
import com.example.data.PlayerRepository
import com.example.data.SettingsRepository
import com.example.data.SocialMatchRepository
import com.example.data.UiState
import com.example.ui.AuthScreen
import com.example.ui.BattleScreen
import com.example.ui.CardsDeckTab
import com.example.ui.ChestRewardDialog
import com.example.ui.ClanSocialTab
import com.example.ui.HomeBattleTab
import com.example.ui.MainViewModel
import com.example.ui.MatchmakingSearchingDialog
import com.example.ui.ProfileTab
import com.example.ui.SettingsScreen
import com.example.ui.ShopTab
import com.example.ui.TopPlayerStatusBar
import com.example.ui.signOutUser
import com.example.ui.theme.BrightGold
import com.example.ui.theme.ClashRoyaleTheme
import com.example.ui.theme.RoyalNavy
import com.example.ui.theme.RoyalNavyCard
import com.example.ui.theme.RoyalNavyElevated
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

internal fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

private enum class MainTab(val labelEs: String, val icon: ImageVector, val testTag: String) {
    BATALLAR("Batallar", Icons.Default.SportsKabaddi, "nav_batallar"),
    CARTAS("Cartas", Icons.Default.Style, "nav_cartas"),
    TIENDA("Tienda", Icons.Default.ShoppingCart, "nav_tienda"),
    CLAN("Clan", Icons.Default.Groups, "nav_clan"),
    PERFIL("Perfil", Icons.Default.Person, "nav_perfil"),
    AJUSTES("Ajustes", Icons.Default.Settings, "nav_ajustes")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ClashRoyaleTheme {
                AppContent()
            }
        }
    }
}

@Composable
fun AppContent(auth: FirebaseAuth = Firebase.auth) {
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    var isGuestMode by remember { mutableStateOf(false) }
    val user = currentUser

    if (user == null && !isGuestMode) {
        AuthScreen(
            onAuthSuccess = { isGuestMode = false },
            onPlayAsGuest = { isGuestMode = true }
        )
    } else {
        val uid = user?.uid ?: "local_guest"
        val guestActive = user == null && isGuestMode
        key(uid) {
            AuthenticatedClashApp(
                currentUserId = uid,
                isGuestMode = guestActive,
                onExitGuestMode = { isGuestMode = false }
            )
        }
    }
}

@Composable
private fun AuthenticatedClashApp(
    currentUserId: String,
    isGuestMode: Boolean = false,
    onExitGuestMode: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val viewModel: MainViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) { "APPLICATION_KEY missing" }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                MainViewModel(
                    playerRepo = PlayerRepository(db),
                    socialRepo = SocialMatchRepository(db),
                    settingsRepo = SettingsRepository(app),
                    currentUserId = currentUserId,
                    guestStore = if (isGuestMode) LocalGuestProfileStore(app) else null
                )
            }
        }
    )

    val playerState by viewModel.playerState.collectAsStateWithLifecycle()
    val leaderboardState by viewModel.leaderboardState.collectAsStateWithLifecycle()
    val publicClansState by viewModel.publicClansState.collectAsStateWithLifecycle()
    val currentClan by viewModel.currentClanState.collectAsStateWithLifecycle()
    val clanMessages by viewModel.clanMessagesState.collectAsStateWithLifecycle()
    val friends by viewModel.friendsState.collectAsStateWithLifecycle()
    val friendRequests by viewModel.friendRequestsState.collectAsStateWithLifecycle()
    val settings by viewModel.settingsState.collectAsStateWithLifecycle()

    val isInBattle by viewModel.isInBattle.collectAsStateWithLifecycle()
    val battleState by viewModel.battleState.collectAsStateWithLifecycle()
    val waitingMatch by viewModel.waitingOnlineMatch.collectAsStateWithLifecycle()
    val lastBattleReward by viewModel.lastBattleReward.collectAsStateWithLifecycle()
    val lastChestReward by viewModel.lastChestReward.collectAsStateWithLifecycle()
    val feedback by viewModel.feedbackMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var selectedTabIdx by remember { mutableIntStateOf(0) }

    LaunchedEffect(feedback) {
        val msg = feedback
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    if (isInBattle) {
        BattleScreen(
            battleState = battleState,
            showGridOverlay = settings.showArenaGrid,
            hapticsEnabled = settings.hapticsEnabled,
            rewardSummary = lastBattleReward,
            onSelectHandCard = viewModel.battleEngine::selectHandCard,
            onDeployAt = viewModel.battleEngine::deploySelectedCardAt,
            onTogglePause = viewModel.battleEngine::togglePause,
            onForfeit = viewModel.battleEngine::forfeitMatch,
            onExitBattle = viewModel::exitBattle
        )
        return
    }

    val tabs = MainTab.entries
    val selectedTab = tabs[selectedTabIdx]

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(RoyalNavy)
    ) {
        val useRail = maxWidth >= 700.dp

        Scaffold(
            containerColor = RoyalNavy,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = RoyalNavyCard,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        tabs.forEachIndexed { idx, tab ->
                            NavigationBarItem(
                                selected = selectedTabIdx == idx,
                                onClick = { selectedTabIdx = idx },
                                icon = { Icon(tab.icon, contentDescription = tab.labelEs) },
                                label = { Text(tab.labelEs, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = BrightGold,
                                    selectedTextColor = BrightGold,
                                    indicatorColor = RoyalNavyElevated,
                                    unselectedIconColor = Color(0xFF94A3B8),
                                    unselectedTextColor = Color(0xFF94A3B8)
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .statusBarsPadding()
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = RoyalNavyCard,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        tabs.forEachIndexed { idx, tab ->
                            NavigationRailItem(
                                selected = selectedTabIdx == idx,
                                onClick = { selectedTabIdx = idx },
                                icon = { Icon(tab.icon, contentDescription = tab.labelEs) },
                                label = { Text(tab.labelEs) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (val ui = playerState) {
                        is UiState.Loading -> {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = BrightGold)
                            }
                        }
                        is UiState.Error -> {
                            Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                                Text("Error cargando perfil: ${ui.message}", color = Color(0xFFFCA5A5))
                            }
                        }
                        is UiState.Success -> {
                            val profile = ui.data
                            androidx.compose.foundation.layout.Column(modifier = Modifier.fillMaxSize()) {
                                TopPlayerStatusBar(profile = profile)
                                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                                    when (selectedTab) {
                                        MainTab.BATALLAR -> HomeBattleTab(
                                            profile = profile,
                                            onBattleOnline = { viewModel.startOnlineMatchmaking("ranked") },
                                            onBattleSmartAi = viewModel::startPracticeBattle,
                                            onClaimDailyReward = viewModel::claimDailyReward,
                                            onStartChestUnlock = viewModel::startChestUnlock,
                                            onOpenChest = viewModel::openChest
                                        )
                                        MainTab.CARTAS -> CardsDeckTab(
                                            profile = profile,
                                            onUpgradeCard = viewModel::upgradeCard,
                                            onSwapCard = viewModel::swapCardIntoDeck
                                        )
                                        MainTab.TIENDA -> ShopTab(
                                            profile = profile,
                                            onBuyOffer = viewModel::purchaseOffer,
                                            onBuyChest = viewModel::buyChest
                                        )
                                        MainTab.CLAN -> ClanSocialTab(
                                            profile = profile,
                                            currentClan = currentClan,
                                            clanMessages = clanMessages,
                                            publicClansState = publicClansState,
                                            friends = friends,
                                            friendRequests = friendRequests,
                                            leaderboardState = leaderboardState,
                                            onCreateClan = viewModel::createClan,
                                            onJoinClan = viewModel::joinClan,
                                            onLeaveClan = viewModel::leaveClan,
                                            onSendClanChat = viewModel::sendClanChat,
                                            onSendFriendlyInvite = viewModel::sendFriendlyClanBattleInvite,
                                            onJoinFriendlyMatch = viewModel::joinClanOrFriendMatch,
                                            onSendFriendRequest = viewModel::sendFriendRequest,
                                            onRespondFriendRequest = viewModel::respondFriendRequest,
                                            onChallengeFriend = { friendUid ->
                                                viewModel.startOnlineMatchmaking("friendly", friendUid)
                                            },
                                            isGuestMode = isGuestMode,
                                            onSignInRequest = onExitGuestMode
                                        )
                                        MainTab.PERFIL -> ProfileTab(
                                            profile = profile,
                                            onUpdateName = viewModel::updateDisplayName,
                                            onOpenSettings = { selectedTabIdx = MainTab.AJUSTES.ordinal }
                                        )
                                        MainTab.AJUSTES -> SettingsScreen(
                                            settings = settings,
                                            onToggleSound = viewModel::setSoundEffects,
                                            onToggleHaptics = viewModel::setHaptics,
                                            onToggleGrid = viewModel::setShowGrid,
                                            onToggleFps = viewModel::setHighFps,
                                            onBack = { selectedTabIdx = MainTab.BATALLAR.ordinal },
                                            onSignOut = {
                                                if (isGuestMode) onExitGuestMode()
                                                else signOutUser(credentialManager, scope)
                                            },
                                            isGuestMode = isGuestMode
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val chestReward = lastChestReward
    if (chestReward != null) {
        ChestRewardDialog(reward = chestReward, onDismiss = viewModel::clearChestReward)
    }

    val matchWaiting = waitingMatch
    if (matchWaiting != null) {
        MatchmakingSearchingDialog(
            match = matchWaiting,
            onPlaySmartAiNow = viewModel::cancelOnlineSearchAndPlaySmartAi,
            onCancel = viewModel::cancelOnlineSearch
        )
    }
}
