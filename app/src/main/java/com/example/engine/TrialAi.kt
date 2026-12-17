package com.example.engine

import com.example.model.HealthState
import com.example.model.KillerEntity
import com.example.model.KillerType
import com.example.model.PalletState
import com.example.model.SurvivorEntity
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/**
 * Encapsulates AI decision making for both bot Survivors and bot Killer
 * so TrialEngine remains clean and modular.
 */
object TrialAi {

    fun updateAiSurvivor(
        s: SurvivorEntity,
        engine: TrialEngine,
        dt: Float
    ) {
        if (s.health == HealthState.ESCAPED || s.health == HealthState.SACRIFICED) return
        if (s.health == HealthState.CARRIED || s.health == HealthState.HOOKED) return

        if (s.health == HealthState.DYING) {
            if (s.recoverProgress < 95f) {
                s.recoverProgress = (s.recoverProgress + 5.5f * dt).coerceAtMost(95f)
            }
            return
        }

        if (s.trappedTimer > 0f) {
            s.trappedTimer = (s.trappedTimer - dt).coerceAtLeast(0f)
            if (s.trappedTimer <= 0f) {
                engine.releaseFromTrap(s)
            }
            return
        }

        if (s.inLockerId != null) {
            val killerDist = hypot(engine.killer.x - s.x, engine.killer.y - s.y)
            if (killerDist > 260f) {
                engine.exitLocker(s)
            }
            return
        }

        s.aiActionCooldown = (s.aiActionCooldown - dt).coerceAtLeast(0f)
        s.aiRetargetTimer -= dt

        val killer = engine.killer
        val killerDist = hypot(killer.x - s.x, killer.y - s.y)
        val effectiveTerror = if (killer.isCloaked) 110f else killer.type.terrorRadius

        // 1. Flee if Killer is close!
        if (killerDist < effectiveTerror * 0.78f) {
            s.isCrouching = false
            // Drop pallet if Killer is close and pallet is right next to us
            if (killerDist < 120f && s.aiActionCooldown <= 0f) {
                val nearPallet = engine.world.pallets.firstOrNull {
                    it.state == PalletState.UPRIGHT && hypot(it.x - s.x, it.y - s.y) < 42f
                }
                if (nearPallet != null) {
                    engine.dropPallet(s, nearPallet)
                    s.aiActionCooldown = 1.4f
                    return
                }
            }
            val awayAngle = atan2(s.y - killer.y, s.x - killer.x)
            val fleeTargetX = (s.x + cos(awayAngle) * 220f).coerceIn(80f, engine.world.worldWidth - 80f)
            val fleeTargetY = (s.y + sin(awayAngle) * 220f).coerceIn(80f, engine.world.worldHeight - 80f)
            val step = engine.world.nextStepTowards(s.x, s.y, fleeTargetX, fleeTargetY)
            engine.moveSurvivorTowards(s, step.first, step.second, sprint = true, dt = dt)
            return
        }

        // 2. If Exit Gates are open, run out!
        val openGate = engine.world.exitGates.firstOrNull { it.isOpen }
        if (openGate != null) {
            val escapeX = if (openGate.isLeftWall) 16f else engine.world.worldWidth - 16f
            val escapeY = 12.5f * engine.world.tileSize
            val step = engine.world.nextStepTowards(s.x, s.y, escapeX, escapeY)
            engine.moveSurvivorTowards(s, step.first, step.second, sprint = true, dt = dt)
            return
        }

        // 3. Rescue hooked teammate if Killer is not camping closely
        val hookedAlly = engine.survivors.firstOrNull {
            it.id != s.id && it.health == HealthState.HOOKED &&
                hypot(killer.x - it.x, killer.y - it.y) > 150f
        }
        if (hookedAlly != null) {
            val dist = hypot(hookedAlly.x - s.x, hookedAlly.y - s.y)
            if (dist < 46f) {
                engine.unhookSurvivor(s, hookedAlly)
            } else {
                val step = engine.world.nextStepTowards(s.x, s.y, hookedAlly.x, hookedAlly.y)
                engine.moveSurvivorTowards(s, step.first, step.second, sprint = dist > 180f, dt = dt)
            }
            return
        }

        // 4. Heal dying or injured teammate nearby
        val hurtAlly = engine.survivors.firstOrNull {
            it.id != s.id && (it.health == HealthState.DYING || it.health == HealthState.INJURED) &&
                hypot(killer.x - it.x, killer.y - it.y) > 190f
        }
        if (hurtAlly != null && hypot(hurtAlly.x - s.x, hurtAlly.y - s.y) < 260f) {
            val dist = hypot(hurtAlly.x - s.x, hurtAlly.y - s.y)
            if (dist < 44f) {
                engine.healSurvivorStep(s, hurtAlly, dt, isPlayerAction = false)
            } else {
                val step = engine.world.nextStepTowards(s.x, s.y, hurtAlly.x, hurtAlly.y)
                engine.moveSurvivorTowards(s, step.first, step.second, sprint = false, dt = dt)
            }
            return
        }

        // 5. Open Exit Gate if all 5 gens done
        if (engine.gensCompleted >= 5) {
            val gate = engine.world.exitGates.minByOrNull { hypot(it.x - s.x, it.y - s.y) }
            if (gate != null) {
                val dist = hypot(gate.x - s.x, gate.y - s.y)
                if (dist < 48f) {
                    engine.openGateStep(gate, dt, isPlayerAction = false)
                } else {
                    val step = engine.world.nextStepTowards(s.x, s.y, gate.x, gate.y)
                    engine.moveSurvivorTowards(s, step.first, step.second, sprint = true, dt = dt)
                }
                return
            }
        }

        // 6. Hatch escape if last survivor and hatch is open
        if (engine.world.hatch.isOpen && engine.aliveSurvivorCount() == 1) {
            val dist = hypot(engine.world.hatch.x - s.x, engine.world.hatch.y - s.y)
            if (dist < 38f) {
                engine.escapeThroughHatch(s)
            } else {
                val step = engine.world.nextStepTowards(s.x, s.y, engine.world.hatch.x, engine.world.hatch.y)
                engine.moveSurvivorTowards(s, step.first, step.second, sprint = true, dt = dt)
            }
            return
        }

        // 7. Repair nearest incomplete Generator
        val targetGen = engine.world.generators
            .filter { !it.isCompleted }
            .minByOrNull { hypot(it.x - s.x, it.y - s.y) + (if (it.id == s.id % 4) -90f else 0f) }

        if (targetGen != null) {
            val dist = hypot(targetGen.x - s.x, targetGen.y - s.y)
            if (dist < 54f) {
                engine.repairGenStep(s, targetGen, dt, isPlayerAction = false)
            } else {
                val step = engine.world.nextStepTowards(s.x, s.y, targetGen.x, targetGen.y)
                engine.moveSurvivorTowards(s, step.first, step.second, sprint = false, dt = dt)
            }
        }
    }

    fun updateAiKiller(
        k: KillerEntity,
        engine: TrialEngine,
        dt: Float
    ) {
        if (k.stunTimer > 0f || k.blindTimer > 0f) return
        k.aiDecisionTimer -= dt

        // Carrying a survivor -> walk straight to nearest unoccupied Hook!
        val carriedId = k.carryingSurvivorId
        if (carriedId != null) {
            val hook = engine.world.hooks
                .filter { it.hookedSurvivorId == null && !it.isSabotaged }
                .minByOrNull { hypot(it.x - k.x, it.y - k.y) }
            if (hook != null) {
                val dist = hypot(hook.x - k.x, hook.y - k.y)
                if (dist < 46f) {
                    engine.hookCarriedSurvivor(hook)
                } else {
                    val step = engine.world.nextStepTowards(k.x, k.y, hook.x, hook.y)
                    engine.moveKillerTowards(k, step.first, step.second, dt)
                }
            }
            return
        }

        // Pick up any nearby Dying survivor
        val dyingTarget = engine.survivors.firstOrNull {
            it.health == HealthState.DYING && hypot(it.x - k.x, it.y - k.y) < 180f
        }
        if (dyingTarget != null && k.attackCooldown <= 0f) {
            val dist = hypot(dyingTarget.x - k.x, dyingTarget.y - k.y)
            if (dist < 44f) {
                engine.pickUpSurvivor(dyingTarget)
            } else {
                val step = engine.world.nextStepTowards(k.x, k.y, dyingTarget.x, dyingTarget.y)
                engine.moveKillerTowards(k, step.first, step.second, dt)
            }
            return
        }

        // Break dropped pallet blocking path
        val blockingPallet = engine.world.pallets.firstOrNull {
            it.state == PalletState.DROPPED && hypot(it.x - k.x, it.y - k.y) < 48f
        }
        if (blockingPallet != null && k.attackCooldown <= 0f) {
            engine.breakPallet(blockingPallet)
            k.attackCooldown = 1.6f
            return
        }

        // Spot closest visible healthy/injured Survivor
        val visibleSurvivors = engine.survivors.filter {
            (it.health == HealthState.HEALTHY || it.health == HealthState.INJURED) &&
                it.inLockerId == null &&
                hypot(it.x - k.x, it.y - k.y) < (if (it.isCrouching) 210f else 330f) &&
                engine.world.hasLineOfSight(k.x, k.y, it.x, it.y)
        }
        val chaseTarget = visibleSurvivors.minByOrNull { hypot(it.x - k.x, it.y - k.y) }
            ?: k.aiChaseTargetId?.let { id ->
                engine.survivors.firstOrNull {
                    it.id == id && (it.health == HealthState.HEALTHY || it.health == HealthState.INJURED) &&
                        hypot(it.x - k.x, it.y - k.y) < 360f
                }
            }

        if (chaseTarget != null) {
            k.aiChaseTargetId = chaseTarget.id
            // Wraith uncloaks before attacking
            if (k.type == KillerType.WRAITH && k.isCloaked) {
                val dist = hypot(chaseTarget.x - k.x, chaseTarget.y - k.y)
                if (dist < 130f) {
                    k.isCloaked = false
                    k.attackCooldown = 0.8f
                    engine.soundEngine.playWailingBell()
                    return
                }
            }

            val dist = hypot(chaseTarget.x - k.x, chaseTarget.y - k.y)
            // Huntress throws hatchet at medium range
            if (k.type == KillerType.HUNTRESS && k.hatchetsCarried > 0 && dist in 95f..250f && k.attackCooldown <= 0f) {
                if (engine.world.hasLineOfSight(k.x, k.y, chaseTarget.x, chaseTarget.y)) {
                    k.facingAngle = atan2(chaseTarget.y - k.y, chaseTarget.x - k.x)
                    engine.throwHatchet()
                    k.attackCooldown = 1.35f
                    return
                }
            }

            if (dist < 46f && k.attackCooldown <= 0f && !k.isCloaked) {
                k.facingAngle = atan2(chaseTarget.y - k.y, chaseTarget.x - k.x)
                engine.performKillerAttack(isLunge = true)
            } else {
                val step = engine.world.nextStepTowards(k.x, k.y, chaseTarget.x, chaseTarget.y)
                engine.moveKillerTowards(k, step.first, step.second, dt)
            }
            return
        }

        k.aiChaseTargetId = null

        // Wraith cloaks when patrolling
        if (k.type == KillerType.WRAITH && !k.isCloaked && k.aiDecisionTimer <= 0f) {
            k.isCloaked = true
            k.aiDecisionTimer = 3.0f
            engine.soundEngine.playWailingBell()
        }

        // Huntress reloads if out of hatchets
        if (k.type == KillerType.HUNTRESS && k.hatchetsCarried == 0) {
            val locker = engine.world.lockers.minByOrNull { hypot(it.x - k.x, it.y - k.y) }
            if (locker != null) {
                val dist = hypot(locker.x - k.x, locker.y - k.y)
                if (dist < 46f) {
                    k.hatchetsCarried = 5
                    k.attackCooldown = 1.0f
                } else {
                    val step = engine.world.nextStepTowards(k.x, k.y, locker.x, locker.y)
                    engine.moveKillerTowards(k, step.first, step.second, dt)
                }
                return
            }
        }

        // Investigate latest Loud Noise or Scratch Marks
        val noise = engine.loudNoises.lastOrNull()
        val scratch = if (noise == null) engine.scratchMarks.lastOrNull() else null
        val targetX: Float
        val targetY: Float

        if (noise != null) {
            targetX = noise.x
            targetY = noise.y
        } else if (scratch != null && Random.nextFloat() < 0.7f) {
            targetX = scratch.x
            targetY = scratch.y
        } else {
            val incompleteGens = engine.world.generators.filter { !it.isCompleted }
            if (incompleteGens.isNotEmpty()) {
                val gen = incompleteGens[k.aiPatrolIndex % incompleteGens.size]
                if (hypot(gen.x - k.x, gen.y - k.y) < 60f) {
                    if (gen.progress > 10f && !gen.isRegressing && k.attackCooldown <= 0f) {
                        engine.kickGenerator(gen)
                        k.attackCooldown = 1.1f
                    }
                    k.aiPatrolIndex = (k.aiPatrolIndex + 1) % incompleteGens.size
                }
                targetX = gen.x
                targetY = gen.y
            } else {
                val gate = engine.world.exitGates[k.aiPatrolIndex % engine.world.exitGates.size]
                if (hypot(gate.x - k.x, gate.y - k.y) < 70f) {
                    k.aiPatrolIndex = (k.aiPatrolIndex + 1) % engine.world.exitGates.size
                }
                targetX = gate.x
                targetY = gate.y
            }
        }

        val step = engine.world.nextStepTowards(k.x, k.y, targetX, targetY)
        engine.moveKillerTowards(k, step.first, step.second, dt)
    }
}
