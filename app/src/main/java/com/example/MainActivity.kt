package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.CodexScreen
import com.example.ui.LoadoutScreen
import com.example.ui.LobbyScreen
import com.example.ui.MatchSummaryScreen
import com.example.ui.TrialCanvas
import com.example.ui.TrialHudOverlay
import com.example.ui.theme.FogByDawnTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FogByDawnTheme {
                FogByDawnApp()
            }
        }
    }
}

@Composable
fun FogByDawnApp(vm: MainViewModel = viewModel()) {
    val screen by vm.screen.collectAsStateWithLifecycle()
    val profile by vm.profile.collectAsStateWithLifecycle()
    val hudState by vm.hudState.collectAsStateWithLifecycle()
    val matchSummary by vm.matchSummary.collectAsStateWithLifecycle()

    when (screen) {
        AppScreen.LOBBY -> {
            LobbyScreen(
                profile = profile,
                onSelectRole = vm::selectRole,
                onSelectSurvivor = vm::selectSurvivor,
                onSelectKiller = vm::selectKiller,
                onSelectMap = vm::selectMap,
                onToggleSound = vm::toggleSound,
                onToggleHaptics = vm::toggleHaptics,
                onOpenLoadout = vm::openLoadout,
                onOpenCodex = vm::openCodex,
                onStartTrial = vm::startTrial
            )
        }
        AppScreen.LOADOUT -> {
            LoadoutScreen(
                profile = profile,
                onUnlockSurvivorPerk = vm::unlockSurvivorPerk,
                onToggleSurvivorPerk = vm::toggleSurvivorPerk,
                onUnlockKillerPerk = vm::unlockKillerPerk,
                onToggleKillerPerk = vm::toggleKillerPerk,
                onBack = vm::returnToLobby
            )
        }
        AppScreen.CODEX -> {
            CodexScreen(onBack = vm::returnToLobby)
        }
        AppScreen.TRIAL -> {
            val engine = vm.activeEngine
            if (engine != null) {
                BackHandler {
                    vm.setPaused(!hudState.isPaused)
                }
                var frameTick by remember { mutableLongStateOf(0L) }
                LaunchedEffect(engine) {
                    var lastNs = 0L
                    while (true) {
                        withFrameNanos { nowNs ->
                            if (lastNs != 0L) {
                                val dt = (nowNs - lastNs) / 1_000_000_000f
                                vm.stepSimulation(dt)
                            }
                            lastNs = nowNs
                            frameTick++
                        }
                    }
                }
                Box(modifier = Modifier.fillMaxSize()) {
                    TrialCanvas(engine = engine, frameTick = frameTick)
                    TrialHudOverlay(
                        hud = hudState,
                        killerType = engine.killerType,
                        soundEnabled = profile.soundEnabled,
                        onJoystickChange = vm::setJoystick,
                        onInteractHoldChange = vm::setInteractHeld,
                        onSecondaryActionClick = vm::triggerSecondaryAction,
                        onPowerHoldChange = vm::setPowerHeld,
                        onAttackClick = vm::triggerAttack,
                        onCrouchClick = vm::triggerCrouch,
                        onLockerClick = vm::triggerLocker,
                        onItemHoldChange = vm::setItemHeld,
                        onSkillCheckClick = vm::triggerSkillCheck,
                        onToggleSound = vm::toggleSound,
                        onPauseClick = { vm.setPaused(true) },
                        onResumeClick = { vm.setPaused(false) },
                        onAbandonClick = vm::abandonTrial
                    )
                }
            }
        }
        AppScreen.SUMMARY -> {
            val summary = matchSummary
            if (summary != null) {
                MatchSummaryScreen(
                    summary = summary,
                    onPlayAgain = vm::startTrial,
                    onReturnLobby = vm::returnToLobby
                )
            }
        }
    }
}
