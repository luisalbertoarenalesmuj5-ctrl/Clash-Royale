package com.example.ui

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SportsKabaddi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.UiState
import com.example.model.Clan
import com.example.model.ClanMessage
import com.example.model.FriendEntry
import com.example.model.FriendRequest
import com.example.model.LeaderboardEntry
import com.example.model.PlayerProfile
import com.example.ui.theme.BrightGold
import com.example.ui.theme.CrimsonRival
import com.example.ui.theme.EmeraldVictory
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.RoyalCobalt
import com.example.ui.theme.RoyalNavyCard
import com.example.ui.theme.RoyalNavyElevated
import com.example.ui.theme.SkyAzure

@Composable
fun ClanSocialTab(
    profile: PlayerProfile,
    currentClan: Clan?,
    clanMessages: List<ClanMessage>,
    publicClansState: UiState<List<Clan>>,
    friends: List<FriendEntry>,
    friendRequests: List<FriendRequest>,
    leaderboardState: UiState<List<LeaderboardEntry>>,
    onCreateClan: (name: String, desc: String, minTrophies: Int, badgeColor: String) -> Unit,
    onJoinClan: (Clan) -> Unit,
    onLeaveClan: (Clan) -> Unit,
    onSendClanChat: (Clan, String) -> Unit,
    onSendFriendlyInvite: (Clan) -> Unit,
    onJoinFriendlyMatch: (String) -> Unit,
    onSendFriendRequest: (LeaderboardEntry) -> Unit,
    onRespondFriendRequest: (FriendRequest, Boolean) -> Unit,
    onChallengeFriend: (String) -> Unit,
    isGuestMode: Boolean = false,
    onSignInRequest: () -> Unit = {}
) {
    if (isGuestMode) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Card(
                colors = CardDefaults.cardColors(containerColor = RoyalNavyCard),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.5.dp, ImperialGold.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Default.Groups, contentDescription = null, tint = BrightGold, modifier = Modifier.size(48.dp))
                    Text("Clanes, Amigos y Ranking", style = MaterialTheme.typography.headlineMedium, color = BrightGold)
                    Text(
                        "Estás jugando sin cuenta. Inicia sesión con Google para unirte a clanes, chatear, retar amigos y aparecer en la clasificación global.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = onSignInRequest,
                        colors = ButtonDefaults.buttonColors(containerColor = ImperialGold, contentColor = Color(0xFF1F1300)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        Text("Iniciar sesión con Google", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        return
    }

    var selectedSubTab by remember { mutableIntStateOf(0) }
    val subTabs = listOf("Mi Clan", "Amigos", "Ranking")

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(
            selectedTabIndex = selectedSubTab,
            containerColor = RoyalNavyCard,
            contentColor = BrightGold
        ) {
            subTabs.forEachIndexed { idx, label ->
                Tab(
                    selected = selectedSubTab == idx,
                    onClick = { selectedSubTab = idx },
                    text = { Text(label, fontWeight = FontWeight.Bold) },
                    modifier = Modifier.testTag("social_tab_$idx")
                )
            }
        }

        when (selectedSubTab) {
            0 -> ClanSection(
                profile = profile,
                currentClan = currentClan,
                messages = clanMessages,
                publicClansState = publicClansState,
                onCreateClan = onCreateClan,
                onJoinClan = onJoinClan,
                onLeaveClan = onLeaveClan,
                onSendChat = onSendClanChat,
                onSendFriendlyInvite = onSendFriendlyInvite,
                onJoinFriendlyMatch = onJoinFriendlyMatch
            )
            1 -> FriendsSection(
                profile = profile,
                friends = friends,
                friendRequests = friendRequests,
                leaderboardState = leaderboardState,
                onSendFriendRequest = onSendFriendRequest,
                onRespondFriendRequest = onRespondFriendRequest,
                onChallengeFriend = onChallengeFriend
            )
            else -> LeaderboardSection(
                profile = profile,
                leaderboardState = leaderboardState,
                onSendFriendRequest = onSendFriendRequest
            )
        }
    }
}

@Composable
private fun ClanSection(
    profile: PlayerProfile,
    currentClan: Clan?,
    messages: List<ClanMessage>,
    publicClansState: UiState<List<Clan>>,
    onCreateClan: (String, String, Int, String) -> Unit,
    onJoinClan: (Clan) -> Unit,
    onLeaveClan: (Clan) -> Unit,
    onSendChat: (Clan, String) -> Unit,
    onSendFriendlyInvite: (Clan) -> Unit,
    onJoinFriendlyMatch: (String) -> Unit
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var chatDraft by remember { mutableStateOf("") }

    if (currentClan != null) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Clan Header Card
            Card(
                colors = CardDefaults.cardColors(containerColor = RoyalNavyCard),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, ImperialGold.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Shield, contentDescription = null, tint = BrightGold, modifier = Modifier.size(30.dp))
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(currentClan.name, style = MaterialTheme.typography.titleLarge, color = BrightGold)
                                Text("${currentClan.tag} · ${currentClan.memberCount}/50 Miembros · ${currentClan.totalTrophies} Trofeos", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        IconButton(onClick = { onLeaveClan(currentClan) }) {
                            Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Salir del clan", tint = CrimsonRival)
                        }
                    }
                    if (currentClan.description.isNotBlank()) {
                        Text(currentClan.description, style = MaterialTheme.typography.bodySmall, color = Color.White)
                    }
                    Button(
                        onClick = { onSendFriendlyInvite(currentClan) },
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalCobalt, contentColor = Color.White),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("clan_friendly_battle_button")
                    ) {
                        Icon(Icons.Default.SportsKabaddi, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Lanzar Batalla Amistosa al Clan")
                    }
                }
            }

            // Real-time Clan Chat List
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(RoyalNavyElevated.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (messages.isEmpty()) {
                    item {
                        Text(
                            "¡Sé el primero en saludar a tu clan!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                items(messages, key = { it.id }) { msg ->
                    val isMine = msg.senderUid == profile.userId
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (msg.messageType == "friendly_invite") Color(0xFF1E3A8A) else if (isMine) RoyalNavyCard else Color(0xFF1E293B)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(msg.senderName, style = MaterialTheme.typography.labelLarge, color = BrightGold)
                            Text(msg.text, style = MaterialTheme.typography.bodyMedium, color = Color.White)
                            if (msg.messageType == "friendly_invite" && !msg.matchId.isNullOrBlank() && !isMine) {
                                Spacer(Modifier.height(6.dp))
                                Button(
                                    onClick = { onJoinFriendlyMatch(msg.matchId) },
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldVictory, contentColor = Color(0xFF042F1E))
                                ) {
                                    Text("Aceptar Batalla")
                                }
                            }
                        }
                    }
                }
            }

            // Chat Input
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = chatDraft,
                    onValueChange = { if (it.length <= 240) chatDraft = it },
                    placeholder = { Text("Escribe en el chat del clan...") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("clan_chat_input")
                )
                Button(
                    onClick = {
                        if (chatDraft.isNotBlank()) {
                            onSendChat(currentClan, chatDraft)
                            chatDraft = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ImperialGold, contentColor = Color(0xFF1F1300)),
                    modifier = Modifier
                        .height(54.dp)
                        .testTag("send_clan_chat_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Enviar mensaje")
                }
            }
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = { showCreateDialog = true },
                colors = ButtonDefaults.buttonColors(containerColor = ImperialGold, contentColor = Color(0xFF1F1300)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("open_create_clan_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Crear Nuevo Clan", fontWeight = FontWeight.Bold)
            }

            Text("Clanes Públicos", style = MaterialTheme.typography.titleLarge)

            when (publicClansState) {
                is UiState.Loading -> Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = ImperialGold)
                }
                is UiState.Error -> Text(publicClansState.message, color = CrimsonRival)
                is UiState.Success -> {
                    if (publicClansState.data.isEmpty()) {
                        Text("No hay clanes aún. ¡Crea el primer clan del reino!", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(publicClansState.data, key = { it.id }) { clan ->
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = RoyalNavyCard),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(clan.name, style = MaterialTheme.typography.titleMedium, color = BrightGold)
                                            Text("${clan.tag} · ${clan.memberCount}/50 · ${clan.totalTrophies} Trofeos", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Button(
                                            onClick = { onJoinClan(clan) },
                                            colors = ButtonDefaults.buttonColors(containerColor = RoyalCobalt)
                                        ) {
                                            Text("Unirse")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        var name by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            containerColor = RoyalNavyCard,
            title = { Text("Crear Clan", color = BrightGold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { if (it.length <= 30) name = it },
                        label = { Text("Nombre del Clan") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("clan_name_input")
                    )
                    OutlinedTextField(
                        value = desc,
                        onValueChange = { if (it.length <= 160) desc = it },
                        label = { Text("Descripción") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateClan(name, desc, 0, "#2563EB")
                        showCreateDialog = false
                    },
                    enabled = name.trim().length >= 2,
                    colors = ButtonDefaults.buttonColors(containerColor = ImperialGold, contentColor = Color(0xFF1F1300)),
                    modifier = Modifier.testTag("confirm_create_clan_button")
                ) {
                    Text("Crear")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showCreateDialog = false }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun FriendsSection(
    profile: PlayerProfile,
    friends: List<FriendEntry>,
    friendRequests: List<FriendRequest>,
    leaderboardState: UiState<List<LeaderboardEntry>>,
    onSendFriendRequest: (LeaderboardEntry) -> Unit,
    onRespondFriendRequest: (FriendRequest, Boolean) -> Unit,
    onChallengeFriend: (String) -> Unit
) {
    val incomingPending = friendRequests.filter { it.toUid == profile.userId && it.status == "pending" }
    val players = (leaderboardState as? UiState.Success)?.data.orEmpty()
        .filter { it.userId != profile.userId && friends.none { f -> f.friendUid == it.userId } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (incomingPending.isNotEmpty()) {
            item { Text("Solicitudes Pendientes", style = MaterialTheme.typography.titleMedium, color = BrightGold) }
            items(incomingPending, key = { it.id }) { req ->
                Card(colors = CardDefaults.cardColors(containerColor = RoyalNavyElevated)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(req.fromName, fontWeight = FontWeight.Bold, color = Color.White)
                            Text("${req.fromTag} · ${req.fromTrophies} Trofeos", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Row {
                            IconButton(onClick = { onRespondFriendRequest(req, true) }) {
                                Icon(Icons.Default.Check, contentDescription = "Aceptar", tint = EmeraldVictory)
                            }
                            IconButton(onClick = { onRespondFriendRequest(req, false) }) {
                                Icon(Icons.Default.Close, contentDescription = "Rechazar", tint = CrimsonRival)
                            }
                        }
                    }
                }
            }
        }

        item { Text("Mis Amigos (${friends.size})", style = MaterialTheme.typography.titleLarge) }
        if (friends.isEmpty()) {
            item {
                Text("Aún no tienes amigos agregados. Envía una solicitud abajo.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            items(friends, key = { it.friendUid }) { friend ->
                Card(colors = CardDefaults.cardColors(containerColor = RoyalNavyCard)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(friend.displayName, fontWeight = FontWeight.Bold, color = Color.White)
                            Text("${friend.playerTag} · ${friend.trophies} Trofeos", style = MaterialTheme.typography.bodySmall, color = BrightGold)
                        }
                        Button(
                            onClick = { onChallengeFriend(friend.friendUid) },
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalCobalt)
                        ) {
                            Icon(Icons.Default.SportsKabaddi, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Retar")
                        }
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(6.dp))
            Text("Descubrir Jugadores", style = MaterialTheme.typography.titleMedium, color = SkyAzure)
        }
        items(players.take(15), key = { it.userId }) { entry ->
            Card(colors = CardDefaults.cardColors(containerColor = RoyalNavyCard)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(entry.displayName, fontWeight = FontWeight.Bold, color = Color.White)
                        Text("${entry.playerTag} · ${entry.trophies} Trofeos", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    OutlinedButton(onClick = { onSendFriendRequest(entry) }) {
                        Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Agregar")
                    }
                }
            }
        }
    }
}

@Composable
private fun LeaderboardSection(
    profile: PlayerProfile,
    leaderboardState: UiState<List<LeaderboardEntry>>,
    onSendFriendRequest: (LeaderboardEntry) -> Unit
) {
    when (leaderboardState) {
        is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = ImperialGold)
        }
        is UiState.Error -> Box(Modifier.fillMaxSize().padding(16.dp)) {
            Text(leaderboardState.message, color = CrimsonRival)
        }
        is UiState.Success -> {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = BrightGold)
                        Spacer(Modifier.width(8.dp))
                        Text("Clasificación Global", style = MaterialTheme.typography.titleLarge)
                    }
                }
                itemsIndexed(leaderboardState.data, key = { _, e -> e.userId }) { idx, entry ->
                    val isMe = entry.userId == profile.userId
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (isMe) RoyalCobalt.copy(alpha = 0.35f) else RoyalNavyCard
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .background(if (idx < 3) BrightGold else RoyalNavyElevated, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("${idx + 1}", style = MaterialTheme.typography.labelLarge, color = if (idx < 3) Color.Black else Color.White)
                                }
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(entry.displayName, fontWeight = FontWeight.Bold, color = Color.White)
                                    Text(
                                        text = "${entry.clanName ?: "Sin Clan"} · Nv.${entry.kingLevel} · ${entry.wins} Victorias",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = BrightGold, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("${entry.trophies}", fontWeight = FontWeight.Bold, color = BrightGold)
                                if (!isMe) {
                                    IconButton(onClick = { onSendFriendRequest(entry) }) {
                                        Icon(Icons.Default.PersonAdd, contentDescription = "Agregar amigo", tint = SkyAzure)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
