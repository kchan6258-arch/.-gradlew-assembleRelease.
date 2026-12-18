        if (s.health == HealthState.INJURED || s.health == HealthState.DYING) {
            if (s.character.isImmortal) {
                s.health = HealthState.HEALTHY
                s.healProgress = 0f
                s.recoverProgress = 0f
                s.trappedTimer = 0f
            }
        }

        if (s.health == HealthState.DYING) {
            s.bleedoutTimer = (s.bleedoutTimer - dt).coerceAtLeast(0f)
            if (s.bleedoutTimer <= 0f) {
                s.health = HealthState.SACRIFICED
            }
        } else if (s.health == HealthState.CARRIED) {
            s.x = killer.x - cos(killer.facingAngle) * 14f
            s.y = killer.y - sin(killer.facingAngle) * 14f
        } else if (s.health == HealthState.HOOKED) {
            if (s.character.isImmortal) {
                val hook = world.hooks.firstOrNull { it.hookedSurvivorId == s.id }
                hook?.hookedSurvivorId = null
                s.health = HealthState.HEALTHY
                s.hookProgress = 100f
                s.speedBoostTimer = 2.0f
                showBanner("AKEYIRA BROKE FREE — IMMORTAL!", 2.2f)
                return
            }
            val drainRate = if (s.hookStage == 1) 1.55f else 2.25f
            s.hookProgress = (s.hookProgress - drainRate * dt).coerceAtLeast(0f)
            if (s.hookProgress <= 50f && s.hookStage == 1) {
                s.hookStage = 2
            }
            if (s.hookProgress <= 0f) {
                val hook = world.hooks.firstOrNull { it.hookedSurvivorId == s.id }
                hook?.hookedSurvivorId = null
                s.health = HealthState.SACRIFICED
                if (killer.isPlayer) addBp("Sacrifice", 700)
                if (s.isPlayer) showBanner("SACRIFICED TO THE ENTITY", 2.8f)
            }
        }
    }

    private fun updateHatchets(dt: Float) {
        val iter = hatchets.iterator()
        while (iter.hasNext()) {
            val h = iter.next()
            h.x += h.vx * dt
            h.y += h.vy * dt
            h.life -= dt
            if (h.life <= 0f || world.blocksProjectile(h.x, h.y)) {
                iter.remove()
                continue
            }
            val hitSurv = survivors.firstOrNull {
                it.inLockerId == null &&
                    (it.health == HealthState.HEALTHY || it.health == HealthState.INJURED) &&
                    hypot(it.x - h.x, it.y - h.y) < 20f
            }
            if (hitSurv != null) {
                iter.remove()
                if (hitSurv.character.isImmortal) {
                    hitSurv.speedBoostTimer = 1.8f
                    spawnParticles(hitSurv.x, hitSurv.y, 0xFFFF4081, 12)
                    showBanner("AKEYIRA IS IMMORTAL!", 1.8f)
                } else {
                    damageSurvivor(hitSurv, instantDown = false)
                    if (killer.isPlayer) addBp("Deviousness", 350)
                }
            }
        }
    }

    private fun updateParticlesAndMarkers(dt: Float) {
        val sIter = scratchMarks.iterator()
        while (sIter.hasNext()) {
            val m = sIter.next()
            m.life -= dt
            if (m.life <= 0f) sIter.remove()
        }
        val bIter = bloodPools.iterator()
        while (bIter.hasNext()) {
            val b = bIter.next()
            b.life -= dt
            if (b.life <= 0f) bIter.remove()
        }
        val nIter = loudNoises.iterator()
        while (nIter.hasNext()) {
            val n = nIter.next()
            n.life -= dt
            if (n.life <= 0f) nIter.remove()
        }
        val pIter = particles.iterator()
        while (pIter.hasNext()) {
            val p = pIter.next()
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.life -= dt
            if (p.life <= 0f) pIter.remove()
        }
    }

    private fun updateSkillCheck(dt: Float, input: TrialInput) {
        if (!skillCheck.active) return
        val nextAngle = skillCheck.needleAngleDeg + 255f * dt
        if (input.skillCheckClicked) {
            val start = skillCheck.targetStartDeg
            val greatEnd = start + skillCheck.greatWidthDeg
            val goodEnd = start + skillCheck.targetWidthDeg
            when {
                nextAngle in start..greatEnd -> {
                    soundEngine.playSkillCheckSuccess(great = true)
                    if (skillCheck.kind == SkillCheckKind.GENERATOR) {
                        world.generators.firstOrNull { it.id == skillCheckGenId }?.let {
                            it.progress = (it.progress + 4.5f).coerceAtMost(100f)
                        }
                        addBp("Objectives", 300)
                        showBanner("GREAT SKILL CHECK! (+4.5%)", 1.3f)
                    } else {
                        survivors.firstOrNull { it.id == skillCheckHealTargetId }?.let {
                            it.healProgress = (it.healProgress + 8f).coerceAtMost(100f)
                        }
                        addBp("Altruism", 250)
                    }
                }
                nextAngle in start..goodEnd -> {
                    soundEngine.playSkillCheckSuccess(great = false)
                    addBp("Objectives", 100)
                }
                else -> {
                    triggerSkillCheckFail()
                }
            }
            skillCheck = SkillCheckState(active = false)
            return
        }
        if (nextAngle >= 360f) {
            triggerSkillCheckFail()
            skillCheck = SkillCheckState(active = false)
        } else {
            skillCheck = skillCheck.copy(needleAngleDeg = nextAngle)
        }
    }

    private fun triggerSkillCheckFail() {
        soundEngine.playSkillCheckFail()
        if (skillCheck.kind == SkillCheckKind.GENERATOR) {
            world.generators.firstOrNull { it.id == skillCheckGenId }?.let { g ->
                g.progress = (g.progress - 7f).coerceAtLeast(0f)
                emitLoudNoise(g.x, g.y, "GENERATOR EXPLOSION")
                spawnParticles(g.x, g.y, 0xFFFF3B54, 10)
            }
        } else {
            survivors.firstOrNull { it.id == skillCheckHealTargetId }?.let { ally ->
                ally.healProgress = (ally.healProgress - 8f).coerceAtLeast(0f)
                emitLoudNoise(ally.x, ally.y, "FAILED HEAL")
            }
        }
    }

    private fun maybeTriggerSkillCheck(kind: SkillCheckKind, genId: Int?, healTargetId: Int?, dt: Float) {
        if (skillCheck.active) return
        skillCheckCooldown -= dt
        if (skillCheckCooldown <= 0f) {
            skillCheckCooldown = Random.nextFloat() * 4.5f + 4.0f
            skillCheckGenId = genId
            skillCheckHealTargetId = healTargetId
            skillCheck = SkillCheckState(
                active = true,
                kind = kind,
                needleAngleDeg = 0f,
                targetStartDeg = Random.nextFloat() * 165f + 115f,
                targetWidthDeg = 50f,
                greatWidthDeg = 15f
            )
        }
    }

    fun repairGenStep(s: SurvivorEntity, g: GeneratorObj, dt: Float, isPlayerAction: Boolean) {
        if (g.isCompleted) return
        g.isRegressing = false
        g.activeWorkers += 1

        var rate = 5.4f
        if (s.item == SurvivorItem.TOOLBOX && s.itemCharges > 0f) {
            rate *= 1.35f
            s.itemCharges = (s.itemCharges - 7f * dt).coerceAtLeast(0f)
            if (s.itemCharges <= 0f) s.item = SurvivorItem.NONE
        }
        if (s.isPlayer && playerSurvPerks.contains(SurvivorPerk.SPINE_CHILL) && isKillerLookingAt(s)) {
            rate *= 1.12f
        }
        g.progress = (g.progress + rate * dt).coerceAtMost(100f)

        if (isPlayerAction) {
            addBp("Objectives", (18f * dt).toInt().coerceAtLeast(1))
            maybeTriggerSkillCheck(SkillCheckKind.GENERATOR, genId = g.id, healTargetId = null, dt = dt)
        }

        if (g.progress >= 100f && !g.isCompleted) {
            g.isCompleted = true
            gensCompleted = world.generators.count { it.isCompleted }
            soundEngine.playGenComplete()
            emitLoudNoise(g.x, g.y, "GENERATOR COMPLETED")
            spawnParticles(g.x, g.y, 0xFF43E888, 16)
            if (s.isPlayer) addBp("Objectives", 1000)

            if (gensCompleted >= 5 && !exitGatesPowered) {
                exitGatesPowered = true
                world.hatch.isVisible = true
                soundEngine.playGateHorn()
                showBanner("5 GENERATORS REPAIRED — EXIT GATES POWERED!", 3.4f)

                val p = playerSurvivor()
                if (p != null && playerSurvPerks.contains(SurvivorPerk.ADRENALINE)) {
                    if (p.health == HealthState.INJURED) p.health = HealthState.HEALTHY
                    p.speedBoostTimer = 4.0f
                }
            }
        }
    }

    fun healSurvivorStep(healer: SurvivorEntity, target: SurvivorEntity, dt: Float, isPlayerAction: Boolean) {
        if (target.health != HealthState.INJURED && target.health != HealthState.DYING) return
        var rate = 8.5f
        if (healer.item == SurvivorItem.MEDKIT && healer.itemCharges > 0f) {
            rate *= 1.4f
            healer.itemCharges = (healer.itemCharges - 6f * dt).coerceAtLeast(0f)
            if (healer.itemCharges <= 0f) healer.item = SurvivorItem.NONE
        }
        if (target.health == HealthState.DYING) {
            target.recoverProgress = (target.recoverProgress + rate * dt).coerceAtMost(100f)
            if (target.recoverProgress >= 100f) {
                target.health = HealthState.INJURED
                target.recoverProgress = 0f
                if (isPlayerAction) addBp("Altruism", 400)
                showBanner("${target.character.displayName.uppercase()} REVIVED!", 1.8f)
            }
        } else {
            target.healProgress = (target.healProgress + rate * dt).coerceAtMost(100f)
            if (isPlayerAction) {
                maybeTriggerSkillCheck(SkillCheckKind.HEAL, genId = null, healTargetId = target.id, dt = dt)
            }
            if (target.healProgress >= 100f) {
                target.health = HealthState.HEALTHY
                target.healProgress = 0f
                if (isPlayerAction) addBp("Altruism", 500)
                showBanner("HEALED ${target.character.displayName.uppercase()}!", 1.8f)
            }
        }
    }

    fun unhookSurvivor(rescuer: SurvivorEntity, hooked: SurvivorEntity) {
        val hook = world.hooks.firstOrNull { it.hookedSurvivorId == hooked.id }
        hook?.hookedSurvivorId = null
        hooked.health = HealthState.INJURED
        hooked.speedBoostTimer = 2.0f
        if (rescuer.isPlayer && playerSurvPerks.contains(SurvivorPerk.BORROWED_TIME)) {
            hooked.enduranceTimer = 10f
            hooked.speedBoostTimer = 3.5f
        }
        if (rescuer.isPlayer) addBp("Altruism", 1000)
        emitLoudNoise(hooked.x, hooked.y, "UNHOOKED")
        showBanner("${hooked.character.displayName.uppercase()} UNHOOKED!", 2.0f)
    }

    fun openGateStep(gate: ExitGateObj, dt: Float, isPlayerAction: Boolean) {
        if (!exitGatesPowered || gate.isOpen) return
        gate.switchProgress = (gate.switchProgress + 11.5f * dt).coerceAtMost(100f)
        if (gate.switchProgress >= 100f) {
            gate.isOpen = true
            soundEngine.playGateHorn()
            if (!endgameCollapseActive) {
                endgameCollapseActive = true
                endgameTimer = 120f
            }
            if (isPlayerAction) addBp("Objectives", 1000)
            showBanner("EXIT GATE OPEN — ESCAPE NOW!", 3.0f)
        }
    }

    fun escapeThroughHatch(s: SurvivorEntity) {
        if (!world.hatch.isOpen) return
        s.health = HealthState.ESCAPED
        if (s.isPlayer) {
            addBp("Survival", 5000)
            addBp("Objectives", 2000)
            showBanner("ESCAPED THROUGH THE HATCH!", 3.0f)
        }
    }

    fun dropPallet(s: SurvivorEntity, p: PalletObj) {
        if (p.state != PalletState.UPRIGHT) return
        p.state = PalletState.DROPPED
        soundEngine.playPalletDrop()
        if (hypot(killer.x - p.x, killer.y - p.y) < 54f && killer.stunTimer <= 0f) {
            killer.stunTimer = 2.4f
            if (killer.carryingSurvivorId != null) {
                val dropped = survivors.firstOrNull { it.id == killer.carryingSurvivorId }
                killer.carryingSurvivorId = null
                dropped?.health = HealthState.INJURED
                dropped?.speedBoostTimer = 1.6f
                if (s.isPlayer) addBp("Boldness", 1000)
                showBanner("PALLET STUN SAVE!", 2.2f)
            } else {
                if (s.isPlayer) addBp("Boldness", 500)
                showBanner("KILLER STUNNED!", 1.6f)
            }
        }
    }

    fun vaultAcross(s: SurvivorEntity, objX: Float, objY: Float, isVertical: Boolean) {
        val dirX = if (isVertical) (if (s.x < objX) 1f else -1f) else 0f
        val dirY = if (!isVertical) (if (s.y < objY) 1f else -1f) else 0f
        val nx = objX + dirX * 34f
        val ny = objY + dirY * 34f
        if (!world.isBlockedForEntity(nx, ny, radius = 12f, isKiller = false, treatDroppedPalletsAsSolid = false)) {
            s.x = nx
            s.y = ny
            s.speedBoostTimer = maxOf(s.speedBoostTimer, 0.35f)
        }
    }

    fun vaultWindowAsKiller(w: WindowObj) {
        val dirX = if (w.isVertical) (if (killer.x < w.x) 1f else -1f) else 0f
        val dirY = if (!w.isVertical) (if (killer.y < w.y) 1f else -1f) else 0f
        val nx = w.x + dirX * 36f
        val ny = w.y + dirY * 36f
        if (!world.isBlockedForEntity(nx, ny, radius = 14f, isKiller = true)) {
            killer.x = nx
            killer.y = ny
            val mult = if (playerKillerPerks.contains(KillerPerk.BAMBOOZLE)) 0.8f else 1.0f
            killer.attackCooldown = 1.0f * mult
            if (playerKillerPerks.contains(KillerPerk.BAMBOOZLE)) {
                w.blockedTimer = 12f
            }
        }
    }

    fun exitLocker(s: SurvivorEntity) {
        val locker = world.lockers.firstOrNull { it.id == s.inLockerId }
        locker?.occupantId = null
        s.inLockerId = null
        s.x += 22f
    }

    fun performKillerAttack(isLunge: Boolean) {
        killer.attackCooldown = 1.65f
        if (isLunge) killer.lungeTimer = 0.28f
        soundEngine.playSlash()

        val reach = if (isLunge) 58f else 44f
        val target = survivors
            .filter {
                it.inLockerId == null &&
                    (it.health == HealthState.HEALTHY || it.health == HealthState.INJURED) &&
                    hypot(it.x - killer.x, it.y - killer.y) <= reach
            }
            .minByOrNull { hypot(it.x - killer.x, it.y - killer.y) }

        if (target != null) {
            val angleToTarget = atan2(target.y - killer.y, target.x - killer.x)
            if (angleDiff(killer.facingAngle, angleToTarget) < 1.15f) {
                val instantDown = exitGatesPowered && playerKillerPerks.contains(KillerPerk.HEX_NOED)
                damageSurvivor(target, instantDown = instantDown)
                killer.attackCooldown = 2.1f
            }
        }
    }

    fun damageSurvivor(s: SurvivorEntity, instantDown: Boolean = false) {
        if (s.character.isImmortal) {
            s.health = HealthState.HEALTHY
            s.healProgress = 0f
            s.recoverProgress = 0f
            s.speedBoostTimer = 2.0f
            spawnParticles(s.x, s.y, 0xFFFF4081, 14)
            showBanner("AKEYIRA IS IMMORTAL — CANNOT BE HARMED!", 2.0f)
            return
        }

        soundEngine.playHit()
        spawnParticles(s.x, s.y, 0xFFD91E36, 12)

        if (s.enduranceTimer > 0f) {
            s.enduranceTimer = 0f
            s.speedBoostTimer = 2.2f
            showBanner("ENDURANCE PROTECTED HIT!", 1.8f)
            return
        }

        if (instantDown || s.health == HealthState.INJURED) {
            s.health = HealthState.DYING
            s.recoverProgress = 0f
            if (killer.isPlayer) addBp("Brutality", 400)
            if (s.isPlayer) showBanner("YOU ARE DYING — CRAWL & RECOVER!", 2.4f)
        } else if (s.health == HealthState.HEALTHY) {
            s.health = HealthState.INJURED
            s.healProgress = 0f
            s.speedBoostTimer = 2.0f
            if (killer.isPlayer) addBp("Brutality", 300)
        }
    }

    fun pickUpSurvivor(s: SurvivorEntity) {
        if (s.character.isImmortal) {
            s.health = HealthState.HEALTHY
            s.trappedTimer = 0f
            showBanner("AKEYIRA CANNOT BE CAPTURED!", 2.0f)
            return
        }
        val trap = world.bearTraps.firstOrNull { it.trappedSurvivorId == s.id }
        trap?.trappedSurvivorId = null
        trap?.isArmed = false
        s.trappedTimer = 0f
        s.health = HealthState.CARRIED
        s.wiggleProgress = 0f
        killer.carryingSurvivorId = s.id
        killer.attackCooldown = 0.7f
        if (killer.isPlayer) addBp("Hunter", 200)
    }

    fun hookCarriedSurvivor(hook: HookObj) {
        val carriedId = killer.carryingSurvivorId ?: return
        val s = survivors.firstOrNull { it.id == carriedId } ?: return
        killer.carryingSurvivorId = null

        if (s.character.isImmortal) {
            s.health = HealthState.HEALTHY
            s.speedBoostTimer = 2.0f
            showBanner("AKEYIRA IS IMMORTAL — CANNOT BE HOOKED!", 2.2f)
            return
        }

        hook.hookedSurvivorId = s.id
        s.health = HealthState.HOOKED
        s.hookStage += 1
        s.x = hook.x
        s.y = hook.y + 8f
        if (s.hookStage == 1) s.hookProgress = 100f
        else if (s.hookStage == 2) s.hookProgress = 49f

        soundEngine.playHookScream()
        emitLoudNoise(hook.x, hook.y, "SURVIVOR HOOKED")
        if (killer.isPlayer) {
            addBp("Sacrifice", 500)
            if (playerKillerPerks.contains(KillerPerk.POP_GOES)) {
                killer.popTimer = 45f
            }
            if (playerKillerPerks.contains(KillerPerk.BARBECUE)) {
                killer.auraRevealTimer = 4f
                addBp("Sacrifice", 150)
            }
        }
        if (s.hookStage >= 3) {
            hook.hookedSurvivorId = null
            s.health = HealthState.SACRIFICED
            if (killer.isPlayer) addBp("Sacrifice", 700)
        }
    }

    fun breakPallet(p: PalletObj) {
        p.state = PalletState.BROKEN
        spawnParticles(p.x, p.y, 0xFF8A5A36, 10)
        if (killer.isPlayer) addBp("Brutality", 200)
    }

    fun kickGenerator(g: GeneratorObj) {
        g.isRegressing = true
        var regressAmount = 5f
        if (killer.isPlayer && killer.popTimer > 0f && playerKillerPerks.contains(KillerPerk.POP_GOES)) {
            regressAmount = 20f
            killer.popTimer = 0f
            showBanner("POP GOES THE WEASEL (-20%)", 1.8f)
        }
        g.progress = (g.progress - regressAmount).coerceAtLeast(0f)
        spawnParticles(g.x, g.y, 0xFFFF3B54, 8)
        if (killer.isPlayer) addBp("Brutality", 150)
    }

    fun throwHatchet() {
        if (killer.hatchetsCarried <= 0) return
        killer.hatchetsCarried -= 1
        val speed = 470f
        hatchets.add(
            HatchetProjectile(
                id = hatchets.size + 1,
                x = killer.x + cos(killer.facingAngle) * 20f,
                y = killer.y + sin(killer.facingAngle) * 20f,
                vx = cos(killer.facingAngle) * speed,
                vy = sin(killer.facingAngle) * speed
            )
        )
    }

    fun releaseFromTrap(s: SurvivorEntity) {
        val trap = world.bearTraps.firstOrNull { it.trappedSurvivorId == s.id }
        trap?.trappedSurvivorId = null
        trap?.isArmed = false
        s.trappedTimer = 0f
    }

    fun emitLoudNoise(x: Float, y: Float, label: String) {
        loudNoises.add(LoudNoisePing(x, y, label))
    }

    fun spawnParticles(x: Float, y: Float, colorHex: Long, count: Int) {
        repeat(count) {
            val ang = Random.nextFloat() * 2f * PI.toFloat()
            val spd = Random.nextFloat() * 75f + 25f
            particles.add(
                ParticleFx(
                    x = x,
                    y = y,
                    vx = cos(ang) * spd,
                    vy = sin(ang) * spd,
                    life = 0.45f,
                    maxLife = 0.45f,
                    colorHex = colorHex,
                    size = Random.nextFloat() * 3f + 2f
                )
            )
        }
    }

    fun computeSurvivorSpeed(s: SurvivorEntity): Float {
        var speed = when {
            s.health == HealthState.DYING -> 48f
            s.isCrouching -> 95f
            s.isSprinting -> 215f
            else -> 155f
        }
        if (s.speedBoostTimer > 0f) speed *= 1.42f
        if (s.enduranceTimer > 0f) speed *= 1.10f
        return speed
    }

    fun computeKillerSpeed(): Float {
        var speed = killer.type.moveSpeed
        if (killer.isCloaked) speed *= 1.28f
        if (killer.lungeTimer > 0f) speed *= 1.45f
        if (killer.carryingSurvivorId != null) speed *= 0.88f
        if (killer.isChannelingPower) speed *= 0.65f
        if (exitGatesPowered && playerKillerPerks.contains(KillerPerk.HEX_NOED)) speed *= 1.08f
        return speed
    }

    fun moveWithCollision(s: SurvivorEntity, dx: Float, dy: Float) {
        if (!world.isBlockedForEntity(s.x + dx, s.y, radius = 12f, isKiller = false)) {
            s.x += dx
        }
        if (!world.isBlockedForEntity(s.x, s.y + dy, radius = 12f, isKiller = false)) {
            s.y += dy
        }
    }

    fun moveKillerWithCollision(dx: Float, dy: Float) {
        if (!world.isBlockedForEntity(killer.x + dx, killer.y, radius = 14f, isKiller = true)) {
            killer.x += dx
        }
        if (!world.isBlockedForEntity(killer.x, killer.y + dy, radius = 14f, isKiller = true)) {
            killer.y += dy
        }
    }

    fun checkSurvivorExitBoundary(s: SurvivorEntity) {
        if (s.health == HealthState.ESCAPED || s.health == HealthState.SACRIFICED) return
        if (s.x <= world.tileSize * 0.75f || s.x >= world.worldWidth - world.tileSize * 0.75f) {
            s.health = HealthState.ESCAPED
            if (s.isPlayer) {
                addBp("Survival", 5000)
                showBanner("YOU ESCAPED THE FOG!", 3.0f)
            }
        }
    }

    fun computeTerrorIntensity(s: SurvivorEntity): Float {
        if (killer.isCloaked) return 0f
        val dist = hypot(killer.x - s.x, killer.y - s.y)
        val radius = killer.type.terrorRadius
        return ((radius - dist) / radius).coerceIn(0f, 1f)
    }

    private fun isKillerLookingAt(s: SurvivorEntity): Boolean {
        val angleToSurv = atan2(s.y - killer.y, s.x - killer.x)
        return angleDiff(killer.facingAngle, angleToSurv) < 0.55f &&
            hypot(killer.x - s.x, killer.y - s.y) < 380f
    }

    private fun angleDiff(a: Float, b: Float): Float {
        var d = abs(a - b) % (2f * PI.toFloat())
        if (d > PI.toFloat()) d = 2f * PI.toFloat() - d
        return d
    }

    private fun computeSurvivorPrompt(s: SurvivorEntity): Pair<ContextPromptType, String> {
        if (s.trappedTimer > 0f) return ContextPromptType.DISARM_TRAP to "FREE SELF"
        if (s.health == HealthState.CARRIED) return ContextPromptType.WIGGLE_FREE to "WIGGLE"
        if (s.health == HealthState.DYING) return ContextPromptType.RECOVER_SELF to "RECOVER"
        if (s.inLockerId != null) return ContextPromptType.EXIT_LOCKER to "EXIT LOCKER"

        if (world.hatch.isOpen && hypot(world.hatch.x - s.x, world.hatch.y - s.y) < 46f) {
            return ContextPromptType.ESCAPE_HATCH to "ESCAPE HATCH"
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
        if (world.generators.any { !it.isCompleted && hypot(it.x - s.x, it.y - s.y) < 58f }) {
            return ContextPromptType.REPAIR_GEN to "REPAIR GEN"
        }
        if (exitGatesPowered && world.exitGates.any { !it.isOpen && hypot(it.x - s.x, it.y - s.y) < 54f }) {
            return ContextPromptType.OPEN_GATE to "OPEN GATE"
        }
        if (world.bearTraps.any { it.isArmed && it.trappedSurvivorId == null && hypot(it.x - s.x, it.y - s.y) < 44f }) {
            return ContextPromptType.DISARM_TRAP to "DISARM TRAP"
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
        if (survivors.any {
                !it.character.isImmortal && (it.health == HealthState.DYING || it.trappedTimer > 0f) &&
                    hypot(it.x - killer.x, it.y - killer.y) < 52f
            }
        ) {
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
        if (world.lockers.any { hypot(it.x - killer.x, it.y - killer.y) < 50f }) {
            return if (killer.type == KillerType.HUNTRESS && killer.hatchetsCarried < 5) {
                ContextPromptType.RELOAD_HATCHETS to "RELOAD"
            } else {
                ContextPromptType.SEARCH_LOCKER to "SEARCH LOCKER"
            }
        }
        if (killer.type == KillerType.TRAPPER &&
            world.bearTraps.any { it.trappedSurvivorId == null && hypot(it.x - killer.x, it.y - killer.y) < 46f }
        ) {
            return ContextPromptType.PICKUP_TRAP to "COLLECT TRAP"
        }
        return ContextPromptType.NONE to ""
    }

    fun buildHudState(): TrialHudState {
        val pSurv = playerSurvivor()
        val survHudItems = survivors.map {
            SurvivorHudItem(
                id = it.id,
                name = it.character.displayName,
                isPlayer = it.isPlayer,
                health = it.health,
                hookStage = it.hookStage,
                hookProgress = it.hookProgress,
                bleedoutProgress = (it.bleedoutTimer / 120f) * 100f
            )
        }

        if (playerRole == Role.SURVIVOR && pSurv != null) {
            val primary = computeSurvivorPrompt(pSurv)
            val secondary = when {
                world.pallets.any { it.state == PalletState.UPRIGHT && hypot(it.x - pSurv.x, it.y - pSurv.y) < 48f } ->
                    ContextPromptType.DROP_PALLET to "DROP PALLET"
                world.pallets.any { it.state == PalletState.DROPPED && hypot(it.x - pSurv.x, it.y - pSurv.y) < 46f } ->
                    ContextPromptType.VAULT_WINDOW to "VAULT"
                world.windows.any { it.blockedTimer <= 0f && hypot(it.x - pSurv.x, it.y - pSurv.y) < 48f } ->
                    ContextPromptType.VAULT_WINDOW to "VAULT"
                else -> ContextPromptType.NONE to ""
            }
            val lockerLabel = when {
                pSurv.inLockerId != null -> "EXIT LOCKER"
                world.lockers.any { it.occupantId == null && hypot(it.x - pSurv.x, it.y - pSurv.y) < 44f } -> "HIDE"
                else -> ""
            }
            val nearGen = world.generators.firstOrNull { !it.isCompleted && hypot(it.x - pSurv.x, it.y - pSurv.y) < 58f }
            val nearGate = world.exitGates.firstOrNull { exitGatesPowered && !it.isOpen && hypot(it.x - pSurv.x, it.y - pSurv.y) < 54f }
            val progressPair = when {
                pSurv.health == HealthState.CARRIED -> (pSurv.wiggleProgress / 100f) to "WIGGLING FREE"
                pSurv.health == HealthState.DYING && pSurv.recoverProgress > 0f -> (pSurv.recoverProgress / 100f) to "RECOVERING"
                pSurv.healProgress > 0f -> (pSurv.healProgress / 100f) to "HEALING"
                nearGen != null && nearGen.activeWorkers > 0 -> (nearGen.progress / 100f) to "REPAIRING GENERATOR"
                nearGate != null && nearGate.switchProgress > 0f -> (nearGate.switchProgress / 100f) to "OPENING EXIT GATE"
                else -> null
            }

            return TrialHudState(
                playerRole = Role.SURVIVOR,
                gensRemaining = (5 - gensCompleted).coerceAtLeast(0),
                exitGatesPowered = exitGatesPowered,
                endgameCollapseActive = endgameCollapseActive,
                endgameCollapseSeconds = endgameTimer,
                hatchOpen = world.hatch.isOpen,
