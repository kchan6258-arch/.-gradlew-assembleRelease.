package com.example

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SoundEngine
import com.example.data.ProfileRepository
import com.example.engine.TrialEngine
import com.example.model.HealthState
import com.example.model.KillerPerk
import com.example.model.KillerType
import com.example.model.MatchSummary
import com.example.model.PlayerProfile
import com.example.model.Role
import com.example.model.SurvivorCharacter
import com.example.model.SurvivorPerk
import com.example.model.TrialHudState
import com.example.model.TrialInput
import com.example.model.TrialMap
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppScreen {
    LOBBY,
    LOADOUT,
    CODEX,
    TRIAL,
    SUMMARY
}

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = ProfileRepository(application.applicationContext)
    val soundEngine = SoundEngine(application.applicationContext)

    val profile: StateFlow<PlayerProfile> = repository.profileFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, PlayerProfile())

    private val _screen = MutableStateFlow(AppScreen.LOBBY)
    val screen: StateFlow<AppScreen> = _screen.asStateFlow()

    private val _hudState = MutableStateFlow(TrialHudState())
    val hudState: StateFlow<TrialHudState> = _hudState.asStateFlow()

    private val _matchSummary = MutableStateFlow<MatchSummary?>(null)
    val matchSummary: StateFlow<MatchSummary?> = _matchSummary.asStateFlow()

    var activeEngine: TrialEngine? = null
        private set

    // Mutable input buffer updated by Compose touch controls and drained at 60Hz
    private var moveX = 0f
    private var moveY = 0f
    private var isSprinting = false
    private var interactHeld = false
    private var powerHeld = false
    private var itemHeld = false
    private var secondaryClicked = false
    private var crouchClicked = false
    private var lockerClicked = false
    private var attackClicked = false
    private var skillCheckClicked = false

    init {
        viewModelScope.launch {
            profile.collect { p ->
                soundEngine.soundEnabled = p.soundEnabled
                soundEngine.hapticsEnabled = p.hapticsEnabled
            }
        }
    }

    fun selectRole(role: Role) = viewModelScope.launch { repository.updateSelection(role = role) }
    fun selectSurvivor(s: SurvivorCharacter) = viewModelScope.launch { repository.updateSelection(survivor = s) }
    fun selectKiller(k: KillerType) = viewModelScope.launch { repository.updateSelection(killer = k) }
    fun selectMap(m: TrialMap) = viewModelScope.launch { repository.updateSelection(map = m) }

    fun toggleSound() = viewModelScope.launch {
        val cur = profile.value
        repository.setAudioSettings(!cur.soundEnabled, cur.hapticsEnabled)
    }

    fun toggleHaptics() = viewModelScope.launch {
        val cur = profile.value
        repository.setAudioSettings(cur.soundEnabled, !cur.hapticsEnabled)
    }

    fun unlockSurvivorPerk(perk: SurvivorPerk) = viewModelScope.launch { repository.unlockSurvivorPerk(perk) }
    fun toggleSurvivorPerk(perk: SurvivorPerk) = viewModelScope.launch { repository.toggleEquipSurvivorPerk(perk) }
    fun unlockKillerPerk(perk: KillerPerk) = viewModelScope.launch { repository.unlockKillerPerk(perk) }
    fun toggleKillerPerk(perk: KillerPerk) = viewModelScope.launch { repository.toggleEquipKillerPerk(perk) }

    fun openLoadout() { _screen.value = AppScreen.LOADOUT }
    fun openCodex() { _screen.value = AppScreen.CODEX }
    fun returnToLobby() {
        activeEngine = null
        _screen.value = AppScreen.LOBBY
    }

    fun startTrial() {
        resetInputBuffers()
        val eng = TrialEngine(profile.value, soundEngine)
        activeEngine = eng
        _hudState.value = eng.buildHudState()
        _screen.value = AppScreen.TRIAL
    }

    fun stepSimulation(dtSec: Float) {
        val eng = activeEngine ?: return
        val input = TrialInput(
            moveX = moveX,
            moveY = moveY,
            isSprinting = isSprinting,
            interactHeld = interactHeld,
            secondaryActionClicked = secondaryClicked,
            powerHeld = powerHeld,
            crouchToggleClicked = crouchClicked,
            lockerClicked = lockerClicked,
            itemHeld = itemHeld,
            attackClicked = attackClicked,
            skillCheckClicked = skillCheckClicked
        )
        secondaryClicked = false
        crouchClicked = false
        lockerClicked = false
        attackClicked = false
        skillCheckClicked = false

        eng.update(dtSec, input)
        val hud = eng.buildHudState()
        _hudState.value = hud

        if (eng.trialEnded) {
            finishTrial(eng)
        }
    }

    fun setJoystick(dx: Float, dy: Float, sprint: Boolean) {
        moveX = dx
        moveY = dy
        isSprinting = sprint
    }

    fun setInteractHeld(held: Boolean) { interactHeld = held }
    fun setPowerHeld(held: Boolean) { powerHeld = held }
    fun setItemHeld(held: Boolean) { itemHeld = held }
    fun triggerSecondaryAction() { secondaryClicked = true }
    fun triggerCrouch() { crouchClicked = true }
    fun triggerLocker() { lockerClicked = true }
    fun triggerAttack() { attackClicked = true }
    fun triggerSkillCheck() { skillCheckClicked = true }

    fun setPaused(paused: Boolean) {
        activeEngine?.isPaused = paused
        activeEngine?.let { _hudState.value = it.buildHudState() }
    }

    fun abandonTrial() {
        val eng = activeEngine ?: run {
            _screen.value = AppScreen.LOBBY
            return
        }
        finishTrial(eng)
    }

    private fun finishTrial(eng: TrialEngine) {
        if (_screen.value != AppScreen.TRIAL) return
        val summary = eng.buildMatchSummary()
        _matchSummary.value = summary
        _screen.value = AppScreen.SUMMARY
        activeEngine = null

        val escapedAsSurv = eng.playerRole == Role.SURVIVOR &&
            eng.playerSurvivor()?.health == HealthState.ESCAPED
        val sacrificesAsKiller = if (eng.playerRole == Role.KILLER) summary.sacrificedCount else 0

        viewModelScope.launch {
            repository.recordMatchResult(
                bpEarned = summary.totalBpEarned,
                escapedAsSurv = escapedAsSurv,
                sacrificesAsKiller = sacrificesAsKiller
            )
        }
    }

    private fun resetInputBuffers() {
        moveX = 0f; moveY = 0f; isSprinting = false
        interactHeld = false; powerHeld = false; itemHeld = false
        secondaryClicked = false; crouchClicked = false
        lockerClicked = false; attackClicked = false; skillCheckClicked = false
    }
}
