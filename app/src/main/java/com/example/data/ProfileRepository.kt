package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.KillerPerk
import com.example.model.KillerType
import com.example.model.PlayerProfile
import com.example.model.Role
import com.example.model.SurvivorCharacter
import com.example.model.SurvivorPerk
import com.example.model.TrialMap
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "fog_by_dawn_prefs")

class ProfileRepository(private val context: Context) {

    private object Keys {
        val BLOODPOINTS = intPreferencesKey("bloodpoints")
        val ROLE = stringPreferencesKey("selected_role")
        val SURVIVOR = stringPreferencesKey("selected_survivor")
        val KILLER = stringPreferencesKey("selected_killer")
        val MAP = stringPreferencesKey("selected_map")
        val UNLOCKED_SURV_PERKS = stringPreferencesKey("unlocked_surv_perks")
        val UNLOCKED_KILL_PERKS = stringPreferencesKey("unlocked_kill_perks")
        val EQUIPPED_SURV_PERKS = stringPreferencesKey("equipped_surv_perks")
        val EQUIPPED_KILL_PERKS = stringPreferencesKey("equipped_kill_perks")
        val TRIALS_PLAYED = intPreferencesKey("trials_played")
        val ESCAPES = intPreferencesKey("escapes")
        val SACRIFICES = intPreferencesKey("sacrifices")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
    }

    val profileFlow: Flow<PlayerProfile> = context.dataStore.data.map { prefs ->
        val defaultSurv = setOf(SurvivorPerk.SPRINT_BURST, SurvivorPerk.SELF_CARE)
        val defaultKill = setOf(KillerPerk.BRUTAL_STRENGTH, KillerPerk.DISCORDANCE)

        PlayerProfile(
            bloodpoints = prefs[Keys.BLOODPOINTS] ?: 15000,
            selectedRole = prefs[Keys.ROLE]?.let { runCatching { Role.valueOf(it) }.getOrNull() } ?: Role.SURVIVOR,
            selectedSurvivor = prefs[Keys.SURVIVOR]?.let { runCatching { SurvivorCharacter.valueOf(it) }.getOrNull() } ?: SurvivorCharacter.DWIGHT,
            selectedKiller = prefs[Keys.KILLER]?.let { runCatching { KillerType.valueOf(it) }.getOrNull() } ?: KillerType.TRAPPER,
            selectedMap = prefs[Keys.MAP]?.let { runCatching { TrialMap.valueOf(it) }.getOrNull() } ?: TrialMap.MACMILLAN,
            unlockedSurvivorPerks = parseEnumSet(prefs[Keys.UNLOCKED_SURV_PERKS], defaultSurv),
            unlockedKillerPerks = parseEnumSet(prefs[Keys.UNLOCKED_KILL_PERKS], defaultKill),
            equippedSurvivorPerks = parseEnumList(prefs[Keys.EQUIPPED_SURV_PERKS], defaultSurv.toList()),
            equippedKillerPerks = parseEnumList(prefs[Keys.EQUIPPED_KILL_PERKS], defaultKill.toList()),
            trialsPlayed = prefs[Keys.TRIALS_PLAYED] ?: 0,
            escapes = prefs[Keys.ESCAPES] ?: 0,
            sacrifices = prefs[Keys.SACRIFICES] ?: 0,
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true
        )
    }

    suspend fun updateSelection(
        role: Role? = null,
        survivor: SurvivorCharacter? = null,
        killer: KillerType? = null,
        map: TrialMap? = null
    ) {
        context.dataStore.edit { prefs ->
            role?.let { prefs[Keys.ROLE] = it.name }
            survivor?.let { prefs[Keys.SURVIVOR] = it.name }
            killer?.let { prefs[Keys.KILLER] = it.name }
            map?.let { prefs[Keys.MAP] = it.name }
        }
    }

    suspend fun unlockSurvivorPerk(perk: SurvivorPerk): Boolean {
        var success = false
        context.dataStore.edit { prefs ->
            val currentBp = prefs[Keys.BLOODPOINTS] ?: 15000
            val unlocked = parseEnumSet(
                prefs[Keys.UNLOCKED_SURV_PERKS],
                setOf(SurvivorPerk.SPRINT_BURST, SurvivorPerk.SELF_CARE)
            ).toMutableSet()
            if (!unlocked.contains(perk) && currentBp >= perk.costBp) {
                prefs[Keys.BLOODPOINTS] = currentBp - perk.costBp
                unlocked.add(perk)
                prefs[Keys.UNLOCKED_SURV_PERKS] = unlocked.joinToString(",") { it.name }
                val equipped = parseEnumList(
                    prefs[Keys.EQUIPPED_SURV_PERKS],
                    listOf(SurvivorPerk.SPRINT_BURST, SurvivorPerk.SELF_CARE)
                ).toMutableList()
                if (equipped.size < 4 && !equipped.contains(perk)) {
                    equipped.add(perk)
                    prefs[Keys.EQUIPPED_SURV_PERKS] = equipped.joinToString(",") { it.name }
                }
                success = true
            }
        }
        return success
    }

    suspend fun unlockKillerPerk(perk: KillerPerk): Boolean {
        var success = false
        context.dataStore.edit { prefs ->
            val currentBp = prefs[Keys.BLOODPOINTS] ?: 15000
            val unlocked = parseEnumSet(
                prefs[Keys.UNLOCKED_KILL_PERKS],
                setOf(KillerPerk.BRUTAL_STRENGTH, KillerPerk.DISCORDANCE)
            ).toMutableSet()
            if (!unlocked.contains(perk) && currentBp >= perk.costBp) {
                prefs[Keys.BLOODPOINTS] = currentBp - perk.costBp
                unlocked.add(perk)
                prefs[Keys.UNLOCKED_KILL_PERKS] = unlocked.joinToString(",") { it.name }
                val equipped = parseEnumList(
                    prefs[Keys.EQUIPPED_KILL_PERKS],
                    listOf(KillerPerk.BRUTAL_STRENGTH, KillerPerk.DISCORDANCE)
                ).toMutableList()
                if (equipped.size < 4 && !equipped.contains(perk)) {
                    equipped.add(perk)
                    prefs[Keys.EQUIPPED_KILL_PERKS] = equipped.joinToString(",") { it.name }
                }
                success = true
            }
        }
        return success
    }

    suspend fun toggleEquipSurvivorPerk(perk: SurvivorPerk) {
        context.dataStore.edit { prefs ->
            val equipped = parseEnumList(
                prefs[Keys.EQUIPPED_SURV_PERKS],
                listOf(SurvivorPerk.SPRINT_BURST, SurvivorPerk.SELF_CARE)
            ).toMutableList()
            if (equipped.contains(perk)) {
                equipped.remove(perk)
            } else if (equipped.size < 4) {
                equipped.add(perk)
            } else {
                equipped.removeAt(0)
                equipped.add(perk)
            }
            prefs[Keys.EQUIPPED_SURV_PERKS] = equipped.joinToString(",") { it.name }
        }
    }

    suspend fun toggleEquipKillerPerk(perk: KillerPerk) {
        context.dataStore.edit { prefs ->
            val equipped = parseEnumList(
                prefs[Keys.EQUIPPED_KILL_PERKS],
                listOf(KillerPerk.BRUTAL_STRENGTH, KillerPerk.DISCORDANCE)
            ).toMutableList()
            if (equipped.contains(perk)) {
                equipped.remove(perk)
            } else if (equipped.size < 4) {
                equipped.add(perk)
            } else {
                equipped.removeAt(0)
                equipped.add(perk)
            }
            prefs[Keys.EQUIPPED_KILL_PERKS] = equipped.joinToString(",") { it.name }
        }
    }

    suspend fun recordMatchResult(bpEarned: Int, escapedAsSurv: Boolean, sacrificesAsKiller: Int) {
        context.dataStore.edit { prefs ->
            val currentBp = prefs[Keys.BLOODPOINTS] ?: 15000
            prefs[Keys.BLOODPOINTS] = currentBp + bpEarned
            prefs[Keys.TRIALS_PLAYED] = (prefs[Keys.TRIALS_PLAYED] ?: 0) + 1
            if (escapedAsSurv) {
                prefs[Keys.ESCAPES] = (prefs[Keys.ESCAPES] ?: 0) + 1
            }
            if (sacrificesAsKiller > 0) {
                prefs[Keys.SACRIFICES] = (prefs[Keys.SACRIFICES] ?: 0) + sacrificesAsKiller
            }
        }
    }

    suspend fun setAudioSettings(soundEnabled: Boolean, hapticsEnabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SOUND_ENABLED] = soundEnabled
            prefs[Keys.HAPTICS_ENABLED] = hapticsEnabled
        }
    }

    private inline fun <reified T : Enum<T>> parseEnumSet(raw: String?, fallback: Set<T>): Set<T> {
        if (raw.isNullOrBlank()) return fallback
        return raw.split(",").mapNotNull { token ->
            runCatching { enumValueOf<T>(token.trim()) }.getOrNull()
        }.toSet().ifEmpty { fallback }
    }

    private inline fun <reified T : Enum<T>> parseEnumList(raw: String?, fallback: List<T>): List<T> {
        if (raw == null) return fallback
        if (raw.isBlank()) return emptyList()
        return raw.split(",").mapNotNull { token ->
            runCatching { enumValueOf<T>(token.trim()) }.getOrNull()
        }
    }
}
