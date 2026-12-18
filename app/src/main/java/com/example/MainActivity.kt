package com.example

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.CodexScreen
import com.example.ui.LoadoutScreen
import com.example.ui.LobbyScreen
import com.example.ui.PostMatchScreen
import com.example.ui.TrialScreen
import com.example.ui.theme.BgAbyss
import com.example.ui.theme.FogByDawnTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FogByDawnTheme {
                val vm: MainViewModel = viewModel()
                val screen by vm.screen.collectAsState()
                val profile by vm.profile.collectAsState()
                val context = LocalContext.current

                BackHandler {
                    when (screen) {
                        AppScreen.LOBBY -> (context as? Activity)?.finish()
                        AppScreen.LOADOUT, AppScreen.CODEX, AppScreen.POST_MATCH -> vm.returnToLobby()
                        AppScreen.TRIAL -> vm.togglePause()
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = BgAbyss
                ) {
                    when (screen) {
                        AppScreen.LOBBY -> LobbyScreen(
                            profile = profile,
                            onSelectRole = vm::selectRole,
                            onSelectSurvivor = vm::selectSurvivor,
                            onSelectKiller = vm::selectKiller,
                            onSelectMap = vm::selectMap,
                            onOpenLoadout = vm::openLoadout,
                            onOpenCodex = vm::openCodex,
                            onStartTrial = vm::startTrial
                        )
                        AppScreen.LOADOUT -> LoadoutScreen(
                            profile = profile,
                            onUnlockSurvivorPerk = vm::unlockSurvivorPerk,
                            onToggleSurvivorPerk = vm::toggleEquipSurvivorPerk,
                            onUnlockKillerPerk = vm::unlockKillerPerk,
                            onToggleKillerPerk = vm::toggleEquipKillerPerk,
                            onBack = vm::returnToLobby
                        )
                        AppScreen.CODEX -> CodexScreen(
                            onBack = vm::returnToLobby
                        )
                        AppScreen.TRIAL -> {
                            val engine = vm.activeEngine
                            if (engine != null) {
                                TrialScreen(
                                    engine = engine,
                                    soundEnabled = profile.soundEnabled,
                                    onToggleSound = vm::toggleSound,
                                    onTrialFinished = vm::onTrialFinished,
                                    onQuitToLobby = vm::quitTrialToLobby
                                )
                            }
                        }
                        AppScreen.POST_MATCH -> {
                            val summary = vm.lastSummary
                            if (summary != null) {
                                PostMatchScreen(
                                    summary = summary,
                                    onContinue = vm::returnToLobby,
                                    onPlayAgain = vm::startTrial
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
