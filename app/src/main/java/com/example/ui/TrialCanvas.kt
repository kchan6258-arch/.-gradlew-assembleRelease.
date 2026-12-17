package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.example.engine.PixelSprites
import com.example.engine.TileType
import com.example.engine.TrialEngine
import com.example.model.HealthState
import com.example.model.KillerPerk
import com.example.model.PalletState
import com.example.model.Role
import com.example.model.SurvivorPerk
import com.example.model.TrialMap
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

@Composable
fun TrialCanvas(
    engine: TrialEngine,
    frameTick: Long,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        // Touch frameTick so Compose redraws on every 60Hz tick
        val unusedTick = frameTick
        val world = engine.world
        val playerRole = engine.playerRole
        val pSurv = engine.playerSurvivor()
        val camX = if (playerRole == Role.KILLER) engine.killer.x else (pSurv?.x ?: engine.killer.x)
        val camY = if (playerRole == Role.KILLER) engine.killer.y else (pSurv?.y ?: engine.killer.y)

        val zoom = (minOf(size.width, size.height) / 560f).coerceIn(0.95f, 1.48f)
        val halfViewW = size.width / (2f * zoom)
        val halfViewH = size.height / (2f * zoom)

        drawRect(Color(0xFF06080C))

        withTransform({
            translate(size.width / 2f, size.height / 2f)
            scale(zoom, zoom, Offset.Zero)
            translate(-camX, -camY)
        }) {
            val minCol = ((camX - halfViewW) / world.tileSize).toInt().coerceAtLeast(0)
            val maxCol = ((camX + halfViewW) / world.tileSize).toInt().coerceAtMost(world.cols - 1)
            val minRow = ((camY - halfViewH) / world.tileSize).toInt().coerceAtLeast(0)
            val maxRow = ((camY + halfViewH) / world.tileSize).toInt().coerceAtMost(world.rows - 1)

            // 1. Ground & Wall tiles
            for (r in minRow..maxRow) {
                for (c in minCol..maxCol) {
                    drawWorldTile(c, r, world.tiles[r][c], world.mapType, world.tileSize, engine.exitGatesPowered)
                }
            }

            // 2. Blood pools & Scratch marks
            for (bp in engine.bloodPools) {
                val alpha = (bp.life / 14f).coerceIn(0.1f, 0.7f)
                drawCircle(
                    color = Color(0xFF8C101E).copy(alpha = alpha),
                    radius = 7f,
                    center = Offset(bp.x, bp.y)
                )
            }
            if (playerRole == Role.KILLER) {
                for (sm in engine.scratchMarks) {
                    val alpha = (sm.life / 7f).coerceIn(0.15f, 0.9f)
                    drawLine(
                        color = Color(0xFFFF6E2E).copy(alpha = alpha),
                        start = Offset(sm.x - 6f, sm.y - 4f),
                        end = Offset(sm.x + 6f, sm.y + 5f),
                        strokeWidth = 2.6f
                    )
                    drawLine(
                        color = Color(0xFFFF9A40).copy(alpha = alpha * 0.8f),
                        start = Offset(sm.x - 3f, sm.y + 5f),
                        end = Offset(sm.x + 5f, sm.y - 4f),
                        strokeWidth = 2f
                    )
                }
            }

            // 3. Hatch
            if (world.hatch.isVisible) {
                val hatchSprite = if (world.hatch.isOpen) PixelSprites.hatchOpen else PixelSprites.hatchClosed
                drawImage(
                    image = hatchSprite,
                    dstOffset = IntOffset((world.hatch.x - 18f).toInt(), (world.hatch.y - 12f).toInt()),
                    dstSize = IntSize(36, 24),
                    filterQuality = FilterQuality.None
                )
                if (world.hatch.isOpen) {
                    drawCircle(
                        color = Color(0xFF4AD9C8).copy(alpha = 0.28f),
                        radius = 26f,
                        center = Offset(world.hatch.x, world.hatch.y)
                    )
                }
            }

            // 4. Bear Traps
            for (trap in world.bearTraps) {
                if (playerRole == Role.KILLER || hypot(trap.x - camX, trap.y - camY) < 130f) {
                    drawImage(
                        image = PixelSprites.bearTrapArmed,
                        dstOffset = IntOffset((trap.x - 14f).toInt(), (trap.y - 10f).toInt()),
                        dstSize = IntSize(28, 20),
                        alpha = if (trap.isArmed) 0.95f else 0.45f,
                        filterQuality = FilterQuality.None
                    )
                }
            }

            // 5. Windows
            for (w in world.windows) {
                val ww = if (w.isVertical) 10f else 42f
                val wh = if (w.isVertical) 42f else 10f
                drawRect(
                    color = if (w.blockedTimer > 0f) Color(0xFFD91E36) else Color(0xFF8C6239),
                    topLeft = Offset(w.x - ww / 2f, w.y - wh / 2f),
                    size = Size(ww, wh)
                )
                drawRect(
                    color = Color(0xFFE0C89E),
                    topLeft = Offset(w.x - ww / 2f + 2f, w.y - wh / 2f + 2f),
                    size = Size((ww - 4f).coerceAtLeast(2f), (wh - 4f).coerceAtLeast(2f)),
                    style = Stroke(width = 1.5f)
                )
            }

            // 6. Pallets
            for (p in world.pallets) {
                if (p.state == PalletState.BROKEN) continue
                val pw = if (p.isVertical) 12f else 40f
                val ph = if (p.isVertical) 40f else 12f
                if (p.state == PalletState.UPRIGHT) {
                    drawRect(
                        color = Color(0xFF9C6635),
                        topLeft = Offset(p.x - pw / 2f - 10f, p.y - ph / 2f),
                        size = Size(10f, 18f)
                    )
                    drawRect(
                        color = Color(0xFF633E1E),
                        topLeft = Offset(p.x - pw / 2f - 10f, p.y - ph / 2f),
                        size = Size(10f, 18f),
                        style = Stroke(1.5f)
                    )
                } else {
                    drawRect(
                        color = Color(0xFFA86F3A),
                        topLeft = Offset(p.x - pw / 2f, p.y - ph / 2f),
                        size = Size(pw, ph)
                    )
                    drawRect(
                        color = Color(0xFF3E2612),
                        topLeft = Offset(p.x - pw / 2f, p.y - ph / 2f),
                        size = Size(pw, ph),
                        style = Stroke(2f)
                    )
                }
            }

            // 7. Lockers & Chests
            for (l in world.lockers) {
                drawRect(
                    color = Color(0xFF4B282A),
                    topLeft = Offset(l.x - 13f, l.y - 16f),
                    size = Size(26f, 32f)
                )
                drawRect(
                    color = Color(0xFF8C494C),
                    topLeft = Offset(l.x - 10f, l.y - 13f),
                    size = Size(20f, 26f),
                    style = Stroke(1.5f)
                )
            }
            for (ch in world.chests) {
                drawImage(
                    image = if (ch.isLooted) PixelSprites.chestOpen else PixelSprites.chestClosed,
                    dstOffset = IntOffset((ch.x - 14f).toInt(), (ch.y - 10f).toInt()),
                    dstSize = IntSize(28, 20),
                    filterQuality = FilterQuality.None
                )
            }

            // 8. Exit Gate Switches
            for (gate in world.exitGates) {
                drawRect(
                    color = Color(0xFF282F3D),
                    topLeft = Offset(gate.x - 10f, gate.y - 14f),
                    size = Size(20f, 28f)
                )
                val bulbColor = when {
                    gate.isOpen -> Color(0xFF43E888)
                    engine.exitGatesPowered -> Color(0xFFFF3B54)
                    else -> Color(0xFF525A6B)
                }
                drawCircle(bulbColor, radius = 4f, center = Offset(gate.x, gate.y - 6f))
            }

            // 9. Generators + Floodlights
            for (g in world.generators) {
                if (g.isCompleted) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0x66FFC145), Color.Transparent),
                            center = Offset(g.x, g.y - 12f),
                            radius = 75f
                        ),
                        radius = 75f,
                        center = Offset(g.x, g.y - 12f)
                    )
                }
                drawImage(
                    image = if (g.isCompleted) PixelSprites.generatorPowered else PixelSprites.generatorUnpowered,
                    dstOffset = IntOffset((g.x - 18f).toInt(), (g.y - 18f).toInt()),
                    dstSize = IntSize(36, 32),
                    filterQuality = FilterQuality.None
                )
                if (!g.isCompleted && g.progress > 0f) {
                    drawRect(Color(0xAA0A0C12), Offset(g.x - 16f, g.y - 24f), Size(32f, 5f))
                    drawRect(
                        color = if (g.isRegressing) Color(0xFFFF3B54) else Color(0xFFE89B2D),
                        topLeft = Offset(g.x - 15f, g.y - 23f),
                        size = Size((30f * (g.progress / 100f)).coerceAtLeast(1f), 3f)
                    )
                }
            }

            // 10. Meat Hooks
            for (h in world.hooks) {
                val occupied = h.hookedSurvivorId != null
                drawImage(
                    image = if (occupied) PixelSprites.hookOccupied else PixelSprites.hookEmpty,
                    dstOffset = IntOffset((h.x - 16f).toInt(), (h.y - 20f).toInt()),
                    dstSize = IntSize(32, 32),
                    filterQuality = FilterQuality.None
                )
            }

            // 11. Crows
            for (c in world.crows) {
                if (c.startledTimer <= 0f) {
                    drawCircle(Color(0xFF151821), radius = 3.5f, center = Offset(c.x - 4f, c.y))
                    drawCircle(Color(0xFF151821), radius = 3.5f, center = Offset(c.x + 5f, c.y + 3f))
                }
            }

            // 12. Killer Red Stain & 2D Anime Killer Sprite
            val k = engine.killer
            if (!k.isCloaked) {
                drawRedStainCone(k.x, k.y, k.facingAngle)
            }
            val kSprite = PixelSprites.killerSprites[k.type]
            if (kSprite != null) {
                val bob = sin(k.animTime) * 2.0f
                val alpha = if (k.isCloaked) (if (k.isPlayer) 0.48f else 0.14f) else 1f
                val faceLeft = cos(k.facingAngle) < -0.1f
                drawCircle(
                    color = Color(0x55000000),
                    radius = 16f,
                    center = Offset(k.x, k.y + 16f)
                )
                withTransform({
                    if (faceLeft) scale(-1f, 1f, Offset(k.x, k.y))
                }) {
                    drawImage(
                        image = kSprite,
                        dstOffset = IntOffset((k.x - 19f).toInt(), (k.y - 25f + bob).toInt()),
                        dstSize = IntSize(38, 44),
                        alpha = alpha,
                        filterQuality = FilterQuality.None
                    )
                }
            }

            // 13. 2D Anime Survivors + Flashlight Beam
            for (s in engine.survivors) {
                if (s.health == HealthState.ESCAPED || s.health == HealthState.SACRIFICED || s.inLockerId != null) continue
                if (s.flashlightActive) {
                    drawFlashlightCone(s.x, s.y, s.facingAngle)
                }
                val sprite = PixelSprites.survivorSprites[s.character] ?: continue
                val bob = if (s.health == HealthState.DYING || s.health == HealthState.HOOKED) 0f else sin(s.animTime) * 1.8f
                val w = if (s.isCrouching) 30 else 32
                val h = if (s.isCrouching) 28 else 38
                val yOffset = if (s.health == HealthState.HOOKED) -28 else (-h / 2 - 2 + bob.toInt())
                val faceLeft = cos(s.facingAngle) < -0.1f
                drawCircle(
                    color = Color(0x44000000),
                    radius = 13f,
                    center = Offset(s.x, s.y + 14f)
                )
                withTransform({
                    if (faceLeft) scale(-1f, 1f, Offset(s.x, s.y))
                }) {
                    drawImage(
                        image = sprite,
                        dstOffset = IntOffset((s.x - w / 2f).toInt(), s.y.toInt() + yOffset),
                        dstSize = IntSize(w, h),
                        alpha = if (s.health == HealthState.DYING) 0.72f else 1f,
                        filterQuality = FilterQuality.None
                    )
                }
                if (s.health == HealthState.INJURED || s.health == HealthState.DYING) {
                    drawCircle(Color(0xFFD91E36), radius = 4.5f, center = Offset(s.x, s.y - 26f))
                }
                if (s.isPlayer) {
                    drawCircle(
                        color = Color(0xFF4AD9C8).copy(alpha = 0.5f),
                        radius = 18f,
                        center = Offset(s.x, s.y + 10f),
                        style = Stroke(width = 1.5f)
                    )
                }
            }

            // 13b. Drifting Eerie Forest Ground Mist & Spectral Fireflies
            val tSec = frameTick * 0.016f
            for (i in 0 until 12) {
                val fx = ((i * 197 + tSec * (12f + (i % 3) * 6f)) % world.worldWidth)
                val fy = ((i * 131 + sin(tSec * 0.6f + i) * 18f) % world.worldHeight)
                if (kotlin.math.abs(fx - camX) < halfViewW + 90f && kotlin.math.abs(fy - camY) < halfViewH + 90f) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0x28647D8C), Color.Transparent),
                            center = Offset(fx, fy),
                            radius = 78f
                        ),
                        radius = 78f,
                        center = Offset(fx, fy)
                    )
                    drawCircle(
                        color = Color(0x887AF5FF),
                        radius = 2f,
                        center = Offset(fx + cos(tSec + i) * 14f, fy - 12f)
                    )
                }
            }

            // 14. Flying Hatchets
            for (hat in engine.hatchets) {
                drawCircle(Color(0xFFEBEFF7), radius = 5f, center = Offset(hat.x, hat.y))
                drawCircle(Color(0xFFD91E36), radius = 7f, center = Offset(hat.x, hat.y), style = Stroke(1.5f))
            }

            // 15. Particles
            for (pt in engine.particles) {
                val alpha = (pt.life / pt.maxLife).coerceIn(0f, 1f)
                drawRect(
                    color = Color(pt.colorHex).copy(alpha = alpha),
                    topLeft = Offset(pt.x, pt.y),
                    size = Size(pt.size, pt.size)
                )
            }

            // 16. Auras & Loud Noise Pings (drawn over fog!)
            drawAurasAndPings(engine, playerRole)
        }

        // Screen-space atmospheric fog vignette & Terror Radius pulse
        val terror = if (engine.playerRole == Role.SURVIVOR && pSurv != null && !engine.killer.isCloaked) {
            val d = hypot(engine.killer.x - pSurv.x, engine.killer.y - pSurv.y)
            (1f - d / engine.killer.type.terrorRadius).coerceIn(0f, 1f)
        } else 0f

        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.Transparent,
                    Color(0x6606080E),
                    Color(0xCC04060A)
                ),
                center = Offset(size.width / 2f, size.height / 2f),
                radius = maxOf(size.width, size.height) * 0.62f
            )
        )

        if (terror > 0.12f) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color(0xFFD91E36).copy(alpha = terror * 0.36f)
                    ),
                    center = Offset(size.width / 2f, size.height / 2f),
                    radius = maxOf(size.width, size.height) * 0.6f
                )
            )
        }
    }
}

private fun DrawScope.drawWorldTile(
    c: Int,
    r: Int,
    tile: TileType,
    mapType: TrialMap,
    ts: Float,
    gatesPowered: Boolean
) {
    val x = c * ts
    val y = r * ts
    val hash = ((c * 73856093) xor (r * 19349663)) and 3

    when (tile) {
        TileType.GRASS -> {
            val base = when (mapType) {
                TrialMap.MACMILLAN -> if (hash == 0) Color(0xFF0E1815) else Color(0xFF111E1A)
                TrialMap.AUTOHAVEN -> if (hash == 0) Color(0xFF101C16) else Color(0xFF14241B)
                TrialMap.ASYLUM -> if (hash == 0) Color(0xFF12161E) else Color(0xFF161B24)
            }
            drawRect(base, Offset(x, y), Size(ts + 0.5f, ts + 0.5f))
            if (hash == 1) {
                drawRect(Color(0x332E4D3B), Offset(x + 10f, y + 14f), Size(4f, 4f))
                drawRect(Color(0x33473328), Offset(x + 30f, y + 32f), Size(5f, 3f))
            } else if (hash == 2) {
                drawRect(Color(0x28567360), Offset(x + 22f, y + 10f), Size(3f, 5f))
            }
        }
        TileType.PATH -> {
            val pathColor = if (hash == 0) Color(0xFF211C19) else Color(0xFF26201C)
            drawRect(pathColor, Offset(x, y), Size(ts + 0.5f, ts + 0.5f))
            if (hash == 1) {
                drawRect(Color(0x443B2E26), Offset(x + 12f, y + 20f), Size(6f, 4f))
            }
        }
        TileType.FLOOR -> {
            drawRect(Color(0xFF2E221A), Offset(x, y), Size(ts + 0.5f, ts + 0.5f))
            drawLine(Color(0xFF1E1510), Offset(x, y + ts * 0.5f), Offset(x + ts, y + ts * 0.5f), 1.5f)
        }
        TileType.WALL -> {
            drawRect(Color(0xFF333844), Offset(x, y), Size(ts + 0.5f, ts + 0.5f))
            drawRect(Color(0xFF1B1E26), Offset(x, y + ts - 10f), Size(ts + 0.5f, 10f))
            drawRect(Color(0xFF474E5E), Offset(x + 2f, y + 2f), Size(ts - 4f, ts - 14f), style = Stroke(1.5f))
        }
        TileType.TREE -> {
            val turf = if (hash == 0) Color(0xFF0D1613) else Color(0xFF101A16)
            drawRect(turf, Offset(x, y), Size(ts + 0.5f, ts + 0.5f))
            drawCircle(Color(0x55040608), radius = ts * 0.44f, center = Offset(x + ts * 0.5f, y + ts * 0.68f))
            drawImage(
                image = PixelSprites.hauntedTree,
                dstOffset = IntOffset((x - 6f).toInt(), (y - 18f).toInt()),
                dstSize = IntSize((ts + 12f).toInt(), (ts + 20f).toInt()),
                filterQuality = FilterQuality.None
            )
        }
        TileType.LOW_OBSTACLE -> {
            drawRect(Color(0xFF0F1A17), Offset(x, y), Size(ts + 0.5f, ts + 0.5f))
            drawImage(
                image = PixelSprites.mossyTombstone,
                dstOffset = IntOffset((x + 4f).toInt(), (y + 2f).toInt()),
                dstSize = IntSize((ts - 8f).toInt(), (ts - 6f).toInt()),
                filterQuality = FilterQuality.None
            )
        }
        TileType.GATE_DOOR -> {
            drawRect(
                color = if (gatesPowered) Color(0xFF48242A) else Color(0xFF282D38),
                topLeft = Offset(x, y),
                size = Size(ts + 0.5f, ts + 0.5f)
            )
            drawLine(Color(0xFF6B7487), Offset(x + ts * 0.5f, y), Offset(x + ts * 0.5f, y + ts), 4f)
        }
    }
}

private fun DrawScope.drawRedStainCone(x: Float, y: Float, angle: Float) {
    val spread = 0.55f
    val len = 105f
    val path = Path().apply {
        moveTo(x, y)
        lineTo(x + cos(angle - spread) * len, y + sin(angle - spread) * len)
        lineTo(x + cos(angle + spread) * len, y + sin(angle + spread) * len)
        close()
    }
    drawPath(
        path = path,
        brush = Brush.radialGradient(
            colors = listOf(Color(0x88FF2238), Color.Transparent),
            center = Offset(x, y),
            radius = len
        )
    )
}

private fun DrawScope.drawFlashlightCone(x: Float, y: Float, angle: Float) {
    val spread = 0.34f
    val len = 185f
    val path = Path().apply {
        moveTo(x, y)
        lineTo(x + cos(angle - spread) * len, y + sin(angle - spread) * len)
        lineTo(x + cos(angle + spread) * len, y + sin(angle + spread) * len)
        close()
    }
    drawPath(
        path = path,
        brush = Brush.radialGradient(
            colors = listOf(Color(0x88FFF6B8), Color.Transparent),
            center = Offset(x, y),
            radius = len
        )
    )
}

private fun DrawScope.drawAurasAndPings(engine: TrialEngine, playerRole: Role) {
    if (playerRole == Role.KILLER) {
        val discordance = engine.profile.equippedKillerPerks.contains(KillerPerk.DISCORDANCE)
        for (g in engine.world.generators) {
            if (!g.isCompleted) {
                val auraColor = if (discordance && g.activeWorkers >= 2) Color(0xFFFFD84A) else Color(0x99D91E36)
                drawCircle(auraColor, radius = 22f, center = Offset(g.x, g.y), style = Stroke(2.2f))
            }
        }
        if (engine.killer.carryingSurvivorId != null) {
            for (h in engine.world.hooks) {
                if (h.hookedSurvivorId == null && !h.isSabotaged) {
                    drawCircle(Color(0xCCFF3B54), radius = 18f, center = Offset(h.x, h.y), style = Stroke(2.5f))
                }
            }
        }
        if (engine.killer.auraRevealTimer > 0f) {
            for (s in engine.survivors) {
                if (s.health != HealthState.ESCAPED && s.health != HealthState.SACRIFICED) {
                    drawCircle(Color(0xFFFF5566), radius = 18f, center = Offset(s.x, s.y), style = Stroke(2.5f))
                }
            }
        }
    } else {
        // Survivor auras: Hooked / Dying teammates + Exit gates when powered + Kindred
        val kindred = engine.profile.equippedSurvivorPerks.contains(SurvivorPerk.KINDRED)
        val anyoneHooked = engine.survivors.any { it.health == HealthState.HOOKED }
        for (s in engine.survivors) {
            if (!s.isPlayer && (s.health == HealthState.HOOKED || s.health == HealthState.DYING || (kindred && anyoneHooked))) {
                val c = if (s.health == HealthState.HOOKED) Color(0xFFFF4057) else Color(0xFF4AD9C8)
                drawCircle(c, radius = 18f, center = Offset(s.x, s.y), style = Stroke(2.2f))
            }
        }
        if (kindred && anyoneHooked) {
            val hooked = engine.survivors.firstOrNull { it.health == HealthState.HOOKED }
            if (hooked != null && hypot(engine.killer.x - hooked.x, engine.killer.y - hooked.y) < 220f) {
                drawCircle(Color(0xFFFF3B54), radius = 22f, center = Offset(engine.killer.x, engine.killer.y), style = Stroke(2.5f))
            }
        }
        if (engine.exitGatesPowered) {
            for (gate in engine.world.exitGates) {
                drawCircle(Color(0xFF43E888), radius = 18f, center = Offset(gate.x, gate.y), style = Stroke(2.2f))
            }
        }
    }

    for (ping in engine.loudNoises) {
        val alpha = (ping.life / 3.2f).coerceIn(0f, 1f)
        val r = 18f + (3.2f - ping.life) * 24f
        drawCircle(Color(0xFFFF7838).copy(alpha = alpha), radius = r, center = Offset(ping.x, ping.y), style = Stroke(2.5f))
    }
}
