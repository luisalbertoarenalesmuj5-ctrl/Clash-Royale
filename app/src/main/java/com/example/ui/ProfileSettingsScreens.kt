package com.example.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.GameSettings
import com.example.model.ArenaCatalog
import com.example.model.PlayerProfile
import com.example.ui.theme.BrightGold
import com.example.ui.theme.CrimsonRival
import com.example.ui.theme.EmeraldVictory
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.RoyalNavyCard
import com.example.ui.theme.RoyalNavyElevated
import com.example.ui.theme.SkyAzure

@Composable
fun ProfileTab(
    profile: PlayerProfile,
    onUpdateName: (String) -> Unit,
    onOpenSettings: () -> Unit
) {
    val arena = ArenaCatalog.arenaForTrophies(profile.trophies.toInt())
    var showRenameDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = RoyalNavyCard),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.5.dp, ImperialGold.copy(alpha = 0.4f), RoundedCornerShape(20.dp))
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Person, contentDescription = null, tint = BrightGold)
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(profile.displayName, style = MaterialTheme.typography.headlineMedium, color = Color.White)
                            Text("${profile.playerTag} · Torre del Rey Nv.${profile.kingLevel}", style = MaterialTheme.typography.bodySmall, color = SkyAzure)
                        }
                    }
                    Row {
                        IconButton(onClick = { showRenameDialog = true }, modifier = Modifier.testTag("edit_name_button")) {
                            Icon(Icons.Default.Edit, contentDescription = "Cambiar nombre", tint = BrightGold)
                        }
                        IconButton(onClick = onOpenSettings, modifier = Modifier.testTag("open_settings_button")) {
                            Icon(Icons.Default.Settings, contentDescription = "Ajustes", tint = Color.White)
                        }
                    }
                }
                Text("Arena Actual: ${arena.nameEs}", color = BrightGold, fontWeight = FontWeight.Bold)
                Text("Clan: ${profile.clanName ?: "Sin clan"}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Experiencia acumulada: ${profile.xp} XP", color = EmeraldVictory)
            }
        }

        // Combat Statistics Grid
        Text("Estadísticas de Combate", style = MaterialTheme.typography.titleLarge)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile("Trofeos", "${profile.trophies}", BrightGold, Modifier.weight(1f))
            StatTile("Récord", "${profile.bestTrophies}", SkyAzure, Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile("Victorias", "${profile.wins}", EmeraldVictory, Modifier.weight(1f))
            StatTile("3 Coronas", "${profile.threeCrownWins}", ImperialGold, Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile("Derrotas", "${profile.losses}", CrimsonRival, Modifier.weight(1f))
            val total = (profile.wins + profile.losses).coerceAtLeast(1L)
            StatTile("% Victoria", "${(profile.wins * 100 / total)}%", Color.White, Modifier.weight(1f))
        }

        OutlinedButton(
            onClick = onOpenSettings,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("profile_to_settings_button")
        ) {
            Icon(Icons.Default.Settings, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Abrir Ajustes y Cuenta")
        }
    }

    if (showRenameDialog) {
        var newName by remember { mutableStateOf(profile.displayName) }
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            containerColor = RoyalNavyCard,
            title = { Text("Cambiar Nombre", color = BrightGold) },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { if (it.length <= 24) newName = it },
                    label = { Text("Nombre de jugador") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateName(newName)
                        showRenameDialog = false
                    },
                    enabled = newName.trim().length >= 2,
                    colors = ButtonDefaults.buttonColors(containerColor = ImperialGold, contentColor = Color(0xFF1F1300))
                ) {
                    Text("Guardar")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showRenameDialog = false }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun StatTile(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Card(
        colors = CardDefaults.cardColors(containerColor = RoyalNavyElevated),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp), horizontalAlignment = Alignment.Start) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.headlineMedium, color = color)
        }
    }
}

@Composable
fun SettingsScreen(
    settings: GameSettings,
    onToggleSound: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onToggleGrid: (Boolean) -> Unit,
    onToggleFps: (Boolean) -> Unit,
    onBack: () -> Unit,
    onSignOut: () -> Unit,
    isGuestMode: Boolean = false
) {
    androidx.activity.compose.BackHandler(onBack = onBack)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("AJUSTES", style = MaterialTheme.typography.headlineMedium, color = BrightGold)
            OutlinedButton(onClick = onBack) { Text("Volver") }
        }

        SettingSwitchRow("Efectos de Sonido", "Cues sonoros de combate y coronas", settings.soundEffects, onToggleSound)
        SettingSwitchRow("Vibración Táctil", "Retroalimentación al desplegar cartas", settings.hapticsEnabled, onToggleHaptics)
        SettingSwitchRow("Cuadrícula de Despliegue", "Mostrar zona válida al elegir carta", settings.showArenaGrid, onToggleGrid)
        SettingSwitchRow("Gráficos Optimizados", "Simulación fluida de arena en tiempo real", settings.highFrameRate, onToggleFps)

        Card(
            colors = CardDefaults.cardColors(containerColor = RoyalNavyCard),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Shield, contentDescription = null, tint = SkyAzure)
                    Spacer(Modifier.width(8.dp))
                    Text("Aviso Legal de Contenido de Fans", style = MaterialTheme.typography.titleMedium, color = Color.White)
                }
                Text(
                    text = "Este material no es oficial y no está respaldado por Supercell. Para más información, consulta la Política de Contenido de Fans de Supercell en supercell.com/en/fan-content-policy/.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Button(
            onClick = onSignOut,
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isGuestMode) ImperialGold else CrimsonRival,
                contentColor = if (isGuestMode) Color(0xFF1F1300) else Color.White
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("sign_out_button")
        ) {
            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(
                if (isGuestMode) "Iniciar sesión con Google" else "Cerrar Sesión",
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = RoyalNavyElevated),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = Color.White)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}
