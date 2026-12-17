package com.example

import com.example.engine.MapGenerator
import com.example.model.KillerType
import com.example.model.TrialMap
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.hypot

class MapGeneratorAndAiTest {
    @Test
    fun allMapsHaveRequiredGeneratorsHooksPalletsAndPathfinding() {
        for (mapType in TrialMap.entries) {
            val world = MapGenerator.generate(mapType, KillerType.TRAPPER)
            assertEquals(7, world.generators.size)
            assertEquals(9, world.hooks.size)
            assertEquals(10, world.pallets.size)
            assertEquals(2, world.exitGates.size)
            assertEquals(3, world.chests.size)
            assertEquals(3, world.bearTraps.size)

            // Verify BFS pathfinding produces a valid movement step from spawn toward first generator
            val spawn = world.survivorSpawns.first()
            val gen = world.generators.first()
            val step = world.nextStepTowards(spawn.first, spawn.second, gen.x, gen.y)
            val stepDist = hypot(step.first - spawn.first, step.second - spawn.second)
            assertTrue("Pathfinder should advance toward generator on $mapType", stepDist > 1f)
        }
    }
}
