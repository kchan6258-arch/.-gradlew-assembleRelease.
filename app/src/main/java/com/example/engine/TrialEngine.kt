package com.example.engine

import com.example.audio.SoundEngine
import com.example.model.BearTrapObj
import com.example.model.BloodPool
import com.example.model.ContextPromptType
import com.example.model.ExitGateObj
import com.example.model.GeneratorObj
import com.example.model.HatchetProjectile
import com.example.model.HealthState
import com.example.model.HookObj
import com.example.model.KillerEntity
import com.example.model.KillerPerk
import com.example.model.KillerType
import com.example.model.LoudNoisePing
import com.example.model.MatchSummary
import com.example.model.PalletObj
import com.example.model.PalletState
import com.example.model.ParticleFx
import com.example.model.PlayerProfile
import com.example.model.Role
import com.example.model.ScratchMark
import com.example.model.SkillCheckKind
import com.example.model.SkillCheckState
import com.example.model.SurvivorCharacter
import com.example.model.SurvivorEntity
import com.example.model.SurvivorHudItem
import com.example.model.SurvivorItem
import com.example.model.SurvivorPerk
import com.example.model.TrialHudState
import com.example.model.TrialInput
import com.example.model.WindowObj
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

class TrialEngine(
    val profile: PlayerProfile,
    val soundEngine: SoundEngine
) {
    val playerRole = profile.selectedRole
    val killerType = profile.selectedKiller
    val world: TrialWorldMap = MapGenerator.generate(profile.selectedMap, killerType)

    val survivors: List<SurvivorEntity>
    val killer: KillerEntity

    val scratchMarks = mutableListOf<ScratchMark>()
    val bloodPools = mutableListOf<BloodPool>()
    val loudNoises = mutableListOf<LoudNoisePing>()
    val hatchets = mutableListOf<HatchetProjectile>()
    val particles = mutableListOf<ParticleFx>()

    var gensCompleted = 0
        private set
    var exitGatesPowered = false
        private set
    var endgameCollapseActive = false
        private set
    var endgameTimer = 120f
        private set

    var skillCheck = SkillCheckState()
        private set
    private var skillCheckCooldown = 3.5f
    private var skillCheckGenId: Int? = null
    private var skillCheckHealTargetId: Int? = null

    private var heartbeatTimer = 0f
    private var scratchEmitTimer = 0f
    private var bloodEmitTimer = 0f
    private var bannerText: String? = null
    private var bannerTimer = 0f

    var totalBp = 0
        private set
    private val categoryBp = linkedMapOf<String, Int>()
    var trialEnded = false
        private set
    var isPaused = false

    private val playerSurvPerks = profile.equippedSurvivorPerks.toSet()
    private val playerKillerPerks = profile.equippedKillerPerks.toSet()

    init {
        val allChars = SurvivorCharacter.entries.toList()
        val orderedChars = if (playerRole == Role.SURVIVOR) {
            listOf(profile.selectedSurvivor) + allChars.filter { it != profile.selectedSurvivor }
        } else {
            allChars
        }
        survivors = orderedChars.mapIndexed { idx, ch ->
            val spawn = world.survivorSpawns[idx % world.survivorSpawns.size]
            SurvivorEntity(
                id = idx,
                character = ch,
                isPlayer = playerRole == Role.SURVIVOR && idx == 0,
                x = spawn.first,
                y = spawn.second,
                item = if (idx == 0 && playerRole == Role.SURVIVOR) SurvivorItem.MEDKIT else SurvivorItem.NONE,
                itemCharges = if (idx == 0 && playerRole == Role.SURVIVOR) 100f else 0f
            )
        }
        killer = KillerEntity(
            type = killerType,
            isPlayer = playerRole == Role.KILLER,
            x = world.killerSpawn.first,
            y = world.killerSpawn.second,
            trapsCarried = if (killerType == KillerType.TRAPPER) 3 else 0,
            hatchetsCarried = if (killerType == KillerType.HUNTRESS) 5 else 0
        )

        if (playerRole == Role.SURVIVOR) {
            categoryBp["Objectives"] = 0
            categoryBp["Survival"] = 0
            categoryBp["Altruism"] = 0
            categoryBp["Boldness"] = 0
            showBanner("REPAIR 5 GENERATORS TO POWER THE EXIT GATES", 3.5f)
        } else {
            categoryBp["Brutality"] = 0
            categoryBp["Deviousness"] = 0
            categoryBp["Hunter"] = 0
            categoryBp["Sacrifice"] = 0
            showBanner("HUNT THE SURVIVORS BEFORE THEY ESCAPE", 3.5f)
        }
    }

    fun playerSurvivor(): SurvivorEntity? = survivors.firstOrNull { it.isPlayer }

    private fun addBp(category: String, amount: Int) {
        if (amount <= 0) return
        categoryBp[category] = (categoryBp[category] ?: 0) + amount
        totalBp += amount
    }

    fun showBanner(text: String, duration: Float = 2.6f) {
        bannerText = text
        bannerTimer = duration
    }

    fun aliveSurvivorCount(): Int =
        survivors.count { it.health != HealthState.SACRIFICED && it.health != HealthState.ESCAPED }

    fun update(dtRaw: Float, input: TrialInput) {
        if (trialEnded || isPaused) return
        val dt = dtRaw.coerceIn(0f, 0.05f)

        if (bannerTimer > 0f) {
            bannerTimer -= dt
            if (bannerTimer <= 0f) bannerText = null
        }

        // Update world timers
        updateParticlesAndMarkers(dt)
        for (w in world.windows) {
            if (w.blockedTimer > 0f) w.blockedTimer = (w.blockedTimer - dt).coerceAtLeast(0f)
        }
        for (c in world.crows) {
            if (c.startledTimer > 0f) c.startledTimer = (c.startledTimer - dt).coerceAtLeast(0f)
        }

        // Regress kicked generators
        for (g in world.generators) {
            g.activeWorkers = 0
            if (g.isRegressing && !g.isCompleted) {
                g.progress = (g.progress - 1.5f * dt).coerceAtLeast(0f)
                if (g.progress <= 0f) g.isRegressing = false
            }
            if (g.progress > 15f && !g.isCompleted) {
                g.sparkTimer -= dt
                if (g.sparkTimer <= 0f) {
                    g.sparkTimer = 0.45f
                    spawnParticles(g.x, g.y - 10f, 0xFFE89B2D, 3)
                }
            }
        }

        // Update hatchet projectiles
        updateHatchets(dt)

        // Update killer cooldowns
        killer.attackCooldown = (killer.attackCooldown - dt).coerceAtLeast(0f)
        killer.lungeTimer = (killer.lungeTimer - dt).coerceAtLeast(0f)
        killer.stunTimer = (killer.stunTimer - dt).coerceAtLeast(0f)
        killer.blindTimer = (killer.blindTimer - dt).coerceAtLeast(0f)
        killer.popTimer = (killer.popTimer - dt).coerceAtLeast(0f)
        killer.auraRevealTimer = (killer.auraRevealTimer - dt).coerceAtLeast(0f)

        // Update player or AI for Killer
        if (killer.isPlayer) {
            updatePlayerKiller(dt, input)
        } else {
            TrialAi.updateAiKiller(killer, this, dt)
        }

        // Update each Survivor
        for (s in survivors) {
            updateSurvivorLifecycle(s, dt)
            if (s.isPlayer) {
                updatePlayerSurvivor(s, dt, input)
            } else {
                TrialAi.updateAiSurvivor(s, this, dt)
            }
        }

        // Update Skill Check needle
        updateSkillCheck(dt, input)

        // Hatch logic: spawns & opens when only 1 non-escaped/non-sacrificed survivor remains
        val remainingInTrial = survivors.count {
            it.health != HealthState.SACRIFICED && it.health != HealthState.ESCAPED
        }
        if (!world.hatch.isVisible && (remainingInTrial <= 1 || gensCompleted >= 5)) {
            world.hatch.isVisible = true
        }
        if (world.hatch.isVisible && !world.hatch.isClosedByKiller && remainingInTrial == 1 && !world.hatch.isOpen) {
            world.hatch.isOpen = true
            showBanner("THE HATCH HAS OPENED!", 3.0f)
            soundEngine.playGateHorn()
        }

        // Endgame Collapse
        if (endgameCollapseActive) {
            val anyDownOrHooked = survivors.any {
                it.health == HealthState.DYING || it.health == HealthState.HOOKED || it.health == HealthState.CARRIED
            }
            val rate = if (anyDownOrHooked) 0.5f else 1.0f
            endgameTimer = (endgameTimer - rate * dt).coerceAtLeast(0f)
            if (endgameTimer <= 0f) {
                for (s in survivors) {
                    if (s.health != HealthState.ESCAPED && s.health != HealthState.SACRIFICED) {
                        s.health = HealthState.SACRIFICED
                    }
                }
            }
        }

        // Heartbeat audio & haptics for Survivor player
        val pSurv = playerSurvivor()
        if (pSurv != null && pSurv.health != HealthState.ESCAPED && pSurv.health != HealthState.SACRIFICED) {
            val intensity = computeTerrorIntensity(pSurv)
            if (intensity > 0.05f) {
                heartbeatTimer -= dt
                if (heartbeatTimer <= 0f) {
                    soundEngine.playHeartbeat(intensity)
                    heartbeatTimer = (1.05f - intensity * 0.65f).coerceIn(0.36f, 1.05f)
                }
            }
        }

        // Check trial end
        val activeSurvivors = survivors.count {
            it.health != HealthState.ESCAPED && it.health != HealthState.SACRIFICED
        }
        if (activeSurvivors == 0) {
            trialEnded = true
        }
    }

    private fun updatePlayerSurvivor(s: SurvivorEntity, dt: Float, input: TrialInput) {
        if (s.health == HealthState.ESCAPED || s.health == HealthState.SACRIFICED) return

        if (input.crouchToggleClicked && s.health in listOf(HealthState.HEALTHY, HealthState.INJURED)) {
            s.isCrouching = !s.isCrouching
        }

        if (s.trappedTimer > 0f) {
            if (input.interactHeld) {
                s.trappedTimer = (s.trappedTimer - 1.8f * dt).coerceAtLeast(0f)
                if (s.trappedTimer <= 0f) releaseFromTrap(s)
            }
            return
        }

        if (s.health == HealthState.CARRIED) {
            if (input.interactHeld || input.skillCheckClicked) {
                s.wiggleProgress = (s.wiggleProgress + 16f * dt).coerceAtMost(100f)
                if (s.wiggleProgress >= 100f) {
                    killer.carryingSurvivorId = null
                    killer.stunTimer = 2.4f
                    s.health = HealthState.INJURED
                    s.wiggleProgress = 0f
                    s.speedBoostTimer = 1.8f
                    addBp("Boldness", 500)
                    showBanner("WIGGLED FREE!", 2.0f)
                }
            }
            return
        }

        if (s.health == HealthState.HOOKED) {
            return
        }

        if (s.inLockerId != null) {
            if (input.lockerClicked || input.secondaryActionClicked || input.interactHeld) {
                exitLocker(s)
            }
            return
        }

        if (s.health == HealthState.DYING) {
            val mag = hypot(input.moveX, input.moveY)
            if (mag > 0.1f) {
                val dx = (input.moveX / mag) * 42f * dt
                val dy = (input.moveY / mag) * 42f * dt
                moveWithCollision(s, dx, dy)
            } else if (input.interactHeld && s.recoverProgress < 95f) {
                s.recoverProgress = (s.recoverProgress + 7.0f * dt).coerceAtMost(95f)
            }
            return
        }

        // Locker entry
        if (input.lockerClicked) {
            val nearLocker = world.lockers.firstOrNull {
                it.occupantId == null && hypot(it.x - s.x, it.y - s.y) < 44f
            }
            if (nearLocker != null) {
                nearLocker.occupantId = s.id
                s.inLockerId = nearLocker.id
                s.x = nearLocker.x
                s.y = nearLocker.y
                return
            }
        }

        // Secondary action: Drop Pallet or Vault Window
        if (input.secondaryActionClicked) {
            val nearPallet = world.pallets.firstOrNull {
                it.state == PalletState.UPRIGHT && hypot(it.x - s.x, it.y - s.y) < 48f
            }
            if (nearPallet != null) {
                dropPallet(s, nearPallet)
                return
            }
            val droppedPallet = world.pallets.firstOrNull {
                it.state == PalletState.DROPPED && hypot(it.x - s.x, it.y - s.y) < 46f
            }
            if (droppedPallet != null) {
                vaultAcross(s, droppedPallet.x, droppedPallet.y, droppedPallet.isVertical)
                return
            }
            val nearWindow = world.windows.firstOrNull {
                it.blockedTimer <= 0f && hypot(it.x - s.x, it.y - s.y) < 48f
            }
            if (nearWindow != null) {
                vaultAcross(s, nearWindow.x, nearWindow.y, nearWindow.isVertical)
                if (s.isSprinting) {
                    emitLoudNoise(nearWindow.x, nearWindow.y, "RUSHED VAULT")
                }
                return
            }
        }

        // Item use (Flashlight / Medkit / Toolbox)
        s.flashlightActive = false
        if (input.itemHeld && s.item != SurvivorItem.NONE && s.itemCharges > 0f) {
            when (s.item) {
                SurvivorItem.MEDKIT -> {
                    if (s.health == HealthState.INJURED) {
                        s.itemCharges = (s.itemCharges - 6f * dt).coerceAtLeast(0f)
                        s.healProgress += 11.5f * dt
                        if (s.healProgress >= 100f) {
                            s.health = HealthState.HEALTHY
                            s.healProgress = 0f
                            addBp("Survival", 400)
                            showBanner("HEALED WITH MED-KIT", 1.8f)
                        }
                        if (s.itemCharges <= 0f) s.item = SurvivorItem.NONE
                        return
                    }
                }
                SurvivorItem.FLASHLIGHT -> {
                    s.flashlightActive = true
                    s.itemCharges = (s.itemCharges - 11f * dt).coerceAtLeast(0f)
                    val distToKiller = hypot(killer.x - s.x, killer.y - s.y)
                    if (distToKiller < 200f && world.hasLineOfSight(s.x, s.y, killer.x, killer.y)) {
                        val angleToKiller = atan2(killer.y - s.y, killer.x - s.x)
                        if (angleDiff(s.facingAngle, angleToKiller) < 0.45f) {
                            killer.blindTimer = (killer.blindTimer + dt * 2.1f).coerceAtMost(2.5f)
                            if (killer.blindTimer >= 1.5f && killer.carryingSurvivorId != null) {
                                val dropped = survivors.firstOrNull { it.id == killer.carryingSurvivorId }
                                killer.carryingSurvivorId = null
                                dropped?.health = HealthState.INJURED
                                dropped?.speedBoostTimer = 1.6f
                                addBp("Boldness", 1000)
                                showBanner("FLASHLIGHT SAVE!", 2.2f)
                            }
                        }
                    }
                    if (s.itemCharges <= 0f) s.item = SurvivorItem.NONE
                }
                SurvivorItem.TOOLBOX -> Unit // Passive boost while repairing
                SurvivorItem.NONE -> Unit
            }
        }

        // Primary Context Interaction
        if (input.interactHeld) {
            val prompt = computeSurvivorPrompt(s)
            when (prompt.first) {
                ContextPromptType.ESCAPE_HATCH -> {
                    escapeThroughHatch(s)
                    return
                }
                ContextPromptType.UNHOOK_ALLY -> {
                    val ally = survivors.firstOrNull {
                        it.id != s.id && it.health == HealthState.HOOKED && hypot(it.x - s.x, it.y - s.y) < 52f
                    }
                    if (ally != null) {
                        unhookSurvivor(s, ally)
                        return
                    }
                }
                ContextPromptType.HEAL_ALLY -> {
                    val ally = survivors.firstOrNull {
                        it.id != s.id && (it.health == HealthState.INJURED || it.health == HealthState.DYING) &&
                            hypot(it.x - s.x, it.y - s.y) < 52f
                    }
                    if (ally != null) {
                        healSurvivorStep(s, ally, dt, isPlayerAction = true)
                        return
                    }
                }
                ContextPromptType.REPAIR_GEN -> {
                    val gen = world.generators.firstOrNull {
                        !it.isCompleted && hypot(it.x - s.x, it.y - s.y) < 58f
                    }
                    if (gen != null) {
                        repairGenStep(s, gen, dt, isPlayerAction = true)
                        return
                    }
                }
                ContextPromptType.OPEN_GATE -> {
                    val gate = world.exitGates.firstOrNull {
                        exitGatesPowered && !it.isOpen && hypot(it.x - s.x, it.y - s.y) < 54f
                    }
                    if (gate != null) {
                        openGateStep(gate, dt, isPlayerAction = true)
                        return
                    }
                }
                ContextPromptType.SEARCH_CHEST -> {
                    val chest = world.chests.firstOrNull {
                        !it.isLooted && hypot(it.x - s.x, it.y - s.y) < 48f
                    }
                    if (chest != null) {
                        chest.searchProgress += 28f * dt
                        if (chest.searchProgress >= 100f) {
                            chest.isLooted = true
                            s.item = chest.containedItem
                            s.itemCharges = chest.containedItem.maxCharges
                            addBp("Boldness", 250)
                            showBanner("FOUND ${chest.containedItem.displayName.uppercase()}", 2.0f)
                        }
                        return
                    }
                }
                ContextPromptType.DISARM_TRAP -> {
                    val trap = world.bearTraps.firstOrNull {
                        it.isArmed && it.trappedSurvivorId == null && hypot(it.x - s.x, it.y - s.y) < 44f
                    }
                    if (trap != null) {
                        trap.isArmed = false
                        addBp("Boldness", 250)
                        showBanner("BEAR TRAP DISARMED", 1.6f)
                        return
                    }
                }
                ContextPromptType.SELF_CARE -> {
                    if (s.health == HealthState.INJURED && playerSurvPerks.contains(SurvivorPerk.SELF_CARE)) {
                        s.healProgress += 5.8f * dt
                        if (s.healProgress >= 100f) {
                            s.health = HealthState.HEALTHY
                            s.healProgress = 0f
                            addBp("Survival", 300)
                            showBanner("SELF-CARE COMPLETE", 1.8f)
                        }
                        return
                    }
                }
                else -> Unit
            }
        }

        // Movement
        val mag = hypot(input.moveX, input.moveY)
        if (mag > 0.08f) {
            val wantSprint = input.isSprinting && !s.isCrouching
            if (wantSprint && playerSurvPerks.contains(SurvivorPerk.SPRINT_BURST) && s.exhaustionTimer <= 0f) {
                s.speedBoostTimer = 3.0f
                s.exhaustionTimer = 35f
            }
            s.isSprinting = wantSprint
            val speed = computeSurvivorSpeed(s)
            val dx = (input.moveX / mag) * speed * dt
            val dy = (input.moveY / mag) * speed * dt
            s.facingAngle = atan2(input.moveY, input.moveX)
            moveWithCollision(s, dx, dy)
            s.animTime += dt * (if (s.isSprinting) 11f else 6f)

            // Check if walked through open Exit Gate boundary!
            checkSurvivorExitBoundary(s)
        } else {
            s.isSprinting = false
        }
    }

    private fun updatePlayerKiller(dt: Float, input: TrialInput) {
        if (killer.stunTimer > 0f) return

        // Power channeling / activation
        when (killer.type) {
            KillerType.WRAITH -> {
                if (input.powerHeld) {
                    killer.isChannelingPower = true
                    killer.cloakChannelProgress += 72f * dt
                    if (killer.cloakChannelProgress >= 100f) {
                        killer.cloakChannelProgress = 0f
                        killer.isCloaked = !killer.isCloaked
                        soundEngine.playWailingBell()
                        if (!killer.isCloaked) {
                            killer.lungeTimer = 0.85f // Uncloak speed burst!
                        }
                    }
                } else {
                    killer.isChannelingPower = false
                    killer.cloakChannelProgress = 0f
                }
            }
            KillerType.TRAPPER -> {
                if (input.powerHeld && killer.trapsCarried > 0 && killer.attackCooldown <= 0f) {
                    world.bearTraps.add(
                        BearTrapObj(
                            id = world.bearTraps.size + 10,
                            x = killer.x + cos(killer.facingAngle) * 24f,
                            y = killer.y + sin(killer.facingAngle) * 24f,
                            isArmed = true
                        )
                    )
                    killer.trapsCarried -= 1
                    killer.attackCooldown = 1.1f
                    addBp("Deviousness", 150)
                    showBanner("BEAR TRAP ARMED", 1.4f)
                }
            }
            KillerType.HUNTRESS -> {
                if (input.powerHeld && killer.hatchetsCarried > 0 && killer.attackCooldown <= 0f) {
                    throwHatchet()
                    killer.attackCooldown = 0.9f
                }
            }
        }

        // Basic Slash Attack
        if (input.attackClicked && killer.attackCooldown <= 0f && !killer.isCloaked && killer.carryingSurvivorId == null) {
            performKillerAttack(isLunge = true)
        }

        // Context Interact (Pick up, Hook, Break Pallet, Kick Gen, Close Hatch, Reload, Pick up Trap)
        if (input.interactHeld && killer.attackCooldown <= 0f) {
            val prompt = computeKillerPrompt()
            when (prompt.first) {
                ContextPromptType.HOOK_SURVIVOR -> {
                    val hook = world.hooks.firstOrNull {
                        it.hookedSurvivorId == null && !it.isSabotaged && hypot(it.x - killer.x, it.y - killer.y) < 52f
                    }
                    if (hook != null) hookCarriedSurvivor(hook)
                }
                ContextPromptType.PICKUP_SURVIVOR -> {
                    val target = survivors.firstOrNull {
                        (it.health == HealthState.DYING || it.trappedTimer > 0f) &&
                            hypot(it.x - killer.x, it.y - killer.y) < 52f
                    }
                    if (target != null) pickUpSurvivor(target)
                }
                ContextPromptType.BREAK_PALLET -> {
                    val pallet = world.pallets.firstOrNull {
                        it.state == PalletState.DROPPED && hypot(it.x - killer.x, it.y - killer.y) < 52f
                    }
                    if (pallet != null) {
                        breakPallet(pallet)
                        val mult = if (playerKillerPerks.contains(KillerPerk.BRUTAL_STRENGTH)) 0.7f else 1.0f
                        killer.attackCooldown = 1.6f * mult
                    }
                }
                ContextPromptType.KICK_GEN -> {
                    val gen = world.generators.firstOrNull {
                        !it.isCompleted && it.progress > 1f && !it.isRegressing && hypot(it.x - killer.x, it.y - killer.y) < 58f
                    }
                    if (gen != null) {
                        kickGenerator(gen)
                        val mult = if (playerKillerPerks.contains(KillerPerk.BRUTAL_STRENGTH)) 0.7f else 1.0f
                        killer.attackCooldown = 1.1f * mult
                    }
                }
                ContextPromptType.CLOSE_HATCH -> {
                    if (world.hatch.isOpen && hypot(world.hatch.x - killer.x, world.hatch.y - killer.y) < 50f) {
                        world.hatch.isOpen = false
                        world.hatch.isClosedByKiller = true
                        exitGatesPowered = true
                        endgameCollapseActive = true
                        soundEngine.playGateHorn()
                        addBp("Deviousness", 350)
                        showBanner("HATCH CLOSED — ENDGAME COLLAPSE BEGINS!", 2.8f)
                    }
                }
                ContextPromptType.RELOAD_HATCHETS -> {
                    if (killer.type == KillerType.HUNTRESS &&
                        world.lockers.any { hypot(it.x - killer.x, it.y - killer.y) < 52f }
                    ) {
                        killer.hatchetsCarried = 5
                        killer.attackCooldown = 1.1f
                        showBanner("HATCHETS RELOADED (5/5)", 1.5f)
                    }
                }
                ContextPromptType.SEARCH_LOCKER -> {
                    val locker = world.lockers.firstOrNull { hypot(it.x - killer.x, it.y - killer.y) < 50f }
                    if (locker != null) {
                        val occId = locker.occupantId
                        if (occId != null) {
                            val caught = survivors.firstOrNull { it.id == occId }
                            locker.occupantId = null
                            if (caught != null) {
                                caught.inLockerId = null
                                caught.health = HealthState.CARRIED
                                killer.carryingSurvivorId = caught.id
                                addBp("Brutality", 500)
                                showBanner("GRABBED FROM LOCKER!", 2.2f)
                            }
                        } else {
                            killer.attackCooldown = 0.9f
                        }
                    }
                }
                ContextPromptType.PICKUP_TRAP -> {
                    val trap = world.bearTraps.firstOrNull {
                        it.trappedSurvivorId == null && hypot(it.x - killer.x, it.y - killer.y) < 46f
                    }
                    if (trap != null) {
                        world.bearTraps.remove(trap)
                        killer.trapsCarried += 1
                        killer.attackCooldown = 0.6f
                    }
                }
                else -> Unit
            }
        }

        // Secondary action: Killer vaults window
        if (input.secondaryActionClicked) {
            val nearWindow = world.windows.firstOrNull { hypot(it.x - killer.x, it.y - killer.y) < 48f }
            if (nearWindow != null) {
                vaultWindowAsKiller(nearWindow)
                return
            }
        }

        // Movement
        val mag = hypot(input.moveX, input.moveY)
        if (mag > 0.08f) {
            val speed = computeKillerSpeed()
            val dx = (input.moveX / mag) * speed * dt
            val dy = (input.moveY / mag) * speed * dt
            killer.facingAngle = atan2(input.moveY, input.moveX)
            moveKillerWithCollision(dx, dy)
            killer.animTime += dt * 7.5f
        }
    }

    private fun updateSurvivorLifecycle(s: SurvivorEntity, dt: Float) {
        if (s.speedBoostTimer > 0f) s.speedBoostTimer = (s.speedBoostTimer - dt).coerceAtLeast(0f)
        if (s.exhaustionTimer > 0f) s.exhaustionTimer = (s.exhaustionTimer - dt).coerceAtLeast(0f)
        if (s.enduranceTimer > 0f) s.enduranceTimer = (s.enduranceTimer - dt).coerceAtLeast(0f)

        // Check Bear Traps
        if ((s.health == HealthState.HEALTHY || s.health == HealthState.INJURED) && s.trappedTimer <= 0f) {
            val steppedTrap = world.bearTraps.firstOrNull {
                it.isArmed && it.trappedSurvivorId == null && hypot(it.x - s.x, it.y - s.y) < 18f
            }
            if (steppedTrap != null) {
                steppedTrap.trappedSurvivorId = s.id
                s.trappedTimer = 6.5f
                if (s.health == HealthState.HEALTHY) s.health = HealthState.INJURED
                emitLoudNoise(steppedTrap.x, steppedTrap.y, "BEAR TRAP")
                soundEngine.playHit()
                if (killer.isPlayer) addBp("Deviousness", 500)
                if (s.isPlayer) showBanner("CAUGHT IN A BEAR TRAP!", 2.2f)
            }
        }

        // Check Crows
        for (c in world.crows) {
            if (c.startledTimer <= 0f && !s.isCrouching && hypot(c.x - s.x, c.y - s.y) < 44f) {
                c.startledTimer = 4.0f
            }
        }

        // Scratch marks & Blood pools
        if (s.isPlayer || !s.isPlayer) {
            if (s.isSprinting && s.health in listOf(HealthState.HEALTHY, HealthState.INJURED)) {
                scratchEmitTimer -= dt
                if (scratchEmitTimer <= 0f) {
                    scratchEmitTimer = 0.22f
                    scratchMarks.add(ScratchMark(s.x + Random.nextFloat() * 14f - 7f, s.y + Random.nextFloat() * 14f - 7f))
                }
            }
            if (s.health == HealthState.INJURED || s.health == HealthState.DYING) {
                bloodEmitTimer -= dt
                if (bloodEmitTimer <= 0f) {
                    bloodEmitTimer = 0.9f
                    bloodPools.add(BloodPool(s.x, s.y))
                }
            }
        }

        if (s.health == HealthState.DYING) {
            s.bleedoutTimer -= dt
            if (s.bleedoutTimer <= 0f) {
                s.health = HealthState.SACRIFICED
            }
        } else if (s.health == HealthState.CARRIED) {
            s.x = killer.x + cos(killer.facingAngle + PI.toFloat() * 0.5f) * 14f
            s.y = killer.y + sin(killer.facingAngle + PI.toFloat() * 0.5f) * 14f
        } else if (s.health == HealthState.HOOKED) {
            val drain = if (s.hookStage == 1) 1.65f else 2.2f
            s.hookProgress -= drain * dt
            if (s.hookStage == 1 && s.hookProgress <= 50f) {
                s.hookStage = 2
                if (s.isPlayer) showBanner("ENTITY SUMMONED — HOLD ON!", 2.2f)
            }
            if (s.hookProgress <= 0f) {
                s.hookProgress = 0f
                s.health = HealthState.SACRIFICED
                world.hooks.firstOrNull { it.hookedSurvivorId == s.id }?.hookedSurvivorId = null
                if (killer.isPlayer) addBp("Sacrifice", 700)
                soundEngine.playHookClang()
            }
        }
    }

    private fun checkSurvivorExitBoundary(s: SurvivorEntity) {
        if (s.x < world.tileSize * 0.85f || s.x > world.worldWidth - world.tileSize * 0.85f) {
            s.health = HealthState.ESCAPED
            if (s.isPlayer) {
                addBp("Survival", 5000)
                showBanner("ESCAPED THROUGH THE EXIT GATE!", 3.0f)
            }
        }
    }

    fun repairGenStep(s: SurvivorEntity, gen: GeneratorObj, dt: Float, isPlayerAction: Boolean) {
        if (gen.isCompleted) return
        gen.isRegressing = false
        gen.activeWorkers += 1
        var rate = 4.6f
        if (s.item == SurvivorItem.TOOLBOX && s.itemCharges > 0f) {
            rate *= 1.45f
            s.itemCharges = (s.itemCharges - 4f * dt).coerceAtLeast(0f)
            if (s.itemCharges <= 0f) s.item = SurvivorItem.NONE
        }
        if (s.isPlayer && playerSurvPerks.contains(SurvivorPerk.SPINE_CHILL) && isSpineChillActive(s)) {
            rate *= 1.12f
        }
        gen.progress = (gen.progress + rate * dt).coerceAtMost(100f)

        if (isPlayerAction) {
            addBp("Objectives", if (Random.nextFloat() < 0.25f) 5 else 0)
            if (!skillCheck.active) {
                skillCheckCooldown -= dt
                if (skillCheckCooldown <= 0f) {
                    triggerSkillCheck(SkillCheckKind.GENERATOR, genId = gen.id, healTargetId = null)
                    skillCheckCooldown = Random.nextFloat() * 4.5f + 5.5f
                }
            }
        }

        if (gen.progress >= 100f) {
            completeGenerator(gen, s)
        }
    }

    private fun completeGenerator(gen: GeneratorObj, finisher: SurvivorEntity) {
        if (gen.isCompleted) return
        gen.isCompleted = true
        gen.progress = 100f
        gensCompleted = world.generators.count { it.isCompleted }.coerceAtMost(5)
        soundEngine.playGeneratorComplete()
        spawnParticles(gen.x, gen.y - 12f, 0xFFFFC145, 16)
        emitLoudNoise(gen.x, gen.y, "GENERATOR COMPLETE")
        if (finisher.isPlayer) addBp("Objectives", 1250)

        if (gensCompleted >= 5 && !exitGatesPowered) {
            exitGatesPowered = true
            soundEngine.playGateHorn()
            showBanner("ALL GENERATORS POWERED — OPEN AN EXIT GATE!", 3.6f)
            // Adrenaline perk activation!
            val pSurv = playerSurvivor()
            if (pSurv != null && playerSurvPerks.contains(SurvivorPerk.ADRENALINE)) {
                if (pSurv.health == HealthState.INJURED) pSurv.health = HealthState.HEALTHY
                pSurv.speedBoostTimer = 5.0f
                showBanner("ADRENALINE SURGE!", 2.5f)
            }
        } else {
            showBanner("GENERATOR REPAIRED (${5 - gensCompleted} LEFT)", 2.2f)
        }
    }

    fun healSurvivorStep(healer: SurvivorEntity, target: SurvivorEntity, dt: Float, isPlayerAction: Boolean) {
        if (target.health != HealthState.INJURED && target.health != HealthState.DYING) return
        var rate = 9.5f
        if (healer.item == SurvivorItem.MEDKIT && healer.itemCharges > 0f) {
            rate *= 1.4f
            healer.itemCharges = (healer.itemCharges - 3.5f * dt).coerceAtLeast(0f)
        }
        if (target.health == HealthState.DYING) {
            target.recoverProgress += rate * dt
            if (target.recoverProgress >= 100f) {
                target.health = HealthState.INJURED
                target.recoverProgress = 0f
                if (healer.isPlayer) addBp("Altruism", 400)
            }
        } else {
            target.healProgress += rate * dt
            if (isPlayerAction && !skillCheck.active) {
                skillCheckCooldown -= dt
                if (skillCheckCooldown <= 0f) {
                    triggerSkillCheck(SkillCheckKind.HEAL, genId = null, healTargetId = target.id)
                    skillCheckCooldown = Random.nextFloat() * 4f + 4.5f
                }
            }
            if (target.healProgress >= 100f) {
                target.health = HealthState.HEALTHY
                target.healProgress = 0f
                if (healer.isPlayer) addBp("Altruism", 500)
            }
        }
    }

    fun unhookSurvivor(rescuer: SurvivorEntity, hooked: SurvivorEntity) {
        world.hooks.firstOrNull { it.hookedSurvivorId == hooked.id }?.hookedSurvivorId = null
        hooked.health = HealthState.INJURED
        hooked.speedBoostTimer = 1.6f
        if (rescuer.isPlayer) {
            addBp("Altruism", 1500)
            if (playerSurvPerks.contains(SurvivorPerk.BORROWED_TIME)) {
                hooked.enduranceTimer = 10f
                hooked.speedBoostTimer = 3.0f
            }
        }
        emitLoudNoise(hooked.x, hooked.y, "UNHOOK")
        soundEngine.playHookClang()
        showBanner("${hooked.character.displayName.uppercase()} UNHOOKED!", 2.0f)
    }

    fun openGateStep(gate: ExitGateObj, dt: Float, isPlayerAction: Boolean) {
        if (!exitGatesPowered || gate.isOpen) return
        gate.switchProgress = (gate.switchProgress + 11f * dt).coerceAtMost(100f)
        if (gate.switchProgress >= 100f) {
            gate.isOpen = true
            soundEngine.playGateHorn()
            if (isPlayerAction) addBp("Objectives", 1250)
            if (!endgameCollapseActive) {
                endgameCollapseActive = true
                showBanner("EXIT GATE OPEN — ENDGAME COLLAPSE STARTED!", 3.2f)
            }
        }
    }

    fun escapeThroughHatch(s: SurvivorEntity) {
        if (!world.hatch.isOpen) return
        s.health = HealthState.ESCAPED
        if (s.isPlayer) {
            addBp("Survival", 7000)
            showBanner("ESCAPED THROUGH THE HATCH!", 3.0f)
        }
    }

    fun releaseFromTrap(s: SurvivorEntity) {
        s.trappedTimer = 0f
        world.bearTraps.firstOrNull { it.trappedSurvivorId == s.id }?.let {
            it.trappedSurvivorId = null
            it.isArmed = false
        }
    }

    fun exitLocker(s: SurvivorEntity) {
        val locker = world.lockers.firstOrNull { it.id == s.inLockerId }
        locker?.occupantId = null
        s.inLockerId = null
    }

    fun dropPallet(s: SurvivorEntity, p: PalletObj) {
        p.state = PalletState.DROPPED
        soundEngine.playPalletSlam()
        val distToKiller = hypot(killer.x - p.x, killer.y - p.y)
        if (distToKiller < 58f) {
            killer.stunTimer = 2.3f
            if (killer.carryingSurvivorId != null) {
                val dropped = survivors.firstOrNull { it.id == killer.carryingSurvivorId }
                killer.carryingSurvivorId = null
                dropped?.health = HealthState.INJURED
                dropped?.speedBoostTimer = 1.8f
            }
            if (s.isPlayer) addBp("Boldness", 1000)
            showBanner("KILLER STUNNED!", 1.8f)
        } else {
            if (s.isPlayer) addBp("Boldness", 200)
        }
    }

    private fun vaultAcross(s: SurvivorEntity, obsX: Float, obsY: Float, isVertical: Boolean) {
        val push = 38f
        if (isVertical) {
            s.x = if (s.x < obsX) obsX + push else obsX - push
        } else {
            s.y = if (s.y < obsY) obsY + push else obsY - push
        }
        s.animTime += 0.3f
    }

    private fun vaultWindowAsKiller(w: WindowObj) {
        val push = 40f
        if (w.isVertical) {
            killer.x = if (killer.x < w.x) w.x + push else w.x - push
        } else {
            killer.y = if (killer.y < w.y) w.y + push else w.y - push
        }
        if (killer.isPlayer && playerKillerPerks.contains(KillerPerk.BAMBOOZLE)) {
            w.blockedTimer = 12f
            showBanner("WINDOW BLOCKED BY ENTITY", 1.5f)
        }
        killer.attackCooldown = if (playerKillerPerks.contains(KillerPerk.BAMBOOZLE)) 0.65f else 0.9f
    }

    fun performKillerAttack(isLunge: Boolean) {
        soundEngine.playSlash()
        if (isLunge) killer.lungeTimer = 0.24f
        val reach = 56f
        val hitX = killer.x + cos(killer.facingAngle) * 28f
        val hitY = killer.y + sin(killer.facingAngle) * 28f
        val target = survivors.firstOrNull {
            (it.health == HealthState.HEALTHY || it.health == HealthState.INJURED) &&
                it.inLockerId == null &&
                hypot(it.x - hitX, it.y - hitY) < reach
        }
        if (target != null) {
            damageSurvivor(target, isBasicAttack = true)
            killer.attackCooldown = 1.9f // Weapon wipe cooldown
        } else {
            killer.attackCooldown = 0.95f
        }
    }

    fun throwHatchet() {
        if (killer.hatchetsCarried <= 0) return
        killer.hatchetsCarried -= 1
        val speed = 430f
        hatchets.add(
            HatchetProjectile(
                id = Random.nextInt(),
                x = killer.x + cos(killer.facingAngle) * 20f,
                y = killer.y + sin(killer.facingAngle) * 20f,
                vx = cos(killer.facingAngle) * speed,
                vy = sin(killer.facingAngle) * speed
            )
        )
        soundEngine.playSlash()
    }

    private fun damageSurvivor(s: SurvivorEntity, isBasicAttack: Boolean) {
        soundEngine.playHit()
        spawnParticles(s.x, s.y, 0xFFD91E36, 12)
        if (s.enduranceTimer > 0f) {
            s.enduranceTimer = 0f
            s.speedBoostTimer = 2.0f
            showBanner("ENDURANCE PROTECTION HIT!", 1.8f)
            return
        }
        val noedActive = isBasicAttack && gensCompleted >= 5 &&
            (killer.isPlayer && playerKillerPerks.contains(KillerPerk.HEX_NOED))

        if (s.health == HealthState.HEALTHY && !noedActive) {
            s.health = HealthState.INJURED
            s.speedBoostTimer = 2.0f
            if (killer.isPlayer) addBp("Brutality", 300)
        } else {
            s.health = HealthState.DYING
            s.recoverProgress = 0f
            if (killer.isPlayer) addBp("Brutality", 500)
            if (s.isPlayer) showBanner("DYING STATE — RECOVER OR FIND HELP", 2.4f)
        }
    }

    fun pickUpSurvivor(s: SurvivorEntity) {
        s.trappedTimer = 0f
        world.bearTraps.firstOrNull { it.trappedSurvivorId == s.id }?.let {
            it.trappedSurvivorId = null
            it.isArmed = false
        }
        s.health = HealthState.CARRIED
        s.wiggleProgress = 0f
        killer.carryingSurvivorId = s.id
        if (killer.isPlayer) addBp("Hunter", 200)
    }

    fun hookCarriedSurvivor(hook: HookObj) {
        val carriedId = killer.carryingSurvivorId ?: return
        val s = survivors.firstOrNull { it.id == carriedId } ?: return
        killer.carryingSurvivorId = null
        hook.hookedSurvivorId = s.id
        s.x = hook.x
        s.y = hook.y
        s.hookStage += 1
        s.health = HealthState.HOOKED
        if (s.hookStage >= 3) {
            s.hookProgress = 0f
            s.health = HealthState.SACRIFICED
            hook.hookedSurvivorId = null
        } else if (s.hookStage == 2) {
            s.hookProgress = 50f
        } else {
            s.hookProgress = 100f
        }
        soundEngine.playHookClang()
        emitLoudNoise(hook.x, hook.y, "SURVIVOR HOOKED")
        if (killer.isPlayer) {
            val bpBonus = if (playerKillerPerks.contains(KillerPerk.BARBECUE)) 625 else 500
            addBp("Sacrifice", bpBonus)
            if (playerKillerPerks.contains(KillerPerk.BARBECUE)) {
                killer.auraRevealTimer = 4.5f
                showBanner("BBQ & CHILLI: AURAS REVEALED", 2.0f)
            }
            if (playerKillerPerks.contains(KillerPerk.POP_GOES)) {
                killer.popTimer = 35f
            }
        }
    }

    fun kickGenerator(gen: GeneratorObj) {
        var regressAmt = 5f
        if (killer.isPlayer && killer.popTimer > 0f && playerKillerPerks.contains(KillerPerk.POP_GOES)) {
            regressAmt = 20f
            killer.popTimer = 0f
            showBanner("POP GOES THE WEASEL (-20%)", 2.0f)
        }
        gen.progress = (gen.progress - regressAmt).coerceAtLeast(0f)
        gen.isRegressing = gen.progress > 0f
        soundEngine.playExplosion()
        spawnParticles(gen.x, gen.y - 8f, 0xFFFF3B54, 8)
        if (killer.isPlayer) addBp("Brutality", 150)
    }

    fun breakPallet(pallet: PalletObj) {
        pallet.state = PalletState.BROKEN
        soundEngine.playPalletSlam()
        spawnParticles(pallet.x, pallet.y, 0xFF8B5A2B, 10)
        if (killer.isPlayer) addBp("Brutality", 150)
    }

    private fun triggerSkillCheck(kind: SkillCheckKind, genId: Int?, healTargetId: Int?) {
        soundEngine.playSkillCheckWarning()
        val start = Random.nextFloat() * 140f + 130f
        skillCheck = SkillCheckState(
            active = true,
            kind = kind,
            needleAngleDeg = 0f,
            targetStartDeg = start,
            targetWidthDeg = 48f,
            greatWidthDeg = 14f
        )
        skillCheckGenId = genId
        skillCheckHealTargetId = healTargetId
    }

    private fun updateSkillCheck(dt: Float, input: TrialInput) {
        if (!skillCheck.active) return
        val nextAngle = skillCheck.needleAngleDeg + 290f * dt
        if (input.skillCheckClicked) {
            val a = nextAngle
            val greatEnd = skillCheck.targetStartDeg + skillCheck.greatWidthDeg
            val goodEnd = skillCheck.targetStartDeg + skillCheck.targetWidthDeg
            if (a in skillCheck.targetStartDeg..greatEnd) {
                soundEngine.playSkillCheckGreat()
                applySkillCheckOutcome(great = true, missed = false)
            } else if (a in skillCheck.targetStartDeg..goodEnd) {
                soundEngine.playSkillCheckGood()
                applySkillCheckOutcome(great = false, missed = false)
            } else {
                soundEngine.playExplosion()
                applySkillCheckOutcome(great = false, missed = true)
            }
            skillCheck = SkillCheckState(active = false)
            return
        }
        if (nextAngle >= 360f) {
            soundEngine.playExplosion()
            applySkillCheckOutcome(great = false, missed = true)
            skillCheck = SkillCheckState(active = false)
        } else {
            skillCheck = skillCheck.copy(needleAngleDeg = nextAngle)
        }
    }

    private fun applySkillCheckOutcome(great: Boolean, missed: Boolean) {
        when (skillCheck.kind) {
            SkillCheckKind.GENERATOR -> {
                val gen = world.generators.firstOrNull { it.id == skillCheckGenId } ?: return
                if (missed) {
                    gen.progress = (gen.progress - 10f).coerceAtLeast(0f)
                    emitLoudNoise(gen.x, gen.y, "MISSED SKILL CHECK")
                    spawnParticles(gen.x, gen.y - 10f, 0xFFFF3B54, 12)
                    showBanner("GENERATOR EXPLOSION (-10%)", 1.8f)
                } else if (great) {
                    gen.progress = (gen.progress + 5.5f).coerceAtMost(100f)
                    addBp("Objectives", 300)
                    showBanner("GREAT SKILL CHECK! (+300 BP)", 1.3f)
                    if (gen.progress >= 100f) {
                        playerSurvivor()?.let { completeGenerator(gen, it) }
                    }
                } else {
                    addBp("Objectives", 100)
                }
            }
            SkillCheckKind.HEAL -> {
                val target = survivors.firstOrNull { it.id == skillCheckHealTargetId } ?: return
                if (missed) {
                    target.healProgress = (target.healProgress - 10f).coerceAtLeast(0f)
                    emitLoudNoise(target.x, target.y, "FAILED HEAL")
                } else if (great) {
                    target.healProgress = (target.healProgress + 12f).coerceAtMost(100f)
                    addBp("Altruism", 250)
                } else {
                    addBp("Altruism", 100)
                }
            }
            SkillCheckKind.STRUGGLE -> Unit
        }
    }

    private fun updateHatchets(dt: Float) {
        val it = hatchets.iterator()
        while (it.hasNext()) {
            val h = it.next()
            h.x += h.vx * dt
            h.y += h.vy * dt
            h.life -= dt
            if (h.life <= 0f || world.blocksProjectile(h.x, h.y)) {
                spawnParticles(h.x, h.y, 0xFFB0BAC9, 5)
                it.remove()
                continue
            }
            val hitSurv = survivors.firstOrNull {
                (it.health == HealthState.HEALTHY || it.health == HealthState.INJURED) &&
                    it.inLockerId == null &&
                    hypot(it.x - h.x, it.y - h.y) < 20f
            }
            if (hitSurv != null) {
                damageSurvivor(hitSurv, isBasicAttack = false)
                it.remove()
            }
        }
    }

    private fun updateParticlesAndMarkers(dt: Float) {
        scratchMarks.removeAll { it.life -= dt; it.life <= 0f }
        bloodPools.removeAll { it.life -= dt; it.life <= 0f }
        loudNoises.removeAll { it.life -= dt; it.life <= 0f }
        particles.removeAll {
            it.x += it.vx * dt
            it.y += it.vy * dt
            it.life -= dt
            it.life <= 0f
        }
    }

    private fun spawnParticles(x: Float, y: Float, colorHex: Long, count: Int) {
        repeat(count) {
            val angle = Random.nextFloat() * 2f * PI.toFloat()
            val spd = Random.nextFloat() * 75f + 25f
            particles.add(
                ParticleFx(
                    x = x,
                    y = y,
                    vx = cos(angle) * spd,
                    vy = sin(angle) * spd,
                    life = 0.45f,
                    maxLife = 0.45f,
                    colorHex = colorHex,
                    size = Random.nextFloat() * 3f + 2.5f
                )
            )
        }
    }

    fun emitLoudNoise(x: Float, y: Float, label: String) {
        loudNoises.add(LoudNoisePing(x, y, label))
    }

    private fun computeSurvivorSpeed(s: SurvivorEntity): Float {
        if (s.isCrouching) return 80f
        var spd = if (s.isSprinting) 148f else 98f
        if (s.speedBoostTimer > 0f) spd *= 1.48f
        return spd
    }

    private fun computeKillerSpeed(): Float {
        var spd = killer.type.moveSpeed
        if (killer.isCloaked) spd *= 1.28f
        if (killer.lungeTimer > 0f) spd *= 1.38f
        if (killer.carryingSurvivorId != null) spd *= 0.85f
        if (killer.isPlayer && gensCompleted >= 5 && playerKillerPerks.contains(KillerPerk.HEX_NOED)) {
            spd *= 1.08f
        }
        return spd
    }

    fun moveSurvivorTowards(s: SurvivorEntity, tx: Float, ty: Float, sprint: Boolean, dt: Float) {
        val dx = tx - s.x
        val dy = ty - s.y
        val d = hypot(dx, dy)
        if (d < 2f) return
        s.isSprinting = sprint
        s.facingAngle = atan2(dy, dx)
        val spd = computeSurvivorSpeed(s)
        moveWithCollision(s, (dx / d) * spd * dt, (dy / d) * spd * dt)
        s.animTime += dt * (if (sprint) 10f else 6f)
        checkSurvivorExitBoundary(s)
    }

    fun moveKillerTowards(k: KillerEntity, tx: Float, ty: Float, dt: Float) {
        val dx = tx - k.x
        val dy = ty - k.y
        val d = hypot(dx, dy)
        if (d < 2f) return
        k.facingAngle = atan2(dy, dx)
        val spd = computeKillerSpeed()
        moveKillerWithCollision(dx / d * spd * dt, dy / d * spd * dt)
        k.animTime += dt * 7f
    }

    private fun moveWithCollision(s: SurvivorEntity, dx: Float, dy: Float) {
        val r = 13f
        if (!world.isBlockedForEntity(s.x + dx, s.y, r, isKiller = false)) s.x += dx
        if (!world.isBlockedForEntity(s.x, s.y + dy, r, isKiller = false)) s.y += dy
    }

    private fun moveKillerWithCollision(dx: Float, dy: Float) {
        val r = 15f
        if (!world.isBlockedForEntity(killer.x + dx, killer.y, r, isKiller = true)) killer.x += dx
        if (!world.isBlockedForEntity(killer.x, killer.y + dy, r, isKiller = true)) killer.y += dy
    }

    private fun computeTerrorIntensity(s: SurvivorEntity): Float {
        if (killer.isCloaked) return 0f
        val d = hypot(killer.x - s.x, killer.y - s.y)
        val maxR = killer.type.terrorRadius
        return (1f - (d / maxR)).coerceIn(0f, 1f)
    }

    private fun isSpineChillActive(s: SurvivorEntity): Boolean {
        val d = hypot(killer.x - s.x, killer.y - s.y)
        if (d > 380f) return false
        val angleFromKiller = atan2(s.y - killer.y, s.x - killer.x)
        return angleDiff(killer.facingAngle, angleFromKiller) < 0.55f
    }

    private fun angleDiff(a: Float, b: Float): Float {
        var diff = abs(a - b) % (2f * PI.toFloat())
        if (diff > PI.toFloat()) diff = 2f * PI.toFloat() - diff
        return diff
    }

    private fun computeSurvivorPrompt(s: SurvivorEntity): Pair<ContextPromptType, String> {
        if (s.trappedTimer > 0f) return ContextPromptType.DISARM_TRAP to "FREE SELF"
        if (s.health == HealthState.CARRIED) return ContextPromptType.WIGGLE_FREE to "WIGGLE"
        if (s.health == HealthState.DYING) return ContextPromptType.RECOVER_SELF to "RECOVER"
        if (s.inLockerId != null) return ContextPromptType.EXIT_LOCKER to "EXIT LOCKER"

        if (world.hatch.isOpen && hypot(world.hatch.x - s.x, world.hatch.y - s.y) < 46f) {
            return ContextPromptType.ESCAPE_HATCH to "ENTER HATCH"
        }
        if (survivors.any { it.id != s.id && it.health == HealthState.HOOKED && hypot(it.x - s.x, it.y - s.y) < 52f }) {
            return ContextPromptType.UNHOOK_ALLY to "UNHOOK"
        }
        if (survivors.any {
                it.id != s.id && (it.health == HealthState.INJURED || it.health == HealthState.DYING) &&
                    hypot(it.x - s.x, it.y - s.y) < 52f
            }
        ) {
            return ContextPromptType.HEAL_ALLY to "HEAL ALLY"
        }
        if (world.bearTraps.any { it.isArmed && it.trappedSurvivorId == null && hypot(it.x - s.x, it.y - s.y) < 44f }) {
            return ContextPromptType.DISARM_TRAP to "DISARM TRAP"
        }
        if (world.generators.any { !it.isCompleted && hypot(it.x - s.x, it.y - s.y) < 58f }) {
            return ContextPromptType.REPAIR_GEN to "REPAIR"
        }
        if (exitGatesPowered && world.exitGates.any { !it.isOpen && hypot(it.x - s.x, it.y - s.y) < 54f }) {
            return ContextPromptType.OPEN_GATE to "OPEN GATE"
        }
        if (world.chests.any { !it.isLooted && hypot(it.x - s.x, it.y - s.y) < 48f }) {
            return ContextPromptType.SEARCH_CHEST to "SEARCH CHEST"
        }
        if (s.health == HealthState.INJURED && playerSurvPerks.contains(SurvivorPerk.SELF_CARE)) {
            return ContextPromptType.SELF_CARE to "SELF-CARE"
        }
        return ContextPromptType.NONE to ""
    }

    private fun computeKillerPrompt(): Pair<ContextPromptType, String> {
        if (killer.carryingSurvivorId != null) {
            if (world.hooks.any { it.hookedSurvivorId == null && !it.isSabotaged && hypot(it.x - killer.x, it.y - killer.y) < 52f }) {
                return ContextPromptType.HOOK_SURVIVOR to "HOOK"
            }
            return ContextPromptType.NONE to ""
        }
        if (survivors.any { (it.health == HealthState.DYING || it.trappedTimer > 0f) && hypot(it.x - killer.x, it.y - killer.y) < 52f }) {
            return ContextPromptType.PICKUP_SURVIVOR to "PICK UP"
        }
        if (world.pallets.any { it.state == PalletState.DROPPED && hypot(it.x - killer.x, it.y - killer.y) < 52f }) {
            return ContextPromptType.BREAK_PALLET to "BREAK PALLET"
        }
        if (world.generators.any { !it.isCompleted && it.progress > 1f && !it.isRegressing && hypot(it.x - killer.x, it.y - killer.y) < 58f }) {
            return ContextPromptType.KICK_GEN to "DAMAGE GEN"
        }
        if (world.hatch.isOpen && hypot(world.hatch.x - killer.x, world.hatch.y - killer.y) < 50f) {
            return ContextPromptType.CLOSE_HATCH to "CLOSE HATCH"
        }
        if (killer.type == KillerType.TRAPPER &&
            world.bearTraps.any { it.trappedSurvivorId == null && hypot(it.x - killer.x, it.y - killer.y) < 46f }
        ) {
            return ContextPromptType.PICKUP_TRAP to "TAKE TRAP"
        }
        if (world.lockers.any { hypot(it.x - killer.x, it.y - killer.y) < 50f }) {
            return if (killer.type == KillerType.HUNTRESS && killer.hatchetsCarried < 5) {
                ContextPromptType.RELOAD_HATCHETS to "RELOAD"
            } else {
                ContextPromptType.SEARCH_LOCKER to "CHECK LOCKER"
            }
        }
        return ContextPromptType.NONE to ""
    }

    fun buildHudState(): TrialHudState {
        val pSurv = playerSurvivor()
        var primary = ContextPromptType.NONE to ""
        var secondary = ContextPromptType.NONE to ""
        var lockerPrompt = ""
        var activeProgress: Float? = null
        var activeLabel = ""

        if (playerRole == Role.SURVIVOR && pSurv != null) {
            primary = computeSurvivorPrompt(pSurv)
            if (pSurv.inLockerId == null) {
                if (world.pallets.any { it.state == PalletState.UPRIGHT && hypot(it.x - pSurv.x, it.y - pSurv.y) < 48f }) {
                    secondary = ContextPromptType.DROP_PALLET to "DROP PALLET"
                } else if (world.pallets.any { it.state == PalletState.DROPPED && hypot(it.x - pSurv.x, it.y - pSurv.y) < 46f } ||
                    world.windows.any { it.blockedTimer <= 0f && hypot(it.x - pSurv.x, it.y - pSurv.y) < 48f }
                ) {
                    secondary = ContextPromptType.VAULT_WINDOW to "VAULT"
                }
                if (world.lockers.any { it.occupantId == null && hypot(it.x - pSurv.x, it.y - pSurv.y) < 44f }) {
                    lockerPrompt = "HIDE"
                }
            } else {
                lockerPrompt = "EXIT"
            }
            when (primary.first) {
                ContextPromptType.REPAIR_GEN -> {
                    val g = world.generators.firstOrNull { !it.isCompleted && hypot(it.x - pSurv.x, it.y - pSurv.y) < 58f }
                    if (g != null) {
                        activeProgress = g.progress / 100f
                        activeLabel = "REPAIRING GENERATOR ${(g.progress).toInt()}%"
                    }
                }
                ContextPromptType.OPEN_GATE -> {
                    val gate = world.exitGates.firstOrNull { !it.isOpen && hypot(it.x - pSurv.x, it.y - pSurv.y) < 54f }
                    if (gate != null) {
                        activeProgress = gate.switchProgress / 100f
                        activeLabel = "POWERING EXIT GATE ${(gate.switchProgress).toInt()}%"
                    }
                }
                ContextPromptType.HEAL_ALLY -> {
                    val ally = survivors.firstOrNull { it.id != pSurv.id && hypot(it.x - pSurv.x, it.y - pSurv.y) < 52f }
                    if (ally != null) {
                        val pct = if (ally.health == HealthState.DYING) ally.recoverProgress else ally.healProgress
                        activeProgress = pct / 100f
                        activeLabel = "HEALING ${ally.character.displayName.uppercase()} ${pct.toInt()}%"
                    }
                }
                ContextPromptType.SEARCH_CHEST -> {
                    val ch = world.chests.firstOrNull { !it.isLooted && hypot(it.x - pSurv.x, it.y - pSurv.y) < 48f }
                    if (ch != null) {
                        activeProgress = ch.searchProgress / 100f
                        activeLabel = "SEARCHING CHEST ${ch.searchProgress.toInt()}%"
                    }
                }
                else -> Unit
            }
            if (pSurv.health == HealthState.CARRIED) {
                activeProgress = pSurv.wiggleProgress / 100f
                activeLabel = "WIGGLE ${pSurv.wiggleProgress.toInt()}%"
            } else if (pSurv.health == HealthState.DYING && pSurv.recoverProgress > 0f) {
                activeProgress = pSurv.recoverProgress / 100f
                activeLabel = "RECOVERY ${pSurv.recoverProgress.toInt()}%"
            }
        } else {
            primary = computeKillerPrompt()
            if (world.windows.any { hypot(it.x - killer.x, it.y - killer.y) < 48f }) {
                secondary = ContextPromptType.VAULT_WINDOW to "VAULT"
            }
            if (killer.isChannelingPower) {
                activeProgress = killer.cloakChannelProgress / 100f
                activeLabel = if (killer.isCloaked) "UNCLOAKING..." else "CLOAKING..."
            }
        }

        return TrialHudState(
            playerRole = playerRole,
            gensRemaining = (5 - gensCompleted).coerceAtLeast(0),
            exitGatesPowered = exitGatesPowered,
            endgameCollapseActive = endgameCollapseActive,
            endgameCollapseSeconds = endgameTimer,
            hatchOpen = world.hatch.isOpen,
            terrorIntensity = pSurv?.let { computeTerrorIntensity(it) } ?: 0f,
            spineChillLit = pSurv != null && playerSurvPerks.contains(SurvivorPerk.SPINE_CHILL) && isSpineChillActive(pSurv),
            isCrouching = pSurv?.isCrouching ?: false,
            isExhausted = (pSurv?.exhaustionTimer ?: 0f) > 0f,
            exhaustionRemaining = pSurv?.exhaustionTimer ?: 0f,
            isCloaked = killer.isCloaked,
            cloakProgress = killer.cloakChannelProgress / 100f,
            trapsCarried = killer.trapsCarried,
            hatchetsCarried = killer.hatchetsCarried,
            playerHealth = pSurv?.health ?: HealthState.HEALTHY,
            playerItem = pSurv?.item ?: SurvivorItem.NONE,
            playerItemCharges = pSurv?.itemCharges ?: 0f,
            primaryPrompt = primary.first,
            primaryPromptLabel = primary.second,
            secondaryPrompt = secondary.first,
            secondaryPromptLabel = secondary.second,
            lockerPromptLabel = lockerPrompt,
            activeProgress = activeProgress,
            activeProgressLabel = activeLabel,
            skillCheck = skillCheck,
            statusBanner = bannerText,
            survivors = survivors.map {
                SurvivorHudItem(
                    id = it.id,
                    name = it.character.displayName,
                    isPlayer = it.isPlayer,
                    health = it.health,
                    hookStage = it.hookStage,
                    hookProgress = it.hookProgress,
                    bleedoutProgress = (it.bleedoutTimer / 120f).coerceIn(0f, 1f)
                )
            },
            totalBloodpoints = totalBp,
            trialEnded = trialEnded,
            isPaused = isPaused
        )
    }

    fun buildMatchSummary(): MatchSummary {
        val escaped = survivors.count { it.health == HealthState.ESCAPED }
        val sacrificed = survivors.count { it.health == HealthState.SACRIFICED }
        val pSurv = playerSurvivor()

        val (title, subtitle) = if (playerRole == Role.SURVIVOR) {
            if (pSurv?.health == HealthState.ESCAPED) {
                "ESCAPED" to "You outlasted ${killerType.displayName} and fled into the dawn."
            } else {
                "SACRIFICED" to "The Entity claimed you inside ${profile.selectedMap.realmName}."
            }
        } else {
            when (sacrificed) {
                4 -> "MERCILESS KILLER" to "Not a single Survivor escaped your hunting grounds."
                3 -> "RUTHLESS KILLER" to "The Entity is deeply pleased with your hunt."
                2 -> "BRUTAL KILLER" to "Two Survivors fell to your blade."
                1 -> "ENTITY DISPLEASED" to "Too many Survivors slipped past the Exit Gates."
                else -> "ENTITY DISPLEASED" to "All four Survivors escaped into the fog."
            }
        }

        return MatchSummary(
            role = playerRole,
            verdictTitle = title,
            verdictSubtitle = subtitle,
            escapedCount = escaped,
            sacrificedCount = sacrificed,
            gensCompleted = gensCompleted,
            categoryScores = categoryBp.entries.map { it.key to it.value },
            totalBpEarned = totalBp,
            mapName = profile.selectedMap.displayName
        )
    }
}
