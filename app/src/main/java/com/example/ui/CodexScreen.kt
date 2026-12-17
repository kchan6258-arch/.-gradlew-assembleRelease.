package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AuraTeal
import com.example.ui.theme.BorderMist
import com.example.ui.theme.CrimsonGlow
import com.example.ui.theme.GeneratorAmber
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.VoidBlack

@Composable
fun CodexScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("codex_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.onBackground)
                }
                Text("TRIAL CODEX", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CodexCard(
                    title = "SURVIVOR OBJECTIVE: 5 GENERATORS",
                    accent = AuraTeal,
                    body = "7 Generators spawn in every trial. Repair 5 of them to power both Exit Gates. Push the joystick near the edge to Sprint (leaves glowing Scratch Marks for the Killer) or stay in the inner ring / Crouch to remain stealthy."
                )
                CodexCard(
                    title = "SKILL CHECKS (GOOD & GREAT)",
                    accent = GeneratorAmber,
                    body = "While repairing or healing, a spinning Skill Check dial appears. Tap HIT! inside the white arc for a Good check, or inside the gold tip for a Great Skill Check (+bonus progress & Bloodpoints). Missing triggers a loud explosion and -10% regression."
                )
                CodexCard(
                    title = "PALLETS, WINDOWS & LOCKERS",
                    accent = AuraTeal,
                    body = "Drop upright Pallets during chases to block the Killer—time it right as they step through to Stun them and force a flashlight/carry drop! Vault across Windows to break line-of-sight, or Hide in Lockers to conceal your aura."
                )
                CodexCard(
                    title = "CHESTS & SURVIVAL ITEMS",
                    accent = GeneratorAmber,
                    body = "Search Chests across the realm for First-Aid Kits (self-heal), Engineer's Toolboxes (+45% repair speed), or Flashlights (shine at the Killer's face to blind them and rescue carried allies!)."
                )
                CodexCard(
                    title = "KILLER HUNTING & RED STAIN",
                    accent = CrimsonGlow,
                    body = "Track orange Scratch Marks, startle Crows, and watch for Loud Noise rings. Your crimson Red Stain projects forward—hide it behind walls on tight loops! Down Survivors in 2 hits, Pick Up, and carry them to Meat Hooks before they wiggle free."
                )
                CodexCard(
                    title = "ENDGAME COLLAPSE & THE HATCH",
                    accent = CrimsonGlow,
                    body = "Once an Exit Gate opens (or the Killer slams shut the Hatch), the 120-second Endgame Collapse begins. If only 1 Survivor remains in the trial, the Hatch opens somewhere on the map for an instant solo escape!"
                )
            }
        }
    }
}

@Composable
private fun CodexCard(title: String, accent: Color, body: String) {
    Surface(
        color = SlateSurface,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, BorderMist, RoundedCornerShape(10.dp))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = accent)
            Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
