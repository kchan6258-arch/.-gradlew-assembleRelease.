package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bloodtype
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.KillerPerk
import com.example.model.PlayerProfile
import com.example.model.Role
import com.example.model.SurvivorPerk
import com.example.ui.theme.AuraTeal
import com.example.ui.theme.BorderMist
import com.example.ui.theme.CrimsonGlow
import com.example.ui.theme.ElevatedSlate
import com.example.ui.theme.EntityCrimson
import com.example.ui.theme.FogCharcoal
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.VoidBlack

@Composable
fun LoadoutScreen(
    profile: PlayerProfile,
    onUnlockSurvivorPerk: (SurvivorPerk) -> Unit,
    onToggleSurvivorPerk: (SurvivorPerk) -> Unit,
    onUnlockKillerPerk: (KillerPerk) -> Unit,
    onToggleKillerPerk: (KillerPerk) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    var tabIndex by remember { mutableIntStateOf(if (profile.selectedRole == Role.SURVIVOR) 0 else 1) }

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("loadout_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to lobby", tint = MaterialTheme.colorScheme.onBackground)
                    }
                    Text("BLOODWEB & PERKS", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
                }

                Surface(
                    color = FogCharcoal,
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.border(1.dp, EntityCrimson, RoundedCornerShape(6.dp))
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                        Icon(Icons.Default.Bloodtype, contentDescription = "Bloodpoints", tint = CrimsonGlow, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("${profile.bloodpoints} BP", style = MaterialTheme.typography.labelMedium, color = CrimsonGlow)
                    }
                }
            }

            // Entity Crest header
            Surface(
                color = SlateSurface,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, BorderMist, RoundedCornerShape(10.dp))
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(12.dp)) {
                    Image(
                        painter = painterResource(id = R.drawable.img_entity_crest),
                        contentDescription = "Entity Bloodweb crest",
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(8.dp))
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("THE BLOODWEB", style = MaterialTheme.typography.titleMedium, color = CrimsonGlow)
                        Text(
                            text = "Spend Bloodpoints earned from trials to unlock perks. Equip up to 4 perks per role.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            TabRow(
                selectedTabIndex = tabIndex,
                containerColor = FogCharcoal,
                contentColor = MaterialTheme.colorScheme.onSurface
            ) {
                Tab(
                    selected = tabIndex == 0,
                    onClick = { tabIndex = 0 },
                    text = { Text("SURVIVOR (${profile.equippedSurvivorPerks.size}/4)", style = MaterialTheme.typography.labelMedium) }
                )
                Tab(
                    selected = tabIndex == 1,
                    onClick = { tabIndex = 1 },
                    text = { Text("KILLER (${profile.equippedKillerPerks.size}/4)", style = MaterialTheme.typography.labelMedium) }
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (tabIndex == 0) {
                    SurvivorPerk.entries.forEach { perk ->
                        val unlocked = profile.unlockedSurvivorPerks.contains(perk)
                        val equipped = profile.equippedSurvivorPerks.contains(perk)
                        PerkRowCard(
                            title = perk.title,
                            summary = perk.summary,
                            costBp = perk.costBp,
                            accent = Color(perk.accentHex),
                            unlocked = unlocked,
                            equipped = equipped,
                            canAfford = profile.bloodpoints >= perk.costBp,
                            onUnlock = { onUnlockSurvivorPerk(perk) },
                            onToggleEquip = { onToggleSurvivorPerk(perk) },
                            testTag = "perk_surv_${perk.name.lowercase()}"
                        )
                    }
                } else {
                    KillerPerk.entries.forEach { perk ->
                        val unlocked = profile.unlockedKillerPerks.contains(perk)
                        val equipped = profile.equippedKillerPerks.contains(perk)
                        PerkRowCard(
                            title = perk.title,
                            summary = perk.summary,
                            costBp = perk.costBp,
                            accent = Color(perk.accentHex),
                            unlocked = unlocked,
                            equipped = equipped,
                            canAfford = profile.bloodpoints >= perk.costBp,
                            onUnlock = { onUnlockKillerPerk(perk) },
                            onToggleEquip = { onToggleKillerPerk(perk) },
                            testTag = "perk_kill_${perk.name.lowercase()}"
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PerkRowCard(
    title: String,
    summary: String,
    costBp: Int,
    accent: Color,
    unlocked: Boolean,
    equipped: Boolean,
    canAfford: Boolean,
    onUnlock: () -> Unit,
    onToggleEquip: () -> Unit,
    testTag: String
) {
    Surface(
        color = if (equipped) ElevatedSlate else SlateSurface,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(if (equipped) 1.5.dp else 1.dp, if (equipped) accent else BorderMist, RoundedCornerShape(10.dp))
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(12.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(accent.copy(alpha = 0.2f))
                    .border(1.5.dp, accent, RoundedCornerShape(8.dp))
            ) {
                Icon(
                    imageVector = if (unlocked) Icons.Default.CheckCircle else Icons.Default.Lock,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = accent)
                Text(summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.width(8.dp))
            if (!unlocked) {
                Button(
                    onClick = onUnlock,
                    enabled = canAfford,
                    colors = ButtonDefaults.buttonColors(containerColor = EntityCrimson),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("${costBp} BP", style = MaterialTheme.typography.labelMedium)
                }
            } else {
                OutlinedButton(
                    onClick = onToggleEquip,
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(
                        text = if (equipped) "EQUIPPED" else "EQUIP",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (equipped) AuraTeal else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}
