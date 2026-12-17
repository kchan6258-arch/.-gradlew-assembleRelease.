package com.example.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bloodtype
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Dangerous
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.engine.PixelSprites
import com.example.model.KillerType
import com.example.model.PlayerProfile
import com.example.model.Role
import com.example.model.SurvivorCharacter
import com.example.model.TrialMap
import com.example.ui.theme.AuraTeal
import com.example.ui.theme.BorderMist
import com.example.ui.theme.CrimsonGlow
import com.example.ui.theme.ElevatedSlate
import com.example.ui.theme.EntityCrimson
import com.example.ui.theme.FogCharcoal
import com.example.ui.theme.GeneratorAmber
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.VoidBlack

@Composable
fun LobbyScreen(
    profile: PlayerProfile,
    onSelectRole: (Role) -> Unit,
    onSelectSurvivor: (SurvivorCharacter) -> Unit,
    onSelectKiller: (KillerType) -> Unit,
    onSelectMap: (TrialMap) -> Unit,
    onToggleSound: () -> Unit,
    onToggleHaptics: () -> Unit,
    onOpenLoadout: () -> Unit,
    onOpenCodex: () -> Unit,
    onStartTrial: () -> Unit
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        val isWideLandscape = maxWidth >= 600.dp

        if (isWideLandscape) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // LEFT COLUMN: Anime Forest Hero Banner + Role + Perks/Codex + Start Button
                Column(
                    modifier = Modifier
                        .weight(0.46f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HeroBannerCard(
                        profile = profile,
                        bannerHeightDp = 148,
                        onToggleSound = onToggleSound,
                        onToggleHaptics = onToggleHaptics
                    )
                    RoleSwitcherRow(profile = profile, onSelectRole = onSelectRole)
                    PerksAndCodexStrip(
                        profile = profile,
                        onOpenLoadout = onOpenLoadout,
                        onOpenCodex = onOpenCodex
                    )
                    StartTrialButton(profile = profile, onStartTrial = onStartTrial)
                }

                // RIGHT COLUMN: 2D Pixel Anime Character/Killer Cards + Creepy Forest Realms
                Column(
                    modifier = Modifier
                        .weight(0.54f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CharacterSelectorSection(
                        profile = profile,
                        onSelectSurvivor = onSelectSurvivor,
                        onSelectKiller = onSelectKiller
                    )
                    RealmSelectorSection(
                        profile = profile,
                        onSelectMap = onSelectMap
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                HeroBannerCard(
                    profile = profile,
                    bannerHeightDp = 176,
                    onToggleSound = onToggleSound,
                    onToggleHaptics = onToggleHaptics
                )
                RoleSwitcherRow(profile = profile, onSelectRole = onSelectRole)
                CharacterSelectorSection(
                    profile = profile,
                    onSelectSurvivor = onSelectSurvivor,
                    onSelectKiller = onSelectKiller
                )
                RealmSelectorSection(profile = profile, onSelectMap = onSelectMap)
                PerksAndCodexStrip(
                    profile = profile,
                    onOpenLoadout = onOpenLoadout,
                    onOpenCodex = onOpenCodex
                )
                StartTrialButton(profile = profile, onStartTrial = onStartTrial)
            }
        }
    }
}

@Composable
private fun HeroBannerCard(
    profile: PlayerProfile,
    bannerHeightDp: Int,
    onToggleSound: () -> Unit,
    onToggleHaptics: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(bannerHeightDp.dp)
            .clip(RoundedCornerShape(12.dp))
            .border(1.5.dp, EntityCrimson.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_lobby_banner),
            contentDescription = "Fog by Dawn 2D pixel anime survival horror forest",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0x44090B10), Color(0x88090B10), Color(0xEE090B10))
                    )
                )
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = FogCharcoal.copy(alpha = 0.88f),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier.border(1.dp, EntityCrimson, RoundedCornerShape(6.dp))
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Icon(Icons.Default.Bloodtype, contentDescription = "Bloodpoints", tint = CrimsonGlow, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("${profile.bloodpoints} BP", style = MaterialTheme.typography.labelMedium, color = CrimsonGlow)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(
                    onClick = onToggleHaptics,
                    modifier = Modifier
                        .background(FogCharcoal.copy(alpha = 0.8f), RoundedCornerShape(8.dp))
                        .testTag("lobby_haptics_toggle")
                ) {
                    Icon(
                        imageVector = Icons.Default.Vibration,
                        contentDescription = "Toggle heartbeat vibration",
                        tint = if (profile.hapticsEnabled) AuraTeal else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onToggleSound,
                    modifier = Modifier
                        .background(FogCharcoal.copy(alpha = 0.8f), RoundedCornerShape(8.dp))
                        .testTag("lobby_sound_toggle")
                ) {
                    Icon(
                        imageVector = if (profile.soundEnabled) Icons.Default.VolumeUp else Icons.Default.VolumeOff,
                        contentDescription = "Toggle sound effects",
                        tint = if (profile.soundEnabled) GeneratorAmber else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(10.dp)
        ) {
            Text(
                text = "FOG BY DAWN",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "1v4 Pixel Anime Survival • ${profile.trialsPlayed} Trials • ${profile.escapes} Escapes",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun RoleSwitcherRow(
    profile: PlayerProfile,
    onSelectRole: (Role) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        RoleCard(
            title = "SURVIVOR",
            subtitle = "Repair 5 Gens",
            icon = Icons.Default.DirectionsRun,
            selected = profile.selectedRole == Role.SURVIVOR,
            accent = AuraTeal,
            onClick = { onSelectRole(Role.SURVIVOR) },
            modifier = Modifier
                .weight(1f)
                .testTag("role_survivor_button")
        )
        RoleCard(
            title = "KILLER",
            subtitle = "Hunt All 4",
            icon = Icons.Default.Dangerous,
            selected = profile.selectedRole == Role.KILLER,
            accent = EntityCrimson,
            onClick = { onSelectRole(Role.KILLER) },
            modifier = Modifier
                .weight(1f)
                .testTag("role_killer_button")
        )
    }
}

@Composable
private fun CharacterSelectorSection(
    profile: PlayerProfile,
    onSelectSurvivor: (SurvivorCharacter) -> Unit,
    onSelectKiller: (KillerType) -> Unit
) {
    if (profile.selectedRole == Role.SURVIVOR) {
        Text("CHOOSE ANIME SURVIVOR", style = MaterialTheme.typography.titleMedium, color = AuraTeal)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SurvivorCharacter.entries.forEach { char ->
                val selected = char == profile.selectedSurvivor
                Surface(
                    color = if (selected) ElevatedSlate else SlateSurface,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .width(126.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .border(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) AuraTeal else BorderMist,
                            shape = RoundedCornerShape(8.dp)
                        )
                        .clickable { onSelectSurvivor(char) }
                        .padding(8.dp)
                        .testTag("survivor_card_${char.name.lowercase()}")
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        PixelSprites.survivorSprites[char]?.let { bmp ->
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(62.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(VoidBlack.copy(alpha = 0.65f))
                            ) {
                                Image(
                                    bitmap = bmp,
                                    contentDescription = char.displayName,
                                    filterQuality = FilterQuality.None,
                                    modifier = Modifier.size(54.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(char.displayName, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                        Text(char.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    }
                }
            }
        }
    } else {
        Text("CHOOSE ANIME KILLER", style = MaterialTheme.typography.titleMedium, color = CrimsonGlow)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            KillerType.entries.forEach { killer ->
                val selected = killer == profile.selectedKiller
                Surface(
                    color = if (selected) ElevatedSlate else SlateSurface,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .border(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) EntityCrimson else BorderMist,
                            shape = RoundedCornerShape(8.dp)
                        )
                        .clickable { onSelectKiller(killer) }
                        .padding(10.dp)
                        .testTag("killer_card_${killer.name.lowercase()}")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        PixelSprites.killerSprites[killer]?.let { bmp ->
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(60.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(VoidBlack.copy(alpha = 0.7f))
                                    .border(1.dp, EntityCrimson.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                            ) {
                                Image(
                                    bitmap = bmp,
                                    contentDescription = killer.displayName,
                                    filterQuality = FilterQuality.None,
                                    modifier = Modifier.size(52.dp)
                                )
                            }
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${killer.displayName} • ${killer.powerName}", style = MaterialTheme.typography.titleSmall, color = if (selected) CrimsonGlow else MaterialTheme.colorScheme.onSurface)
                            Text(killer.powerSummary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RealmSelectorSection(
    profile: PlayerProfile,
    onSelectMap: (TrialMap) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Default.Map, contentDescription = "Realm", tint = GeneratorAmber, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text("HUTAN SERAM (TRIAL REALM)", style = MaterialTheme.typography.titleMedium, color = GeneratorAmber)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        TrialMap.entries.forEach { map ->
            val selected = map == profile.selectedMap
            Surface(
                color = if (selected) ElevatedSlate else SlateSurface,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .width(196.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .border(
                        width = if (selected) 2.dp else 1.dp,
                        color = if (selected) GeneratorAmber else BorderMist,
                        shape = RoundedCornerShape(8.dp)
                    )
                    .clickable { onSelectMap(map) }
                    .padding(9.dp)
                    .testTag("map_card_${map.name.lowercase()}")
            ) {
                Column {
                    Text(map.displayName, style = MaterialTheme.typography.titleSmall, color = if (selected) GeneratorAmber else MaterialTheme.colorScheme.onSurface)
                    Text(map.realmName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(3.dp))
                    Text(map.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun PerksAndCodexStrip(
    profile: PlayerProfile,
    onOpenLoadout: () -> Unit,
    onOpenCodex: () -> Unit
) {
    val equippedNames = if (profile.selectedRole == Role.SURVIVOR) {
        profile.equippedSurvivorPerks.joinToString(" • ") { it.title }
    } else {
        profile.equippedKillerPerks.joinToString(" • ") { it.title }
    }
    Surface(
        color = SlateSurface,
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, BorderMist, RoundedCornerShape(8.dp))
            .padding(10.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "PERKS (${if (profile.selectedRole == Role.SURVIVOR) profile.equippedSurvivorPerks.size else profile.equippedKillerPerks.size}/4): ${equippedNames.ifEmpty { "None" }}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onOpenLoadout,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("open_loadout_button")
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = "Perks", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("PERKS", style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(
                    onClick = onOpenCodex,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("open_codex_button")
                ) {
                    Icon(Icons.Default.Book, contentDescription = "Codex", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("CODEX", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun StartTrialButton(
    profile: PlayerProfile,
    onStartTrial: () -> Unit
) {
    Button(
        onClick = onStartTrial,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (profile.selectedRole == Role.KILLER) EntityCrimson else Color(0xFF1F6E68)
        ),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .testTag("enter_fog_button")
    ) {
        Icon(Icons.Default.PlayArrow, contentDescription = "Enter the Fog")
        Spacer(Modifier.width(8.dp))
        Text(
            text = if (profile.selectedRole == Role.SURVIVOR) "ENTER THE FOG" else "HUNT AS ${profile.selectedKiller.displayName.uppercase()}",
            style = MaterialTheme.typography.titleMedium
        )
    }
}

@Composable
private fun RoleCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (selected) ElevatedSlate else SlateSurface,
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .border(if (selected) 2.dp else 1.dp, if (selected) accent else BorderMist, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(8.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall, color = if (selected) accent else MaterialTheme.colorScheme.onSurface)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
        }
    }
}
