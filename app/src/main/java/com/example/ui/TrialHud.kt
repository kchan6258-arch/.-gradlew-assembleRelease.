package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Dangerous
import androidx.compose.material.icons.filled.DoorSliding
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ContextPromptType
import com.example.model.HealthState
import com.example.model.KillerType
import com.example.model.Role
import com.example.model.SkillCheckState
import com.example.model.SurvivorHudItem
import com.example.model.SurvivorItem
import com.example.model.TrialHudState
import com.example.ui.theme.AuraTeal
import com.example.ui.theme.BorderMist
import com.example.ui.theme.CrimsonGlow
import com.example.ui.theme.EntityCrimson
import com.example.ui.theme.FogCharcoal
import com.example.ui.theme.GeneratorAmber
import com.example.ui.theme.HealthyEmerald
import com.example.ui.theme.SlateSurface
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

@Composable
fun TrialHudOverlay(
    hud: TrialHudState,
    killerType: KillerType,
    soundEnabled: Boolean,
    onJoystickChange: (dx: Float, dy: Float, sprint: Boolean) -> Unit,
    onInteractHoldChange: (Boolean) -> Unit,
    onSecondaryActionClick: () -> Unit,
    onPowerHoldChange: (Boolean) -> Unit,
    onAttackClick: () -> Unit,
    onCrouchClick: () -> Unit,
    onLockerClick: () -> Unit,
    onItemHoldChange: (Boolean) -> Unit,
    onSkillCheckClick: () -> Unit,
    onToggleSound: () -> Unit,
    onPauseClick: () -> Unit,
    onResumeClick: () -> Unit,
    onAbandonClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        // COMPACT LANDSCAPE TOP BAR
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            // Left: Horizontal row of 4 Survivor Status Chips + BP
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    hud.survivors.forEach { surv ->
                        SurvivorStatusChip(surv)
                    }
                }
                Surface(
                    color = FogCharcoal.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier.border(1.dp, EntityCrimson.copy(alpha = 0.55f), RoundedCornerShape(4.dp))
                ) {
                    Text(
                        text = "${hud.totalBloodpoints} BP",
                        style = MaterialTheme.typography.labelMedium,
                        color = CrimsonGlow,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }

            // Center: Generator Counter + Endgame Collapse + Terror/Spine Chill
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    color = FogCharcoal.copy(alpha = 0.88f),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.border(
                        1.dp,
                        if (hud.exitGatesPowered) HealthyEmerald else GeneratorAmber,
                        RoundedCornerShape(6.dp)
                    )
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Build,
                            contentDescription = "Generators remaining",
                            tint = if (hud.exitGatesPowered) HealthyEmerald else GeneratorAmber,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (hud.exitGatesPowered) {
                                if (hud.hatchOpen) "HATCH OPEN" else "EXIT GATES"
                            } else {
                                "${hud.gensRemaining} GENS LEFT"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }

                if (hud.endgameCollapseActive) {
                    Surface(
                        color = Color(0xCC2A0A10),
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "COLLAPSE ${hud.endgameCollapseSeconds.toInt()}s",
                                style = MaterialTheme.typography.labelSmall,
                                color = CrimsonGlow
                            )
                            LinearProgressIndicator(
                                progress = { (hud.endgameCollapseSeconds / 120f).coerceIn(0f, 1f) },
                                color = EntityCrimson,
                                trackColor = Color(0xFF451018),
                                modifier = Modifier
                                    .width(120.dp)
                                    .height(4.dp)
                            )
                        }
                    }
                }

                if (hud.playerRole == Role.SURVIVOR && (hud.terrorIntensity > 0.15f || hud.spineChillLit)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (hud.terrorIntensity > 0.15f) {
                            Icon(
                                imageVector = Icons.Default.Favorite,
                                contentDescription = "Heartbeat Terror Radius",
                                tint = CrimsonGlow.copy(alpha = (0.5f + hud.terrorIntensity * 0.5f).coerceIn(0f, 1f)),
                                modifier = Modifier.size((16 + hud.terrorIntensity * 7).dp)
                            )
                        }
                        if (hud.spineChillLit) {
                            Surface(
                                color = Color(0xAA291A45),
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Icon(Icons.Default.Pets, contentDescription = "Spine Chill active", tint = Color(0xFFA970FF), modifier = Modifier.size(13.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("SPINE CHILL", style = MaterialTheme.typography.labelSmall, color = Color(0xFFD6B8FF))
                                }
                            }
                        }
                    }
                }
            }

            // Right: Audio & Pause
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                IconButton(
                    onClick = onToggleSound,
                    modifier = Modifier
                        .background(FogCharcoal.copy(alpha = 0.8f), CircleShape)
                        .testTag("hud_sound_toggle")
                ) {
                    Icon(
                        imageVector = if (soundEnabled) Icons.Default.VolumeUp else Icons.Default.VolumeOff,
                        contentDescription = if (soundEnabled) "Mute audio" else "Unmute audio",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                IconButton(
                    onClick = onPauseClick,
                    modifier = Modifier
                        .background(FogCharcoal.copy(alpha = 0.8f), CircleShape)
                        .testTag("hud_pause_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Pause,
                        contentDescription = "Pause trial",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // TRANSIENT BANNER (below top bar)
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 48.dp)
        ) {
            AnimatedVisibility(visible = hud.statusBanner != null, enter = fadeIn(), exit = fadeOut()) {
                Surface(
                    color = Color(0xD9110A0E),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.border(1.dp, EntityCrimson, RoundedCornerShape(6.dp))
                ) {
                    Text(
                        text = hud.statusBanner ?: "",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                    )
                }
            }
        }

        // SKILL CHECK OVERLAY (Center)
        if (hud.skillCheck.active) {
            SkillCheckRingOverlay(
                skillCheck = hud.skillCheck,
                onTap = onSkillCheckClick,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        // ACTIVE ACTION PROGRESS BAR (Bottom-center between MLBB joystick & skill arc)
        if (hud.activeProgress != null) {
            Surface(
                color = FogCharcoal.copy(alpha = 0.9f),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 14.dp)
                    .border(1.dp, BorderMist, RoundedCornerShape(6.dp))
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = hud.activeProgressLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = GeneratorAmber
                    )
                    Spacer(Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { hud.activeProgress.coerceIn(0f, 1f) },
                        color = GeneratorAmber,
                        trackColor = SlateSurface,
                        modifier = Modifier
                            .width(190.dp)
                            .height(6.dp)
                    )
                }
            }
        }

        // MOBILE LEGENDS FLOATING JOYSTICK (Bottom-Left)
        MlbbFloatingJoystick(
            accent = if (hud.playerRole == Role.KILLER) CrimsonGlow else AuraTeal,
            onMove = onJoystickChange,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .navigationBarsPadding()
                .testTag("virtual_joystick")
        )

        // MOBILE LEGENDS RADIAL SKILL ARC (Bottom-Right)
        MlbbSkillArcCluster(
            hud = hud,
            killerType = killerType,
            onInteractHoldChange = onInteractHoldChange,
            onSecondaryActionClick = onSecondaryActionClick,
            onPowerHoldChange = onPowerHoldChange,
            onAttackClick = onAttackClick,
            onCrouchClick = onCrouchClick,
            onLockerClick = onLockerClick,
            onItemHoldChange = onItemHoldChange,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
        )

        // PAUSE OVERLAY
        if (hud.isPaused) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xCC06080D)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = FogCharcoal,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .width(320.dp)
                        .border(1.5.dp, EntityCrimson, RoundedCornerShape(10.dp))
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(20.dp)
                    ) {
                        Text("TRIAL PAUSED", style = MaterialTheme.typography.headlineMedium, color = CrimsonGlow)
                        Button(
                            onClick = onResumeClick,
                            colors = ButtonDefaults.buttonColors(containerColor = EntityCrimson),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("resume_trial_button")
                        ) {
                            Text("RESUME TRIAL", style = MaterialTheme.typography.labelMedium)
                        }
                        OutlinedButton(
                            onClick = onAbandonClick,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("leave_trial_button")
                        ) {
                            Text("LEAVE TRIAL", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SurvivorStatusChip(item: SurvivorHudItem) {
    val accent = when (item.health) {
        HealthState.HEALTHY -> HealthyEmerald
        HealthState.INJURED -> GeneratorAmber
        HealthState.DYING, HealthState.CARRIED -> CrimsonGlow
        HealthState.HOOKED -> EntityCrimson
        HealthState.ESCAPED -> AuraTeal
        HealthState.SACRIFICED -> Color(0xFF6B7280)
    }
    Surface(
        color = FogCharcoal.copy(alpha = 0.86f),
        shape = RoundedCornerShape(5.dp),
        modifier = Modifier.border(
            width = if (item.isPlayer) 1.5.dp else 1.dp,
            color = if (item.isPlayer) AuraTeal else BorderMist,
            shape = RoundedCornerShape(5.dp)
        )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(accent)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = item.name.take(5),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            if (item.hookStage > 0 && item.health != HealthState.SACRIFICED) {
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "I".repeat(item.hookStage),
                    style = MaterialTheme.typography.labelSmall,
                    color = CrimsonGlow
                )
            } else if (item.health == HealthState.SACRIFICED) {
                Spacer(Modifier.width(4.dp))
                Icon(Icons.Default.Dangerous, contentDescription = "Sacrificed", tint = Color(0xFF9CA3AF), modifier = Modifier.size(11.dp))
            } else if (item.health == HealthState.ESCAPED) {
                Spacer(Modifier.width(4.dp))
                Text("OUT", style = MaterialTheme.typography.labelSmall, color = AuraTeal, fontSize = 9.sp)
            }
        }
    }
}

/**
 * Dynamic floating joystick modeled after Mobile Legends:
 * Anchors where your left thumb presses inside the touch pad, renders a glowing
 * directional arc & sprint rim, and returns smoothly to center on release.
 */
@Composable
private fun MlbbFloatingJoystick(
    accent: Color,
    onMove: (dx: Float, dy: Float, sprint: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val outerRadiusPx = with(density) { 54.dp.toPx() }
    var padSize by remember { mutableStateOf(IntSize.Zero) }
    var isActive by remember { mutableStateOf(false) }
    var origin by remember { mutableStateOf<Offset?>(null) }
    var knobPos by remember { mutableStateOf<Offset?>(null) }

    Box(
        modifier = modifier
            .size(width = 186.dp, height = 166.dp)
            .onSizeChanged { padSize = it }
            .pointerInput(outerRadiusPx) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val margin = outerRadiusPx * 0.9f
                    val maxX = (padSize.width - margin).coerceAtLeast(margin)
                    val maxY = (padSize.height - margin).coerceAtLeast(margin)
                    val anchor = Offset(
                        x = down.position.x.coerceIn(margin, maxX),
                        y = down.position.y.coerceIn(margin, maxY)
                    )
                    isActive = true
                    origin = anchor
                    knobPos = anchor
                    onMove(0f, 0f, false)

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id }
                        if (change == null || !change.pressed) {
                            break
                        }
                        change.consume()
                        val delta = change.position - anchor
                        val dist = hypot(delta.x, delta.y)
                        val clamped = if (dist > outerRadiusPx) {
                            Offset(delta.x / dist * outerRadiusPx, delta.y / dist * outerRadiusPx)
                        } else delta
                        knobPos = anchor + clamped
                        val normDist = (dist / outerRadiusPx).coerceIn(0f, 1f)
                        if (dist > 3f) {
                            onMove(clamped.x / outerRadiusPx, clamped.y / outerRadiusPx, normDist > 0.56f)
                        } else {
                            onMove(0f, 0f, false)
                        }
                    }

                    isActive = false
                    origin = null
                    knobPos = null
                    onMove(0f, 0f, false)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val restCenter = Offset(size.width * 0.44f, size.height * 0.56f)
            val center = origin ?: restCenter
            val knob = knobPos ?: restCenter
            val delta = knob - center
            val dist = hypot(delta.x, delta.y)
            val normDist = (dist / outerRadiusPx).coerceIn(0f, 1f)
            val sprinting = normDist > 0.56f

            // Outer translucent metallic base
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x5519202E), Color(0xAA0B0E14)),
                    center = center,
                    radius = outerRadiusPx
                ),
                radius = outerRadiusPx,
                center = center
            )
            // Outer rim (glows bright when sprinting)
            drawCircle(
                color = if (sprinting) GeneratorAmber else accent.copy(alpha = if (isActive) 0.85f else 0.45f),
                radius = outerRadiusPx,
                center = center,
                style = Stroke(width = if (sprinting) 3.dp.toPx() else 2.dp.toPx())
            )
            // Inner walk/sprint threshold guide ring
            drawCircle(
                color = Color(0x448A95AD),
                radius = outerRadiusPx * 0.56f,
                center = center,
                style = Stroke(width = 1.2.dp.toPx())
            )

            // MLBB-style directional sweep arc along aim angle
            if (isActive && dist > 6f) {
                val angleDeg = (atan2(delta.y, delta.x) * (180.0 / PI)).toFloat()
                drawArc(
                    color = if (sprinting) GeneratorAmber else accent,
                    startAngle = angleDeg - 38f,
                    sweepAngle = 76f,
                    useCenter = false,
                    topLeft = Offset(center.x - outerRadiusPx, center.y - outerRadiusPx),
                    size = Size(outerRadiusPx * 2f, outerRadiusPx * 2f),
                    style = Stroke(width = 4.5.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // Thumb puck
            val puckRadius = 21.dp.toPx()
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFF3F6FC), Color(0xFF8C97AD)),
                    center = knob,
                    radius = puckRadius
                ),
                radius = puckRadius,
                center = knob
            )
            drawCircle(
                color = if (sprinting) GeneratorAmber else accent,
                radius = puckRadius,
                center = knob,
                style = Stroke(width = 2.dp.toPx())
            )
        }
    }
}

/**
 * Mobile Legends-style bottom-right radial arc:
 * 1 large primary button in bottom-right corner + 3 radial skill buttons arcing around top-left.
 */
@Composable
private fun MlbbSkillArcCluster(
    hud: TrialHudState,
    killerType: KillerType,
    onInteractHoldChange: (Boolean) -> Unit,
    onSecondaryActionClick: () -> Unit,
    onPowerHoldChange: (Boolean) -> Unit,
    onAttackClick: () -> Unit,
    onCrouchClick: () -> Unit,
    onLockerClick: () -> Unit,
    onItemHoldChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.size(width = 214.dp, height = 192.dp)
    ) {
        if (hud.playerRole == Role.SURVIVOR) {
            val hasPrimary = hud.primaryPrompt != ContextPromptType.NONE
            val hasSecondary = hud.secondaryPrompt != ContextPromptType.NONE
            val hasItem = hud.playerItem != SurvivorItem.NONE

            // Top Arc: Crouch / Stand (+ optional Locker hide badge beside it)
            MlbbTapButton(
                label = if (hud.isCrouching) "STAND" else "CROUCH",
                icon = Icons.Default.Shield,
                accent = if (hud.isCrouching) AuraTeal else BorderMist,
                sizeDp = 54,
                enabled = true,
                onClick = onCrouchClick,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = (-10).dp, y = (-102).dp)
                    .testTag("crouch_button")
            )

            if (hud.lockerPromptLabel.isNotEmpty()) {
                Surface(
                    onClick = onLockerClick,
                    color = FogCharcoal.copy(alpha = 0.94f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = (-78).dp, y = (-124).dp)
                        .height(48.dp)
                        .border(1.5.dp, AuraTeal, RoundedCornerShape(10.dp))
                        .testTag("locker_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp)
                    ) {
                        Icon(Icons.Default.DoorSliding, contentDescription = hud.lockerPromptLabel, tint = AuraTeal, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(hud.lockerPromptLabel, style = MaterialTheme.typography.labelSmall, color = AuraTeal)
                    }
                }
            }

            // Diagonal Arc: Use Item (Medkit / Flashlight / Toolbox)
            val itemIcon = when (hud.playerItem) {
                SurvivorItem.MEDKIT -> Icons.Default.MedicalServices
                SurvivorItem.FLASHLIGHT -> Icons.Default.FlashlightOn
                SurvivorItem.TOOLBOX -> Icons.Default.Build
                SurvivorItem.NONE -> Icons.Default.MedicalServices
            }
            MlbbHoldButton(
                label = if (hasItem) "${hud.playerItemCharges.toInt()}%" else "NO ITEM",
                icon = itemIcon,
                accent = if (hasItem) AuraTeal else BorderMist,
                sizeDp = 56,
                enabled = hasItem,
                onHoldChange = onItemHoldChange,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = (-78).dp, y = (-72).dp)
                    .testTag("item_button")
            )

            // Left Arc: Drop Pallet / Vault Window
            MlbbTapButton(
                label = if (hasSecondary) hud.secondaryPromptLabel else "VAULT",
                icon = Icons.AutoMirrored.Filled.DirectionsRun,
                accent = if (hasSecondary) GeneratorAmber else BorderMist,
                sizeDp = 58,
                enabled = hasSecondary,
                onClick = onSecondaryActionClick,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = (-98).dp, y = (-8).dp)
                    .testTag("secondary_action_button")
            )

            // Primary Big Corner Button: Context Interact (Repair / Heal / Unhook / Gate / Hatch)
            MlbbHoldButton(
                label = if (hasPrimary) hud.primaryPromptLabel else "ACTION",
                icon = if (hasPrimary) Icons.Default.Build else Icons.Default.TouchApp,
                accent = if (hasPrimary) GeneratorAmber else BorderMist,
                sizeDp = 78,
                enabled = hasPrimary,
                onHoldChange = onInteractHoldChange,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = (-6).dp, y = (-4).dp)
                    .testTag("primary_interact_button")
            )
        } else {
            // KILLER MLBB SKILL ARC
            val hasPrimary = hud.primaryPrompt != ContextPromptType.NONE
            val hasSecondary = hud.secondaryPrompt != ContextPromptType.NONE

            // Top Arc: Vault Window
            MlbbTapButton(
                label = "VAULT",
                icon = Icons.AutoMirrored.Filled.DirectionsRun,
                accent = if (hasSecondary) GeneratorAmber else BorderMist,
                sizeDp = 54,
                enabled = hasSecondary,
                onClick = onSecondaryActionClick,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = (-10).dp, y = (-102).dp)
                    .testTag("secondary_action_button")
            )

            // Diagonal Arc: Context Interact (Pick Up / Hook / Break Pallet / Kick Gen / Reload)
            MlbbHoldButton(
                label = if (hasPrimary) hud.primaryPromptLabel else "INTERACT",
                icon = Icons.Default.TouchApp,
                accent = if (hasPrimary) GeneratorAmber else BorderMist,
                sizeDp = 58,
                enabled = hasPrimary,
                onHoldChange = onInteractHoldChange,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = (-78).dp, y = (-72).dp)
                    .testTag("primary_interact_button")
            )

            // Left Arc: Killer Power (Trap / Wailing Bell / Hatchet)
            val powerLabel = when (killerType) {
                KillerType.TRAPPER -> "TRAP ${hud.trapsCarried}"
                KillerType.WRAITH -> if (hud.isCloaked) "UNCLOAK" else "CLOAK"
                KillerType.HUNTRESS -> "AXE ${hud.hatchetsCarried}"
            }
            MlbbHoldButton(
                label = powerLabel,
                icon = Icons.Default.NotificationsActive,
                accent = Color(0xFFA970FF),
                sizeDp = 58,
                enabled = true,
                onHoldChange = onPowerHoldChange,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = (-98).dp, y = (-8).dp)
                    .testTag("killer_power_button")
            )

            // Primary Big Corner Button: Slash / Lunge Attack
            MlbbTapButton(
                label = "SLASH",
                icon = Icons.Default.Gavel,
                accent = EntityCrimson,
                sizeDp = 78,
                enabled = !hud.isCloaked,
                onClick = onAttackClick,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = (-6).dp, y = (-4).dp)
                    .testTag("killer_attack_button")
            )
        }
    }
}

@Composable
private fun MlbbTapButton(
    label: String,
    icon: ImageVector,
    accent: Color,
    sizeDp: Int,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(sizeDp.dp)
            .alpha(if (enabled) 1f else 0.42f)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xE6222838), Color(0xF00D1017))
                )
            )
            .border(2.dp, accent, CircleShape)
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(4.dp)
        ) {
            Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size((sizeDp * 0.36f).dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 8.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MlbbHoldButton(
    label: String,
    icon: ImageVector,
    accent: Color,
    sizeDp: Int,
    enabled: Boolean,
    onHoldChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    LaunchedEffect(pressed, enabled) {
        onHoldChange(pressed && enabled)
    }
    DisposableEffect(Unit) {
        onDispose { onHoldChange(false) }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(sizeDp.dp)
            .alpha(if (enabled) 1f else 0.42f)
            .clip(CircleShape)
            .background(
                if (pressed && enabled) {
                    Brush.radialGradient(colors = listOf(accent.copy(alpha = 0.55f), Color(0xEE141822)))
                } else {
                    Brush.radialGradient(colors = listOf(Color(0xE6222838), Color(0xF00D1017)))
                }
            )
            .border(2.dp, accent, CircleShape)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = {}
            )
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(4.dp)
        ) {
            Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size((sizeDp * 0.36f).dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 8.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SkillCheckRingOverlay(
    skillCheck: SkillCheckState,
    onTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onTap
            )
            .padding(12.dp)
            .testTag("skill_check_overlay")
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(148.dp)) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = 11.dp.toPx()
                val inset = stroke / 2f
                val arcSize = Size(size.width - stroke, size.height - stroke)
                val topLeft = Offset(inset, inset)

                drawArc(
                    color = Color(0xCC191D29),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = stroke)
                )
                drawArc(
                    color = Color(0xFFD9DEE8),
                    startAngle = skillCheck.targetStartDeg - 90f,
                    sweepAngle = skillCheck.targetWidthDeg,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Butt)
                )
                drawArc(
                    color = GeneratorAmber,
                    startAngle = skillCheck.targetStartDeg - 90f,
                    sweepAngle = skillCheck.greatWidthDeg,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = stroke + 4f, cap = StrokeCap.Butt)
                )
                val rad = (skillCheck.needleAngleDeg - 90f) * (PI / 180.0)
                val center = Offset(size.width / 2f, size.height / 2f)
                val outerR = size.minDimension / 2f
                val innerR = outerR - stroke * 1.4f
                drawLine(
                    color = CrimsonGlow,
                    start = Offset(
                        center.x + (cos(rad) * innerR).toFloat(),
                        center.y + (sin(rad) * innerR).toFloat()
                    ),
                    end = Offset(
                        center.x + (cos(rad) * outerR).toFloat(),
                        center.y + (sin(rad) * outerR).toFloat()
                    ),
                    strokeWidth = 5.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
            Button(
                onClick = onTap,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = EntityCrimson),
                modifier = Modifier
                    .size(78.dp)
                    .testTag("skill_check_tap_button")
            ) {
                Text(
                    text = "HIT!",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            }
        }
    }
}
