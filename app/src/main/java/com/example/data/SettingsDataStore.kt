package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.CardCatalog
import com.example.model.ChestRarity
import com.example.model.ChestSlot
import com.example.model.PlayerProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.settingsDataStore by preferencesDataStore(name = "clash_royale_settings")

data class GameSettings(
    val soundEffects: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val showArenaGrid: Boolean = true,
    val highFrameRate: Boolean = true
)

class SettingsRepository(private val context: Context) {
    private val keySound = booleanPreferencesKey("sound_effects")
    private val keyHaptics = booleanPreferencesKey("haptics_enabled")
    private val keyGrid = booleanPreferencesKey("show_arena_grid")
    private val keyFps = booleanPreferencesKey("high_fps")

    val settingsFlow: Flow<GameSettings> = context.settingsDataStore.data.map { prefs ->
        GameSettings(
            soundEffects = prefs[keySound] ?: true,
            hapticsEnabled = prefs[keyHaptics] ?: true,
            showArenaGrid = prefs[keyGrid] ?: true,
            highFrameRate = prefs[keyFps] ?: true
        )
    }

    suspend fun setSoundEffects(enabled: Boolean) {
        context.settingsDataStore.edit { it[keySound] = enabled }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[keyHaptics] = enabled }
    }

    suspend fun setShowArenaGrid(enabled: Boolean) {
        context.settingsDataStore.edit { it[keyGrid] = enabled }
    }

    suspend fun setHighFrameRate(enabled: Boolean) {
        context.settingsDataStore.edit { it[keyFps] = enabled }
    }
}

class LocalGuestProfileStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("clash_guest_profile", Context.MODE_PRIVATE)

    fun loadProfile(): PlayerProfile {
        val raw = prefs.getString("profile_json", null)
        if (!raw.isNullOrBlank()) {
            try {
                return decodeProfile(JSONObject(raw))
            } catch (_: Exception) {
                // Fall back to fresh guest profile
            }
        }
        return defaultGuestProfile().also { saveProfile(it) }
    }

    fun saveProfile(profile: PlayerProfile) {
        val json = JSONObject().apply {
            put("displayName", profile.displayName)
            put("playerTag", profile.playerTag)
            put("trophies", profile.trophies)
            put("bestTrophies", profile.bestTrophies)
            put("gold", profile.gold)
            put("gems", profile.gems)
            put("xp", profile.xp)
            put("kingLevel", profile.kingLevel)
            put("wins", profile.wins)
            put("losses", profile.losses)
            put("threeCrownWins", profile.threeCrownWins)
            put("dailyStreak", profile.dailyStreak)
            put("lastDailyClaimEpochMs", profile.lastDailyClaimEpochMs)
            put("deck", JSONArray(profile.deck))
            put("cardLevels", JSONObject(profile.cardLevels.mapValues { it.value }))
            put("cardCounts", JSONObject(profile.cardCounts.mapValues { it.value }))
            val chestsJson = JSONArray()
            profile.chestSlots.forEach { slot ->
                chestsJson.put(JSONObject(slot))
            }
            put("chestSlots", chestsJson)
        }
        prefs.edit().putString("profile_json", json.toString()).apply()
    }

    private fun defaultGuestProfile(): PlayerProfile {
        val welcomeChest = ChestSlot(
            id = "chest_guest_welcome",
            rarity = ChestRarity.GOLDEN.name,
            unlockAtEpochMs = 0L,
            status = "READY"
        ).toMap()
        return PlayerProfile(
            id = "local_guest",
            userId = "local_guest",
            displayName = "Invitado Real",
            playerTag = "#CRGUEST",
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
            chestSlots = listOf(welcomeChest),
            dailyStreak = 0L,
            lastDailyClaimEpochMs = 0L
        )
    }

    private fun decodeProfile(obj: JSONObject): PlayerProfile {
        val deckArr = obj.optJSONArray("deck")
        val deck = if (deckArr != null && deckArr.length() == 8) {
            List(deckArr.length()) { idx -> deckArr.getString(idx) }
        } else CardCatalog.defaultDeck

        val levelsObj = obj.optJSONObject("cardLevels")
        val cardLevels = CardCatalog.defaultLevels.toMutableMap()
        levelsObj?.keys()?.forEach { k -> cardLevels[k] = levelsObj.optLong(k, 11L) }

        val countsObj = obj.optJSONObject("cardCounts")
        val cardCounts = CardCatalog.defaultCounts.toMutableMap()
        countsObj?.keys()?.forEach { k -> cardCounts[k] = countsObj.optLong(k, 5L) }

        val chestsArr = obj.optJSONArray("chestSlots")
        val chestSlots = mutableListOf<Map<String, Any>>()
        if (chestsArr != null) {
            for (i in 0 until chestsArr.length()) {
                val cObj = chestsArr.optJSONObject(i) ?: continue
                chestSlots.add(
                    mapOf(
                        "id" to cObj.optString("id", "chest_$i"),
                        "rarity" to cObj.optString("rarity", ChestRarity.SILVER.name),
                        "unlockAtEpochMs" to cObj.optLong("unlockAtEpochMs", 0L),
                        "status" to cObj.optString("status", "LOCKED")
                    )
                )
            }
        }

        return PlayerProfile(
            id = "local_guest",
            userId = "local_guest",
            displayName = obj.optString("displayName", "Invitado Real"),
            playerTag = obj.optString("playerTag", "#CRGUEST"),
            trophies = obj.optLong("trophies", 350L),
            bestTrophies = obj.optLong("bestTrophies", 350L),
            gold = obj.optLong("gold", 1500L),
            gems = obj.optLong("gems", 150L),
            xp = obj.optLong("xp", 200L),
            kingLevel = obj.optLong("kingLevel", 11L),
            wins = obj.optLong("wins", 0L),
            losses = obj.optLong("losses", 0L),
            threeCrownWins = obj.optLong("threeCrownWins", 0L),
            deck = deck,
            cardLevels = cardLevels,
            cardCounts = cardCounts,
            chestSlots = chestSlots,
            dailyStreak = obj.optLong("dailyStreak", 0L),
            lastDailyClaimEpochMs = obj.optLong("lastDailyClaimEpochMs", 0L)
        )
    }
}
